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


let list = null;
let batch = null;

let stats = {total: 0};
/* 套餐类型筛选项：[{id, name}]，取自小程序套餐筛选项接口 */
let TYPE_ITEMS = [];
let VENUE_ITEMS = [];
/* 座位区域筛选项：[{areaId, areaName}]，同名区域可能对应多个门店下的区域 ID */
let VENUE_AREA_ITEMS = [];
let rowsById = new Map();

/* 可用时长筛选项：去重后的可用时长说明，取自后端接口 */
let DURATION_ITEMS = [];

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

/* ===== 统计 / 类型 / 门店 ===== */
function renderTypeOptions() {
    /* 同一展示名称合并为一个筛选项，值用逗号连接多个历史编码 */
    const groups = StudyPackage.groupTypeOptions(TYPE_ITEMS);
    /* 合并同名类型后的展示分组数 */
    setCount($('#statTypes'), groups.length);
    const current = $('#fPackageType').value;
    $('#fPackageType').innerHTML = '<option value="">全部类型</option>'
        + groups.map(g => '<option value="' + esc(g.value) + '">' + esc(g.label) + '</option>').join('');
    if (current && groups.some(g => g.value === current)) {
        $('#fPackageType').value = current;
    }
}

async function loadStats() {
    const data = await api('package-catalog/stats');
    if (data) stats = data;
    setCount($('#statTotal'), stats.total || 0);
    renderFilterChips();
}

/* 套餐类型筛选项由前端从套餐筛选项接口读取 */
async function loadTypeOptions() {
    TYPE_ITEMS = await StudyPackage.fetchTypeOptions();
    renderTypeOptions();
    renderFilterChips();
}

async function loadVenueOptions() {
    const venueList = await api('package-catalog/venue-options');
    VENUE_ITEMS = (venueList || [])
        .filter(v => v && v.venueId !== null && v.venueId !== undefined)
        .map(v => ({
            id: String(v.venueId),
            name: v.venueName || ('门店 #' + v.venueId)
        }));
    VENUE_AREA_ITEMS = [];
    (venueList || []).forEach(v => {
        (v.venueAreaList || []).forEach(area => {
            if (!area || area.areaId === null || area.areaId === undefined) return;
            VENUE_AREA_ITEMS.push({
                venueId: String(v.venueId),
                areaId: area.areaId,
                areaName: area.areaName
            });
        });
    });
    setCount($('#statVenues'), VENUE_ITEMS.length);
    const venuePlaceholder = '搜索门店（共 ' + fmt.format(VENUE_ITEMS.length) + ' 家）';
    const venueSelect = $('#fVenue');
    if (venueSelect) venueSelect.setAttribute('data-combo-placeholder', venuePlaceholder);
    const venueInput = $('#fVenueInput');
    if (venueInput) venueInput.placeholder = venuePlaceholder;
    renderVenueOptions();
    renderListHint();
    renderVenueAreaOptions();
    renderFilterChips();
}

/* 门店筛选下拉：统一由 study-select 增强，选项随门店库刷新 */
function renderVenueOptions() {
    const sel = $('#fVenue');
    if (!sel) return;
    const current = sel.value;
    sel.innerHTML = '<option value="">全部门店</option>'
        + VENUE_ITEMS.map(v => '<option value="' + esc(v.id) + '">' + esc(v.name) + '</option>').join('');
    if (current && VENUE_ITEMS.some(v => v.id === current)) sel.value = current;
}

/* 筛选栏当前选中的门店（快捷下单需要门店 ID 与名称） */
function selectedFilterVenue() {
    const id = $('#fVenue').value;
    if (!id) return null;
    return VENUE_ITEMS.find(v => v.id === id)
        || {id: id, name: StudyFilter.selectedOptionText($('#fVenue'))};
}

/* 列表与筛选项共用的筛选条件 */
function currentFilterQuery() {
    return {
        venueId: $('#fVenue').value,
        venueAreaId: $('#fVenueArea').value,
        packageType: $('#fPackageType').value,
        onSale: $('#fOnSale').value,
        consumeUseNumDesc: $('#fDuration').value,
        packageName: $('#fPackageName').value.trim()
    };
}

