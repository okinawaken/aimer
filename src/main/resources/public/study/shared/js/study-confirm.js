/* ==========================================================================
   自习室 · 项目风格确认弹窗
   替代浏览器原生 confirm()，复用 study.css 的弹层与按钮样式。
   用法：if (!(await studyConfirm('确认删除？', {title: '删除任务', okText: '删除', danger: true}))) return;
   ========================================================================== */
(function () {
    if (window.studyConfirm) return;

    let mask = null;
    let resolveCurrent = null;
    let lastFocus = null;

    function close(ok) {
        if (!mask) return;
        mask.classList.remove('show');
        const resolve = resolveCurrent;
        resolveCurrent = null;
        if (lastFocus && typeof lastFocus.focus === 'function') {
            try {
                lastFocus.focus();
            } catch (e) {
            }
        }
        lastFocus = null;
        if (resolve) resolve(ok);
    }

    function build() {
        mask = document.createElement('div');
        mask.className = 'mask confirm-mask';
        mask.innerHTML = `
      <div class="modal confirm" role="alertdialog" aria-modal="true" aria-labelledby="studyConfirmTitle" aria-describedby="studyConfirmMsg">
        <h3 id="studyConfirmTitle">操作确认</h3>
        <div class="body"><p class="confirm-msg" id="studyConfirmMsg"></p></div>
        <div class="foot">
          <button class="btn" type="button" data-act="cancel">取消</button>
          <button class="btn primary" type="button" data-act="ok">确定</button>
        </div>
      </div>`;
        document.body.appendChild(mask);

        mask.addEventListener('click', e => {
            if (e.target === mask) {
                close(false);
                return;
            }
            const btn = e.target.closest('button[data-act]');
            if (btn) close(btn.dataset.act === 'ok');
        });
        mask.addEventListener('keydown', e => {
            if (e.key === 'Escape') {
                e.preventDefault();
                close(false);
                return;
            }
            if (e.key !== 'Tab') return;
            /* 焦点陷阱：Tab / Shift+Tab 在弹窗按钮间循环，不逃到背景页面 */
            const buttons = Array.from(mask.querySelectorAll('button[data-act]'));
            if (!buttons.length) return;
            const first = buttons[0];
            const last = buttons[buttons.length - 1];
            if (e.shiftKey && document.activeElement === first) {
                e.preventDefault();
                last.focus();
            } else if (!e.shiftKey && document.activeElement === last) {
                e.preventDefault();
                first.focus();
            }
        });
    }

    window.studyConfirm = function (message, options) {
        const opts = options || {};
        if (resolveCurrent) close(false);
        if (!mask) build();

        mask.querySelector('#studyConfirmTitle').textContent = opts.title || '操作确认';
        mask.querySelector('#studyConfirmMsg').textContent = message || '';
        const cancelBtn = mask.querySelector('button[data-act="cancel"]');
        const okBtn = mask.querySelector('button[data-act="ok"]');
        cancelBtn.textContent = opts.cancelText || '取消';
        okBtn.textContent = opts.okText || '确定';
        okBtn.className = 'btn ' + (opts.danger ? 'danger-solid' : 'primary');

        lastFocus = document.activeElement;
        mask.classList.add('show');
        okBtn.focus();

        return new Promise(resolve => {
            resolveCurrent = resolve;
        });
    };
})();
