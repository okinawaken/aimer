/* 自习室 · 凭证管理页面逻辑 */

/* 兼容 LocalDateTime 的 "T" 分隔与后端 yyyy-MM-dd HH:mm:ss 格式 */
function fmtTime(v) {
    if (!v) return '—';
    return String(v).replace('T', ' ').replace(/\.\d+$/, '');
}

/* 凭证状态只展示是否已生成，不把 Token 本身带进列表 */
function credentialTag(row) {
    return row.token
        ? '<span class="tag ok">已生成</span>'
        : '<span class="tag warn">缺失</span>';
}

/* ===== 列表与分页 ===== */
/* 列表控制器稍后创建，这里先留引用供其他函数使用 */
let list = null;

function renderRows(rows) {
    const tbody = $('#tbody');
    tbody.innerHTML = rows.map(r => {
        return `<tr>
  <td class="user-cell" data-label="用户">${StudyIdentity.userCell(r, {
            detailLabel: '凭证详情',
            nameOpts: {fallback: u => '用户 #' + u.userId}
        })}</td>
  <td class="nw status-cell" data-label="凭据"><span class="td-val">${credentialTag(r)}</span></td>
  <td class="nw mono" data-label="用户 ID"><span class="td-val">${esc(dash(r.userId))}</span></td>
  <td class="nw" data-label="手机号"><span class="td-val">${esc(dash(r.mobile))}</span></td>
  <td class="nw time-cell" data-label="更新时间"><span class="td-val">${esc(fmtTime(r.updateTime))}</span></td>
  <td class="nw time-cell" data-label="创建时间"><span class="td-val">${esc(fmtTime(r.createTime))}</span></td>
  <td class="nw actions-cell" data-label="操作"><span class="td-val">
    <div class="row-actions">
      <button class="btn sm primary" data-act="detail" data-id="${esc(r.id)}" type="button">详情</button>
    </div>
  </span></td>
</tr>`;
    }).join('');
    tbody.setAttribute('aria-busy', 'false');
    /* 重新触发载入动效：筛选、翻页后表体轻微上浮 */
    tbody.classList.remove('is-fresh');
    void tbody.offsetWidth;
    tbody.classList.add('is-fresh');
}

/* 本页凭据覆盖率：主指标给数字，再配一条进度与一句下一步 */
function renderCoverage(ok, rows, error) {
    const count = rows.length;
    const missing = Math.max(0, count - ok);
    const rate = count ? Math.round(ok / count * 100) : 0;
    $('#kOkBar').style.width = rate + '%';
    $('#kOkRate').textContent = count ? rate + '%' : '—';
    $('#kMissing').textContent = missing;
    $('#kMissingFoot').textContent = error
        ? '加载失败'
        : (missing ? '建议同步或批量生成' : (count ? '本页凭证齐全' : '暂无记录'));
    $('#kpiMissing').classList.toggle('is-warn', missing > 0);
}

list = StudyList.create({
    pageSize: 50,
    fetch: ({pageIndex, pageSize}) => api('token/record', {
        query: {
            pageIndex,
            pageSize,
            userId: $('#fUserId').value.trim(),
            userName: $('#fUserName').value.trim(),
            nickname: $('#fNickname').value.trim(),
            mobile: $('#fMobile').value.trim()
        }
    }),
    skeleton: {
        columns: [
            {tdClass: 'sk-user-cell', sk: 'sk-user'},
            {sk: 'sk-status'},
            {sk: 'sk-id'},
            {sk: 'sk-mobile'},
            {sk: 'sk-time'},
            {sk: 'sk-time'},
            {sk: 'sk-ops'}
        ]
    },
    empty: {
        colspan: 7,
        title: '没有匹配的凭证',
        desc: '试试放宽筛选条件，或清除全部筛选后重新查看。',
        icon: 'search'
    },
    renderRows: renderRows,
    onPager: ({rows, total, error}) => {
        const ok = rows.filter(r => !!r.token).length;
        const users = new Set(rows
            .map(r => (r.userId === null || r.userId === undefined) ? '' : String(r.userId))
            .filter(Boolean)).size;
        $('#kTotal').textContent = total;
        $('#kOk').textContent = ok;
        $('#kUsers').textContent = users;
        $('#totalText').textContent = `共 ${total} 条`;
        renderCoverage(ok, rows, error);
    },
    filters: {
        baseline: '展示全部凭证',
        fields: [
            {key: 'userId', selector: '#fUserId', label: '用户 ID'},
            {key: 'userName', selector: '#fUserName', label: '用户名'},
            {key: 'nickname', selector: '#fNickname', label: '昵称'},
            {key: 'mobile', selector: '#fMobile', label: '手机号'}
        ]
    }
});

