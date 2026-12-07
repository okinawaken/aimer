/* 自习室 · 下单记录页面逻辑 */

/* 兼容 LocalDateTime 的 "T" 分隔与后端 yyyy-MM-dd HH:mm:ss 格式 */
function fmtTime(v) {
    if (!v) return '—';
    return String(v).replace('T', ' ').replace(/\.\d+$/, '');
}

const PACKAGE_TYPES = {
    5: '小时',
    6: '包天',
    4: '计次',
    7: '包月',
    '-703': '季卡',
    '-706': '半年卡',
    '-712': '年卡',
    1: '小时（旧版）',
    2: '天（旧版）',
    3: '月（旧版）'
};

/* 套餐类型筛选项：[{id, name}]，取自套餐筛选项接口，与套餐中心一致 */
let TYPE_ITEMS = [];
let TYPE_LABELS = new Map();

function packageTypeText(v) {
    if (v === null || v === undefined || v === '') return '—';
    return TYPE_LABELS.get(String(v)) || PACKAGE_TYPES[String(v)] || ('类型 ' + v);
}

/* 同一展示名称可能对应多个历史编码（如 1 / 5 都叫「小时」），合并为一个筛选项，值用逗号连接多个编码 */
function renderTypeOptions() {
    const groups = StudyPackage.groupTypeOptions(TYPE_ITEMS);
    const current = $('#fPackageType').value;
    $('#fPackageType').innerHTML = '<option value="">全部类型</option>'
        + groups.map(g => '<option value="' + esc(g.value) + '">' + esc(g.label) + '</option>').join('');
    if (current && groups.some(g => g.value === current)) {
        $('#fPackageType').value = current;
    }
}

async function loadTypeOptions() {
    const items = await StudyPackage.fetchTypeOptions();
    TYPE_ITEMS = items;
    TYPE_LABELS = new Map(items.map(t => [t.id, t.name]));
    renderTypeOptions();
    renderFilterChips();
}

function statusText(v) {
    if (v === null || v === undefined || v === '') return '—';
    if (Number(v) === 0) return '成功';
    if (Number(v) === 1) return '失败';
    return String(v);
}

/* 状态只表示成功或失败：成功松青，失败赭红 */
function statusTag(v) {
    if (v === null || v === undefined || v === '') return '<span class="tag pause">—</span>';
    if (Number(v) === 0) return '<span class="tag ok">成功</span>';
    if (Number(v) === 1) return '<span class="tag err">失败</span>';
    return `<span class="tag pause">${esc(statusText(v))}</span>`;
}

function packageCell(row) {
    const typeText = packageTypeText(row.packageType);
    const typeTag = typeText === '—' ? '' : `<span class="tag pause">${esc(typeText)}</span>`;
    return `<span class="td-val pkg-cell">
      <span class="pkg-title">
        <span class="name" title="${esc(dash(row.packageName))}">${esc(dash(row.packageName))}</span>
        ${typeTag}
      </span>
      <span class="pkg-sub">套餐 ID ${esc(dash(row.packageId))}</span>
    </span>`;
}

/* 载入中的骨架行：保持表格高度稳定，并让翻页与筛选有明确反馈 */
function renderSkeleton(tbody) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'true');
    tbody.innerHTML = Array.from({length: 6}, () => `<tr class="skeleton-row">
  <td><span class="sk sk-record-id"></span></td>
  <td><span class="sk sk-id"></span></td>
  <td class="sk-user-cell"><span class="sk sk-user"></span></td>
  <td class="sk-pkg-cell"><span class="sk sk-pkg"></span></td>
  <td><span class="sk sk-num"></span></td>
  <td><span class="sk sk-status"></span></td>
  <td><span class="sk sk-time"></span></td>
  <td><span class="sk sk-ops"></span></td>
</tr>`).join('');
}

/* 空结果：给出下一步动作，而不是一行灰字 */
function renderEmpty(tbody) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'false');
    tbody.innerHTML = `<tr class="is-empty-row"><td class="empty" colspan="8">
  <div class="tbl-empty">
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="10.5" cy="10.5" r="6" fill="none" stroke="currentColor" stroke-width="1.5"/>
      <path d="m15 15 4.2 4.2" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
    </svg>
    <p class="tbl-empty-title">没有匹配的下单记录</p>
    <p class="tbl-empty-desc">试试放宽筛选条件，或清除全部筛选后重新查看。</p>
    <button class="btn sm" type="button" data-clear-filters>清除筛选</button>
  </div>
</td></tr>`;
}