/* 可用时长筛选项由后端接口从套餐库去重读取；筛选条件与列表查询一致，但不包含时长本身 */
async function loadDurationOptions() {
    const query = currentFilterQuery();
    delete query.consumeUseNumDesc;
    DURATION_ITEMS = await StudyPackage.fetchDurationOptions(query);
    const sel = $('#fDuration');
    if (!sel) return;
    const current = sel.value;
    sel.innerHTML = '<option value="">全部时长</option>'
        + DURATION_ITEMS.map(value => '<option value="' + esc(value) + '">' + esc(value) + '</option>').join('');
    if (current && DURATION_ITEMS.includes(current)) sel.value = current;
    renderFilterChips();
}

/* 座位区域筛选项：同名区域合并为一个选项，值用逗号连接多个门店下的区域 ID */
function renderVenueAreaOptions() {
    const groupMap = new Map();
    const venueId = $('#fVenue').value;
    const items = venueId
        ? VENUE_AREA_ITEMS.filter(item => item.venueId === venueId)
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
}

/* 列表操作区的快捷下单门店提示 */
function renderListHint() {
    const hint = $('#listHint');
    if (!hint) return;
    const venue = selectedFilterVenue();
    if (venue) {
        hint.innerHTML = '<span class="list-venue">'
            + '<svg viewBox="0 0 24 24" aria-hidden="true">'
            + '<path d="M12 21s7-5.6 7-12a7 7 0 1 0-14 0c0 6.4 7 12 7 12Z"/>'
            + '<circle cx="12" cy="9" r="2.4"/>'
            + '</svg>快捷下单门店 <b>' + esc(venue.name) + '</b></span>';
        return;
    }
    hint.textContent = '快捷下单前请先选择门店';
}

/* ===== 列表与分页 ===== */
function renderFilterChips() {
    if (list) list.filters.render();
}

list = StudyList.create({
    pageSize: DEFAULT_PAGE_SIZE,
    fetch: ({pageIndex, pageSize}) => api('package-catalog', {
        query: Object.assign({pageIndex, pageSize}, currentFilterQuery())
    }),
    skeleton: {
        columns: [
            {tdClass: 'col-id', label: '套餐 ID', sk: 'sk-id'},
            {tdClass: 'col-name', label: '套餐名称', sk: 'sk-name'},
            {tdClass: 'col-price', label: '售价', sk: 'sk-price'},
            {tdClass: 'col-duration', label: '可用时长', sk: 'sk-duration'},
            {tdClass: 'col-limit', label: '限购数量', sk: 'sk-limit'},
            {tdClass: 'col-price-hour', label: '每小时价格', sk: 'sk-price-hour'},
            {tdClass: 'col-type', label: '套餐类型', sk: 'sk-type'},
            {label: '上下架', sk: 'sk-tag'},
            {label: '在售', sk: 'sk-tag'},
            {tdClass: 'col-count', label: '门店数', sk: 'sk-count'},
            {tdClass: 'col-ops', label: '操作', sk: 'sk-ops'}
        ]
    },
    empty: {
        colspan: 11,
        title: '没有匹配的套餐',
        desc: '试试放宽筛选条件，或清除全部筛选。',
        icon: 'search'
    },
    renderRows: renderRows,
    onPager: ({total, pageIndex, pageSize}) => {
        $('#totalText').textContent = '共 ' + fmt.format(total) + ' 条';
        setCount($('#statFiltered'), total);
        const from = total ? (pageIndex - 1) * pageSize + 1 : 0;
        const to = Math.min(total, pageIndex * pageSize);
        $('#listRange').textContent = total
            ? '第 ' + fmt.format(from) + '–' + fmt.format(to) + ' 条 · 共 ' + fmt.format(total) + ' 条'
            : '暂无结果';
    },
    filters: {
        baseline: '展示全部套餐',
        beforeSearch: () => loadDurationOptions()
            .catch(e => toast('可用时长加载失败：' + e.message, false)),
        onChange: () => {
            renderListHint();
            renderVenueAreaOptions();
        },
        fields: [
            {
                key: 'venue',
                label: '门店',
                get: () => $('#fVenue').value,
                text: () => StudyFilter.selectedOptionText($('#fVenue')),
                clear: () => {
                    $('#fVenue').value = '';
                    renderListHint();
                    renderVenueAreaOptions();
                }
            },
            {
                key: 'area',
                selector: '#fVenueArea',
                label: '区域',
                text: () => StudyFilter.selectedOptionText($('#fVenueArea'))
            },
            {
                key: 'type',
                selector: '#fPackageType',
                label: '套餐类型',
                text: () => StudyFilter.selectedOptionText($('#fPackageType'))
            },
            {
                key: 'onSale',
                selector: '#fOnSale',
                label: '在售',
                text: () => StudyFilter.selectedOptionText($('#fOnSale'))
            },
            {key: 'duration', selector: '#fDuration', label: '可用时长'},
            {key: 'name', selector: '#fPackageName', label: '名称'}
        ]
    }
});