/* ===== 详情抽屉 ===== */
let currentId = null;
let currentToken = '';
let currentBase = null;
let tokenVisible = false;
const useTokenBtn = $('#btnUseToken');

async function openDetail(id) {
    currentId = id;
    useTokenBtn.disabled = true;
    $('#drawerMask').classList.add('show');
    $('#drawer').classList.add('show');
    await loadDetail();
}

/* 先取基础信息拿到小程序 Token，再用 Token 并发拉套餐、订单、预约与签到；任一区块失败不影响其他区块 */
async function loadDetail() {
    if (currentId === null) return;
    const id = currentId;
    resetBase();
    $('#dPkgCount').textContent = '—';
    $('#dOrderCount').textContent = '—';
    $('#dReserveCount').textContent = '—';
    $('#dSignCount').textContent = '—';
    setPkgSkeleton();
    setOrderSkeleton();
    setReserveSkeleton();
    setSignSkeleton();
    useTokenBtn.disabled = true;
    await loadBase(id);
    if (id !== currentId) return;
    if (!currentToken) {
        setPkgPlaceholder('无法加载：缺少小程序 Token', true);
        setOrderPlaceholder('无法加载：缺少小程序 Token', true);
        setReservePlaceholder('无法加载：缺少小程序 Token', true);
        setSignPlaceholder('无法加载：缺少小程序 Token', true);
        return;
    }
    const token = currentToken;
    await Promise.allSettled([
        loadPackages(id, token),
        loadOrders(id, token),
        loadReserves(id, token),
        loadSigns(id, token)
    ]);
}

async function loadBase(id) {
    try {
        const data = await api('token/record/' + id);
        if (id !== currentId) return;
        if (!data) throw new Error('记录不存在');
        renderBase(data);
        useTokenBtn.disabled = false;
    } catch (e) {
        if (id !== currentId) return;
        $('#dToken').textContent = '加载失败';
        $('#dTokenState').className = 'tag warn';
        $('#dTokenState').textContent = '加载失败';
        toast('基础信息加载失败：' + e.message, false);
    }
}

async function loadPackages(id, token) {
    try {
        const data = await api('token/record/packages', {query: {token}});
        if (id !== currentId) return;
        const rows = Array.isArray(data) ? data : [];
        $('#dPkgCount').textContent = String(rows.length);
        renderPackages(rows);
    } catch (e) {
        if (id !== currentId) return;
        $('#dPkgCount').textContent = '—';
        setPkgPlaceholder('加载失败：' + e.message, true);
    }
}

async function loadSigns(id, token) {
    try {
        const data = await api('token/record/signs', {query: {token}});
        if (id !== currentId) return;
        const rows = Array.isArray(data) ? data : [];
        $('#dSignCount').textContent = String(rows.length);
        renderSigns(rows);
    } catch (e) {
        if (id !== currentId) return;
        $('#dSignCount').textContent = '—';
        setSignPlaceholder('加载失败：' + e.message, true);
    }
}