function renderError(tbody, msg) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'false');
    tbody.innerHTML = `<tr class="is-empty-row"><td class="empty" colspan="8">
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
/* 当前页记录，用于概览里的成功/失败/用户统计 */
let currentRows = [];

/* ===== 已选筛选条件 ===== */
function activeFilterChips() {
    const chips = [];
    const add = (key, label) => chips.push({key, label});
    const userId = $('#fUserId').value.trim();
    const userName = $('#fUserName').value.trim();
    const nickname = $('#fNickname').value.trim();
    const mobile = $('#fMobile').value.trim();
    const packageId = $('#fPackageId').value.trim();
    const packageType = $('#fPackageType').value;
    const packageName = $('#fPackageName').value.trim();
    const status = $('#fStatus').value;
    if (userId) add('userId', '下单系统用户 ID · ' + userId);
    if (userName) add('userName', '用户名 · ' + userName);
    if (nickname) add('nickname', '昵称 · ' + nickname);
    if (mobile) add('mobile', '手机号 · ' + mobile);
    if (packageId) add('packageId', '套餐 ID · ' + packageId);
    if (packageType) add('packageType', '套餐类型 · ' + StudyFilter.selectedOptionText($('#fPackageType')));
    if (packageName) add('packageName', '套餐名称 · ' + packageName);
    if (status) add('status', '下单状态 · ' + StudyFilter.selectedOptionText($('#fStatus')));
    return chips;
}

function renderFilterChips() {
    StudyFilter.renderChips({
        chips: activeFilterChips(),
        baseline: '展示全部下单记录'
    });
}

/* 点掉一个筛选标签：只清除该项，然后从第一页重新查询 */
function clearFilter(key) {
    const inputMap = {
        userId: '#fUserId',
        userName: '#fUserName',
        nickname: '#fNickname',
        mobile: '#fMobile',
        packageId: '#fPackageId',
        packageType: '#fPackageType',
        packageName: '#fPackageName',
        status: '#fStatus'
    };
    const sel = inputMap[key];
    if (sel) StudyFilter.clearInputs([sel]);
    pageIndex = 1;
    loadList();
}

function clearAllFilters() {
    StudyFilter.clearInputs(['#fUserId', '#fUserName', '#fNickname', '#fMobile', '#fPackageId',
        '#fPackageType', '#fPackageName', '#fStatus']);
    pageIndex = 1;
    loadList();
}

async function loadList() {
    const tbody = $('#tbody');
    renderFilterChips();
    renderSkeleton(tbody);
    try {
        const data = await api('order/confirm-record', {
            query: {
                pageIndex,
                pageSize,
                userId: $('#fUserId').value.trim(),
                userName: $('#fUserName').value.trim(),
                nickname: $('#fNickname').value.trim(),
                mobile: $('#fMobile').value.trim(),
                packageId: $('#fPackageId').value.trim(),
                packageType: $('#fPackageType').value,
                packageName: $('#fPackageName').value.trim(),
                status: $('#fStatus').value
            }
        });
        const rows = (data && data.rows) || [];
        total = (data && data.total) || 0;
        /* 页码超出范围时（筛选后）回到最后一页重新加载 */
        const pages = Math.max(1, Math.ceil(total / pageSize));
        if (pageIndex > pages) {
            pageIndex = pages;
            return loadList();
        }
        renderRows(rows);
        renderPager();
    } catch (e) {
        renderError(tbody, '加载失败：' + e.message);
        currentRows = [];
        $('#totalText').textContent = '共 0 条';
        $('#kTotal').textContent = '0';
        $('#kOk').textContent = '0';
        $('#kFail').textContent = '0';
        $('#kUsers').textContent = '0';
        $('#pageNums').innerHTML = '';
        $('#pageInfo').innerHTML = '第 <b>1</b> / <b>1</b> 页';
        $('#btnPrev').disabled = true;
        $('#btnNext').disabled = true;
    }
}

function renderRows(rows) {
    currentRows = rows;
    const tbody = $('#tbody');
    if (!rows.length) {
        renderEmpty(tbody);
        return;
    }
    tbody.innerHTML = rows.map(r => {
        return `<tr>
  <td class="nw mono" data-label="ID"><span class="td-val">${esc(dash(r.id))}</span></td>
  <td class="nw mono" data-label="下单系统用户 ID"><span class="td-val">${esc(dash(r.userId))}</span></td>
  <td class="user-cell" data-label="用户">${StudyIdentity.userCell(r, {
            detailLabel: '下单记录详情',
            nameOpts: {fallback: u => '用户 #' + u.userId}
        })}</td>
  <td class="package-cell" data-label="套餐">${packageCell(r)}</td>
  <td class="nw num-cell" data-label="数量"><span class="td-val">× ${esc(dash(r.purchaseNum))}</span></td>
  <td class="nw" data-label="状态"><span class="td-val">${statusTag(r.status)}</span></td>
  <td class="nw time-cell" data-label="下单时间"><span class="td-val">${esc(fmtTime(r.createTime))}</span></td>
  <td class="nw actions-cell" data-label="操作"><span class="td-val">
    <div class="row-actions">
      <button class="btn sm primary" data-act="detail" data-id="${esc(r.id)}" type="button">查看详情</button>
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

