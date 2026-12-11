/* ==========================================================================
 * 自习室 · 列表页控制器
 * 统一分页状态、请求序号、筛选标签、骨架 / 空 / 错误态与分页条渲染。
 * 依赖 study-common.js 提供的 esc、study-pager.js、study-filter.js。
 *
 * 用法：
 *   const list = StudyList.create({
 *     fetch: ({pageIndex, pageSize}) => api('xxx', {query: {pageIndex, pageSize}}),
 *     skeleton: {columns: [{sk: 'sk-id'}, {tdClass: 'sk-user-cell', sk: 'sk-user'}]},
 *     empty: {colspan: 7, title: '没有匹配的数据', icon: 'search'},
 *     renderRows: rows => { ... },
 *     onPager: ({rows, total, pageIndex, pageSize}) => { ... },
 *     filters: {baseline: '展示全部数据', fields: [...]}
 *   });
 *   list.load();
 * ========================================================================== */
(function () {
    'use strict';

    const ICONS = {
        search: '<svg viewBox="0 0 24 24" aria-hidden="true">'
            + '<circle cx="10.5" cy="10.5" r="6" fill="none" stroke="currentColor" stroke-width="1.5"/>'
            + '<path d="m15 15 4.2 4.2" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>'
            + '</svg>',
        pin: '<svg viewBox="0 0 24 24" aria-hidden="true">'
            + '<path d="M12 21s7-5.6 7-12a7 7 0 1 0-14 0c0 6.4 7 12 7 12Z" fill="none" stroke="currentColor" stroke-width="1.5"/>'
            + '<circle cx="12" cy="9" r="2.4" fill="none" stroke="currentColor" stroke-width="1.5"/>'
            + '</svg>',
        alert: '<svg viewBox="0 0 24 24" aria-hidden="true">'
            + '<circle cx="12" cy="12" r="8" fill="none" stroke="currentColor" stroke-width="1.5"/>'
            + '<path d="M12 8v5M12 16.2v.1" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>'
            + '</svg>'
    };

    /**
     * 渲染骨架行。
     * @param {HTMLElement} tbody
     * @param {{columns:Array<{tdClass?:String,label?:String,sk?:String}>, rows?:Number}} [config]
     */
    function renderSkeleton(tbody, config) {
        if (!tbody) return;
        const options = config || {};
        const columns = options.columns || [{sk: 'sk'}];
        const rowCount = options.rows || 6;
        tbody.classList.remove('is-fresh');
        tbody.setAttribute('aria-busy', 'true');
        tbody.innerHTML = Array.from({length: rowCount}, function () {
            return '<tr class="skeleton-row">' + columns.map(function (column) {
                return '<td' + (column.tdClass ? ' class="' + column.tdClass + '"' : '')
                    + (column.label ? ' data-label="' + esc(column.label) + '"' : '') + '>'
                    + '<span class="sk ' + (column.sk || 'sk') + '"></span></td>';
            }).join('') + '</tr>';
        }).join('');
    }

    /**
     * 渲染空结果行。
     * @param {HTMLElement} tbody
     * @param {{colspan?:Number, title?:String, desc?:String, icon?:String}} [config]
     */
    function renderEmpty(tbody, config) {
        if (!tbody) return;
        const options = config || {};
        tbody.classList.remove('is-fresh');
        tbody.setAttribute('aria-busy', 'false');
        tbody.innerHTML = '<tr class="is-empty-row"><td class="empty" colspan="' + (options.colspan || 1) + '">'
            + '<div class="tbl-empty">' + (ICONS[options.icon] || ICONS.search)
            + '<p class="tbl-empty-title">' + esc(options.title || '没有匹配的数据') + '</p>'
            + '<p class="tbl-empty-desc">' + esc(options.desc || '试试放宽筛选条件，或清除全部筛选后重新查看。') + '</p>'
            + '<button class="btn sm" type="button" data-clear-filters>清除筛选</button>'
            + '</div></td></tr>';
    }

    /**
     * 渲染加载失败行。
     * @param {HTMLElement} tbody
     * @param {{colspan?:Number, message?:String}} [config]
     */
    function renderError(tbody, config) {
        if (!tbody) return;
        const options = config || {};
        tbody.classList.remove('is-fresh');
        tbody.setAttribute('aria-busy', 'false');
        tbody.innerHTML = '<tr class="is-empty-row"><td class="empty" colspan="' + (options.colspan || 1) + '">'
            + '<div class="tbl-empty">' + ICONS.alert
            + '<p class="tbl-empty-title">加载失败</p>'
            + '<p class="tbl-empty-desc">' + esc(options.message || '请稍后重试') + '</p>'
            + '<button class="btn sm" type="button" data-retry>重新加载</button>'
            + '</div></td></tr>';
    }

    /**
     * 筛选标签控制器：字段声明式配置，清空后自动回到第一页查询。
     * @param {{baseline:String, fields:Array, onChange?:Function, beforeSearch?:Function}} config
     * @param {Function} search
     */
    function createFilters(config, search) {
        const options = config || {};
        const fields = options.fields || [];

        const valueOf = function (field) {
            if (field.get) return field.get();
            if (!field.selector) return '';
            const el = document.querySelector(field.selector);
            return el ? String(el.value || '').trim() : '';
        };

        const chips = function () {
            return fields.map(function (field) {
                const value = valueOf(field);
                if (value === '' || value === null || value === undefined) return null;
                const text = field.text ? field.text(value) : value;
                return {key: field.key, label: field.label + ' · ' + text};
            }).filter(Boolean);
        };

        const render = function () {
            StudyFilter.renderChips({
                chips: chips(),
                baseline: options.baseline,
                togglePanel: true
            });
        };

        const run = async function (key) {
            if (options.onChange) options.onChange(key);
            if (options.beforeSearch) await options.beforeSearch(key);
            return search();
        };

        const clear = function (key) {
            const field = fields.find(function (item) {
                return item.key === key;
            });
            if (!field) return Promise.resolve();
            if (field.clear) {
                field.clear();
            } else if (field.selector) {
                const el = document.querySelector(field.selector);
                if (el) el.value = '';
            }
            return run(key);
        };

        const clearAll = function () {
            fields.forEach(function (field) {
                if (field.clear) {
                    field.clear();
                } else if (field.selector) {
                    const el = document.querySelector(field.selector);
                    if (el) el.value = '';
                }
            });
            return run();
        };

        return {render: render, clear: clear, clearAll: clearAll, chips: chips};
    }

    /**
     * 创建列表控制器。
     * @param {Object} options
     * @returns {Object}
     */
    function create(options) {
        const opts = options || {};
        const defaultPageSize = Number(opts.pageSize) || 50;
        const tbody = function () {
            return document.getElementById(opts.tbodyId || 'tbody');
        };

        let pageIndex = 1;
        let pageSize = defaultPageSize;
        let total = 0;
        let rows = [];
        let seq = 0;
        let filters = null;
        let lastError = false;

        const renderPager = function () {
            const state = StudyPager.render({total: total, pageSize: pageSize, pageIndex: pageIndex});
            pageIndex = state.pageIndex;
            if (opts.onPager) {
                opts.onPager({
                    rows: rows,
                    total: total,
                    pageIndex: pageIndex,
                    pageSize: pageSize,
                    error: lastError
                });
            } else {
                const el = document.getElementById('totalText');
                if (el) el.textContent = '共 ' + total + ' 条';
            }
        };

        const load = async function () {
            const current = ++seq;
            if (filters) filters.render();
            const box = tbody();
            renderSkeleton(box, opts.skeleton);
            try {
                const data = await opts.fetch({pageIndex: pageIndex, pageSize: pageSize});
                /* 只接受最后一次请求的结果，避免慢响应覆盖新筛选 */
                if (current !== seq) return;
                const nextRows = (data && data.rows) || [];
                const nextTotal = Number((data && data.total) || 0);
                const pages = Math.max(1, Math.ceil(nextTotal / pageSize));
                if (pageIndex > pages) {
                    pageIndex = pages;
                    return load();
                }
                rows = nextRows;
                total = nextTotal;
                lastError = false;
                if (rows.length) {
                    if (opts.renderRows) opts.renderRows(rows);
                } else {
                    renderEmpty(box, opts.empty);
                }
                if (box) box.setAttribute('aria-busy', 'false');
                renderPager();
                if (opts.onLoaded) {
                    opts.onLoaded({rows: rows, total: total, pageIndex: pageIndex, pageSize: pageSize});
                }
            } catch (e) {
                if (current !== seq) return;
                rows = [];
                total = 0;
                lastError = true;
                renderError(box, Object.assign({}, opts.empty, {message: e.message}));
                if (opts.onError) opts.onError(e);
                renderPager();
            }
        };

        const search = function () {
            pageIndex = 1;
            return load();
        };

        const goToPage = function (p) {
            const target = StudyPager.clamp(p, total, pageSize);
            if (target === null || target === pageIndex) return;
            pageIndex = target;
            load();
            window.scrollTo({top: 0, behavior: 'smooth'});
        };

        const setPageSize = function (value) {
            pageSize = Number(value) || defaultPageSize;
            const el = document.getElementById('pageSize');
            if (el) el.value = String(pageSize);
            pageIndex = 1;
            return load();
        };

        if (opts.filters) filters = createFilters(opts.filters, search);

        const sizeEl = document.getElementById('pageSize');
        if (sizeEl) sizeEl.value = String(pageSize);

        return {
            load: load,
            search: search,
            reload: load,
            reloadFirstPage: function () {
                pageIndex = 1;
                return load();
            },
            invalidate: function () {
                seq++;
            },
            goToPage: goToPage,
            goPrev: function () {
                goToPage(pageIndex - 1);
            },
            goNext: function () {
                goToPage(pageIndex + 1);
            },
            setPageSize: setPageSize,
            renderPager: renderPager,
            get rows() {
                return rows;
            },
            get total() {
                return total;
            },
            get pageIndex() {
                return pageIndex;
            },
            get pageSize() {
                return pageSize;
            },
            get filters() {
                return filters;
            }
        };
    }

    /**
     * 绑定表体里的通用操作：清除筛选、重新加载，其余按钮交给 onClick。
     * @param {Object} list StudyList.create 返回的控制器
     * @param {{tbodyId?:String, onClear?:Function, onClick?:Function}} [options]
     */
    function bindTable(list, options) {
        const opts = options || {};
        const tbody = document.getElementById(opts.tbodyId || 'tbody');
        if (!tbody) return;
        tbody.addEventListener('click', e => {
            if (e.target.closest('[data-clear-filters]')) {
                if (opts.onClear) opts.onClear();
                else if (list.filters) list.filters.clearAll();
                return;
            }
            if (e.target.closest('[data-retry]')) {
                list.load();
                return;
            }
            if (opts.onClick) opts.onClick(e);
        });
    }

    window.StudyList = {
        create: create,
        bindTable: bindTable,
        renderSkeleton: renderSkeleton,
        renderEmpty: renderEmpty,
        renderError: renderError
    };
})();