async function loadOrders(id, token) {
    try {
        const data = await api('token/record/orders', {query: {token}});
        if (id !== currentId) return;
        const rows = Array.isArray(data) ? data : [];
        $('#dOrderCount').textContent = String(rows.length);
        renderOrders(rows);
    } catch (e) {
        if (id !== currentId) return;
        $('#dOrderCount').textContent = '—';
        setOrderPlaceholder('加载失败：' + e.message, true);
    }
}

async function loadReserves(id, token) {
    try {
        const data = await api('token/record/reserves', {query: {token}});
        if (id !== currentId) return;
        const rows = Array.isArray(data) ? data : [];
        $('#dReserveCount').textContent = String(rows.length);
        renderReserves(rows);
    } catch (e) {
        if (id !== currentId) return;
        $('#dReserveCount').textContent = '—';
        setReservePlaceholder('加载失败：' + e.message, true);
    }
}

function resetBase() {
    currentToken = '';
    currentBase = null;
    tokenVisible = false;
    $('#dHeadName').textContent = '—';
    $('#dUserId').textContent = '—';
    $('#dUserName').textContent = '—';
    $('#dNickname').textContent = '—';
    $('#dMobile').textContent = '—';
    $('#dCreateTime').textContent = '—';
    $('#dUpdateTime').textContent = '—';
    renderToken();
    $('#dToken').textContent = '加载中…';
    $('#dTokenState').className = 'tag pause';
    $('#dTokenState').textContent = '加载中';
}

function renderBase(data) {
    currentToken = data.token || '';
    currentBase = data;
    tokenVisible = false;
    const name = StudyIdentity.displayName(data, {fallback: u => '用户 #' + u.userId});
    const handle = data.userName && data.nickname && data.userName !== data.nickname
        ? ' · @' + data.userName
        : '';
    $('#dHeadName').textContent = name + handle;
    $('#dUserId').textContent = dash(data.userId);
    $('#dUserName').textContent = dash(data.userName);
    $('#dNickname').textContent = dash(data.nickname);
    $('#dMobile').textContent = dash(data.mobile);
    $('#dCreateTime').textContent = fmtTime(data.createTime);
    $('#dUpdateTime').textContent = fmtTime(data.updateTime);
    renderToken();
}

function fmtYuan(v) {
    if (v === null || v === undefined || v === '') return '—';
    const n = Number(v);
    if (!Number.isFinite(n)) return '—';
    return (Math.round(n * 100) / 100) + ' 元';
}

/* 抽屉列表载入中的骨架卡片，与主列表同一套 shimmer */
function skeletonCard() {
    return `<div class="pkg-card skeleton-card" aria-hidden="true">
  <div class="sk sk-card-name"></div>
  <div class="sk-meta-row">
    <span class="sk sk-card-meta"></span>
    <span class="sk sk-card-meta"></span>
    <span class="sk sk-card-meta"></span>
    <span class="sk sk-card-meta"></span>
  </div>
</div>`;
}

function setPkgSkeleton() {
    const box = $('#dPkgList');
    box.classList.remove('is-fresh');
    box.innerHTML = Array.from({length: 2}, skeletonCard).join('');
}

function setSignSkeleton() {
    const box = $('#dSignList');
    box.classList.remove('is-fresh');
    box.innerHTML = Array.from({length: 2}, skeletonCard).join('');
}

function setOrderSkeleton() {
    orderRows = [];
    $('#btnToggleOrders').hidden = true;
    const box = $('#dOrderList');
    box.classList.remove('is-fresh');
    box.innerHTML = Array.from({length: 2}, skeletonCard).join('');
}

function setReserveSkeleton() {
    reserveRows = [];
    $('#btnToggleReserves').hidden = true;
    const box = $('#dReserveList');
    box.classList.remove('is-fresh');
    box.innerHTML = Array.from({length: 2}, skeletonCard).join('');
}

function setPkgPlaceholder(text, isError) {
    const box = $('#dPkgList');
    box.classList.remove('is-fresh');
    box.innerHTML = `<div class="pkg-empty${isError ? ' err-line' : ''}">${esc(text)}</div>`;
}