function renderPager() {
    const pageState = StudyPager.render({total, pageSize, pageIndex});
    pageIndex = pageState.pageIndex;
    const ok = currentRows.filter(r => Number(r.status) === 0).length;
    const fail = currentRows.filter(r => Number(r.status) === 1).length;
    const users = new Set(currentRows
        .map(r => (r.userId === null || r.userId === undefined) ? '' : String(r.userId))
        .filter(Boolean)).size;
    $('#kTotal').textContent = total;
    $('#kOk').textContent = ok;
    $('#kFail').textContent = fail;
    $('#kUsers').textContent = users;
    $('#totalText').textContent = `共 ${total} 条`;
}

function goToPage(p) {
    const target = StudyPager.clamp(p, total, pageSize);
    if (target === null || target === pageIndex) return;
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

/* ===== 详情抽屉 ===== */
let currentId = null;
let currentDetail = null;
let detailTrigger = null;

async function openDetail(id, trigger) {
    currentId = id;
    detailTrigger = trigger || null;
    $('#drawer').inert = false;
    $('#drawerMask').classList.add('show');
    $('#drawer').classList.add('show');
    setTimeout(() => $('#btnCloseDrawer').focus(), 60);
    await loadDetail();
}

async function loadDetail() {
    if (currentId === null) return;
    const id = currentId;
    resetDetail();
    try {
        const data = await api('order/confirm-record/' + id);
        if (id !== currentId) return;
        if (!data) throw new Error('记录不存在');
        renderDetail(data);
    } catch (e) {
        if (id !== currentId) return;
        $('#dStatus').innerHTML = '<span class="tag err">加载失败</span>';
        $('#dRequestJson').textContent = '—';
        $('#dResponseJson').textContent = '—';
        toast('详情加载失败：' + e.message, false);
    }
}

function resetDetail() {
    currentDetail = null;
    ['#dId', '#dUserId', '#dUserName', '#dNickname', '#dMobile', '#dPackageId', '#dPackageType',
        '#dPackageName', '#dPurchaseNum', '#dCreateTime', '#dUpdateTime'].forEach(sel => {
        $(sel).textContent = '—';
    });
    $('#dStatus').textContent = '—';
    $('#dErrorBlock').hidden = true;
    $('#dErrorMessage').textContent = '—';
    $('#dRequestJson').textContent = '加载中…';
    $('#dResponseJson').textContent = '加载中…';
    $('#btnCopyRequest').disabled = true;
    $('#btnCopyResponse').disabled = true;
}

function renderDetail(data) {
    currentDetail = data;
    $('#dId').textContent = dash(data.id);
    $('#dUserId').textContent = dash(data.userId);
    $('#dUserName').textContent = dash(data.userName);
    $('#dNickname').textContent = dash(data.nickname);
    $('#dMobile').textContent = dash(data.mobile);
    $('#dPackageId').textContent = dash(data.packageId);
    $('#dPackageType').textContent = packageTypeText(data.packageType);
    $('#dPackageName').textContent = dash(data.packageName);
    $('#dPurchaseNum').textContent = dash(data.purchaseNum);
    $('#dStatus').innerHTML = statusTag(data.status);
    $('#dCreateTime').textContent = fmtTime(data.createTime);
    $('#dUpdateTime').textContent = fmtTime(data.updateTime);

    const errorText = data.errorMessage ? String(data.errorMessage).trim() : '';
    $('#dErrorBlock').hidden = !errorText;
    $('#dErrorMessage').textContent = errorText || '—';

    const requestJson = prettyJson(data.requestJson);
    const responseJson = prettyJson(data.responseJson);
    $('#dRequestJson').textContent = requestJson || '—';
    $('#dResponseJson').textContent = responseJson || '—';
    $('#btnCopyRequest').disabled = !requestJson;
    $('#btnCopyResponse').disabled = !responseJson;
}

/* JSON 字段优先解析后缩进，解析失败时原样展示 */
function prettyJson(raw) {
    if (!raw) return '';
    try {
        return JSON.stringify(JSON.parse(raw), null, 2);
    } catch (e) {
        return String(raw);
    }
}

async function copyText(text, okMsg) {
    if (!text) return;
    try {
        if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(text);
        } else {
            const ta = document.createElement('textarea');
            ta.value = text;
            ta.style.position = 'fixed';
            ta.style.opacity = '0';
            document.body.appendChild(ta);
            ta.select();
            document.execCommand('copy');
            ta.remove();
        }
        toast(okMsg);
    } catch (e) {
        toast('复制失败，请手动选择内容后复制', false);
    }
}

