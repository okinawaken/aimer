/* 套餐库页面逻辑：列表、门店与统计均从后端数据库读取，HTML / CSS / JS 分离 */
const DEFAULT_PAGE_SIZE = 50;

const fmt = new Intl.NumberFormat('zh-CN');
const REDUCED_MOTION = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
const countedStats = new WeakSet();

/* 首次载入时让统计数字从 0 滚到目标值；之后直接写值，避免筛选时反复跳动 */
function setCount(el, value) {
    if (!el) return;
    const target = Number(value) || 0;
    const text = fmt.format(target);
    if (REDUCED_MOTION || countedStats.has(el)) {
        el.textContent = text;
        return;
    }
    countedStats.add(el);
    const start = performance.now();
    const duration = 900;
    const step = now => {
        const t = Math.min(1, (now - start) / duration);
        const eased = 1 - Math.pow(1 - t, 3);
        el.textContent = fmt.format(Math.round(target * eased));
        if (t < 1) {
            requestAnimationFrame(step);
        } else {
            el.textContent = text;
        }
    };
    requestAnimationFrame(step);
}


let pageIndex = 1;
/* 显式重置，避免浏览器恢复上次选择的每页条数 */
$('#pageSize').value = String(DEFAULT_PAGE_SIZE);
let pageSize = DEFAULT_PAGE_SIZE;
let total = 0;

let stats = {total: 0};
/* 套餐类型筛选项：[{id, name}]，取自小程序套餐筛选项接口 */
let TYPE_ITEMS = [];
let VENUE_ITEMS = [];
/* 座位区域筛选项：[{areaId, areaName}]，同名区域可能对应多个门店下的区域 ID */
let VENUE_AREA_ITEMS = [];
let rowsById = new Map();

let venueSelected = null;
let venueQuery = '';
let venueMatches = [];
let venueActive = -1;

/* 可用时长筛选项：去重后的可用时长说明，取自后端接口 */
let DURATION_ITEMS = [];
let durationSelected = '';
let durationQuery = '';
let durationMatches = [];
let durationActive = -1;

let detailRow = null;
let detailLive = null;
let detailDbVenues = [];
let detailVenues = [];
let detailVenueId = '';
/* 用户是否手动选过门店：实时列表覆盖数据库列表时，未手动选择就回到列表第一项 */
let detailVenuePicked = false;
let detailRequestId = 0;
let detailOrdering = false;
let detailTrigger = null;


function fmtPrice(v) {
    const n = Number(v);
    if (!Number.isFinite(n)) return '—';
    if (n === 0) return '0 元';
    if (n === 0.01) return '0.01 元';
    return (Math.round(n * 100) / 100) + ' 元';
}

/* 上下架状态：0 上架，1 下架 */
function shelfBadge(status) {
    if (status === null || status === undefined || status === '') return '<span class="muted">—</span>';
    const offShelf = Number(status) === 1;
    return '<span class="tag ' + (offShelf ? 'pause' : 'ok') + '">' + (offShelf ? '下架' : '上架') + '</span>';
}

/* 在售状态：0 在售，1 不在售 */
function onSaleBadge(status) {
    if (status === null || status === undefined || status === '') return '<span class="muted">—</span>';
    const offSale = Number(status) === 1;
    return '<span class="tag ' + (offSale ? 'sale-off' : 'sale') + '">' + (offSale ? '不在售' : '在售') + '</span>';
}

function priceCell(row) {
    const price = Number(row.price);
    const orig = Number(row.originalPrice);
    const origText = (Number.isFinite(orig) && orig > 0 && orig !== price)
        ? '<span class="orig">原价 ' + esc(fmtPrice(orig)) + '</span>'
        : '';
    return '<span class="price-cell"><span class="price-now">' + esc(fmtPrice(price)) + '</span>'
        + origText + '</span>';
}

/* 每小时价格：列头已说明口径，单元格只保留金额；2 位小数，极小值补足 4 位 */
function fmtPriceHour(v) {
    const n = Number(v);
    if (!Number.isFinite(n)) return '';
    const digits = n > 0 && n < 0.01 ? 4 : 2;
    return '¥' + n.toFixed(digits);
}

function priceHourCell(row) {
    if (row.priceHour === null || row.priceHour === undefined || row.priceHour === '') {
        return '<span class="muted">—</span>';
    }
    const text = fmtPriceHour(row.priceHour);
    return text ? '<span class="price-hour-cell">' + esc(text) + '</span>' : '<span class="muted">—</span>';
}

/* 可用时长说明：直接展示上游文案，如“30小时”“1月(请假5天)” */
function durationCell(row) {
    const text = row.consumeUseNumDesc;
    return text ? '<span class="duration-cell">' + esc(text) + '</span>' : '<span class="muted">—</span>';
}


/* 按钮忙碌态：返回还原函数 */
function setBusy(btn, text) {
    if (!btn || btn.dataset.busy === '1') {
        return () => {
        };
    }
    btn.dataset.busy = '1';
    btn.dataset.text = btn.textContent;
    if (text) btn.textContent = text;
    btn.disabled = true;
    return () => {
        btn.dataset.busy = '';
        btn.textContent = btn.dataset.text;
        btn.disabled = false;
    };
}

/* ===== 统计 / 类型 / 门店 ===== */
function renderTypeOptions() {
    /* 同一展示名称可能对应多个历史编码（如 1 / 5 都叫「小时」），合并为一个筛选项，值用逗号连接多个编码 */
    const groupMap = new Map();
    TYPE_ITEMS.forEach(t => {
        const label = t.name || '未知';
        const packageType = Number(t.id) || 0;
        let group = groupMap.get(label);
        if (!group) {
            group = {label, codes: [], firstType: packageType};
            groupMap.set(label, group);
        }
        group.codes.push(String(t.id));
        group.firstType = Math.min(group.firstType, packageType);
    });
    const groups = Array.from(groupMap.values()).sort((a, b) => a.firstType - b.firstType);
    /* 合并同名类型后的展示分组数 */
    setCount($('#statTypes'), groups.length);
    const current = $('#fPackageType').value;
    $('#fPackageType').innerHTML = '<option value="">全部类型</option>'
        + groups.map(g => '<option value="' + esc(g.codes.join(',')) + '">'
            + esc(g.label) + '</option>').join('');
    if (current && groups.some(g => g.codes.join(',') === current)) {
        $('#fPackageType').value = current;
    }
    syncSelectCombo('fPackageType');
}

async function loadStats() {
    const data = await api('package-catalog/stats');
    if (data) stats = data;
    setCount($('#statTotal'), stats.total || 0);
    renderFilterChips();
}

/* 套餐类型筛选项由前端从套餐筛选项接口读取 */
async function loadTypeOptions() {
    const opt = await api('package/v2/opt-list');
    TYPE_ITEMS = ((opt && opt.packageTypeList) || [])
        .filter(t => t && t.id !== null && t.id !== undefined)
        .map(t => ({id: String(t.id), name: t.name || '未知'}));
    renderTypeOptions();
    renderFilterChips();
}

async function loadVenueOptions() {
    const list = await api('package-catalog/venue-options');
    VENUE_ITEMS = (list || [])
        .filter(v => v && v.venueId !== null && v.venueId !== undefined)
        .map(v => ({
            id: String(v.venueId),
            name: v.venueName || ('门店 #' + v.venueId)
        }));
    VENUE_AREA_ITEMS = [];
    (list || []).forEach(v => {
        (v.venueAreaList || []).forEach(area => {
            if (!area || area.areaId === null || area.areaId === undefined) return;
            VENUE_AREA_ITEMS.push({
                venueId: String(v.venueId),
                areaId: area.areaId,
                areaName: area.areaName
            });
        });
    });
    if (venueSelected && !VENUE_ITEMS.some(v => v.id === venueSelected.id)) {
        venueSelected = null;
        $('#fVenueInput').value = '';
    }
    setCount($('#statVenues'), VENUE_ITEMS.length);
    $('#fVenueInput').placeholder = '搜索门店（共 ' + fmt.format(VENUE_ITEMS.length) + ' 家）';
    renderListHint();
    renderVenueAreaOptions();
    renderFilterChips();
}

