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

    /**
     * 已购套餐卡片：凭证详情与 AI 助手共用，基础信息来自凭证，参数来自套餐详情。
     * @param {Object} item 凭证里的套餐记录（含 packageId / packageName）
     * @param {Object} [detail] package/v2/detail 返回
     * @param {String} [error] 详情加载失败原因
     * @returns {String}
     */
    function cardHtml(item, detail, error) {
        const p = item || {};
        const name = (detail && detail.packageName) || p.packageName;
        const typeTag = detail && detail.packageTypeStr
            ? '<span class="tag pause">' + esc(detail.packageTypeStr) + '</span>'
            : '';
        const head = '<div class="pkg-head"><div class="pkg-name">' + esc(dash(name)) + '</div>' + typeTag + '</div>';
        if (!detail) {
            const note = error
                ? '<div class="pkg-order"><span class="k">套餐详情</span><span class="v err-line">加载失败：'
                + esc(error) + '</span></div>'
                : '<div class="pkg-order"><span class="k">套餐详情</span><span class="v">加载中…</span></div>';
            return head + note;
        }
        const venueCount = Array.isArray(detail.venueList) ? detail.venueList.length : 0;
        return head
            + '<div class="pkg-meta">'
            + '<div><span class="k">售价</span><span class="v">'
            + esc(StudyFormat.money(detail.packageAccountPriceYuan)) + '</span></div>'
            + '<div><span class="k">可用时长</span><span class="v">'
            + esc(dash(detail.consumeUseNumDesc)) + '</span></div>'
            + '<div><span class="k">有效期</span><span class="v">'
            + esc(dash(detail.validTimeDesc)) + '</span></div>'
            + '<div><span class="k">可用时段</span><span class="v">'
            + esc(dash(detail.settleHourDesc)) + '</span></div>'
            + '<div><span class="k">可用区域</span><span class="v">'
            + esc(dash(detail.useAreasDesc)) + '</span></div>'
            + '<div><span class="k">限购</span><span class="v">'
            + esc(dash(detail.buyPerNumDesc)) + '</span></div>'
            + '<div><span class="k">可用门店</span><span class="v">'
            + (venueCount ? venueCount + ' 家' : '—') + '</span></div>'
            + '<div><span class="k">套餐ID</span><span class="v">'
            + esc(dash(p.packageId)) + '</span></div>'
            + '</div>'
            + (detail.packageDesc
                ? '<div class="pkg-order"><span class="k">套餐说明</span><span class="v">'
                + esc(detail.packageDesc) + '</span></div>'
                : '');
    }

    /**
     * 门店选项归一化：同时兼容筛选接口与套餐详情里的门店结构。
     * @param {Array<Object>} list
     * @returns {Array<{id:String, name:String, address:String, areas:Array<{id:String, name:String}>}>}
     */
    function normalizeVenues(list) {
        return (Array.isArray(list) ? list : []).map(v => {
            if (!v) return null;
            const id = v.id !== null && v.id !== undefined ? v.id : v.venueId;
            if (id === null || id === undefined || String(id) === '0') return null;
            const rawAreas = Array.isArray(v.venueAreaList) ? v.venueAreaList
                : (Array.isArray(v.areas) ? v.areas : []);
            return {
                id: String(id),
                name: v.venueName || v.name || ('门店 #' + id),
                address: v.venueAddress || v.address || '',
                areas: rawAreas.map(a => {
                    if (!a) return null;
                    const areaId = a.areaId !== null && a.areaId !== undefined ? a.areaId : a.id;
                    if (areaId === null || areaId === undefined) return null;
                    return {
                        id: String(areaId),
                        name: a.areaName || a.name || '未命名区域'
                    };
                }).filter(Boolean)
            };
        }).filter(Boolean);
    }

    /**
     * 座位区域筛选项：同名区域合并，值用逗号连接多个门店下的区域 ID。
     * @param {Array<Object>} venues normalizeVenues 的结果
     * @param {String} [venueId] 仅统计指定门店；为空时统计全部门店
     * @returns {Array<{label:String, value:String}>}
     */
    function areaGroups(venues, venueId) {
        const map = new Map();
        (venues || [])
            .filter(v => !venueId || String(v.id) === String(venueId))
            .forEach(v => (v.areas || []).forEach(area => {
                const label = String(area.name || '').trim();
                if (!label) return;
                let group = map.get(label);
                if (!group) {
                    group = {label: label, ids: []};
                    map.set(label, group);
                }
                group.ids.push(String(area.id));
            }));
        return Array.from(map.values())
            .sort((a, b) => a.label.localeCompare(b.label, 'zh-CN'))
            .map(group => {
                group.ids.sort((a, b) => Number(a) - Number(b));
                return {label: group.label, value: group.ids.join(',')};
            });
    }

    /**
     * 渲染下拉选项并尽量保留当前选中值。
     * @param {HTMLSelectElement} select
     * @param {String} placeholder 空值选项文案
     * @param {Array<{label:String, value:String}>} items
     */
    function setSelectOptions(select, placeholder, items) {
        if (!select) return;
        const current = select.value;
        const options = items || [];
        select.innerHTML = '<option value="">' + esc(placeholder) + '</option>'
            + options.map(item => '<option value="' + esc(item.value) + '">'
                + esc(item.label) + '</option>').join('');
        if (current && options.some(item => String(item.value) === current)) {
            select.value = current;
        }
    }

    /**
     * 读取套餐列表的标准筛选条件。
     * @param {{venue?:*, area?:*, type?:*, onSale?:*, duration?:*, keyword?:*}} selectors
     * @returns {{venueId:String, venueAreaId:String, packageType:String,
     *            onSale:String, consumeUseNumDesc:String, packageName:String}}
     */
    function readFilters(selectors) {
        const s = selectors || {};
        const valueOf = target => {
            const el = typeof target === 'string' ? document.querySelector(target) : target;
            return el ? String(el.value || '') : '';
        };
        const keyword = typeof s.keyword === 'string' ? document.querySelector(s.keyword) : s.keyword;
        return {
            venueId: valueOf(s.venue),
            venueAreaId: valueOf(s.area),
            packageType: valueOf(s.type),
            onSale: valueOf(s.onSale),
            consumeUseNumDesc: valueOf(s.duration),
            packageName: keyword ? String(keyword.value || '').trim() : ''
        };
    }

    function firstDefined(...values) {
        for (const value of values) {
            if (value !== null && value !== undefined && value !== '') return value;
        }
        return null;
    }

    function firstNumber(...values) {
        for (const value of values) {
            if (value === null || value === undefined || value === '') continue;
            const n = Number(value);
            if (Number.isFinite(n)) return n;
        }
        return 0;
    }

    /**
     * 合并数据库套餐记录与小程序实时详情；实时数据优先，缺省时回退数据库与列表行。
     * @param {Object} db package-catalog/{id} 返回
     * @param {Object} live package/v2/detail/{id} 返回
     * @param {Object} [fallback] 列表行，接口都缺字段时兜底
     * @returns {Object}
     */
    function mergeDetail(db, live, fallback) {
        const d = db || {};
        const l = live || {};
        const f = fallback || {};
        const dbVenues = normalizeVenues(d.venueList);
        const liveVenues = normalizeVenues(l.venueList);
        const fallbackVenues = normalizeVenues(f.venueList);
        return {
            packageId: firstDefined(d.packageId, l.packageId, f.packageId),
            name: firstDefined(l.packageName, d.packageName, f.packageName) || '',
            typeStr: firstDefined(l.packageTypeStr, d.packageTypeStr, f.packageTypeStr) || '',
            packageType: firstDefined(l.packageType, d.packageType, f.packageType),
            price: firstNumber(l.packageAccountPriceYuan, d.price, f.price),
            originalPrice: firstNumber(l.originalPriceYuan, d.originalPrice, f.originalPrice),
            consumeUseNumDesc: firstDefined(l.consumeUseNumDesc, d.consumeUseNumDesc,
                f.consumeUseNumDesc) || '',
            maxPerBuyNum: firstDefined(d.maxPerBuyNum, f.maxPerBuyNum, l.maxPerBuyNum),
            venues: liveVenues.length ? liveVenues : (dbVenues.length ? dbVenues : fallbackVenues),
            dbVenues: dbVenues,
            liveVenues: liveVenues,
            db: d,
            live: l,
            dbOk: !!db,
            liveOk: !!live
        };
    }

    /**
     * 并发读取数据库与实时详情并合并；单个接口失败不影响另一个。
     * @param {Number|String} packageId
     * @param {Object} [fallback] 列表行
     * @returns {Promise<Object>} mergeDetail 的结果，另带 dbError / liveError
     */
    async function fetchDetail(packageId, fallback) {
        const results = await Promise.allSettled([
            api('package-catalog/' + packageId),
            api('package/v2/detail/' + packageId)
        ]);
        const db = results[0].status === 'fulfilled' ? results[0].value : null;
        const live = results[1].status === 'fulfilled' ? results[1].value : null;
        const detail = mergeDetail(db, live, fallback);
        detail.dbError = results[0].status === 'rejected' ? results[0].reason : null;
        detail.liveError = results[1].status === 'rejected' ? results[1].reason : null;
        return detail;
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
        fetchDurationOptions: fetchDurationOptions,
        cardHtml: cardHtml,
        normalizeVenues: normalizeVenues,
        areaGroups: areaGroups,
        setSelectOptions: setSelectOptions,
        readFilters: readFilters,
        mergeDetail: mergeDetail,
        fetchDetail: fetchDetail
    };
})();
