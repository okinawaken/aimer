/* 自习室 · 自动预约页面逻辑 */

const WEEK_NAMES = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];

function weekText(arr) {
    return (arr || []).map(d => WEEK_NAMES[d - 1] || d).join('、') || '—';
}

/* ===== 页面逻辑 ===== */
let venueList = [];
let seatOptions = [];

/* 任务列表分页状态 */
const DEFAULT_PAGE_SIZE = 10;

let pageIndex = 1;
/* 显式重置，避免浏览器恢复上次选择的每页条数 */
$('#pageSize').value = String(DEFAULT_PAGE_SIZE);
let pageSize = DEFAULT_PAGE_SIZE;
let total = 0;
let rows = [];

function initWeeks() {
    $('#weeks').innerHTML = WEEK_NAMES.map((n, i) =>
        `<label><input type="checkbox" value="${i + 1}">${n}</label>`).join('');
}

async function loadVenues() {
    try {
        const data = await api('venue/reserve/select');
        venueList = (data && data.venueList) || [];
        const opts = venueList.map(v => `<option value="${v.id}">${esc(v.venueName)}</option>`).join('');
        $('#fVenue').insertAdjacentHTML('beforeend', opts);
        $('#venueId').insertAdjacentHTML('beforeend', opts);
    } catch (e) {
        toast('门店加载失败：' + e.message, false);
    }
}

/* 门店座位信息：一行一个座位，含区域信息，用于联动的区域 / 座位下拉 */
async function loadSeatOptions(venueId) {
    seatOptions = [];
    if (!venueId) {
        renderAreaOptions(0);
        renderSeatOptions(0);
        return;
    }
    try {
        const list = await api('reserve/seat/options', {query: {venueId}});
        seatOptions = Array.isArray(list) ? list : [];
    } catch (e) {
        toast('座位信息加载失败：' + e.message, false);
    }
    renderAreaOptions(0);
    renderSeatOptions(0);
}

function renderAreaOptions(selectedAreaId) {
    const areaMap = new Map();
    seatOptions.forEach(o => {
        if (o.areaId && !areaMap.has(o.areaId)) areaMap.set(o.areaId, o.areaName);
    });
    const opts = ['<option value="0">不限</option>']
        .concat(Array.from(areaMap, ([id, name]) => `<option value="${id}">${esc(name)}</option>`));
    $('#areaId').innerHTML = opts.join('');
    const has = areaMap.has(Number(selectedAreaId));
    $('#areaId').value = has ? String(selectedAreaId) : '0';
}

function renderSeatOptions(selectedSeatId) {
    const areaId = Number($('#areaId').value) || 0;
    const list = areaId ? seatOptions.filter(o => Number(o.areaId) === areaId) : seatOptions;
    const opts = ['<option value="0">不限</option>'].concat(list.map(o =>
        `<option value="${esc(o.seatId)}" data-number="${esc(o.seatNumber)}">${esc(o.seatNumber)}</option>`));
    $('#seatId').innerHTML = opts.join('');
    const has = list.some(o => String(o.seatId) === String(selectedSeatId));
    $('#seatId').value = has ? String(selectedSeatId) : '0';
}

async function loadTasks() {
    const tbody = $('#tbody');
    tbody.innerHTML = '<tr><td class="empty" colspan="9">加载中…</td></tr>';
    try {
        const data = await api('auto-reserve/task', {
            query: {
                pageIndex,
                pageSize,
                venueId: $('#fVenue').value,
                enableStatus: $('#fStatus').value
            }
        });
        rows = (data && data.rows) || [];
        total = (data && data.total) || 0;
        /* 筛选或删除后当前页超出范围时回到最后一页重新加载 */
        const pages = Math.max(1, Math.ceil(total / pageSize));
        if (pageIndex > pages) {
            pageIndex = pages;
            return loadTasks();
        }
        renderTasks();
    } catch (e) {
        rows = [];
        total = 0;
        tbody.innerHTML = `<tr><td class="empty" colspan="9">加载失败：${esc(e.message)}</td></tr>`;
    }
    renderPager();
}