function setSignPlaceholder(text, isError) {
    const box = $('#dSignList');
    box.classList.remove('is-fresh');
    box.innerHTML = `<div class="pkg-empty${isError ? ' err-line' : ''}">${esc(text)}</div>`;
}

function setOrderPlaceholder(text, isError) {
    const box = $('#dOrderList');
    box.classList.remove('is-fresh');
    box.innerHTML = `<div class="pkg-empty${isError ? ' err-line' : ''}">${esc(text)}</div>`;
}

function setReservePlaceholder(text, isError) {
    const box = $('#dReserveList');
    box.classList.remove('is-fresh');
    box.innerHTML = `<div class="pkg-empty${isError ? ' err-line' : ''}">${esc(text)}</div>`;
}

/* 卡片列表整体轻微上浮，和主列表的载入反馈一致 */
function markFresh(box) {
    box.classList.remove('is-fresh');
    void box.offsetWidth;
    box.classList.add('is-fresh');
}

/* 最近的签到记录：学习日期 + 门店/座位 + 签到签退时间 + 学习时长 */
function renderSigns(list) {
    if (!list.length) {
        setSignPlaceholder('暂无签到记录');
        return;
    }
    $('#dSignList').innerHTML = list.map(r => {
        const seat = r.venueAreaSeat || {};
        const seatText = [seat.areaName, seat.seatNumber].filter(Boolean).join(' / ');
        const payTag = r.hasPayed === 1
            ? '<span class="tag ok">已扣费</span>'
            : '<span class="tag pause">未扣费</span>';
        const payPackage = r.hasPayed === 1 && r.packageNamePayed
            ? `<div class="pkg-order"><span class="k">扣费套餐</span><span class="v">${esc(r.packageNamePayed)}</span></div>`
            : '';
        return `<div class="pkg-card">
  <div class="pkg-head">
    <div class="pkg-name">${esc(dash(r.signDateStr))}</div>
    ${payTag}
  </div>
  <div class="pkg-meta">
    <div><span class="k">门店</span><span class="v">${esc(dash(r.venue && r.venue.venueName))}</span></div>
    <div><span class="k">座位</span><span class="v">${esc(dash(seatText))}</span></div>
    <div><span class="k">签到时间</span><span class="v">${esc(dash(r.signInTimeStr))}</span></div>
    <div><span class="k">签退时间</span><span class="v">${esc(dash(r.signOutTimeStr))}</span></div>
    <div><span class="k">学习时长</span><span class="v">${esc(dash(r.studyMinuteStr))}</span></div>
  </div>
  ${payPackage}
</div>`;
    }).join('');
    markFresh($('#dSignList'));
}

/* 订单与预约默认只展示最近几条，长列表按需展开，避免抽屉被几百条记录拉长 */
const DETAIL_LIST_MAX = 6;
let orderRows = [];
let reserveRows = [];
let ordersExpanded = false;
let reservesExpanded = false;

function orderCard(o) {
    return `<article class="pkg-card">
  <div class="pkg-head">
    <div class="pkg-name">${esc(dash(o.packageName))}</div>
    ${StudyOrder.statusTag(o.payStateStr)}
  </div>
  <div class="order-meta">
    <div><span class="k">实付金额</span><span class="v order-money">${esc(fmtYuan(o.payRealMoney))}</span></div>
    <div><span class="k">应付金额</span><span class="v">${esc(fmtYuan(o.payPrice))}</span></div>
    <div><span class="k">优惠金额</span><span class="v">${esc(fmtYuan(o.discountPrice))}</span></div>
    <div><span class="k">套餐规格</span><span class="v">${esc(dash(o.buyTimeStr))}</span></div>
    <div><span class="k">支付方式</span><span class="v">${esc(dash(o.payTypeStr))}</span></div>
    <div><span class="k">下单时间</span><span class="v">${esc(dash(o.createTimeStr))}</span></div>
    <div><span class="k">支付时间</span><span class="v">${esc(dash(o.payTimeStr))}</span></div>
  </div>
  <div class="pkg-order">
    <span class="k">订单号</span>
    <span class="v mono">${esc(dash(o.orderNumber))}</span>
  </div>
</article>`;
}