/* 列表与筛选项共用的筛选条件 */
function currentFilterQuery() {
    return {
        venueId: venueSelected ? venueSelected.id : '',
        venueAreaId: $('#fVenueArea').value,
        packageType: $('#fPackageType').value,
        onSale: $('#fOnSale').value,
        consumeUseNumDesc: durationSelected,
        packageName: $('#fPackageName').value.trim()
    };
}

/* 可用时长筛选项由后端接口从套餐库去重读取；筛选条件与列表查询一致，但不包含时长本身 */
async function loadDurationOptions() {
    const query = currentFilterQuery();
    delete query.consumeUseNumDesc;
    const list = await api('package-catalog/duration-options', {query});
    DURATION_ITEMS = Array.from(new Set((list || [])
        .filter(v => v !== null && v !== undefined)
        .map(v => String(v).trim())
        .filter(Boolean)));
    if (durationSelected && !DURATION_ITEMS.includes(durationSelected)) {
        durationSelected = '';
        $('#fDurationInput').value = '';
    }
    $('#fDurationInput').placeholder = '搜索可用时长';
    if (!$('#fDurationMenu').hidden) renderDurationMenu();
    renderFilterChips();
}

/* 座位区域筛选项：同名区域合并为一个选项，值用逗号连接多个门店下的区域 ID */
function renderVenueAreaOptions() {
    const groupMap = new Map();
    const items = venueSelected
        ? VENUE_AREA_ITEMS.filter(item => item.venueId === venueSelected.id)
        : VENUE_AREA_ITEMS;
    items.forEach(item => {
        const label = String(item.areaName || '').trim();
        const areaId = item.areaId;
        if (!label || areaId === null || areaId === undefined) return;
        let group = groupMap.get(label);
        if (!group) {
            group = {label, ids: []};
            groupMap.set(label, group);
        }
        group.ids.push(String(areaId));
    });
    const groups = Array.from(groupMap.values()).sort((a, b) => a.label.localeCompare(b.label, 'zh-CN'));
    groups.forEach(group => group.ids.sort((a, b) => Number(a) - Number(b)));
    const current = $('#fVenueArea').value;
    $('#fVenueArea').innerHTML = '<option value="">全部区域</option>'
        + groups.map(group => '<option value="' + esc(group.ids.join(',')) + '">'
            + esc(group.label) + '</option>').join('');
    if (current && groups.some(group => group.ids.join(',') === current)) {
        $('#fVenueArea').value = current;
    }
    syncSelectCombo('fVenueArea');
}

/* 列表操作区的快捷下单门店提示 */
function renderListHint() {
    const hint = $('#listHint');
    if (!hint) return;
    if (venueSelected) {
        hint.innerHTML = '<span class="list-venue">'
            + '<svg viewBox="0 0 24 24" aria-hidden="true">'
            + '<path d="M12 21s7-5.6 7-12a7 7 0 1 0-14 0c0 6.4 7 12 7 12Z"/>'
            + '<circle cx="12" cy="9" r="2.4"/>'
            + '</svg>快捷下单门店 <b>' + esc(venueSelected.name) + '</b></span>';
        return;
    }
    hint.textContent = '快捷下单前请先选择门店';
}

/* 载入中的骨架行，保持表格高度稳定，避免加载时整块跳动 */
function renderSkeleton(tbody) {
    const box = tbody || $('#tbody');
    box.classList.remove('is-fresh');
    box.innerHTML = Array.from({length: 6}, () => '<tr class="skeleton-row">'
        + '<td class="col-id" data-label="套餐 ID"><span class="sk sk-id"></span></td>'
        + '<td data-label="套餐名称"><span class="sk sk-name"></span></td>'
        + '<td data-label="售价"><span class="sk sk-price"></span></td>'
        + '<td data-label="可用时长"><span class="sk sk-duration"></span></td>'
        + '<td class="col-price-hour" data-label="每小时价格"><span class="sk sk-price-hour"></span></td>'
        + '<td class="col-type" data-label="套餐类型"><span class="sk sk-type"></span></td>'
        + '<td data-label="上下架"><span class="sk sk-tag"></span></td>'
        + '<td data-label="在售"><span class="sk sk-tag"></span></td>'
        + '<td data-label="门店数"><span class="sk sk-count"></span></td>'
        + '<td data-label="操作"><span class="sk sk-ops"></span></td>'
        + '</tr>').join('');
}

/* ===== 已选筛选条件 ===== */
function selectedOptionText(select) {
    const option = select.options[select.selectedIndex];
    return option ? option.textContent.trim() : '';
}

/* 只列出偏离默认值的筛选 */
function activeFilterChips() {
    const chips = [];
    if (venueSelected) chips.push({key: 'venue', label: '门店 · ' + venueSelected.name});
    if ($('#fVenueArea').value) chips.push({key: 'area', label: '区域 · ' + selectedOptionText($('#fVenueArea'))});
    if ($('#fPackageType').value) chips.push({key: 'type', label: '套餐类型 · ' + selectedOptionText($('#fPackageType'))});
    if ($('#fOnSale').value) chips.push({key: 'onSale', label: '在售 · ' + selectedOptionText($('#fOnSale'))});
    if (durationSelected) chips.push({key: 'duration', label: '可用时长 · ' + durationSelected});
    const packageName = $('#fPackageName').value.trim();
    if (packageName) chips.push({key: 'name', label: '名称 · ' + packageName});
    return chips;
}

function renderFilterChips() {
    const box = $('#activeFilters');
    if (!box) return;
    const chips = activeFilterChips();
    const panel = $('.filter-panel');
    if (panel) panel.classList.toggle('is-filtered', chips.length > 0);
    if (!chips.length) {
        box.innerHTML = '<span class="filter-baseline">展示全部套餐</span>';
        return;
    }
    box.innerHTML = chips.map(chip => '<button type="button" class="filter-chip" data-chip="' + chip.key
        + '" title="移除该筛选"><span>' + esc(chip.label) + '</span>'
        + '<svg viewBox="0 0 12 12" aria-hidden="true"><path d="M3 3l6 6M9 3l-6 6" fill="none" '
        + 'stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg></button>').join('');
}

/* 点掉一个筛选标签：只清除该项，然后重新查询 */
function clearFilter(key) {
    if (key === 'venue') {
        venueSelected = null;
        $('#fVenueInput').value = '';
        renderListHint();
        renderVenueAreaOptions();
    } else if (key === 'area') {
        $('#fVenueArea').value = '';
    } else if (key === 'type') {
        $('#fPackageType').value = '';
    } else if (key === 'onSale') {
        $('#fOnSale').value = '';
    } else if (key === 'duration') {
        durationSelected = '';
        $('#fDurationInput').value = '';
        closeDurationMenu();
    } else if (key === 'name') {
        $('#fPackageName').value = '';
    }
    syncSelectCombo('fVenueArea');
    syncSelectCombo('fPackageType');
    syncSelectCombo('fOnSale');
    applyFilters();
}

/* ===== 列表与分页 ===== */
async function loadList() {
    const tbody = $('#tbody');
    renderFilterChips();
    renderSkeleton(tbody);
    try {
        const data = await api('package-catalog', {
            query: Object.assign({pageIndex, pageSize}, currentFilterQuery())
        });
        const rows = (data && data.rows) || [];
        total = (data && data.total) || 0;
        /* 筛选后当前页超出范围时回到最后一页重新加载 */
        const pages = Math.max(1, Math.ceil(total / pageSize));
        if (pageIndex > pages) {
            pageIndex = pages;
            return loadList();
        }
        renderRows(rows);
        renderPager();
    } catch (e) {
        tbody.innerHTML = '<tr><td class="empty" colspan="10"><span class="err-line">加载失败：'
            + esc(e.message) + '</span></td></tr>';
        $('#totalText').textContent = '共 0 条';
        $('#statFiltered').textContent = '0';
        $('#listRange').textContent = '暂无结果';
    }
}

