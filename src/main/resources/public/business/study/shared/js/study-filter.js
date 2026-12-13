/* ==========================================================================
 * 自习室 · 筛选标签
 * 统一已选筛选条件的渲染与清空，供各领域列表页复用。
 * 依赖 study-common.js 提供的 esc。
 * ========================================================================== */
(function () {
    'use strict';

    /**
     * 读取 select 当前选中项的展示文案。
     * @param {HTMLSelectElement} select
     * @returns {String}
     */
    function selectedOptionText(select) {
        const option = select.options[select.selectedIndex];
        return option ? option.textContent.trim() : '';
    }

    /**
     * 渲染已选筛选标签。
     * @param {{chips:Array<{key:String,label:String}>, baseline:String, boxSelector?:String, togglePanel?:Boolean}} opts
     */
    function renderChips(opts) {
        const options = opts || {};
        const box = document.querySelector(options.boxSelector || '#activeFilters');
        if (!box) return;
        const chips = options.chips || [];
        if (options.togglePanel) {
            const panel = document.querySelector('.study-filter') || document.querySelector('.filter-panel');
            if (panel) panel.classList.toggle('is-filtered', chips.length > 0);
        }
        if (!chips.length) {
            box.innerHTML = '<span class="filter-baseline">' + options.baseline + '</span>';
            return;
        }
        box.innerHTML = chips.map(chip => '<button type="button" class="filter-chip" data-chip="' + chip.key
            + '" title="移除该筛选" aria-label="移除筛选：' + esc(chip.label) + '"><span>' + esc(chip.label) + '</span>'
            + '<svg viewBox="0 0 12 12" aria-hidden="true"><path d="M3 3l6 6M9 3l-6 6" fill="none" '
            + 'stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg></button>').join('');
    }

    /**
     * 清空指定表单控件。
     * @param {Array<String>} selectors
     */
    function clearInputs(selectors) {
        (selectors || []).forEach(selector => {
            const el = document.querySelector(selector);
            if (el) el.value = '';
        });
    }

    window.StudyFilter = {
        selectedOptionText: selectedOptionText,
        renderChips: renderChips,
        clearInputs: clearInputs
    };
})();