function reserveCard(r) {
    const date = [r.reserveDateStr, r.reserveWeekStr].filter(Boolean).join(' ');
    const seatText = [r.areaName, r.seatNumber].filter(Boolean).join(' / ');
    return `<article class="pkg-card">
  <div class="pkg-head">
    <div class="pkg-name">${esc(dash(date))}</div>
    ${StudyOrder.statusTag(r.reserveStatusDesc)}
  </div>
  <div class="pkg-meta">
    <div><span class="k">时段</span><span class="v">${esc(dash(r.reserveTimeStr))}</span></div>
    <div><span class="k">门店</span><span class="v">${esc(dash(r.venueName))}</span></div>
    <div><span class="k">区域 / 座位</span><span class="v">${esc(dash(seatText))}</span></div>
    <div><span class="k">预约 ID</span><span class="v mono">${esc(dash(r.id))}</span></div>
  </div>
</article>`;
}

function renderOrders(list) {
    orderRows = list;
    ordersExpanded = false;
    renderOrderList();
}

function renderOrderList() {
    if (!orderRows.length) {
        setOrderPlaceholder('暂无订单');
        $('#btnToggleOrders').hidden = true;
        return;
    }
    const shown = ordersExpanded ? orderRows : orderRows.slice(0, DETAIL_LIST_MAX);
    $('#dOrderList').innerHTML = shown.map(orderCard).join('');
    markFresh($('#dOrderList'));
    const toggle = $('#btnToggleOrders');
    toggle.hidden = orderRows.length <= DETAIL_LIST_MAX;
    toggle.textContent = ordersExpanded ? '收起' : `展开全部（${orderRows.length}）`;
}

function renderReserves(list) {
    reserveRows = list;
    reservesExpanded = false;
    renderReserveList();
}

function renderReserveList() {
    if (!reserveRows.length) {
        setReservePlaceholder('暂无预约');
        $('#btnToggleReserves').hidden = true;
        return;
    }
    const shown = reservesExpanded ? reserveRows : reserveRows.slice(0, DETAIL_LIST_MAX);
    $('#dReserveList').innerHTML = shown.map(reserveCard).join('');
    markFresh($('#dReserveList'));
    const toggle = $('#btnToggleReserves');
    toggle.hidden = reserveRows.length <= DETAIL_LIST_MAX;
    toggle.textContent = reservesExpanded ? '收起' : `展开全部（${reserveRows.length}）`;
}

/* 卡片内容：detail 为空时展示基础信息与加载态/失败原因 */
function pkgCardBody(p, detail, error) {
    const name = (detail && detail.packageName) || p.packageName;
    const typeTag = detail && detail.packageTypeStr
        ? `<span class="tag pause">${esc(detail.packageTypeStr)}</span>`
        : '';
    const head = `<div class="pkg-head"><div class="pkg-name">${esc(dash(name))}</div>${typeTag}</div>`;
    if (!detail) {
        const note = error
            ? `<div class="pkg-order"><span class="k">套餐详情</span><span class="v err-line">加载失败：${esc(error)}</span></div>`
            : '<div class="pkg-order"><span class="k">套餐详情</span><span class="v">加载中…</span></div>';
        return head + note;
    }
    const venueCount = Array.isArray(detail.venueList) ? detail.venueList.length : 0;
    return head
        + '<div class="pkg-meta">'
        + `<div><span class="k">售价</span><span class="v">${esc(fmtYuan(detail.packageAccountPriceYuan))}</span></div>`
        + `<div><span class="k">可用时长</span><span class="v">${esc(dash(detail.consumeUseNumDesc))}</span></div>`
        + `<div><span class="k">有效期</span><span class="v">${esc(dash(detail.validTimeDesc))}</span></div>`
        + `<div><span class="k">可用时段</span><span class="v">${esc(dash(detail.settleHourDesc))}</span></div>`
        + `<div><span class="k">可用区域</span><span class="v">${esc(dash(detail.useAreasDesc))}</span></div>`
        + `<div><span class="k">限购</span><span class="v">${esc(dash(detail.buyPerNumDesc))}</span></div>`
        + `<div><span class="k">可用门店</span><span class="v">${venueCount ? venueCount + ' 家' : '—'}</span></div>`
        + `<div><span class="k">套餐ID</span><span class="v">${esc(dash(p.packageId))}</span></div>`
        + '</div>'
        + (detail.packageDesc
            ? `<div class="pkg-order"><span class="k">套餐说明</span><span class="v">${esc(detail.packageDesc)}</span></div>`
            : '');
}