function renderRows(rows) {
    const tbody = $('#tbody');
    rowsById = new Map(rows.map(row => [String(row.packageId), row]));
    if (!rows.length) {
        tbody.classList.remove('is-fresh');
        tbody.innerHTML = '<tr><td class="empty" colspan="10">'
            + '<div class="tbl-empty">'
            + '<svg viewBox="0 0 24 24" aria-hidden="true">'
            + '<circle cx="10.5" cy="10.5" r="6" fill="none" stroke="currentColor" stroke-width="1.5"/>'
            + '<path d="m15 15 4.2 4.2" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>'
            + '</svg>'
            + '<p class="tbl-empty-title">没有匹配的套餐</p>'
            + '<p class="tbl-empty-desc">试试放宽筛选条件，或清除全部筛选。</p>'
            + '<button class="btn sm" type="button" data-clear-filters>清除筛选</button>'
            + '</div></td></tr>';
        return;
    }
    tbody.innerHTML = rows.map(row => {
        return '<tr>'
            + '<td class="mono col-id" data-label="套餐 ID"><span class="td-val">' + row.packageId + '</span></td>'
            + '<td class="pkg-name col-name" data-label="套餐名称"><span class="td-val">'
            + '<button type="button" class="pkg-link" data-detail="' + row.packageId + '" title="查看详情 · '
            + esc(dash(row.packageName)) + '">' + esc(dash(row.packageName)) + '</button></span></td>'
            + '<td class="col-price" data-label="售价"><span class="td-val">' + priceCell(row) + '</span></td>'
            + '<td class="col-duration" data-label="可用时长"><span class="td-val">' + durationCell(row) + '</span></td>'
            + '<td class="col-price-hour" data-label="每小时价格"><span class="td-val">' + priceHourCell(row) + '</span></td>'
            + '<td class="col-type" data-label="套餐类型"><span class="td-val">' + esc(dash(row.packageTypeStr)) + '</span></td>'
            + '<td class="col-state" data-label="上下架"><span class="td-val">' + shelfBadge(row.shelfStatus) + '</span></td>'
            + '<td class="col-state" data-label="在售"><span class="td-val">' + onSaleBadge(row.onSale) + '</span></td>'
            + '<td class="count-cell col-count" data-label="门店数"><span class="td-val">'
            + fmt.format(row.venueCount || 0) + '<span class="count-unit">家</span></span></td>'
            + '<td class="nw col-ops" data-label="操作"><span class="td-val"><span class="op-actions">'
            + '<button class="btn" type="button" data-quick-order="' + row.packageId + '">快捷下单</button>'
            + '<button class="btn ghost" type="button" data-detail="' + row.packageId + '">详情</button>'
            + '</span></span></td>'
            + '</tr>';
    }).join('');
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
    if (pageIndex > pages) pageIndex = pages;
    if (pageIndex < 1) pageIndex = 1;

    $('#totalText').textContent = '共 ' + fmt.format(total) + ' 条';
    setCount($('#statFiltered'), total);
    const from = total ? (pageIndex - 1) * pageSize + 1 : 0;
    const to = Math.min(total, pageIndex * pageSize);
    $('#listRange').textContent = total
        ? '第 ' + fmt.format(from) + '–' + fmt.format(to) + ' 条 · 共 ' + fmt.format(total) + ' 条'
        : '暂无结果';
    $('#pageInfo').innerHTML = '第 <b>' + pageIndex + '</b> / <b>' + pages + '</b> 页';
    $('#btnPrev').disabled = pageIndex <= 1;
    $('#btnNext').disabled = pageIndex >= pages;
    $('#pageNums').innerHTML = pageItems(pageIndex, pages).map(p => {
        if (p === '…') return '<span class="page-ellipsis" aria-hidden="true">…</span>';
        const current = p === pageIndex;
        return '<button type="button" class="page-btn page-num' + (current ? ' is-current' : '') + '"'
            + ' data-page="' + p + '" aria-label="第 ' + p + ' 页"' + (current ? ' aria-current="page"' : '') + '>'
            + p + '</button>';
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

/* 筛选条件变化后，先按同一组条件刷新可用时长筛选项，再查询列表 */
async function applyFilters() {
    pageIndex = 1;
    try {
        await loadDurationOptions();
    } catch (e) {
        toast('可用时长加载失败：' + e.message, false);
    }
    loadList();
}

function reset() {
    venueSelected = null;
    venueQuery = '';
    $('#fVenueInput').value = '';
    $('#fVenueArea').value = '';
    $('#fPackageType').value = '';
    $('#fOnSale').value = '';
    durationSelected = '';
    durationQuery = '';
    $('#fDurationInput').value = '';
    $('#fPackageName').value = '';
    $('#pageSize').value = String(DEFAULT_PAGE_SIZE);
    pageSize = DEFAULT_PAGE_SIZE;
    syncSelectCombo('fVenueArea');
    syncSelectCombo('fPackageType');
    syncSelectCombo('fOnSale');
    renderListHint();
    closeVenueMenu();
    closeDurationMenu();
    pageIndex = 1;
    loadStats().catch(e => toast('统计加载失败：' + e.message, false));
    loadTypeOptions().catch(e => toast('类型加载失败：' + e.message, false));
    loadDurationOptions().catch(e => toast('可用时长加载失败：' + e.message, false));
    renderVenueAreaOptions();
    loadList();
}

/* ===== 门店下拉 ===== */
function venueOptionHtml(item, index) {
    const selected = venueSelected ? item.id === venueSelected.id : item.id === '';
    const cls = 'combo-option'
        + (index === venueActive ? ' is-active' : '')
        + (selected ? ' is-selected' : '');
    return '<button type="button" class="' + cls + '" role="option"'
        + ' id="venueOpt' + index + '"'
        + ' aria-selected="' + (selected ? 'true' : 'false') + '"'
        + ' data-id="' + esc(item.id) + '" data-index="' + index + '">'
        + '<span class="name">' + esc(item.name) + '</span>'
        + '</button>';
}

function renderVenueMenu() {
    const menu = $('#fVenueMenu');
    let items;
    if (!venueQuery) {
        items = [{id: '', name: '全部门店'}].concat(VENUE_ITEMS);
    } else {
        const needle = venueQuery.toLowerCase();
        items = VENUE_ITEMS.filter(item => item.name.toLowerCase().includes(needle));
        items.sort((a, b) => {
            const aStart = a.name.toLowerCase().startsWith(needle) ? 0 : 1;
            const bStart = b.name.toLowerCase().startsWith(needle) ? 0 : 1;
            return aStart - bStart || a.name.localeCompare(b.name, 'zh-CN');
        });
    }

    /* 默认展示全部门店，不截断；下拉自身可滚动 */
    venueMatches = items;
    if (venueActive >= venueMatches.length) venueActive = venueMatches.length - 1;

    if (!venueMatches.length) {
        menu.innerHTML = '<div class="combo-empty">没有匹配的门店</div>';
    } else {
        menu.innerHTML = venueMatches.map(venueOptionHtml).join('');
    }

    const input = $('#fVenueInput');
    if (venueActive >= 0) {
        input.setAttribute('aria-activedescendant', 'venueOpt' + venueActive);
        const active = menu.querySelector('.is-active');
        if (active) active.scrollIntoView({block: 'nearest'});
    } else {
        input.removeAttribute('aria-activedescendant');
    }
}

function openVenueMenu() {
    venueQuery = '';
    $('#fVenue').classList.add('is-open');
    $('#fVenueInput').setAttribute('aria-expanded', 'true');
    $('#fVenueMenu').hidden = false;
    if (venueSelected) {
        const index = VENUE_ITEMS.findIndex(item => item.id === venueSelected.id) + 1;
        venueActive = index > 0 ? index : -1;
    } else {
        venueActive = 0;
    }
    renderVenueMenu();
}

function closeVenueMenu() {
    $('#fVenue').classList.remove('is-open');
    $('#fVenueInput').setAttribute('aria-expanded', 'false');
    $('#fVenueMenu').hidden = true;
    venueActive = -1;
}

function revertVenueInput() {
    venueQuery = '';
    $('#fVenueInput').value = venueSelected ? venueSelected.name : '';
}

function selectVenue(id) {
    const nextId = id || '';
    const changed = (venueSelected ? venueSelected.id : '') !== nextId;
    venueSelected = nextId ? (VENUE_ITEMS.find(item => item.id === nextId) || null) : null;
    revertVenueInput();
    renderListHint();
    closeVenueMenu();
    if (changed) {
        /* 座位区域与可用时长都按门店提供，切换门店后重新渲染筛选项 */
        renderVenueAreaOptions();
        applyFilters();
    }
}

function moveVenueActive(step) {
    if (!venueMatches.length) return;
    const size = venueMatches.length;
    venueActive = venueActive < 0 ? 0 : (venueActive + step + size) % size;
    renderVenueMenu();
}

function initVenueCombo() {
    const input = $('#fVenueInput');
    const menu = $('#fVenueMenu');
    const toggle = $('#fVenueToggle');

    input.placeholder = '搜索门店';

    input.addEventListener('focus', () => {
        input.select();
        openVenueMenu();
    });

    input.addEventListener('input', () => {
        venueQuery = input.value.trim();
        venueActive = 0;
        if (menu.hidden) {
            $('#fVenue').classList.add('is-open');
            input.setAttribute('aria-expanded', 'true');
            menu.hidden = false;
        }
        renderVenueMenu();
    });

    input.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            revertVenueInput();
            closeVenueMenu();
            return;
        }
        if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            e.preventDefault();
            if (menu.hidden) openVenueMenu();
            else moveVenueActive(e.key === 'ArrowDown' ? 1 : -1);
            return;
        }
        if (e.key === 'Enter' && !menu.hidden) {
            const item = venueMatches[venueActive];
            if (item) {
                e.preventDefault();
                selectVenue(item.id);
            }
        }
    });

    input.addEventListener('blur', () => {
        revertVenueInput();
        closeVenueMenu();
    });

    menu.addEventListener('mousedown', (e) => e.preventDefault());
    menu.addEventListener('click', (e) => {
        const option = e.target.closest('.combo-option');
        if (option) selectVenue(option.dataset.id);
    });
    menu.addEventListener('mouseover', (e) => {
        const option = e.target.closest('.combo-option');
        if (!option) return;
        const index = Number(option.dataset.index);
        if (index === venueActive) return;
        const prev = menu.querySelector('.combo-option.is-active');
        if (prev) prev.classList.remove('is-active');
        option.classList.add('is-active');
        venueActive = index;
        input.setAttribute('aria-activedescendant', option.id);
    });

    toggle.addEventListener('mousedown', (e) => e.preventDefault());
    toggle.addEventListener('click', () => {
        if (menu.hidden) input.focus();
        else {
            revertVenueInput();
            closeVenueMenu();
        }
    });

    document.addEventListener('pointerdown', (e) => {
        if (menu.hidden || $('#fVenue').contains(e.target)) return;
        revertVenueInput();
        closeVenueMenu();
    });
}

