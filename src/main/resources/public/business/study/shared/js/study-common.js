/*
 * 自习室自定义页面公共脚本。
 * 统一提供：token 读取与回写、请求封装、DOM 与渲染助手。
 * 各领域页面脚本必须在本文件之后加载。
 */

function saveToken(token) {
    if (!token) return;
    try {
        sessionStorage.setItem('study_token', token);
    } catch (e) {
    }
}

function readStoredToken() {
    try {
        return sessionStorage.getItem('study_token') || '';
    } catch (e) {
        return '';
    }
}

/* token 只从 URL 读取一次，写回 sessionStorage 后立即从地址栏移除，避免进入历史与日志 */
function readTokenParam() {
    const fromUrl = new URLSearchParams(location.search).get('_token') || '';
    if (fromUrl) {
        saveToken(fromUrl);
        const u = new URL(location.href);
        u.searchParams.delete('_token');
        history.replaceState(null, '', u.pathname + u.search + u.hash);
    }
    return fromUrl;
}

const TOKEN = (() => {
    const fromUrl = readTokenParam();
    try {
        if (parent && parent.getAppToken) {
            const t = parent.getAppToken();
            if (t && t.token) {
                saveToken(t.token);
                return t.token;
            }
        }
    } catch (e) {
    }
    return readStoredToken() || fromUrl;
})();

const BASE = document.baseURI;