let packagesRequestId = 0;

/* Token 记录只存套餐ID/名称/类型，其余参数按 packageId 实时查询套餐详情接口 */
function renderPackages(list) {
    const requestId = ++packagesRequestId;
    if (!list.length) {
        setPkgPlaceholder('暂无已购套餐');
        return;
    }
    $('#dPkgList').innerHTML = list.map((p, i) =>
        `<div class="pkg-card" id="pkgCard${i}">${pkgCardBody(p, null, null)}</div>`
    ).join('');
    markFresh($('#dPkgList'));
    list.forEach((p, i) => {
        const card = document.getElementById('pkgCard' + i);
        if (!card) return;
        if (p.packageId === null || p.packageId === undefined) {
            card.innerHTML = pkgCardBody(p, null, '缺少套餐ID');
            return;
        }
        api('package/v2/detail/' + p.packageId).then(detail => {
            if (requestId !== packagesRequestId) return;
            card.innerHTML = detail
                ? pkgCardBody(p, detail, null)
                : pkgCardBody(p, null, '详情为空');
        }).catch(e => {
            if (requestId !== packagesRequestId) return;
            card.innerHTML = pkgCardBody(p, null, e.message);
        });
    });
}

function renderToken() {
    const box = $('#dToken');
    const btn = $('#btnToggleToken');
    const copyBtn = $('#btnCopyToken');
    const state = $('#dTokenState');
    if (!currentToken) {
        box.textContent = '—';
        box.classList.remove('revealed');
        btn.disabled = true;
        btn.textContent = '显示';
        copyBtn.disabled = true;
        state.className = 'tag warn';
        state.textContent = '缺失';
        return;
    }
    btn.disabled = false;
    copyBtn.disabled = false;
    btn.textContent = tokenVisible ? '隐藏' : '显示';
    box.textContent = tokenVisible ? currentToken : '••••••••••••••••••••••••';
    box.classList.toggle('revealed', tokenVisible);
    state.className = 'tag ok';
    state.textContent = '已生成';
}

function closeDetail() {
    $('#drawerMask').classList.remove('show');
    $('#drawer').classList.remove('show');
}

async function copyToken() {
    if (!currentToken) return;
    try {
        if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(currentToken);
        } else {
            const ta = document.createElement('textarea');
            ta.value = currentToken;
            ta.style.position = 'fixed';
            ta.style.opacity = '0';
            document.body.appendChild(ta);
            ta.select();
            document.execCommand('copy');
            ta.remove();
        }
        toast('Token 已复制');
    } catch (e) {
        toast('复制失败，请先显示 Token 后手动复制', false);
    }
}

/* ===== 设为 bindMobile 接口返回的 Token，同时保存所选小程序 appid 与 Token ===== */
let bindOptions = null;
let bindReturnFocus = null;
let bindComboWasOpen = false;

async function openBindDialog() {
    if (currentId === null) return;
    bindReturnFocus = document.activeElement;
    renderBindTarget();
    $('#bindAppid').value = '';
    $('#btnBindSubmit').disabled = true;
    $('#bindMask').classList.add('show');
    try {
        await loadBindOptions();
        const input = document.getElementById('bindAppidInput');
        if (input) input.focus();
    } catch (e) {
        setBindPlaceholder('加载失败，请关闭后重试');
        toast('小程序列表加载失败：' + e.message, false);
    }
}