function renderRows(rows) {
    const tbody = $('#tbody');
    rowsById = new Map(rows.map(row => [String(row.packageId), row]));
    tbody.innerHTML = rows.map(row => {
        return '<tr>'
            + '<td class="mono col-id" data-label="套餐 ID"><span class="td-val">' + row.packageId + '</span></td>'
            + '<td class="pkg-name col-name" data-label="套餐名称"><span class="td-val">'
            + '<button type="button" class="pkg-link" data-detail="' + row.packageId + '" title="查看详情 · '
            + esc(dash(row.packageName)) + '">' + esc(dash(row.packageName)) + '</button></span></td>'
            + '<td class="col-price" data-label="售价"><span class="td-val">' + priceCell(row) + '</span></td>'
            + '<td class="col-duration" data-label="可用时长"><span class="td-val">' + StudyPackage.durationCell(row) + '</span></td>'
            + '<td class="col-limit" data-label="限购数量"><span class="td-val">' + StudyPackage.limitCell(row) + '</span></td>'
            + '<td class="col-price-hour" data-label="每小时价格"><span class="td-val">' + StudyPackage.priceHourCell(row) + '</span></td>'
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

/* 筛选条件变化后，先按同一组条件刷新可用时长筛选项，再查询列表 */
function applyFilters() {
    return loadDurationOptions()
        .catch(e => toast('可用时长加载失败：' + e.message, false))
        .then(() => list.search());
}

function reset() {
    $('#fVenue').value = '';
    $('#fVenueArea').value = '';
    $('#fPackageType').value = '';
    $('#fOnSale').value = '';
    $('#fDuration').value = '';
    $('#fPackageName').value = '';
    renderVenueAreaOptions();
    renderListHint();
    loadStats().catch(e => toast('统计加载失败：' + e.message, false));
    loadTypeOptions().catch(e => toast('类型加载失败：' + e.message, false));
    loadDurationOptions().catch(e => toast('可用时长加载失败：' + e.message, false));
    list.setPageSize(DEFAULT_PAGE_SIZE);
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
    return StudyPackage.clampQty($('#dQty').value);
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
    $('#dLimit').textContent = StudyPackage.limitText(detailRow);
    const priceHour = Number(detailRow.priceHour);
    if (Number.isFinite(priceHour) && priceHour > 0) {
        $('#dPriceHour').textContent = '约 ' + StudyPackage.formatPriceHour(priceHour) + ' / 小时';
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
    const filtered = needle
        ? detailVenues.filter(v => venueSearchText(v).includes(needle))
        : detailVenues;
    const scrollTop = listEl.scrollTop;
    $('#dVenueClear').hidden = !needle;
    if (!filtered.length) {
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
        listEl.innerHTML = filtered.map(v => {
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
    renderVenueMeta(needle, filtered.length);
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
    $('#dLimit').textContent = '—';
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

    /* 套餐类型与名称用于下单确认记录，缺失时后端仍按套餐 ID 正常下单 */
    const packageType = (detailLive && detailLive.packageType !== null && detailLive.packageType !== undefined)
        ? detailLive.packageType
        : (detailRow && detailRow.packageType);
    detailOrdering = true;
    const restore = setBusy($('#btnOrder'), '下单中…');
    try {
        const order = await StudyOrder.create({
            packageId: detailRow.packageId,
            venueId: detailVenueId,
            purchaseNum: qty,
            packageType: packageType,
            packageName: pkg.name
        });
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
    const venue = selectedFilterVenue();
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
        /* 套餐类型与名称用于下单确认记录，缺失时后端仍按套餐 ID 正常下单 */
        const order = await StudyOrder.create({
            packageId: packageId,
            venueId: venue.id,
            purchaseNum: qty,
            packageType: row.packageType,
            packageName: row.packageName
        });
        renderQuickOrderResult(order, pkgName, venue.name, qty, totalPrice);
        toast('下单成功，请在小程序中完成支付');
    } catch (e) {
        toast('下单失败：' + e.message, false);
    } finally {
        restore();
    }
}

/* ===== 批量生成 / 同步 ===== */
function refreshAfterTask() {
    loadStats().catch(() => {
    });
    loadTypeOptions().catch(() => {
    });
    loadVenueOptions().catch(() => {
    });
    loadDurationOptions().catch(() => {
    });
    list.load();
}

batch = StudyBatch.create({
    mask: '#batchMask',
    start: '#startPackageId',
    end: '#endPackageId',
    submitBtn: '#btnBatchSubmit',
    syncBtn: '#btnSync',
    noun: '套餐',
    startField: 'startPackageId',
    endField: 'endPackageId',
    batchApi: 'package-catalog/batch',
    syncApi: 'package-catalog/sync',
    confirmText: count => `本次将扫描 ${count} 个套餐 ID，任务在后台执行，确认继续？`,
    syncTitle: '同步新套餐',
    syncText: '将从库中最大套餐 ID 开始向上探测，同步上游新增套餐。任务在后台异步执行，确认继续？',
    refreshDelay: 2000,
    syncDelay: 2000,
    afterSubmit: refreshAfterTask,
    afterSync: refreshAfterTask
});

/* ===== 事件绑定 ===== */
$('#btnSearch').addEventListener('click', () => applyFilters());
$('#btnReset').addEventListener('click', reset);

$('#btnRefresh').addEventListener('click', () => {
    loadStats().catch(e => toast('统计加载失败：' + e.message, false));
    loadTypeOptions().catch(e => toast('类型加载失败：' + e.message, false));
    loadDurationOptions().catch(e => toast('可用时长加载失败：' + e.message, false));
    list.load();
});

$('#activeFilters').addEventListener('click', (e) => {
    const chip = e.target.closest('[data-chip]');
    if (chip) list.filters.clear(chip.dataset.chip);
});

/* 门店变化会影响座位区域选项与快捷下单提示 */
$('#fVenue').addEventListener('change', () => {
    renderVenueAreaOptions();
    renderListHint();
    applyFilters();
});
$('#fVenueArea').addEventListener('change', applyFilters);
$('#fDuration').addEventListener('change', () => list.search());

$('#fPackageType').addEventListener('change', applyFilters);
$('#fOnSale').addEventListener('change', applyFilters);

$('#fPackageName').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') applyFilters();
});

StudyPager.bind(list);

StudyList.bindTable(list, {
    onClear: reset,
    onClick: (e) => {
        const quickBtn = e.target.closest('[data-quick-order]');
        if (quickBtn) {
            quickOrder(quickBtn.dataset.quickOrder, quickBtn);
            return;
        }
        const detailBtn = e.target.closest('[data-detail]');
        if (detailBtn) openDetail(detailBtn.dataset.detail);
    }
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
    if ($('#batchMask').classList.contains('show')) batch.close();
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

StudyBatch.bind(batch);

/* 页头日期水印 */
(function initHero() {
    const d = new Date();
    const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    $('#heroDate').textContent = '自习室 · 运营';
    $('#heroDay').textContent = String(d.getMonth() + 1).padStart(2, '0') + '.' + String(d.getDate()).padStart(2, '0');
    $('#heroMonth').textContent = d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月 · ' + wd;
})();

StudyTokenGuard.ensure(() => {
    list.load();
    Promise.all([loadStats(), loadTypeOptions(), loadVenueOptions(), loadDurationOptions()]).catch((e) => {
        toast('初始化数据加载失败：' + e.message, false);
    });
});
