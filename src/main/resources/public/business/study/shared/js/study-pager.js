/* ==========================================================================
 * 自习室 · 列表分页
 * 统一页码序列、分页条渲染与页码归一化，供各领域列表页复用。
 * 依赖页面存在 #pageInfo / #btnPrev / #btnNext / #pageNums（#pageJump 可选）。
 * ========================================================================== */
(function () {
    'use strict';

    /**
     * 页码序列：总页数少时全展示，多时保留首尾并在当前页附近展开。
     * @param {Number} current 当前页（从 1 开始）
     * @param {Number} pages 总页数
     * @returns {Array<Number|String>}
     */
    function pageItems(current, pages) {
        if (pages <= 7) {
            return Array.from({length: pages}, (_, i) => i + 1);
        }
        if (current <= 4) {
            return [1, 2, 3, 4, 5, '…', pages];
        }
        if (current >= pages - 3) {
            return [1, '…', pages - 4, pages - 3, pages - 2, pages - 1, pages];
        }
        return [1, '…', current - 1, current, current + 1, '…', pages];
    }

    function totalPages(total, pageSize) {
        return Math.max(1, Math.ceil(Math.max(0, Number(total) || 0) / Math.max(1, Number(pageSize) || 1)));
    }

    /**
     * 将请求页码归一化到合法范围。
     * @param {Number} p 请求页码
     * @param {Number} total 总条数
     * @param {Number} pageSize 每页条数
     * @returns {Number|null} 非整数时返回 null
     */
    function clamp(p, total, pageSize) {
        if (!Number.isInteger(p)) return null;
        return Math.min(Math.max(1, p), totalPages(total, pageSize));
    }

    /**
     * 渲染分页条并返回归一化后的页码。
     * @param {{total:Number, pageSize:Number, pageIndex:Number}} opts
     * @returns {{pages:Number, pageIndex:Number}}
     */
    function render(opts) {
        const options = opts || {};
        const pages = totalPages(options.total, options.pageSize);
        const pageIndex = Math.min(Math.max(1, Number(options.pageIndex) || 1), pages);

        const info = document.getElementById('pageInfo');
        if (info) info.innerHTML = '第 <b>' + pageIndex + '</b> / <b>' + pages + '</b> 页';

        const prev = document.getElementById('btnPrev');
        if (prev) prev.disabled = pageIndex <= 1;
        const next = document.getElementById('btnNext');
        if (next) next.disabled = pageIndex >= pages;

        const nums = document.getElementById('pageNums');
        if (nums) {
            nums.innerHTML = pageItems(pageIndex, pages).map(p => {
                if (p === '…') return '<span class="page-ellipsis" aria-hidden="true">…</span>';
                const current = p === pageIndex;
                return '<button type="button" class="page-btn page-num' + (current ? ' is-current' : '') + '"'
                    + ' data-page="' + p + '" aria-label="第 ' + p + ' 页"'
                    + (current ? ' aria-current="page"' : '') + '>' + p + '</button>';
            }).join('');
        }

        const jump = document.getElementById('pageJump');
        if (jump) {
            jump.value = '';
            jump.max = String(pages);
        }
        return {pages: pages, pageIndex: pageIndex};
    }

    /**
     * 把分页条上的控件绑定到列表控制器（StudyList.create 的返回值）。
     * 页面只需保留 #pageSize / #btnPrev / #btnNext / #pageNums / #pageJump 这几个节点。
     * @param {{setPageSize:Function, goPrev:Function, goNext:Function, goToPage:Function}} list
     */
    function bind(list) {
        if (!list) return;
        const size = document.getElementById('pageSize');
        if (size) size.addEventListener('change', e => list.setPageSize(e.target.value));
        const prev = document.getElementById('btnPrev');
        if (prev) prev.addEventListener('click', () => list.goPrev());
        const next = document.getElementById('btnNext');
        if (next) next.addEventListener('click', () => list.goNext());
        const nums = document.getElementById('pageNums');
        if (nums) nums.addEventListener('click', e => {
            const btn = e.target.closest('[data-page]');
            if (btn) list.goToPage(Number(btn.dataset.page));
        });
        const jump = document.getElementById('pageJump');
        if (jump) jump.addEventListener('keydown', e => {
            if (e.key !== 'Enter') return;
            const p = Number(e.target.value);
            if (Number.isInteger(p)) list.goToPage(p);
        });
    }

    /**
     * 用统一骨架填充 [data-pager] 占位节点，避免各页面重复抄写分页条。
     * 可配置：data-page-size（默认选中）、data-page-size-options（逗号分隔）、data-pager-label。
     * @param {HTMLElement|String} container 容器节点或选择器
     */
    function mount(container) {
        const el = typeof container === 'string' ? document.querySelector(container) : container;
        if (!el || el.dataset.pagerReady === '1') return;
        el.dataset.pagerReady = '1';
        const options = String(el.dataset.pageSizeOptions || '20,50,100')
            .split(',').map(v => v.trim()).filter(Boolean);
        const selected = String(el.dataset.pageSize || options[options.length - 1] || 50);
        const label = el.dataset.pagerLabel || '分页导航';
        el.innerHTML = '<div class="pager-info">'
            + '<span id="pageInfo">第 <b>1</b> / <b>1</b> 页</span>'
            + '</div>'
            + '<nav class="pager-nav" aria-label="' + label + '">'
            + '<button class="page-btn page-arrow" id="btnPrev" type="button">上一页</button>'
            + '<span class="page-nums" id="pageNums"></span>'
            + '<button class="page-btn page-arrow" id="btnNext" type="button">下一页</button>'
            + '</nav>'
            + '<div class="pager-tools">'
            + '<label class="pager-size">每页'
            + '<select id="pageSize" data-combo data-combo-compact data-combo-width="72">'
            + options.map(v => '<option value="' + v + '"' + (v === selected ? ' selected' : '') + '>'
                + v + '</option>').join('')
            + '</select></label>'
            + '<label class="pager-jump">跳至'
            + '<input type="number" id="pageJump" min="1" inputmode="numeric" aria-label="跳转页码">'
            + '页</label>'
            + '</div>';
        if (window.StudySelect) window.StudySelect.enhanceAll(el);
    }

    function mountAll() {
        document.querySelectorAll('[data-pager]').forEach(mount);
    }

    /* 页面脚本都在 body 末尾、分页条之后加载，这里同步补齐占位节点，
       保证随后的 StudyPager.bind(list) 能拿到 #pageSize 等控件 */
    mountAll();

    window.StudyPager = {
        pageItems: pageItems,
        clamp: clamp,
        render: render,
        bind: bind,
        mount: mount,
        mountAll: mountAll
    };
})();