/* 目标身份：与列表同一套头像与展示名规则 */
function renderBindTarget() {
    const data = currentBase;
    if (!data) {
        $('#bindAvatar').textContent = '—';
        $('#bindName').textContent = '—';
        $('#bindHandle').textContent = '';
        $('#bindMeta').textContent = '—';
        return;
    }
    const raw = data.nickname || data.userName;
    $('#bindAvatar').textContent = raw ? Array.from(raw)[0].toUpperCase() : '—';
    $('#bindName').textContent = StudyIdentity.displayName(data, {fallback: u => '用户 #' + u.userId});
    $('#bindHandle').textContent = data.userName && data.nickname && data.userName !== data.nickname
        ? '@' + data.userName
        : '';
    const meta = [];
    if (data.userId !== null && data.userId !== undefined) meta.push('用户 #' + data.userId);
    const mobile = StudyIdentity.maskMobile(data.mobile);
    if (mobile) meta.push('手机号 ' + mobile);
    $('#bindMeta').textContent = meta.join(' · ') || '—';
}

/* 下拉选项取自后端固定枚举；默认回填当前账号已选的小程序，避免每次重选 */
async function loadBindOptions() {
    const current = await api('user-setting/me').catch(() => null);
    if (!bindOptions) {
        const options = await api('user-setting/appid-options');
        bindOptions = options || [];
        const select = $('#bindAppid');
        /* 占位项不进下拉列表，避免被当成「第一条数据」选中 */
        select.innerHTML = '<option value="" hidden>请选择小程序</option>'
            + bindOptions.map(option => '<option value="' + esc(option.value) + '">'
                + esc(option.label) + '</option>').join('');
        select.disabled = false;
    }
    $('#bindAppid').value = (current && current.appid) || '';
    syncBindSubmit();
}

function setBindPlaceholder(text) {
    const select = $('#bindAppid');
    select.innerHTML = '<option value="" hidden>' + esc(text) + '</option>';
    select.disabled = true;
    syncBindSubmit();
}

function syncBindSubmit() {
    $('#btnBindSubmit').disabled = !$('#bindAppid').value;
}

function closeBindDialog() {
    $('#bindMask').classList.remove('show');
    if (bindReturnFocus && typeof bindReturnFocus.focus === 'function') {
        bindReturnFocus.focus();
    }
    bindReturnFocus = null;
}

async function submitBindToken() {
    if (currentId === null) return;
    const appid = $('#bindAppid').value;
    if (!appid) {
        toast('请选择所属小程序', false);
        return;
    }
    const btn = $('#btnBindSubmit');
    if (btn.disabled) return;
    btn.disabled = true;
    const label = btn.textContent;
    btn.textContent = '保存中…';
    try {
        await api('token/record/' + currentId + '/use-bind-mobile', {method: 'POST', body: {appid}});
        toast('已设为 bindMobile Token，并保存所选小程序');
        closeBindDialog();
    } catch (e) {
        toast(e.message || '操作失败', false);
    } finally {
        btn.textContent = label;
        if ($('#bindMask').classList.contains('show')) syncBindSubmit();
    }
}

/* ===== 批量生成 / 同步 ===== */
const batch = StudyBatch.create({
    mask: '#batchMask',
    start: '#startUserId',
    end: '#endUserId',
    submitBtn: '#btnBatchSubmit',
    syncBtn: '#btnSync',
    noun: '用户',
    startField: 'startUserId',
    endField: 'endUserId',
    batchApi: 'token/record/batch',
    syncApi: 'token/record/sync',
    confirmText: count => `本次将为 ${count} 个用户生成 Token，任务在后台执行，确认继续？`,
    syncTitle: '同步新用户',
    syncText: '将从库中最大用户 ID 开始向上探测，为上游新增用户补充凭证。任务在后台异步执行，确认继续？',
    refreshDelay: 1500,
    syncDelay: 1500,
    afterSubmit: () => list.reloadFirstPage(),
    afterSync: () => list.reloadFirstPage()
});

