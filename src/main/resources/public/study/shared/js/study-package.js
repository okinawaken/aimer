/* ==========================================================================
 * 自习室 · 套餐领域
 * 统一套餐展示与筛选的纯函数：每小时价格、可用时长、限购数量、购买数量与类型分组。
 * 依赖 study-common.js 提供的 esc。
 * ========================================================================== */
(function () {
    'use strict';

    /**
     * 每小时价格：¥ 前缀，极小值补足 4 位小数；空值或非法值返回空串。
     * @param {*} v
     * @returns {String}
     */
    function formatPriceHour(v) {
        if (v === null || v === undefined || v === '') return '';
        const n = Number(v);
        if (!Number.isFinite(n)) return '';
        const digits = n > 0 && n < 0.01 ? 4 : 2;
        return '¥' + n.toFixed(digits);
    }

    /**
     * 每小时价格单元格。
     * @param {Object} row
     * @returns {String}
     */
    function priceHourCell(row) {
        const text = formatPriceHour(row.priceHour);
        return text ? '<span class="price-hour-cell">' + esc(text) + '</span>' : '<span class="muted">—</span>';
    }

    /**
     * 可用时长单元格：直接展示上游文案。
     * @param {Object} row
     * @returns {String}
     */
    function durationCell(row) {
        const text = row.consumeUseNumDesc;
        return text ? '<span class="duration-cell">' + esc(text) + '</span>' : '<span class="muted">—</span>';
    }

    /**
     * 限购数量：上游未返回或非正数时返回 null。
     * @param {Object} row
     * @returns {Number|null}
     */
    function limitValue(row) {
        const num = Number(row.maxPerBuyNum);
        if (row.maxPerBuyNum === null || row.maxPerBuyNum === undefined || row.maxPerBuyNum === ''
            || !Number.isFinite(num) || num <= 0) {
            return null;
        }
        return num;
    }

    /**
     * 限购数量文案，如「3 份」。
     * @param {Object} row
     * @param {String} [emptyText] 无限制时的文案，默认「—」
     * @returns {String}
     */
    function limitText(row, emptyText) {
        const num = limitValue(row);
        if (num !== null) return num + ' 份';
        return emptyText === undefined ? '—' : emptyText;
    }

    /**
     * 限购数量单元格。
     * @param {Object} row
     * @returns {String}
     */
    function limitCell(row) {
        const num = limitValue(row);
        if (num === null) return '<span class="muted">—</span>';
        return '<span class="count-cell">' + num + '<span class="count-unit">份</span></span>';
    }

    /**
     * 购买数量归一化：至少 1；传入 max 时不超过上限。
     * @param {*} v
     * @param {Number} [max]
     * @returns {Number}
     */
    function clampQty(v, max) {
        const n = Math.floor(Number(v));
        if (!Number.isFinite(n) || n < 1) return 1;
        return (max === null || max === undefined) ? n : Math.min(n, max);
    }

    /**
     * 合并同名套餐类型：同一展示名称可能对应多个历史编码，值用逗号连接。
     * @param {Array<{id:*, name:String}>} items
     * @returns {Array<{label:String, value:String}>}
     */
    function groupTypeOptions(items) {
        const map = new Map();
        (items || []).filter(t => t && t.id !== null && t.id !== undefined).forEach(t => {
            const label = t.name || '未知';
            const code = Number(t.id) || 0;
            let group = map.get(label);
            if (!group) {
                group = {label: label, codes: [], first: code};
                map.set(label, group);
            }
            group.codes.push(String(t.id));
            group.first = Math.min(group.first, code);
        });
        return Array.from(map.values())
            .sort((a, b) => a.first - b.first)
            .map(group => ({label: group.label, value: group.codes.join(',')}));
    }

    /**
     * 拉取套餐类型选项（原始编码项）。
     * @returns {Promise<Array<{id:String, name:String}>>}
     */
    async function fetchTypeOptions() {
        const opt = await api('package/v2/opt-list');
        return ((opt && opt.packageTypeList) || [])
            .filter(t => t && t.id !== null && t.id !== undefined)
            .map(t => ({id: String(t.id), name: t.name || '未知'}));
    }

    /**
     * 拉取去重后的可用时长选项。
     * @param {Object} query 与列表查询一致的筛选条件（不含时长本身）
     * @returns {Promise<Array<String>>}
     */
    async function fetchDurationOptions(query) {
        const list = await api('package-catalog/duration-options', {query: query});
        return Array.from(new Set((list || [])
            .filter(v => v !== null && v !== undefined)
            .map(v => String(v).trim())
            .filter(Boolean)));
    }

    window.StudyPackage = {
        formatPriceHour: formatPriceHour,
        priceHourCell: priceHourCell,
        durationCell: durationCell,
        limitValue: limitValue,
        limitText: limitText,
        limitCell: limitCell,
        clampQty: clampQty,
        groupTypeOptions: groupTypeOptions,
        fetchTypeOptions: fetchTypeOptions,
        fetchDurationOptions: fetchDurationOptions
    };
})();
