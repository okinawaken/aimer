/* ==========================================================================
 * 自习室 · Token / appid 绑定守卫
 * 在加载任何上游数据前，先校验当前用户是否已绑定小程序 token 并选择 appid；
 * 未完成时渲染引导卡片，跳转至「用户设置」补齐配置。
 * 依赖 study-common.js 提供的 TOKEN / BASE 与 data-tpl 点击代理，
 * 各 tpl 页面在初始化前调用 StudyTokenGuard.ensure(onBound)。
 * ========================================================================== */
(function () {
    'use strict';

    function fetchSetting() {
        var url = new URL('erupt-api/business/study/user-setting/me', BASE);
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

    function renderGuide(missing) {
        var appidMissing = missing && missing.appid;
        var tokenMissing = missing && missing.token;
        var title = '尚未绑定小程序 Token';
        var desc = '使用自习室功能前，需要先绑定微信小程序登录凭据（Token）：可在「用户设置」中填写，也可在「凭证管理」中为当前账号选用 Token。完成后回到本页面刷新即可。';
        if (appidMissing && tokenMissing) {
            title = '尚未完成小程序配置';
            desc = '使用自习室功能前，需要先选择小程序 appid 并绑定登录凭据（Token）：可在「用户设置」中一次完成，也可在「凭证管理」中为当前账号选用 Token。完成后回到本页面刷新即可。';
        } else if (appidMissing) {
            title = '尚未选择小程序 appid';
            desc = '使用自习室功能前，需要先选择所属的微信小程序：可在「用户设置」中选择，也可在「凭证管理」中为当前账号选用 Token 时一并保存。完成后回到本页面刷新即可。';
        }
        var mask = document.createElement('div');
        mask.className = 'token-guard';
        mask.innerHTML =
            '<div class="token-guard-card">' +
            '<div class="tg-icon" aria-hidden="true">未配置</div>' +
            '<h2>' + title + '</h2>' +
            '<p>' + desc + '</p>' +
            '<div class="tg-actions">' +
            '<a class="btn primary" href="#/tpl/study/user-setting" data-tpl="study/user-setting">前往用户设置</a>' +
            '<a class="btn" href="#/tpl/study/token-record" data-tpl="study/token-record">前往凭证管理</a>' +
            '</div>' +
            '</div>';
        document.body.innerHTML = '';
        document.body.appendChild(mask);
    }

    window.StudyTokenGuard = {
        /**
         * 校验 token 与 appid：都就绪时执行 onBound，否则渲染引导卡片。
         * @param {Function} onBound 已就绪时的回调
         */
        ensure: function (onBound) {
            return fetchSetting().then(function (data) {
                var token = data && data.token ? String(data.token).trim() : '';
                var appid = data && data.appid ? String(data.appid).trim() : '';
                if (token && appid) {
                    if (typeof onBound === 'function') onBound();
                    return;
                }
                renderGuide({appid: !appid, token: !token});
            }).catch(function () {
                /* 读取设置失败时不阻断页面，交由各接口自身的错误处理 */
                if (typeof onBound === 'function') onBound();
            });
        }
    };
})();
