/* 自习室 · 凭证管理页面逻辑 */

/* 兼容 LocalDateTime 的 "T" 分隔与后端 yyyy-MM-dd HH:mm:ss 格式 */
function fmtTime(v) {
    if (!v) return '—';
    return String(v).replace('T', ' ').replace(/\.\d+$/, '');
}

/* 用户展示名：昵称优先，其次用户名，最后回退到用户 ID */
function displayName(row) {
    return row.nickname || row.userName || ('用户 #' + row.userId);
}

/* 头像只取展示名的第一个字，纯装饰，读屏跳过 */
function avatarText(row) {
    const name = String(displayName(row)).trim();
    return name ? Array.from(name)[0].toUpperCase() : '—';
}

/* 凭证状态只展示是否已生成，不把 Token 本身带进列表 */
function credentialTag(row) {
    return row.token
        ? '<span class="tag ok">已生成</span>'
        : '<span class="tag warn">缺失</span>';
}

function userCell(row) {
    const name = esc(displayName(row));
    const handle = row.userName && row.nickname && row.userName !== row.nickname
        ? `<span class="user-handle">@${esc(row.userName)}</span>`
        : '';
    return `<span class="td-val user">
      <span class="user-avatar" aria-hidden="true">${esc(avatarText(row))}</span>
      <span class="user-meta">
        <span class="user-line">
          <button class="user-link" type="button" data-act="detail" data-id="${esc(row.id)}"
                  title="${esc(displayName(row))} · 查看凭证详情"
                  aria-label="查看 ${esc(displayName(row))} 的凭证详情">${name}</button>
          ${credentialTag(row)}
        </span>
        ${handle}
      </span>
    </span>`;
}

/* 载入中的骨架行：保持表格高度稳定，并让翻页与筛选有明确反馈 */
function renderSkeleton(tbody) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'true');
    tbody.innerHTML = Array.from({length: 6}, () => `<tr class="skeleton-row">
  <td class="sk-user-cell"><span class="sk sk-user"></span></td>
  <td><span class="sk sk-id"></span></td>
  <td><span class="sk sk-mobile"></span></td>
  <td><span class="sk sk-time"></span></td>
  <td><span class="sk sk-time"></span></td>
  <td><span class="sk sk-ops"></span></td>
</tr>`).join('');
}

/* 空结果：给出下一步动作，而不是一行灰字 */
function renderEmpty(tbody) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'false');
    tbody.innerHTML = `<tr class="is-empty-row"><td class="empty" colspan="6">
  <div class="tbl-empty">
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="10.5" cy="10.5" r="6" fill="none" stroke="currentColor" stroke-width="1.5"/>
      <path d="m15 15 4.2 4.2" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
    </svg>
    <p class="tbl-empty-title">没有匹配的凭证</p>
    <p class="tbl-empty-desc">试试放宽筛选条件，或清除全部筛选后重新查看。</p>
    <button class="btn sm" type="button" data-clear-filters>清除筛选</button>
  </div>
</td></tr>`;
}

function renderError(tbody, msg) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'false');
    tbody.innerHTML = `<tr class="is-empty-row"><td class="empty" colspan="6">
  <div class="tbl-empty">
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="8" fill="none" stroke="currentColor" stroke-width="1.5"/>
      <path d="M12 8v5M12 16.2v.1" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>
    </svg>
    <p class="tbl-empty-title">加载失败</p>
    <p class="tbl-empty-desc">${esc(msg)}</p>
    <button class="btn sm" type="button" data-retry>重新加载</button>
  </div>
</td></tr>`;
}

/* ===== 列表与分页 ===== */
const DEFAULT_PAGE_SIZE = 50;

let pageIndex = 1;
/* 显式重置，避免浏览器恢复上次选择的每页条数 */
$('#pageSize').value = String(DEFAULT_PAGE_SIZE);
let pageSize = DEFAULT_PAGE_SIZE;
let total = 0;