function renderTasks() {
    const tbody = $('#tbody');
    /* 列表重绘后行勾选全部丢失，同步复位全选框，避免出现“全选已勾但实际未选中”的假状态 */
    $('#checkAll').checked = false;
    $('#taskCount').textContent = total ? `${total} 个` : '';
    if (!rows.length) {
        tbody.innerHTML = '<tr><td class="empty" colspan="9">暂无任务</td></tr>';
        syncBatchBtn();
        return;
    }
    tbody.innerHTML = rows.map(t => {
        const status = t.enableStatus === 1
            ? `<span class="tag ok">启用</span>`
            : `<span class="tag pause" title="${esc(t.pauseReason || '')}">暂停</span>`;
        const seatParts = [];
        if (t.areaName) seatParts.push(`<span class="muted">${esc(t.areaName)}</span>`);
        if (t.seatNumber) seatParts.push(`<span class="seat-no">${esc(t.seatNumber)}</span>`);
        const seat = seatParts.length ? seatParts.join(' / ') : '—';
        const time = `${dash(t.reserveStartTime)} - ${dash(t.reserveEndTime)}`;
        return `<tr>
  <td data-label="选择"><span class="td-val"><label class="check-hit"><input type="checkbox" class="rowCheck" value="${t.id}" aria-label="选择 ${esc(t.venueName)} 的任务"></label></span></td>
  <td data-label="门店"><span class="td-val">${esc(t.venueName)}</span></td>
  <td data-label="区域 / 座位"><span class="td-val">${seat}</span></td>
  <td data-label="时段"><span class="td-val">${esc(time)}</span></td>
  <td data-label="星期"><span class="td-val">${esc(weekText(t.weekDays))}</span></td>
  <td data-label="状态"><span class="td-val">${status}</span></td>
  <td data-label="最近可约日"><span class="td-val">${esc(dash(t.lastMaxReserveDate))}</span></td>
  <td data-label="创建时间"><span class="td-val">${esc(dash(String(t.createTime || '').replace('T', ' ')))}</span></td>
  <td data-label="操作"><span class="td-val">
    <div class="row-actions">
      <button class="btn sm" data-act="edit" data-id="${t.id}" type="button">编辑</button>
      <button class="btn sm" data-act="${t.enableStatus === 1 ? 'pause' : 'resume'}" data-id="${t.id}" type="button">${t.enableStatus === 1 ? '暂停' : '恢复'}</button>
      <button class="btn sm" data-act="execute" data-id="${t.id}" type="button" title="立即执行一次">执行</button>
      <button class="btn sm" data-act="records" data-id="${t.id}" type="button">记录</button>
      <button class="btn sm danger" data-act="del" data-id="${t.id}" type="button">删除</button>
    </div>
  </span></td>
</tr>`;
    }).join('');
    syncBatchBtn();
}

/* ---- 任务列表分页 ---- */

/* 页码序列：总页数少时全展示，多时保留首尾并在当前页附近展开 */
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
    if (pageIndex > pages) pageIndex = pages;
    if (pageIndex < 1) pageIndex = 1;
    $('#kTotal').textContent = total;
    $('#kPages').textContent = pages;
    $('#kPage').textContent = pageIndex;
    $('#kPageSize').textContent = pageSize;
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
    loadTasks();
}

/* 筛选条件变化后回到第一页 */
function searchTasks() {
    pageIndex = 1;
    loadTasks();
}

function selectedIds() {
    return Array.from(document.querySelectorAll('.rowCheck:checked')).map(c => Number(c.value));
}

function syncBatchBtn() {
    $('#btnBatchDel').disabled = selectedIds().length === 0;
}

