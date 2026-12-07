/* ==========================================================================
 * 自习室 · 下单向导
 * 三步：选择用户（切换绑定 Token）→ 选择套餐/门店/数量并下单 → 查看订单。
 * 依赖 study-common.js 提供的 $ / api / toast / esc / dash / openTpl，
 * 以及 study-confirm.js 提供的 studyConfirm。
 * ========================================================================== */
(function () {
    'use strict';

    const STORAGE_KEY = 'study_order_wizard_state';
    const PAGE_SIZE = 12;
    const MAX_QTY = 99;
    const MAX_USER_ROWS = 20;
    const STEP_META = [
        {n: 1, title: '选择用户', hint: '按手机号查询并切换执行身份'},
        {n: 2, title: '选择套餐', hint: '挑选套餐、门店与购买数量'},
        {n: 3, title: '查看订单', hint: '核对新订单与历史订单'}
    ];
    const DEFAULT_USER_HINT = '填写任一条件后查询；选择用户会切换当前后台账号绑定的小程序 Token，后续下单与订单查询都以该用户执行。';

    const state = {
        step: 1,
        user: null,
        searched: false,
        userResults: [],
        userTotal: 0,
        selectedUserId: null,
        package: null,
        packageRows: [],
        packagePage: 1,
        packageTotal: 0,
        pkgFilters: defaultPkgFilters(),
        venues: [],
        venueId: null,
        qty: 1,
        createdOrder: null,
        orders: [],
        ordersLoaded: false,
        busy: {
            searchUser: false,
            bind: false,
            searchPkg: false,
            order: false,
            orders: false
        }
    };

    let userSearchSeq = 0;
    let detailSeq = 0;
    let durationSeq = 0;
    let durationTimer = null;
    let venueOptions = [];
    let typeOptions = [];
    let durationOptions = [];
    let pkgOptionsLoaded = false;
    let pkgOptionsLoading = false;
    const combos = new Map();
    let userDetailSeq = 0;
    let userDetailTrigger = null;
    let userDetailRecordId = null;
    let pkgDetailSeq = 0;
    let pkgDetailTrigger = null;
    let pkgDetailRow = null;

    /* ---------- 初始化 ---------- */

    function init() {
        loadState();
        const now = new Date();
        $('#owWatermark').textContent = String(now.getMonth() + 1).padStart(2, '0') + '.'
            + String(now.getDate()).padStart(2, '0');
        renderIdentity();
        renderStepUser('#owStep2User');
        renderStepUser('#owStep3User');
        renderUserResults();
        renderSelectedUser();
        renderConfig();
        resetPkgFilterInputs();
        updatePkgFilterNote();
        renderPkgChips();
        initCombos();
        wireEvents();
        const start = state.user ? state.step : 1;
        goStep(start);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => StudyTokenGuard.ensure(init));
    } else {
        StudyTokenGuard.ensure(init);
    }

    function wireEvents() {
        const on = (sel, evt, fn) => {
            const el = $(sel);
            if (el) el.addEventListener(evt, fn);
        };
        $('#owSteps').addEventListener('click', onStepClick);
        $('#owUserForm').addEventListener('submit', e => {
            e.preventDefault();
            searchUsers();
        });
        on('#btnUserReset', 'click', resetUserSearch);
        $('#owUserList').addEventListener('click', onUserListClick);
        $('#btnBindUser').addEventListener('click', bindUser);

        $('#owPkgForm').addEventListener('submit', e => {
            e.preventDefault();
            applyPackageSearch();
        });
        $('#btnPkgReset').addEventListener('click', resetPackageSearch);
        on('#fVenue', 'change', () => {
            renderVenueAreaOptions();
            scheduleDurationLoad();
            updatePkgFilterNote();
        });
        on('#fVenueArea', 'change', () => {
            scheduleDurationLoad();
            updatePkgFilterNote();
        });
        on('#fPackageType', 'change', () => {
            scheduleDurationLoad();
            updatePkgFilterNote();
        });
        on('#fDuration', 'change', updatePkgFilterNote);
        on('#fOnSale', 'change', () => {
            scheduleDurationLoad();
            updatePkgFilterNote();
        });
        on('#owPkgKeyword', 'input', () => {
            scheduleDurationLoad();
            updatePkgFilterNote();
        });
        on('#btnClearPkgFilters', 'click', resetPackageSearch);
        on('#owPkgChips', 'click', onPkgChipClick);

        $('#btnPkgPrev').addEventListener('click', () => {
            if (state.packagePage > 1) loadPackages(state.packagePage - 1);
        });
        $('#btnPkgNext').addEventListener('click', () => {
            const pages = Math.max(1, Math.ceil(state.packageTotal / PAGE_SIZE));
            if (state.packagePage < pages) loadPackages(state.packagePage + 1);
        });
        $('#owPkgGrid').addEventListener('click', onPackageClick);
        $('#owConfig').addEventListener('click', onConfigClick);
        $('#owConfig').addEventListener('change', onConfigChange);

        const changeUserOptions = {
            confirm: true,
            title: '更换用户',
            message: '更换用户会清空当前向导进度，已创建的订单不会删除。确认继续？',
            okText: '确认更换'
        };
        $('#btnChangeUser').addEventListener('click', () => resetWizard(changeUserOptions));
        $('#btnChangeUser2').addEventListener('click', () => resetWizard(changeUserOptions));
        $('#btnReset').addEventListener('click', () => resetWizard({
            confirm: true,
            title: '重新开始',
            message: '重新开始会清空当前向导进度，已创建的订单不会删除。确认继续？',
            okText: '确认重置'
        }));

        $('#btnReloadOrders').addEventListener('click', loadOrders);
        $('#owOrderList').addEventListener('click', e => {
            if (e.target.closest('[data-retry-orders]')) loadOrders();
        });
        $('#btnAgain').addEventListener('click', nextOrder);

        /* 用户 / 套餐详情抽屉 */
        $('#btnCloseUserDrawer').addEventListener('click', closeUserDetail);
        $('#owUserMask').addEventListener('click', closeUserDetail);
        $('#owUserDrawerBody').addEventListener('click', e => {
            if (e.target.closest('[data-close-user]')) closeUserDetail();
        });
        $('#owUserDrawerFoot').addEventListener('click', e => {
            if (e.target.closest('[data-close-user]')) {
                closeUserDetail();
            } else if (e.target.closest('[data-use-user]')) {
                useSelectedUserFromDetail();
            }
        });
        $('#btnClosePkgDrawer').addEventListener('click', closePkgDetail);
        $('#owPkgMask').addEventListener('click', closePkgDetail);
        $('#owPkgDrawerFoot').addEventListener('click', e => {
            if (e.target.closest('[data-close-pkg]')) {
                closePkgDetail();
            } else if (e.target.closest('[data-choose-pkg]')) {
                choosePkgFromDetail();
            }
        });
        document.addEventListener('keydown', e => {
            if (e.key !== 'Escape') return;
            if ($('#owPkgDrawer').classList.contains('show')) {
                closePkgDetail();
                return;
            }
            if ($('#owUserDrawer').classList.contains('show')) closeUserDetail();
        });
    }

    /* ---------- 状态持久化 ---------- */

    function loadState() {
        let saved = null;
        try {
            saved = JSON.parse(sessionStorage.getItem(STORAGE_KEY) || 'null');
        } catch (e) {
            return;
        }
        if (!saved || typeof saved !== 'object') return;
        const user = saved.user;
        if (!user || user.id == null) return;
        state.user = {
            id: user.id,
            userId: user.userId,
            userName: user.userName,
            nickname: user.nickname,
            mobile: user.mobile
        };
        state.step = Math.max(1, Math.min(3, Number(saved.step) || 1));
        if (saved.createdOrder && typeof saved.createdOrder === 'object') {
            state.createdOrder = saved.createdOrder;
        }
        if (state.step === 3 && !state.createdOrder) state.step = 2;
    }

    function persist() {
        try {
            sessionStorage.setItem(STORAGE_KEY, JSON.stringify({
                step: state.step,
                user: state.user,
                createdOrder: state.createdOrder
            }));
        } catch (e) {
            /* 隐私模式下忽略 */
        }
    }

    function clearPersisted() {
        try {
            sessionStorage.removeItem(STORAGE_KEY);
        } catch (e) {
            /* ignore */
        }
    }

    /* ---------- 通用 helper ---------- */

    function defaultPkgFilters() {
        return {
            venueId: '',
            venueAreaId: '',
            packageType: '',
            onSale: '',
            consumeUseNumDesc: '',
            packageName: ''
        };
    }

    function num(v) {
        if (v === null || v === undefined || v === '') return null;
        const n = Number(v);
        return Number.isFinite(n) ? n : null;
    }

    function firstNum(...values) {
        for (const value of values) {
            const n = num(value);
            if (n !== null) return n;
        }
        return null;
    }

    function limitLabel(row) {
        const value = StudyPackage.limitValue(row);
        return value === null ? '不限购' : '限购 ' + value + ' 份';
    }

    function fmtMoney(v) {
        const n = num(v);
        return n === null ? '—' : '¥' + n.toFixed(2);
    }

    function fmtPriceHour(v) {
        return StudyPackage.formatPriceHour(v) || '—';
    }

    function maskMobile(v) {
        return StudyIdentity.maskMobile(v, '—');
    }

    function maskToken(t) {
        const s = String(t || '');
        if (!s) return '';
        if (s.length <= 16) return s.slice(0, 4) + '…';
        return s.slice(0, 8) + '…' + s.slice(-4);
    }

    function displayName(u) {
        return StudyIdentity.displayName(u, {mobile: true});
    }

    function initial(name) {
        const s = String(name || '').trim();
        return s ? s.slice(0, 1) : '用';
    }

    function clampQty(v) {
        return StudyPackage.clampQty(v, MAX_QTY);
    }

    function fmtDateTime(v) {
        if (!v) return '—';
        return String(v).replace('T', ' ').replace(/\.\d+$/, '');
    }

    function detailItem(k, v) {
        const text = (v === null || v === undefined || v === '') ? '—' : v;
        return '<div class="item"><div class="k">' + esc(k) + '</div>'
            + '<div class="v">' + esc(text) + '</div></div>';
    }

    function announce(msg) {
        const el = $('#owAnnounce');
        if (el) el.textContent = msg;
    }

    function normVenues(list) {
        return (Array.isArray(list) ? list : [])
            .map(v => ({
                id: v && v.id !== null && v.id !== undefined ? v.id : (v ? v.venueId : null),
                name: (v && v.venueName) || '未命名门店',
                areas: v && Array.isArray(v.venueAreaList) ? v.venueAreaList : []
            }))
            .filter(v => v.id !== null && v.id !== undefined);
    }

    function currentUserRecord() {
        if (state.selectedUserId === null || state.selectedUserId === undefined) return null;
        return state.userResults.find(r => String(r.id) === String(state.selectedUserId)) || null;
    }

    /* ---------- 步骤条 ---------- */

    function stepperMax() {
        if (!state.user) return 1;
        return state.createdOrder ? 3 : 2;
    }

    function renderStepper() {
        const max = stepperMax();
        const nav = $('#owSteps');
        if (!nav) return;
        const ol = document.createElement('ol');
        ol.className = 'ow-steps';
        STEP_META.forEach(meta => {
            const done = meta.n < state.step;
            const active = meta.n === state.step;
            const available = !active && !done && meta.n <= max;
            const reachable = meta.n <= max && meta.n !== state.step;
            const li = document.createElement('li');
            li.className = 'ow-step' + (active ? ' is-active' : (done ? ' is-done' : (available ? ' is-available' : ' is-locked')));

            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'ow-step-btn';
            btn.dataset.step = String(meta.n);
            btn.disabled = !reachable;
            if (active) btn.setAttribute('aria-current', 'step');
            btn.setAttribute('aria-label', '第 ' + meta.n + ' 步：' + meta.title);
            btn.innerHTML = '<span class="n" aria-hidden="true">' + (done ? '✓' : meta.n) + '</span>'
                + '<span class="ow-step-text"><b>' + esc(meta.title) + '</b><small>' + esc(meta.hint) + '</small></span>';

            li.appendChild(btn);
            ol.appendChild(li);
        });
        nav.innerHTML = '';
        nav.appendChild(ol);
    }

    function goStep(step, opts) {
        const options = opts || {};
        const max = stepperMax();
        step = Math.max(1, Math.min(3, Number(step) || 1));
        if (step > max) step = max;
        state.step = step;
        persist();
        renderStepper();
        renderIdentity();

        [1, 2, 3].forEach(n => {
            const sec = $('#owStep' + n);
            if (!sec) return;
            sec.hidden = n !== step;
            if (n === step) {
                sec.classList.remove('is-enter');
                void sec.offsetWidth;
                sec.classList.add('is-enter');
            }
        });

        if (step === 2) {
            renderStepUser('#owStep2User');
            ensureStep2Data();
            renderConfig();
        } else if (step === 3) {
            renderStepUser('#owStep3User');
            renderSuccess();
            if (options.loadOrders !== false) loadOrders();
        }

        if (options.focus !== false) {
            const heading = $('#owStep' + step + 'Title');
            if (heading && typeof heading.focus === 'function') {
                try {
                    heading.focus({preventScroll: true});
                } catch (e) {
                    heading.focus();
                }
            }
        }
        announce('已进入第 ' + step + ' 步：' + STEP_META[step - 1].title);
    }

    function onStepClick(e) {
        const btn = e.target.closest('.ow-step-btn');
        if (!btn || btn.disabled) return;
        const step = Number(btn.dataset.step);
        if (!Number.isInteger(step) || step === state.step) return;
        if (step === 2 && !state.user) return;
        if (step === 3 && !state.createdOrder) return;
        goStep(step);
    }

    /* ---------- 第 1 步：选择用户 ---------- */

    function renderIdentity() {
        const el = $('#owIdentity');
        if (!el) return;
        if (state.user) {
            const name = displayName(state.user);
            el.dataset.empty = 'false';
            el.innerHTML = '<span class="ow-identity-avatar" aria-hidden="true">' + esc(initial(name)) + '</span>'
                + '<span class="ow-identity-main">'
                + '<span class="ow-identity-cap">当前执行用户</span>'
                + '<span class="ow-identity-name">' + esc(name) + '</span>'
                + '<span class="ow-identity-meta">' + esc(maskMobile(state.user.mobile))
                + ' · 用户 ID ' + esc(dash(state.user.userId)) + '</span>'
                + '</span>'
                + '<span class="ow-identity-state">已绑定</span>';
            return;
        }
        el.dataset.empty = 'true';
        el.innerHTML = '<span class="ow-identity-avatar" aria-hidden="true">—</span>'
            + '<span class="ow-identity-main">'
            + '<span class="ow-identity-cap">当前执行用户</span>'
            + '<span class="ow-identity-name is-empty">尚未选择</span>'
            + '<span class="ow-identity-meta">完成第 1 步后生效</span>'
            + '</span>';
    }

    function renderStepUser(selector) {
        const el = $(selector);
        if (!el) return;
        el.textContent = state.user
            ? '当前用户：' + displayName(state.user) + '（' + maskMobile(state.user.mobile) + '）'
            : '—';
    }

    function setUserHint(text, isError) {
        const el = $('#owUserHint');
        if (!el) return;
        el.textContent = text;
        el.classList.toggle('err-line', !!isError);
    }

    function readUserFilters() {
        return {
            userId: ($('#fUserId') ? $('#fUserId').value : '').trim(),
            userName: ($('#fUserName') ? $('#fUserName').value : '').trim(),
            nickname: ($('#fNickname') ? $('#fNickname').value : '').trim(),
            mobile: ($('#owMobile') ? $('#owMobile').value : '').trim()
        };
    }

    function resetUserSearch() {
        ['#fUserId', '#fUserName', '#fNickname', '#owMobile'].forEach(sel => {
            const el = $(sel);
            if (el) el.value = '';
        });
        state.searched = false;
        state.userResults = [];
        state.userTotal = 0;
        state.selectedUserId = null;
        setUserHint(DEFAULT_USER_HINT, false);
        renderUserResults();
        renderSelectedUser();
    }

    function renderUserResults(loading) {
        const box = $('#owUserList');
        if (!box) return;
        const head = $('#owUserResultHead');
        const count = $('#owUserCount');
        if (loading) {
            if (head) head.hidden = false;
            if (count) count.textContent = '…';
            box.innerHTML = Array.from({length: 4}, () => '<div class="ow-skeleton"></div>').join('');
            return;
        }
        if (head) head.hidden = !state.searched;
        if (count) count.textContent = String(state.userTotal || state.userResults.length || 0);
        if (!state.userResults.length) {
            box.innerHTML = '<div class="pkg-empty">'
                + (state.searched ? '未找到匹配的凭证记录，请调整筛选条件或先在「凭证管理」中同步/生成。' : '填写任一条件后查询用户凭证。')
                + '</div>';
            return;
        }
        box.innerHTML = state.userResults.map(record => {
            const hasToken = !!record.token;
            const selected = String(state.selectedUserId) === String(record.id);
            const isCurrent = state.user && String(state.user.id) === String(record.id);
            const name = displayName(record);
            return '<div class="ow-user' + (selected ? ' is-selected' : '') + (hasToken ? '' : ' is-disabled')
                + '" data-user-id="' + esc(record.id) + '">'
                + '<button type="button" class="ow-user-select" data-user-select="' + esc(record.id)
                + '" aria-pressed="' + selected + '"' + (hasToken ? '' : ' disabled') + '>'
                + '<span class="ow-user-avatar" aria-hidden="true">' + esc(initial(name)) + '</span>'
                + '<span class="ow-user-main">'
                + '<span class="ow-user-name">' + esc(name)
                + (isCurrent ? '<span class="ow-user-current">当前</span>' : '') + '</span>'
                + '<span class="ow-user-meta">'
                + '<span>用户 ID ' + esc(dash(record.userId)) + '</span>'
                + '<span>' + esc(maskMobile(record.mobile)) + '</span>'
                + '</span>'
                + '<span class="ow-user-token' + (hasToken ? '' : ' is-missing') + '">'
                + (hasToken ? 'Token ' + esc(maskToken(record.token)) : 'Token 缺失，无法切换')
                + '</span>'
                + '</span>'
                + '<span class="ow-user-pick" aria-hidden="true"></span>'
                + '</button>'
                + '<button type="button" class="ow-user-detail" data-user-detail="' + esc(record.id)
                + '" title="查看用户详情" aria-label="查看 ' + esc(name) + ' 的用户详情">详情</button>'
                + '</div>';
        }).join('');
    }

    function renderSelectedUser() {
        const box = $('#owSelectedUser');
        const actions = $('#owUserActions');
        const btn = $('#btnBindUser');
        if (!box || !btn) return;
        const record = currentUserRecord();

        if (record) {
            /* 选中信息由上方高亮行承载，不再重复一张摘要卡；确认后才出现下一步 */
            box.hidden = true;
            box.innerHTML = '';
            if (actions) actions.hidden = false;
            const nameEl = $('#owActionName');
            const metaEl = $('#owActionMeta');
            if (nameEl) nameEl.textContent = displayName(record);
            if (metaEl) metaEl.textContent = maskMobile(record.mobile);
            btn.disabled = state.busy.bind || !record.token;
            return;
        }

        if (actions) actions.hidden = true;
        btn.disabled = true;
        if (state.user) {
            box.hidden = false;
            box.innerHTML = '<div class="ow-selected-head">'
                + '<span class="ow-selected-name">' + esc(displayName(state.user)) + '</span>'
                + '<span class="tag ok">当前执行用户</span>'
                + '</div>'
                + '<div class="ow-selected-meta">'
                + '<span>用户 ID ' + esc(dash(state.user.userId)) + '</span>'
                + '<span>' + esc(maskMobile(state.user.mobile)) + '</span>'
                + '<span>已绑定，可直接点击上方第 2 步继续；如需更换请重新查询。</span>'
                + '</div>';
            return;
        }
        box.hidden = true;
        box.innerHTML = '';
    }

    async function searchUsers() {
        if (state.busy.searchUser) return;
        const filters = readUserFilters();
        if (!Object.values(filters).some(v => v !== '')) {
            toast('请至少填写一个查询条件', false);
            const first = $('#fUserId');
            if (first) first.focus();
            return;
        }
        const seq = ++userSearchSeq;
        state.busy.searchUser = true;
        state.searched = true;
        state.selectedUserId = null;
        state.userResults = [];
        state.userTotal = 0;
        renderUserResults(true);
        renderSelectedUser();
        setUserHint('正在查询…', false);
        const restore = setBusy($('#btnSearchUser'), '查询中…');
        try {
            const data = await api('token/record', {
                query: {
                    pageIndex: 1,
                    pageSize: MAX_USER_ROWS,
                    userId: filters.userId,
                    userName: filters.userName,
                    nickname: filters.nickname,
                    mobile: filters.mobile
                }
            });
            if (seq !== userSearchSeq) return;
            state.userResults = (data && data.rows) || [];
            state.userTotal = Number((data && data.total) || 0);
            renderUserResults();
            renderSelectedUser();
            if (!state.userResults.length) {
                setUserHint('未找到匹配的凭证记录，请调整筛选条件或先在「凭证管理」中同步/生成凭证。', true);
            } else if (state.userTotal > MAX_USER_ROWS) {
                setUserHint('找到 ' + state.userTotal + ' 条匹配记录，仅展示前 ' + MAX_USER_ROWS + ' 条，请补充更精确的条件。', false);
            } else {
                setUserHint('找到 ' + state.userTotal + ' 条匹配记录，请选择一条凭证。', false);
            }
        } catch (e) {
            if (seq !== userSearchSeq) return;
            state.userResults = [];
            state.userTotal = 0;
            renderUserResults();
            renderSelectedUser();
            setUserHint('查询失败：' + e.message, true);
            $('#owUserList').innerHTML = '<div class="pkg-empty err-line">查询失败：' + esc(e.message)
                + '<br><button class="btn sm" type="button" data-retry-users="1">重试</button></div>';
        } finally {
            if (seq === userSearchSeq) state.busy.searchUser = false;
            restore();
        }
    }

    function selectUser(record) {
        if (!record) return;
        state.selectedUserId = record.id;
        renderUserResults();
        renderSelectedUser();
        setUserHint('已选择「' + displayName(record) + '（' + maskMobile(record.mobile)
            + '）」，下一步会切换当前后台账号的执行身份。', false);
        announce('已选择用户：' + displayName(record));
    }

    function onUserListClick(e) {
        if (e.target.closest('[data-retry-users]')) {
            searchUsers();
            return;
        }
        const detailBtn = e.target.closest('[data-user-detail]');
        if (detailBtn) {
            openUserDetail(Number(detailBtn.dataset.userDetail), detailBtn);
            return;
        }
        const btn = e.target.closest('[data-user-select]');
        if (!btn || btn.disabled) return;
        const record = state.userResults.find(r => String(r.id) === String(btn.dataset.userSelect));
        selectUser(record);
    }

    async function bindUser() {
        if (state.busy.bind) return;
        const record = currentUserRecord();
        if (!record) {
            toast('请先选择一条凭证记录', false);
            return;
        }
        if (!record.token) {
            toast('该凭证缺少 Token，请先在「凭证管理」中同步或重新生成', false);
            return;
        }
        const message = '将把当前后台账号的执行身份切换为「' + displayName(record)
            + '（' + maskMobile(record.mobile) + '）」。\n后续套餐下单与订单查询都会以该用户执行。';
        if (typeof window.studyConfirm === 'function') {
            const ok = await window.studyConfirm(message, {title: '切换执行用户', okText: '确认切换'});
            if (!ok) return;
        }

        state.busy.bind = true;
        const restore = setBusy($('#btnBindUser'), '切换中…');
        try {
            /* 切换执行身份不改变小程序，沿用当前账号已选的 appid 一起提交 */
            const setting = await api('user-setting/me');
            const appid = (setting && setting.appid) || '';
            if (!appid) {
                toast('当前账号尚未选择小程序 appid，请先在「用户设置」中完成配置', false);
                return;
            }
            await api('token/record/' + record.id + '/use-bind-mobile', {method: 'POST', body: {appid}});
            state.user = {
                id: record.id,
                userId: record.userId,
                userName: record.userName,
                nickname: record.nickname,
                mobile: record.mobile
            };
            state.selectedUserId = null;
            state.userResults = [];
            state.userTotal = 0;
            state.searched = false;
            detailSeq++;
            state.package = null;
            state.packageRows = [];
            state.packageTotal = 0;
            state.packagePage = 1;
            state.pkgFilters = defaultPkgFilters();
            state.venues = [];
            state.venueId = null;
            state.qty = 1;
            state.createdOrder = null;
            state.orders = [];
            state.ordersLoaded = false;
            resetPkgFilterInputs();
            setUserHint(DEFAULT_USER_HINT, false);
            renderUserResults();
            renderSelectedUser();
            renderConfig();
            updatePkgFilterNote();
            renderPkgChips();
            toast('已切换执行用户');
            goStep(2);
        } catch (e) {
            toast('切换失败：' + e.message, false);
        } finally {
            state.busy.bind = false;
            restore();
            renderSelectedUser();
        }
    }

    /* ---------- 第 1 步：用户详情 ---------- */

    function openUserDetail(recordId, trigger) {
        const record = state.userResults.find(r => String(r.id) === String(recordId));
        if (!record) return;
        userDetailRecordId = record.id;
        userDetailTrigger = trigger || null;
        const seq = ++userDetailSeq;
        const drawer = $('#owUserDrawer');
        const body = $('#owUserDrawerBody');
        const foot = $('#owUserDrawerFoot');
        drawer.inert = false;
        $('#owUserMask').classList.add('show');
        drawer.classList.add('show');
        $('#owUserDrawerTitle').textContent = '用户详情';
        body.innerHTML = '<div class="loading">读取用户详情…</div>';
        foot.hidden = true;
        foot.innerHTML = '';
        setTimeout(() => $('#btnCloseUserDrawer').focus({preventScroll: true}), 60);
        api('token/record/' + record.id).then(data => {
            if (seq !== userDetailSeq) return;
            renderUserDetail(Object.assign({}, record, data || {}), seq);
        }).catch(e => {
            if (seq !== userDetailSeq) return;
            body.innerHTML = '<div class="empty-box">用户详情加载失败：' + esc(e.message)
                + '<br><button class="btn mt-12" type="button" data-close-user>关闭</button></div>';
        });
    }

    function renderUserDetail(record, seq) {
        const name = displayName(record);
        const hasToken = !!record.token;
        const isCurrent = state.user && String(state.user.id) === String(record.id);
        const body = $('#owUserDrawerBody');
        const foot = $('#owUserDrawerFoot');
        body.innerHTML = '<div class="ow-drawer-hero">'
            + '<span class="ow-user-avatar" aria-hidden="true">' + esc(initial(name)) + '</span>'
            + '<div class="ow-drawer-hero-main">'
            + '<div class="ow-drawer-name">' + esc(name) + '</div>'
            + '<div class="ow-drawer-sub">用户 ID ' + esc(dash(record.userId))
            + ' · ' + esc(maskMobile(record.mobile)) + '</div>'
            + '</div>'
            + '<span class="tag ' + (hasToken ? 'ok' : 'warn') + '">'
            + (hasToken ? 'Token 已生成' : 'Token 缺失') + '</span>'
            + '</div>'
            + '<div class="info-grid">'
            + detailItem('用户 ID', record.userId)
            + detailItem('用户名', record.userName)
            + detailItem('昵称', record.nickname)
            + detailItem('手机号', record.mobile)
            + detailItem('Token', hasToken ? maskToken(record.token) : '未生成')
            + detailItem('创建时间', fmtDateTime(record.createTime))
            + detailItem('更新时间', fmtDateTime(record.updateTime))
            + '</div>'
            + '<div class="section-title section-gap">名下数据</div>'
            + '<div class="ow-detail-stats">'
            + '<div class="ow-detail-stat"><span class="k">已购套餐</span>'
            + '<span class="v" id="owUserPkgCount">' + (hasToken ? '读取中…' : '—') + '</span></div>'
            + '<div class="ow-detail-stat"><span class="k">签到记录</span>'
            + '<span class="v" id="owUserSignCount">' + (hasToken ? '读取中…' : '—') + '</span></div>'
            + '</div>';

        foot.hidden = false;
        foot.innerHTML = '<span class="ow-drawer-foot-note">'
            + (hasToken ? (isCurrent ? '当前已是执行用户' : '确认后切换到该用户执行下单')
                : '缺少 Token，无法切换执行用户')
            + '</span>'
            + '<button class="btn" type="button" data-close-user>关闭</button>'
            + (isCurrent
                ? '<button class="btn primary" type="button" disabled>当前执行用户</button>'
                : '<button class="btn primary" type="button" data-use-user'
                + (hasToken ? '' : ' disabled') + '>使用该用户</button>');

        if (!hasToken) return;
        Promise.allSettled([
            api('token/record/packages', {query: {token: record.token}}),
            api('token/record/signs', {query: {token: record.token}})
        ]).then(([pkgResult, signResult]) => {
            if (seq !== userDetailSeq) return;
            const pkgEl = $('#owUserPkgCount');
            const signEl = $('#owUserSignCount');
            if (pkgEl) {
                pkgEl.textContent = pkgResult.status === 'fulfilled'
                    ? (pkgResult.value || []).length + ' 个' : '—';
            }
            if (signEl) {
                signEl.textContent = signResult.status === 'fulfilled'
                    ? (signResult.value || []).length + ' 条' : '—';
            }
        });
    }

    function closeUserDetail() {
        userDetailSeq++;
        userDetailRecordId = null;
        $('#owUserDrawer').classList.remove('show');
        $('#owUserMask').classList.remove('show');
        $('#owUserDrawer').inert = true;
        if (userDetailTrigger && document.contains(userDetailTrigger)) {
            userDetailTrigger.focus({preventScroll: true});
        }
        userDetailTrigger = null;
    }

    function useSelectedUserFromDetail() {
        const record = state.userResults.find(r => String(r.id) === String(userDetailRecordId));
        if (record) selectUser(record);
        closeUserDetail();
    }

    /* ---------- 第 2 步：筛选选项 ---------- */

    function readPkgFilters() {
        const val = sel => {
            const el = $(sel);
            return el ? String(el.value || '') : '';
        };
        return {
            venueId: val('#fVenue'),
            venueAreaId: val('#fVenueArea'),
            packageType: val('#fPackageType'),
            onSale: val('#fOnSale'),
            consumeUseNumDesc: val('#fDuration'),
            packageName: ($('#owPkgKeyword') ? $('#owPkgKeyword').value : '').trim()
        };
    }

    function hasPkgFilter(f) {
        if (!f) return false;
        return !!(f.venueId || f.venueAreaId || f.packageType || f.consumeUseNumDesc || f.packageName || f.onSale !== '');
    }

    function updatePkgFilterNote() {
        const el = $('#owPkgFilterNote');
        if (!el) return;
        const f = readPkgFilters();
        const count = [f.venueId, f.venueAreaId, f.packageType, f.consumeUseNumDesc, f.packageName,
            f.onSale !== '' ? '1' : ''].filter(Boolean).length;
        el.textContent = count ? '已设置 ' + count + ' 个筛选条件' : '默认显示全部套餐';
    }

    function ensureStep2Data() {
        /* 筛选项与套餐列表并行加载，先让列表出现，下拉项随后补齐 */
        loadPackageFilterOptions();
        if (!state.busy.searchPkg && !state.packageTotal) {
            loadPackages(state.packagePage || 1);
        }
    }

    async function loadPackageFilterOptions() {
        if (pkgOptionsLoaded || pkgOptionsLoading) return;
        pkgOptionsLoading = true;
        try {
            const results = await Promise.allSettled([
                api('package-catalog/venue-options'),
                StudyPackage.fetchTypeOptions()
            ]);
            if (results[0].status === 'fulfilled') {
                venueOptions = (results[0].value || [])
                    .filter(v => v && v.venueId !== null && v.venueId !== undefined)
                    .map(v => ({
                        id: String(v.venueId),
                        name: v.venueName || ('门店 #' + v.venueId),
                        areas: (v.venueAreaList || [])
                            .filter(a => a && a.areaId !== null && a.areaId !== undefined)
                            .map(a => ({id: String(a.areaId), name: a.areaName || '未命名区域'}))
                    }));
                renderVenueOptions();
            }
            if (results[1].status === 'fulfilled') {
                typeOptions = StudyPackage.groupTypeOptions(results[1].value);
                renderTypeOptions();
            }
            pkgOptionsLoaded = true;
            await loadDurationOptions();
        } finally {
            pkgOptionsLoading = false;
        }
    }

    function renderVenueOptions() {
        const sel = $('#fVenue');
        if (!sel) return;
        const current = sel.value;
        sel.innerHTML = '<option value="">全部门店</option>'
            + venueOptions.map(v => '<option value="' + esc(v.id) + '">' + esc(v.name) + '</option>').join('');
        if (current && venueOptions.some(v => v.id === current)) sel.value = current;
        renderVenueAreaOptions();
        syncCombo('fVenue');
    }

    /* 座位区域筛选项：同名区域合并，值用逗号连接多个门店下的区域 ID */
    function renderVenueAreaOptions() {
        const sel = $('#fVenueArea');
        if (!sel) return;
        const venueId = $('#fVenue') ? $('#fVenue').value : '';
        const current = sel.value;
        const map = new Map();
        venueOptions
            .filter(v => !venueId || v.id === venueId)
            .forEach(v => {
                v.areas.forEach(area => {
                    let group = map.get(area.name);
                    if (!group) {
                        group = {name: area.name, ids: []};
                        map.set(area.name, group);
                    }
                    group.ids.push(area.id);
                });
            });
        const groups = Array.from(map.values()).sort((a, b) => a.name.localeCompare(b.name, 'zh-CN'));
        sel.innerHTML = '<option value="">全部区域</option>'
            + groups.map(g => '<option value="' + esc(g.ids.join(',')) + '">' + esc(g.name) + '</option>').join('');
        if (current && groups.some(g => g.ids.join(',') === current)) sel.value = current;
        syncCombo('fVenueArea');
    }

    function renderTypeOptions() {
        const sel = $('#fPackageType');
        if (!sel) return;
        const current = sel.value;
        sel.innerHTML = '<option value="">全部类型</option>'
            + typeOptions.map(t => '<option value="' + esc(t.value) + '">' + esc(t.label) + '</option>').join('');
        if (current && typeOptions.some(t => t.value === current)) sel.value = current;
        syncCombo('fPackageType');
    }

    function scheduleDurationLoad() {
        if (durationTimer) clearTimeout(durationTimer);
        durationTimer = setTimeout(() => {
            durationTimer = null;
            loadDurationOptions();
        }, 320);
    }

    /* 可用时长筛选项与列表筛选条件保持一致，但不包含时长本身 */
    async function loadDurationOptions() {
        const sel = $('#fDuration');
        if (!sel) return;
        const seq = ++durationSeq;
        const f = readPkgFilters();
        const current = sel.value;
        let durationList = [];
        try {
            durationList = await StudyPackage.fetchDurationOptions({
                venueId: f.venueId,
                venueAreaId: f.venueAreaId,
                packageType: f.packageType,
                onSale: f.onSale,
                packageName: f.packageName
            });
        } catch (e) {
            durationList = [];
        }
        if (seq !== durationSeq) return;
        durationOptions = durationList;
        sel.innerHTML = '<option value="">全部时长</option>'
            + durationOptions.map(d => '<option value="' + esc(d) + '">' + esc(d) + '</option>').join('');
        if (current && durationOptions.includes(current)) sel.value = current;
        syncCombo('fDuration');
        updatePkgFilterNote();
    }

    function resetPkgFilterInputs() {
        ['#fVenue', '#fVenueArea', '#fPackageType', '#fDuration'].forEach(sel => {
            const el = $(sel);
            if (el) el.value = '';
        });
        const onSale = $('#fOnSale');
        if (onSale) onSale.value = '';
        const keyword = $('#owPkgKeyword');
        if (keyword) keyword.value = '';
        renderVenueAreaOptions();
        syncAllCombos();
    }

    /* ---------- 可搜索下拉：原生 select 负责取值，输入框负责搜索与选择 ---------- */

    function initCombos() {
        $$('.ow-combo').forEach(combo => {
            const select = combo.querySelector('.ow-native-select');
            const input = combo.querySelector('.ow-combo-input');
            const toggle = combo.querySelector('.ow-combo-toggle');
            const menu = combo.querySelector('.ow-combo-menu');
            if (!select || !input || !menu) return;

            const id = select.id;
            let active = -1;
            let items = [];

            const optionId = index => id + 'Opt' + index;
            const selectedOption = () => select.options[select.selectedIndex] || null;
            const displayText = () => {
                const option = selectedOption();
                return option ? option.textContent.trim() : '';
            };
            const sync = () => {
                const text = displayText();
                input.value = text;
                input.placeholder = text;
                if (!menu.hidden) render();
            };
            const render = () => {
                const selectedIndex = select.selectedIndex;
                const query = input.value.trim().toLowerCase();
                const showAll = !query || query === displayText().toLowerCase();
                items = Array.from(select.options)
                    .map((option, index) => ({index, label: option.textContent.trim()}))
                    .filter(item => showAll || item.label.toLowerCase().includes(query));
                if (!items.length) {
                    menu.innerHTML = '<div class="ow-combo-empty">没有匹配的选项</div>';
                    active = -1;
                    input.removeAttribute('aria-activedescendant');
                    return;
                }
                if (active < 0 || active >= items.length) {
                    const selectedPos = items.findIndex(item => item.index === selectedIndex);
                    active = selectedPos >= 0 ? selectedPos : 0;
                }
                menu.innerHTML = items.map((item, index) => {
                    const selected = item.index === selectedIndex;
                    return '<button type="button" class="ow-combo-option'
                        + (index === active ? ' is-active' : '')
                        + (selected ? ' is-selected' : '') + '" role="option"'
                        + ' id="' + optionId(index) + '" aria-selected="' + selected + '"'
                        + ' data-index="' + index + '">'
                        + '<span class="name">' + esc(item.label) + '</span></button>';
                }).join('');
                input.setAttribute('aria-activedescendant', optionId(active));
                const activeEl = menu.querySelector('.is-active');
                if (activeEl) activeEl.scrollIntoView({block: 'nearest'});
            };
            const open = () => {
                if (!menu.hidden) return;
                combo.classList.add('is-open');
                input.setAttribute('aria-expanded', 'true');
                menu.hidden = false;
                active = -1;
                render();
            };
            const close = () => {
                if (menu.hidden) return;
                menu.hidden = true;
                combo.classList.remove('is-open');
                input.setAttribute('aria-expanded', 'false');
                input.removeAttribute('aria-activedescendant');
                active = -1;
            };
            const restore = () => {
                const text = displayText();
                input.value = text;
                input.placeholder = text;
                close();
            };
            const choose = index => {
                const item = items[index];
                if (!item) return;
                select.selectedIndex = item.index;
                restore();
                select.dispatchEvent(new Event('change', {bubbles: true}));
            };
            const move = step => {
                if (!items.length) return;
                active = active < 0 ? 0 : (active + step + items.length) % items.length;
                render();
            };

            input.addEventListener('focus', () => {
                input.select();
                open();
            });
            input.addEventListener('click', () => {
                if (menu.hidden) {
                    input.select();
                    open();
                }
            });
            input.addEventListener('input', () => {
                active = 0;
                if (menu.hidden) open();
                render();
            });
            input.addEventListener('keydown', e => {
                if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
                    e.preventDefault();
                    if (menu.hidden) open();
                    else move(e.key === 'ArrowDown' ? 1 : -1);
                } else if (e.key === 'Enter') {
                    if (!menu.hidden) {
                        e.preventDefault();
                        choose(active);
                    }
                } else if (e.key === 'Escape') {
                    e.preventDefault();
                    restore();
                } else if (e.key === 'Tab') {
                    restore();
                }
            });
            input.addEventListener('blur', () => {
                setTimeout(() => {
                    if (!combo.contains(document.activeElement)) restore();
                }, 0);
            });
            toggle.addEventListener('mousedown', e => e.preventDefault());
            toggle.addEventListener('click', () => {
                if (menu.hidden) {
                    input.focus();
                    open();
                } else {
                    restore();
                }
            });
            menu.addEventListener('mousedown', e => e.preventDefault());
            menu.addEventListener('click', e => {
                const option = e.target.closest('.ow-combo-option');
                if (option) choose(Number(option.dataset.index));
            });
            menu.addEventListener('mouseover', e => {
                const option = e.target.closest('.ow-combo-option');
                if (!option) return;
                const index = Number(option.dataset.index);
                if (index === active) return;
                active = index;
                menu.querySelectorAll('.is-active').forEach(el => el.classList.remove('is-active'));
                option.classList.add('is-active');
                input.setAttribute('aria-activedescendant', optionId(index));
            });
            document.addEventListener('pointerdown', e => {
                if (!menu.hidden && !combo.contains(e.target)) restore();
            });

            combos.set(id, {sync, restore});
            sync();
        });
    }

    function syncCombo(id) {
        const combo = combos.get(id);
        if (combo) combo.sync();
    }

    function syncAllCombos() {
        combos.forEach(combo => combo.sync());
    }

    /* ---------- 第 2 步：套餐列表 ---------- */

    function applyPackageSearch() {
        state.pkgFilters = readPkgFilters();
        state.packagePage = 1;
        clearPackageSelection();
        updatePkgFilterNote();
        loadPackages(1);
    }

    function resetPackageSearch() {
        resetPkgFilterInputs();
        state.pkgFilters = defaultPkgFilters();
        state.packagePage = 1;
        clearPackageSelection();
        updatePkgFilterNote();
        loadDurationOptions();
        loadPackages(1);
    }

    async function loadPackages(page) {
        if (state.busy.searchPkg) return;
        state.busy.searchPkg = true;
        state.packagePage = Math.max(1, Number(page) || 1);
        const totalEl = $('#owPkgTotal');
        if (totalEl) totalEl.textContent = '正在读取套餐…';
        renderPkgSkeleton();
        try {
            const f = state.pkgFilters || readPkgFilters();
            const data = await api('package-catalog', {
                query: {
                    pageIndex: state.packagePage,
                    pageSize: PAGE_SIZE,
                    venueId: f.venueId,
                    venueAreaId: f.venueAreaId,
                    packageType: f.packageType,
                    onSale: f.onSale,
                    consumeUseNumDesc: f.consumeUseNumDesc,
                    packageName: f.packageName
                }
            });
            state.packageTotal = Number((data && data.total) || 0);
            state.packageRows = (data && data.rows) || [];
            const pages = Math.max(1, Math.ceil(state.packageTotal / PAGE_SIZE));
            if (state.packagePage > pages) {
                state.packagePage = pages;
                state.busy.searchPkg = false;
                return loadPackages(pages);
            }
            renderPackages();
        } catch (e) {
            state.packageRows = [];
            state.packageTotal = 0;
            if (totalEl) totalEl.textContent = '读取失败';
            const grid = $('#owPkgGrid');
            if (grid) {
                grid.innerHTML = '<div class="pkg-empty err-line">套餐加载失败：' + esc(e.message)
                    + '<br><button class="btn sm" type="button" data-retry-packages="1">重试</button></div>';
            }
            const pager = $('#owPkgPager');
            if (pager) pager.hidden = true;
        } finally {
            state.busy.searchPkg = false;
        }
    }

    function renderPkgSkeleton() {
        const grid = $('#owPkgGrid');
        if (!grid) return;
        grid.innerHTML = Array.from({length: 6}, () => '<div class="ow-skeleton ow-skeleton-card"></div>').join('');
    }

    function pkgFilterChips(f) {
        if (!f) return [];
        const chips = [];
        const optionText = sel => {
            const el = $(sel);
            if (!el || !el.value) return '';
            const opt = el.options[el.selectedIndex];
            return opt ? opt.textContent.trim() : '';
        };
        if (f.venueId) chips.push({key: 'venue', label: '门店 · ' + (optionText('#fVenue') || '已选门店')});
        if (f.venueAreaId) chips.push({key: 'area', label: '区域 · ' + (optionText('#fVenueArea') || '已选区域')});
        if (f.packageType) chips.push({key: 'type', label: '类型 · ' + (optionText('#fPackageType') || '已选类型')});
        if (f.consumeUseNumDesc) chips.push({key: 'duration', label: '时长 · ' + f.consumeUseNumDesc});
        if (f.onSale === '0') chips.push({key: 'onSale', label: '在售'});
        else if (f.onSale === '1') chips.push({key: 'onSale', label: '不在售'});
        if (f.packageName) chips.push({key: 'name', label: '名称 · ' + f.packageName});
        return chips;
    }

    function renderPkgChips() {
        const box = $('#owPkgChips');
        const clear = $('#btnClearPkgFilters');
        if (!box) return;
        const chips = pkgFilterChips(state.pkgFilters);
        if (clear) clear.hidden = !chips.length;
        box.innerHTML = chips.length
            ? chips.map(c => '<button type="button" class="ow-pkg-chip" data-clear="' + c.key + '">'
                + esc(c.label) + '<span class="x" aria-hidden="true">×</span></button>').join('')
            : '<span class="ow-pkg-baseline">默认筛选：全部套餐</span>';
    }

    function onPkgChipClick(e) {
        const btn = e.target.closest('[data-clear]');
        if (!btn) return;
        const key = btn.dataset.clear;
        if (key === 'venue') {
            const venue = $('#fVenue');
            if (venue) venue.value = '';
            renderVenueAreaOptions();
        } else if (key === 'area') {
            const area = $('#fVenueArea');
            if (area) area.value = '';
        } else if (key === 'type') {
            const type = $('#fPackageType');
            if (type) type.value = '';
        } else if (key === 'duration') {
            const duration = $('#fDuration');
            if (duration) duration.value = '';
        } else if (key === 'onSale') {
            const onSale = $('#fOnSale');
            if (onSale) onSale.value = '';
        } else if (key === 'name') {
            const keyword = $('#owPkgKeyword');
            if (keyword) keyword.value = '';
        }
        syncAllCombos();
        state.pkgFilters = readPkgFilters();
        state.packagePage = 1;
        clearPackageSelection();
        updatePkgFilterNote();
        renderPkgChips();
        loadDurationOptions();
        loadPackages(1);
    }

    function renderPackages() {
        const grid = $('#owPkgGrid');
        if (!grid) return;
        const rows = state.packageRows || [];
        const totalEl = $('#owPkgTotal');
        const summaryEl = $('#owPkgFilterSummary');
        if (totalEl) {
            totalEl.textContent = state.packageTotal
                ? '共 ' + state.packageTotal + ' 个套餐'
                : (hasPkgFilter(state.pkgFilters) ? '没有匹配的套餐' : '暂无可下单套餐');
        }
        if (summaryEl) {
            const count = pkgFilterChips(state.pkgFilters).length;
            summaryEl.textContent = count ? '已筛选 ' + count + ' 项' : '';
        }
        renderPkgChips();
        if (!rows.length) {
            grid.innerHTML = '<div class="pkg-empty">'
                + (hasPkgFilter(state.pkgFilters)
                    ? '没有匹配的套餐，试试调整筛选条件。'
                    : '套餐库暂无可下单套餐，请先在「套餐中心」同步。')
                + '</div>';
            const pager = $('#owPkgPager');
            if (pager) pager.hidden = true;
            return;
        }
        grid.innerHTML = rows.map(row => {
            const selected = state.package && String(state.package.packageId) === String(row.packageId);
            const onSale = num(row.onSale);
            const isOnSale = onSale === 0;
            const venueCount = num(row.venueCount);
            /* 是否在售只作为视觉标识与筛选条件，不再影响能否下单；只有没有可下单门店时才禁用 */
            const disabled = venueCount === 0;
            const price = num(row.price);
            const original = num(row.originalPrice);
            const showOriginal = original !== null && price !== null && original > price;
            return '<div class="ow-pkg-card' + (isOnSale ? ' is-onsale' : ' is-offsale')
                + (selected ? ' is-selected' : '') + (disabled ? ' is-disabled' : '')
                + '" data-package-id="' + esc(row.packageId) + '">'
                + '<button type="button" class="ow-pkg-select" data-package-select="' + esc(row.packageId)
                + '" aria-pressed="' + !!selected + '"' + (disabled ? ' disabled' : '') + '>'
                + '<span class="ow-pkg-top">'
                + '<span class="ow-pkg-name">' + esc(dash(row.packageName)) + '</span>'
                + (isOnSale
                    ? '<span class="tag ok">在售</span>'
                    : '<span class="tag pause">不在售</span>')
                + '</span>'
                + '<span class="ow-pkg-price">'
                + '<strong>' + fmtMoney(price) + '</strong>'
                + (showOriginal ? '<s>' + fmtMoney(original) + '</s>' : '')
                + '</span>'
                + '<span class="ow-pkg-meta">'
                + '<span>' + esc(dash(row.packageTypeStr)) + '</span>'
                + '<span>可用 ' + esc(dash(row.consumeUseNumDesc)) + '</span>'
                + '<span>' + esc(limitLabel(row)) + '</span>'
                + '<span>覆盖 ' + (venueCount === null ? '—' : venueCount) + ' 家门店</span>'
                + (num(row.priceHour) !== null
                    ? '<span>约 ' + esc(fmtPriceHour(row.priceHour)) + '/小时</span>' : '')
                + '</span>'
                + (disabled
                    ? '<span class="ow-pkg-note">暂无可下单门店</span>'
                    : '')
                + '<span class="ow-pkg-foot">'
                + '<span>' + (selected ? '已选，继续配置' : (disabled ? '当前不可下单' : '选择该套餐')) + '</span>'
                + '<span class="ow-pkg-mark" aria-hidden="true">' + (selected ? '✓' : '+') + '</span>'
                + '</span>'
                + '</button>'
                + '<button type="button" class="ow-pkg-detail" data-package-detail="' + esc(row.packageId)
                + '" title="查看套餐详情" aria-label="查看 ' + esc(dash(row.packageName))
                + ' 的套餐详情">详情</button>'
                + '</div>';
        }).join('');

        const pages = Math.max(1, Math.ceil(state.packageTotal / PAGE_SIZE));
        const pager = $('#owPkgPager');
        if (pager) pager.hidden = pages <= 1;
        const info = $('#owPkgPageInfo');
        if (info) info.innerHTML = '第 <b>' + state.packagePage + '</b> / <b>' + pages + '</b> 页';
        const prev = $('#btnPkgPrev');
        const next = $('#btnPkgNext');
        if (prev) prev.disabled = state.packagePage <= 1;
        if (next) next.disabled = state.packagePage >= pages;
    }

    function clearPackageSelection() {
        detailSeq++;
        state.package = null;
        state.packageRows = [];
        state.packageTotal = 0;
        state.venues = [];
        state.venueId = null;
        state.qty = 1;
        renderConfig();
    }

    function onPackageClick(e) {
        if (e.target.closest('[data-retry-packages]')) {
            loadPackages(state.packagePage);
            return;
        }
        const detailBtn = e.target.closest('[data-package-detail]');
        if (detailBtn) {
            const row = state.packageRows.find(r => String(r.packageId) === String(detailBtn.dataset.packageDetail));
            if (row) openPkgDetail(row, detailBtn);
            return;
        }
        const btn = e.target.closest('[data-package-select]');
        if (!btn || btn.disabled) return;
        const row = state.packageRows.find(r => String(r.packageId) === String(btn.dataset.packageSelect));
        if (row) openPackage(row);
    }

    async function openPackage(row) {
        const seq = ++detailSeq;
        state.package = Object.assign({}, row);
        state.venues = normVenues(row.venueList);
        state.venueId = state.venues.length ? state.venues[0].id : null;
        state.qty = 1;
        renderPackages();
        renderConfig('loading');

        let liveOk = false;
        const results = await Promise.allSettled([
            api('package-catalog/' + row.packageId),
            api('package/v2/detail/' + row.packageId)
        ]);
        if (seq !== detailSeq || !state.package) return;

        const pkg = state.package;
        const dbResult = results[0];
        const liveResult = results[1];

        if (dbResult.status === 'fulfilled' && dbResult.value) {
            const db = dbResult.value;
            pkg.packageName = db.packageName || pkg.packageName;
            pkg.packageTypeStr = db.packageTypeStr || pkg.packageTypeStr;
            if (db.packageType !== null && db.packageType !== undefined) pkg.packageType = db.packageType;
            if (db.price !== null && db.price !== undefined) pkg.price = db.price;
            if (db.originalPrice !== null && db.originalPrice !== undefined) pkg.originalPrice = db.originalPrice;
            pkg.consumeUseNumDesc = db.consumeUseNumDesc || pkg.consumeUseNumDesc;
            if (db.maxPerBuyNum !== null && db.maxPerBuyNum !== undefined) {
                pkg.maxPerBuyNum = db.maxPerBuyNum;
            }
            const dbVenues = normVenues(db.venueList);
            if (!state.venues.length && dbVenues.length) state.venues = dbVenues;
        }

        if (liveResult.status === 'fulfilled' && liveResult.value) {
            const live = liveResult.value;
            liveOk = true;
            pkg.packageName = live.packageName || pkg.packageName;
            pkg.packageTypeStr = live.packageTypeStr || pkg.packageTypeStr;
            if (live.packageType !== null && live.packageType !== undefined) pkg.packageType = live.packageType;
            if (live.packageAccountPriceYuan !== null && live.packageAccountPriceYuan !== undefined) {
                pkg.price = live.packageAccountPriceYuan;
            }
            if (live.originalPriceYuan !== null && live.originalPriceYuan !== undefined) {
                pkg.originalPrice = live.originalPriceYuan;
            }
            pkg.consumeUseNumDesc = live.consumeUseNumDesc || pkg.consumeUseNumDesc;
            const liveVenues = normVenues(live.venueList);
            if (liveVenues.length) state.venues = liveVenues;
        }

        /* 按门店筛选后打开套餐，默认选中筛选的门店 */
        const preferredVenue = state.pkgFilters && state.pkgFilters.venueId;
        if (preferredVenue && state.venues.some(v => String(v.id) === String(preferredVenue))) {
            state.venueId = preferredVenue;
        }
        if (!state.venues.some(v => String(v.id) === String(state.venueId))) {
            state.venueId = state.venues.length ? state.venues[0].id : null;
        }
        /* 实时价格/名称回填到列表卡片，避免左侧仍显示套餐库旧价格 */
        const rowIndex = state.packageRows.findIndex(r => String(r.packageId) === String(pkg.packageId));
        if (rowIndex >= 0) {
            state.packageRows[rowIndex] = Object.assign({}, state.packageRows[rowIndex], {
                packageName: pkg.packageName,
                packageTypeStr: pkg.packageTypeStr,
                price: pkg.price,
                originalPrice: pkg.originalPrice,
                consumeUseNumDesc: pkg.consumeUseNumDesc
            });
            renderPackages();
        }
        renderConfig(liveOk ? '' : 'live-failed');
        revealConfigOnMobile();
    }

    /* 窄屏下配置栏在列表下方：选中套餐后把它带到视口，省去一长段盲找 */
    function revealConfigOnMobile() {
        if (!window.matchMedia('(max-width: 980px)').matches) return;
        const box = $('#owConfig');
        if (!box) return;
        const rect = box.getBoundingClientRect();
        if (rect.top > window.innerHeight * 0.6) {
            const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
            box.scrollIntoView({behavior: reduce ? 'auto' : 'smooth', block: 'start'});
        }
    }

    /* ---------- 第 2 步：套餐详情 ---------- */

    function openPkgDetail(row, trigger) {
        pkgDetailRow = row;
        pkgDetailTrigger = trigger || null;
        const seq = ++pkgDetailSeq;
        const drawer = $('#owPkgDrawer');
        const body = $('#owPkgDrawerBody');
        const foot = $('#owPkgDrawerFoot');
        drawer.inert = false;
        $('#owPkgMask').classList.add('show');
        drawer.classList.add('show');
        $('#owPkgDrawerTitle').textContent = '套餐详情';
        body.innerHTML = '<div class="loading">读取套餐详情…</div>';
        foot.hidden = true;
        foot.innerHTML = '';
        setTimeout(() => $('#btnClosePkgDrawer').focus({preventScroll: true}), 60);
        Promise.allSettled([
            api('package-catalog/' + row.packageId),
            api('package/v2/detail/' + row.packageId)
        ]).then(results => {
            if (seq !== pkgDetailSeq) return;
            const db = results[0].status === 'fulfilled' ? results[0].value : null;
            const live = results[1].status === 'fulfilled' ? results[1].value : null;
            renderPkgDetail(row, db, live);
        });
    }

    function renderPkgDetail(row, db, live) {
        const merged = Object.assign({}, row, db || {});
        const name = (live && live.packageName) || merged.packageName;
        const type = (live && live.packageTypeStr) || merged.packageTypeStr || '';
        const duration = (live && live.consumeUseNumDesc) || merged.consumeUseNumDesc || '';
        const price = firstNum(live && live.packageAccountPriceYuan, merged.price);
        const original = firstNum(live && live.originalPriceYuan, merged.originalPrice);
        const priceHour = firstNum(merged.priceHour);
        const venues = normVenues((live && live.venueList) || merged.venueList);
        const onSale = num(merged.onSale) === 0;
        const showOriginal = original !== null && price !== null && original > price;
        const limitValue = StudyPackage.limitValue(merged);
        const shortItems = [
            ['套餐 ID', merged.packageId],
            ['套餐类型', type],
            ['可用时长', duration],
            ['限购数量', limitValue === null ? '不限购' : limitValue + ' 份'],
            ['每小时价格', priceHour !== null ? fmtPriceHour(priceHour) + ' / 小时' : '—'],
            ['可用门店', venues.length ? venues.length + ' 家' : '—']
        ];
        const longItems = [
            ['有效期', live && live.validTimeDesc],
            ['可用时段', live && live.settleHourDesc],
            ['不可用日期', live && live.failureDateDesc],
            ['不可用星期', live && live.failureWeekdayDesc],
            ['不可用节假日', live && live.failureHolidayDesc],
            ['套餐说明', live && live.packageDesc]
        ].filter(item => item[1]);

        $('#owPkgDrawerBody').innerHTML = '<div class="ow-drawer-hero">'
            + '<div class="ow-drawer-hero-main">'
            + '<div class="ow-drawer-name">' + esc(dash(name)) + '</div>'
            + '<div class="ow-drawer-sub">' + esc(dash(type)) + ' · 可用 ' + esc(dash(duration)) + '</div>'
            + '</div>'
            + '<div class="ow-drawer-price"><strong>' + fmtMoney(price) + '</strong>'
            + (showOriginal ? '<s>' + fmtMoney(original) + '</s>' : '') + '</div>'
            + '<span class="tag ' + (onSale ? 'ok' : 'pause') + '">' + (onSale ? '在售' : '不在售') + '</span>'
            + '</div>'
            + '<div class="info-grid">' + shortItems.map(item => detailItem(item[0], item[1])).join('') + '</div>'
            + (longItems.length
                ? '<div class="section-title section-gap">套餐说明</div>'
                + longItems.map(item => '<div class="ow-detail-long"><span class="k">' + esc(item[0])
                    + '</span><span class="v">' + esc(item[1]) + '</span></div>').join('')
                : '')
            + '<div class="section-title section-gap">可用门店<span class="count">' + venues.length + '</span></div>'
            + (venues.length
                ? '<div class="ow-detail-venues">' + venues.map(venue => {
                const areas = (venue.areas || []).map(a => a && (a.areaName || a.name)).filter(Boolean);
                return '<div class="ow-detail-venue">'
                    + '<span class="name">' + esc(venue.name) + '</span>'
                    + '<span class="areas">' + (areas.length ? esc(areas.join(' / ')) : '全场可用') + '</span>'
                    + '</div>';
            }).join('') + '</div>'
                : '<div class="pkg-empty">该套餐暂无可下单门店</div>');

        const foot = $('#owPkgDrawerFoot');
        foot.hidden = false;
        foot.innerHTML = '<span class="ow-drawer-foot-note">价格与门店以实时接口为准</span>'
            + '<button class="btn" type="button" data-close-pkg>关闭</button>'
            + '<button class="btn primary" type="button" data-choose-pkg'
            + (venues.length ? '' : ' disabled') + '>选择该套餐</button>';
    }

    function closePkgDetail() {
        pkgDetailSeq++;
        pkgDetailRow = null;
        $('#owPkgDrawer').classList.remove('show');
        $('#owPkgMask').classList.remove('show');
        $('#owPkgDrawer').inert = true;
        if (pkgDetailTrigger && document.contains(pkgDetailTrigger)) {
            pkgDetailTrigger.focus({preventScroll: true});
        }
        pkgDetailTrigger = null;
    }

    function choosePkgFromDetail() {
        const row = pkgDetailRow;
        if (!row) return;
        closePkgDetail();
        openPackage(row);
    }

    function renderConfig(notice) {
        const box = $('#owConfig');
        if (!box) return;
        const pkg = state.package;
        if (!pkg) {
            box.innerHTML = '<div class="ow-config-empty">'
                + '<span class="ow-config-empty-no" aria-hidden="true">02</span>'
                + '<strong>先选一个套餐</strong>'
                + '<p class="hint">选中套餐后，这里会列出可用门店、购买数量与合计。</p>'
                + '</div>';
            return;
        }

        const loading = notice === 'loading';
        const price = num(pkg.price);
        const total = price === null ? null : price * state.qty;

        if (loading) {
            box.innerHTML = '<div class="ow-config-head">'
                + '<div class="ow-config-eyebrow">订单摘要</div>'
                + '<div class="ow-config-title">' + esc(dash(pkg.packageName)) + '</div>'
                + '<div class="ow-config-meta"><span>可用 ' + esc(dash(pkg.consumeUseNumDesc)) + '</span>'
                + '<span>' + esc(limitLabel(pkg)) + '</span>'
                + (pkg.packageTypeStr ? '<span>' + esc(pkg.packageTypeStr) + '</span>' : '') + '</div>'
                + '</div>'
                + '<div class="ow-skeleton" style="height:112px;margin-top:14px"></div>'
                + '<button class="btn primary" type="button" disabled>读取门店中…</button>';
            return;
        }

        const venueHtml = state.venues.length
            ? state.venues.map(venue => {
                const areas = (venue.areas || [])
                    .map(a => a && (a.areaName || a.name))
                    .filter(Boolean);
                return '<button type="button" class="ow-venue" data-venue-id="' + esc(venue.id)
                    + '" aria-pressed="' + (String(venue.id) === String(state.venueId)) + '">'
                    + '<span class="ow-venue-radio" aria-hidden="true"></span>'
                    + '<span class="ow-venue-main">'
                    + '<span class="ow-venue-name">' + esc(venue.name) + '</span>'
                    + (areas.length ? '<span class="ow-venue-areas">' + esc(areas.join(' / ')) + '</span>' : '')
                    + '</span>'
                    + '</button>';
            }).join('')
            : '<div class="pkg-empty">该套餐暂无可下单门店</div>';

        const canOrder = state.venues.length > 0 && state.venueId !== null && state.venueId !== undefined;

        box.innerHTML = '<div class="ow-config-head">'
            + '<div class="ow-config-eyebrow">订单摘要</div>'
            + '<div class="ow-config-title">' + esc(dash(pkg.packageName)) + '</div>'
            + '<div class="ow-config-meta"><span>可用 ' + esc(dash(pkg.consumeUseNumDesc)) + '</span>'
            + '<span>限购 ' + esc(StudyPackage.limitText(pkg, '不限购')) + '</span>'
            + '<span>单价 ' + fmtMoney(price) + '</span>'
            + (pkg.packageTypeStr ? '<span>' + esc(pkg.packageTypeStr) + '</span>' : '') + '</div>'
            + '</div>'
            + (notice === 'live-failed'
                ? '<p class="hint ow-live-hint">实时套餐信息暂不可用，已按套餐库数据展示。</p>' : '')
            + '<div class="ow-config-block">'
            + '<div class="ow-config-label">可用门店<span class="ow-config-hint">' + state.venues.length + ' 家</span></div>'
            + '<div class="ow-venue-list">' + venueHtml + '</div>'
            + '</div>'
            + '<div class="ow-config-block">'
            + '<div class="ow-config-label">购买数量</div>'
            + '<div class="ow-qty" role="group" aria-label="购买数量">'
            + '<button type="button" data-qty="-1" aria-label="减少数量"' + (state.qty <= 1 ? ' disabled' : '') + '>−</button>'
            + '<input id="owQty" type="number" min="1" max="' + MAX_QTY + '" value="' + state.qty
            + '" inputmode="numeric" aria-label="购买数量">'
            + '<button type="button" data-qty="1" aria-label="增加数量"' + (state.qty >= MAX_QTY ? ' disabled' : '') + '>+</button>'
            + '</div>'
            + '</div>'
            + '<div class="ow-total">'
            + '<span class="ow-total-label">合计</span>'
            + '<strong class="ow-total-value">' + fmtMoney(total) + '</strong>'
            + '</div>'
            + '<p class="ow-total-note">以下单结果为准；创建后需在微信小程序完成支付。</p>'
            + '<button class="btn primary" id="btnSubmitOrder" type="button"' + (canOrder ? '' : ' disabled') + '>提交订单</button>'
            + (canOrder ? '' : '<p class="hint">请先选择一个可用门店</p>');
    }

    function onConfigClick(e) {
        const venueBtn = e.target.closest('[data-venue-id]');
        if (venueBtn) {
            state.venueId = venueBtn.dataset.venueId;
            renderConfig();
            return;
        }
        const qtyBtn = e.target.closest('[data-qty]');
        if (qtyBtn) {
            state.qty = clampQty(state.qty + Number(qtyBtn.dataset.qty));
            renderConfig();
            return;
        }
        const submit = e.target.closest('#btnSubmitOrder');
        if (submit && !submit.disabled) submitOrder(submit);
    }

    function onConfigChange(e) {
        if (e.target && e.target.id === 'owQty') {
            state.qty = clampQty(e.target.value);
            renderConfig();
        }
    }

    async function submitOrder(btn) {
        if (state.busy.order) return;
        const pkg = state.package;
        const venue = state.venues.find(v => String(v.id) === String(state.venueId));
        if (!state.user) {
            toast('请先选择执行用户', false);
            return;
        }
        if (!pkg || !venue) {
            toast('请先选择套餐与可用门店', false);
            return;
        }

        const price = num(pkg.price);
        const total = price === null ? null : price * state.qty;
        const message = '执行用户：' + displayName(state.user) + '（' + maskMobile(state.user.mobile) + '）\n'
            + '套餐：' + pkg.packageName + '\n'
            + '门店：' + venue.name + '\n'
            + '数量：' + state.qty + '\n'
            + '应付：' + fmtMoney(total) + '\n\n'
            + '订单创建后需在微信小程序「时不我待」中完成支付。';
        if (typeof window.studyConfirm === 'function') {
            const ok = await window.studyConfirm(message, {title: '确认下单', okText: '确认下单'});
            if (!ok) return;
        }

        state.busy.order = true;
        const restore = setBusy(btn, '下单中…');
        try {
            /* 套餐类型与名称用于下单确认记录，缺失时后端仍按套餐 ID 正常下单 */
            const order = await StudyOrder.create({
                packageId: pkg.packageId,
                venueId: venue.id,
                purchaseNum: state.qty,
                packageType: pkg.packageType,
                packageName: pkg.packageName
            });
            /* 下单接口只保证返回订单号；用当前选择补齐回执与兜底订单卡需要的展示字段 */
            const created = Object.assign({}, order);
            if (!created.packageName) created.packageName = pkg.packageName;
            if (created.payPrice === null || created.payPrice === undefined) created.payPrice = total;
            if (created.payRealMoney === null || created.payRealMoney === undefined) {
                created.payRealMoney = created.payPrice;
            }
            if (created.discountPrice === null || created.discountPrice === undefined) {
                created.discountPrice = 0;
            }
            if (!created.buyTimeStr) created.buyTimeStr = pkg.consumeUseNumDesc;
            state.createdOrder = created;
            state.orders = [];
            state.ordersLoaded = false;
            goStep(3);
            toast('下单成功，请在小程序中完成支付');
        } catch (e) {
            const hint = /token/i.test(e.message) ? '，请回到第 1 步重新选择用户' : '';
            toast('下单失败：' + e.message + hint, false);
        } finally {
            state.busy.order = false;
            restore();
        }
    }

    /* ---------- 第 3 步：查看订单 ---------- */

    /* 支付状态文案：尚未从订单列表取到真实状态时，按创建时的待支付展示 */
    function payStatusText(order) {
        const text = order && order.payStateStr ? String(order.payStateStr).trim() : '';
        return text || '待支付';
    }

    function isPendingPay(status) {
        return /待支付|未支付|待付款/.test(String(status || ''));
    }

    function renderSuccess() {
        const box = $('#owSuccess');
        if (!box) return;
        const order = state.createdOrder;
        if (!order) {
            box.hidden = true;
            box.innerHTML = '';
            return;
        }
        box.hidden = false;
        const orderNo = order.orderNumber || order.userOrderId || order.orderId || order.id;
        const packageName = order.packageName || (state.package && state.package.packageName);
        /* 支付状态来自订单列表；用户在小程序支付后刷新/点击「刷新订单」即会更新 */
        const status = payStatusText(order);
        const pending = isPendingPay(status);
        const paid = StudyOrder.statusClass(status) === 'ok';
        box.innerHTML = '<div class="ow-success-main">'
            + '<div class="ow-success-eyebrow">' + (pending ? '下单完成' : '订单状态') + '</div>'
            + '<div class="ow-success-title">' + esc(pending ? '订单已创建' : '订单' + status) + '</div>'
            + '<div class="ow-success-no"><span class="k">订单号</span><span class="v">' + esc(dash(orderNo)) + '</span></div>'
            + '<div class="ow-success-facts">'
            + '<div><span class="k">套餐</span><span class="v">' + esc(dash(packageName)) + '</span></div>'
            + '<div><span class="k">应付金额</span><span class="v ow-money">' + fmtMoney(order.payPrice) + '</span></div>'
            + '<div><span class="k">订单状态</span><span class="v">'
            + '<span class="tag ' + StudyOrder.statusClass(status) + '">' + esc(status) + '</span></span></div>'
            + '</div>'
            + '<p class="ow-success-tip">'
            + esc(pending ? '订单已绑定当前执行用户，请在小程序中完成支付。'
                : (paid ? '支付已完成，订单已生效。' : '当前订单状态：' + status + '。'))
            + '</p>'
            + '</div>'
            + (pending
                ? '<div class="ow-success-next">'
                + '<div class="ow-next-title">接下来</div>'
                + '<ol class="ow-next-list">'
                + '<li><span class="n">1</span>打开微信「时不我待」小程序</li>'
                + '<li><span class="n">2</span>进入「我的订单」</li>'
                + '<li><span class="n">3</span>完成支付，订单生效</li>'
                + '</ol>'
                + '</div>'
                : '<div class="ow-success-next">'
                + '<div class="ow-next-title">' + (paid ? '已完成' : '订单状态') + '</div>'
                + '<ol class="ow-next-list"><li><span class="n">'
                + (paid ? '✓' : '·') + '</span>' + esc(status) + '</li></ol>'
                + '</div>');
    }

    /* 下单接口与订单列表可能用不同字段承载同一订单，统一收集可比较的标识 */
    function orderIdentifiers(order) {
        return StudyOrder.identifiers(order);
    }

    /* 列表加载后，用匹配到的真实订单补齐创建回执里缺失的套餐/金额等字段 */
    function enrichCreatedOrderFromList() {
        const created = state.createdOrder;
        if (!created) return;
        const createdIds = orderIdentifiers(created);
        if (!createdIds.length) return;
        const match = state.orders.find(order => orderIdentifiers(order).some(id => createdIds.includes(id)));
        if (!match) return;
        const merged = Object.assign({}, created);
        ['packageName', 'payPrice', 'payRealMoney', 'discountPrice', 'buyTimeStr',
            'payTypeStr', 'payTimeStr', 'createTimeStr', 'orderNumber'].forEach(key => {
            if (merged[key] === null || merged[key] === undefined || merged[key] === '') {
                merged[key] = match[key];
            }
        });
        /* 支付状态以订单列表的实时结果为准：下单回执里没有该字段，支付后刷新才能反映已支付 */
        if (match.payState !== null && match.payState !== undefined) {
            merged.payState = match.payState;
        }
        if (match.payStateStr !== null && match.payStateStr !== undefined && match.payStateStr !== '') {
            merged.payStateStr = match.payStateStr;
        }
        state.createdOrder = merged;
        renderSuccess();
        persist();
    }

    async function loadOrders() {
        if (state.busy.orders) return;
        state.busy.orders = true;
        const countEl = $('#owOrderCount');
        const list = $('#owOrderList');
        if (countEl) countEl.textContent = '读取中…';
        if (list) {
            list.innerHTML = Array.from({length: 3}, () => '<div class="ow-skeleton"></div>').join('');
        }
        try {
            const data = await api('order/user/list');
            state.orders = (data && data.list) || [];
            state.ordersLoaded = true;
            enrichCreatedOrderFromList();
            renderOrders();
        } catch (e) {
            state.orders = [];
            state.ordersLoaded = false;
            if (countEl) countEl.textContent = '';
            if (list) {
                list.innerHTML = '<div class="pkg-empty err-line">订单加载失败：' + esc(e.message)
                    + '<br><button class="btn sm" type="button" data-retry-orders="1">重试</button></div>';
            }
        } finally {
            state.busy.orders = false;
        }
    }

    function renderOrders() {
        const box = $('#owOrderList');
        if (!box) return;
        const created = state.createdOrder;
        const createdIds = orderIdentifiers(created);
        const list = state.orders.slice();
        const matched = createdIds.length > 0
            && list.some(order => orderIdentifiers(order).some(id => createdIds.includes(id)));
        const cards = [];

        if (created && !matched) {
            cards.push({
                __synthetic: true,
                packageName: created.packageName || (state.package && state.package.packageName),
                payPrice: created.payPrice,
                payRealMoney: created.payRealMoney !== null && created.payRealMoney !== undefined
                    ? created.payRealMoney : created.payPrice,
                discountPrice: created.discountPrice,
                buyTimeStr: created.buyTimeStr,
                payTypeStr: created.payTypeStr,
                payState: created.payState,
                payStateStr: created.payStateStr || '待支付',
                payTimeStr: created.payTimeStr,
                orderNumber: created.orderNumber || created.userOrderId || created.orderId || created.id,
                createTimeStr: '刚刚'
            });
        }
        cards.push(...list);

        const countEl = $('#owOrderCount');
        if (countEl) countEl.textContent = cards.length ? cards.length + ' 笔' : '';

        if (!cards.length) {
            box.innerHTML = '<div class="pkg-empty">当前用户暂无订单</div>';
            return;
        }

        box.innerHTML = cards.map(order => {
            const isNew = !!order.__synthetic
                || (createdIds.length > 0 && orderIdentifiers(order).some(id => createdIds.includes(id)));
            const status = dash(order.payStateStr);
            const statusTag = status === '—'
                ? ''
                : '<span class="tag ' + StudyOrder.statusClass(order.payStateStr) + '">' + esc(status) + '</span>';
            const paid = num(order.payRealMoney);
            const due = num(order.payPrice);
            const headline = paid !== null && paid > 0 ? paid : due;
            return '<article class="ow-order-card' + (isNew ? ' is-new' : '') + '">'
                + '<div class="ow-order-head">'
                + '<div class="ow-order-title">'
                + '<span class="ow-order-name">' + esc(dash(order.packageName)) + '</span>'
                + '<span class="ow-order-sub">下单于 ' + esc(dash(order.createTimeStr)) + '</span>'
                + '</div>'
                + statusTag
                + (isNew ? '<span class="tag ok">刚创建</span>' : '')
                + '<span class="ow-order-amount">' + fmtMoney(headline) + '</span>'
                + '</div>'
                + '<div class="ow-order-facts">'
                + '<div><span class="k">实付金额</span><span class="v">' + fmtMoney(order.payRealMoney) + '</span></div>'
                + '<div><span class="k">应付金额</span><span class="v">' + fmtMoney(order.payPrice) + '</span></div>'
                + '<div><span class="k">优惠金额</span><span class="v">' + fmtMoney(order.discountPrice) + '</span></div>'
                + '<div><span class="k">套餐规格</span><span class="v">' + esc(dash(order.buyTimeStr)) + '</span></div>'
                + '<div><span class="k">支付方式</span><span class="v">' + esc(dash(order.payTypeStr)) + '</span></div>'
                + '<div><span class="k">支付时间</span><span class="v">' + esc(dash(order.payTimeStr)) + '</span></div>'
                + '</div>'
                + '<div class="ow-order-foot">'
                + '<span class="k">订单号</span>'
                + '<span class="v">' + esc(dash(order.orderNumber)) + '</span>'
                + '</div>'
                + '</article>';
        }).join('');
    }

    /* ---------- 重置 / 再下一单 ---------- */

    function resetWizard(options) {
        const opts = options || {};
        const doReset = () => {
            detailSeq++;
            state.step = 1;
            state.user = null;
            state.searched = false;
            state.userResults = [];
            state.userTotal = 0;
            state.selectedUserId = null;
            state.package = null;
            state.packageRows = [];
            state.packagePage = 1;
            state.packageTotal = 0;
            state.pkgFilters = defaultPkgFilters();
            state.venues = [];
            state.venueId = null;
            state.qty = 1;
            state.createdOrder = null;
            state.orders = [];
            state.ordersLoaded = false;

            ['#fUserId', '#fUserName', '#fNickname', '#owMobile'].forEach(sel => {
                const el = $(sel);
                if (el) el.value = '';
            });
            resetPkgFilterInputs();
            setUserHint(DEFAULT_USER_HINT, false);
            updatePkgFilterNote();
            renderPkgChips();
            renderUserResults();
            renderSelectedUser();
            renderConfig();
            goStep(1);
            clearPersisted();
        };

        const hasProgress = !!(state.user || state.selectedUserId !== null || state.createdOrder);
        if (opts.confirm && hasProgress && typeof window.studyConfirm === 'function') {
            window.studyConfirm(opts.message || '重新开始会清空当前向导进度，已创建的订单不会删除。确认继续？', {
                title: opts.title || '重新开始',
                okText: opts.okText || '确认重置'
            }).then(ok => {
                if (ok) doReset();
            });
            return;
        }
        doReset();
    }

    function nextOrder() {
        detailSeq++;
        state.package = null;
        state.packageRows = [];
        state.packagePage = 1;
        state.packageTotal = 0;
        state.venues = [];
        state.venueId = null;
        state.qty = 1;
        state.createdOrder = null;
        state.orders = [];
        state.ordersLoaded = false;
        renderConfig();
        goStep(2);
    }
})();