/* ===== 已选筛选条件 ===== */
function activeFilterChips() {
    const chips = [];
    const add = (key, label) => chips.push({key, label});
    const userId = $('#fUserId').value.trim();
    const userName = $('#fUserName').value.trim();
    const nickname = $('#fNickname').value.trim();
    const mobile = $('#fMobile').value.trim();
    if (userId) add('userId', '用户 ID · ' + userId);
    if (userName) add('userName', '用户名 · ' + userName);
    if (nickname) add('nickname', '昵称 · ' + nickname);
    if (mobile) add('mobile', '手机号 · ' + mobile);
    return chips;
}

function renderFilterChips() {
    const box = $('#activeFilters');
    if (!box) return;
    const chips = activeFilterChips();
    if (!chips.length) {
        box.innerHTML = '<span class="filter-baseline">展示全部凭证</span>';
        return;
    }
    box.innerHTML = chips.map(chip => '<button type="button" class="filter-chip" data-chip="' + chip.key
        + '" title="移除该筛选" aria-label="移除筛选：' + esc(chip.label) + '"><span>' + esc(chip.label) + '</span>'
        + '<svg viewBox="0 0 12 12" aria-hidden="true"><path d="M3 3l6 6M9 3l-6 6" fill="none" '
        + 'stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg></button>').join('');
}

/* 点掉一个筛选标签：只清除该项，然后从第一页重新查询 */
function clearFilter(key) {
    if (key === 'userId') $('#fUserId').value = '';
    else if (key === 'userName') $('#fUserName').value = '';
    else if (key === 'nickname') $('#fNickname').value = '';
    else if (key === 'mobile') $('#fMobile').value = '';
    pageIndex = 1;
    loadList();
}

function clearAllFilters() {
    ['#fUserId', '#fUserName', '#fNickname', '#fMobile'].forEach(sel => {
        $(sel).value = '';
    });
    pageIndex = 1;
    loadList();
}

async function loadList() {
    const tbody = $('#tbody');
    renderFilterChips();
    renderSkeleton(tbody);
    try {
        const data = await api('token/record', {
            query: {
                pageIndex,
                pageSize,
                userId: $('#fUserId').value.trim(),
                userName: $('#fUserName').value.trim(),
                nickname: $('#fNickname').value.trim(),
                mobile: $('#fMobile').value.trim()
            }
        });
        const rows = (data && data.rows) || [];
        total = (data && data.total) || 0;
        /* 页码超出范围时（筛选或删记录后）回到最后一页重新加载 */
        const pages = Math.max(1, Math.ceil(total / pageSize));
        if (pageIndex > pages) {
            pageIndex = pages;
            return loadList();
        }
        renderRows(rows);
        renderPager();
    } catch (e) {
        renderError(tbody, '加载失败：' + e.message);
        $('#totalText').textContent = '共 0 条';
        $('#kTotal').textContent = '0';
        $('#kPages').textContent = '0';
        $('#kPage').textContent = '0';
        $('#kPageSize').textContent = pageSize;
        $('#pageNums').innerHTML = '';
        $('#pageInfo').innerHTML = '第 <b>1</b> / <b>1</b> 页';
        $('#btnPrev').disabled = true;
        $('#btnNext').disabled = true;
    }
}

