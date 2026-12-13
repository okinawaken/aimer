/* ==========================================================================
 * 自习室 · 套餐领域
 * 统一套餐展示与筛选的纯函数：可用时长、限购数量、购买数量与类型分组。
 * 依赖 study-common.js 提供的 esc。
 * ========================================================================== */
(function () {
    'use strict';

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
     * 套餐类型选项：后端按「名称 + 编码数组」列表返回，直接转成下拉选项并保持后端顺序。
     * @param {Array<{packageTypeName:String, packageTypeValues:Array}>} packageTypes
     * @returns {Array<{label:String, value:String}>}
     */
    function typeGroups(packageTypes) {
        return (Array.isArray(packageTypes) ? packageTypes : [])
            .filter(item => item && item.packageTypeName && Array.isArray(item.packageTypeValues) && item.packageTypeValues.length)
            .map(item => ({label: item.packageTypeName, value: item.packageTypeValues.join(',')}));
    }

    /**
     * 可用时长选项归一化：hours 为小时筛选值，label 为后端换算好的展示文案。
     * @param {Array<{hours:*, label:String}>} list
     * @returns {Array<{hours:Number, label:String}>}
     */
    function durationItems(list) {
        const seen = new Set();
        return (Array.isArray(list) ? list : [])
            .map(item => {
                const hours = Number(item && item.hours);
                if (!Number.isFinite(hours) || hours <= 0 || seen.has(hours)) return null;
                seen.add(hours);
                return {hours: hours, label: item.label || (hours + ' 小时以内')};
            })
            .filter(Boolean);
    }

    /**
     * 拉取套餐筛选可选项：套餐类型、可用时长与门店，前端与 AI 助手共用同一接口。
     * @param {Object} query 与列表查询一致的筛选条件（不含时长上限本身）
     * @returns {Promise<{packageTypes:Array<{label:String, value:String}>,
     *                    durations:Array<{hours:Number, label:String}>, venues:Array}>}
     */
    async function fetchFilterOptions(query) {
        const options = await api('package-catalog/filter-options', {query: query}) || {};
        return {
            packageTypes: typeGroups(options.packageTypes),
            durations: durationItems(options.durations),
            venues: normalizeVenues(options.venues)
        };
    }

    /* 详情页富文本白名单：脚本、表单与嵌入对象整段丢弃，其余未知标签只保留内部内容 */
    const DESC_DROP_TAGS = new Set(['script', 'style', 'iframe', 'frame', 'frameset', 'object', 'embed',
        'applet', 'link', 'meta', 'base', 'form', 'input', 'textarea', 'select', 'option', 'button',
        'canvas', 'audio', 'video', 'svg', 'noscript', 'template']);
    const DESC_ALLOWED_TAGS = new Set(['p', 'div', 'span', 'br', 'hr', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
        'strong', 'b', 'em', 'i', 'u', 's', 'del', 'ins', 'sub', 'sup', 'small', 'mark', 'ul', 'ol', 'li',
        'blockquote', 'pre', 'code', 'a', 'img', 'table', 'thead', 'tbody', 'tfoot', 'tr', 'th', 'td',
        'figure', 'figcaption', 'section', 'article', 'header', 'footer', 'center', 'font', 'dl', 'dt', 'dd']);

    /**
     * 判断详情页内容中的链接或图片地址是否安全：仅放行 http(s)、mailto/tel、相对地址与 base64 图片。
     * @param {String} value
     * @param {Boolean} isImage
     * @returns {Boolean}
     */
    function isSafeDescUrl(value, isImage) {
        const url = String(value || '').trim();
        if (!url) return false;
        /* 先去掉空白与控制字符，避免 "java\nscript:" 之类的绕过 */
        const normalized = url.replace(/[\s\u0000-\u001f\u007f]+/g, '');
        if (/^data:/i.test(normalized)) {
            return isImage && /^data:image\/(?:png|jpe?g|gif|webp|bmp);base64,/i.test(normalized);
        }
        if (/^[a-z][a-z0-9+.-]*:/i.test(normalized)) {
            if (isImage) return /^https?:/i.test(normalized);
            return /^(?:https?|mailto|tel):/i.test(normalized);
        }
        return true;
    }

    /**
     * 清洗详情页富文本节点：按白名单移除危险标签与属性，链接补新窗口打开，图片补懒加载。
     * @param {ParentNode} root
     */
    function sanitizeDescNode(root) {
        Array.from(root.childNodes).forEach(node => {
            if (node.nodeType === 3) return;
            if (node.nodeType !== 1) {
                node.remove();
                return;
            }
            const tag = node.tagName.toLowerCase();
            if (DESC_DROP_TAGS.has(tag)) {
                node.remove();
                return;
            }
            sanitizeDescNode(node);
            if (!DESC_ALLOWED_TAGS.has(tag)) {
                const parent = node.parentNode;
                if (parent) {
                    while (node.firstChild) parent.insertBefore(node.firstChild, node);
                    node.remove();
                }
                return;
            }
            Array.from(node.attributes).forEach(attr => {
                const name = attr.name.toLowerCase();
                const allowed = (tag === 'a' && (name === 'href' || name === 'title'))
                    || (tag === 'img' && ['src', 'alt', 'title', 'width', 'height'].includes(name))
                    || ((tag === 'td' || tag === 'th') && (name === 'colspan' || name === 'rowspan'))
                    || (tag === 'ol' && (name === 'start' || name === 'type'));
                if (!allowed) node.removeAttribute(attr.name);
            });
            if (tag === 'a') {
                const href = node.getAttribute('href');
                if (!href || !isSafeDescUrl(href, false)) {
                    node.removeAttribute('href');
                } else {
                    node.setAttribute('target', '_blank');
                    node.setAttribute('rel', 'noopener noreferrer');
                }
            }
            if (tag === 'img') {
                const src = node.getAttribute('src');
                if (!src || !isSafeDescUrl(src, true)) {
                    node.remove();
                    return;
                }
                node.setAttribute('loading', 'lazy');
                node.setAttribute('decoding', 'async');
            }
        });
    }

    /**
     * 套餐详情页内容：兼容富文本 HTML 与纯文本，富文本按白名单清洗后输出。
     * @param {*} raw 上游 descPageContent
     * @returns {String}
     */
    function descContentHtml(raw) {
        let content = raw === null || raw === undefined ? '' : String(raw).trim();
        if (!content) return '';
        /* 上游可能把内容再包一层 JSON 字符串 */
        if (content.charAt(0) === '"' || content.charAt(0) === '{' || content.charAt(0) === '[') {
            try {
                const parsed = JSON.parse(content);
                if (typeof parsed === 'string') content = parsed.trim();
            } catch (e) {
            }
        }
        if (!content) return '';
        const tpl = document.createElement('template');
        tpl.innerHTML = content;
        if (!tpl.content.querySelector('*')) {
            return esc(content).replace(/\r?\n/g, '<br>');
        }
        sanitizeDescNode(tpl.content);
        Array.from(tpl.content.querySelectorAll('table')).forEach(table => {
            if (!table.parentNode) return;
            const wrap = document.createElement('div');
            wrap.className = 'rich-table-wrap';
            table.parentNode.insertBefore(wrap, table);
            wrap.appendChild(table);
        });
        return tpl.innerHTML;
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
        const descContent = descContentHtml(detail.descPageContent);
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
                : '')
            + (descContent
                ? '<div class="pkg-desc"><span class="k">详情内容</span>'
                + '<div class="rich-block"><div class="rich-content">' + descContent + '</div></div></div>'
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
     * @param {{venue?:*, area?:*, type?:*, onSale?:*, duration?:*, price?:*, keyword?:*}} selectors
     * @returns {{venueId:String, venueAreaId:String, packageType:String,
     *            onSale:String, maxTotalHours:String, maxPrice:String, packageName:String}}
     */
    function readFilters(selectors) {
        const s = selectors || {};
        const valueOf = target => {
            const el = typeof target === 'string' ? document.querySelector(target) : target;
            return el ? String(el.value || '').trim() : '';
        };
        const keyword = typeof s.keyword === 'string' ? document.querySelector(s.keyword) : s.keyword;
        return {
            venueId: valueOf(s.venue),
            venueAreaId: valueOf(s.area),
            packageType: valueOf(s.type),
            onSale: valueOf(s.onSale),
            maxTotalHours: valueOf(s.duration),
            maxPrice: valueOf(s.price),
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
        durationCell: durationCell,
        limitValue: limitValue,
        limitText: limitText,
        limitCell: limitCell,
        clampQty: clampQty,
        groupTypeOptions: groupTypeOptions,
        fetchTypeOptions: fetchTypeOptions,
        fetchFilterOptions: fetchFilterOptions,
        cardHtml: cardHtml,
        descContentHtml: descContentHtml,
        normalizeVenues: normalizeVenues,
        areaGroups: areaGroups,
        setSelectOptions: setSelectOptions,
        readFilters: readFilters,
        mergeDetail: mergeDetail,
        fetchDetail: fetchDetail
    };
})();