/* ===== 可用时长下拉 ===== */
function durationOptionHtml(item, index) {
    const selected = item.value === durationSelected;
    const cls = 'combo-option'
        + (index === durationActive ? ' is-active' : '')
        + (selected ? ' is-selected' : '');
    return '<button type="button" class="' + cls + '" role="option"'
        + ' id="durationOpt' + index + '"'
        + ' aria-selected="' + (selected ? 'true' : 'false') + '"'
        + ' data-value="' + esc(item.value) + '" data-index="' + index + '">'
        + '<span class="name">' + esc(item.label) + '</span>'
        + '</button>';
}

function renderDurationMenu() {
    const menu = $('#fDurationOptions');
    let items;
    if (!durationQuery) {
        items = [{value: '', label: '全部时长'}]
            .concat(DURATION_ITEMS.map(value => ({value, label: value})));
    } else {
        const needle = durationQuery.toLowerCase();
        items = DURATION_ITEMS
            .filter(value => value.toLowerCase().includes(needle))
            .sort((a, b) => {
                const aStart = a.toLowerCase().startsWith(needle) ? 0 : 1;
                const bStart = b.toLowerCase().startsWith(needle) ? 0 : 1;
                return aStart - bStart || a.localeCompare(b, 'zh-CN');
            })
            .map(value => ({value, label: value}));
    }

    durationMatches = items;
    if (durationActive >= durationMatches.length) durationActive = durationMatches.length - 1;

    if (!durationMatches.length) {
        menu.innerHTML = '<div class="combo-empty">没有匹配的可用时长</div>';
    } else {
        menu.innerHTML = durationMatches.map(durationOptionHtml).join('');
    }

    const input = $('#fDurationInput');
    if (durationActive >= 0) {
        input.setAttribute('aria-activedescendant', 'durationOpt' + durationActive);
        const active = menu.querySelector('.is-active');
        if (active) active.scrollIntoView({block: 'nearest'});
    } else {
        input.removeAttribute('aria-activedescendant');
    }
}

function openDurationMenu() {
    const menu = $('#fDurationMenu');
    if (!menu.hidden) return;
    durationQuery = '';
    durationActive = 0;
    if (durationSelected) {
        const index = DURATION_ITEMS.indexOf(durationSelected) + 1;
        if (index > 0) durationActive = index;
    }
    $('#fDuration').classList.add('is-open');
    $('#fDurationInput').setAttribute('aria-expanded', 'true');
    menu.hidden = false;
    renderDurationMenu();
}

function closeDurationMenu() {
    const menu = $('#fDurationMenu');
    if (menu.hidden) return;
    menu.hidden = true;
    $('#fDuration').classList.remove('is-open');
    $('#fDurationInput').setAttribute('aria-expanded', 'false');
    $('#fDurationInput').removeAttribute('aria-activedescendant');
    durationQuery = '';
    durationActive = -1;
}

function syncDurationField() {
    $('#fDurationInput').value = durationSelected;
}

function selectDuration(value) {
    const nextValue = value || '';
    const changed = durationSelected !== nextValue;
    durationSelected = nextValue;
    syncDurationField();
    closeDurationMenu();
    if (changed) {
        /* 可用时长筛选项本身不依赖已选时长，无需重新加载，直接查询列表 */
        pageIndex = 1;
        loadList();
    }
}

function moveDurationActive(step) {
    if (!durationMatches.length) return;
    const size = durationMatches.length;
    durationActive = durationActive < 0 ? 0 : (durationActive + step + size) % size;
    renderDurationMenu();
}

function initDurationCombo() {
    const combo = $('#fDuration');
    const input = $('#fDurationInput');
    const menu = $('#fDurationMenu');
    const options = $('#fDurationOptions');
    const toggle = $('#fDurationToggle');

    input.placeholder = '搜索可用时长';

    input.addEventListener('focus', () => {
        input.select();
        openDurationMenu();
    });

    input.addEventListener('input', () => {
        durationQuery = input.value.trim();
        durationActive = 0;
        if (menu.hidden) {
            $('#fDuration').classList.add('is-open');
            input.setAttribute('aria-expanded', 'true');
            menu.hidden = false;
        }
        renderDurationMenu();
    });

    input.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            syncDurationField();
            closeDurationMenu();
            return;
        }
        if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            e.preventDefault();
            if (menu.hidden) openDurationMenu();
            else moveDurationActive(e.key === 'ArrowDown' ? 1 : -1);
            return;
        }
        if (e.key === 'Enter' && !menu.hidden) {
            const item = durationMatches[durationActive];
            if (item) {
                e.preventDefault();
                selectDuration(item.value);
            }
        }
    });

    input.addEventListener('blur', () => {
        syncDurationField();
        closeDurationMenu();
    });

    options.addEventListener('mousedown', (e) => e.preventDefault());
    options.addEventListener('click', (e) => {
        const option = e.target.closest('.combo-option');
        if (option) selectDuration(option.dataset.value);
    });
    options.addEventListener('mouseover', (e) => {
        const option = e.target.closest('.combo-option');
        if (!option) return;
        const index = Number(option.dataset.index);
        if (index === durationActive) return;
        const prev = options.querySelector('.combo-option.is-active');
        if (prev) prev.classList.remove('is-active');
        option.classList.add('is-active');
        durationActive = index;
        input.setAttribute('aria-activedescendant', option.id);
    });

    toggle.addEventListener('mousedown', (e) => e.preventDefault());
    toggle.addEventListener('click', () => {
        if (menu.hidden) input.focus();
        else {
            syncDurationField();
            closeDurationMenu();
        }
    });

    document.addEventListener('pointerdown', (e) => {
        if (menu.hidden || combo.contains(e.target)) return;
        syncDurationField();
        closeDurationMenu();
    });
}

/* ===== 通用筛选下拉：原生 select 的展示与菜单统一为自定义样式 ===== */
const selectCombos = new Map();

function syncSelectCombo(selectId) {
    const combo = selectCombos.get(selectId);
    if (combo) combo.syncDisplay();
}

