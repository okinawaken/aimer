/* ==========================================================================
 * 自习室 · Token 绑定守卫
 * 在加载任何上游数据前，先校验当前用户是否已绑定小程序 token；
 * 未绑定时渲染引导卡片，跳转至「用户设置」完成绑定。
 * 各 tpl 页面在初始化前调用 StudyTokenGuard.ensure(onBound)。
 * ========================================================================== */
(function () {
    'use strict';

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
        var fromUrl = new URLSearchParams(location.search).get('_token') || '';
        if (fromUrl) {
            saveToken(fromUrl);
            var u = new URL(location.href);
            u.searchParams.delete('_token');
            history.replaceState(null, '', u.pathname + u.search + u.hash);
        }
        return fromUrl;
    }

    var TOKEN = (function () {
        var fromUrl = readTokenParam();
        try {
            if (parent && parent.getAppToken) {
                var t = parent.getAppToken();
                if (t && t.token) {
                    saveToken(t.token);
                    return t.token;
                }
            }
        } catch (e) {
        }
        return readStoredToken() || fromUrl;
    })();
    var BASE = document.baseURI;

    /**
     * 在 Erupt SPA 内跳转自定义页面。
     * 自定义页面运行在 iframe 中，直接访问 erupt-api/tpl/** 会脱离 SPA 登录态并返回 401，
     * 因此改为修改父级路由 hash，由 Erupt 自己带登录态加载目标页。
     * @param {String} route 形如 study/user-setting
     */
    function openTpl(route) {
        var hash = '#/tpl/' + String(route || '').replace(/^#?\/?(tpl\/)?/, '');
        try {
            if (window.parent && window.parent !== window && window.parent.location) {
                window.parent.location.hash = hash;
                return;
            }
        } catch (e) {
        }
        window.location.hash = hash;
    }

    /* 所有带 data-tpl 的链接统一走 SPA 路由，避免 401 */
    document.addEventListener('click', function (e) {
        var el = e.target && e.target.closest ? e.target.closest('[data-tpl]') : null;
        if (!el) return;
        e.preventDefault();
        openTpl(el.getAttribute('data-tpl'));
    });

    function fetchSetting() {
        var url = new URL('erupt-api/study/user-setting/me', BASE);
        return fetch(url, {headers: {token: TOKEN}}).then(function (res) {
            if (res.status === 401) {
                try {
                    parent.location.reload();
                } catch (e) {
                    location.reload();
                }
                throw new Error('登录已失效');
            }
            return res.json().catch(function () {
                return null;
            });
        }).then(function (json) {
            return (json && json.success) ? json.data : null;
        });
    }

    function renderGuide() {
        var mask = document.createElement('div');
        mask.className = 'token-guard';
        mask.innerHTML =
            '<div class="token-guard-card">' +
            '<div class="tg-icon" aria-hidden="true">未绑定</div>' +
            '<h2>尚未绑定小程序 Token</h2>' +
            '<p>使用自习室功能前，需要先在「用户设置」中绑定微信小程序登录凭据（Token），绑定完成后回到本页面刷新即可。</p>' +
            '<a class="btn primary" href="#/tpl/study/user-setting" data-tpl="study/user-setting">前往用户设置</a>' +
            '</div>';
        document.body.innerHTML = '';
        document.body.appendChild(mask);
    }

    window.StudyTokenGuard = {
        TOKEN: TOKEN,
        BASE: BASE,
        openTpl: openTpl,
        /**
         * 校验 token 绑定状态：已绑定则执行 onBound，未绑定则渲染引导卡片。
         * @param {Function} onBound 已绑定时的回调
         */
        ensure: function (onBound) {
            return fetchSetting().then(function (data) {
                var token = data && data.token ? String(data.token).trim() : '';
                if (token) {
                    if (typeof onBound === 'function') onBound();
                    return;
                }
                renderGuide();
            }).catch(function () {
                /* 读取设置失败时不阻断页面，交由各接口自身的错误处理 */
                if (typeof onBound === 'function') onBound();
            });
        }
    };
})();