function closeDetail() {
    $('#drawerMask').classList.remove('show');
    $('#drawer').classList.remove('show');
    $('#drawer').inert = true;
    if (detailTrigger && document.contains(detailTrigger)) detailTrigger.focus();
}

/* ===== 事件绑定 ===== */
$('#btnSearch').addEventListener('click', search);
['#fUserId', '#fUserName', '#fNickname', '#fMobile', '#fPackageId', '#fPackageName'].forEach(sel => {
    $(sel).addEventListener('keydown', e => {
        if (e.key === 'Enter') search();
    });
});
$('#fPackageType').addEventListener('change', search);
$('#fStatus').addEventListener('change', search);
$('#btnReset').addEventListener('click', clearAllFilters);
$('#activeFilters').addEventListener('click', e => {
    const chip = e.target.closest('[data-chip]');
    if (chip) clearFilter(chip.dataset.chip);
});
$('#btnRefresh').addEventListener('click', loadList);
$('#btnRefreshHero').addEventListener('click', loadList);
$('#pageSize').addEventListener('change', () => {
    pageSize = Number($('#pageSize').value) || DEFAULT_PAGE_SIZE;
    pageIndex = 1;
    loadList();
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
    const btn = e.target.closest('button[data-act="detail"]');
    if (btn) openDetail(Number(btn.dataset.id), btn);
});

$('#btnDetailRefresh').addEventListener('click', loadDetail);
$('#btnCloseDrawer').addEventListener('click', closeDetail);
$('#drawerMask').addEventListener('click', closeDetail);
$('#btnCopyRequest').addEventListener('click', () => {
    if (currentDetail) copyText(prettyJson(currentDetail.requestJson), '请求 JSON 已复制');
});
$('#btnCopyResponse').addEventListener('click', () => {
    if (currentDetail) copyText(prettyJson(currentDetail.responseJson), '返回 JSON 已复制');
});
document.addEventListener('keydown', e => {
    if (e.key === 'Escape' && $('#drawer').classList.contains('show')) closeDetail();
});

StudyTokenGuard.ensure(() => {
    (function initHero() {
        const d = new Date();
        const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
        $('#heroDate').textContent = `下单记录 · ${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${wd}`;
        $('#heroWatermark').textContent = `${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`;
    })();
    /* 先取套餐类型筛选项，保证列表里的类型名称与套餐中心一致 */
    loadTypeOptions()
        .catch(e => toast('套餐类型加载失败：' + e.message, false))
        .finally(loadList);
});