/* ---- 弹窗 ---- */
async function openModal(task) {
    $('#modalTitle').textContent = task ? '编辑任务' : '新建任务';
    $('#taskId').value = task ? task.id : '';
    $('#venueId').value = task ? task.venueId : '';
    $('#reserveStartTime').value = task && task.reserveStartTime ? String(task.reserveStartTime).slice(0, 5) : '08:00';
    $('#reserveEndTime').value = task && task.reserveEndTime ? String(task.reserveEndTime).slice(0, 5) : '22:00';
    const set = new Set(task && task.weekDays ? task.weekDays : [1, 2, 3, 4, 5, 6, 7]);
    document.querySelectorAll('#weeks input').forEach(cb => cb.checked = set.has(Number(cb.value)));
    $('#mask').classList.add('show');

    await loadSeatOptions(task ? task.venueId : null);
    if (task) {
        renderAreaOptions(task.areaId || 0);
        renderSeatOptions(task.seatId || 0);
    }
}

function closeModal() {
    $('#mask').classList.remove('show');
}

async function submitTask() {
    const id = $('#taskId').value;
    const weekDays = Array.from(document.querySelectorAll('#weeks input:checked')).map(c => Number(c.value));
    const areaId = $('#areaId').value ? Number($('#areaId').value) : 0;
    const seatId = $('#seatId').value ? Number($('#seatId').value) : 0;
    const seatOption = seatId ? $('#seatId').selectedOptions[0] : null;
    const payload = {
        venueId: $('#venueId').value ? Number($('#venueId').value) : null,
        areaId,
        areaName: areaId ? (($('#areaId').selectedOptions[0] || {}).text || '') : '',
        seatId,
        seatNumber: seatOption ? (seatOption.dataset.number || '') : null,
        reserveStartTime: $('#reserveStartTime').value,
        reserveEndTime: $('#reserveEndTime').value,
        weekDays
    };
    if (!payload.venueId) return toast('请选择门店', false);
    if (!payload.reserveStartTime || !payload.reserveEndTime) return toast('请选择开始与结束时间', false);
    if (!weekDays.length) return toast('请至少选择一个星期', false);
    const btn = $('#btnSubmit');
    if (btn.disabled) return;
    btn.disabled = true;
    const label = btn.textContent;
    btn.textContent = '保存中…';
    try {
        if (id) await api('auto-reserve/task/' + id, {method: 'PUT', body: payload});
        else await api('auto-reserve/task', {method: 'POST', body: payload});
        toast('保存成功');
        closeModal();
        loadTasks();
    } catch (e) {
        toast('保存失败：' + e.message, false);
    } finally {
        btn.disabled = false;
        btn.textContent = label;
    }
}

/* ---- 行操作 ---- */
async function onRowAction(act, id) {
    try {
        if (act === 'edit') {
            const t = await api('auto-reserve/task/' + id);
            openModal(t);
        } else if (act === 'pause' || act === 'resume') {
            await api(`auto-reserve/task/${id}/${act}`, {method: 'POST'});
            toast(act === 'pause' ? '已暂停' : '已恢复');
            loadTasks();
        } else if (act === 'execute') {
            if (!(await studyConfirm('确认立即执行一次该任务？', {title: '立即执行', okText: '执行'}))) return;
            await api(`auto-reserve/task/${id}/execute`, {method: 'POST'});
            toast('已触发执行');
            setTimeout(loadTasks, 800);
        } else if (act === 'records') {
            openDrawer(id);
        } else if (act === 'del') {
            if (!(await studyConfirm('确认删除该任务？执行记录将一并删除。', {
                title: '删除任务',
                okText: '删除',
                danger: true
            }))) return;
            await api('auto-reserve/task', {method: 'DELETE', body: [Number(id)]});
            toast('已删除');
            loadTasks();
        }
    } catch (e) {
        toast(e.message, false);
    }
}

/* ---- 执行记录（分页） ---- */
let currentTaskId = null;
let recPageIndex = 1;
let recPageSize = 10;
let recTotal = 0;
let recRows = [];