function initSelectCombos() {
    $$('.select-combo').forEach(combo => {
        const select = combo.querySelector('select');
        if (!select) return;
        const input = combo.querySelector('.select-combo-input');
        const toggle = combo.querySelector('.combo-toggle');
        const menu = combo.querySelector('.combo-menu');
        const optionsBox = combo.querySelector('.combo-options');
        let active = -1;

        const optionId = (index) => select.id + 'Opt' + index;
        const currentOption = () => select.options[select.selectedIndex] || null;
        const syncDisplay = () => {
            const option = currentOption();
            input.value = option ? option.textContent.trim() : '';
        };
        const renderMenu = () => {
            optionsBox.innerHTML = Array.from(select.options).map((option, index) => {
                const selected = index === select.selectedIndex;
                const cls = 'combo-option' + (index === active ? ' is-active' : '')
                    + (selected ? ' is-selected' : '');
                return '<button type="button" class="' + cls + '" role="option"'
                    + ' id="' + optionId(index) + '" aria-selected="' + selected + '"'
                    + ' data-index="' + index + '">'
                    + '<span class="name">' + esc(option.textContent) + '</span></button>';
            }).join('');
            if (active >= 0) {
                input.setAttribute('aria-activedescendant', optionId(active));
                const activeEl = optionsBox.querySelector('.is-active');
                if (activeEl) activeEl.scrollIntoView({block: 'nearest'});
            } else {
                input.removeAttribute('aria-activedescendant');
            }
        };
        const open = () => {
            if (!menu.hidden) return;
            combo.classList.add('is-open');
            input.setAttribute('aria-expanded', 'true');
            menu.hidden = false;
            active = Math.max(0, select.selectedIndex);
            renderMenu();
        };
        const close = () => {
            if (menu.hidden) return;
            menu.hidden = true;
            combo.classList.remove('is-open');
            input.setAttribute('aria-expanded', 'false');
            input.removeAttribute('aria-activedescendant');
            active = -1;
        };
        const choose = (index) => {
            const option = select.options[index];
            if (!option) return;
            select.selectedIndex = index;
            syncDisplay();
            close();
            select.dispatchEvent(new Event('change', {bubbles: true}));
        };
        const move = (step) => {
            const size = select.options.length;
            if (!size) return;
            active = active < 0 ? 0 : (active + step + size) % size;
            renderMenu();
        };

        input.addEventListener('click', open);
        input.addEventListener('keydown', (e) => {
            if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
                e.preventDefault();
                if (menu.hidden) open();
                else move(e.key === 'ArrowDown' ? 1 : -1);
            } else if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                if (menu.hidden) open();
                else choose(active);
            } else if (e.key === 'Escape') {
                close();
            }
        });
        input.addEventListener('blur', (e) => {
            if (!combo.contains(e.relatedTarget)) close();
        });
        toggle.addEventListener('mousedown', (e) => e.preventDefault());
        toggle.addEventListener('click', () => {
            if (menu.hidden) open();
            else close();
        });
        optionsBox.addEventListener('mousedown', (e) => e.preventDefault());
        optionsBox.addEventListener('click', (e) => {
            const option = e.target.closest('.combo-option');
            if (option) choose(Number(option.dataset.index));
        });
        optionsBox.addEventListener('mouseover', (e) => {
            const option = e.target.closest('.combo-option');
            if (!option) return;
            const index = Number(option.dataset.index);
            if (index === active) return;
            const prev = optionsBox.querySelector('.is-active');
            if (prev) prev.classList.remove('is-active');
            option.classList.add('is-active');
            active = index;
            input.setAttribute('aria-activedescendant', optionId(index));
        });
        document.addEventListener('pointerdown', (e) => {
            if (!menu.hidden && !combo.contains(e.target)) close();
        });

        selectCombos.set(select.id, {syncDisplay});
        syncDisplay();
    });
}

/* ===== 详情 ===== */
function currentVenues() {
    if (detailLive && Array.isArray(detailLive.venueList)) {
        const liveVenues = detailLive.venueList
            .filter(v => v && v.id !== null && v.id !== undefined && String(v.id) !== '0')
            .map(v => ({
                id: String(v.id),
                name: v.venueName || ('门店 #' + v.id),
                address: v.venueAddress || '',
                areas: Array.isArray(v.venueAreaList) ? v.venueAreaList : []
            }));
        if (liveVenues.length) return liveVenues;
    }
    return detailDbVenues;
}

function currentPackage() {
    const row = detailRow || {};
    const live = detailLive || {};
    const hasLivePrice = live.packageAccountPriceYuan !== null && live.packageAccountPriceYuan !== undefined;
    const hasLiveOrig = live.originalPriceYuan !== null && live.originalPriceYuan !== undefined;
    return {
        name: live.packageName || row.packageName || '',
        price: hasLivePrice ? (Number(live.packageAccountPriceYuan) || 0) : (Number(row.price) || 0),
        orig: hasLiveOrig ? (Number(live.originalPriceYuan) || 0) : (Number(row.originalPrice) || 0),
        type: live.packageTypeStr || row.packageTypeStr || ''
    };
}

function selectedVenue() {
    return detailVenues.find(v => v.id === detailVenueId) || null;
}

/* 上游存在仅由分隔符组成的门店名，展示时回退为门店编号 */
function venueName(v) {
    const name = String((v && v.name) || '').trim();
    return /[\p{L}\p{N}]/u.test(name) ? name : ('门店 #' + ((v && v.id) || '—'));
}

function venueAreasText(v) {
    return (Array.isArray(v && v.areas) ? v.areas : [])
        .map(a => a && a.areaName)
        .filter(Boolean)
        .join(' / ');
}

function venueSearchText(v) {
    return [venueName(v), v.address || '', venueAreasText(v)].join(' ').toLowerCase();
}

/* 转义后高亮搜索命中片段 */
function highlightMatch(text, needle) {
    const value = String(text);
    if (!needle) return esc(value);
    const index = value.toLowerCase().indexOf(needle);
    if (index < 0) return esc(value);
    return esc(value.slice(0, index))
        + '<mark>' + esc(value.slice(index, index + needle.length)) + '</mark>'
        + esc(value.slice(index + needle.length));
}

function detailItem(k, v) {
    const text = (v === null || v === undefined || v === '') ? '—' : v;
    return '<div class="item"><div class="k">' + esc(k) + '</div><div class="v">' + esc(text) + '</div></div>';
}

function readQty() {
    const qty = Math.floor(Number($('#dQty').value));
    return Number.isFinite(qty) && qty > 0 ? qty : 1;
}

function clampQty() {
    const input = $('#dQty');
    const qty = readQty();
    input.value = String(qty);
    return qty;
}

function stepQty(delta) {
    const input = $('#dQty');
    input.value = String(Math.max(1, readQty() + delta));
    updateDetailTotal();
}

function detailLongBlock(k, v) {
    const text = String(v);
    const collapsible = text.length > 120;
    return '<div class="detail-long' + (collapsible ? '' : ' no-fold') + '">'
        + '<div class="k">' + esc(k) + '</div>'
        + '<div class="v">' + esc(text) + '</div>'
        + (collapsible ? '<button class="detail-more" type="button">展开全部</button>' : '')
        + '</div>';
}

function renderLiveInfo() {
    const box = $('#dLive');
    const live = detailLive;
    if (!live) {
        box.hidden = true;
        box.innerHTML = '';
        return;
    }
    const shortItems = [
        ['有效期', live.validTimeDesc],
        ['可用时长', live.consumeUseNumDesc],
        ['可用时段', live.settleHourDesc],
        ['限购', live.buyPerNumDesc]
    ].filter(item => item[1]);
    const longItems = [
        ['可用区域', live.useAreasDesc],
        ['不可用日期', live.failureDateDesc],
        ['不可用星期', live.failureWeekdayDesc],
        ['不可用节假日', live.failureHolidayDesc]
    ].filter(item => item[1]);
    const desc = live.packageDesc || live.packageTypeDesc || '';
    if (!shortItems.length && !longItems.length && !desc) {
        box.hidden = true;
        box.innerHTML = '';
        return;
    }
    box.hidden = false;
    box.innerHTML = (shortItems.length
            ? '<div class="kv detail-kv detail-live-kv">' + shortItems.map(item => detailItem(item[0], item[1])).join('') + '</div>'
            : '')
        + (longItems.length
            ? '<div class="detail-long-list">' + longItems.map(item => detailLongBlock(item[0], item[1])).join('') + '</div>'
            : '')
        + (desc ? '<p class="detail-desc">' + esc(desc) + '</p>' : '');
}