/* ===== 事件绑定 ===== */
$('#btnSearch').addEventListener('click', () => list.search());
$('#fUserId').addEventListener('keydown', e => {
    if (e.key === 'Enter') list.search();
});
$('#fUserName').addEventListener('keydown', e => {
    if (e.key === 'Enter') list.search();
});
$('#fNickname').addEventListener('keydown', e => {
    if (e.key === 'Enter') list.search();
});
$('#fMobile').addEventListener('keydown', e => {
    if (e.key === 'Enter') list.search();
});
$('#btnReset').addEventListener('click', () => list.filters.clearAll());
$('#activeFilters').addEventListener('click', e => {
    const chip = e.target.closest('[data-chip]');
    if (chip) list.filters.clear(chip.dataset.chip);
});
$('#btnRefresh').addEventListener('click', () => list.load());
StudyPager.bind(list);
StudyList.bindTable(list, {
    onClick: e => {
        const btn = e.target.closest('button[data-act="detail"]');
        if (btn) openDetail(Number(btn.dataset.id));
    }
});

$('#btnDetailRefresh').addEventListener('click', loadDetail);
useTokenBtn.addEventListener('click', openBindDialog);
$('#bindAppid').addEventListener('change', syncBindSubmit);
$('#btnBindCancel').addEventListener('click', closeBindDialog);
$('#btnBindSubmit').addEventListener('click', submitBindToken);
$('#bindMask').addEventListener('click', e => {
    if (e.target === $('#bindMask')) closeBindDialog();
});
/* 弹窗内 Tab 循环，焦点不落到遮罩后的抽屉与列表 */
$('#bindMask').addEventListener('keydown', e => {
    if (e.key !== 'Tab') return;
    const items = $$('#bindMask input:not([disabled]), #bindMask button:not([disabled])')
        .filter(el => el.tabIndex >= 0 && el.offsetWidth > 0);
    if (!items.length) return;
    const first = items[0];
    const last = items[items.length - 1];
    if (e.shiftKey && document.activeElement === first) {
        e.preventDefault();
        last.focus();
    } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first.focus();
    }
});
/* 下拉菜单打开时按 Esc 只收起菜单，不关闭整个弹窗 */
$('#bindMask').addEventListener('keydown', e => {
    bindComboWasOpen = e.key === 'Escape' && !!e.target.closest('.select-combo.is-open');
}, true);
$('#btnToggleOrders').addEventListener('click', () => {
    ordersExpanded = !ordersExpanded;
    renderOrderList();
});
$('#btnToggleReserves').addEventListener('click', () => {
    reservesExpanded = !reservesExpanded;
    renderReserveList();
});
$('#btnCloseDrawer').addEventListener('click', closeDetail);
$('#drawerMask').addEventListener('click', closeDetail);
$('#btnToggleToken').addEventListener('click', () => {
    tokenVisible = !tokenVisible;
    renderToken();
});
$('#btnCopyToken').addEventListener('click', copyToken);

StudyBatch.bind(batch);
document.addEventListener('keydown', e => {
    if (e.key !== 'Escape') return;
    if (bindComboWasOpen) {
        bindComboWasOpen = false;
        return;
    }
    if ($('#bindMask').classList.contains('show')) {
        closeBindDialog();
        return;
    }
    if ($('#drawer').classList.contains('show')) {
        closeDetail();
        return;
    }
    if ($('#batchMask').classList.contains('show')) batch.close();
});

(function initHero() {
    const d = new Date();
    const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    $('#heroDay').textContent = String(d.getMonth() + 1).padStart(2, '0') + '.' + String(d.getDate()).padStart(2, '0');
    $('#heroMonth').textContent = d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月 · ' + wd;
})();
list.load();
