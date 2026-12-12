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

async function api(path, {method = 'GET', query, body} = {}) {
    const url = new URL('erupt-api/business/study/' + String(path).replace(/^\//, ''), BASE);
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
    if (res.status === 403) throw new Error('无权限：请为该菜单授权');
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
    }
};

window.StudyFormat = StudyFormat;