async function openDrawer(taskId) {
    currentTaskId = taskId;
    recPageIndex = 1;
    recTotal = 0;
    recRows = [];
    $('#recStatus').value = '';
    $('#recDate').value = '';
    $('#drawerMask').classList.add('show');
    $('#drawer').classList.add('show');
    await loadRecords();
}

function closeDrawer() {
    $('#drawerMask').classList.remove('show');
    $('#drawer').classList.remove('show');
}

async function loadRecords() {
    const tbody = $('#recBody');
    tbody.innerHTML = '<tr><td class="empty" colspan="7">加载中…</td></tr>';
    try {
        const data = await api('auto-reserve/task/record', {
            query: {
                pageIndex: recPageIndex,
                pageSize: recPageSize,
                taskId: currentTaskId,
                status: $('#recStatus').value,
                targetDate: $('#recDate').value
            }
        });
        recRows = (data && data.rows) || [];
        recTotal = (data && data.total) || 0;
        /* 筛选后当前页超出范围时回到最后一页重新加载 */
        const pages = Math.max(1, Math.ceil(recTotal / recPageSize));
        if (recPageIndex > pages) {
            recPageIndex = pages;
            return loadRecords();
        }
        renderRecords();
    } catch (e) {
        recRows = [];
        recTotal = 0;
        tbody.innerHTML = `<tr><td class="empty" colspan="7">加载失败：${esc(e.message)}</td></tr>`;
    }
    renderRecPager();
}

function renderRecords() {
    const tbody = $('#recBody');
    if (!recRows.length) {
        tbody.innerHTML = '<tr><td class="empty" colspan="7">暂无记录</td></tr>';
        return;
    }
    tbody.innerHTML = recRows.map(r => {
        const st = r.status === 1 ? '<span class="tag ok">成功</span>'
            : r.status === 2 ? '<span class="tag err">失败</span>' : '<span class="tag warn">跳过</span>';
        return `<tr>
    <td>${r.triggerType === 1 ? '手动' : '定时'}</td>
    <td>${esc(dash(r.targetDate))}</td>
    <td>${st}</td>
    <td>${esc(dash(r.seatNumber))}</td>
    <td>${esc(dash(r.timeRange))}</td>
    <td><div class="ellipsis" title="${esc(r.failMsg || '')}">${esc(dash(r.failMsg))}</div></td>
    <td>${esc(dash(String(r.createTime || '').replace('T', ' ')))}</td>
  </tr>`;
    }).join('');
}

function renderRecPager() {
    const pages = Math.max(1, Math.ceil(recTotal / recPageSize));
    if (recPageIndex > pages) recPageIndex = pages;
    if (recPageIndex < 1) recPageIndex = 1;
    $('#recTotalText').textContent = `共 ${recTotal} 条`;
    $('#recPageInfo').innerHTML = `第 <b>${recPageIndex}</b> / <b>${pages}</b> 页`;
    $('#recBtnPrev').disabled = recPageIndex <= 1;
    $('#recBtnNext').disabled = recPageIndex >= pages;
    $('#recPageNums').innerHTML = pageItems(recPageIndex, pages).map(p => {
        if (p === '…') return '<span class="page-ellipsis" aria-hidden="true">…</span>';
        const current = p === recPageIndex;
        return `<button type="button" class="page-btn page-num${current ? ' is-current' : ''}"`
            + ` data-page="${p}" aria-label="第 ${p} 页"${current ? ' aria-current="page"' : ''}>${p}</button>`;
    }).join('');
    const jump = $('#recPageJump');
    jump.value = '';
    jump.max = String(pages);
}

function goToRecPage(p) {
    if (!Number.isInteger(p)) return;
    const pages = Math.max(1, Math.ceil(recTotal / recPageSize));
    const target = Math.min(Math.max(1, p), pages);
    if (target === recPageIndex) return;
    recPageIndex = target;
    loadRecords();
}

function searchRecords() {
    recPageIndex = 1;
    loadRecords();
}

