/*
 * 自习室 · AI 套餐助手页面逻辑
 * 对话复用 erupt-ai 的 /erupt-api/ai/chat/*；订单草稿与套餐库元信息走 /business/study/ai-assistant/*。
 * 执行身份复用用户设置（appid/token）、自习室用户详情（当前身份）与 Token 记录分页（手机号搜索）接口。
 * 工具结果不会随 SSE 实时推送，生成结束后再拉取消息里的 tool_calls 渲染卡片。
 */
(function () {
    'use strict';

    const CHAT_TITLE_PREFIX = 'AI 套餐助手';

    /* 与后端 StudyRoomAiAssistantDraftStatusEnum 的 value 对应 */
    const DRAFT_STATUS = {VALID: 0, EXPIRED: 1, CONFIRMED: 2};

    /* 与后端 StudyRoomAiAssistantCardTypeEnum 的 value 对应 */
    const CARD_TYPE = {
        ERROR: 0,
        PACKAGE_LIST: 1,
        PACKAGE_DETAIL: 2,
        ORDER_DRAFT: 3,
        ORDER_LIST: 4,
        USER_PACKAGE_LIST: 5
    };

    /* 列表超过这个条数就收进卡片内滚动区，避免把对话拉成一条长墙 */
    const LIST_SCROLL_THRESHOLD = 6;
    /* 单张卡片首批最多渲染的行数，更多行由「显示更多」按批追加，防止一次插入过多节点 */
    const LIST_RENDER_LIMIT = 30;
    /* 套餐超过这个条数就切换紧凑行 */
    const PACKAGE_COMPACT_THRESHOLD = 8;

    const TOOL_LABELS = {
        studyRoomSearchPackages: '查询套餐',
        studyRoomPackageDetail: '读取套餐详情',
        studyRoomListFilterOptions: '读取筛选项',
        studyRoomListOrders: '查询订单',
        studyRoomListMyPackages: '查询已购套餐'
    };

    const state = {
        chatId: null,
        ready: false,
        streaming: false,
        abortController: null,
        identity: null,
        appidOptions: [],
        selectedIdentity: null,
        identityMaskOpen: false,
        lastSentText: '',
        /* 套餐卡片索引、查询命中的门店与当前展开的下单设置面板，均只在本页有效 */
        packageIndex: {},
        packageVenueHint: {},
        activeStep: null
    };

    const AI_CHAT_BASE = 'erupt-api/ai/chat/';
    const REDUCED_MOTION = !!(window.matchMedia
        && window.matchMedia('(prefers-reduced-motion: reduce)').matches);

    /* 身份搜索与详情读取可能并发，用序号丢弃过期结果 */
    let identityRenderSeq = 0;
    let identityDetailSeq = 0;
    let identityLastFocus = null;
    /* 详情卡里每个门店区域面板的唯一 id */
    let venueAreaSeq = 0;

    /* ==================== 通用小工具 ==================== */

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = text;
        return node;
    }

    function fmtPrice(value) {
        const number = Number(value);
        if (!Number.isFinite(number)) return '—';
        if (Math.abs(number - Math.round(number)) < 1e-9) return Math.round(number) + ' 元';
        return (Math.round(number * 100) / 100).toFixed(2).replace(/0+$/, '').replace(/\.$/, '') + ' 元';
    }

    /* 金额为空时展示破折号，避免被 Number('') 当成 0 */
    function fmtMoney(value) {
        if (value === null || value === undefined || value === '') return '—';
        return fmtPrice(value);
    }

    /* ==================== AI 文本：安全 Markdown ==================== */

    function inlineMarkdown(text) {
        return text
            .replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>')
            .replace(/__([^_\n]+)__/g, '<strong>$1</strong>')
            .replace(/~~([^~\n]+)~~/g, '<del>$1</del>')
            .replace(/(^|[^*])\*([^*\n]+)\*(?!\*)/g, '$1<em>$2</em>')
            .replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+|mailto:[^\s)]+)\)/g,
                '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>')
            .replace(/\n/g, '<br>');
    }

    /* 只覆盖模型常用的块级语法；先转义 HTML，再解析，避免把输出当代码执行 */
    function markdownToHtml(raw) {
        let text = esc(String(raw || '').replace(/\r\n?/g, '\n').replace(/\u0000/g, ''));
        const codeBlocks = [];
        text = text.replace(/```[^\n]*\n([\s\S]*?)```/g, (match, code) => {
            const index = codeBlocks.push('<pre class="ai-code"><code>' + code.replace(/\n$/, '') + '</code></pre>') - 1;
            return '\u0000B' + index + '\u0000';
        });
        const inlineCodes = [];
        text = text.replace(/`([^`\n]+)`/g, (match, code) => {
            const index = inlineCodes.push('<code>' + code + '</code>') - 1;
            return '\u0000I' + index + '\u0000';
        });

        const lines = text.split('\n');
        const html = [];
        let paragraph = [];
        let list = null;

        const flushParagraph = () => {
            if (!paragraph.length) return;
            html.push('<p>' + inlineMarkdown(paragraph.join('\n')) + '</p>');
            paragraph = [];
        };
        const flushList = () => {
            if (!list) return;
            html.push('<' + list.type + '>' + list.items
                .map(item => '<li>' + inlineMarkdown(item) + '</li>').join('') + '</' + list.type + '>');
            list = null;
        };
        const isTableSeparator = line =>
            /^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)+\|?\s*$/.test(line);
        const splitRow = line => line.trim().replace(/^\|/, '').replace(/\|$/, '')
            .split('|').map(cell => cell.trim());

        for (let i = 0; i < lines.length; i++) {
            const line = lines[i];
            const trimmed = line.trim();
            if (/^\u0000B\d+\u0000$/.test(trimmed)) {
                flushParagraph();
                flushList();
                html.push(trimmed);
                continue;
            }
            if (!trimmed) {
                flushParagraph();
                flushList();
                continue;
            }
            if (trimmed.includes('|') && i + 1 < lines.length && isTableSeparator(lines[i + 1])) {
                flushParagraph();
                flushList();
                const header = splitRow(trimmed);
                const rows = [];
                i += 2;
                while (i < lines.length && lines[i].includes('|') && lines[i].trim()) {
                    rows.push(splitRow(lines[i]));
                    i++;
                }
                i--;
                html.push('<div class="ai-table-wrap"><table><thead><tr>'
                    + header.map(cell => '<th>' + inlineMarkdown(cell) + '</th>').join('')
                    + '</tr></thead><tbody>'
                    + rows.map(row => '<tr>'
                        + row.map(cell => '<td>' + inlineMarkdown(cell) + '</td>').join('')
                        + '</tr>').join('')
                    + '</tbody></table></div>');
                continue;
            }
            const heading = trimmed.match(/^(#{1,4})\s+(.+)$/);
            if (heading) {
                flushParagraph();
                flushList();
                const level = Math.min(heading[1].length + 1, 6);
                html.push('<h' + level + '>' + inlineMarkdown(heading[2]) + '</h' + level + '>');
                continue;
            }
            if (/^(-{3,}|\*{3,}|_{3,})$/.test(trimmed)) {
                flushParagraph();
                flushList();
                html.push('<hr>');
                continue;
            }
            const quote = trimmed.match(/^>\s?(.*)$/);
            if (quote) {
                flushParagraph();
                flushList();
                html.push('<blockquote>' + inlineMarkdown(quote[1]) + '</blockquote>');
                continue;
            }
            const unordered = trimmed.match(/^[-*+]\s+(.+)$/);
            const ordered = trimmed.match(/^\d+[.)]\s+(.+)$/);
            if (unordered || ordered) {
                flushParagraph();
                const type = unordered ? 'ul' : 'ol';
                if (!list || list.type !== type) {
                    flushList();
                    list = {type, items: []};
                }
                list.items.push((unordered || ordered)[1]);
                continue;
            }
            flushList();
            paragraph.push(trimmed);
        }
        flushParagraph();
        flushList();

        return html.join('')
            .replace(/\u0000B(\d+)\u0000/g, (match, index) => codeBlocks[Number(index)] || '')
            .replace(/\u0000I(\d+)\u0000/g, (match, index) => inlineCodes[Number(index)] || '');
    }

    function friendlyAiError(message) {
        const text = String(message || '');
        if (/tpm|quota|rate.?limit|exhausted|too many requests|\b429\b/i.test(text)) {
            return '模型额度暂时用尽，请稍后再试。';
        }
        if (/api.?key|unauthorized|invalid.*key|\b401\b/i.test(text)) {
            return '模型服务配置有误，请联系管理员。';
        }
        if (/timeout|timed out|deadline/i.test(text)) {
            return '模型响应超时，请稍后重试。';
        }
        return '模型服务暂时不可用，请稍后再试。';
    }

    /* 上游错误偶尔会以 JSON 文本混进模型回复，这里把它换成一句可读的提示 */
    function extractLeadingError(text) {
        const raw = String(text || '').trim();
        if (!raw.startsWith('{')) return null;
        let depth = 0;
        let inString = false;
        let escaped = false;
        let end = -1;
        for (let i = 0; i < raw.length; i++) {
            const ch = raw[i];
            if (inString) {
                if (escaped) escaped = false;
                else if (ch === '\\') escaped = true;
                else if (ch === '"') inString = false;
                continue;
            }
            if (ch === '"') inString = true;
            else if (ch === '{') depth++;
            else if (ch === '}') {
                depth--;
                if (depth === 0) {
                    end = i + 1;
                    break;
                }
            }
        }
        if (end < 0) return null;
        let parsed;
        try {
            parsed = JSON.parse(raw.slice(0, end));
        } catch (e) {
            return null;
        }
        const error = parsed && parsed.error;
        if (!error) return null;
        const message = typeof error === 'string' ? error : (error.message || error.msg || error.type || '');
        return {friendly: friendlyAiError(message), rest: raw.slice(end).trim()};
    }

    function friendlyErrorMessage(raw) {
        const text = String(raw || '').trim();
        const extracted = extractLeadingError(text);
        if (extracted) return extracted.friendly;
        if (/tpm|quota|rate.?limit|exhausted|too many requests|\b429\b|api.?key|unauthorized|timeout|timed out/i.test(text)) {
            return friendlyAiError(text);
        }
        return text;
    }

    function renderMarkdownInto(textEl, text) {
        if (!textEl) return;
        const raw = String(text == null ? '' : text);
        textEl._rawText = raw;
        const extracted = extractLeadingError(raw);
        const content = extracted
            ? extracted.friendly + (extracted.rest ? '\n\n' + extracted.rest : '')
            : raw;
        stopStreamRender(textEl);
        textEl.classList.add('is-markdown');
        textEl.classList.remove('is-streaming');
        textEl._stableEl = null;
        textEl._tailEl = null;
        textEl._caretEl = null;
        textEl._shown = content.length;
        textEl.innerHTML = markdownToHtml(content);
        if (extracted) {
            const bubble = textEl.closest('.ai-bubble');
            if (bubble) bubble.classList.add('is-error');
        }
    }

    function displayIdentityName(identity) {
        if (!identity) return '—';
        return identity.userName || identity.nickname || '已绑定账号';
    }

    function appidNameOf(appid) {
        if (!appid) return null;
        const option = state.appidOptions.find(item => item.value === appid);
        return option ? (option.label || option.value) : appid;
    }

    function setStatus(text, kind) {
        const tag = $('#chatStatus');
        if (tag) {
            tag.textContent = text;
            tag.className = 'tag' + (kind ? ' ' + kind : '');
        }
        const workspace = $('.ai-workspace');
        if (workspace) workspace.dataset.status = kind || 'idle';
        updateQuickPrompts();
    }

    function isNearBottom() {
        const box = $('#thread');
        if (!box) return true;
        return box.scrollHeight - box.scrollTop - box.clientHeight < 90;
    }

    function updateJump(nearBottom) {
        const btn = $('#btnJumpLatest');
        if (!btn) return;
        const hidden = nearBottom === undefined ? isNearBottom() : nearBottom;
        if (btn.hidden !== hidden) btn.hidden = hidden;
    }

    function scrollToBottom(force) {
        const box = $('#thread');
        if (!box) return;
        const near = isNearBottom();
        if (force || near) box.scrollTop = box.scrollHeight;
        updateJump(near);
    }

    /* 卡片超过半屏时把卡片顶部对齐到视口，先看到表头和更多候选 */
    function revealCards(cards) {
        const panel = cards && cards.querySelector('.ai-pkg-panel');
        const box = $('#thread');
        if (panel && box && panel.offsetHeight > box.clientHeight * 0.5) {
            panel.scrollIntoView({block: 'start', behavior: REDUCED_MOTION ? 'auto' : 'smooth'});
            return;
        }
        scrollToBottom(true);
    }

    function showEmpty(show) {
        const empty = $('#emptyState');
        if (empty) empty.hidden = !show;
        if (show) document.body.classList.remove('is-conversing');
        updateQuickPrompts();
    }

    function showLoading(show) {
        const loading = $('#chatLoading');
        if (loading) loading.hidden = !show;
        if (show) {
            const empty = $('#emptyState');
            if (empty) empty.hidden = true;
        }
    }

    function updateQuickPrompts() {
        const quick = $('#quickPrompts');
        if (!quick) return;
        const messages = $('#messages');
        const empty = $('#emptyState');
        const hasMessages = !!(messages && messages.children.length);
        const emptyShown = !!(empty && !empty.hidden);
        quick.hidden = !state.ready || state.streaming || !hasMessages || emptyShown;
    }

    function setComposerStatus(text) {
        const status = $('#composerStatus');
        if (status) status.textContent = text;
    }

    function updateCharCount() {
        const input = $('#input');
        const count = $('#charCount');
        if (!input || !count) return;
        const length = input.value.length;
        count.textContent = length ? length + ' / 500' : '';
    }

    function setBusyState(busy) {
        state.streaming = busy;
        const send = $('#btnSend');
        const stop = $('#btnStop');
        const input = $('#input');
        if (send) {
            send.hidden = busy;
            send.disabled = busy || !state.ready;
        }
        if (stop) stop.hidden = !busy;
        if (input) input.disabled = !state.ready;
        const newChat = $('#btnNewChat');
        const identity = $('#btnIdentity');
        if (newChat) newChat.disabled = busy || !state.ready;
        if (identity) identity.disabled = busy || !state.ready;
        const workspace = $('.ai-workspace');
        if (workspace) workspace.classList.toggle('is-busy', busy);
        updateQuickPrompts();
    }

    function bindSuggestions(root) {
        if (!root) return;
        root.addEventListener('click', event => {
            const button = event.target.closest && event.target.closest('[data-suggest]');
            if (button) sendMessage(button.dataset.suggest);
        });
    }

    function focusInput() {
        const input = $('#input');
        if (input && !input.disabled) {
            try {
                input.focus({preventScroll: true});
            } catch (e) {
                input.focus();
            }
        }
    }

    /* ==================== AI 对话接口 ==================== */

    function aiChatApi(path, options) {
        return api(path, Object.assign({
            base: AI_CHAT_BASE,
            forbidden: '无权限：请在后台为角色授予「AI Chat」菜单'
        }, options));
    }

    function parseSseChunk(chunk) {
        const lines = chunk.split('\n').filter(line => line.startsWith('data:'));
        if (!lines.length) return null;
        const raw = lines.map(line => line.slice(5).trimStart()).join('\n');
        if (!raw) return null;
        try {
            return JSON.parse(raw);
        } catch (e) {
            return null;
        }
    }

    function toolLabel(raw) {
        if (!raw) return null;
        try {
            const parsed = JSON.parse(raw);
            if (parsed && parsed.name) return TOOL_LABELS[parsed.name] || parsed.name;
        } catch (e) {
            /* 不是 JSON 时按工具名处理 */
        }
        return TOOL_LABELS[raw] || null;
    }

    /* ==================== 消息渲染 ==================== */

    function appendUserMessage(text) {
        showEmpty(false);
        document.body.classList.add('is-conversing');
        const row = el('div', 'ai-row user');
        const content = el('div', 'ai-content');
        const bubble = el('div', 'ai-bubble');
        bubble.appendChild(el('div', 'ai-text', text));
        content.appendChild(bubble);
        row.appendChild(content);
        $('#messages').appendChild(row);
        scrollToBottom();
        return row;
    }

    function appendAssistantMessage(text) {
        showEmpty(false);
        document.body.classList.add('is-conversing');
        const row = el('div', 'ai-row assistant');
        row.appendChild(el('div', 'ai-avatar', 'AI'));
        const content = el('div', 'ai-content');
        const toolStatus = el('div', 'ai-tool-status');
        toolStatus.hidden = true;
        const bubble = el('div', 'ai-bubble');
        const textEl = el('div', 'ai-text');
        bubble.appendChild(textEl);
        if (text) renderMarkdownInto(textEl, text);
        const cards = el('div', 'ai-cards');
        content.appendChild(toolStatus);
        content.appendChild(bubble);
        content.appendChild(cards);
        row.appendChild(content);
        $('#messages').appendChild(row);
        scrollToBottom();
        return {row, content, bubble, toolStatus, textEl, cards};
    }

    /* 没有文字时收起气泡，只留工具卡片，避免空壳 */
    function syncBubble(assistant) {
        if (!assistant || !assistant.bubble) return;
        const typing = assistant.textEl.querySelector('.ai-typing');
        assistant.bubble.hidden = !typing && !assistant.textEl.textContent.trim();
    }

    function startTyping(textEl) {
        stopStreamRender(textEl);
        textEl.classList.remove('is-markdown', 'is-streaming');
        textEl._rawText = '';
        textEl._shown = 0;
        textEl._stableAt = 0;
        textEl._stableEl = null;
        textEl._tailEl = null;
        textEl._caretEl = null;
        textEl._announced = false;
        delete textEl.dataset.streamError;
        textEl.innerHTML = '<span class="ai-typing" aria-label="正在生成"><i></i><i></i><i></i></span>';
    }

    function stopTyping(textEl) {
        const typing = textEl.querySelector('.ai-typing');
        if (typing) typing.remove();
    }

    function stopStreamRender(textEl) {
        if (textEl._raf) {
            cancelAnimationFrame(textEl._raf);
            textEl._raf = 0;
        }
    }

    /* 流式输出按帧吐字：token 先入缓冲，避免每个 token 都重建 DOM 造成抖动 */
    function scheduleStreamFrame(textEl) {
        if (textEl._raf) return;
        const step = () => {
            textEl._raf = 0;
            const raw = String(textEl._rawText || '');
            const shown = Math.min(Number(textEl._shown || 0), raw.length);
            if (shown >= raw.length) {
                textEl._shown = raw.length;
                return;
            }
            const backlog = raw.length - shown;
            const next = Math.min(raw.length, shown + (backlog > 24 ? Math.ceil(backlog / 8) : (backlog > 4 ? 2 : 1)));
            textEl._shown = next;
            renderStreamSlice(textEl);
            scrollToBottom();
            textEl._raf = requestAnimationFrame(step);
        };
        textEl._raf = requestAnimationFrame(step);
    }

    /* 流式阶段的轻量预览：列表先显示圆点、标题先去掉井号，避免等整段结束才像样 */
    function streamPreview(text) {
        return String(text || '')
            .replace(/^([ \t]*)[-*+]\s+/gm, '$1• ')
            .replace(/^([ \t]*)#{1,6}\s+/gm, '$1');
    }

    /* 已完成的段落按 Markdown 渲染，正在生成的一段跟着光标逐字展开 */
    function renderStreamSlice(textEl) {
        const raw = String(textEl._rawText || '');
        const visible = raw.slice(0, Number(textEl._shown || 0));
        if (!textEl._stableEl) {
            textEl.classList.add('is-markdown', 'is-streaming');
            textEl.innerHTML = '';
            textEl._stableEl = el('div', 'ai-md-stable');
            textEl._tailEl = el('span', 'ai-md-tail');
            textEl._caretEl = el('span', 'ai-caret');
            textEl._caretEl.setAttribute('aria-hidden', 'true');
            textEl.appendChild(textEl._stableEl);
            textEl.appendChild(textEl._tailEl);
            textEl.appendChild(textEl._caretEl);
        }
        const blank = visible.lastIndexOf('\n\n');
        const stableAt = blank >= 0 ? blank + 2 : 0;
        if (stableAt > Number(textEl._stableAt || 0)) {
            textEl._stableEl.innerHTML = markdownToHtml(visible.slice(0, stableAt));
            textEl._stableAt = stableAt;
        }
        const tail = visible.slice(stableAt);
        textEl._tailEl.innerHTML = tail
            ? inlineMarkdown(esc(streamPreview(tail)))
            : '';
    }

    function waitForStream(textEl, timeout) {
        return new Promise(resolve => {
            const started = Date.now();
            const tick = () => {
                if (!textEl._raf || Number(textEl._shown || 0) >= String(textEl._rawText || '').length) {
                    resolve();
                } else if (Date.now() - started > timeout) {
                    resolve();
                } else {
                    setTimeout(tick, 50);
                }
            };
            tick();
        });
    }

    function appendToken(textEl, text) {
        stopTyping(textEl);
        const raw = String(textEl._rawText || '') + String(text || '');
        textEl._rawText = raw;
        if (raw.trim().startsWith('{')) {
            const extracted = extractLeadingError(raw);
            if (extracted) {
                stopStreamRender(textEl);
                const content = extracted.friendly + (extracted.rest ? '\n\n' + extracted.rest : '');
                textEl._rawText = content;
                textEl.textContent = content;
                textEl._stableEl = null;
                textEl._tailEl = null;
                textEl._caretEl = null;
                textEl.dataset.streamError = '1';
                const bubble = textEl.closest('.ai-bubble');
                if (bubble) bubble.classList.add('is-error');
                scrollToBottom();
                return;
            }
        }
        /* 用户要求减少动态时直接整段出现，不做逐字动画 */
        if (REDUCED_MOTION) {
            textEl._shown = raw.length;
            renderStreamSlice(textEl);
            scrollToBottom();
            return;
        }
        scheduleStreamFrame(textEl);
    }

    function appendRetryAction(assistant, text) {
        if (!assistant || !assistant.content) return;
        if (assistant.content.querySelector('[data-action="retry-send"]')) return;
        const actions = el('div', 'ai-tool-actions ai-retry-actions');
        const button = el('button', 'btn sm', '重新发送');
        button.type = 'button';
        button.dataset.action = 'retry-send';
        button.addEventListener('click', () => {
            const row = assistant.row;
            if (row && row.parentNode) row.remove();
            sendMessage(text, {appendUser: false});
        });
        actions.appendChild(button);
        assistant.content.appendChild(actions);
        updateJump();
    }

    /* ==================== 工具卡片 ==================== */

    /* 查询参数里指定了门店时，卡片打开后默认选中它 */
    function preferredVenueIdOf(rawArgs) {
        if (!rawArgs) return null;
        let args = rawArgs;
        if (typeof args === 'string') {
            try {
                args = JSON.parse(args);
            } catch (e) {
                return null;
            }
        }
        const query = args && (args.query || args);
        const value = query ? query.venueId : null;
        if (Array.isArray(value)) return value.length ? value[0] : null;
        return value === null || value === undefined || value === '' ? null : value;
    }

    function renderToolCalls(container, toolCalls, options) {
        let calls = toolCalls;
        if (typeof calls === 'string') {
            try {
                calls = JSON.parse(calls);
            } catch (e) {
                return;
            }
        }
        if (!Array.isArray(calls) || !calls.length) return;
        calls.forEach(call => {
            if (!call || !call.result) return;
            let payload = call.result;
            if (typeof payload === 'string') {
                try {
                    payload = JSON.parse(payload);
                } catch (e) {
                    return;
                }
            }
            if (!payload || payload.cardType === undefined || payload.cardType === null) return;
            const preferredVenueId = preferredVenueIdOf(call.args);
            renderPayload(container, payload, Object.assign({}, options || {}, {preferredVenueId}));
        });
    }

    function renderPayload(container, payload, options) {
        switch (payload.cardType) {
            case CARD_TYPE.PACKAGE_LIST:
                renderPackageList(container, payload, options);
                break;
            case CARD_TYPE.PACKAGE_DETAIL:
                renderPackageDetail(container, payload);
                break;
            case CARD_TYPE.ORDER_DRAFT:
                renderOrderDraft(container, payload, options);
                break;
            case CARD_TYPE.ORDER_LIST:
                renderOrderList(container, payload);
                break;
            case CARD_TYPE.USER_PACKAGE_LIST:
                renderUserPackageList(container, payload);
                break;
            case CARD_TYPE.ERROR:
                renderError(container, payload, options);
                break;
            default:
                break;
        }
    }

    function toolHead(title, tagText, tagClass) {
        const head = el('div', 'ai-tool-head');
        head.appendChild(el('strong', null, title));
        if (tagText) head.appendChild(el('span', 'tag tag-count ' + (tagClass || ''), tagText));
        return head;
    }

    function statusTag(text) {
        if (!text) return null;
        return el('span', 'tag ' + StudyOrder.statusClass(text), text);
    }

    /* 长列表卡：少量直接铺开，超过阈值收进卡片内滚动区；首批只渲染一部分，其余按需追加 */
    function listCard(title, items, unit, renderRow, options) {
        const opts = options || {};
        const card = el('div', 'ai-tool-card ai-list-card');
        card.appendChild(toolHead(title, items.length ? items.length + ' ' + unit : null));
        if (!items.length) {
            card.appendChild(el('div', 'ai-tool-meta', opts.emptyText || '暂无数据。'));
            return card;
        }

        const list = el('ul', 'ai-list');
        let shown = 0;
        const appendRows = end => {
            const stop = Math.min(items.length, end);
            for (let index = shown; index < stop; index++) {
                list.appendChild(renderRow(items[index], index));
            }
            shown = stop;
        };
        appendRows(LIST_RENDER_LIMIT);

        if (items.length <= LIST_SCROLL_THRESHOLD) {
            card.appendChild(list);
            return card;
        }

        const scroll = el('div', 'ai-list-scroll');
        scroll.tabIndex = 0;
        scroll.setAttribute('role', 'region');
        scroll.setAttribute('aria-label', title + '，共 ' + items.length + ' 条，可滚动查看');
        scroll.appendChild(list);
        card.appendChild(scroll);

        const foot = el('div', 'ai-list-foot');
        const footText = el('span');
        const more = el('button', 'ai-fold-toggle', '显示更多');
        more.type = 'button';
        more.addEventListener('click', () => {
            const firstNew = shown;
            appendRows(shown + LIST_RENDER_LIMIT);
            updateFoot();
            const row = list.children[firstNew];
            if (row) row.scrollIntoView({block: 'nearest'});
        });
        const updateFoot = () => {
            if (shown < items.length) {
                footText.textContent = '共 ' + items.length + ' 条，已显示 ' + shown + ' 条';
                more.hidden = false;
            } else {
                footText.textContent = '共 ' + items.length + ' 条 · 卡片内滚动查看';
                more.hidden = true;
            }
        };
        foot.append(footText, more);
        updateFoot();
        card.appendChild(foot);
        return card;
    }

    /* 详情卡：可用门店列表，点门店展开该门店可用区域 */
    function venueAreaBlock(venues) {
        const items = (Array.isArray(venues) ? venues : [])
            .filter(venue => venue && (venue.venueName || (venue.venueId !== null && venue.venueId !== undefined)));
        if (!items.length) return null;

        const block = el('div', 'ai-venue-areas is-detail');
        const head = el('div', 'ai-venue-areas-head');
        const label = el('span', 'ai-venues-label');
        label.appendChild(document.createTextNode('可用门店 '));
        label.appendChild(el('b', null, String(items.length)));
        label.appendChild(document.createTextNode(' 家'));
        head.appendChild(label);
        if (items.length > 6) head.appendChild(el('span', 'ai-venue-scroll-hint', '滚动查看'));
        block.appendChild(head);

        const rows = el('div', 'ai-venue-rows');
        block.appendChild(rows);

        items.forEach(venue => {
            const areaList = Array.isArray(venue.venueAreaList) ? venue.venueAreaList : [];
            const row = el('div', 'ai-venue-row');
            const headButton = el('button', 'ai-venue-row-head');
            headButton.type = 'button';
            const name = el('span', 'ai-venue-row-name', venue.venueName || ('门店 ' + venue.venueId));
            if (venue.venueAddress) name.title = venue.venueAddress;
            headButton.append(name, el('span', 'ai-venue-row-meta',
                areaList.length ? areaList.length + ' 个区域' : '暂无区域'));

            if (areaList.length) {
                const chevron = el('span', 'ai-venue-row-chevron', '›');
                chevron.setAttribute('aria-hidden', 'true');
                headButton.appendChild(chevron);
                const body = el('div', 'ai-venue-row-body');
                body.id = 'ai-venue-area-' + (++venueAreaSeq);
                body.hidden = true;
                const chips = el('div', 'ai-venue-area-chips');
                areaList.forEach(area => {
                    chips.appendChild(el('span', 'ai-venue-area-chip',
                        area.areaName || ('区域 ' + area.areaId)));
                });
                body.appendChild(chips);
                headButton.setAttribute('aria-expanded', 'false');
                headButton.setAttribute('aria-controls', body.id);
                headButton.addEventListener('click', () => {
                    const willOpen = body.hidden;
                    rows.querySelectorAll('.ai-venue-row').forEach(other => {
                        const otherHead = other.querySelector('.ai-venue-row-head');
                        const otherBody = other.querySelector('.ai-venue-row-body');
                        if (otherHead) otherHead.setAttribute('aria-expanded', 'false');
                        if (otherBody) otherBody.hidden = true;
                        other.classList.remove('is-open');
                    });
                    if (willOpen) {
                        body.hidden = false;
                        headButton.setAttribute('aria-expanded', 'true');
                        row.classList.add('is-open');
                    }
                });
                row.append(headButton, body);
            } else {
                headButton.disabled = true;
                headButton.classList.add('is-static');
                row.appendChild(headButton);
            }
            rows.appendChild(row);
        });
        return block;
    }

    function packageCard(item, index) {
        const card = el('article', 'ai-pkg-card');
        card.appendChild(el('span', 'ai-pkg-rank', String(index + 1).padStart(2, '0')));

        const main = el('div', 'ai-pkg-main');
        const title = el('div', 'ai-pkg-title');
        title.appendChild(el('span', 'ai-pkg-name', item.packageName || ('套餐 ' + item.packageId)));
        if (item.packageTypeStr) title.appendChild(el('span', 'ai-pkg-type', item.packageTypeStr));
        main.appendChild(title);

        const venueNames = (Array.isArray(item.venues) ? item.venues : [])
            .map(venue => venue && venue.venueName)
            .filter(Boolean);
        const venueLabel = venueNames.length > 2
            ? venueNames.slice(0, 2).join('、') + ' 等 ' + venueNames.length + ' 家'
            : venueNames.join('、');
        const facts = [];
        if (item.consumeUseNumDesc) facts.push('可用 ' + item.consumeUseNumDesc);
        if (item.maxPerBuyNum) facts.push('限购 ' + item.maxPerBuyNum + ' 份');
        if (facts.length || venueLabel || item.packageTypeStr) {
            const sub = el('div', 'ai-pkg-sub');
            if (item.packageTypeStr) sub.appendChild(el('span', 'ai-pkg-sub-type', item.packageTypeStr));
            if (item.packageTypeStr && facts.length) sub.appendChild(el('span', 'ai-pkg-sub-sep', ' · '));
            if (facts.length) sub.appendChild(el('span', null, facts.join(' · ')));
            if (venueLabel) sub.appendChild(el('span', 'ai-pkg-sub-venues', ' · ' + venueLabel));
            if (venueNames.length) sub.title = '可用门店：' + venueNames.join('、');
            main.appendChild(sub);
        }
        card.appendChild(main);

        const venuesCell = el('div', 'ai-pkg-venues', venueLabel || '—');
        if (venueNames.length) {
            venuesCell.title = '可用门店：' + venueNames.join('、');
        } else {
            venuesCell.classList.add('is-empty');
            venuesCell.title = '暂无可选门店';
        }
        card.appendChild(venuesCell);

        const hours = Number(item.totalHours);
        const priceValue = Number(item.price);
        const perhour = el('div', 'ai-pkg-perhour');
        perhour.appendChild(el('span', 'k', '每小时'));
        if (Number.isFinite(hours) && hours > 0 && Number.isFinite(priceValue)) {
            perhour.appendChild(el('span', 'v', fmtMoney(Math.round(priceValue / hours * 100) / 100) + '/时'));
        } else {
            perhour.appendChild(el('span', 'v is-empty', '—'));
            perhour.title = '按次计费，无法折算每小时价格';
        }
        card.appendChild(perhour);

        const price = el('div', 'ai-pkg-price');
        price.appendChild(el('span', 'sr-only', '售价'));
        price.appendChild(el('span', 'now', fmtMoney(item.price)));
        const original = Number(item.originalPrice);
        if (Number.isFinite(original) && Number.isFinite(priceValue) && original > priceValue) {
            price.appendChild(el('span', 'save', '省 ' + fmtMoney(original - priceValue)));
        }
        card.appendChild(price);

        const actions = el('div', 'ai-pkg-actions');
        const pick = el('button', 'btn primary sm', '选这个');
        pick.type = 'button';
        pick.dataset.action = 'pick-package';
        pick.dataset.packageId = item.packageId;
        pick.dataset.packageName = item.packageName || '';
        pick.setAttribute('aria-expanded', 'false');
        pick.setAttribute('aria-label', '选择' + (item.packageName || ('套餐 ' + item.packageId)));
        actions.appendChild(pick);
        const detail = el('button', 'btn sm', '详情');
        detail.type = 'button';
        detail.dataset.action = 'detail-package';
        detail.dataset.packageId = item.packageId;
        detail.setAttribute('aria-label', '查看' + (item.packageName || ('套餐 ' + item.packageId)) + '详情');
        actions.appendChild(detail);
        card.appendChild(actions);
        return card;
    }

    function renderPackageList(container, payload, options) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        if (!items.length) {
            renderError(container, {message: '没有找到符合条件的套餐，可以放宽预算或时长后再试。'}, options);
            return;
        }
        const preferredVenueId = options && options.preferredVenueId;
        items.forEach(item => {
            if (item && item.packageId !== null && item.packageId !== undefined) {
                const key = String(item.packageId);
                state.packageIndex[key] = item;
                if (preferredVenueId === null || preferredVenueId === undefined || preferredVenueId === '') {
                    delete state.packageVenueHint[key];
                } else {
                    state.packageVenueHint[key] = String(preferredVenueId);
                }
            }
        });
        const validPrices = items
            .map(item => Number(item.price))
            .filter(price => Number.isFinite(price));
        const perHours = items
            .map(item => {
                const hours = Number(item.totalHours);
                const price = Number(item.price);
                return Number.isFinite(hours) && hours > 0 && Number.isFinite(price) ? price / hours : null;
            })
            .filter(value => value !== null);
        const total = Number(payload.total) || items.length;
        const compact = items.length > PACKAGE_COMPACT_THRESHOLD;

        const card = el('div', 'ai-tool-card ai-pkg-panel' + (compact ? ' is-compact' : ''));
        card.dataset.preferredVenueId = preferredVenueId === null || preferredVenueId === undefined
            ? '' : String(preferredVenueId);
        const head = el('div', 'ai-pkg-summary');
        const summary = el('div', 'ai-pkg-summary-main');
        summary.appendChild(el('strong', null, '共 ' + total + ' 个候选'));
        const metaParts = [];
        if (validPrices.length) {
            const lowest = Math.min(...validPrices);
            const highest = Math.max(...validPrices);
            metaParts.push(highest > lowest
                ? '售价 ' + fmtMoney(lowest).replace(' 元', '') + '–' + fmtMoney(highest).replace(' 元', '') + ' 元'
                : '售价 ' + fmtMoney(lowest));
        }
        if (perHours.length) {
            metaParts.push('折合最低 ' + fmtMoney(Math.round(Math.min(...perHours) * 100) / 100) + '/时');
        }
        if (items.length > 1) metaParts.push('按售价从低到高');
        if (total > items.length) metaParts.push('已列出前 ' + items.length + ' 个');
        if (!metaParts.length) metaParts.push('点「选这个」继续');
        summary.appendChild(el('span', 'ai-pkg-summary-meta', metaParts.join(' · ')));
        head.appendChild(summary);
        card.appendChild(head);

        const table = el('div', 'ai-pkg-table');
        const columns = el('div', 'ai-pkg-head');
        columns.setAttribute('aria-hidden', 'true');
        columns.append(
            el('span', 'ai-pkg-head-rank', ''),
            el('span', null, '套餐'),
            el('span', null, '门店'),
            el('span', null, '每小时'),
            el('span', null, '售价'),
            el('span', null, '操作')
        );
        table.appendChild(columns);
        const list = el('div', 'ai-pkg-list');
        table.appendChild(list);
        items.forEach((item, index) => list.appendChild(packageCard(item, index)));
        card.appendChild(table);

        if (compact) {
            const footerText = total > items.length
                ? '共 ' + total + ' 个候选 · 缩小条件可看更多'
                : '共 ' + items.length + ' 个候选';
            card.appendChild(el('div', 'ai-pkg-footer', footerText));
        }
        container.appendChild(card);
    }

    function renderPackageDetail(container, payload) {
        const card = el('div', 'ai-tool-card');
        card.dataset.packageId = payload.packageId === null || payload.packageId === undefined
            ? '' : String(payload.packageId);
        if (payload.packageId !== null && payload.packageId !== undefined) {
            const key = String(payload.packageId);
            const existing = state.packageIndex[key] || {};
            state.packageIndex[key] = {
                packageId: payload.packageId,
                packageName: payload.packageName || existing.packageName,
                price: payload.price !== null && payload.price !== undefined ? payload.price : existing.price,
                maxPerBuyNum: payload.maxPerBuyNum !== null && payload.maxPerBuyNum !== undefined
                    ? payload.maxPerBuyNum : existing.maxPerBuyNum,
                venues: Array.isArray(payload.venues) && payload.venues.length
                    ? payload.venues : (existing.venues || [])
            };
        }
        const head = el('div', 'ai-tool-head');
        const titleMain = el('div', 'ai-card-title-main');
        titleMain.appendChild(el('span', 'ai-card-kicker', '套餐详情'));
        const title = el('div', 'ai-pkg-title');
        title.appendChild(el('span', 'ai-pkg-name', payload.packageName || ('套餐 ' + payload.packageId)));
        if (payload.packageTypeStr) title.appendChild(el('span', 'tag', payload.packageTypeStr));
        titleMain.appendChild(title);
        head.appendChild(titleMain);
        card.appendChild(head);

        const grid = el('div', 'ai-detail-grid');
        const rows = [
            ['可用时长', payload.consumeUseNumDesc],
            ['有效期', payload.validTimeDesc],
            ['可用时段', payload.settleHourDesc],
            ['限购', payload.maxPerBuyNum ? payload.maxPerBuyNum + ' 份' : null]
        ];
        rows.forEach(([label, value]) => {
            if (value === null || value === undefined || value === '') return;
            const item = el('div', 'ai-detail-item');
            item.appendChild(el('span', 'k', label));
            item.appendChild(el('span', 'v', value));
            grid.appendChild(item);
        });
        if (grid.children.length) card.appendChild(grid);

        const venueAreas = venueAreaBlock(payload.venues);
        if (venueAreas) card.appendChild(venueAreas);

        const descContent = StudyPackage.descContentHtml(payload.descPageContent);
        if (descContent) {
            const descBlock = el('div', 'rich-block ai-desc-rich');
            descBlock.appendChild(el('div', 'rich-block-title', '详情内容'));
            const descBody = el('div', 'rich-content');
            descBody.innerHTML = descContent;
            descBlock.appendChild(descBody);
            card.appendChild(descBlock);
        }

        const foot = el('div', 'ai-detail-foot');
        const price = el('div', 'ai-detail-price');
        price.appendChild(el('span', 'now', fmtMoney(payload.price)));
        if (payload.originalPrice && Number(payload.originalPrice) > Number(payload.price)) {
            price.appendChild(el('span', 'orig', '原价 ' + fmtMoney(payload.originalPrice)));
        }
        foot.appendChild(price);

        const actions = el('div', 'ai-tool-actions');
        const pick = el('button', 'btn primary sm', '选这个');
        pick.type = 'button';
        pick.dataset.action = 'pick-package';
        pick.dataset.packageId = payload.packageId;
        pick.dataset.packageName = payload.packageName || '';
        pick.setAttribute('aria-expanded', 'false');
        actions.appendChild(pick);
        foot.appendChild(actions);
        card.appendChild(foot);
        container.appendChild(card);
        return card;
    }

    function kvItem(label, value) {
        const item = el('div');
        item.appendChild(el('span', 'k', label));
        item.appendChild(el('span', 'v', value));
        return item;
    }

    function renderOrderDraft(container, payload, options) {
        const card = el('div', 'ai-tool-card draft-card ai-draft');
        card.dataset.draftId = payload.draftId || '';
        card.dataset.packageName = payload.packageName || '';
        card.dataset.purchaseNum = payload.purchaseNum || '';
        card.dataset.totalPrice = payload.totalPrice || '';
        if (options.history) card.classList.add('is-history');

        const head = el('div', 'ai-tool-head');
        const title = el('div', 'ai-draft-title');
        title.appendChild(el('span', 'ai-draft-step', '03'));
        title.appendChild(el('strong', null, '确认订单'));
        head.appendChild(title);
        head.appendChild(el('span', 'tag warn', '未下单'));
        card.appendChild(head);

        const kv = el('div', 'ai-draft-kv draft-kv');
        kv.appendChild(kvItem('套餐', payload.packageName || '—'));
        kv.appendChild(kvItem('门店', payload.venueName || '—'));
        kv.appendChild(kvItem('数量', (payload.purchaseNum || 1) + ' 份'));
        kv.appendChild(kvItem('单价', fmtMoney(payload.unitPrice)));
        card.appendChild(kv);

        const total = el('div', 'ai-draft-total');
        total.appendChild(el('span', null, '预计合计'));
        total.appendChild(el('strong', null, fmtMoney(payload.totalPrice)));
        card.appendChild(total);

        card.appendChild(el('div', 'ai-tool-meta draft-hint', '点击确认后才会真正创建订单；订单创建后请到微信小程序支付。'));

        const actions = el('div', 'ai-tool-actions');
        const button = el('button', 'btn primary sm', '确认下单');
        button.type = 'button';
        button.dataset.action = 'confirm-draft';
        actions.appendChild(button);
        card.appendChild(actions);

        const result = el('div', 'draft-result ai-draft-result');
        result.hidden = true;
        card.appendChild(result);
        container.appendChild(card);
        return card;
    }

    function renderOrderList(container, payload) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        const card = listCard('我的订单', items, '笔', item => {
            const li = el('li');
            const main = el('div', 'li-main');
            const title = el('div', 'li-title', item.packageName || '套餐');
            title.title = title.textContent;
            main.appendChild(title);
            const orderNumber = el('span', 'li-sub', item.orderNumber || '—');
            orderNumber.title = orderNumber.textContent;
            main.appendChild(orderNumber);
            li.appendChild(main);
            const right = el('div', 'li-right');
            right.appendChild(el('div', 'li-money', fmtMoney(item.payPrice)));
            const tag = statusTag(item.payStateStr);
            if (tag) right.appendChild(tag);
            if (item.createTimeStr) right.appendChild(el('span', 'li-sub', item.createTimeStr));
            li.appendChild(right);
            return li;
        }, {emptyText: '当前执行身份暂无订单。'});
        container.appendChild(card);
    }

    function renderUserPackageList(container, payload) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        const card = listCard('我的已购套餐', items, '个', item => {
            const li = el('li');
            const main = el('div', 'li-main');
            const title = el('div', 'li-title', item.packageName || '套餐');
            title.title = title.textContent;
            main.appendChild(title);
            const rest = [];
            if (item.restNum !== null && item.restNum !== undefined) rest.push('剩余 ' + item.restNum + ' 次');
            if (item.restTimeStr) rest.push('剩余 ' + item.restTimeStr);
            if (item.useExpiryDate) rest.push('有效期至 ' + item.useExpiryDate);
            const sub = el('span', 'li-sub', rest.join(' · ') || '—');
            sub.title = sub.textContent;
            main.appendChild(sub);
            li.appendChild(main);
            const right = el('div', 'li-right');
            const tag = statusTag(item.showStatusDesc);
            if (tag) right.appendChild(tag);
            li.appendChild(right);
            return li;
        }, {emptyText: '当前执行身份暂无已购套餐。'});
        container.appendChild(card);
    }

    function renderError(container, payload, options) {
        const card = el('div', 'ai-tool-card ai-error-card');
        const head = el('div', 'ai-tool-head');
        const title = el('div', 'ai-card-title-main');
        title.appendChild(el('span', 'ai-card-kicker', '工具结果'));
        title.appendChild(el('strong', null, '这次没有完成'));
        head.appendChild(title);
        head.appendChild(el('span', 'tag err', '未完成'));
        card.appendChild(head);
        card.appendChild(el('div', 'ai-error-message', payload.message || '工具执行失败'));
        if (options && options.retryText) {
            const actions = el('div', 'ai-tool-actions');
            const button = el('button', 'btn sm', '重试');
            button.type = 'button';
            button.addEventListener('click', () => sendMessage(options.retryText));
            actions.appendChild(button);
            card.appendChild(actions);
        }
        container.appendChild(card);
    }

    /* ==================== 草稿激活与确认 ==================== */

    function settleButton(button) {
        if (!button) return;
        delete button.dataset.busy;
        delete button.dataset.text;
    }

    function setDraftTag(card, text, kind) {
        const tag = card.querySelector('.ai-tool-head .tag');
        if (!tag) return;
        tag.className = 'tag ' + (kind || '');
        tag.textContent = text;
    }

    function setDraftTitle(card, text) {
        const title = card.querySelector('.ai-tool-head strong');
        if (title) title.textContent = text;
    }

    function deactivateDrafts(note) {
        $$('.draft-card').forEach(card => {
            if (card.classList.contains('is-confirmed')) return;
            card.classList.add('is-history');
            const btn = card.querySelector('[data-action="confirm-draft"]');
            if (btn) {
                settleButton(btn);
                btn.disabled = true;
                btn.textContent = '历史草稿';
            }
            setDraftTag(card, '历史草稿', 'pause');
            const hint = card.querySelector('.draft-hint');
            if (hint) hint.hidden = true;
            if (note) {
                const result = card.querySelector('.draft-result');
                if (result) {
                    result.hidden = false;
                    result.className = 'draft-result ai-draft-result err';
                    result.textContent = note;
                }
            }
        });
    }

    async function activateLatestDraft() {
        const cards = $$('.draft-card');
        if (!cards.length) return;
        cards.forEach(card => {
            if (card.classList.contains('is-confirmed')) return;
            card.classList.add('is-history');
            const btn = card.querySelector('[data-action="confirm-draft"]');
            if (btn) {
                settleButton(btn);
                btn.disabled = true;
                btn.textContent = '历史草稿';
            }
            setDraftTag(card, '历史草稿', 'pause');
        });
        const last = cards[cards.length - 1];
        if (last.classList.contains('is-confirmed')) return;
        const draftId = last.dataset.draftId;
        if (!draftId) return;
        try {
            const status = await api('ai-assistant/order/draft/' + encodeURIComponent(draftId));
            if (!status) return;
            if (status.status === DRAFT_STATUS.VALID) {
                last.classList.remove('is-history');
                const btn = last.querySelector('[data-action="confirm-draft"]');
                if (btn) {
                    settleButton(btn);
                    btn.disabled = false;
                    btn.textContent = '确认下单';
                }
                setDraftTag(last, '未下单', 'warn');
            } else if (status.status === DRAFT_STATUS.CONFIRMED) {
                markDraftConfirmed(last, status.order);
            } else {
                markDraftExpired(last);
            }
        } catch (e) {
            /* 状态查询失败时保持禁用，避免误点 */
        }
    }

    function markDraftConfirmed(card, order) {
        card.classList.add('is-history', 'is-confirmed');
        const button = card.querySelector('[data-action="confirm-draft"]');
        if (button) {
            settleButton(button);
            button.disabled = true;
            button.textContent = '已下单';
        }
        setDraftTitle(card, '订单已创建');
        setDraftTag(card, '已下单', 'ok');
        const hint = card.querySelector('.draft-hint');
        if (hint) hint.hidden = true;
        const result = card.querySelector('.draft-result');
        if (!result) return;
        result.hidden = false;
        result.className = 'draft-result ai-draft-result';
        const number = order && (order.orderNumber || order.userOrderId || order.orderId || order.id);
        result.textContent = '订单已创建' + (number ? ' · 订单号 ' + number : '')
            + (order && order.payPrice !== null && order.payPrice !== undefined ? ' · 应付 ' + fmtMoney(order.payPrice) : '')
            + '。请到微信小程序「我的订单」完成支付。';
    }

    function markDraftExpired(card) {
        card.classList.add('is-history');
        const button = card.querySelector('[data-action="confirm-draft"]');
        if (button) {
            settleButton(button);
            button.disabled = true;
            button.textContent = '草稿已失效';
        }
        setDraftTitle(card, '订单草稿已失效');
        setDraftTag(card, '已失效', 'err');
        const hint = card.querySelector('.draft-hint');
        if (hint) hint.hidden = true;
        const result = card.querySelector('.draft-result');
        if (result) {
            result.hidden = false;
            result.className = 'draft-result ai-draft-result err';
            result.textContent = '草稿已过期或套餐信息已变化，请重新让 AI 报价。';
        }
    }

    async function confirmDraft(card) {
        if (state.streaming) {
            toast('请等待当前回答结束', false);
            return;
        }
        const draftId = card.dataset.draftId;
        const packageName = card.dataset.packageName || '该套餐';
        const purchaseNum = card.dataset.purchaseNum || '1';
        const totalPrice = card.dataset.totalPrice;
        if (!draftId) return;

        const ok = await studyConfirm(
            '确认购买「' + packageName + '」' + purchaseNum
            + ' 份，预计合计 ' + fmtMoney(totalPrice) + '？确认后会创建待支付订单。',
            {title: '确认下单', okText: '确认下单'}
        );
        if (!ok) return;

        const button = card.querySelector('[data-action="confirm-draft"]');
        const restore = setBusy(button, '下单中…');
        try {
            const result = await api('ai-assistant/order/confirm', {
                method: 'POST',
                body: {draftId}
            });
            markDraftConfirmed(card, result);
            toast('订单已创建，请到小程序支付');
        } catch (e) {
            const message = e.message || '下单失败，请重新生成草稿';
            /* 只有草稿真正过期或身份变化才禁用卡片；处理中/网络错误允许用户重试 */
            if (/过期|身份已变化|已失效/.test(message)) {
                markDraftExpired(card);
            }
            toast(message, false);
        } finally {
            if (!card.classList.contains('is-confirmed') && !card.classList.contains('is-history')) restore();
        }
    }

    /* ==================== 卡片内下单设置 ==================== */
    /* 选套餐后的门店、数量、草稿全部本地完成，不再让每次点击都等一轮模型回答 */

    function packageItemOf(packageId) {
        return state.packageIndex[String(packageId)] || null;
    }

    function closeActiveStep(restoreFocus) {
        const active = state.activeStep;
        if (!active) return;
        state.activeStep = null;
        if (active.host) active.host.classList.remove('is-stepping');
        if (active.trigger) {
            active.trigger.setAttribute('aria-expanded', 'false');
            active.trigger.removeAttribute('aria-controls');
        }
        if (active.panel && active.panel.parentNode) active.panel.remove();
        if (restoreFocus && active.trigger && active.trigger.isConnected) {
            try {
                active.trigger.focus({preventScroll: true});
            } catch (e) {
                active.trigger.focus();
            }
        }
    }

    function stepMaxOf(item) {
        const max = Number(item && item.maxPerBuyNum);
        return Number.isFinite(max) && max > 0 ? Math.floor(max) : 99;
    }

    function stepQtyOf(panel, item) {
        const input = panel.querySelector('.ai-qty-input');
        const raw = input ? Number(input.value) : 1;
        const value = Number.isFinite(raw) ? Math.floor(raw) : 1;
        return Math.min(stepMaxOf(item), Math.max(1, value));
    }

    function stepVenueOf(panel) {
        const checked = panel.querySelector('input[name="ai-step-venue"]:checked');
        return checked ? checked.value : '';
    }

    function stepSetError(panel, message) {
        const box = panel.querySelector('.ai-step-error');
        if (!box) return;
        box.hidden = !message;
        box.textContent = message || '';
    }

    function stepUpdateTotal(panel, item) {
        const value = panel.querySelector('.ai-step-total strong');
        if (!value) return;
        const price = Number(item && item.price);
        const qty = stepQtyOf(panel, item);
        value.textContent = Number.isFinite(price) ? fmtMoney(price * qty) : '以下单为准';
    }

    function stepUpdateSubmit(panel, item) {
        const button = panel.querySelector('[data-action="create-draft"]');
        if (!button) return;
        const venues = Array.isArray(item.venues) ? item.venues : [];
        const needVenue = venues.length > 1 && !stepVenueOf(panel);
        button.disabled = venues.length === 0 || needVenue;
        const hint = panel.querySelector('.ai-step-submit-hint');
        if (hint) {
            hint.textContent = venues.length === 0
                ? '暂无可选门店'
                : (needVenue ? '先选择门店' : '草稿生成后仍需确认');
        }
    }

    function stepSetQty(panel, item, next) {
        const input = panel.querySelector('.ai-qty-input');
        const value = Math.min(stepMaxOf(item), Math.max(1, Number(next) || 1));
        if (input) input.value = String(value);
        stepUpdateTotal(panel, item);
    }

    function stepRenderVenues(panel, item, selected) {
        const box = panel.querySelector('.ai-venue-options');
        if (!box) return;
        const venues = (Array.isArray(item.venues) ? item.venues : [])
            .filter(venue => venue && venue.venueId !== null && venue.venueId !== undefined);
        box.innerHTML = '';
        if (!venues.length) {
            box.appendChild(el('p', 'ai-step-empty', '该套餐暂无可选门店，请换一个套餐或联系运营。'));
            stepUpdateSubmit(panel, item);
            return;
        }
        const preferred = selected === null || selected === undefined || selected === ''
            ? (panel._preferredVenueId || '') : String(selected);
        venues.forEach(venue => {
            const label = el('label', 'ai-venue-option');
            const radio = document.createElement('input');
            radio.type = 'radio';
            radio.name = 'ai-step-venue';
            radio.value = String(venue.venueId);
            radio.checked = preferred ? String(venue.venueId) === preferred : venues.length === 1;
            label.classList.toggle('is-selected', radio.checked);
            const body = el('span', 'ai-venue-body');
            body.appendChild(el('span', 'ai-venue-name', venue.venueName || ('门店 ' + venue.venueId)));
            if (venue.venueAddress) body.appendChild(el('span', 'ai-venue-addr', venue.venueAddress));
            label.append(radio, body);
            radio.addEventListener('change', () => {
                box.querySelectorAll('.ai-venue-option').forEach(option => {
                    const input = option.querySelector('input');
                    option.classList.toggle('is-selected', !!(input && input.checked));
                });
                stepSetError(panel, '');
                stepUpdateSubmit(panel, item);
            });
            box.appendChild(label);
        });
        const count = panel.querySelector('.ai-step-venue-count');
        if (count) {
            count.textContent = venues.length > 6
                ? venues.length + ' 家 · 滚动选择'
                : venues.length + ' 家';
        }
        stepUpdateSubmit(panel, item);
    }

    /* 详情补全后只改地址，不重建单选项，避免把焦点从用户手里拿走 */
    function stepSyncVenues(panel, item, selected) {
        const current = Array.from(panel.querySelectorAll('.ai-venue-option input'))
            .map(input => input.value);
        const venues = (Array.isArray(item.venues) ? item.venues : [])
            .filter(venue => venue && venue.venueId !== null && venue.venueId !== undefined);
        const next = venues.map(venue => String(venue.venueId));
        const same = current.length === next.length && current.every((id, index) => id === next[index]);
        if (!same) {
            stepRenderVenues(panel, item, selected);
            return;
        }
        panel.querySelectorAll('.ai-venue-option').forEach(option => {
            const input = option.querySelector('input');
            const body = option.querySelector('.ai-venue-body');
            if (!body) return;
            const venue = venues.find(candidate => String(candidate.venueId) === (input ? input.value : ''));
            let address = body.querySelector('.ai-venue-addr');
            if (venue && venue.venueAddress) {
                if (!address) {
                    address = el('span', 'ai-venue-addr');
                    body.appendChild(address);
                }
                address.textContent = venue.venueAddress;
            } else if (address) {
                address.remove();
            }
        });
        stepUpdateSubmit(panel, item);
    }

    /* 门店多时把选中的那家滚到可视区，避免用户以为没选中 */
    function stepRevealVenue(panel) {
        const checked = panel.querySelector('input[name="ai-step-venue"]:checked');
        if (!checked) return;
        const option = checked.closest('.ai-venue-option');
        if (option) option.scrollIntoView({block: 'nearest', behavior: 'auto'});
    }

    function stepBuildPanel(item, preferredVenueId) {
        const panel = el('div', 'ai-step-panel');
        panel._preferredVenueId = preferredVenueId === null || preferredVenueId === undefined
            ? '' : String(preferredVenueId);
        panel.setAttribute('role', 'group');
        panel.setAttribute('aria-label', '下单设置');

        const head = el('div', 'ai-step-head');
        const title = el('div', 'ai-step-title');
        title.appendChild(el('span', 'ai-step-no', '02'));
        title.appendChild(el('strong', null, '选择门店与数量'));
        head.appendChild(title);
        const close = el('button', 'ai-step-close', '收起');
        close.type = 'button';
        close.setAttribute('aria-label', '收起下单设置');
        close.addEventListener('click', () => closeActiveStep(true));
        head.appendChild(close);
        panel.appendChild(head);

        const venueBlock = el('div', 'ai-step-block');
        const venueLabel = el('div', 'ai-step-label');
        venueLabel.appendChild(document.createTextNode('门店'));
        venueLabel.appendChild(el('span', 'ai-step-venue-count', '—'));
        venueBlock.appendChild(venueLabel);
        const options = el('div', 'ai-venue-options');
        options.setAttribute('role', 'radiogroup');
        options.setAttribute('aria-label', '选择门店');
        venueBlock.appendChild(options);
        panel.appendChild(venueBlock);

        const qtyBlock = el('div', 'ai-step-block');
        const qtyLabel = el('div', 'ai-step-label');
        qtyLabel.appendChild(document.createTextNode('数量'));
        const limit = Number(item.maxPerBuyNum);
        qtyLabel.appendChild(el('span', 'ai-step-qty-limit',
            Number.isFinite(limit) && limit > 0 ? '限购 ' + limit + ' 份' : ''));
        qtyBlock.appendChild(qtyLabel);
        const qty = el('div', 'ai-qty');
        const minus = el('button', 'ai-qty-btn', '−');
        minus.type = 'button';
        minus.setAttribute('aria-label', '减少一份');
        const input = document.createElement('input');
        input.type = 'number';
        input.className = 'ai-qty-input';
        input.min = '1';
        input.max = String(stepMaxOf(item));
        input.step = '1';
        input.value = '1';
        input.setAttribute('inputmode', 'numeric');
        input.setAttribute('aria-label', '购买数量');
        const plus = el('button', 'ai-qty-btn', '+');
        plus.type = 'button';
        plus.setAttribute('aria-label', '增加一份');
        minus.addEventListener('click', () => stepSetQty(panel, item, stepQtyOf(panel, item) - 1));
        plus.addEventListener('click', () => stepSetQty(panel, item, stepQtyOf(panel, item) + 1));
        input.addEventListener('input', () => {
            const raw = Number(input.value);
            if (Number.isFinite(raw) && raw > stepMaxOf(item)) input.value = String(stepMaxOf(item));
            stepUpdateTotal(panel, item);
        });
        input.addEventListener('blur', () => stepSetQty(panel, item, stepQtyOf(panel, item)));
        qty.append(minus, input, plus);
        qtyBlock.appendChild(qty);
        panel.appendChild(qtyBlock);

        const total = el('div', 'ai-step-total');
        total.appendChild(el('span', null, '预计合计'));
        total.appendChild(el('strong', null, '—'));
        panel.appendChild(total);

        const actions = el('div', 'ai-step-actions');
        const submit = el('button', 'btn primary', '生成订单草稿');
        submit.type = 'button';
        submit.dataset.action = 'create-draft';
        submit.addEventListener('click', () => stepSubmitDraft(panel, item));
        actions.append(submit, el('span', 'ai-step-submit-hint', '草稿生成后仍需确认'));
        panel.appendChild(actions);

        const error = el('div', 'ai-step-error');
        error.hidden = true;
        error.setAttribute('role', 'alert');
        panel.appendChild(error);

        stepRenderVenues(panel, item, panel._preferredVenueId);
        stepUpdateTotal(panel, item);
        return panel;
    }

    function openPackageStep(button) {
        const packageId = button.dataset.packageId;
        const item = packageItemOf(packageId);
        if (!item) {
            const name = button.dataset.packageName || '';
            sendMessage('我选套餐 ' + packageId + (name ? '（' + name + '）' : '') + '，请继续下一步');
            return;
        }
        closeActiveStep(false);
        const host = button.closest('.ai-pkg-card') || button.closest('.ai-tool-card');
        if (!host) return;
        const listPanel = host.closest('.ai-pkg-panel');
        const preferredVenueId = listPanel
            ? (listPanel.dataset.preferredVenueId || '')
            : (state.packageVenueHint[String(packageId)] || '');
        const panel = stepBuildPanel(item, preferredVenueId);
        panel.id = 'ai-step-' + packageId;
        host.appendChild(panel);
        host.classList.add('is-stepping');
        button.setAttribute('aria-expanded', 'true');
        button.setAttribute('aria-controls', panel.id);
        state.activeStep = {packageId: String(packageId), panel, trigger: button, host};
        if (!REDUCED_MOTION) panel.scrollIntoView({block: 'nearest', behavior: 'smooth'});
        setTimeout(() => {
            if (!panel.isConnected) return;
            const radios = panel.querySelectorAll('input[name="ai-step-venue"]');
            const checked = panel.querySelector('input[name="ai-step-venue"]:checked');
            const target = radios.length > 1
                ? (checked || radios[0])
                : panel.querySelector('.ai-qty-input');
            if (target) {
                try {
                    target.focus({preventScroll: true});
                } catch (e) {
                    target.focus();
                }
            }
            stepRevealVenue(panel);
        }, 30);
        /* 列表项没有门店或缺少地址时补一次详情；失败不阻断下单 */
        const knownVenues = Array.isArray(item.venues) ? item.venues : [];
        if (!knownVenues.length || !knownVenues.every(venue => venue && venue.venueAddress)) {
            api('package/v2/detail/' + encodeURIComponent(packageId)).then(detail => {
                if (!detail || !panel.isConnected) return;
                item.venues = (Array.isArray(detail.venueList) ? detail.venueList : []).map(venue => ({
                    venueId: venue.id,
                    venueName: venue.venueName,
                    venueAddress: venue.venueAddress,
                    venueAreaList: (Array.isArray(venue.venueAreaList) ? venue.venueAreaList : []).map(area => ({
                        areaId: area.id,
                        areaName: area.areaName
                    }))
                }));
                if (detail.packageAccountPriceYuan !== null && detail.packageAccountPriceYuan !== undefined) {
                    item.price = detail.packageAccountPriceYuan;
                }
                if (detail.maxPerBuyNum !== null && detail.maxPerBuyNum !== undefined) {
                    item.maxPerBuyNum = detail.maxPerBuyNum;
                }
                if (state.activeStep && state.activeStep.panel === panel) {
                    const input = panel.querySelector('.ai-qty-input');
                    if (input) input.max = String(stepMaxOf(item));
                    const limit = panel.querySelector('.ai-step-qty-limit');
                    if (limit) {
                        const max = Number(item.maxPerBuyNum);
                        limit.textContent = Number.isFinite(max) && max > 0 ? '限购 ' + max + ' 份' : '';
                    }
                    stepSyncVenues(panel, item, stepVenueOf(panel) || panel._preferredVenueId || '');
                    stepSetQty(panel, item, stepQtyOf(panel, item));
                    stepRevealVenue(panel);
                }
            }).catch(() => {
                /* 地址补全失败时保留列表里的门店名，继续允许生成草稿 */
            });
        }
    }

    async function stepSubmitDraft(panel, item) {
        const venueId = stepVenueOf(panel);
        if (!venueId) {
            stepSetError(panel, '请先选择门店');
            return;
        }
        const purchaseNum = stepQtyOf(panel, item);
        const button = panel.querySelector('[data-action="create-draft"]');
        const restore = setBusy(button, '生成中…');
        stepSetError(panel, '');
        try {
            const payload = await api('ai-assistant/order/draft', {
                method: 'POST',
                body: {
                    packageId: item.packageId,
                    venueId: Number(venueId),
                    purchaseNum
                }
            });
            if (!payload || !payload.draftId) throw new Error('草稿生成失败，请重试');
            const cards = panel.closest('.ai-cards');
            closeActiveStep(false);
            if (!cards) {
                toast('草稿已生成，但卡片未能显示，请刷新后重试', false);
                return;
            }
            const draftCard = renderOrderDraft(cards, payload, {});
            /* 新草稿成为唯一可确认的卡片，旧草稿只留记录 */
            $$('.draft-card').forEach(card => {
                if (card === draftCard || card.classList.contains('is-confirmed')) return;
                card.classList.add('is-history');
                const oldButton = card.querySelector('[data-action="confirm-draft"]');
                if (oldButton) {
                    settleButton(oldButton);
                    oldButton.disabled = true;
                    oldButton.textContent = '历史草稿';
                }
                setDraftTag(card, '历史草稿', 'pause');
                const hint = card.querySelector('.draft-hint');
                if (hint) hint.hidden = true;
            });
            if (draftCard) {
                draftCard.scrollIntoView({block: 'nearest', behavior: REDUCED_MOTION ? 'auto' : 'smooth'});
                const confirm = draftCard.querySelector('[data-action="confirm-draft"]');
                if (confirm) {
                    try {
                        confirm.focus({preventScroll: true});
                    } catch (e) {
                        confirm.focus();
                    }
                }
            }
            setComposerStatus('订单草稿已生成，请在卡片中确认下单');
            toast('已生成订单草稿');
        } catch (e) {
            stepSetError(panel, e.message || '生成草稿失败，请重试');
            toast(e.message || '生成草稿失败', false);
        } finally {
            restore();
        }
    }

    async function loadPackageDetail(button) {
        const packageId = button.dataset.packageId;
        const cards = button.closest('.ai-cards');
        if (!packageId || !cards) return;
        const existing = cards.querySelector('.ai-tool-card[data-package-id="' + packageId + '"]');
        if (existing) {
            existing.scrollIntoView({block: 'nearest', behavior: REDUCED_MOTION ? 'auto' : 'smooth'});
            return;
        }
        const restore = setBusy(button, '读取中…');
        try {
            const detail = await api('package/v2/detail/' + encodeURIComponent(packageId));
            if (!detail || detail.id === null || detail.id === undefined) throw new Error('套餐详情为空');
            const card = renderPackageDetail(cards, {
                cardType: CARD_TYPE.PACKAGE_DETAIL,
                packageId: detail.id,
                packageName: detail.packageName,
                packageType: detail.packageType,
                packageTypeStr: detail.packageTypeStr,
                consumeUseNumDesc: detail.consumeUseNumDesc,
                validTimeDesc: detail.validTimeDesc,
                settleHourDesc: detail.settleHourDesc,
                price: detail.packageAccountPriceYuan,
                originalPrice: detail.originalPriceYuan,
                maxPerBuyNum: detail.maxPerBuyNum,
                descPageContent: detail.descPageContent,
                venues: (Array.isArray(detail.venueList) ? detail.venueList : []).map(venue => ({
                    venueId: venue.id,
                    venueName: venue.venueName,
                    venueAddress: venue.venueAddress,
                    venueAreaList: (Array.isArray(venue.venueAreaList) ? venue.venueAreaList : []).map(area => ({
                        areaId: area.id,
                        areaName: area.areaName
                    }))
                }))
            });
            if (card) card.scrollIntoView({block: 'nearest', behavior: REDUCED_MOTION ? 'auto' : 'smooth'});
        } catch (e) {
            toast(e.message || '读取套餐详情失败', false);
        } finally {
            restore();
        }
    }

    /* ==================== 发送与流式接收 ==================== */

    async function sendMessage(rawText, options) {
        const opts = options || {};
        const text = String(rawText || '').trim().slice(0, 500);
        if (!text) return;
        if (state.streaming) {
            toast('请等待当前回答结束', false);
            return;
        }
        if (!state.ready || !state.chatId) {
            toast('对话尚未就绪，请稍后重试', false);
            return;
        }
        closeActiveStep(false);

        const draftCountBefore = $$('.draft-card').length;
        state.lastSentText = text;
        if (opts.appendUser !== false) appendUserMessage(text);
        $('#input').value = '';
        autoGrow();
        updateCharCount();
        setBusyState(true);
        setStatus('思考中', 'warn');
        setComposerStatus('正在发送');
        const assistant = appendAssistantMessage('');
        startTyping(assistant.textEl);
        scrollToBottom(true);
        $('#messages').setAttribute('aria-busy', 'true');

        const url = new URL('erupt-api/ai/chat/send', BASE);
        url.searchParams.set('chatId', state.chatId);
        url.searchParams.set('message', text);
        url.searchParams.set('autoToolCall', 'true');

        state.abortController = new AbortController();
        let streamAborted = false;
        try {
            const res = await fetch(url, {headers: {token: TOKEN}, signal: state.abortController.signal});
            if (res.status === 401) {
                try {
                    parent.location.reload();
                } catch (e) {
                    location.reload();
                }
                throw new Error('登录已失效');
            }
            if (res.status === 403) throw new Error('无权限：请在后台为角色授予「AI Chat」菜单');
            if (!res.ok || !res.body) {
                const errorBody = await res.json().catch(() => null);
                throw new Error((errorBody && (errorBody.message || errorBody.error)) || ('服务异常 ' + res.status));
            }

            const reader = res.body.getReader();
            const decoder = new TextDecoder();
            let buffer = '';

            while (true) {
                const {value, done} = await reader.read();
                if (done) break;
                buffer += decoder.decode(value, {stream: true});
                buffer = buffer.replace(/\r\n/g, '\n');
                let boundary;
                while ((boundary = buffer.indexOf('\n\n')) >= 0) {
                    const chunk = buffer.slice(0, boundary);
                    buffer = buffer.slice(boundary + 2);
                    const body = parseSseChunk(chunk);
                    if (!body) continue;
                    if (body.event === 'TOKEN') {
                        if (body.data) {
                            appendToken(assistant.textEl, body.data);
                            /* 状态只在第一个 token 时更新，避免每个 token 都改 DOM 触发重排 */
                            if (!assistant.textEl._announced) {
                                assistant.textEl._announced = true;
                                setStatus('生成中', 'warn');
                                setComposerStatus('正在生成回答');
                            }
                        }
                    } else if (body.event === 'CALL') {
                        const label = toolLabel(body.data);
                        assistant.toolStatus.hidden = false;
                        assistant.toolStatus.textContent = label ? ('正在' + label + '…') : '正在调用工具…';
                        setStatus(label || '调用工具', 'warn');
                        scrollToBottom();
                    } else if (body.event === 'DONE') {
                        assistant.toolStatus.hidden = true;
                    }
                }
            }
        } catch (e) {
            stopTyping(assistant.textEl);
            stopStreamRender(assistant.textEl);
            if (e && e.name === 'AbortError') {
                streamAborted = true;
                if (!assistant.textEl.textContent.trim()) {
                    assistant.textEl.textContent = '已停止生成';
                }
                setStatus('已停止', 'pause');
                setComposerStatus('已停止生成');
            } else {
                const message = friendlyErrorMessage(e.message) || '请稍后重试';
                const partial = assistant.textEl._rawText || assistant.textEl.textContent;
                const composed = (partial.trim() ? partial + '\n\n' : '') + '请求失败：' + message;
                assistant.textEl._rawText = composed;
                assistant.textEl.textContent = composed;
                assistant.textEl._stableEl = null;
                assistant.textEl._tailEl = null;
                assistant.textEl._caretEl = null;
                assistant.bubble.classList.add('is-error');
                setStatus('出错了', 'err');
                setComposerStatus('发送失败，请重试');
                toast(message, false);
                appendRetryAction(assistant, text);
            }
        } finally {
            stopTyping(assistant.textEl);
            state.abortController = null;
            assistant.toolStatus.hidden = true;
            /* 让逐字动画把剩余缓冲吐完，再整体切到 Markdown，避免最后一下跳字 */
            if (!streamAborted && !assistant.textEl.dataset.streamError) {
                await waitForStream(assistant.textEl, 1200);
            }
            stopStreamRender(assistant.textEl);
            assistant.textEl.classList.remove('is-streaming');
            setBusyState(false);
            const status = $('#chatStatus').textContent;
            if (status !== '已停止' && status !== '出错了') {
                setStatus('待命');
                setComposerStatus('回答已完成');
            }
            focusInput();
            await attachLatestCards(assistant, draftCountBefore, text);
            const rawText = assistant.textEl._rawText || assistant.textEl.textContent;
            if (!assistant.textEl.dataset.streamError && rawText.trim()) {
                renderMarkdownInto(assistant.textEl, rawText);
            }
            syncBubble(assistant);
            $('#messages').setAttribute('aria-busy', 'false');
        }
    }

    function sleep(ms) {
        return new Promise(resolve => setTimeout(resolve, ms));
    }

    async function attachLatestCards(assistant, minDraftCount, sentText) {
        const chatId = state.chatId;
        if (!chatId) return;
        try {
            let userMessage = null;
            let latest = null;
            /* SSE 结束时服务端事务可能尚未提交，短轮询等待本轮模型消息落库 */
            for (let attempt = 0; attempt < 5; attempt++) {
                const messages = await aiChatApi('messages', {
                    query: {chatId, size: 6, index: 1}
                });
                if (Array.isArray(messages) && messages.length) {
                    userMessage = messages.find(message => message.senderType === 'USER'
                        && message.content === (sentText || state.lastSentText));
                    latest = userMessage
                        ? messages.find(message => message.senderType === 'MODEL'
                            && Number(message.id) > Number(userMessage.id))
                        : null;
                    if (latest) break;
                }
                await sleep(120 * (attempt + 1));
            }
            if (!latest) return;
            if (latest.content && !assistant.textEl.textContent.trim()) {
                renderMarkdownInto(assistant.textEl, latest.content);
            }
            syncBubble(assistant);
            if (latest.toolCalls) {
                assistant.cards.innerHTML = '';
                renderToolCalls(assistant.cards, latest.toolCalls, {});
                syncBubble(assistant);
                if ($$('.draft-card').length > (minDraftCount || 0)) {
                    await activateLatestDraft();
                }
                revealCards(assistant.cards);
            }
            updateQuickPrompts();
        } catch (e) {
            /* 卡片渲染失败不打断对话 */
        }
    }

    function stopGeneration() {
        if (!state.streaming) return;
        if (state.abortController) state.abortController.abort();
        if (state.chatId) {
            aiChatApi('stop', {query: {chatId: state.chatId}}).catch(() => {
            });
        }
        setStatus('正在停止…', 'pause');
    }

    /* ==================== 会话加载 ==================== */

    async function initChat() {
        setStatus('连接中', 'warn');
        showLoading(true);
        try {
            const page = await aiChatApi('chats', {query: {size: 20, index: 1}});
            const chats = page && Array.isArray(page.list) ? page.list : [];
            const existing = chats.find(chat => !chat.deleted && typeof chat.title === 'string'
                && chat.title.startsWith(CHAT_TITLE_PREFIX));
            if (existing) {
                state.chatId = existing.id;
            }
            if (!state.chatId) {
                state.chatId = await aiChatApi('create-chat', {
                    method: 'POST',
                    query: {title: CHAT_TITLE_PREFIX}
                });
            }
            await loadHistory();
            state.ready = true;
            showLoading(false);
            setStatus('待命');
            setBusyState(false);
            updateQuickPrompts();
        } catch (e) {
            showLoading(false);
            throw e;
        }
    }

    function showFatal(message) {
        const display = friendlyErrorMessage(message) || message;
        state.ready = false;
        setStatus('不可用', 'err');
        showLoading(false);
        showEmpty(true);
        const empty = $('#emptyState');
        if (empty) {
            empty.classList.add('is-fatal');
            const kicker = empty.querySelector('.ai-empty-kicker');
            if (kicker) kicker.textContent = '连接异常';
            const title = empty.querySelector('h2');
            if (title) title.textContent = '暂时无法连接';
            const p = empty.querySelector('.ai-empty-desc');
            if (p) p.textContent = display;
            const start = empty.querySelector('.ai-empty-start');
            if (start) start.hidden = true;
            const steps = empty.querySelector('.ai-steps');
            if (steps) steps.hidden = true;
            if (!empty.querySelector('.ai-fatal-retry')) {
                const retry = el('button', 'btn primary ai-fatal-retry', '重新加载');
                retry.type = 'button';
                retry.addEventListener('click', () => location.reload());
                const intro = empty.querySelector('.ai-empty-intro') || empty;
                intro.appendChild(retry);
            }
        }
        setBusyState(false);
        updateQuickPrompts();
        setComposerStatus(display);
        toast(display, false);
    }

    async function loadHistory() {
        if (!state.chatId) return;
        state.activeStep = null;
        state.packageIndex = {};
        state.packageVenueHint = {};
        const messages = await aiChatApi('messages', {
            query: {chatId: state.chatId, size: 50, index: 1}
        });
        $('#messages').innerHTML = '';
        const ordered = Array.isArray(messages) ? messages.slice().reverse() : [];
        if (!ordered.length) {
            showEmpty(true);
            updateQuickPrompts();
            return;
        }
        showEmpty(false);
        ordered.forEach(message => {
            if (message.senderType === 'USER') {
                appendUserMessage(message.content || '');
                return;
            }
            const assistant = appendAssistantMessage(message.content || '');
            if (message.interrupted) {
                assistant.content.appendChild(el('div', 'ai-tool-meta', '（本次生成被停止）'));
            }
            if (message.toolCalls) {
                renderToolCalls(assistant.cards, message.toolCalls, {history: true});
            }
            syncBubble(assistant);
        });
        await activateLatestDraft();
        scrollToBottom(true);
        updateQuickPrompts();
    }

    async function newChat() {
        if (state.streaming) {
            toast('请先停止当前生成', false);
            return;
        }
        if (!state.ready) {
            toast('对话尚未就绪，请稍后重试', false);
            return;
        }
        try {
            const now = new Date();
            const title = CHAT_TITLE_PREFIX + ' ' + String(now.getMonth() + 1).padStart(2, '0') + '-'
                + String(now.getDate()).padStart(2, '0') + ' '
                + String(now.getHours()).padStart(2, '0') + ':' + String(now.getMinutes()).padStart(2, '0');
            state.chatId = await aiChatApi('create-chat', {method: 'POST', query: {title}});
            $('#messages').innerHTML = '';
            state.activeStep = null;
            state.packageIndex = {};
            state.packageVenueHint = {};
            $('#input').value = '';
            autoGrow();
            updateCharCount();
            showEmpty(true);
            setStatus('待命');
            setComposerStatus('已开始新对话');
            state.lastSentText = '';
            setBusyState(false);
            updateQuickPrompts();
            toast('已开始新对话');
            focusInput();
        } catch (e) {
            toast(e.message || '新建对话失败', false);
        }
    }

    /* ==================== 执行身份 ==================== */

    /* 当前身份复用用户设置与自习室用户详情接口，不再单独维护身份接口 */
    async function loadIdentity() {
        try {
            await loadAppidOptions();
            const config = await api('user-setting/me');
            const bound = !!(config && config.token);
            const identity = {
                bound,
                appid: config ? config.appid : null,
                appidName: appidNameOf(config ? config.appid : null),
                userName: null,
                nickname: null,
                mobile: null
            };
            if (bound) {
                try {
                    const detail = await api('user/detail');
                    if (detail) {
                        identity.userName = detail.userName;
                        identity.nickname = detail.nickName;
                        identity.mobile = detail.mobile;
                    }
                } catch (e) {
                    /* token 失效或上游异常时仍展示已绑定状态，详情读取失败不阻断页面 */
                }
            }
            state.identity = identity;
            renderIdentity();
        } catch (e) {
            const bar = $('#identityBar');
            if (bar) bar.classList.add('is-unbound');
            $('#identityName').textContent = '无法读取执行身份';
            $('#identitySub').textContent = e.message || '请刷新重试';
        }
    }

    function renderIdentity() {
        const identity = state.identity;
        const bar = $('#identityBar');
        if (!identity) return;
        if (identity.bound) {
            const name = displayIdentityName(identity);
            $('#identityName').textContent = name;
            const parts = [];
            if (identity.mobile) parts.push(identity.mobile);
            parts.push(identity.appidName ? '小程序：' + identity.appidName : '未选择小程序');
            $('#identitySub').textContent = parts.join(' · ');
            $('#identityAvatar').textContent = name.slice(0, 1);
            if (bar) bar.classList.remove('is-unbound');
        } else {
            $('#identityName').textContent = '尚未绑定小程序身份';
            $('#identitySub').textContent = '可以查询本地套餐库；下单与订单查询前请先绑定 token';
            $('#identityAvatar').textContent = 'AI';
            if (bar) bar.classList.add('is-unbound');
        }
    }

    async function loadAppidOptions() {
        if (state.appidOptions.length) return;
        try {
            state.appidOptions = await api('user-setting/appid-options') || [];
        } catch (e) {
            state.appidOptions = [];
        }
    }

    async function openIdentityModal() {
        if (state.streaming) {
            toast('请等待当前回答结束', false);
            return;
        }
        await loadAppidOptions();
        identityLastFocus = document.activeElement;
        state.identityMaskOpen = true;
        state.selectedIdentity = null;
        closeIdentityDetailPane();
        fillAppidSelect(state.identity && state.identity.appid);
        setSelectedIdentity(null);
        renderIdentityPaneEmpty();
        $('#identityKeyword').value = '';
        $('#identityResults').innerHTML = '';
        $('#identityResultCount').textContent = '';
        $('#identityMask').classList.add('show');
        await searchIdentities('');
        setTimeout(() => $('#identityKeyword').focus(), 30);
    }

    function closeIdentityModal() {
        state.identityMaskOpen = false;
        state.selectedIdentity = null;
        closeIdentityDetailPane();
        $('#identityMask').classList.remove('show');
        if (identityLastFocus && typeof identityLastFocus.focus === 'function') {
            try {
                identityLastFocus.focus();
            } catch (e) {
            }
        }
        identityLastFocus = null;
    }

    /* 窄屏下详情独占一屏；桌面两栏并排，这个类不产生视觉变化 */
    function openIdentityDetailPane() {
        const modal = $('#identityMask .identity-modal');
        if (modal) modal.classList.add('is-detail-open');
    }

    function closeIdentityDetailPane() {
        const modal = $('#identityMask .identity-modal');
        if (modal) modal.classList.remove('is-detail-open');
    }

    function trapIdentityFocus(event) {
        const modal = $('#identityMask .identity-modal');
        if (modal) StudyA11y.trapFocus(modal, event);
    }

    function fillAppidSelect(selectedAppid) {
        const select = $('#identityAppid');
        select.innerHTML = '';
        const placeholder = el('option', null, '请选择小程序');
        placeholder.value = '';
        select.appendChild(placeholder);
        state.appidOptions.forEach(option => {
            const item = el('option', null, option.label || option.value);
            item.value = option.value;
            select.appendChild(item);
        });
        if (selectedAppid) select.value = selectedAppid;
        updateIdentityConfirmState();
    }

    function setSelectedIdentity(identity) {
        state.selectedIdentity = identity || null;
        const label = $('#identitySelected');
        const confirm = $('#btnIdentityConfirm');
        if (!identity) {
            label.textContent = '尚未选择身份';
            label.classList.add('is-empty');
            confirm.disabled = true;
            return;
        }
        const name = identity.userName || identity.nickname;
        label.textContent = name ? '将切换到「' + name + '」' : '将切换到凭证 #' + identity.tokenRecordId;
        label.classList.remove('is-empty');
        updateIdentityConfirmState();
    }

    /* 小程序沿用账号当前选择：候选身份只来自凭证记录，本身不带 appid */
    function updateIdentityConfirmState() {
        const select = $('#identityAppid');
        const confirm = $('#btnIdentityConfirm');
        confirm.disabled = !state.selectedIdentity || !select || !select.value;
    }

    /* 身份搜索复用 Token 记录分页接口，仅按手机号模糊匹配 */
    async function searchIdentities(keyword) {
        const seq = ++identityRenderSeq;
        const box = $('#identityResults');
        box.innerHTML = '';
        $('#identityResultCount').textContent = '';
        box.appendChild(el('div', 'loading', '正在搜索身份…'));
        try {
            const data = await api('token/record', {
                query: {pageIndex: 1, pageSize: 20, mobile: String(keyword || '').trim()}
            });
            if (seq !== identityRenderSeq) return;
            const rows = (data && data.rows) || [];
            const items = rows.map(item => ({
                tokenRecordId: item.id,
                userName: item.userName,
                nickname: item.nickname,
                mobile: item.mobile
            }));
            /* 新结果里没有当前选中项时清空，避免误切换成上一次选中的身份 */
            if (state.selectedIdentity && !items.some(item =>
                String(item.tokenRecordId) === String(state.selectedIdentity.tokenRecordId))) {
                selectIdentity(null);
            }
            renderIdentityResults(items);
        } catch (e) {
            if (seq !== identityRenderSeq) return;
            box.innerHTML = '';
            box.appendChild(el('div', 'identity-empty err', e.message || '搜索失败'));
            $('#identityResultCount').textContent = '';
        }
    }

    function renderIdentityResults(items) {
        const box = $('#identityResults');
        const count = $('#identityResultCount');
        box.innerHTML = '';
        if (!items.length) {
            count.textContent = '无匹配';
            box.appendChild(el('div', 'identity-empty', '没有找到匹配的身份，换个手机号试试。'));
            return;
        }
        count.textContent = '共 ' + items.length + ' 个';
        items.forEach(item => {
            const record = {
                tokenRecordId: item.tokenRecordId,
                userName: item.userName,
                nickname: item.nickname,
                mobile: item.mobile
            };
            const named = record.userName || record.nickname;
            const row = el('button', 'identity-result');
            row.type = 'button';
            row.dataset.tokenRecordId = record.tokenRecordId;
            row.setAttribute('aria-pressed', 'false');

            /* 头像沿用座位铭牌的习惯：有名字取首字，没名字取凭证号后两位 */
            const avatar = el('span', 'ir-avatar', named ? named.slice(0, 1) : String(record.tokenRecordId || '').slice(-2));
            avatar.setAttribute('aria-hidden', 'true');

            const main = el('span', 'li-main');
            main.appendChild(el('span', 'ir-name', named || '未命名身份'));
            const sub = el('span', 'ir-sub');
            sub.appendChild(el('span', 'ir-mobile', record.mobile || '手机号未知'));
            sub.appendChild(el('span', 'ir-sep', '·'));
            sub.appendChild(el('span', 'ir-ref', '凭证 #' + record.tokenRecordId));
            main.appendChild(sub);

            const check = el('span', 'ir-check');
            check.setAttribute('aria-hidden', 'true');
            check.innerHTML = '<svg viewBox="0 0 16 16"><path d="M3.5 8.4 6.6 11.5 12.5 5.2"/></svg>';

            row.append(avatar, main, check);
            row.addEventListener('click', () => selectIdentity(record, {openPane: true}));
            box.appendChild(row);
        });
        markSelectedIdentityRow();
    }

    /* 选中身份：同步页脚、列表高亮与右侧详情，窄屏时切换到详情屏 */
    function selectIdentity(record, options) {
        setSelectedIdentity(record);
        markSelectedIdentityRow();
        if (!record) {
            renderIdentityPaneEmpty();
            return;
        }
        if (options && options.openPane) openIdentityDetailPane();
        loadIdentityPaneDetail(record);
    }

    function markSelectedIdentityRow() {
        $$('.identity-result').forEach(row => {
            const selected = state.selectedIdentity
                && String(row.dataset.tokenRecordId) === String(state.selectedIdentity.tokenRecordId);
            row.classList.toggle('selected', !!selected);
            row.setAttribute('aria-pressed', selected ? 'true' : 'false');
        });
    }

    function renderIdentityPaneEmpty() {
        identityDetailSeq++;
        const pane = $('#identityDetailPane');
        pane.innerHTML = '';
        const empty = el('div', 'identity-pane-empty');
        empty.appendChild(el('div', 'identity-pane-mark', '身份'));
        empty.appendChild(el('h4', null, '选择一个执行身份'));
        empty.appendChild(el('p', null, '在左侧按手机号搜索，选中后在这里核对资料、已购套餐与订单。'));
        pane.appendChild(empty);
    }

    async function loadIdentityPaneDetail(record) {
        const seq = ++identityDetailSeq;
        const pane = $('#identityDetailPane');
        pane.innerHTML = '';
        pane.appendChild(el('div', 'loading', '正在读取身份详情…'));
        try {
            const data = await api('token/record/' + encodeURIComponent(record.tokenRecordId));
            if (seq !== identityDetailSeq) return;
            renderIdentityDetail(pane, data || {});
        } catch (e) {
            if (seq !== identityDetailSeq) return;
            pane.innerHTML = '';
            pane.appendChild(el('div', 'identity-empty err', e.message || '详情加载失败'));
        }
    }

    function renderIdentityDetail(pane, data) {
        pane.innerHTML = '';
        const name = data.userName || data.nickname || '未命名身份';

        const head = el('div', 'identity-detail-head');
        const avatar = el('span', 'ir-avatar identity-detail-avatar', name.slice(0, 1));
        avatar.setAttribute('aria-hidden', 'true');
        const idBox = el('div', 'identity-detail-id');
        idBox.appendChild(el('div', 'identity-detail-name', name));
        const subParts = [];
        if (data.mobile) subParts.push(data.mobile);
        subParts.push('凭证 #' + (data.id || '—'));
        idBox.appendChild(el('div', 'identity-detail-sub', subParts.join(' · ')));
        const back = el('button', 'btn sm identity-back', '返回列表');
        back.type = 'button';
        back.id = 'btnIdentityBack';
        head.append(avatar, idBox, back);
        pane.appendChild(head);

        const grid = el('div', 'identity-detail-grid');
        [
            ['用户名', data.userName],
            ['昵称', data.nickname],
            ['手机号', data.mobile],
            ['自习室用户 ID', data.userId, true],
            ['创建时间', data.createTime],
            ['更新时间', data.updateTime]
        ].forEach(([label, value, mono]) => {
            const field = el('div', 'identity-detail-item');
            field.appendChild(el('span', 'k', label));
            field.appendChild(el('span', 'v' + (mono ? ' mono' : ''), dash(value)));
            grid.appendChild(field);
        });
        pane.appendChild(grid);

        const tokenRow = el('div', 'identity-detail-token');
        tokenRow.appendChild(el('span', 'k', '小程序 Token'));
        const token = data.token || '';
        const tokenValue = el('code', 'identity-token-value', token ? '••••••••••••••••' : '—');
        const toggle = el('button', 'btn sm', '显示');
        toggle.type = 'button';
        toggle.disabled = !token;
        let revealed = false;
        toggle.addEventListener('click', () => {
            revealed = !revealed;
            tokenValue.textContent = revealed ? token : '••••••••••••••••';
            toggle.textContent = revealed ? '隐藏' : '显示';
        });
        tokenRow.append(tokenValue, toggle);
        pane.appendChild(tokenRow);

        /* 与凭证管理详情一致：展示该身份名下的已购套餐与订单 */
        const packages = identityDetailSection('已购套餐');
        pane.appendChild(packages.section);
        const orders = identityDetailSection('我的订单');
        pane.appendChild(orders.section);
        if (!token) {
            packages.list.innerHTML = '<div class="pkg-empty">无法加载：缺少小程序 Token</div>';
            orders.list.innerHTML = '<div class="pkg-empty">无法加载：缺少小程序 Token</div>';
            return;
        }
        loadIdentityPackages(packages, token);
        loadIdentityOrders(orders, token);
    }

    function identityDetailSection(title) {
        const section = el('section', 'identity-detail-section');
        const head = el('div', 'section-title');
        head.appendChild(document.createTextNode(title));
        const count = el('span', 'count', '0');
        head.appendChild(count);
        const list = el('div', 'pkg-list');
        list.appendChild(el('div', 'pkg-empty', '加载中…'));
        section.append(head, list);
        return {section, count, list};
    }

    async function loadIdentityPackages(section, token) {
        try {
            const data = await api('token/record/packages', {query: {token}});
            const rows = Array.isArray(data) ? data : [];
            section.count.textContent = String(rows.length);
            if (!rows.length) {
                section.list.innerHTML = '<div class="pkg-empty">暂无已购套餐</div>';
                return;
            }
            section.list.innerHTML = rows.map(item =>
                '<div class="pkg-card">' + identityPackageCard(item, null, null) + '</div>'
            ).join('');
            const cards = section.list.querySelectorAll('.pkg-card');
            rows.forEach((item, index) => {
                const card = cards[index];
                if (!card) return;
                if (item.packageId === null || item.packageId === undefined) {
                    card.innerHTML = identityPackageCard(item, null, '缺少套餐ID');
                    return;
                }
                api('package/v2/detail/' + item.packageId).then(packageDetail => {
                    card.innerHTML = identityPackageCard(item, packageDetail, packageDetail ? null : '详情为空');
                }).catch(e => {
                    card.innerHTML = identityPackageCard(item, null, e.message);
                });
            });
        } catch (e) {
            section.count.textContent = '—';
            section.list.innerHTML = '<div class="pkg-empty err-line">加载失败：' + esc(e.message || '未知错误') + '</div>';
        }
    }

    async function loadIdentityOrders(section, token) {
        try {
            const data = await api('token/record/orders', {query: {token}});
            const rows = Array.isArray(data) ? data : [];
            section.count.textContent = String(rows.length);
            if (!rows.length) {
                section.list.innerHTML = '<div class="pkg-empty">暂无订单</div>';
                return;
            }
            const max = 6;
            let expanded = false;
            const more = el('button', 'btn sm ghost identity-more-btn');
            more.type = 'button';
            const render = () => {
                section.list.innerHTML = (expanded ? rows : rows.slice(0, max)).map(identityOrderCard).join('');
                more.hidden = rows.length <= max;
                more.textContent = expanded ? '收起' : '展开全部（' + rows.length + '）';
            };
            more.addEventListener('click', () => {
                expanded = !expanded;
                render();
            });
            render();
            section.section.appendChild(more);
        } catch (e) {
            section.count.textContent = '—';
            section.list.innerHTML = '<div class="pkg-empty err-line">加载失败：' + esc(e.message || '未知错误') + '</div>';
        }
    }

    /* 套餐卡片与凭证管理详情保持一致：基础信息来自凭证，参数按 packageId 实时查询 */
    function identityPackageCard(item, packageDetail, error) {
        return StudyPackage.cardHtml(item, packageDetail, error);
    }

    function identityOrderCard(order) {
        return StudyOrder.cardHtml(order);
    }

    async function confirmIdentitySwitch() {
        if (state.streaming) {
            toast('请等待当前回答结束', false);
            return;
        }
        const identity = state.selectedIdentity;
        const appid = $('#identityAppid').value;
        if (!identity) {
            toast('请先选择一个身份', false);
            return;
        }
        if (!appid) {
            toast('请先选择小程序', false);
            return;
        }
        const name = identity.userName || identity.nickname || '该身份';
        const ok = await studyConfirm(
            '切换后当前账号的所有页面以及自动预约、自动签到任务都会使用「' + name
            + '」的身份，确定切换？',
            {title: '切换执行身份', okText: '确认切换'}
        );
        if (!ok) return;

        const button = $('#btnIdentityConfirm');
        const restore = setBusy(button, '切换中…');
        try {
            await api('token/record/' + encodeURIComponent(identity.tokenRecordId) + '/use-bind-mobile', {
                method: 'POST',
                body: {appid}
            });
            closeIdentityModal();
            restore();
            await loadIdentity();
            closeActiveStep(false);
            deactivateDrafts('执行身份已切换，请重新生成订单草稿');
            const assistant = appendAssistantMessage('已切换执行身份为「' + name + '」。之后的查询与下单都会使用这个身份。');
            assistant.toolStatus.hidden = true;
            setStatus('待命');
            updateQuickPrompts();
            toast('已切换执行身份');
        } catch (e) {
            toast(e.message || '切换失败', false);
            restore();
        }
    }

    /* ==================== 套餐库与页面初始化 ==================== */

    function autoGrow() {
        const input = $('#input');
        if (!input) return;
        input.style.height = 'auto';
        input.style.height = Math.min(input.scrollHeight, 160) + 'px';
    }

    function handleMessagesClick(event) {
        const button = event.target.closest && event.target.closest('button[data-action]');
        if (!button) return;
        const action = button.dataset.action;
        if (action === 'pick-package') {
            openPackageStep(button);
        } else if (action === 'detail-package') {
            loadPackageDetail(button);
        } else if (action === 'confirm-draft') {
            const card = button.closest('.draft-card');
            if (card) confirmDraft(card);
        }
    }

    function bindEvents() {
        $('#composer').addEventListener('submit', event => {
            event.preventDefault();
            sendMessage($('#input').value);
        });
        $('#input').addEventListener('keydown', event => {
            if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
                event.preventDefault();
                sendMessage($('#input').value);
            }
        });
        $('#input').addEventListener('input', () => {
            autoGrow();
            updateCharCount();
        });
        $('#btnStop').addEventListener('click', stopGeneration);
        $('#btnNewChat').addEventListener('click', newChat);
        $('#btnIdentity').addEventListener('click', () => openIdentityModal());
        $('#messages').addEventListener('click', handleMessagesClick);
        bindSuggestions($('#emptyState'));
        bindSuggestions($('#quickPrompts'));
        $('#thread').addEventListener('scroll', updateJump, {passive: true});
        $('#btnJumpLatest').addEventListener('click', () => {
            scrollToBottom(true);
            focusInput();
        });

        $('#btnIdentitySearch').addEventListener('click', () => searchIdentities($('#identityKeyword').value));
        $('#identityKeyword').addEventListener('keydown', event => {
            if (event.key === 'Enter') {
                event.preventDefault();
                searchIdentities($('#identityKeyword').value);
            }
        });
        $('#identityAppid').addEventListener('change', updateIdentityConfirmState);
        $('#btnIdentityCancel').addEventListener('click', closeIdentityModal);
        $('#btnIdentityClose').addEventListener('click', closeIdentityModal);
        $('#btnIdentityConfirm').addEventListener('click', confirmIdentitySwitch);
        $('#identityDetailPane').addEventListener('click', event => {
            if (event.target.closest('#btnIdentityBack')) closeIdentityDetailPane();
        });
        $('#identityMask').addEventListener('click', event => {
            if (event.target === $('#identityMask')) closeIdentityModal();
        });
        $('#identityMask').addEventListener('keydown', trapIdentityFocus);
        document.addEventListener('keydown', event => {
            if (event.key !== 'Escape' || !state.identityMaskOpen) return;
            /* 窄屏详情页按 Esc 先退回列表，再按一次才关闭弹窗 */
            const modal = $('#identityMask .identity-modal');
            if (window.matchMedia('(max-width: 820px)').matches
                && modal && modal.classList.contains('is-detail-open')) {
                closeIdentityDetailPane();
                return;
            }
            closeIdentityModal();
        });
    }

    async function init() {
        bindEvents();
        showLoading(true);
        setBusyState(false);
        updateCharCount();
        await loadIdentity();
        try {
            await initChat();
        } catch (e) {
            showFatal(e.message || '初始化失败，请刷新重试');
        }
    }

    /* 未绑定 token / appid 时先展示统一守卫引导，避免页面发出注定失败的上游请求 */
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => StudyTokenGuard.ensure(init));
    } else {
        StudyTokenGuard.ensure(init);
    }
})();
