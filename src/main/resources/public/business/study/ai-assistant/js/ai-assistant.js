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
        VENUE_LIST: 3,
        IDENTITY_CANDIDATES: 4,
        IDENTITY_SWITCH: 5,
        ORDER_DRAFT: 6,
        ORDER_LIST: 7,
        USER_PACKAGE_LIST: 8
    };

    const TOOL_LABELS = {
        studyRoomSearchPackages: '查询套餐',
        studyRoomPackageDetail: '读取套餐详情',
        studyRoomListVenues: '读取门店',
        studyRoomSearchIdentities: '搜索执行身份',
        studyRoomCurrentIdentity: '读取当前身份',
        studyRoomPrepareIdentitySwitch: '准备切换身份',
        studyRoomListOrders: '查询订单',
        studyRoomListPackages: '查询已购套餐',
        studyRoomPrepareOrderDraft: '生成订单草稿'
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
        lastSentText: ''
    };

    const AI_CHAT_BASE = new URL('erupt-api/ai/chat/', BASE);

    /* 身份搜索与详情读取可能并发，用序号丢弃过期结果 */
    let identityRenderSeq = 0;
    let identityDetailSeq = 0;
    let identityLastFocus = null;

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

    function fmtHourPrice(value) {
        const number = Number(value);
        if (!Number.isFinite(number) || number <= 0) return '';
        return '¥' + (Math.round(number * 10000) / 10000) + '/小时';
    }

    /* 金额为空时展示破折号，避免被 Number('') 当成 0 */
    function fmtMoney(value) {
        if (value === null || value === undefined || value === '') return '—';
        return fmtPrice(value);
    }

    /* ==================== AI 文本：安全 Markdown ==================== */

    function escapeHtmlText(value) {
        return String(value == null ? '' : value).replace(/[&<>"']/g, ch => ({
            '&': '&amp;',
            '<': '&lt;',
            '>': '&gt;',
            '"': '&quot;',
            "'": '&#39;'
        }[ch]));
    }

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
        let text = escapeHtmlText(String(raw || '').replace(/\r\n?/g, '\n').replace(/\u0000/g, ''));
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
        textEl.classList.add('is-markdown');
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

    function updateJump() {
        const btn = $('#btnJumpLatest');
        if (btn) btn.hidden = isNearBottom();
    }

    function scrollToBottom(force) {
        const box = $('#thread');
        if (!box) return;
        if (force || isNearBottom()) box.scrollTop = box.scrollHeight;
        updateJump();
    }

    function showEmpty(show) {
        const empty = $('#emptyState');
        if (empty) empty.hidden = !show;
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

    async function aiChatApi(path, options) {
        const opts = options || {};
        const url = new URL(path, AI_CHAT_BASE);
        if (opts.query) {
            for (const [key, value] of Object.entries(opts.query)) {
                if (value !== '' && value !== null && value !== undefined) {
                    url.searchParams.set(key, value);
                }
            }
        }
        const headers = {token: TOKEN};
        const init = {method: opts.method || 'GET', headers};
        if (opts.body !== undefined) {
            headers['Content-Type'] = 'application/json';
            init.body = JSON.stringify(opts.body);
        }
        const res = await fetch(url, init);
        if (res.status === 401) {
            try {
                parent.location.reload();
            } catch (e) {
                location.reload();
            }
            throw new Error('登录已失效');
        }
        if (res.status === 403) throw new Error('无权限：请在后台为角色授予「AI Chat」菜单');
        const json = await res.json().catch(() => null);
        if (res.status >= 500) throw new Error((json && (json.message || json.error)) || ('服务异常 ' + res.status));
        if (json && json.success === false) throw new Error(json.message || '操作失败');
        return json ? json.data : null;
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
        textEl.classList.remove('is-markdown');
        textEl._rawText = '';
        delete textEl.dataset.streamError;
        textEl.innerHTML = '<span class="ai-typing" aria-label="正在生成"><i></i><i></i><i></i></span>';
    }

    function stopTyping(textEl) {
        const typing = textEl.querySelector('.ai-typing');
        if (typing) typing.remove();
    }

    function appendToken(textEl, text) {
        stopTyping(textEl);
        const raw = String(textEl._rawText || '') + String(text || '');
        textEl._rawText = raw;
        textEl.appendChild(document.createTextNode(text));
        if (raw.trim().startsWith('{')) {
            const extracted = extractLeadingError(raw);
            if (extracted) {
                const content = extracted.friendly + (extracted.rest ? '\n\n' + extracted.rest : '');
                textEl._rawText = content;
                textEl.textContent = content;
                textEl.dataset.streamError = '1';
                const bubble = textEl.closest('.ai-bubble');
                if (bubble) bubble.classList.add('is-error');
            }
        }
        /* 流式输出也按 Markdown 预览，避免先看到一排 ** 和列表符号 */
        const now = Date.now();
        if (!textEl.dataset.streamError && now - Number(textEl.dataset.mdAt || 0) > 90) {
            textEl.dataset.mdAt = String(now);
            renderMarkdownInto(textEl, textEl._rawText);
        }
        scrollToBottom();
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
            renderPayload(container, payload, options || {});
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
            case CARD_TYPE.IDENTITY_CANDIDATES:
                renderIdentityCandidates(container, payload);
                break;
            case CARD_TYPE.IDENTITY_SWITCH:
                renderIdentitySwitch(container, payload);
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
            case CARD_TYPE.VENUE_LIST:
                renderVenueList(container, payload);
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

    function factItem(label, value) {
        const span = el('span');
        span.appendChild(el('b', null, label));
        span.appendChild(document.createTextNode(value));
        return span;
    }

    function packageCard(item, index, minHour, showBestBadge) {
        const card = el('article', 'ai-pkg-card');
        const main = el('div', 'ai-pkg-main');
        const title = el('div', 'ai-pkg-title');
        title.appendChild(el('span', 'ai-pkg-rank', String(index + 1).padStart(2, '0')));
        title.appendChild(el('span', 'ai-pkg-name', item.packageName || ('套餐 ' + item.packageId)));
        if (item.packageTypeStr) title.appendChild(el('span', 'tag', item.packageTypeStr));
        if (showBestBadge && minHour !== null && Math.abs(Number(item.priceHour) - minHour) < 1e-9) {
            title.appendChild(el('span', 'ai-pkg-badge', '时价最低'));
        }
        main.appendChild(title);

        const facts = el('div', 'ai-pkg-facts');
        if (item.consumeUseNumDesc) facts.appendChild(factItem('可用时长', item.consumeUseNumDesc));
        if (item.maxPerBuyNum) facts.appendChild(factItem('限购', item.maxPerBuyNum + ' 份'));
        if (item.consumeHours && !item.consumeUseNumDesc) {
            facts.appendChild(factItem('约', item.consumeHours + ' 小时'));
        }
        if (facts.children.length) main.appendChild(facts);

        const venues = (item.venues || []).map(venue => venue.venueName).filter(Boolean);
        if (venues.length) {
            const venueText = venues.slice(0, 3).join('、') + (venues.length > 3 ? ' 等 ' + venues.length + ' 家' : '');
            main.appendChild(el('div', 'ai-pkg-venues', '可用门店：' + venueText));
        }

        const hourValue = Number(item.priceHour);
        if (minHour !== null && Number.isFinite(hourValue) && hourValue > 0) {
            const bar = el('div', 'ai-pkg-bar');
            bar.setAttribute('aria-hidden', 'true');
            const track = el('span', 'ai-pkg-bar-track');
            const fill = el('span', 'ai-pkg-bar-fill');
            fill.style.width = Math.max(10, Math.round(minHour / hourValue * 100)) + '%';
            track.appendChild(fill);
            bar.append(track, el('span', 'ai-pkg-bar-label', '时价'));
            main.appendChild(bar);
        }
        card.appendChild(main);

        const side = el('div', 'ai-pkg-side');
        const price = el('div', 'ai-pkg-price');
        price.appendChild(el('span', 'now', fmtMoney(item.price)));
        const hourText = fmtHourPrice(item.priceHour);
        if (hourText) price.appendChild(el('span', 'hour', hourText));
        if (item.originalPrice && Number(item.originalPrice) > Number(item.price)) {
            price.appendChild(el('span', 'orig', '原价 ' + fmtMoney(item.originalPrice)));
        }
        side.appendChild(price);

        const actions = el('div', 'ai-pkg-actions');
        const pick = el('button', 'btn primary sm', '选这个');
        pick.type = 'button';
        pick.dataset.action = 'pick-package';
        pick.dataset.packageId = item.packageId;
        pick.dataset.packageName = item.packageName || '';
        actions.appendChild(pick);
        const detail = el('button', 'btn sm', '详情');
        detail.type = 'button';
        detail.dataset.action = 'detail-package';
        detail.dataset.packageId = item.packageId;
        actions.appendChild(detail);
        side.appendChild(actions);
        card.appendChild(side);
        return card;
    }

    function renderPackageList(container, payload, options) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        if (!items.length) {
            renderError(container, {message: '没有找到符合条件的套餐，可以放宽预算或时长后再试。'}, options);
            return;
        }
        const validHours = items
            .map(item => Number(item.priceHour))
            .filter(hour => Number.isFinite(hour) && hour > 0);
        const validPrices = items
            .map(item => Number(item.price))
            .filter(price => Number.isFinite(price));
        const minHour = validHours.length ? Math.min(...validHours) : null;
        const maxHour = validHours.length ? Math.max(...validHours) : null;

        const card = el('div', 'ai-tool-card ai-pkg-panel');
        const head = el('div', 'ai-pkg-summary');
        const summary = el('div', 'ai-pkg-summary-main');
        summary.appendChild(el('strong', null, (payload.total || items.length) + ' 个候选'));
        const metaParts = [];
        if (validHours.length > 1 && maxHour - minHour > 1e-9) {
            const minText = String(Math.round(minHour * 10000) / 10000);
            const maxText = String(Math.round(maxHour * 10000) / 10000);
            metaParts.push('时价 ¥' + minText + '–' + maxText + '/小时');
        } else if (validHours.length) {
            metaParts.push('时价 ' + fmtHourPrice(minHour));
        }
        if (validPrices.length) metaParts.push('最低总价 ' + fmtMoney(Math.min(...validPrices)));
        if (!metaParts.length) metaParts.push('点「选这个」继续');
        summary.appendChild(el('span', 'ai-pkg-summary-meta', metaParts.join(' · ')));
        head.appendChild(summary);

        const hasHours = validHours.length > 0;
        let sorted = false;
        let recButton = null;
        let hourButton = null;
        if (hasHours && items.length > 1) {
            const seg = el('div', 'ai-seg');
            seg.setAttribute('role', 'group');
            seg.setAttribute('aria-label', '排序方式');
            recButton = el('button', null, '推荐');
            recButton.type = 'button';
            recButton.setAttribute('aria-pressed', 'true');
            hourButton = el('button', null, '按时价');
            hourButton.type = 'button';
            hourButton.setAttribute('aria-pressed', 'false');
            seg.append(recButton, hourButton);
            head.appendChild(seg);
        }
        card.appendChild(head);

        const list = el('div', 'ai-pkg-list');
        card.appendChild(list);

        const render = () => {
            const ordered = sorted ? items.slice().sort((a, b) => {
                const aHour = Number(a.priceHour);
                const bHour = Number(b.priceHour);
                const aValue = Number.isFinite(aHour) && aHour > 0 ? aHour : Infinity;
                const bValue = Number.isFinite(bHour) && bHour > 0 ? bHour : Infinity;
                return aValue - bValue;
            }) : items;
            list.innerHTML = '';
            ordered.forEach((item, index) =>
                list.appendChild(packageCard(item, index, minHour, items.length > 1)));
        };

        if (recButton && hourButton) {
            const setSort = value => {
                sorted = value;
                recButton.setAttribute('aria-pressed', sorted ? 'false' : 'true');
                hourButton.setAttribute('aria-pressed', sorted ? 'true' : 'false');
                render();
            };
            recButton.addEventListener('click', () => setSort(false));
            hourButton.addEventListener('click', () => setSort(true));
        }
        render();
        container.appendChild(card);
    }

    function renderPackageDetail(container, payload) {
        const card = el('div', 'ai-tool-card');
        const head = el('div', 'ai-tool-head');
        const title = el('div', 'ai-pkg-title');
        title.appendChild(el('span', 'ai-pkg-name', payload.packageName || ('套餐 ' + payload.packageId)));
        if (payload.packageTypeStr) title.appendChild(el('span', 'tag', payload.packageTypeStr));
        head.appendChild(title);
        card.appendChild(head);

        const grid = el('div', 'ai-detail-grid');
        const rows = [
            ['可用时长', payload.consumeUseNumDesc],
            ['有效期', payload.validTimeDesc],
            ['可用时段', payload.settleHourDesc],
            ['限购', payload.maxPerBuyNum ? payload.maxPerBuyNum + ' 份' : null],
            ['可用门店', payload.useAreasDesc]
        ];
        rows.forEach(([label, value]) => {
            if (value === null || value === undefined || value === '') return;
            const item = el('div', 'ai-detail-item');
            item.appendChild(el('span', 'k', label));
            item.appendChild(el('span', 'v', value));
            grid.appendChild(item);
        });
        if (grid.children.length) card.appendChild(grid);

        const price = el('div', 'ai-detail-price');
        price.appendChild(el('span', 'now', fmtMoney(payload.price)));
        if (payload.originalPrice && Number(payload.originalPrice) > Number(payload.price)) {
            price.appendChild(el('span', 'orig', '原价 ' + fmtMoney(payload.originalPrice)));
        }
        card.appendChild(price);

        const actions = el('div', 'ai-tool-actions');
        const pick = el('button', 'btn primary sm', '选这个');
        pick.type = 'button';
        pick.dataset.action = 'pick-package';
        pick.dataset.packageId = payload.packageId;
        pick.dataset.packageName = payload.packageName || '';
        actions.appendChild(pick);
        card.appendChild(actions);
        container.appendChild(card);
    }

    function renderIdentityCandidates(container, payload) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        const card = el('div', 'ai-tool-card');
        card.appendChild(toolHead('匹配到的执行身份'));
        if (!items.length) {
            card.appendChild(el('div', 'ai-tool-meta', '没有找到匹配的身份，可以换姓名或手机号再试。'));
            container.appendChild(card);
            return;
        }
        const list = el('ul', 'ai-list');
        items.forEach(item => {
            const li = el('li');
            const main = el('div', 'li-main');
            main.appendChild(el('div', 'li-title', item.userName || item.nickname || ('凭证 ' + item.tokenRecordId)));
            main.appendChild(el('span', 'li-sub', item.mobile || '手机号未知'));
            li.appendChild(main);
            const button = el('button', 'btn sm', '切换');
            button.type = 'button';
            button.dataset.action = 'open-identity';
            button.dataset.tokenRecordId = item.tokenRecordId;
            button.dataset.name = item.userName || item.nickname || '';
            button.dataset.mobile = item.mobile || '';
            li.appendChild(button);
            list.appendChild(li);
        });
        card.appendChild(list);
        container.appendChild(card);
    }

    function renderIdentitySwitch(container, payload) {
        const card = el('div', 'ai-tool-card ai-identity-card');
        card.appendChild(toolHead('切换执行身份'));
        card.appendChild(el('div', 'ai-tool-meta',
            (payload.userName || payload.nickname || '该身份') + '（' + (payload.mobile || '手机号未知') + '）'));
        if (payload.appidName) card.appendChild(el('div', 'ai-tool-meta', '小程序：' + payload.appidName));

        const actions = el('div', 'ai-tool-actions');
        const button = el('button', 'btn sm', '切换为 TA');
        button.type = 'button';
        button.dataset.action = 'open-identity';
        button.dataset.name = payload.userName || payload.nickname || '';
        button.dataset.mobile = payload.mobile || '';
        actions.appendChild(button);
        card.appendChild(actions);
        container.appendChild(card);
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
    }

    function renderOrderList(container, payload) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        const card = el('div', 'ai-tool-card');
        card.appendChild(toolHead('我的订单', items.length ? items.length + ' 笔' : null));
        if (!items.length) {
            card.appendChild(el('div', 'ai-tool-meta', '当前执行身份暂无订单。'));
            container.appendChild(card);
            return;
        }
        const list = el('ul', 'ai-list');
        items.forEach(item => {
            const li = el('li');
            const main = el('div', 'li-main');
            main.appendChild(el('div', 'li-title', item.packageName || '套餐'));
            main.appendChild(el('span', 'li-sub', item.orderNumber || '—'));
            li.appendChild(main);
            const right = el('div', 'li-right');
            right.appendChild(el('div', 'li-money', fmtMoney(item.payPrice)));
            const tag = statusTag(item.payStateStr);
            if (tag) right.appendChild(tag);
            else if (item.createTimeStr) right.appendChild(el('span', 'li-sub', item.createTimeStr));
            li.appendChild(right);
            list.appendChild(li);
        });
        card.appendChild(list);
        container.appendChild(card);
    }

    function renderUserPackageList(container, payload) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        const card = el('div', 'ai-tool-card');
        card.appendChild(toolHead('我的已购套餐', items.length ? items.length + ' 个' : null));
        if (!items.length) {
            card.appendChild(el('div', 'ai-tool-meta', '当前执行身份暂无已购套餐。'));
            container.appendChild(card);
            return;
        }
        const list = el('ul', 'ai-list');
        items.forEach(item => {
            const li = el('li');
            const main = el('div', 'li-main');
            main.appendChild(el('div', 'li-title', item.packageName || '套餐'));
            const rest = [];
            if (item.restNum !== null && item.restNum !== undefined) rest.push('剩余 ' + item.restNum + ' 次');
            if (item.restTimeStr) rest.push('剩余 ' + item.restTimeStr);
            if (item.useExpiryDate) rest.push('有效期至 ' + item.useExpiryDate);
            main.appendChild(el('span', 'li-sub', rest.join(' · ') || '—'));
            li.appendChild(main);
            const right = el('div', 'li-right');
            const tag = statusTag(item.showStatusDesc);
            if (tag) right.appendChild(tag);
            li.appendChild(right);
            list.appendChild(li);
        });
        card.appendChild(list);
        container.appendChild(card);
    }

    function renderVenueList(container, payload) {
        const items = Array.isArray(payload.items) ? payload.items : [];
        const card = el('div', 'ai-tool-card');
        card.appendChild(toolHead('门店', items.length ? items.length + ' 家' : null));
        if (!items.length) {
            card.appendChild(el('div', 'ai-tool-meta', '暂无门店数据。'));
            container.appendChild(card);
            return;
        }
        const list = el('ul', 'ai-list');
        items.forEach(item => {
            const li = el('li');
            const main = el('div', 'li-main');
            main.appendChild(el('div', 'li-title', item.venueName || ('门店 ' + item.venueId)));
            li.appendChild(main);
            list.appendChild(li);
        });
        card.appendChild(list);
        container.appendChild(card);
    }

    function renderError(container, payload, options) {
        const card = el('div', 'ai-tool-card ai-error-card', payload.message || '工具执行失败');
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
            markDraftExpired(card);
            toast(e.message || '下单失败，请重新生成草稿', false);
        } finally {
            if (!card.classList.contains('is-confirmed') && !card.classList.contains('is-history')) restore();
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
                            setStatus('生成中', 'warn');
                            setComposerStatus('正在生成回答');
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
            if (e && e.name === 'AbortError') {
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

    async function openIdentityModal(preselect) {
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
        if (preselect && preselect.tokenRecordId) {
            await renderPreselectedIdentity(preselect);
            setTimeout(() => {
                const selected = $('#identityResults .identity-result.selected');
                (selected || $('#btnIdentityClose')).focus();
            }, 30);
        } else {
            const keyword = preselect && preselect.mobile ? preselect.mobile : '';
            $('#identityKeyword').value = keyword;
            await searchIdentities(keyword);
            setTimeout(() => $('#identityKeyword').focus(), 30);
        }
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
        if (event.key !== 'Tab') return;
        const modal = $('#identityMask .identity-modal');
        if (!modal) return;
        const focusables = $$('button:not(:disabled), input:not(:disabled), select:not(:disabled), [href]', modal)
            .filter(item => item.offsetParent !== null);
        if (!focusables.length) return;
        const first = focusables[0];
        const last = focusables[focusables.length - 1];
        if (event.shiftKey && document.activeElement === first) {
            event.preventDefault();
            last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
            event.preventDefault();
            first.focus();
        }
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

    /* 从身份卡片进入弹窗时，卡片只带手机号，补一次详情换成完整信息 */
    async function renderPreselectedIdentity(preselect) {
        const seq = ++identityRenderSeq;
        const box = $('#identityResults');
        box.innerHTML = '';
        box.appendChild(el('div', 'loading', '正在读取身份…'));
        let record = {
            tokenRecordId: preselect.tokenRecordId,
            userName: preselect.userName,
            nickname: preselect.nickname,
            mobile: preselect.mobile
        };
        try {
            const data = await api('token/record/' + encodeURIComponent(preselect.tokenRecordId));
            if (seq !== identityRenderSeq) return;
            record = {
                tokenRecordId: preselect.tokenRecordId,
                userName: data.userName || preselect.userName,
                nickname: data.nickname || preselect.nickname,
                mobile: data.mobile || preselect.mobile
            };
        } catch (e) {
            if (seq !== identityRenderSeq) return;
            /* 读取失败时退回卡片里的手机号，仍可查看详情 */
        }
        renderIdentityResults([record]);
        selectIdentity(record, {openPane: true});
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
            const name = button.dataset.packageName || '';
            sendMessage('我选套餐 ' + button.dataset.packageId + (name ? '（' + name + '）' : '') + '，请继续下一步');
        } else if (action === 'detail-package') {
            sendMessage('查看套餐 ' + button.dataset.packageId + ' 的详情');
        } else if (action === 'confirm-draft') {
            const card = button.closest('.draft-card');
            if (card) confirmDraft(card);
        } else if (action === 'open-identity') {
            openIdentityModal({
                tokenRecordId: button.dataset.tokenRecordId || null,
                userName: button.dataset.name,
                mobile: button.dataset.mobile,
                appid: state.identity && state.identity.appid
            });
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
        $('#btnIdentity').addEventListener('click', () => openIdentityModal(null));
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
