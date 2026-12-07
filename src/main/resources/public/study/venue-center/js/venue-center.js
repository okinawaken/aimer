/* 自习室 · 门店中心页面逻辑：地图、列表、筛选与分页均从后端门店库读取 */

const fmt = new Intl.NumberFormat('zh-CN');

/* 兼容 LocalDateTime 的 "T" 分隔与后端 yyyy-MM-dd HH:mm:ss 格式 */
function fmtTime(v) {
    if (!v) return '—';
    return String(v).replace('T', ' ').replace(/\.\d+$/, '');
}

/* 上游未返回坐标时数据库默认写入 0，0,0 不在地图范围内，按未定位处理 */
function hasCoord(row) {
    const lat = Number(row.venueLat);
    const lng = Number(row.venueLng);
    return Number.isFinite(lat) && Number.isFinite(lng) && !(lat === 0 && lng === 0);
}

function coordText(row) {
    return Number(row.venueLng).toFixed(6) + ',' + Number(row.venueLat).toFixed(6);
}

/* 高德地图坐标拾取：门店坐标来自小程序（GCJ-02），可直接用高德打开 */
function mapUrl(row) {
    return 'https://uri.amap.com/marker?position=' + encodeURIComponent(coordText(row))
        + '&name=' + encodeURIComponent(row.venueName || ('门店 #' + row.venueId))
        + '&coordinate=gaode&callnative=1';
}

/* 载入中的骨架行：保持表格高度稳定，并让翻页与筛选有明确反馈 */
function renderSkeleton(tbody) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'true');
    tbody.innerHTML = Array.from({length: 6}, () => `<tr class="skeleton-row">
  <td><span class="sk sk-id"></span></td>
  <td class="sk-name-cell"><span class="sk sk-name"></span></td>
  <td><span class="sk sk-address"></span></td>
  <td><span class="sk sk-distance"></span></td>
  <td><span class="sk sk-coord"></span></td>
  <td><span class="sk sk-coord"></span></td>
  <td><span class="sk sk-time"></span></td>
  <td><span class="sk sk-time"></span></td>
  <td class="status-cell"><span class="sk sk-tag"></span></td>
  <td><span class="sk sk-ops"></span></td>
</tr>`).join('');
}

/* 空结果：给出下一步动作，而不是一行灰字 */
function renderEmpty(tbody) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'false');
    tbody.innerHTML = `<tr class="is-empty-row"><td class="empty" colspan="9">
  <div class="tbl-empty">
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 21s7-5.6 7-12a7 7 0 1 0-14 0c0 6.4 7 12 7 12Z" fill="none" stroke="currentColor" stroke-width="1.5"/>
      <circle cx="12" cy="9" r="2.4" fill="none" stroke="currentColor" stroke-width="1.5"/>
    </svg>
    <p class="tbl-empty-title">没有匹配的门店</p>
    <p class="tbl-empty-desc">试试放宽筛选条件，或清除全部筛选后重新查看。</p>
    <button class="btn sm" type="button" data-clear-filters>清除筛选</button>
  </div>
</td></tr>`;
}

