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

/* ===== 列表与分页 ===== */
/* 列表控制器稍后创建，这里先留引用供筛选项加载后重绘 chips */
let list = null;

function renderFilterChips() {
    if (list) list.filters.render();
}

function renderRows(rows) {
    const tbody = $('#tbody');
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

list = StudyList.create({
    pageSize: 50,
    fetch: ({pageIndex, pageSize}) => api('order/confirm-record', {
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
    }),
    skeleton: {
        columns: [
            {sk: 'sk-record-id'},
            {sk: 'sk-id'},
            {tdClass: 'sk-user-cell', sk: 'sk-user'},
            {tdClass: 'sk-pkg-cell', sk: 'sk-pkg'},
            {sk: 'sk-num'},
            {sk: 'sk-status'},
            {sk: 'sk-time'},
            {sk: 'sk-ops'}
        ]
    },
    empty: {
        colspan: 8,
        title: '没有匹配的下单记录',
        desc: '试试放宽筛选条件，或清除全部筛选后重新查看。',
        icon: 'search'
    },
    renderRows: renderRows,
    onPager: ({rows, total}) => {
        const ok = rows.filter(r => Number(r.status) === 0).length;
        const fail = rows.filter(r => Number(r.status) === 1).length;
        const users = new Set(rows
            .map(r => (r.userId === null || r.userId === undefined) ? '' : String(r.userId))
            .filter(Boolean)).size;
        $('#kTotal').textContent = total;
        $('#kOk').textContent = ok;
        $('#kFail').textContent = fail;
        $('#kUsers').textContent = users;
        $('#totalText').textContent = `共 ${total} 条`;
    },
    filters: {
        baseline: '展示全部下单记录',
        fields: [
            {key: 'userId', selector: '#fUserId', label: '下单系统用户 ID'},
            {key: 'userName', selector: '#fUserName', label: '用户名'},
            {key: 'nickname', selector: '#fNickname', label: '昵称'},
            {key: 'mobile', selector: '#fMobile', label: '手机号'},
            {key: 'packageId', selector: '#fPackageId', label: '套餐 ID'},
            {
                key: 'packageType',
                selector: '#fPackageType',
                label: '套餐类型',
                text: () => StudyFilter.selectedOptionText($('#fPackageType'))
            },
            {key: 'packageName', selector: '#fPackageName', label: '套餐名称'},
            {
                key: 'status',
                selector: '#fStatus',
                label: '下单状态',
                text: () => StudyFilter.selectedOptionText($('#fStatus'))
            }
        ]
    }
});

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
$('#btnSearch').addEventListener('click', () => list.search());
['#fUserId', '#fUserName', '#fNickname', '#fMobile', '#fPackageId', '#fPackageName'].forEach(sel => {
    $(sel).addEventListener('keydown', e => {
        if (e.key === 'Enter') list.search();
    });
});
$('#fPackageType').addEventListener('change', () => list.search());
$('#fStatus').addEventListener('change', () => list.search());
$('#btnReset').addEventListener('click', () => list.filters.clearAll());
$('#activeFilters').addEventListener('click', e => {
    const chip = e.target.closest('[data-chip]');
    if (chip) list.filters.clear(chip.dataset.chip);
});
$('#btnRefresh').addEventListener('click', () => list.load());
$('#btnRefreshHero').addEventListener('click', () => list.load());
StudyPager.bind(list);
StudyList.bindTable(list, {
    onClick: e => {
        const btn = e.target.closest('button[data-act="detail"]');
        if (btn) openDetail(Number(btn.dataset.id), btn);
    }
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
        .finally(() => list.load());
});