/* ===== 事件绑定 ===== */
(function initHero() {
    const d = new Date();
    const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    $('#heroDate').textContent = `自动预约 · ${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${wd}`;
    $('#heroWatermark').textContent = `${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`;
})();
initWeeks();
$('#btnRefresh').addEventListener('click', loadTasks);
$('#fVenue').addEventListener('change', searchTasks);
$('#fStatus').addEventListener('change', searchTasks);
$('#pageSize').addEventListener('change', () => {
    pageSize = Number($('#pageSize').value) || DEFAULT_PAGE_SIZE;
    pageIndex = 1;
    loadTasks();
});
$('#btnPrev').addEventListener('click', () => goToPage(pageIndex - 1));
$('#btnNext').addEventListener('click', () => goToPage(pageIndex + 1));
$('#pageNums').addEventListener('click', e => {
    const btn = e.target.closest('button[data-page]');
    if (btn) goToPage(Number(btn.dataset.page));
});
$('#pageJump').addEventListener('keydown', e => {
    if (e.key !== 'Enter') return;
    const p = Number($('#pageJump').value);
    if (Number.isInteger(p) && p >= 1) goToPage(p);
});
$('#btnNew').addEventListener('click', () => openModal(null));
$('#venueId').addEventListener('change', () => loadSeatOptions($('#venueId').value));
$('#areaId').addEventListener('change', () => renderSeatOptions(0));
$('#btnCancel').addEventListener('click', closeModal);
$('#btnSubmit').addEventListener('click', submitTask);
$('#mask').addEventListener('click', e => {
    if (e.target === $('#mask')) closeModal();
});
$('#checkAll').addEventListener('change', e => {
    document.querySelectorAll('.rowCheck').forEach(c => c.checked = e.target.checked);
    syncBatchBtn();
});
$('#tbody').addEventListener('change', e => {
    if (e.target.classList.contains('rowCheck')) syncBatchBtn();
});
$('#tbody').addEventListener('click', e => {
    const btn = e.target.closest('button[data-act]');
    if (btn) onRowAction(btn.dataset.act, btn.dataset.id);
});
$('#btnBatchDel').addEventListener('click', async () => {
    const ids = selectedIds();
    if (!ids.length) return;
    if (!(await studyConfirm(`确认删除选中的 ${ids.length} 个任务？`, {
        title: '批量删除',
        okText: '删除',
        danger: true
    }))) return;
    try {
        await api('auto-reserve/task', {method: 'DELETE', body: ids});
        toast('已删除');
        $('#checkAll').checked = false;
        loadTasks();
    } catch (e) {
        toast(e.message, false);
    }
});
$('#btnCloseDrawer').addEventListener('click', closeDrawer);
$('#drawerMask').addEventListener('click', closeDrawer);
$('#recStatus').addEventListener('change', searchRecords);
$('#recDate').addEventListener('change', searchRecords);
$('#recPageSize').addEventListener('change', () => {
    recPageSize = Number($('#recPageSize').value) || 10;
    recPageIndex = 1;
    loadRecords();
});
$('#recBtnPrev').addEventListener('click', () => goToRecPage(recPageIndex - 1));
$('#recBtnNext').addEventListener('click', () => goToRecPage(recPageIndex + 1));
$('#recPageNums').addEventListener('click', e => {
    const btn = e.target.closest('button[data-page]');
    if (btn) goToRecPage(Number(btn.dataset.page));
});
$('#recPageJump').addEventListener('keydown', e => {
    if (e.key !== 'Enter') return;
    const p = Number($('#recPageJump').value);
    if (Number.isInteger(p) && p >= 1) goToRecPage(p);
});
document.addEventListener('keydown', e => {
    if (e.key !== 'Escape') return;
    if ($('#drawer').classList.contains('show')) {
        closeDrawer();
        return;
    }
    if ($('#mask').classList.contains('show')) closeModal();
});

StudyTokenGuard.ensure(() => {
    loadVenues().then(loadTasks);
});