/* 在 Erupt SPA 内跳转自定义页面：修改父级路由 hash，避免 iframe 直接访问 tpl 路由丢失登录态 */
function openTpl(route) {
    const hash = '#/tpl/' + String(route || '').replace(/^#?\/?(tpl\/)?/, '');
    try {
        if (window.parent && window.parent !== window && window.parent.location) {
            window.parent.location.hash = hash;
            return;
        }
    } catch (e) {
    }
    window.location.hash = hash;
}

/* 所有带 data-tpl 的链接统一走 SPA 路由；已由 study-token-guard.js 处理时不重复执行 */
document.addEventListener('click', e => {
    if (e.defaultPrevented) return;
    const el = e.target && e.target.closest ? e.target.closest('[data-tpl]') : null;
    if (!el) return;
    e.preventDefault();
    openTpl(el.getAttribute('data-tpl'));
});

function toast(msg, ok = true) {
    const box = document.getElementById('toast');
    if (!box) return;
    const el = document.createElement('div');
    el.className = 'toast' + (ok ? '' : ' err');
    el.textContent = msg;
    box.appendChild(el);
    setTimeout(() => el.remove(), 2600);
}

/* 按钮忙碌态：返回还原函数 */
function setBusy(btn, text) {
    if (!btn || btn.dataset.busy === '1') {
        return () => {
        };
    }
    btn.dataset.busy = '1';
    btn.dataset.text = btn.textContent;
    if (text) btn.textContent = text;
    btn.disabled = true;
    return () => {
        btn.dataset.busy = '';
        btn.textContent = btn.dataset.text;
        btn.disabled = false;
    };
}

async function api(path, {method = 'GET', query, body, base, forbidden} = {}) {
    const root = base ? String(base).replace(/\/?$/, '/') : 'erupt-api/business/study/';
    const url = new URL(root + String(path).replace(/^\//, ''), BASE);
    if (query) for (const [k, v] of Object.entries(query)) {
        if (v !== '' && v !== null && v !== undefined) url.searchParams.set(k, v);
    }
    const headers = {token: TOKEN};
    const init = {method, headers};
    if (body !== undefined) {
        headers['Content-Type'] = 'application/json';
        init.body = JSON.stringify(body);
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
    if (res.status === 403) throw new Error(forbidden || '无权限：请为该菜单授权');
    const json = await res.json().catch(() => null);
    if (res.status >= 500) throw new Error((json && (json.message || json.error)) || ('服务异常 ' + res.status));
    if (json && json.success === false) throw new Error(json.message || '操作失败');
    return json ? json.data : null;
}

const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));

/* 仅空值显示破折号；0 是有效数值（如剩余次数、累计签到），需要正常展示 */
const dash = v => (v === null || v === undefined || v === '') ? '—' : v;

function esc(v) {
    return String(v == null ? '' : v).replace(/[&<>"']/g, c => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[c]));
}

/* 各页面共用的展示格式化；金额返回纯文本，调用方负责 esc */
const StudyFormat = {
    /* 千分位数字格式化，供各页面复用同一实例 */
    int: new Intl.NumberFormat('zh-CN'),

    /* LocalDateTime 的 "T" 分隔与后端 yyyy-MM-dd HH:mm:ss 统一成空格分隔 */
    dateTime(v) {
        if (!v) return '—';
        return String(v).replace('T', ' ').replace(/\.\d+$/, '');
    },

    money(v) {
        if (v === null || v === undefined || v === '') return '—';
        const n = Number(v);
        return Number.isFinite(n) ? '¥' + n.toFixed(2) : String(v);
    },

    /* "HH:mm" / "HH:mm:ss" → 当日分钟数 */
    minutesOfTime(v) {
        const m = String(v == null ? '' : v).match(/(\d{1,2}):(\d{2})/);
        return m ? Number(m[1]) * 60 + Number(m[2]) : null;
    },

    /* 从日期时间或时间文本中提取 "HH:mm"；取不到时原样返回 */
    hhmm(v) {
        const s = String(v == null ? '' : v);
        const m = s.match(/(\d{1,2}:\d{2})/);
        return m ? m[1] : s;
    },

    /* 详情信息网格中的 k/v 项，供各页面抽屉与面板复用 */
    detailItem(k, v) {
        const text = (v === null || v === undefined || v === '') ? '—' : v;
        return '<div class="item"><div class="k">' + esc(k) + '</div><div class="v">' + esc(text) + '</div></div>';
    }
};

window.StudyFormat = StudyFormat;

/* ==========================================================================
 * 剪贴板：优先 navigator.clipboard，非安全上下文回退到 textarea
 * ========================================================================== */
const StudyClipboard = {
    /**
     * 复制文本；成功/失败时按需 toast。
     * @param {String} text
     * @param {{ok?:String, fail?:String}} [options]
     * @returns {Promise<Boolean>}
     */
    async copy(text, options) {
        const opts = options || {};
        if (!text) return false;
        try {
            if (navigator.clipboard && window.isSecureContext) {
                await navigator.clipboard.writeText(text);
            } else {
                const ta = document.createElement('textarea');
                ta.value = text;
                ta.style.position = 'fixed';
                ta.style.opacity = '0';
                document.body.appendChild(ta);
                ta.select();
                document.execCommand('copy');
                ta.remove();
            }
            if (opts.ok) toast(opts.ok);
            return true;
        } catch (e) {
            toast(opts.fail || '复制失败，请手动选择内容后复制', false);
            return false;
        }
    }
};

window.StudyClipboard = StudyClipboard;

/* ==========================================================================
 * 无障碍：弹层内 Tab / Shift+Tab 焦点循环
 * ========================================================================== */
const FOCUSABLE_SELECTOR = 'button:not(:disabled), input:not(:disabled), select:not(:disabled), '
    + 'textarea:not(:disabled), a[href], [tabindex]:not([tabindex="-1"])';

const StudyA11y = {
    /**
     * 把 Tab 焦点限制在容器内；在首/尾元素上循环。
     * @param {HTMLElement} container
     * @param {KeyboardEvent} event
     * @returns {Boolean} 是否接管了本次按键
     */
    trapFocus(container, event) {
        if (!container || !event || event.key !== 'Tab') return false;
        const items = Array.from(container.querySelectorAll(FOCUSABLE_SELECTOR))
            .filter(el => el.tabIndex >= 0 && (el.offsetWidth > 0 || el.offsetHeight > 0));
        if (!items.length) return false;
        const first = items[0];
        const last = items[items.length - 1];
        if (event.shiftKey && document.activeElement === first) {
            event.preventDefault();
            last.focus();
            return true;
        }
        if (!event.shiftKey && document.activeElement === last) {
            event.preventDefault();
            first.focus();
            return true;
        }
        return false;
    }
};

window.StudyA11y = StudyA11y;

/* ==========================================================================
 * 页头：统一日期文案与右上角日期/水印
 * ========================================================================== */
const WEEKDAY_NAMES = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];

function pad2(n) {
    return String(n).padStart(2, '0');
}

const StudyHero = {
    /**
     * 填充页头日期与水印。未提供的选择器自动跳过。
     * @param {{title?:String, text?:String, date?:Date, dateSelector?:String|false,
     *          watermarkSelector?:String|false, daySelector?:String|false,
     *          monthSelector?:String|false}} [options]
     */
    init(options) {
        const opts = options || {};
        const d = opts.date instanceof Date ? opts.date : new Date();
        const weekday = WEEKDAY_NAMES[d.getDay()];
        const fullDate = d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + weekday;

        const dateEl = opts.dateSelector === false ? null : $(opts.dateSelector || '#heroDate');
        if (dateEl) {
            if (opts.text) dateEl.textContent = opts.text;
            else if (opts.title) dateEl.textContent = opts.title + ' · ' + fullDate;
        }

        const dayEl = opts.daySelector === false ? null : $(opts.daySelector || '#heroDay');
        if (dayEl) dayEl.textContent = pad2(d.getMonth() + 1) + '.' + pad2(d.getDate());

        const monthEl = opts.monthSelector === false ? null : $(opts.monthSelector || '#heroMonth');
        if (monthEl) monthEl.textContent = d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月 · ' + weekday;

        const watermarkEl = opts.watermarkSelector === false ? null : $(opts.watermarkSelector || '#heroWatermark');
        if (watermarkEl) watermarkEl.textContent = pad2(d.getMonth() + 1) + '.' + pad2(d.getDate());
    }
};

window.StudyHero = StudyHero;