function setDetailWarn(text, isErr) {
    const el = $('#dLiveWarn');
    if (!text) {
        el.hidden = true;
        el.textContent = '';
        el.classList.remove('err');
        return;
    }
    el.hidden = false;
    el.textContent = text;
    el.classList.toggle('err', !!isErr);
}

function renderDetailHeader() {
    if (!detailRow) return;
    const pkg = currentPackage();
    $('#dName').textContent = pkg.name || '—';
    $('#dId').textContent = detailRow.packageId;
    $('#dPrice').textContent = fmtPrice(pkg.price);
    $('#dOrig').textContent = (pkg.orig > 0 && pkg.orig !== pkg.price) ? '原价 ' + fmtPrice(pkg.orig) : '';
    $('#dType').textContent = pkg.type || '—';
    const priceHour = Number(detailRow.priceHour);
    if (Number.isFinite(priceHour) && priceHour > 0) {
        $('#dPriceHour').textContent = '约 ' + fmtPriceHour(priceHour) + ' / 小时';
        $('#dPriceHour').hidden = false;
    } else {
        $('#dPriceHour').textContent = '';
        $('#dPriceHour').hidden = true;
    }
    $('#dShelf').innerHTML = shelfBadge(detailRow.shelfStatus);
    $('#dOnSale').innerHTML = onSaleBadge(detailRow.onSale);
    $('#dVenueCount').textContent = fmt.format(detailVenues.length) + ' 家';
}

function renderVenueList() {
    if (!detailRow) return;
    if (!detailVenues.some(v => v.id === detailVenueId)) {
        detailVenueId = detailVenues.length ? detailVenues[0].id : '';
    }
    const listEl = $('#dVenues');
    const needle = $('#dVenueFilter').value.trim().toLowerCase();
    const list = needle
        ? detailVenues.filter(v => venueSearchText(v).includes(needle))
        : detailVenues;
    const scrollTop = listEl.scrollTop;
    $('#dVenueClear').hidden = !needle;
    if (!list.length) {
        listEl.innerHTML = '<div class="venue-empty">'
            + '<svg viewBox="0 0 24 24" aria-hidden="true">'
            + '<circle cx="10.5" cy="10.5" r="6" fill="none" stroke="currentColor" stroke-width="1.5"/>'
            + '<path d="m15 15 4.2 4.2" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>'
            + '</svg>'
            + '<p>' + (detailVenues.length
                ? '没有匹配“' + esc(needle) + '”的门店'
                : '暂无可下单门店')
            + '</p>'
            + (detailVenues.length
                ? '<button type="button" class="venue-empty-clear" data-venue-clear>清除搜索</button>'
                : '')
            + '</div>';
    } else {
        listEl.innerHTML = list.map(v => {
            const selected = v.id === detailVenueId;
            const name = venueName(v);
            const areas = venueAreasText(v);
            return '<button type="button" class="venue-pick' + (selected ? ' is-selected' : '') + '"'
                + ' role="option" aria-selected="' + selected + '" data-venue-id="' + esc(v.id) + '">'
                + '<span class="pick-mark" aria-hidden="true"></span>'
                + '<span class="pick-main">'
                + '<span class="pick-name-row">'
                + '<span class="pick-name">' + highlightMatch(name, needle) + '</span>'
                + (selected ? '<span class="pick-flag">已选</span>' : '')
                + '</span>'
                + (v.address
                    ? '<span class="pick-addr" title="' + esc(v.address) + '">' + highlightMatch(v.address, needle) + '</span>'
                    : '')
                + (areas
                    ? '<span class="pick-areas" title="可用区域：' + esc(areas) + '">可用区域：'
                        + highlightMatch(areas, needle) + '</span>'
                    : '')
                + '</span></button>';
        }).join('');
    }
    listEl.scrollTop = scrollTop;
    renderVenueMeta(needle, list.length);
    updateDetailTotal();
}

function renderVenueMeta(needle, matchCount) {
    const badge = $('#dVenueBadge');
    const hint = $('#dVenueHint');
    const selected = $('#dVenueSelected');
    const totalCount = detailVenues.length;
    if (!totalCount) {
        badge.hidden = true;
        hint.textContent = '暂无可下单门店';
    } else {
        badge.hidden = false;
        badge.textContent = needle
            ? '匹配 ' + fmt.format(matchCount) + ' / ' + fmt.format(totalCount) + ' 家'
            : '共 ' + fmt.format(totalCount) + ' 家';
        hint.textContent = '点击门店卡片即可切换下单门店';
    }
    const venue = selectedVenue();
    selected.textContent = venue ? '已选：' + venueName(venue) : '尚未选择门店';
    selected.classList.toggle('is-empty', !venue);
}

function clearVenueFilter() {
    $('#dVenueFilter').value = '';
    renderVenueList();
    $('#dVenueFilter').focus();
}

function updateDetailTotal() {
    if (!detailRow || !$('#dOrderResult').hidden) return;
    const pkg = currentPackage();
    const qty = readQty();
    $('#dTotal').textContent = fmtPrice(pkg.price * qty);
    $('#dCalc').textContent = fmtPrice(pkg.price) + ' × ' + qty;
    $('#dQtyMinus').disabled = qty <= 1;
    $('#btnOrder').disabled = detailOrdering || !detailVenueId;
}

function renderDetailState() {
    renderDetailHeader();
    renderLiveInfo();
    renderVenueList();
}

async function openDetail(packageId) {
    detailTrigger = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    detailRow = null;
    detailLive = null;
    detailDbVenues = [];
    detailVenues = [];
    detailVenueId = '';
    detailVenuePicked = false;
    detailOrdering = false;
    const requestId = ++detailRequestId;

    $('#dName').textContent = '—';
    $('#dId').textContent = packageId;
    $('#dPrice').textContent = '—';
    $('#dOrig').textContent = '';
    $('#dPriceHour').textContent = '';
    $('#dPriceHour').hidden = true;
    $('#dType').textContent = '—';
    $('#dShelf').textContent = '';
    $('#dOnSale').textContent = '';
    $('#dVenueCount').textContent = '—';
    $('#dVenueFilter').value = '';
    $('#dQty').value = '1';
    $('#dCalc').textContent = '';
    $('#dTotal').textContent = '—';
    $('#dOrder').hidden = false;
    $('#dOrderResult').hidden = true;
    $('#dOrderResult').innerHTML = '';
    $('#btnOrder').hidden = false;
    $('#dVenues').innerHTML = '<div class="combo-empty">加载中…</div>';
    $('#dVenueBadge').hidden = true;
    $('#dVenueClear').hidden = true;
    $('#dVenueHint').textContent = '加载中…';
    $('#dVenueSelected').textContent = '尚未选择门店';
    $('#dVenueSelected').classList.add('is-empty');
    $('#detailMask').classList.add('show');
    $('#btnDetailClose').focus({preventScroll: true});
    setDetailWarn('正在加载套餐详情…', false);

    try {
        const record = await api('package-catalog/' + packageId);
        if (requestId !== detailRequestId) return;
        if (!record) throw new Error('套餐记录不存在');
        detailRow = record;
        detailDbVenues = (record.venueList || [])
            .filter(v => v && v.venueId !== null && v.venueId !== undefined)
            .map(v => ({
                id: String(v.venueId),
                name: v.venueName || ('门店 #' + v.venueId),
                address: '',
                /* 座位区域随门店返回，实时详情不可用时也能展示各门店可用区域 */
                areas: Array.isArray(v.venueAreaList) ? v.venueAreaList : []
            }));
        detailVenues = detailDbVenues;
        detailVenueId = detailVenues.length ? detailVenues[0].id : '';
        renderDetailState();
        setDetailWarn('正在获取实时门店与区域信息…', false);

        try {
            const live = await api('package/v2/detail/' + packageId);
            if (requestId !== detailRequestId) return;
            if (live) {
                detailLive = live;
                detailVenues = currentVenues();
                /* 实时列表顺序与数据库列表不同：用户没手动选过就默认选实时列表第一项 */
                if (!detailVenuePicked || !detailVenues.some(v => v.id === detailVenueId)) {
                    detailVenueId = detailVenues.length ? detailVenues[0].id : '';
                }
                renderDetailState();
                setDetailWarn(detailVenues.length ? '' : '该套餐暂无可下单门店。', !detailVenues.length);
            } else {
                setDetailWarn('实时详情暂无数据，当前展示数据库中的套餐信息。', false);
            }
        } catch (e) {
            if (requestId !== detailRequestId) return;
            const hint = /token/i.test(e.message) ? '请先在「用户设置」中绑定小程序 Token。' : '';
            setDetailWarn('获取实时门店信息失败：' + e.message + '。' + hint + '当前展示数据库中的门店信息。', true);
        }
    } catch (e) {
        if (requestId !== detailRequestId) return;
        closeDetail();
        toast('详情加载失败：' + e.message, false);
    }
}