function renderError(tbody, msg) {
    tbody.classList.remove('is-fresh');
    tbody.setAttribute('aria-busy', 'false');
    tbody.innerHTML = `<tr class="is-empty-row"><td class="empty" colspan="9">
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
/* 当前页记录，用于概览里的本页与定位统计 */
let currentRows = [];

/* ===== 已选筛选条件 ===== */
function activeFilterChips() {
    const chips = [];
    const add = (key, label) => chips.push({key, label});
    const venueId = $('#fVenueId').value.trim();
    const venueName = $('#fVenueName').value.trim();
    const venueAddress = $('#fVenueAddress').value.trim();
    if (venueId) add('venueId', '门店 ID · ' + venueId);
    if (venueName) add('venueName', '名称 · ' + venueName);
    if (venueAddress) add('venueAddress', '地址 · ' + venueAddress);
    return chips;
}

function renderFilterChips() {
    StudyFilter.renderChips({
        chips: activeFilterChips(),
        baseline: '展示全部门店',
        togglePanel: true
    });
}

/* 点掉一个筛选标签：只清除该项，然后从第一页重新查询 */
function clearFilter(key) {
    pendingFocusVenueId = null;
    if (key === 'venueId') $('#fVenueId').value = '';
    else if (key === 'venueName') $('#fVenueName').value = '';
    else if (key === 'venueAddress') $('#fVenueAddress').value = '';
    search();
}

function clearAllFilters() {
    pendingFocusVenueId = null;
    StudyFilter.clearInputs(['#fVenueId', '#fVenueName', '#fVenueAddress']);
    search();
}

async function loadList() {
    const tbody = $('#tbody');
    renderFilterChips();
    renderSkeleton(tbody);
    try {
        const data = await api('venue', {
            query: {
                pageIndex,
                pageSize,
                venueId: $('#fVenueId').value.trim(),
                venueName: $('#fVenueName').value.trim(),
                venueAddress: $('#fVenueAddress').value.trim()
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
        currentRows = rows;
        renderRows(rows);
        renderSummary();
        renderPager();
        /* 从地图信息窗点「在列表查看」后，等筛选结果回来再定位到具体行 */
        if (pendingFocusVenueId) {
            const focusId = pendingFocusVenueId;
            pendingFocusVenueId = null;
            focusVenueRow(focusId, {scroll: true});
        }
    } catch (e) {
        currentRows = [];
        total = 0;
        pendingFocusVenueId = null;
        renderError(tbody, '加载失败：' + e.message);
        $('#totalText').textContent = '共 0 条';
        $('#kTotal').textContent = '0';
        $('#kPage').textContent = '0';
        $('#kLocated').textContent = '0';
        $('#kLocatedBar').style.transform = 'scaleX(0)';
        $('#kLocatedFoot').textContent = '加载失败';
        $('#kUpdated').textContent = '—';
        $('#kUpdatedFoot').textContent = '本页记录';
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
    tbody.setAttribute('aria-busy', 'false');
    tbody.innerHTML = rows.map(row => {
        const located = hasCoord(row);
        const lat = located ? Number(row.venueLat).toFixed(6) : '—';
        const lng = located ? Number(row.venueLng).toFixed(6) : '—';
        const storeName = row.venueName || ('门店 #' + row.venueId);
        const ops = located
            ? '<a class="btn sm map-link" href="' + esc(mapUrl(row)) + '" target="_blank"'
            + ' rel="noopener noreferrer" aria-label="在地图中查看 ' + esc(storeName) + '"'
            + ' title="在高德地图中查看">查看地图'
            + '<svg class="i" viewBox="0 0 24 24" aria-hidden="true">'
            + '<path d="M7 17 17 7M9 7h8v8" fill="none" stroke="currentColor" stroke-width="1.8"'
            + ' stroke-linecap="round" stroke-linejoin="round"/></svg></a>'
            : '<span class="muted">暂无坐标</span>';
        return `<tr data-venue-id="${esc(row.venueId)}">
  <td class="nw mono id-cell" data-label="门店 ID"><span class="td-val">${esc(dash(row.venueId))}</span></td>
  <td class="name-cell" data-label="门店名称"><span class="td-val">
    <span class="venue-name" title="${esc(dash(row.venueName))}">${esc(dash(row.venueName))}</span>
  </span></td>
  <td class="address-cell" data-label="门店地址"><span class="td-val">
    <span class="venue-address" title="${esc(dash(row.venueAddress))}">${esc(dash(row.venueAddress))}</span>
  </span></td>
  <td class="nw distance-cell" data-label="距我"><span class="td-val">${distanceCellHtml(row)}</span></td>
  <td class="nw coord-cell lat-cell" data-label="纬度"><span class="td-val">${lat}</span></td>
  <td class="nw coord-cell lng-cell" data-label="经度"><span class="td-val">${lng}</span></td>
  <td class="nw time-cell update-cell" data-label="更新时间"><span class="td-val">${esc(fmtTime(row.updateTime))}</span></td>
  <td class="nw time-cell create-cell" data-label="创建时间"><span class="td-val">${esc(fmtTime(row.createTime))}</span></td>
  <td class="nw status-cell" data-label="坐标"><span class="td-val">${located
            ? '<span class="tag ok">有坐标</span>'
            : '<span class="tag warn">待补坐标</span>'}</span></td>
  <td class="nw actions-cell" data-label="操作"><span class="td-val">
    <div class="row-actions">${ops}</div>
  </span></td>
</tr>`;
    }).join('');
    /* 重新触发载入动效：筛选、翻页后表体轻微上浮 */
    tbody.classList.remove('is-fresh');
    void tbody.offsetWidth;
    tbody.classList.add('is-fresh');
}

/* 概览：匹配总数、本页条数、本页定位覆盖与最近更新时间 */
function renderSummary() {
    const count = currentRows.length;
    const located = currentRows.filter(hasCoord).length;
    const rate = count ? Math.round(located / count * 100) : 0;
    const latest = currentRows.reduce((max, row) => {
        const time = row.updateTime ? String(row.updateTime).replace('T', ' ') : '';
        return time > max ? time : max;
    }, '');

    $('#kTotal').textContent = fmt.format(total);
    $('#kPage').textContent = count;
    $('#kLocated').textContent = located;
    $('#kLocatedBar').style.transform = 'scaleX(' + (count ? rate / 100 : 0) + ')';
    $('#kLocatedFoot').textContent = count
        ? (located === count ? '本页全部门店都有坐标' : '覆盖 ' + rate + '% · ' + (count - located) + ' 家待补坐标')
        : '暂无记录';
    $('#kUpdated').textContent = latest ? latest.slice(0, 10) : '—';
    $('#kUpdatedFoot').textContent = latest ? latest.slice(11, 16) + ' 更新' : '本页记录';
}

function renderPager() {
    const pageState = StudyPager.render({total, pageSize, pageIndex});
    pageIndex = pageState.pageIndex;
    $('#totalText').textContent = '共 ' + fmt.format(total) + ' 条';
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

/* 回到第一页重新加载 */
function reloadFirstPage() {
    pageIndex = 1;
    loadList();
}

/* ===== 门店地图与距离计算 ===== */
/* 后端一次返回全部门店；地图在同一张图上标出所有带坐标门店 */
let currentLocation = null;
let locating = false;
let venuesLoading = false;
/* loading | ready | error：决定地图空状态的文案 */
let venuesState = 'loading';
let venuesRequestId = 0;
let allVenues = [];
let pendingFocusVenueId = null;
let focusTimer = 0;

/* 高德地图：加载 JS API 后一次性标出全部带坐标门店，定位后补上我的位置 */
let amapPromise = null;
let nearbyMap = null;
let nearbyLocationMarker = null;
let nearbyStoreMarkers = [];
let nearbyInfoWindow = null;
let nearbyMapRenderId = 0;

/* 直线距离（Haversine） */
function haversineMeters(lat1, lng1, lat2, lng2) {
    const toRad = Math.PI / 180;
    const dLat = (lat2 - lat1) * toRad;
    const dLng = (lng2 - lng1) * toRad;
    const a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
        + Math.cos(lat1 * toRad) * Math.cos(lat2 * toRad) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
    return 2 * 6371008.8 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

/* 门店与当前位置的直线距离（米）；未定位或无坐标时返回 null */
function rowDistance(row) {
    if (!currentLocation || !hasCoord(row)) return null;
    return haversineMeters(currentLocation.lat, currentLocation.lng,
        Number(row.venueLat), Number(row.venueLng));
}

/* 带有效坐标的门店 */
function locatedVenues() {
    return allVenues.filter(hasCoord);
}

/* 最近门店的直线距离；未定位或无带坐标门店时返回 null */
function nearestDistanceMeters() {
    if (!currentLocation) return null;
    return locatedVenues().reduce((nearest, row) => {
        const meters = rowDistance(row);
        return nearest === null || meters < nearest ? meters : nearest;
    }, null);
}

/* 距离最近的带坐标门店 ID；未定位时返回 null */
function nearestVenueId() {
    if (!currentLocation) return null;
    let nearest = null;
    let nearestMeters = Infinity;
    locatedVenues().forEach(row => {
        const meters = rowDistance(row);
        if (meters !== null && meters < nearestMeters) {
            nearestMeters = meters;
            nearest = row.venueId;
        }
    });
    return nearest;
}

function fmtDistance(meters) {
    const value = Number(meters);
    if (!Number.isFinite(value) || value < 0) return '—';
    if (value < 1000) return Math.round(value) + ' m';
    const km = value / 1000;
    return (km >= 10 ? km.toFixed(0) : km.toFixed(1)) + ' km';
}

/* ===== 高德地图：标出全部带坐标门店 ===== */

/* 脚本只加载一次；Key 由后端配置接口下发，避免把密钥写死在页面里 */
function loadAmapScript(src) {
    return new Promise((resolve, reject) => {
        const existing = document.getElementById('amap-jsapi');
        if (existing) {
            if (window.AMap) {
                resolve();
                return;
            }
            existing.addEventListener('load', () => resolve(), {once: true});
            existing.addEventListener('error', () => reject(new Error('地图脚本加载失败')), {once: true});
            return;
        }
        const script = document.createElement('script');
        script.id = 'amap-jsapi';
        script.src = src;
        script.async = true;
        script.addEventListener('load', () => resolve(), {once: true});
        script.addEventListener('error', () => reject(new Error('地图脚本加载失败')), {once: true});
        document.head.appendChild(script);
    });
}

/* AMap 2.0 在创建地图时会替换 window.AMap 命名空间，
   缓存的引用可能丢失 Marker 等类；每次都读最新的 window.AMap */
function amapClassesReady() {
    const AMap = window.AMap;
    return !!AMap
        && typeof AMap.Map === 'function'
        && typeof AMap.Marker === 'function'
        && typeof AMap.InfoWindow === 'function';
}

function waitForAmap(timeoutMs) {
    return new Promise((resolve, reject) => {
        if (amapClassesReady()) {
            resolve(window.AMap);
            return;
        }
        const started = Date.now();
        const timer = setInterval(() => {
            if (amapClassesReady()) {
                clearInterval(timer);
                resolve(window.AMap);
            } else if (Date.now() - started > timeoutMs) {
                clearInterval(timer);
                reject(new Error('高德地图初始化超时'));
            }
        }, 50);
    });
}

function ensureAmap() {
    if (!amapPromise) {
        const load = window.AMap
            ? Promise.resolve()
            : api('venue/amap/config').then(config => {
                if (!config || !config.enabled) throw new Error('未配置高德地图 Key');
                if (config.securityCode) {
                    window._AMapSecurityConfig = {securityJsCode: config.securityCode};
                }
                return loadAmapScript('https://webapi.amap.com/maps?v=2.0&key=' + encodeURIComponent(config.webKey));
            });
        amapPromise = load.then(() => {
            if (!window.AMap) throw new Error('高德地图初始化失败');
            return waitForAmap(10000);
        }).catch(e => {
            amapPromise = null;
            throw e;
        });
    }
    return amapPromise;
}

let nearbyMapPromise = null;

function ensureNearbyMap() {
    if (nearbyMap) return Promise.resolve(nearbyMap);
    if (!nearbyMapPromise) {
        nearbyMapPromise = ensureAmap().then(() => {
            const AMap = window.AMap;
            if (!AMap || typeof AMap.Map !== 'function') throw new Error('高德地图初始化失败');
            if (!nearbyMap) {
                nearbyMap = new AMap.Map('nearbyMap', {
                    zoom: 11,
                    center: [121.4737, 31.2304],
                    viewMode: '2D',
                    resizeEnable: true
                });
            }
            return nearbyMap;
        }).catch(e => {
            nearbyMapPromise = null;
            throw e;
        });
    }
    return nearbyMapPromise;
}

function mapInfoHtml(row) {
    const name = row.venueName || ('门店 #' + row.venueId);
    const meters = rowDistance(row);
    const distance = meters === null ? '标记位置后显示距离' : '直线距离 ' + fmtDistance(meters);
    return '<div class="map-info">'
        + '<div class="map-info-name">' + esc(name) + '</div>'
        + '<div class="map-info-addr">' + esc(dash(row.venueAddress)) + '</div>'
        + '<div class="map-info-meta"><span>' + esc(distance) + '</span>'
        + '<span class="map-info-links">'
        + '<button type="button" class="map-info-jump" data-jump-venue="' + esc(row.venueId) + '">在列表查看</button>'
        + '<a href="' + esc(mapUrl(row)) + '" target="_blank" rel="noopener noreferrer">在高德打开</a>'
        + '</span></div>'
        + '</div>';
}

/* 取景保持市级缩放：定位后以我的位置为中心；未定位时以门店所在城市为中心，
   用坐标中位数抵抗个别异地门店 */
function applyMapView() {
    if (!nearbyMap) return;
    if (currentLocation) {
        nearbyMap.setZoomAndCenter(11, [currentLocation.lng, currentLocation.lat]);
        return;
    }
    const rows = locatedVenues();
    const center = [121.4737, 31.2304];
    if (rows.length) {
        const lats = rows.map(row => Number(row.venueLat)).sort((a, b) => a - b);
        const lngs = rows.map(row => Number(row.venueLng)).sort((a, b) => a - b);
        const mid = list => list[Math.floor(list.length / 2)];
        center[0] = mid(lngs);
        center[1] = mid(lats);
    }
    nearbyMap.setZoomAndCenter(11, center);
}

/* 只清标记，地图本身常驻，避免每次加载都重建画布 */
function removeNearbyMarkers() {
    if (!nearbyMap) return;
    if (nearbyStoreMarkers.length) nearbyMap.remove(nearbyStoreMarkers);
    if (nearbyLocationMarker) nearbyMap.remove(nearbyLocationMarker);
    if (nearbyInfoWindow) nearbyInfoWindow.close();
    nearbyStoreMarkers = [];
    nearbyLocationMarker = null;
}

function clearNearbyMap() {
    /* 让尚未完成的渲染失效，避免清空后又被旧请求重新标记 */
    nearbyMapRenderId++;
    removeNearbyMarkers();
}

/* 命名空间被替换时 Marker 会短暂缺失：等类回来再整批重画 */
function drawNearbyMarkers(stores, nearestId, renderId, attempt) {
    const n = attempt || 0;
    const AMap = window.AMap;
    if (AMap && typeof AMap.Marker === 'function' && typeof AMap.InfoWindow === 'function') {
        try {
            if (!nearbyInfoWindow) nearbyInfoWindow = new AMap.InfoWindow({offset: [0, -16]});
            if (currentLocation) {
                nearbyLocationMarker = new AMap.Marker({
                    position: [currentLocation.lng, currentLocation.lat],
                    content: '<span class="amap-me-dot"></span>',
                    anchor: 'center',
                    zIndex: 200,
                    title: '我的位置'
                });
            }
            nearbyStoreMarkers = stores.map(row => {
                const isNearest = nearestId !== null && Number(row.venueId) === Number(nearestId);
                const marker = new AMap.Marker({
                    position: [Number(row.venueLng), Number(row.venueLat)],
                    title: row.venueName || ('门店 #' + row.venueId),
                    content: '<span class="amap-store-dot' + (isNearest ? ' is-nearest' : '') + '"></span>',
                    anchor: 'center',
                    zIndex: isNearest ? 160 : 100
                });
                marker.__row = row;
                marker.on('click', () => {
                    nearbyInfoWindow.setContent(mapInfoHtml(row));
                    nearbyInfoWindow.open(nearbyMap, marker.getPosition());
                });
                return marker;
            });
            nearbyMap.add([nearbyLocationMarker].concat(nearbyStoreMarkers).filter(Boolean));
            applyMapView();
            return;
        } catch (e) {
            /* 半途被替换的命名空间：丢掉半成品，重试整批 */
            nearbyStoreMarkers = [];
            nearbyLocationMarker = null;
        }
    }
    if (n >= 100) {
        $('#nearbyMapWrap').hidden = true;
        $('#nearbyMapNote').hidden = false;
        $('#nearbyMapNoteText').textContent = '地图暂不可用：高德地图初始化超时。';
        return;
    }
    setTimeout(() => {
        if (renderId === nearbyMapRenderId) drawNearbyMarkers(stores, nearestId, renderId, n + 1);
    }, 50);
}

/* 全部门店一次性上图：每家门店一个标记，定位后补上我的位置并放大最近一家 */
function renderNearbyMap() {
    const wrap = $('#nearbyMapWrap');
    const note = $('#nearbyMapNote');
    const empty = $('#nearbyMapEmpty');
    const stores = locatedVenues();
    const nearestId = nearestVenueId();
    wrap.hidden = false;
    note.hidden = true;
    if (empty) {
        empty.hidden = stores.length > 0;
        empty.textContent = venuesState === 'loading'
            ? '正在加载门店…'
            : venuesState === 'error'
                ? '门店加载失败，可点击上方「重新加载」重试。'
                : '门店库中还没有带坐标的门店，补全坐标后会自动显示在地图上。';
    }
    $('#legendStoreCount').textContent = stores.length;
    const renderId = ++nearbyMapRenderId;
    ensureNearbyMap().then(() => {
        if (renderId !== nearbyMapRenderId) return;
        removeNearbyMarkers();
        drawNearbyMarkers(stores, nearestId, renderId, 0);
    }).catch(e => {
        if (renderId !== nearbyMapRenderId) return;
        wrap.hidden = true;
        note.hidden = false;
        $('#nearbyMapNoteText').textContent = '地图暂不可用：' + e.message + '。';
    });
}

/* 门店列表的「距我」列：未定位时保持破折号，定位后按当前坐标实时计算 */
function distanceCellHtml(row) {
    if (!currentLocation) {
        return '<span class="muted" title="标记位置后显示距离">—</span>';
    }
    const meters = rowDistance(row);
    if (!Number.isFinite(meters)) {
        return '<span class="muted">—</span>';
    }
    return '<span class="venue-distance">' + esc(fmtDistance(meters)) + '</span>';
}

function updateRowDistances() {
    const rowById = new Map(currentRows.map(row => [Number(row.venueId), row]));
    $$('#tbody tr[data-venue-id]').forEach(tr => {
        const row = rowById.get(Number(tr.dataset.venueId));
        const cell = tr.querySelector('.distance-cell .td-val');
        if (row && cell) cell.innerHTML = distanceCellHtml(row);
    });
}

function getPosition() {
    return new Promise((resolve, reject) => {
        navigator.geolocation.getCurrentPosition(resolve, reject, {
            enableHighAccuracy: true,
            timeout: 10000,
            maximumAge: 60000
        });
    });
}

function geoErrorMessage(error) {
    if (!error) return '定位失败，请重试。';
    if (error.code === 1) {
        return '定位权限被拒绝。请在浏览器中允许本站获取位置；非 HTTPS 地址下浏览器会禁用定位。';
    }
    if (error.code === 2) return '无法获取当前位置，请检查系统定位服务是否开启。';
    if (error.code === 3) return '定位超时，请重试。';
    return '定位失败：' + (error.message || '未知错误');
}

function setLocateStatus(text, isError, retry) {
    const status = $('#locateStatus');
    status.classList.toggle('is-error', !!isError);
    if (!text) {
        status.innerHTML = '';
        return;
    }
    if (isError) {
        status.innerHTML = '<svg class="i" viewBox="0 0 24 24" aria-hidden="true">'
            + '<circle cx="12" cy="12" r="8"/><path d="M12 8v5M12 16.2v.1"/></svg>'
            + '<span></span>'
            + (retry ? '<button class="btn sm" type="button" data-retry="' + esc(retry) + '">重试</button>' : '');
        status.querySelector('span').textContent = text;
        return;
    }
    status.textContent = text;
}

function renderLocation() {
    const hasLocation = !!currentLocation;
    $('#nearbyCard').classList.toggle('is-located', hasLocation);
    $('#btnLocateLabel').textContent = hasLocation ? '重新定位' : '标记我的位置';
    $('#btnClearLocation').hidden = !hasLocation;
    $('#nearbyHint').hidden = hasLocation;
    $('#nearbySub').textContent = hasLocation
        ? '地图已标出全部门店，点开标记可查看门店详情；位置只用于计算直线距离，不会保存。'
        : '地图标出全部门店，点开标记可查看门店详情；标记当前位置后显示直线距离。';
    renderNearbySummary();
    renderNearbyMap();
    updateRowDistances();
}

/**
 * 加载全部门店。后端一次返回所有门店，地图一次性标出全部带坐标门店；
 * 距离与最近门店由前端按当前位置实时计算。
 */
async function loadVenues() {
    venuesLoading = true;
    venuesState = 'loading';
    const requestId = ++venuesRequestId;
    allVenues = [];
    clearNearbyMap();
    renderNearbySummary();
    renderNearbyMap();
    setLocateStatus('正在加载门店…');
    try {
        const data = await api('venue/all');
        if (requestId !== venuesRequestId) return;
        venuesLoading = false;
        venuesState = 'ready';
        allVenues = Array.isArray(data) ? data : [];
        renderNearbySummary();
        renderNearbyMap();
        updateRowDistances();
        const locatedCount = locatedVenues().length;
        setLocateStatus(allVenues.length
            ? '已加载 ' + allVenues.length + ' 家门店'
            + (locatedCount ? '，其中 ' + locatedCount + ' 家带坐标。' : '，暂无带坐标门店。')
            : '门店库中还没有门店记录。');
    } catch (e) {
        if (requestId !== venuesRequestId) return;
        venuesLoading = false;
        venuesState = 'error';
        allVenues = [];
        clearNearbyMap();
        renderNearbySummary();
        renderNearbyMap();
        setLocateStatus('加载门店失败：' + e.message, true, 'venues');
    }
}

function renderNearbySummary() {
    if (venuesState === 'loading') {
        $('#nearbySummary').innerHTML = '<span class="nearby-meta">正在加载门店…</span>';
        return;
    }
    if (!currentLocation) {
        $('#nearbySummary').innerHTML =
            '<span class="tag ok">共 <b>' + allVenues.length + '</b> 家门店</span>'
            + '<span class="nearby-sep" aria-hidden="true"></span>'
            + '<span class="nearby-meta">其中 <b>' + locatedVenues().length + '</b> 家带坐标</span>'
            + '<span class="spacer"></span>'
            + '<span class="nearby-meta">标记位置后显示直线距离</span>';
        return;
    }
    const totalCount = allVenues.length;
    const locatedCount = locatedVenues().length;
    const accuracy = Number(currentLocation.accuracy);
    const accuracyText = Number.isFinite(accuracy) ? '精度 ±' + Math.round(accuracy) + ' m' : '精度未知';
    const lowAccuracy = Number.isFinite(accuracy) && accuracy > 100;
    const coords = currentLocation.lng.toFixed(6) + ', ' + currentLocation.lat.toFixed(6);
    const nearestMeters = nearestDistanceMeters();
    const nearestText = nearestMeters === null ? '—' : fmtDistance(nearestMeters);
    $('#nearbySummary').innerHTML =
        '<span class="tag ok">已定位</span>'
        + '<span class="nearby-meta' + (lowAccuracy ? ' is-low' : '') + '" title="浏览器返回的定位精度">'
        + esc(accuracyText) + (lowAccuracy ? '（较低）' : '') + '</span>'
        + '<span class="nearby-sep" aria-hidden="true"></span>'
        + '<span class="nearby-meta">最近门店 <b>' + esc(nearestText) + '</b></span>'
        + '<span class="nearby-sep" aria-hidden="true"></span>'
        + '<span class="nearby-meta"><b>' + locatedCount + '</b> / ' + totalCount + ' 家带坐标</span>'
        + '<span class="spacer"></span>'
        + '<span class="nearby-coords" title="' + esc(coords) + '">' + esc(coords) + '</span>'
        + '<button class="btn ghost sm nearby-copy-btn" type="button" data-copy-coords title="复制当前坐标">'
        + '<svg class="i" viewBox="0 0 24 24" aria-hidden="true"><rect x="9" y="9" width="11" height="11" rx="2"/>'
        + '<path d="M5 15V5a2 2 0 0 1 2-2h10"/></svg>复制坐标</button>';
}

/* 在下方门店列表里定位某家门店：当前页有就直接标出，没有就按门店 ID 重新查询 */
function showVenueInList(venueId) {
    const id = Number(venueId);
    if (!Number.isInteger(id) || id <= 0) return;
    if (currentRows.some(row => Number(row.venueId) === id)) {
        focusVenueRow(id, {scroll: true});
        return;
    }
    pendingFocusVenueId = id;
    $('#fVenueId').value = String(id);
    $('#fVenueName').value = '';
    $('#fVenueAddress').value = '';
    search();
}

function focusVenueRow(venueId, opts) {
    const row = $$('#tbody tr[data-venue-id]')
        .find(tr => Number(tr.dataset.venueId) === Number(venueId));
    if (!row) return;
    $$('#tbody tr.is-focused').forEach(tr => tr.classList.remove('is-focused'));
    row.classList.add('is-focused');
    row.setAttribute('tabindex', '-1');
    if (opts && opts.scroll) row.scrollIntoView({behavior: 'smooth', block: 'center'});
    row.focus({preventScroll: true});
    clearTimeout(focusTimer);
    focusTimer = setTimeout(() => row.classList.remove('is-focused'), 3200);
}

async function copyCoords() {
    if (!currentLocation) return;
    const text = currentLocation.lng.toFixed(6) + ', ' + currentLocation.lat.toFixed(6);
    try {
        if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(text);
        } else {
            const area = document.createElement('textarea');
            area.value = text;
            area.setAttribute('readonly', '');
            area.style.position = 'fixed';
            area.style.top = '-9999px';
            document.body.appendChild(area);
            area.select();
            document.execCommand('copy');
            area.remove();
        }
        toast('坐标已复制');
    } catch (e) {
        toast('复制失败，请手动选择坐标', false);
    }
}

/* auto 为 true 时是首次进页的自动定位：失败不弹红色错误条，只留一行提示 */
async function markLocation(opts) {
    const auto = !!(opts && opts.auto);
    if (locating) return;
    if (!navigator.geolocation) {
        setLocateStatus('当前浏览器不支持定位，请更换浏览器后重试。', !auto, 'locate');
        return;
    }
    locating = true;
    const btn = $('#btnLocate');
    btn.disabled = true;
    $('#btnLocateLabel').textContent = '定位中…';
    setLocateStatus('正在获取当前位置…');
    $('#nearbyHint').hidden = true;
    try {
        const position = await getPosition();
        currentLocation = {
            lng: position.coords.longitude,
            lat: position.coords.latitude,
            accuracy: position.coords.accuracy
        };
        renderLocation();
        if (!allVenues.length && !venuesLoading) {
            await loadVenues();
        }
        setLocateStatus(allVenues.length
            ? '已标出我的位置和 ' + locatedVenues().length + ' 家带坐标门店。'
            : '已标出我的位置；门店库中还没有门店记录。');
    } catch (e) {
        if (auto) {
            /* 首次进页被拒绝或超时：恢复提示，不打断浏览 */
            $('#nearbyHint').hidden = false;
            setLocateStatus(geoErrorMessage(e));
        } else {
            setLocateStatus(geoErrorMessage(e), true, 'locate');
        }
    } finally {
        locating = false;
        btn.disabled = false;
        $('#btnLocateLabel').textContent = currentLocation ? '重新定位' : '标记我的位置';
    }
}

function clearLocation() {
    currentLocation = null;
    renderLocation();
    setLocateStatus(allVenues.length
        ? '已加载 ' + allVenues.length + ' 家门店，其中 ' + locatedVenues().length + ' 家带坐标。'
        : '');
    $('#btnLocate').focus();
}

/* ===== 批量生成门店 ===== */
let batchLastFocus = null;

function openBatch() {
    batchLastFocus = document.activeElement;
    $('#startVenueId').value = '';
    $('#endVenueId').value = '';
    $('#batchMask').classList.add('show');
    $('#startVenueId').focus();
}

function closeBatch() {
    $('#batchMask').classList.remove('show');
    if (batchLastFocus && typeof batchLastFocus.focus === 'function') {
        batchLastFocus.focus();
    }
    batchLastFocus = null;
}

async function submitBatch() {
    const startVenueId = Number($('#startVenueId').value);
    const endVenueId = Number($('#endVenueId').value);
    if (!Number.isInteger(startVenueId) || startVenueId < 1) return toast('请填写正确的起始门店 ID', false);
    if (!Number.isInteger(endVenueId) || endVenueId < 1) return toast('请填写正确的结束门店 ID', false);
    if (endVenueId < startVenueId) return toast('结束门店 ID 不能小于起始门店 ID', false);

    const count = endVenueId - startVenueId + 1;
    if (count > 200 && typeof window.studyConfirm === 'function') {
        const ok = await window.studyConfirm(`本次将扫描 ${count} 个门店 ID，任务在后台执行，确认继续？`, {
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
        await api('venue/batch', {method: 'POST', body: {startVenueId, endVenueId}});
        toast('任务已提交，正在后台生成');
        closeBatch();
        setTimeout(() => {
            loadList();
            loadVenues();
        }, 2000);
    } catch (e) {
        toast('提交失败：' + e.message, false);
    } finally {
        btn.disabled = false;
        btn.textContent = label;
    }
}

/* ===== 主动同步新增门店 ===== */
async function syncNewVenues() {
    if (typeof window.studyConfirm === 'function') {
        const ok = await window.studyConfirm('将从库中最大门店 ID 开始向上探测，同步上游新增门店。任务在后台异步执行，确认继续？', {
            title: '同步新门店',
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
        await api('venue/sync', {method: 'POST'});
        toast('同步任务已提交，正在后台执行');
        setTimeout(() => {
            loadList();
            loadVenues();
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
$('#btnSearch').addEventListener('click', search);
$('#btnReset').addEventListener('click', clearAllFilters);
$('#btnRefresh').addEventListener('click', loadList);
$('#btnLocate').addEventListener('click', markLocation);
$('#btnClearLocation').addEventListener('click', clearLocation);

/* 地图信息窗里的「在列表查看」：定位到下方门店表格对应行 */
$('#nearbyMap').addEventListener('click', e => {
    const jump = e.target.closest('[data-jump-venue]');
    if (!jump) return;
    if (nearbyInfoWindow) nearbyInfoWindow.close();
    showVenueInList(jump.dataset.jumpVenue);
});
$('#nearbySummary').addEventListener('click', e => {
    if (e.target.closest('[data-copy-coords]')) copyCoords();
});
$('#nearbyMapNote').addEventListener('click', e => {
    if (e.target.closest('[data-retry-map]')) renderNearbyMap();
});
$('#locateStatus').addEventListener('click', e => {
    const btn = e.target.closest('[data-retry]');
    if (!btn) return;
    if (btn.dataset.retry === 'venues') loadVenues();
    else markLocation();
});

$('#activeFilters').addEventListener('click', e => {
    const chip = e.target.closest('[data-chip]');
    if (chip) clearFilter(chip.dataset.chip);
});

['#fVenueId', '#fVenueName', '#fVenueAddress'].forEach(selector => {
    $(selector).addEventListener('keydown', e => {
        if (e.key === 'Enter') search();
    });
});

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
});

$('#btnSync').addEventListener('click', syncNewVenues);
$('#btnBatch').addEventListener('click', openBatch);
$('#btnBatchCancel').addEventListener('click', closeBatch);
$('#btnBatchSubmit').addEventListener('click', submitBatch);
$('#batchMask').addEventListener('click', e => {
    if (e.target === $('#batchMask')) closeBatch();
});
/* 弹窗内 Tab 循环，焦点不落到遮罩后的列表 */
$('#batchMask').addEventListener('keydown', e => {
    if (e.key !== 'Tab') return;
    const items = $$('#batchMask input:not([disabled]), #batchMask button:not([disabled])')
        .filter(el => el.offsetWidth > 0);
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
document.addEventListener('keydown', e => {
    if (e.key === 'Escape' && $('#batchMask').classList.contains('show')) closeBatch();
});

/* 页头日期水印 */
(function initHero() {
    const d = new Date();
    const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    $('#heroDay').textContent = String(d.getMonth() + 1).padStart(2, '0') + '.' + String(d.getDate()).padStart(2, '0');
    $('#heroMonth').textContent = d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月 · ' + wd;
})();

StudyTokenGuard.ensure(() => {
    loadList();
    loadVenues();
    /* 首次进页就请求定位：地图取景中心落在我的位置 */
    markLocation({auto: true});
});
