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

    window.StudyPager = {
        pageItems: pageItems,
        clamp: clamp,
        render: render
    };
})();