function closeDetail() {
    detailRequestId++;
    detailOrdering = false;
    detailRow = null;
    $('#detailMask').classList.remove('show');
    if (detailTrigger && document.contains(detailTrigger)) {
        detailTrigger.focus({preventScroll: true});
    }
    detailTrigger = null;
}

function showOrderResult(order, venue, qty) {
    const pkg = currentPackage();
    const payPrice = (order.payPrice !== null && order.payPrice !== undefined)
        ? fmtPrice(order.payPrice)
        : fmtPrice(pkg.price * qty);
    const result = $('#dOrderResult');
    result.hidden = false;
    result.innerHTML = '<div class="order-ok-title">订单已创建</div>'
        + '<div class="kv detail-kv detail-order-kv">'
        + detailItem('订单号', order.orderNumber || order.userOrderId || order.orderId || order.id)
        + detailItem('套餐', order.packageName || pkg.name)
        + detailItem('门店', venue ? venue.name : '—')
        + detailItem('数量', qty)
        + detailItem('应付金额', payPrice)
        + '</div>'
        + '<p class="order-tip">订单已绑定当前账号。请打开微信「时不我待」小程序，在「我的订单」中完成支付。</p>';
    $('#dOrder').hidden = true;
    $('#btnOrder').hidden = true;
    $('#dTotal').textContent = payPrice;
    requestAnimationFrame(() => result.scrollIntoView({behavior: 'smooth', block: 'nearest'}));
}

async function submitOrder() {
    if (!detailRow || detailOrdering) return;
    const venue = selectedVenue();
    if (!venue) {
        toast('请选择一个可用门店', false);
        return;
    }
    const pkg = currentPackage();
    const qty = clampQty();
    const totalPrice = pkg.price * qty;
    const message = '套餐：' + pkg.name
        + '\n门店：' + venue.name
        + '\n数量：' + qty
        + '\n应付：' + fmtPrice(totalPrice)
        + '\n\n将使用当前登录账号绑定的小程序 Token 下单。';
    if (typeof window.studyConfirm === 'function') {
        const ok = await window.studyConfirm(message, {title: '确认下单', okText: '确认下单'});
        if (!ok) return;
    }

    const body = {
        packageId: Number(detailRow.packageId),
        venueId: Number(detailVenueId),
        purchaseNum: qty
    };
    /* 套餐类型与名称用于下单确认记录，缺失时后端仍按套餐 ID 正常下单 */
    const packageType = (detailLive && detailLive.packageType !== null && detailLive.packageType !== undefined)
        ? detailLive.packageType
        : (detailRow && detailRow.packageType);
    if (packageType !== null && packageType !== undefined && packageType !== '') {
        body.packageType = Number(packageType);
    }
    if (pkg.name) body.packageName = pkg.name;

    detailOrdering = true;
    const restore = setBusy($('#btnOrder'), '下单中…');
    try {
        const order = await api('order/v2/confirm', {method: 'POST', body});
        if (!order) throw new Error('下单接口未返回订单信息');
        showOrderResult(order, venue, qty);
        toast('下单成功，请在小程序中完成支付');
    } catch (e) {
        toast('下单失败：' + e.message, false);
    } finally {
        detailOrdering = false;
        restore();
    }
}

/* ===== 快捷下单（使用列表上方筛选选中的门店） ===== */
function rowByPackageId(packageId) {
    return rowsById.get(String(packageId)) || null;
}

function renderQuickOrderResult(order, pkgName, venueName, qty, totalPrice) {
    const payPrice = (order.payPrice !== null && order.payPrice !== undefined)
        ? fmtPrice(order.payPrice)
        : fmtPrice(totalPrice * qty);
    $('#qoKv').innerHTML = detailItem('订单号', order.orderNumber || order.userOrderId || order.orderId || order.id)
        + detailItem('套餐', order.packageName || pkgName)
        + detailItem('门店', venueName)
        + detailItem('数量', qty)
        + detailItem('应付金额', payPrice);
    $('#quickOrderMask').classList.add('show');
}

function closeQuickOrderResult() {
    $('#quickOrderMask').classList.remove('show');
}

async function quickOrder(packageId, btn) {
    const venue = venueSelected;
    if (!venue) {
        toast('请先在上方门店筛选框中选择下单门店', false);
        return;
    }
    if (btn && btn.dataset.busy === '1') return;
    const row = rowByPackageId(packageId) || {};
    const pkgName = row.packageName || ('套餐 #' + packageId);
    const price = Number(row.price);
    const totalPrice = Number.isFinite(price) ? price : 0;
    const qty = 1;
    const message = '套餐：' + pkgName
        + '\n门店：' + venue.name
        + '\n数量：' + qty
        + '\n应付：' + fmtPrice(totalPrice)
        + '\n\n将使用当前登录账号绑定的小程序 Token 下单。';
    if (typeof window.studyConfirm === 'function') {
        const ok = await window.studyConfirm(message, {title: '快捷下单确认', okText: '确认下单'});
        if (!ok) return;
    }

    const restore = setBusy(btn, '下单中…');
    try {
        const body = {packageId: Number(packageId), venueId: Number(venue.id), purchaseNum: qty};
        /* 套餐类型与名称用于下单确认记录，缺失时后端仍按套餐 ID 正常下单 */
        if (row.packageType !== null && row.packageType !== undefined && row.packageType !== '') {
            body.packageType = Number(row.packageType);
        }
        if (row.packageName) body.packageName = row.packageName;
        const order = await api('order/v2/confirm', {
            method: 'POST',
            body
        });
        if (!order) throw new Error('下单接口未返回订单信息');
        renderQuickOrderResult(order, pkgName, venue.name, qty, totalPrice);
        toast('下单成功，请在小程序中完成支付');
    } catch (e) {
        toast('下单失败：' + e.message, false);
    } finally {
        restore();
    }
}

/* ===== 批量生成 ===== */
function openBatch() {
    $('#startPackageId').value = '';
    $('#endPackageId').value = '';
    $('#batchMask').classList.add('show');
    setTimeout(() => $('#startPackageId').focus(), 60);
}

function closeBatch() {
    $('#batchMask').classList.remove('show');
}

async function submitBatch() {
    const startPackageId = Number($('#startPackageId').value);
    const endPackageId = Number($('#endPackageId').value);
    if (!Number.isInteger(startPackageId) || startPackageId < 1) return toast('请填写正确的起始套餐 ID', false);
    if (!Number.isInteger(endPackageId) || endPackageId < 1) return toast('请填写正确的结束套餐 ID', false);
    if (endPackageId < startPackageId) return toast('结束套餐 ID 不能小于起始套餐 ID', false);

    const count = endPackageId - startPackageId + 1;
    if (count > 200 && typeof window.studyConfirm === 'function') {
        const ok = await window.studyConfirm(`本次将扫描 ${count} 个套餐 ID，任务在后台执行，确认继续？`, {
            title: '批量生成确认',
            okText: '继续生成'
        });
        if (!ok) return;
    }

    const btn = $('#btnBatchSubmit');
    if (btn.disabled) return;
    btn.disabled = true;
    const label = btn.textContent;
    btn.textContent = '提交中…';
    try {
        await api('package-catalog/batch', {method: 'POST', body: {startPackageId, endPackageId}});
        toast('任务已提交，正在后台生成');
        closeBatch();
        setTimeout(() => {
            loadStats().catch(() => {
            });
            loadTypeOptions().catch(() => {
            });
            loadVenueOptions().catch(() => {
            });
            loadDurationOptions().catch(() => {
            });
            loadList();
        }, 2000);
    } catch (e) {
        toast('提交失败：' + e.message, false);
    } finally {
        btn.disabled = false;
        btn.textContent = label;
    }
}

