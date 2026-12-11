/* ==========================================================================
 * 自习室 · 项目风格下拉框增强
 * 原生 select 继续承担取值、表单语义与既有 change 监听；
 * 页面只需给 select 加 data-combo，脚本会生成与套餐中心一致的下拉外观。
 * 依赖 study-common.js 提供的 esc。
 *
 *   <select id="x" data-combo></select>                    普通宽度（100%）
 *   <select data-combo data-combo-width="168"></select>   固定宽度
 *   <select data-combo data-combo-compact></select>       分页器里的紧凑高度
 *   <select data-combo data-combo-inline></select>        门店切换等行内场景
 *   <select data-combo data-combo-searchable
 *           data-combo-placeholder="搜索门店"
 *           data-combo-empty-text="没有匹配的门店"
 *           data-combo-maxlength="64"></select>            可输入过滤
 * ========================================================================== */
(function () {
    'use strict';

    const instances = new WeakSet();

    function enhance(select) {
        if (!select || select.tagName !== 'SELECT' || select.multiple) return;
        if (instances.has(select) || select.dataset.comboReady === '1') return;
        instances.add(select);
        select.dataset.comboReady = '1';

        /* 可搜索模式：输入框可编辑，按输入内容过滤选项；占位/空结果文案可由页面声明 */
        const searchable = select.hasAttribute('data-combo-searchable');
        const emptyText = select.getAttribute('data-combo-empty-text') || '暂无可选项';

        const combo = document.createElement('div');
        combo.className = 'select-combo';
        combo.dataset.studyCombo = '1';
        if (select.dataset.comboWidth) combo.style.width = select.dataset.comboWidth + 'px';
        if (select.hasAttribute('data-combo-compact')) combo.classList.add('is-compact');
        if (select.hasAttribute('data-combo-inline')) combo.classList.add('is-inline');

        const input = document.createElement('input');
        input.type = 'text';
        input.className = 'combo-input select-combo-input';
        input.readOnly = !searchable;
        input.autocomplete = 'off';
        input.setAttribute('role', 'combobox');
        input.setAttribute('aria-expanded', 'false');
        input.setAttribute('aria-haspopup', 'listbox');
        if (searchable) input.setAttribute('aria-autocomplete', 'list');
        const maxLength = Number(select.getAttribute('data-combo-maxlength'));
        if (maxLength > 0) input.maxLength = maxLength;
        const inputId = (select.id || 'study-select') + 'Input';
        input.id = inputId;

        const menu = document.createElement('div');
        menu.className = 'combo-menu is-floating';
        if (select.hasAttribute('data-combo-compact')) menu.classList.add('is-compact');
        menu.hidden = true;
        const optionsBox = document.createElement('div');
        optionsBox.className = 'combo-options';
        optionsBox.setAttribute('role', 'listbox');
        menu.appendChild(optionsBox);

        const toggle = document.createElement('button');
        toggle.type = 'button';
        toggle.className = 'combo-toggle';
        toggle.tabIndex = -1;
        toggle.setAttribute('aria-label', '展开选项');
        toggle.innerHTML = '<svg viewBox="0 0 12 12" width="12" height="12" aria-hidden="true">'
            + '<path d="M2.5 4.5 6 8l3.5-3.5" fill="none" stroke="currentColor" stroke-width="1.6" '
            + 'stroke-linecap="round" stroke-linejoin="round"/></svg>';

        combo.appendChild(input);
        combo.appendChild(toggle);
        /* 菜单挂到 body：弹窗、抽屉的 overflow 与 transform 都不会裁剪或错位它 */
        document.body.appendChild(menu);

        /* 有 label[for] 时把标签指向可见输入框；包裹式 label 则天然关联 */
        let label = null;
        if (select.id) {
            try {
                label = document.querySelector('label[for="' + CSS.escape(select.id) + '"]');
            } catch (e) {
                label = null;
            }
        }
        if (label) {
            label.htmlFor = inputId;
        } else if (select.getAttribute('aria-label')) {
            input.setAttribute('aria-label', select.getAttribute('aria-label'));
        } else if (!select.closest('label')) {
            input.setAttribute('aria-label', '选择');
        }

        select.parentNode.insertBefore(combo, select);
        combo.appendChild(select);
        select.classList.add('combo-native');
        select.setAttribute('tabindex', '-1');
        select.setAttribute('aria-hidden', 'true');

        let active = -1;
        let items = [];
        let query = '';

        const syncDisplay = () => {
            const option = select.options[select.selectedIndex];
            const text = option ? option.textContent.trim() : '';
            const hasValue = option && String(option.value) !== '';
            /* 占位文案允许页面动态更新（如门店数量变化） */
            const placeholderText = select.getAttribute('data-combo-placeholder') || '';
            /* 用户正在输入时不要覆盖输入内容；关闭菜单后会再次同步回已选项 */
            if (!query) {
                if (searchable && !hasValue && placeholderText) {
                    input.value = '';
                    input.placeholder = placeholderText;
                } else {
                    input.value = text;
                    input.placeholder = placeholderText || text || '请选择';
                }
            }
            input.disabled = select.disabled;
            toggle.disabled = select.disabled;
            combo.hidden = select.hidden;
            combo.classList.toggle('is-disabled', select.disabled);
            if (select.hidden && !menu.hidden) {
                menu.hidden = true;
                combo.classList.remove('is-open', 'is-up');
                input.setAttribute('aria-expanded', 'false');
                query = '';
            }
        };

        const visibleItems = () => Array.from(select.options)
            .map((option, index) => ({option, index}))
            .filter(item => !item.option.hidden && !item.option.disabled);

        const renderMenu = () => {
            const all = visibleItems();
            if (query) {
                const needle = query.toLowerCase();
                /* 搜索时排除“全部/请选择”这类空值项，并优先展示前缀命中的选项 */
                items = all.filter(item => String(item.option.value) !== ''
                        && item.option.textContent.toLowerCase().includes(needle))
                    .sort((a, b) => {
                        const at = a.option.textContent.trim().toLowerCase();
                        const bt = b.option.textContent.trim().toLowerCase();
                        return (at.startsWith(needle) ? 0 : 1) - (bt.startsWith(needle) ? 0 : 1)
                            || at.localeCompare(bt, 'zh-CN');
                    });
            } else {
                items = all;
            }
            if (!items.length) {
                optionsBox.innerHTML = '<div class="combo-empty">' + esc(emptyText) + '</div>';
                active = -1;
                input.removeAttribute('aria-activedescendant');
                return;
            }
            if (active < 0 || active >= items.length) {
                const selectedPos = items.findIndex(item => item.index === select.selectedIndex);
                active = selectedPos >= 0 ? selectedPos : 0;
            }
            optionsBox.innerHTML = items.map((item, pos) => {
                const selected = item.index === select.selectedIndex;
                const cls = 'combo-option' + (pos === active ? ' is-active' : '')
                    + (selected ? ' is-selected' : '');
                return '<button type="button" class="' + cls + '" role="option"'
                    + ' id="' + inputId + 'Opt' + pos + '" aria-selected="' + selected + '"'
                    + ' data-index="' + pos + '">'
                    + '<span class="name">' + esc(item.option.textContent) + '</span></button>';
            }).join('');
            input.setAttribute('aria-activedescendant', inputId + 'Opt' + active);
            const activeEl = optionsBox.querySelector('.is-active');
            if (activeEl) {
                /* 只滚菜单自身，避免把弹窗或页面一起带着滚 */
                const top = activeEl.offsetTop;
                const bottom = top + activeEl.offsetHeight;
                if (top < menu.scrollTop) menu.scrollTop = top;
                else if (bottom > menu.scrollTop + menu.clientHeight) {
                    menu.scrollTop = bottom - menu.clientHeight;
                }
            }
        };

        /* 菜单用 fixed 挂在视口上，不进入弹窗 body 的滚动裁剪；
           上方空间不足时向上展开，高度不超过当前可用空间 */
        const positionMenu = () => {
            const rect = input.getBoundingClientRect();
            const gap = 5;
            const margin = 8;
            const viewportW = document.documentElement.clientWidth || window.innerWidth;
            const viewportH = document.documentElement.clientHeight || window.innerHeight;
            const maxMenu = combo.classList.contains('is-compact') ? 220 : 300;
            const spaceBelow = viewportH - rect.bottom - gap - margin;
            const spaceAbove = rect.top - gap - margin;
            const openUp = spaceBelow < 220 && spaceAbove > spaceBelow;
            const width = Math.min(rect.width, viewportW - margin * 2);
            combo.classList.toggle('is-up', openUp);
            menu.style.left = Math.max(margin, Math.min(rect.left, viewportW - margin - width)) + 'px';
            menu.style.width = width + 'px';
            menu.style.right = 'auto';
            if (openUp) {
                menu.style.top = 'auto';
                menu.style.bottom = (viewportH - rect.top + gap) + 'px';
                menu.style.maxHeight = Math.max(48, Math.min(maxMenu, spaceAbove)) + 'px';
            } else {
                menu.style.top = (rect.bottom + gap) + 'px';
                menu.style.bottom = 'auto';
                menu.style.maxHeight = Math.max(48, Math.min(maxMenu, spaceBelow)) + 'px';
            }
        };

        const open = keepQuery => {
            if (!menu.hidden || select.disabled) return;
            if (!keepQuery) query = '';
            positionMenu();
            combo.classList.add('is-open');
            input.setAttribute('aria-expanded', 'true');
            menu.hidden = false;
            active = -1;
            renderMenu();
        };

        const close = () => {
            if (menu.hidden) return;
            menu.hidden = true;
            combo.classList.remove('is-open', 'is-up');
            input.setAttribute('aria-expanded', 'false');
            input.removeAttribute('aria-activedescendant');
            active = -1;
            query = '';
            syncDisplay();
        };

        const choose = pos => {
            const item = items[pos];
            if (!item) return;
            const changed = select.selectedIndex !== item.index;
            query = '';
            select.selectedIndex = item.index;
            syncDisplay();
            close();
            if (changed) select.dispatchEvent(new Event('change', {bubbles: true}));
            input.focus();
        };

        const move = step => {
            if (!items.length) return;
            active = active < 0 ? 0 : (active + step + items.length) % items.length;
            renderMenu();
        };

        input.addEventListener('click', () => open(false));
        if (searchable) {
            input.addEventListener('focus', () => {
                input.select();
                open(false);
            });
            input.addEventListener('input', () => {
                query = input.value.trim();
                if (menu.hidden) open(true);
                else renderMenu();
            });
        }
        input.addEventListener('keydown', e => {
            if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
                e.preventDefault();
                if (menu.hidden) open(false);
                else move(e.key === 'ArrowDown' ? 1 : -1);
            } else if (e.key === 'Enter') {
                e.preventDefault();
                if (menu.hidden) open(false);
                else choose(active);
            } else if (e.key === ' ' && !searchable) {
                e.preventDefault();
                if (menu.hidden) open(false);
                else choose(active);
            } else if (e.key === 'Escape') {
                close();
            } else if (e.key === 'Home') {
                e.preventDefault();
                active = 0;
                renderMenu();
            } else if (e.key === 'End') {
                e.preventDefault();
                active = items.length - 1;
                renderMenu();
            } else if (e.key === 'Tab') {
                close();
            }
        });
        input.addEventListener('blur', e => {
            if (!combo.contains(e.relatedTarget) && !menu.contains(e.relatedTarget)) close();
        });
        toggle.addEventListener('mousedown', e => e.preventDefault());
        toggle.addEventListener('click', () => {
            if (menu.hidden) open(false);
            else close();
        });
        optionsBox.addEventListener('mousedown', e => e.preventDefault());
        optionsBox.addEventListener('click', e => {
            const option = e.target.closest('.combo-option');
            if (option) choose(Number(option.dataset.index));
        });
        optionsBox.addEventListener('mouseover', e => {
            const option = e.target.closest('.combo-option');
            if (!option) return;
            const pos = Number(option.dataset.index);
            if (pos === active) return;
            active = pos;
            optionsBox.querySelectorAll('.combo-option').forEach(el => {
                el.classList.toggle('is-active', Number(el.dataset.index) === pos);
            });
            input.setAttribute('aria-activedescendant', inputId + 'Opt' + pos);
        });
        document.addEventListener('pointerdown', e => {
            if (!menu.hidden && !combo.contains(e.target) && !menu.contains(e.target)) close();
        });
        /* 视口或所在弹层滚动后菜单位置会失效，直接收起；菜单自身滚动不处理 */
        const closeOnViewportChange = e => {
            if (menu.hidden) return;
            if (e && e.target && menu.contains(e.target)) return;
            close();
        };
        window.addEventListener('scroll', closeOnViewportChange, true);
        window.addEventListener('resize', closeOnViewportChange);

        /* 页面可能直接改 value / selectedIndex：拦截后立即同步显示 */
        ['value', 'selectedIndex'].forEach(prop => {
            const desc = Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype, prop);
            if (!desc) return;
            Object.defineProperty(select, prop, {
                configurable: true,
                get() {
                    return desc.get.call(this);
                },
                set(value) {
                    desc.set.call(this, value);
                    syncDisplay();
                }
            });
        });

        select.addEventListener('change', syncDisplay);
        const observer = new MutationObserver(() => {
            syncDisplay();
            if (!menu.hidden) renderMenu();
        });
        observer.observe(select, {
            childList: true,
            attributes: true,
            attributeFilter: ['hidden', 'disabled']
        });

        syncDisplay();
    }

    function enhanceAll(root) {
        (root || document).querySelectorAll('select[data-combo]').forEach(enhance);
    }

    window.StudySelect = {
        enhance: enhance,
        enhanceAll: enhanceAll
    };

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => enhanceAll());
    } else {
        enhanceAll();
    }
})();
