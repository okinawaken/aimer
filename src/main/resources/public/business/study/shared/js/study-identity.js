/* ==========================================================================
 * 自习室 · 用户身份展示
 * 统一用户展示名、头像文字、手机号脱敏与用户单元格，供各领域页面复用。
 * 依赖 study-common.js 提供的 esc。
 * ========================================================================== */
(function () {
    'use strict';

    /**
     * 用户展示名：昵称 → 用户名 →（可选）手机号 → 兜底文案。
     * @param {Object} row 用户或其关联记录
     * @param {{mobile?:Boolean, fallback?:String|Function, empty?:String}} [opts]
     * @returns {String}
     */
    function displayName(row, opts) {
        const options = opts || {};
        if (!row) return options.empty || '未命名用户';
        const name = row.nickname || row.userName;
        if (name) return name;
        if (options.mobile && row.mobile) return row.mobile;
        if (typeof options.fallback === 'function') return options.fallback(row);
        return options.fallback || '未命名用户';
    }

    /**
     * 头像文字：展示名首字，纯装饰。
     */
    function avatarText(row, opts) {
        const name = String(displayName(row, opts)).trim();
        return name ? Array.from(name)[0].toUpperCase() : '—';
    }

    /**
     * 手机号脱敏。
     * @param {*} v 手机号
     * @param {String} [emptyText] 空值兜底，默认空串
     */
    function maskMobile(v, emptyText) {
        const s = String(v === null || v === undefined ? '' : v).trim();
        if (!s) return emptyText === undefined ? '' : emptyText;
        if (s.length >= 7) return s.slice(0, 3) + '****' + s.slice(-4);
        return s;
    }

    /**
     * 用户单元格：头像 + 展示名 + 详情入口（可附加内容）。
     * @param {Object} row
     * @param {{action?:String, detailLabel?:String, id?:*, extraHtml?:String, nameOpts?:Object}} [opts]
     */
    function userCell(row, opts) {
        const options = opts || {};
        const name = esc(displayName(row, options.nameOpts));
        const id = options.id !== undefined ? options.id : row.id;
        const action = options.action || 'detail';
        const detailLabel = options.detailLabel || '详情';
        const handle = row.userName && row.nickname && row.userName !== row.nickname
            ? '<span class="user-handle">@' + esc(row.userName) + '</span>'
            : '';
        return '<span class="td-val user">'
            + '<span class="user-avatar" aria-hidden="true">' + esc(avatarText(row, options.nameOpts)) + '</span>'
            + '<span class="user-meta">'
            + '<span class="user-line">'
            + '<button class="user-link" type="button" data-act="' + action + '" data-id="' + esc(id) + '"'
            + ' title="' + esc(displayName(row, options.nameOpts)) + ' · 查看' + detailLabel + '"'
            + ' aria-label="查看 ' + esc(displayName(row, options.nameOpts)) + ' 的' + detailLabel + '">'
            + name + '</button>'
            + (options.extraHtml || '')
            + '</span>'
            + handle
            + '</span>'
            + '</span>';
    }

    window.StudyIdentity = {
        displayName: displayName,
        avatarText: avatarText,
        maskMobile: maskMobile,
        userCell: userCell
    };
})();