/* ===== 主动同步新增套餐 ===== */
async function syncNewPackages() {
    if (typeof window.studyConfirm === 'function') {
        const ok = await window.studyConfirm('将从库中最大套餐 ID 开始向上探测，同步上游新增套餐。任务在后台异步执行，确认继续？', {
            title: '同步新套餐',
            okText: '开始同步'
        });
        if (!ok) return;
    }

    const btn = $('#btnSync');
    if (btn.disabled) return;
    btn.disabled = true;
    const label = btn.innerHTML;
    /* 锁住当前宽度，避免文案切换时按钮收窄导致旁边的批量生成按钮位移 */
    btn.style.minWidth = btn.offsetWidth + 'px';
    btn.textContent = '同步中…';
    try {
        await api('package-catalog/sync', {method: 'POST'});
        toast('同步任务已提交，正在后台执行');
        setTimeout(() => {
            loadStats().catch(() => {
            });
            loadTypeOptions().catch(() => {
            });
            loadVenueOptions().catch(() => {
            });
            loadDurationOptions().catch(() => {
            });
            loadList();
        }, 2000);
    } catch (e) {
        toast('同步失败：' + e.message, false);
    } finally {
        btn.disabled = false;
        btn.innerHTML = label;
        btn.style.minWidth = '';
    }
}

/* ===== 事件绑定 ===== */
$('#btnSearch').addEventListener('click', () => applyFilters());
$('#btnReset').addEventListener('click', reset);

$('#btnRefresh').addEventListener('click', () => {
    loadStats().catch(e => toast('统计加载失败：' + e.message, false));
    loadTypeOptions().catch(e => toast('类型加载失败：' + e.message, false));
    loadDurationOptions().catch(e => toast('可用时长加载失败：' + e.message, false));
    loadList();
});

$('#activeFilters').addEventListener('click', (e) => {
    const chip = e.target.closest('[data-chip]');
    if (chip) clearFilter(chip.dataset.chip);
});

$('#fVenueArea').addEventListener('change', applyFilters);

$('#fPackageType').addEventListener('change', applyFilters);
$('#fOnSale').addEventListener('change', applyFilters);

$('#fPackageName').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') applyFilters();
});

$('#pageSize').addEventListener('change', (e) => {
    pageSize = Number(e.target.value);
    pageIndex = 1;
    loadList();
});

$('#btnPrev').addEventListener('click', () => goToPage(pageIndex - 1));
$('#btnNext').addEventListener('click', () => goToPage(pageIndex + 1));

$('#pageNums').addEventListener('click', (e) => {
    const btn = e.target.closest('[data-page]');
    if (btn) goToPage(Number(btn.dataset.page));
});

$('#pageJump').addEventListener('keydown', (e) => {
    if (e.key !== 'Enter') return;
    const p = Number(e.target.value);
    if (Number.isInteger(p)) goToPage(p);
});

$('#tbody').addEventListener('click', (e) => {
    if (e.target.closest('[data-clear-filters]')) {
        reset();
        return;
    }
    const quickBtn = e.target.closest('[data-quick-order]');
    if (quickBtn) {
        quickOrder(quickBtn.dataset.quickOrder, quickBtn);
        return;
    }
    const detailBtn = e.target.closest('[data-detail]');
    if (detailBtn) openDetail(detailBtn.dataset.detail);
});

$('#btnCloseDetail').addEventListener('click', closeDetail);
$('#btnDetailClose').addEventListener('click', closeDetail);

$('#detailMask').addEventListener('click', (e) => {
    if (e.target === $('#detailMask')) closeDetail();
});

$('#btnQuickOrderDone').addEventListener('click', closeQuickOrderResult);
$('#quickOrderMask').addEventListener('click', (e) => {
    if (e.target === $('#quickOrderMask')) closeQuickOrderResult();
});

document.addEventListener('keydown', (e) => {
    if (e.key !== 'Escape') return;
    if ($('#quickOrderMask').classList.contains('show')) {
        if ($('.confirm-mask.show')) return;
        closeQuickOrderResult();
        return;
    }
    if ($('#detailMask').classList.contains('show')) {
        if ($('.confirm-mask.show')) return;
        closeDetail();
        return;
    }
    if ($('#batchMask').classList.contains('show')) closeBatch();
});

$('#dVenueFilter').addEventListener('input', renderVenueList);
$('#dVenueFilter').addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && e.target.value) {
        e.stopPropagation();
        clearVenueFilter();
    }
});
$('#dVenueClear').addEventListener('click', clearVenueFilter);

$('#dLive').addEventListener('click', (e) => {
    const btn = e.target.closest('.detail-more');
    if (!btn) return;
    const block = btn.closest('.detail-long');
    if (!block) return;
    const open = block.classList.toggle('is-open');
    btn.textContent = open ? '收起' : '展开全部';
});

$('#dVenues').addEventListener('click', (e) => {
    if (e.target.closest('[data-venue-clear]')) {
        clearVenueFilter();
        return;
    }
    const btn = e.target.closest('[data-venue-id]');
    if (!btn) return;
    detailVenuePicked = true;
    if (btn.dataset.venueId !== detailVenueId) {
        detailVenueId = btn.dataset.venueId;
        renderVenueList();
    }
    const selected = $('#dVenues').querySelector('[data-venue-id="' + btn.dataset.venueId + '"]');
    if (selected) selected.focus({preventScroll: true});
});

$('#dVenues').addEventListener('keydown', (e) => {
    if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(e.key)) return;
    const options = Array.prototype.slice.call($('#dVenues').querySelectorAll('[data-venue-id]'));
    if (!options.length) return;
    const current = options.indexOf(document.activeElement);
    let next = current;
    if (e.key === 'Home') {
        next = 0;
    } else if (e.key === 'End') {
        next = options.length - 1;
    } else if (e.key === 'ArrowDown') {
        next = current < 0 ? 0 : Math.min(options.length - 1, current + 1);
    } else {
        next = current < 0 ? options.length - 1 : Math.max(0, current - 1);
    }
    e.preventDefault();
    options[next].focus();
});

const qtyInput = $('#dQty');
qtyInput.addEventListener('input', updateDetailTotal);
qtyInput.addEventListener('change', clampQty);
qtyInput.addEventListener('blur', clampQty);
qtyInput.addEventListener('focus', () => setTimeout(() => qtyInput.select(), 0));
qtyInput.addEventListener('wheel', (e) => {
    if (document.activeElement === qtyInput) e.preventDefault();
}, {passive: false});

$('#dQtyMinus').addEventListener('mousedown', e => e.preventDefault());
$('#dQtyPlus').addEventListener('mousedown', e => e.preventDefault());
$('#dQtyMinus').addEventListener('click', () => stepQty(-1));
$('#dQtyPlus').addEventListener('click', () => stepQty(1));

$('#btnOrder').addEventListener('click', submitOrder);

$('#btnSync').addEventListener('click', syncNewPackages);
$('#btnBatch').addEventListener('click', openBatch);
$('#btnBatchCancel').addEventListener('click', closeBatch);
$('#btnBatchSubmit').addEventListener('click', submitBatch);
$('#batchMask').addEventListener('click', (e) => {
    if (e.target === $('#batchMask')) closeBatch();
});

/* 页头日期水印 */
(function initHero() {
    const d = new Date();
    const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    $('#heroDate').textContent = '自习室 · 运营';
    $('#heroDay').textContent = String(d.getMonth() + 1).padStart(2, '0') + '.' + String(d.getDate()).padStart(2, '0');
    $('#heroMonth').textContent = d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月 · ' + wd;
})();

StudyTokenGuard.ensure(() => {
    initVenueCombo();
    initDurationCombo();
    initSelectCombos();
    loadList();
    Promise.all([loadStats(), loadTypeOptions(), loadVenueOptions(), loadDurationOptions()]).catch((e) => {
        toast('初始化数据加载失败：' + e.message, false);
    });
});