function renderRows(rows) {
    const tbody = $('#tbody');
    if (!rows.length) {
        renderEmpty(tbody);
        return;
    }
    tbody.innerHTML = rows.map(r => {
        return `<tr>
  <td class="user-cell" data-label="用户">${userCell(r)}</td>
  <td class="nw mono" data-label="用户 ID"><span class="td-val">${esc(dash(r.userId))}</span></td>
  <td class="nw" data-label="手机号"><span class="td-val">${esc(dash(r.mobile))}</span></td>
  <td class="nw time-cell" data-label="更新时间"><span class="td-val">${esc(fmtTime(r.updateTime))}</span></td>
  <td class="nw time-cell" data-label="创建时间"><span class="td-val">${esc(fmtTime(r.createTime))}</span></td>
  <td class="nw actions-cell" data-label="操作"><span class="td-val">
    <div class="row-actions">
      <button class="btn sm primary" data-act="detail" data-id="${esc(r.id)}" type="button">详情</button>
      <button class="btn sm" data-act="use" data-id="${esc(r.id)}" type="button" title="用作 bindMobile 接口返回的 Token，并同步更新当前用户绑定的 Token">设为绑定 Token</button>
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

function renderPager() {
    const pages = Math.max(1, Math.ceil(total / pageSize));
    $('#kTotal').textContent = total;
    $('#kPages').textContent = pages;
    $('#kPage').textContent = pageIndex;
    $('#kPageSize').textContent = pageSize;
    $('#totalText').textContent = `共 ${total} 条`;
    $('#pageInfo').innerHTML = `第 <b>${pageIndex}</b> / <b>${pages}</b> 页`;
    $('#btnPrev').disabled = pageIndex <= 1;
    $('#btnNext').disabled = pageIndex >= pages;
    $('#pageNums').innerHTML = pageItems(pageIndex, pages).map(p => {
        if (p === '…') return '<span class="page-ellipsis" aria-hidden="true">…</span>';
        const current = p === pageIndex;
        return `<button type="button" class="page-btn page-num${current ? ' is-current' : ''}"`
            + ` data-page="${p}" aria-label="第 ${p} 页"${current ? ' aria-current="page"' : ''}>${p}</button>`;
    }).join('');
    const jump = $('#pageJump');
    jump.value = '';
    jump.max = String(pages);
}

function goToPage(p) {
    if (!Number.isInteger(p)) return;
    const pages = Math.max(1, Math.ceil(total / pageSize));
    const target = Math.min(Math.max(1, p), pages);
    if (target === pageIndex) return;
    pageIndex = target;
    loadList();
    window.scrollTo({top: 0, behavior: 'smooth'});
}

function goNext() {
    goToPage(pageIndex + 1);
}

function goPrev() {
    goToPage(pageIndex - 1);
}

function search() {
    pageIndex = 1;
    loadList();
}

/* 回到第一页重新加载（批量生成后新记录 ID 更大，只在首页可见） */
function reloadFirstPage() {
    pageIndex = 1;
    loadList();
}

/* ===== 详情抽屉 ===== */
let currentId = null;
let currentToken = '';
let tokenVisible = false;
const useTokenBtn = $('#btnUseToken');

async function openDetail(id) {
    currentId = id;
    useTokenBtn.disabled = true;
    $('#drawerMask').classList.add('show');
    $('#drawer').classList.add('show');
    await loadDetail();
}

/* 先取基础信息拿到小程序 Token，再用 Token 并发拉套餐与签到；任一区块失败不影响其他区块 */
async function loadDetail() {
    if (currentId === null) return;
    const id = currentId;
    resetBase();
    $('#dPkgCount').textContent = '—';
    $('#dSignCount').textContent = '—';
    setPkgSkeleton();
    setSignSkeleton();
    useTokenBtn.disabled = true;
    await loadBase(id);
    if (id !== currentId) return;
    if (!currentToken) {
        setPkgPlaceholder('无法加载：缺少小程序 Token', true);
        setSignPlaceholder('无法加载：缺少小程序 Token', true);
        return;
    }
    const token = currentToken;
    await Promise.allSettled([loadPackages(id, token), loadSigns(id, token)]);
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
        toast('基础信息加载失败：' + e.message, false);
    }
}

async function loadPackages(id, token) {
    try {
        const list = await api('token/record/packages', {query: {token}});
        if (id !== currentId) return;
        const rows = Array.isArray(list) ? list : [];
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
        const list = await api('token/record/signs', {query: {token}});
        if (id !== currentId) return;
        const rows = Array.isArray(list) ? list : [];
        $('#dSignCount').textContent = String(rows.length);
        renderSigns(rows);
    } catch (e) {
        if (id !== currentId) return;
        $('#dSignCount').textContent = '—';
        setSignPlaceholder('加载失败：' + e.message, true);
    }
}

function resetBase() {
    currentToken = '';
    tokenVisible = false;
    $('#dUserId').textContent = '—';
    $('#dUserName').textContent = '—';
    $('#dNickname').textContent = '—';
    $('#dMobile').textContent = '—';
    $('#dCreateTime').textContent = '—';
    $('#dUpdateTime').textContent = '—';
    renderToken();
    $('#dToken').textContent = '加载中…';
}

function renderBase(data) {
    currentToken = data.token || '';
    tokenVisible = false;
    $('#dUserId').textContent = dash(data.userId);
    $('#dUserName').textContent = dash(data.userName);
    $('#dNickname').textContent = dash(data.nickname);
    $('#dMobile').textContent = dash(data.mobile);
    $('#dCreateTime').textContent = fmtTime(data.createTime);
    $('#dUpdateTime').textContent = fmtTime(data.updateTime);
    renderToken();
}

function fmtYuan(v) {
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
    if (!currentToken) {
        box.textContent = '—';
        box.classList.remove('revealed');
        btn.disabled = true;
        btn.textContent = '显示';
        return;
    }
    btn.disabled = false;
    btn.textContent = tokenVisible ? '隐藏' : '显示';
    box.textContent = tokenVisible ? currentToken : '••••••••••••••••••••••••';
    box.classList.toggle('revealed', tokenVisible);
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

/* ===== 设为 bindMobile 接口返回的 Token，并同步当前用户绑定的 Token ===== */
async function applyBindMobileToken(id) {
    if (!(await studyConfirm('设置后小程序调用 bindMobile 接口将返回这条 Token，同时更新当前用户绑定的 Token，确认继续？', {
        title: '设为绑定 Token',
        okText: '确认设置'
    }))) return;
    try {
        await api('token/record/' + id + '/use-bind-mobile', {method: 'POST'});
        toast('已设为 bindMobile Token，当前用户绑定 Token 已同步');
    } catch (e) {
        toast(e.message || '操作失败', false);
    }
}

/* ===== 批量生成 ===== */
function openBatch() {
    $('#startUserId').value = '';
    $('#endUserId').value = '';
    $('#batchMask').classList.add('show');
    setTimeout(() => $('#startUserId').focus(), 60);
}

function closeBatch() {
    $('#batchMask').classList.remove('show');
}

async function submitBatch() {
    const startUserId = Number($('#startUserId').value);
    const endUserId = Number($('#endUserId').value);
    if (!Number.isInteger(startUserId) || startUserId < 1) return toast('请填写正确的起始用户 ID', false);
    if (!Number.isInteger(endUserId) || endUserId < 1) return toast('请填写正确的结束用户 ID', false);
    if (endUserId < startUserId) return toast('结束用户 ID 不能小于起始用户 ID', false);

    const count = endUserId - startUserId + 1;
    if (count > 200 && !(await studyConfirm(`本次将为 ${count} 个用户生成 Token，任务在后台执行，确认继续？`, {
        title: '批量生成确认',
        okText: '继续生成'
    }))) return;

    const btn = $('#btnBatchSubmit');
    if (btn.disabled) return;
    btn.disabled = true;
    const label = btn.textContent;
    btn.textContent = '提交中…';
    try {
        await api('token/record/batch', {method: 'POST', body: {startUserId, endUserId}});
        toast('任务已提交，正在后台生成');
        closeBatch();
        setTimeout(reloadFirstPage, 1500);
    } catch (e) {
        toast('提交失败：' + e.message, false);
    } finally {
        btn.disabled = false;
        btn.textContent = label;
    }
}

/* ===== 主动同步新增用户 ===== */
async function syncNewUsers() {
    if (!(await studyConfirm('将从库中最大用户 ID 开始向上探测，为上游新增用户补充凭证。任务在后台异步执行，确认继续？', {
        title: '同步新用户',
        okText: '开始同步'
    }))) return;

    const btn = $('#btnSync');
    if (btn.disabled) return;
    btn.disabled = true;
    const label = btn.innerHTML;
    /* 锁住当前宽度，避免文案切换时按钮收窄导致旁边的批量生成按钮位移 */
    btn.style.minWidth = btn.offsetWidth + 'px';
    btn.textContent = '同步中…';
    try {
        await api('token/record/sync', {method: 'POST'});
        toast('同步任务已提交，正在后台执行');
        setTimeout(reloadFirstPage, 1500);
    } catch (e) {
        toast('同步失败：' + e.message, false);
    } finally {
        btn.disabled = false;
        btn.innerHTML = label;
        btn.style.minWidth = '';
    }
}

/* ===== 事件绑定 ===== */
$('#btnSearch').addEventListener('click', search);
$('#fUserId').addEventListener('keydown', e => {
    if (e.key === 'Enter') search();
});
$('#fUserName').addEventListener('keydown', e => {
    if (e.key === 'Enter') search();
});
$('#fNickname').addEventListener('keydown', e => {
    if (e.key === 'Enter') search();
});
$('#fMobile').addEventListener('keydown', e => {
    if (e.key === 'Enter') search();
});
$('#btnReset').addEventListener('click', clearAllFilters);
$('#activeFilters').addEventListener('click', e => {
    const chip = e.target.closest('[data-chip]');
    if (chip) clearFilter(chip.dataset.chip);
});
$('#btnRefresh').addEventListener('click', loadList);
$('#pageSize').addEventListener('change', () => {
    pageSize = Number($('#pageSize').value) || DEFAULT_PAGE_SIZE;
    reloadFirstPage();
});
$('#btnPrev').addEventListener('click', goPrev);
$('#btnNext').addEventListener('click', goNext);
$('#pageNums').addEventListener('click', e => {
    const btn = e.target.closest('[data-page]');
    if (btn) goToPage(Number(btn.dataset.page));
});
$('#pageJump').addEventListener('keydown', e => {
    if (e.key !== 'Enter') return;
    const p = Number(e.target.value);
    if (Number.isInteger(p)) goToPage(p);
});
$('#tbody').addEventListener('click', e => {
    if (e.target.closest('[data-clear-filters]')) {
        clearAllFilters();
        return;
    }
    if (e.target.closest('[data-retry]')) {
        loadList();
        return;
    }
    const useBtn = e.target.closest('button[data-act="use"]');
    if (useBtn) {
        applyBindMobileToken(Number(useBtn.dataset.id));
        return;
    }
    const btn = e.target.closest('button[data-act="detail"]');
    if (btn) openDetail(Number(btn.dataset.id));
});

$('#btnDetailRefresh').addEventListener('click', loadDetail);
useTokenBtn.addEventListener('click', async () => {
    if (currentId === null) return;
    useTokenBtn.disabled = true;
    try {
        await applyBindMobileToken(currentId);
    } finally {
        useTokenBtn.disabled = false;
    }
});
$('#btnCloseDrawer').addEventListener('click', closeDetail);
$('#drawerMask').addEventListener('click', closeDetail);
$('#btnToggleToken').addEventListener('click', () => {
    tokenVisible = !tokenVisible;
    renderToken();
});
$('#btnCopyToken').addEventListener('click', copyToken);

$('#btnSync').addEventListener('click', syncNewUsers);
$('#btnBatch').addEventListener('click', openBatch);
$('#btnBatchCancel').addEventListener('click', closeBatch);
$('#btnBatchSubmit').addEventListener('click', submitBatch);
$('#batchMask').addEventListener('click', e => {
    if (e.target === $('#batchMask')) closeBatch();
});
document.addEventListener('keydown', e => {
    if (e.key !== 'Escape') return;
    if ($('#drawer').classList.contains('show')) {
        closeDetail();
        return;
    }
    if ($('#batchMask').classList.contains('show')) closeBatch();
});

(function initHero() {
    const d = new Date();
    const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    $('#heroDate').textContent = `凭证管理 · ${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${wd}`;
    $('#heroWatermark').textContent = `${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`;
    $('#kPageSize').textContent = pageSize;
})();
loadList();
