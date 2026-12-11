/* ==========================================================================
 * 自习室 · 批量生成 / 同步
 * 统一区间校验、二次确认、提交、按钮忙碌态与提交后的刷新时机。
 * 依赖 study-common.js（$ / api / toast）与可选的 study-confirm.js。
 *
 * 用法：
 *   const batch = StudyBatch.create({
 *     mask: '#batchMask', start: '#startUserId', end: '#endUserId',
 *     submitBtn: '#btnBatchSubmit', syncBtn: '#btnSync',
 *     noun: '用户', startField: 'startUserId', endField: 'endUserId',
 *     batchApi: 'token/record/batch', syncApi: 'token/record/sync',
 *     confirmText: count => `本次将为 ${count} 个用户生成 Token，确认继续？`,
 *     syncText: '将从库中最大用户 ID 开始向上探测，确认继续？',
 *     afterSubmit: () => list.reloadFirstPage(),
 *     afterSync: () => list.reloadFirstPage()
 *   });
 * ========================================================================== */
(function () {
    'use strict';

    /* 保留按钮原始 innerHTML 与宽度，兼容带图标的同步按钮 */
    function buttonBusy(btn, text) {
        if (!btn) return function () {
        };
        const html = btn.innerHTML;
        const width = btn.offsetWidth;
        btn.disabled = true;
        btn.style.minWidth = width ? width + 'px' : '';
        btn.textContent = text;
        return function () {
            btn.disabled = false;
            btn.innerHTML = html;
            btn.style.minWidth = '';
        };
    }

    function create(options) {
        const opts = options || {};
        let lastFocus = null;

        const startEl = function () {
            return $(opts.start);
        };
        const endEl = function () {
            return $(opts.end);
        };

        const open = function () {
            lastFocus = document.activeElement;
            const start = startEl();
            const end = endEl();
            if (start) start.value = '';
            if (end) end.value = '';
            const mask = $(opts.mask);
            if (mask) mask.classList.add('show');
            if (start) setTimeout(function () {
                start.focus();
            }, 60);
        };

        const close = function () {
            const mask = $(opts.mask);
            if (mask) mask.classList.remove('show');
            if (lastFocus && typeof lastFocus.focus === 'function') {
                try {
                    lastFocus.focus();
                } catch (e) {
                }
            }
            lastFocus = null;
        };

        const submit = async function () {
            const start = Number(startEl() && startEl().value);
            const end = Number(endEl() && endEl().value);
            if (!Number.isInteger(start) || start < 1) {
                return toast('请填写正确的起始' + opts.noun + ' ID', false);
            }
            if (!Number.isInteger(end) || end < 1) {
                return toast('请填写正确的结束' + opts.noun + ' ID', false);
            }
            if (end < start) {
                return toast('结束' + opts.noun + ' ID 不能小于起始' + opts.noun + ' ID', false);
            }

            const count = end - start + 1;
            if (count > (opts.confirmThreshold || 200) && typeof window.studyConfirm === 'function') {
                const ok = await window.studyConfirm(opts.confirmText(count), {
                    title: '批量生成确认',
                    okText: '继续生成'
                });
                if (!ok) return;
            }

            const btn = $(opts.submitBtn);
            if (btn && btn.disabled) return;
            const restore = buttonBusy(btn, '提交中…');
            try {
                const body = {};
                body[opts.startField] = start;
                body[opts.endField] = end;
                await api(opts.batchApi, {method: 'POST', body: body});
                toast('任务已提交，正在后台生成');
                close();
                setTimeout(function () {
                    if (opts.afterSubmit) opts.afterSubmit();
                }, opts.refreshDelay || 2000);
            } catch (e) {
                toast('提交失败：' + e.message, false);
            } finally {
                restore();
            }
        };

        const sync = async function () {
            if (typeof window.studyConfirm === 'function') {
                const ok = await window.studyConfirm(opts.syncText, {
                    title: opts.syncTitle || ('同步新增' + opts.noun),
                    okText: '开始同步'
                });
                if (!ok) return;
            }

            const btn = $(opts.syncBtn);
            if (btn && btn.disabled) return;
            const restore = buttonBusy(btn, '同步中…');
            try {
                await api(opts.syncApi, {method: 'POST'});
                toast('同步任务已提交，正在后台执行');
                setTimeout(function () {
                    if (opts.afterSync) opts.afterSync();
                }, opts.syncDelay || 2000);
            } catch (e) {
                toast('同步失败：' + e.message, false);
            } finally {
                restore();
            }
        };

        return {open: open, close: close, submit: submit, sync: sync};
    }

    /**
     * 绑定批量弹窗的固定入口：同步、打开、取消、提交与点击遮罩关闭。
     * @param {{open:Function, close:Function, submit:Function, sync:Function}} batch
     */
    function bind(batch) {
        if (!batch) return;
        const on = function (selector, fn) {
            const el = $(selector);
            if (el) el.addEventListener('click', fn);
        };
        on('#btnSync', function () {
            batch.sync();
        });
        on('#btnBatch', function () {
            batch.open();
        });
        on('#btnBatchCancel', function () {
            batch.close();
        });
        on('#btnBatchSubmit', function () {
            batch.submit();
        });
        const mask = $('#batchMask');
        if (mask) {
            mask.addEventListener('click', function (e) {
                if (e.target === mask) batch.close();
            });
        }
    }

    window.StudyBatch = {create: create, bind: bind};
})();
