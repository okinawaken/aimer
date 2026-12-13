/* 自习室 · 运营看板页面逻辑 */

function setEmpty(tbodyId, colspan, text) {
    $('#' + tbodyId).innerHTML = `<tr><td class="empty" colspan="${colspan}">${esc(text)}</td></tr>`;
}

function setError(tbodyId, colspan, msg) {
    $('#' + tbodyId).innerHTML = `<tr><td class="empty" colspan="${colspan}"><span class="err-line">${esc(msg)}</span></td></tr>`;
}

/* 按钮忙碌态：返回还原函数 */
/* ========================= 时间与统计助手 ========================= */

const WD = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
const pad = n => String(n).padStart(2, '0');

function dateKey(d) {
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

function todayKey() {
    return dateKey(new Date());
}

function parseDateKey(s) {
    if (!s) return null;
    const m = String(s).match(/(\d{4})[.\-/](\d{1,2})[.\-/](\d{1,2})/);
    if (!m) return null;
    const d = new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
    return isNaN(d.getTime()) ? null : d;
}

function parseDT(s) {
    if (!s) return null;
    const str = String(s).trim();
    let m = str.match(/(\d{4})[.\-/](\d{1,2})[.\-/](\d{1,2})[ T](\d{1,2}):(\d{2})(?::(\d{2}))?/);
    if (m) return new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]), Number(m[4]), Number(m[5]), Number(m[6] || 0));
    m = str.match(/^(\d{1,2}):(\d{2})(?::(\d{2}))?$/);
    if (m) {
        const d = new Date();
        d.setHours(Number(m[1]), Number(m[2]), Number(m[3] || 0), 0);
        return d;
    }
    return null;
}

function parseStudyMinuteStr(s) {
    const str = String(s == null ? '' : s);
    const h = str.match(/(\d+)\s*小时/);
    const m = str.match(/(\d+)\s*分/);
    return (h ? Number(h[1]) * 60 : 0) + (m ? Number(m[1]) : 0);
}

function recordMinutes(r) {
    const inM = StudyFormat.minutesOfTime(r.signInTimeStr);
    if (inM == null) return parseStudyMinuteStr(r.studyMinuteStr);
    let outM = StudyFormat.minutesOfTime(r.signOutTimeStr);
    if (outM == null) {
        const d = parseDateKey(r.signDateStr);
        if (d && dateKey(d) === todayKey()) {
            const now = new Date();
            outM = now.getHours() * 60 + now.getMinutes();
            if (outM < inM) outM += 1440;
        } else {
            return parseStudyMinuteStr(r.studyMinuteStr);
        }
    }
    let diff = outM - inM;
    if (diff < 0) diff += 1440;
    return Math.max(0, Math.min(diff, 1440));
}

function fmtMinutes(min) {
    const m = Math.max(0, Math.round(min || 0));
    const h = Math.floor(m / 60);
    const r = m % 60;
    if (!h) return `${r} 分钟`;
    return r ? `${h} 小时 ${r} 分` : `${h} 小时`;
}

/* ========================= 状态 ========================= */

let statsMemo = null;
const state = {
    user: null,
    detail: null,
    fee: null,
    seat: null,
    seatError: '',
    signs: [],
    reserves: [],
    packages: [],
    orders: [],
    venueId: null,
    seatVenueName: '',
    venueOptions: [],
    range: 14
};

/* /sign/list 只返回最近一批记录，/sign/list/more 用于继续补齐历史，最多补 20 页避免无限请求 */
const SIGN_MORE_MAX_PAGES = 20;

/* 看板概览只展示最近一批，避免历史订单与记录把页面拉得很长；可逐块展开查看全部 */
const DASH_PAGE = 8;
const expanded = {packages: false, orders: false, reserves: false, signs: false};

/* 上游有效期形如「2027年01月25日」，概览卡里转成紧凑的 2027-01-25，避免被省略号截断 */
function fmtCompactDate(v) {
    if (!v) return '';
    const m = String(v).match(/(\d{4})\D+(\d{1,2})\D+(\d{1,2})/);
    return m ? `${m[1]}-${pad(m[2])}-${pad(m[3])}` : String(v);
}

function renderMore(boxId, key, total, unit, targetId) {
    const box = $('#' + boxId);
    if (!box) return;
    if (total <= DASH_PAGE) {
        box.hidden = true;
        box.innerHTML = '';
        return;
    }
    const open = !!expanded[key];
    const shown = open ? total : Math.min(DASH_PAGE, total);
    box.hidden = false;
    box.innerHTML = `<span class="muted">${open ? `已显示全部 ${total} ${unit}` : `显示最近 ${shown} ${unit}，共 ${total} ${unit}`}</span>
        <button class="btn sm" type="button" data-expand="${key}" aria-expanded="${open}" aria-controls="${targetId}">${open ? '收起' : '展开全部'}</button>`;
}

function signRecordKey(r) {
    if (!r) return '';
    if (r.id !== null && r.id !== undefined) return 'id:' + r.id;
    return ['date:' + (r.signDateStr || ''), 'in:' + (r.signInTimeStr || ''),
        'venue:' + ((r.venue && r.venue.id) || ''), 'seat:' + ((r.venueAreaSeat && r.venueAreaSeat.seatNumber) || '')].join('|');
}

function stats() {
    if (!statsMemo) statsMemo = computeStats();
    return statsMemo;
}

function computeStats() {
    const byDay = new Map();
    const byVenue = new Map();
    const startHours = new Map();
    let lastDate = null;
    let totalMinutes = 0;
    let sessionCount = 0;
    let maxSession = 0;
    let maxSessionDate = null;
    let monthSigns = 0;
    const now = new Date();
    for (const r of state.signs) {
        const d = parseDateKey(r.signDateStr);
        if (!d) continue;
        const k = dateKey(d);
        const mins = recordMinutes(r);
        byDay.set(k, (byDay.get(k) || 0) + mins);
        if (!lastDate || d > lastDate) lastDate = d;
        totalMinutes += mins;
        sessionCount += 1;
        if (mins > maxSession) {
            maxSession = mins;
            maxSessionDate = d;
        }
        if (d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth()) monthSigns += 1;
        const vName = (r.venue && r.venue.venueName) || '未知门店';
        const vb = byVenue.get(vName) || {count: 0, minutes: 0};
        vb.count += 1;
        vb.minutes += mins;
        byVenue.set(vName, vb);
        const st = StudyFormat.minutesOfTime(r.signInTimeStr);
        if (st != null) {
            const hh = Math.floor(st / 60);
            startHours.set(hh, (startHours.get(hh) || 0) + 1);
        }
    }
    return {
        byDay,
        byVenue,
        startHours,
        lastDate,
        streak: computeStreak(byDay),
        longestStreak: longestStreak(byDay),
        totalMinutes,
        sessionCount,
        maxSession,
        maxSessionDate,
        monthSigns,
        weekday: weekdayStats(byDay)
    };
}

/* 历史最长连续学习：按已学习日期排序后找最长的连续日序列 */
function longestStreak(byDay) {
    const days = Array.from(byDay.keys())
        .map(k => parseDateKey(k))
        .filter(Boolean)
        .sort((a, b) => a - b);
    let best = 0;
    let run = 0;
    let prev = null;
    for (const d of days) {
        if (prev && Math.round((d - prev) / 86400000) === 1) run += 1;
        else run = 1;
        if (run > best) best = run;
        prev = d;
    }
    return best;
}

/* 每个星期几（周一为 0）的活跃日累计与活跃日均时长 */
function weekdayStats(byDay) {
    const arr = Array.from({length: 7}, () => ({total: 0, days: 0, avg: 0}));
    for (const [k, mins] of byDay) {
        const d = parseDateKey(k);
        if (!d) continue;
        const wd = (d.getDay() + 6) % 7;
        arr[wd].total += mins;
        if (mins > 0) arr[wd].days += 1;
    }
    arr.forEach(x => {
        x.avg = x.days ? x.total / x.days : 0;
    });
    return arr;
}

/* 本周从周一开始；上周为前一个完整的周 */
function startOfWeek(date) {
    const d = new Date(date);
    d.setHours(0, 0, 0, 0);
    const dow = (d.getDay() + 6) % 7;
    d.setDate(d.getDate() - dow);
    return d;
}

function addDays(date, n) {
    const d = new Date(date);
    d.setDate(d.getDate() + n);
    return d;
}

/* 统计 [from, to) 区间的学习分钟数与活跃天数 */
function sumRange(byDay, from, to) {
    let total = 0;
    let days = 0;
    for (const [k, mins] of byDay) {
        const d = parseDateKey(k);
        if (!d) continue;
        if (d >= from && d < to) {
            total += mins;
            if (mins > 0) days += 1;
        }
    }
    return {total, days};
}

function weekStats(st) {
    const thisStart = startOfWeek(new Date());
    const lastStart = addDays(thisStart, -7);
    return {
        thisWeek: sumRange(st.byDay, thisStart, addDays(thisStart, 7)),
        lastWeek: sumRange(st.byDay, lastStart, thisStart)
    };
}

function yesterdayKey() {
    const d = new Date();
    d.setDate(d.getDate() - 1);
    return dateKey(d);
}

/* 签到开始时段的六段划分，与小程序使用习惯一致 */
const HOUR_BUCKETS = [
    {label: '凌晨', range: '0–5', from: 0, to: 5},
    {label: '早晨', range: '6–8', from: 6, to: 8},
    {label: '上午', range: '9–11', from: 9, to: 11},
    {label: '中午', range: '12–13', from: 12, to: 13},
    {label: '下午', range: '14–17', from: 14, to: 17},
    {label: '晚间', range: '18–23', from: 18, to: 23}
];

function hourBuckets(startHours) {
    return HOUR_BUCKETS.map(b => {
        let count = 0;
        for (let h = b.from; h <= b.to; h++) count += startHours.get(h) || 0;
        return {...b, count};
    });
}

function computeStreak(byDay) {
    let streak = 0;
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    if (!byDay.has(dateKey(d))) d.setDate(d.getDate() - 1);
    while (byDay.has(dateKey(d))) {
        streak += 1;
        d.setDate(d.getDate() - 1);
    }
    return streak;
}

function seatEntries() {
    const s = state.seat;
    if (!s) return [];
    if (Array.isArray(s.userSignInfoList) && s.userSignInfoList.length) return s.userSignInfoList;
    return s.userSign ? [s.userSign] : [];
}

function isInSeatNow() {
    if (state.seat && Number(state.seat.hasSeat) === 1) return true;
    return !!(state.fee && Number(state.fee.userSignId) > 0);
}

/* ========================= 渲染：页头 ========================= */

function renderAvatar(u) {
    const av = $('#heroAvatar');
    if (!av) return;
    if (u && u.headImg) {
        av.style.backgroundImage = `url("${encodeURI(u.headImg).replace(/"/g, '%22')}")`;
        av.classList.add('has-img');
        av.textContent = '';
    } else {
        av.style.backgroundImage = '';
        av.classList.remove('has-img');
        av.textContent = ((u && (u.nickName || u.userName)) || '').slice(0, 1) || '—';
    }
}

function renderHero() {
    const u = state.user || {};
    const detail = state.detail || {};
    const now = new Date();
    const hour = now.getHours();
    const greet = hour < 5 ? '夜深了' : hour < 11 ? '早上好' : hour < 14 ? '中午好' : hour < 18 ? '下午好' : '晚上好';
    const name = u.nickName || u.userName || '自习同学';

    $('#heroGreeting').textContent = state.user ? `${greet}，${name}` : '运营看板';
    StudyHero.init({title: '运营看板'});

    if (state.user) {
        $('#heroStudy').textContent = u.studyTotalTimeStr || '—';
        const last = stats().lastDate;
        $('#heroLast').textContent = last ? `最近学习 ${dateKey(last).replace(/-/g, '.')}` : '暂无学习记录';

        const inSeat = isInSeatNow();
        const s = seatEntries()[0];
        let sub;
        if (inSeat) {
            const si = (s && s.seatInfo) || {};
            const venueName = (s && s.venue && s.venue.venueName) || state.seatVenueName || '';
            const bits = [venueName, si.areaName, si.seatNumber].filter(Boolean);
            sub = bits.length ? `正在 ${bits.join(' · ')} 自习` : '正在自习中';
        } else if (state.seatError) {
            sub = '实时在座状态暂不可用，可稍后刷新';
        } else {
            sub = '此刻未在座，签到后开始记录本次学习';
        }
        $('#heroSub').textContent = sub;

        const tags = [];
        tags.push(inSeat ? '<span class="tag ok">在座</span>' : '<span class="tag pause">未在座</span>');
        if (detail.memberCardNo) tags.push(`<span class="tag">会员卡 ${esc(detail.memberCardNo)}</span>`);
        if (u.mobile) tags.push(`<span class="tag">${esc(StudyIdentity.maskMobile(u.mobile))}</span>`);
        if (state.fee && Number(state.fee.hasOwnFee) === 1) tags.push('<span class="tag err">待结清费用</span>');
        $('#heroTags').innerHTML = tags.join('');
    }
    renderAvatar(u);
    renderHeroSpark(stats());
}

/* 页头迷你柱：近 14 天每日学习时长，给累计数字一个即时的节奏感 */
function renderHeroSpark(st) {
    const box = $('#heroSpark');
    const bars = $('#heroSparkBars');
    if (!box || !bars) return;
    const series = buildSeries(14);
    const vals = series.map(d => st.byDay.get(dateKey(d)) || 0);
    if (!vals.some(v => v > 0)) {
        box.hidden = true;
        bars.innerHTML = '';
        return;
    }
    const max = Math.max(1, ...vals);
    bars.innerHTML = series.map((d, i) => {
        const v = vals[i];
        const h = v ? Math.max(3, Math.round(v / max * 22)) : 2;
        const label = `${pad(d.getMonth() + 1)}.${pad(d.getDate())} · ${v ? fmtMinutes(v) : '未学习'}`;
        return `<span class="hero-spark-bar${v ? ' on' : ''}" style="height:${h}px" title="${esc(label)}"></span>`;
    }).join('');
    box.hidden = false;
}

function renderKpis() {
    const u = state.user || {};
    const st = stats();
    $('#kSignTotal').textContent = dash(u.signTotalNum);
    $('#kStudyDays').textContent = st.byDay.size;
    $('#kStreak').textContent = st.streak || 0;
    const usable = state.packages.filter(p => Number(p.canUsePay) === 1).length;
    $('#kPackages').textContent = usable;
    $('#kPending').textContent = state.reserves.filter(isPendingReserve).length;
    const today = st.byDay.get(todayKey()) || 0;
    $('#kToday').textContent = today ? fmtMinutes(today) : '0 分钟';

    /* 指标下方的一行背景信息：本月次数、本周天数、历史纪录与最近安排 */
    $('#kSignSub').textContent = st.monthSigns ? `本月 ${st.monthSigns} 次` : '本月暂无签到';

    const week = weekStats(st);
    $('#kStudyDaysSub').textContent = week.thisWeek.days ? `本周 ${week.thisWeek.days} 天` : '本周尚未学习';

    $('#kStreakSub').textContent = st.longestStreak ? `历史最长 ${st.longestStreak} 天` : '尚未开始';

    $('#kPackagesSub').textContent = packageSummaryText();

    const p = nextPendingReserve();
    $('#kPendingSub').textContent = p ? `最近 ${reserveShort(p)}` : '暂无待签到';

    const yest = st.byDay.get(yesterdayKey()) || 0;
    const diff = today - yest;
    const todaySub = $('#kTodaySub');
    if (diff === 0) {
        todaySub.textContent = yest ? '与昨日持平' : '昨日无记录';
    } else {
        todaySub.innerHTML = `<span class="${diff > 0 ? 'up' : 'down'}">${diff > 0 ? '↑' : '↓'} ${fmtMinutes(Math.abs(diff))}</span> 较昨日`;
    }
}

/* 套餐剩余总时长与 7 天内到期的数量，指标与卡片头共用 */
function packageTotals() {
    const now = Date.now();
    const soon = now + 7 * 86400000;
    let remain = 0;
    let expiring = 0;
    for (const p of state.packages) {
        remain += parseStudyMinuteStr(p.restTimeStr);
        const exp = parseDateKey(p.useExpiryDate);
        if (exp && exp.getTime() >= now - 86400000 && exp.getTime() <= soon) expiring += 1;
    }
    return {remain, expiring};
}

/* 套餐到期提示：优先提醒 7 天内到期的套餐，否则给出可扣费数量 */
function packageSummaryText() {
    const list = state.packages;
    if (!list.length) return '暂无已购套餐';
    const {expiring} = packageTotals();
    if (expiring) return `7 天内到期 ${expiring} 个`;
    const usable = list.filter(p => Number(p.canUsePay) === 1).length;
    return usable ? `${usable} 个可扣费` : '暂无可用套餐';
}

function reserveShort(r) {
    const d = parseDateKey(r.reserveDateStr);
    const date = d ? `${d.getMonth() + 1}月${d.getDate()}日` : (r.reserveDateStr || '');
    const time = StudyFormat.hhmm(r.reserveTimeStr);
    return `${date}${time ? ' ' + time : ''}`.trim();
}

/* ========================= 渲染：当前自习与接下来 ========================= */

function renderSession() {
    const box = $('#sessionBody');
    const s = state.seat;
    const fee = state.fee;

    if (state.seatError && !s) {
        if (fee && Number(fee.userSignId) > 0) {
            box.innerHTML = `<div class="empty-state">
                <div class="t">正在自习</div>
                <div class="d">${state.seatVenueName ? `当前门店：${esc(state.seatVenueName)}。` : ''}签到 ID ${esc(fee.userSignId)}，实时座位信息暂不可用。</div>
                <a class="btn" href="#/tpl/study/sign" data-tpl="study/sign">查看签到详情</a>
            </div>`;
        } else {
            box.innerHTML = `<div class="empty-state">
                <div class="t">实时在座状态暂不可用</div>
                <div class="d">${esc(state.seatError)}</div>
                <button class="btn" data-retry="seat" type="button">重新读取</button>
            </div>`;
        }
        return;
    }
    if (!s) {
        box.innerHTML = '<div class="loading">读取在座状态…</div>';
        return;
    }

    const hasSeat = isInSeatNow();
    const entries = seatEntries();
    if (!hasSeat) {
        box.innerHTML = `<div class="empty-state">
            <div class="t">此刻未在座</div>
            <div class="d">签到后这里会显示座位、已学时长与预计签退时间。</div>
            <a class="btn primary" href="#/tpl/study/sign" data-tpl="study/sign">去签到</a>
        </div>`;
        return;
    }
    if (!entries.length) {
        box.innerHTML = `<div class="empty-state">
            <div class="t">正在自习</div>
            <div class="d">${state.seatVenueName ? `当前门店：${esc(state.seatVenueName)}。` : ''}已检测到在座记录，座位与时长详情暂不可用。</div>
            <a class="btn" href="#/tpl/study/sign" data-tpl="study/sign">查看签到详情</a>
        </div>`;
        return;
    }

    const e = entries[0];
    const si = e.seatInfo || {};
    const seatNo = si.seatNumber || '—';
    const area = si.areaName || '';
    const venueName = (e.venue && e.venue.venueName) || state.seatVenueName || '';
    const start = parseDT(si.signInTimeStr || e.signInTimeStr);
    const expect = parseDT(e.signOutExpectTimeStr);
    const elapsed = start ? Math.max(0, Math.round((Date.now() - start.getTime()) / 60000)) : null;
    let pct = null;
    if (start && expect) {
        const total = (expect.getTime() - start.getTime()) / 60000;
        if (total > 0) pct = Math.max(0, Math.min(100, Math.round((elapsed || 0) / total * 100)));
    }
    const overdue = !!(expect && expect.getTime() < Date.now());
    const facts = [
        ['预计签退', StudyFormat.hhmm(e.signOutExpectTimeStr) || '—'],
        ['结算套餐', e.packageName || '—'],
        ['剩余时长', e.restTimeStr || '—']
    ];
    const extra = entries.slice(1).map(x => {
        const xi = x.seatInfo || {};
        return `<div class="row"><span><span class="seat-no">${esc(xi.seatNumber || '—')}</span> ${esc(xi.areaName || '')}</span><span>${esc(StudyFormat.hhmm(x.signOutExpectTimeStr) || '—')}</span></div>`;
    }).join('');

    box.innerHTML = `
        <div class="session-main">
            <div>
                <div class="session-cap">座位</div>
                <div class="session-seat">
                    ${area ? `<span class="area">${esc(area)}</span>` : ''}
                    <span class="no">${esc(seatNo)}</span>
                </div>
                <div class="session-meta">
                    <span class="session-venue"><span class="k">当前门店</span>${esc(venueName || '—')}</span>
                    ${(si.signInTimeStr || e.signInTimeStr) ? `<span class="session-signin">签到 ${esc(StudyFormat.hhmm(si.signInTimeStr || e.signInTimeStr))}</span>` : ''}
                </div>
            </div>
            <div class="session-elapsed">
                <div class="session-cap">已学</div>
                <div class="n">${elapsed != null ? fmtMinutes(elapsed) : '—'}</div>
            </div>
        </div>
        <div class="session-facts">
            ${facts.map(([k, v]) => `<div><span class="k">${esc(k)}</span><span class="v">${esc(v)}</span></div>`).join('')}
        </div>
        ${pct != null ? `<div class="progress">
            <div class="progress-head"><span>${overdue ? '已超过预计签退' : '本次预约进度'}</span><b>${pct}%</b></div>
            <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
        </div>` : ''}
        ${extra ? `<div class="session-extra">${extra}</div>` : ''}`;
}

function renderNext() {
    const box = $('#nextBody');
    const s = state.seat;
    const fee = state.fee;
    if (!s && !state.seatError) {
        box.innerHTML = '<div class="loading">读取预约…</div>';
        return;
    }
    const owed = fee && Number(fee.hasOwnFee) === 1
        ? '<div class="fee-alert">当前有未结清费用，签退时会一并结算。</div>' : '';
    const n = s && s.nextReserveInfo;

    if (!n) {
        const p = nextPendingReserve();
        if (p) {
            const d = parseDateKey(p.reserveDateStr);
            const week = p.reserveWeekStr || (d ? WD[d.getDay()] : '');
            const place = [p.venueName, p.areaName, p.seatNumber].filter(Boolean).join(' · ');
            box.innerHTML = `
                <div class="next-main">
                    <div class="session-cap">下一笔预约</div>
                    <div class="next-date">${esc(p.reserveDateStr || '—')}</div>
                    <div class="next-time">${esc(p.reserveTimeStr || '')}${week ? ` · ${esc(week)}` : ''}</div>
                    <div class="next-desc">${esc(place || '到达预约时段后可直接签到入座。')}</div>
                </div>${owed}`;
            return;
        }
        box.innerHTML = `<div class="empty-state">
            <div class="t">暂无待签到预约</div>
            <div class="d">可以到门店扫码入座，或提前创建自动预约任务。</div>
            <a class="btn" href="#/tpl/study/auto-reserve" data-tpl="study/auto-reserve">管理自动预约</a>
        </div>${owed}`;
        return;
    }
    const date = n.reserveDateStr || '—';
    const d = parseDateKey(date);
    const week = d ? WD[d.getDay()] : '';
    box.innerHTML = `
        <div class="next-main">
            <div class="session-cap">下一笔预约</div>
            <div class="next-date">${esc(date)}</div>
            <div class="next-time">${esc(n.reserveTimeStr || '')}${week ? ` · ${esc(week)}` : ''}</div>
            <div class="next-desc">${esc(n.reserveDesc || '到达预约时段后可直接签到入座。')}</div>
        </div>${owed}`;
}

/* 签到接口未返回下一笔预约时，从我的预约里取最近一条待签到记录 */
function nextPendingReserve() {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return state.reserves
        .filter(isPendingReserve)
        .map(r => ({r, d: parseDateKey(r.reserveDateStr)}))
        .filter(x => x.d && x.d >= today)
        .sort((a, b) => a.d - b.d)
        .map(x => x.r)[0] || null;
}

/* ========================= 渲染：图表 ========================= */

function buildSeries(days) {
    const end = new Date();
    end.setHours(0, 0, 0, 0);
    const out = [];
    for (let i = days - 1; i >= 0; i--) {
        const d = new Date(end);
        d.setDate(end.getDate() - i);
        out.push(d);
    }
    return out;
}

function peakHour(map) {
    let bestH = null;
    let best = 0;
    for (const [h, c] of map) {
        if (c > best) {
            best = c;
            bestH = h;
        }
    }
    return bestH == null ? '' : `${pad(bestH)}:00–${pad((bestH + 1) % 24)}:00`;
}

function renderRhythm(st) {
    const days = state.range;
    const series = buildSeries(days);
    const vals = series.map(d => st.byDay.get(dateKey(d)) || 0);
    const max = Math.max(1, ...vals);
    const total = vals.reduce((a, b) => a + b, 0);
    const active = vals.filter(v => v > 0).length;
    const peak = peakHour(st.startHours);
    const avg = total / days;

    $('#rhythmCap').textContent = `近 ${days} 天`;
    $('#rhythmTotal').textContent = fmtMinutes(total);
    $('#rhythmActive').textContent = `${active} 天`;
    $('#rhythmAvg').textContent = active ? fmtMinutes(Math.round(total / active)) : '—';
    $('#rhythmPeak').textContent = peak || '—';

    const avgFrac = Math.min(1, avg / max);
    const plot = $('#rhythmChart');
    plot.innerHTML = `<div class="chart-legend"><span class="avg-dash"></span>日均（含未学）${fmtMinutes(Math.round(avg))}</div>
        <div class="chart-plot">
        <div class="chart-avg" style="bottom:calc(20px + (100% - 20px) * ${avgFrac.toFixed(4)})"></div>
        ${series.map((d, i) => {
        const v = vals[i];
        const h = v ? Math.max(4, Math.round(v / max * 100)) : 0;
        const label = `${pad(d.getMonth() + 1)}.${pad(d.getDate())} ${WD[d.getDay()]}`;
        const showLab = days <= 14 || i % 3 === 0;
        const frac = v ? v / max : 0;
        const val = v
            ? `<span class="chart-val" style="bottom:calc(20px + (100% - 20px) * ${frac.toFixed(4)} + 5px)">${fmtMinutes(v)}</span>`
            : '';
        return `<div class="chart-col" title="${esc(label)} · ${v ? fmtMinutes(v) : '未学习'}">
                ${val}
                <div class="chart-bar${v ? '' : ' zero'}" style="height:${v ? h + '%' : '2px'}"></div>
                <span class="chart-lab">${showLab ? d.getDate() : ''}</span>
            </div>`;
    }).join('')}
    </div>`;
    plot.setAttribute('aria-label', `近 ${days} 天每日学习时长柱状图，累计 ${fmtMinutes(total)}，日均 ${fmtMinutes(Math.round(avg))}`);
}

function heatLevel(v) {
    if (!v) return 0;
    if (v <= 30) return 1;
    if (v <= 60) return 2;
    if (v <= 120) return 3;
    return 4;
}

function renderHeat(st) {
    const end = new Date();
    end.setHours(0, 0, 0, 0);
    const start = new Date(end);
    start.setDate(end.getDate() - 111);
    const dow = (start.getDay() + 6) % 7;
    start.setDate(start.getDate() - dow);

    const cells = [];
    const cur = new Date(start);
    while (cur <= end) {
        const k = dateKey(cur);
        cells.push({k, v: st.byDay.get(k) || 0});
        cur.setDate(cur.getDate() + 1);
    }
    const cols = [];
    for (let i = 0; i < cells.length; i += 7) cols.push(cells.slice(i, i + 7));
    const weeks = cols.length;
    const monthKey = dateKey(end).slice(0, 7);
    let monthDays = 0;
    let monthMinutes = 0;
    st.byDay.forEach((mins, k) => {
        if (k.startsWith(monthKey) && mins > 0) {
            monthDays += 1;
            monthMinutes += mins;
        }
    });
    const html = cols.map(col => `<div class="heat-col">${col.map(c => {
        const lv = heatLevel(c.v);
        const label = `${c.k} ${c.v ? fmtMinutes(c.v) : '未学习'}`;
        return `<span class="hm-cell l${lv}" title="${label}" aria-label="${label}"></span>`;
    }).join('')}</div>`).join('');

    $('#heatWrap').innerHTML = `
        <div class="heat-scroll">
            <div class="heat" role="img" aria-label="近 ${weeks} 周学习日历">${html}</div>
        </div>
        <div class="heat-stats">
            <div><span class="k">本月学习</span><span class="v">${monthDays} 天</span></div>
            <div><span class="k">本月累计</span><span class="v">${fmtMinutes(monthMinutes)}</span></div>
        </div>
        <div class="heat-foot">
            <span class="muted">近 ${weeks} 周 · 共学习 ${st.byDay.size} 天</span>
            <span class="heat-legend" aria-hidden="true">
                <span>少</span>
                <i class="hm-cell l0"></i><i class="hm-cell l1"></i><i class="hm-cell l2"></i><i class="hm-cell l3"></i><i class="hm-cell l4"></i>
                <span>多</span>
            </span>
        </div>`;
    $('#heatCap').textContent = `近 ${weeks} 周`;
}

function renderVenue(st) {
    const arr = Array.from(st.byVenue.entries())
        .map(([name, v]) => ({name, ...v}))
        .sort((a, b) => b.minutes - a.minutes)
        .slice(0, 6);
    $('#venueCap').textContent = arr.length ? `${st.byVenue.size} 家门店` : '';
    if (!arr.length) {
        $('#venueBars').innerHTML = '<div class="pkg-empty">暂无门店记录</div>';
        return;
    }
    const max = Math.max(1, ...arr.map(a => a.minutes));
    $('#venueBars').innerHTML = arr.map((a, i) => `
        <div class="vb-row">
            <div class="vb-top">
                <span class="vb-name"><span class="vb-rank">${i + 1}</span>${esc(a.name)}</span>
                <span class="vb-val">${a.count} 次 · ${fmtMinutes(a.minutes)}</span>
            </div>
            <div class="vb-track"><div class="vb-fill" style="width:${Math.max(4, Math.round(a.minutes / max * 100))}%"></div></div>
        </div>`).join('');
}

function renderCharts() {
    const st = stats();
    renderRhythm(st);
    renderHeat(st);
    renderVenue(st);
    renderProfile(st);
}

/* ---------- 学习画像：单次时长、周对比与时段 / 周内分布 ---------- */

function renderProfile(st) {
    const avg = st.sessionCount ? Math.round(st.totalMinutes / st.sessionCount) : 0;
    $('#insAvg').textContent = st.sessionCount ? fmtMinutes(avg) : '—';
    $('#insAvgSub').textContent = st.sessionCount ? `共 ${st.sessionCount} 次签到` : '暂无签到记录';

    $('#insMax').textContent = st.maxSession ? fmtMinutes(st.maxSession) : '—';
    $('#insMaxSub').textContent = st.maxSessionDate ? dateKey(st.maxSessionDate).replace(/-/g, '.') : '—';

    const week = weekStats(st);
    $('#insWeek').textContent = week.thisWeek.total ? fmtMinutes(week.thisWeek.total) : '0 分钟';
    const wd = week.thisWeek.total - week.lastWeek.total;
    const wsub = $('#insWeekSub');
    if (wd === 0) {
        wsub.textContent = week.lastWeek.total ? '与上周持平' : '上周无记录';
    } else {
        wsub.innerHTML = `<span class="${wd > 0 ? 'up' : 'down'}">${wd > 0 ? '↑' : '↓'} ${fmtMinutes(Math.abs(wd))}</span> 较上周`;
    }

    $('#insStreak').textContent = st.longestStreak ? `${st.longestStreak} 天` : '—';
    $('#insStreakSub').textContent = st.streak ? `当前连续 ${st.streak} 天` : '当前已中断';

    renderHourBars(st);
    renderWeekdayChart(st);
}

function renderHourBars(st) {
    const box = $('#hourBars');
    const buckets = hourBuckets(st.startHours);
    const total = buckets.reduce((s, b) => s + b.count, 0);
    if (!total) {
        box.innerHTML = '<div class="pkg-empty">暂无签到记录</div>';
        return;
    }
    const max = Math.max(1, ...buckets.map(b => b.count));
    const peak = buckets.reduce((a, b) => (b.count > a.count ? b : a), buckets[0]);
    box.innerHTML = buckets.map(b => {
        const width = Math.round(b.count / max * 100);
        const share = Math.round(b.count / total * 100);
        return `<div class="hbar-row${b === peak ? ' is-peak' : ''}">
            <span class="hbar-lab">${b.label}</span>
            <span class="hbar-range">${b.range} 时</span>
            <span class="hbar-track"><span class="hbar-fill" style="width:${width}%"></span></span>
            <span class="hbar-val">${b.count} 次 · ${share}%</span>
        </div>`;
    }).join('');
}

function renderWeekdayChart(st) {
    const box = $('#weekdayChart');
    const names = ['一', '二', '三', '四', '五', '六', '日'];
    const arr = st.weekday;
    if (!arr.some(x => x.days > 0)) {
        box.innerHTML = '<div class="pkg-empty">暂无签到记录</div>';
        $('#weekdayFoot').textContent = '';
        return;
    }
    const max = Math.max(1, ...arr.map(x => x.avg));
    const peakIdx = arr.reduce((best, x, i) => (x.avg > arr[best].avg ? i : best), 0);
    box.innerHTML = arr.map((x, i) => {
        const h = x.avg ? Math.max(4, Math.round(x.avg / max * 100)) : 2;
        const label = `周${names[i]} · 活跃 ${x.days} 天${x.avg ? ' · 日均 ' + fmtMinutes(Math.round(x.avg)) : ''}`;
        return `<div class="wd-col${i === peakIdx && x.avg > 0 ? ' is-peak' : ''}" title="${esc(label)}">
            <span class="wd-barwrap"><span class="wd-bar${x.avg ? '' : ' zero'}" style="height:${h}%"></span></span>
            <span class="wd-lab">${names[i]}</span>
        </div>`;
    }).join('');
    const peak = arr[peakIdx];
    $('#weekdayFoot').textContent = peak.avg
        ? `最常学习：周${names[peakIdx]} · 活跃日均 ${fmtMinutes(Math.round(peak.avg))}`
        : '';
    box.setAttribute('aria-label', `每个星期几的平均学习时长，最常学习周${names[peakIdx]}`);
}

/* ========================= 渲染：套餐与表格 ========================= */

/* 预约状态枚举：与后端 StudyRoomUserReserveStatusEnum 保持一致 */
const RESERVE_STATUS = {
    PENDING_SIGN: '待签到',
    SIGNED: '已签到',
    CANCELLED: '已取消',
    NO_SHOW_CANCELLED: '爽约系统取消'
};
const RESERVE_STATUS_LIST = Object.values(RESERVE_STATUS);

function reserveStatusOf(r) {
    return String((r && r.reserveStatusDesc) || '').trim();
}

function isPendingReserve(r) {
    return reserveStatusOf(r) === RESERVE_STATUS.PENDING_SIGN;
}

function isCancelledReserve(r) {
    const status = reserveStatusOf(r);
    return status === RESERVE_STATUS.CANCELLED || status === RESERVE_STATUS.NO_SHOW_CANCELLED;
}

/* 未选状态时默认不展示已取消（含爽约系统取消），与下拉默认项文案一致 */
function filteredReserves() {
    const status = $('#reserveStatus').value;
    return status
        ? state.reserves.filter(r => reserveStatusOf(r) === status)
        : state.reserves.filter(r => !isCancelledReserve(r));
}

function renderPackages() {
    const list = state.packages;
    $('#pkgCount').textContent = list.length ? `${list.length} 个` : '';
    renderPackageSummary();
    if (!list.length) {
        $('#pkgGrid').innerHTML = '<div class="pkg-empty">暂无已购套餐</div>';
        renderMore('pkgMore', 'packages', 0, '个', 'pkgGrid');
        return;
    }
    const shown = expanded.packages ? list : list.slice(0, DASH_PAGE);
    $('#pkgGrid').innerHTML = shown.map(p => {
        const status = p.showStatusDesc;
        const tag = status ? `<span class="tag ${StudyOrder.statusClass(status)}">${esc(status)}</span>` : '';
        const name = dash(p.packageName);
        const expiry = fmtCompactDate(p.useExpiryDate);
        return `<article class="pkg-mini">
            <div class="pkg-mini-top">
                <div class="pkg-mini-name" title="${esc(name)}">${esc(name)}</div>
                ${tag}
            </div>
            <div class="pkg-mini-meta">
                <div><span class="k">剩余次数</span><span class="v">${esc(dash(p.restNum))}</span></div>
                <div><span class="k">剩余时长</span><span class="v">${esc(dash(p.restTimeStr))}</span></div>
                <div class="pkg-mini-expiry"><span class="k">有效期至</span><span class="v">${esc(dash(expiry))}</span></div>
            </div>
        </article>`;
    }).join('');
    renderMore('pkgMore', 'packages', list.length, '个', 'pkgGrid');
}

/* 套餐卡片头上方的汇总：剩余总时长与临期数量 */
function renderPackageSummary() {
    const el = $('#pkgSummary');
    if (!el) return;
    const list = state.packages;
    if (!list.length) {
        el.textContent = '';
        return;
    }
    const {remain, expiring} = packageTotals();
    const bits = [];
    if (remain > 0) bits.push(`剩余 ${fmtMinutes(remain)}`);
    if (expiring) bits.push(`${expiring} 个 7 天内到期`);
    el.textContent = bits.join(' · ');
}

function renderOrders() {
    const list = state.orders;
    $('#orderCount').textContent = list.length ? `${list.length} 笔` : '';
    renderOrderSummary();
    if (!list.length) {
        $('#orderGrid').innerHTML = '<div class="pkg-empty">暂无订单</div>';
        renderMore('orderMore', 'orders', 0, '笔', 'orderGrid');
        return;
    }
    const shown = expanded.orders ? list : list.slice(0, DASH_PAGE);
    $('#orderGrid').innerHTML = shown.map(o =>
        StudyOrder.cardHtml(o, {className: 'pkg-card order-card'})
    ).join('');
    renderMore('orderMore', 'orders', list.length, '笔', 'orderGrid');
}

/* 订单卡片头上方的汇总：已支付订单的实付与优惠合计 */
function renderOrderSummary() {
    const el = $('#orderSummary');
    if (!el) return;
    const paid = state.orders.filter(o => StudyOrder.statusClass(o.payStateStr) === 'ok');
    if (!paid.length) {
        el.textContent = '';
        return;
    }
    const total = paid.reduce((s, o) => s + Number(o.payRealMoney || 0), 0);
    const discount = paid.reduce((s, o) => s + Number(o.discountPrice || 0), 0);
    const bits = [`累计实付 ${StudyFormat.money(total)}`];
    if (discount > 0) bits.push(`已优惠 ${StudyFormat.money(discount)}`);
    el.textContent = bits.join(' · ');
}

function renderReserveTable() {
    const list = filteredReserves();
    $('#reserveCount').textContent = list.length ? `${list.length} 条` : '';
    if (!list.length) {
        setEmpty('tbReserve', 6, $('#reserveStatus').value ? `暂无${$('#reserveStatus').value}预约` : '暂无预约');
        renderMore('reserveMore', 'reserves', 0, '条', 'tbReserve');
        return;
    }
    const shown = expanded.reserves ? list : list.slice(0, DASH_PAGE);
    $('#tbReserve').innerHTML = shown.map(r => {
        const seatParts = [];
        if (r.areaName) seatParts.push(`<span class="muted">${esc(r.areaName)}</span>`);
        if (r.seatNumber) seatParts.push(`<span class="seat-no">${esc(r.seatNumber)}</span>`);
        /* 只对「待签到」展示取消；上游 canCancel=0 时同样隐藏（如临近开始已不可取消） */
        const cancelFlag = r.canCancel;
        const showCancel = isPendingReserve(r)
            && (cancelFlag === null || cancelFlag === undefined || Number(cancelFlag) === 1);
        return `<tr>
            <td class="nw" data-label="日期"><span class="td-val">${esc(dash(r.reserveDateStr))}<span class="muted"> ${esc(r.reserveWeekStr || '')}</span></span></td>
            <td data-label="门店"><span class="td-val">${esc(dash(r.venueName))}</span></td>
            <td class="nw" data-label="座位"><span class="td-val">${seatParts.length ? seatParts.join(' / ') : '—'}</span></td>
            <td class="nw" data-label="时段"><span class="td-val">${esc(dash(r.reserveTimeStr))}</span></td>
            <td class="nw" data-label="状态"><span class="td-val"><span class="tag ${StudyOrder.statusClass(r.reserveStatusDesc)}">${esc(dash(r.reserveStatusDesc))}</span></span></td>
            <td class="nw ta-right" data-label="操作"><span class="td-val">${showCancel
            ? `<button class="btn sm danger" data-cancel="${esc(r.id)}" type="button">取消预约</button>`
            : '<span class="muted">—</span>'}</span></td>
        </tr>`;
    }).join('');
    renderMore('reserveMore', 'reserves', list.length, '条', 'tbReserve');
}

function renderSignTable() {
    const all = state.signs;
    $('#signCount').textContent = all.length ? `${all.length} 条` : '';
    if (!all.length) {
        setEmpty('tbSign', 7, '暂无签到记录');
        renderMore('signMore', 'signs', 0, '条', 'tbSign');
        return;
    }
    const shown = expanded.signs ? all : all.slice(0, DASH_PAGE);
    $('#tbSign').innerHTML = shown.map(r => {
        const vas = r.venueAreaSeat || {};
        const seatParts = [];
        if (vas.areaName) seatParts.push(`<span class="muted">${esc(vas.areaName)}</span>`);
        if (vas.seatNumber) seatParts.push(`<span class="seat-no">${esc(vas.seatNumber)}</span>`);
        const out = r.signOutTimeStr ? esc(r.signOutTimeStr) : '<span class="tag warn">在座中</span>';
        const pay = Number(r.hasPayed) === 1
            ? '<span class="tag ok">已扣费</span>'
            : '<span class="tag pause">未扣费</span>';
        return `<tr>
            <td class="nw" data-label="日期"><span class="td-val">${esc(dash(String(r.signDateStr || '').replace(/\./g, '-')))}</span></td>
            <td data-label="门店"><span class="td-val">${esc(dash(r.venue && r.venue.venueName))}</span></td>
            <td class="nw" data-label="座位"><span class="td-val">${seatParts.length ? seatParts.join(' / ') : '—'}</span></td>
            <td class="nw" data-label="签到"><span class="td-val">${esc(dash(r.signInTimeStr))}</span></td>
            <td class="nw" data-label="签退"><span class="td-val">${out}</span></td>
            <td class="nw" data-label="时长"><span class="td-val">${esc(dash(r.studyMinuteStr))}</span></td>
            <td class="nw" data-label="扣费"><span class="td-val">${pay}</span></td>
        </tr>`;
    }).join('');
    renderMore('signMore', 'signs', all.length, '条', 'tbSign');
}

/* ========================= 数据加载 ========================= */

/* 预约状态筛选项由本地枚举渲染，与后端 StudyRoomUserReserveStatusEnum 保持一致 */
function initReserveStatusOptions() {
    const sel = $('#reserveStatus');
    const existing = new Set(Array.from(sel.options).map(o => o.value));
    RESERVE_STATUS_LIST.forEach(status => {
        if (existing.has(status)) return;
        const o = document.createElement('option');
        o.value = status;
        o.textContent = status;
        sel.appendChild(o);
    });
}

async function loadProfile() {
    const [u, detail, fee] = await Promise.allSettled([
        api('user/index'),
        api('user/detail'),
        api('user/fee')
    ]);
    state.user = u.status === 'fulfilled' ? u.value : null;
    state.detail = detail.status === 'fulfilled' ? detail.value : null;
    state.fee = fee.status === 'fulfilled' ? fee.value : null;
    renderHero();
    renderSession();
    renderNext();
}

async function loadSeat() {
    try {
        let venue = null;
        try {
            const sel = await api('venue/reserve/select');
            state.venueOptions = (sel && sel.venueList) || [];
            venue = state.venueOptions[0] || null;
        } catch (e) {
            state.venueOptions = [];
            venue = null;
        }
        let lng = venue && venue.venueLng;
        let lat = venue && venue.venueLat;
        const vid = venue && venue.id != null ? venue.id : null;
        if (venue && (lng == null || lat == null)) {
            const d = await api('venue/reserve/detail', {query: {venueId: venue.id}}).catch(() => null);
            if (d) {
                lng = d.venueLng;
                lat = d.venueLat;
            }
        }
        if (vid != null) state.venueId = vid;
        if (lng == null || lat == null) {
            state.seat = null;
            state.seatError = '未获取到门店坐标，实时在座信息暂不可用';
            state.seatVenueName = '';
        } else {
            const info = await api('sign/index', {query: {currentLng: lng, currentLat: lat, venueId: vid}});
            state.seat = info || null;
            state.seatError = info ? '' : '未获取到签到信息';
            const signList = info && Array.isArray(info.userSignInfoList) ? info.userSignInfoList : [];
            const firstSign = (info && info.userSign) || signList[0] || null;
            const seatVenueId = (info && info.seatCurrent && info.seatCurrent.venueId)
                || (firstSign && firstSign.venueId)
                || (firstSign && firstSign.venue && firstSign.venue.id)
                || null;
            if (seatVenueId != null) state.venueId = seatVenueId;
            /* 在座信息不直接带门店名：先从响应里的门店列表与门店下拉里按 ID 找 */
            const venueCandidates = [
                firstSign && firstSign.venue,
                info && info.venueNearest,
                ...(info && Array.isArray(info.venueNearestList) ? info.venueNearestList : []),
                ...state.venueOptions
            ].filter(Boolean);
            const matchedVenue = seatVenueId == null ? null
                : venueCandidates.find(v => String(v.id) === String(seatVenueId));
            state.seatVenueName = (matchedVenue && matchedVenue.venueName)
                || (firstSign && firstSign.venue && firstSign.venue.venueName)
                || '';
            if (!state.seatVenueName && seatVenueId != null) {
                const d = await api('venue/reserve/detail', {query: {venueId: seatVenueId}}).catch(() => null);
                state.seatVenueName = (d && d.venueName) || '';
            }
        }
    } catch (e) {
        state.seat = null;
        state.seatError = e.message;
        state.seatVenueName = '';
    }
    renderSession();
    renderNext();
    renderHero();
}

async function loadSigns() {
    try {
        const data = await api('user/sign/list', {query: {id: 0}});
        const list = (data && data.list) || [];
        const seen = new Set(list.map(signRecordKey));
        /* 首屏接口只返回最近 N 条，继续调用 /more 补齐历史，学习天数、日历与门店统计才完整 */
        for (let page = 0; page < SIGN_MORE_MAX_PAGES; page++) {
            const more = await api('user/sign/list/more').catch(() => null);
            const rows = (more && more.list) || [];
            const fresh = rows.filter(r => !seen.has(signRecordKey(r)));
            if (!fresh.length) break;
            fresh.forEach(r => seen.add(signRecordKey(r)));
            list.push(...fresh);
        }
        state.signs = list;
        renderSignTable();
    } catch (e) {
        state.signs = [];
        $('#signCount').textContent = '';
        setError('tbSign', 7, '签到记录加载失败：' + e.message);
    }
    statsMemo = null;
    renderCharts();
    renderKpis();
    renderHero();
}

async function loadReserves() {
    try {
        const data = await api('reserve/user/list');
        state.reserves = (data && data.list) || [];
        renderReserveTable();
    } catch (e) {
        state.reserves = [];
        $('#reserveCount').textContent = '';
        setError('tbReserve', 6, '预约加载失败：' + e.message);
    }
    renderKpis();
    renderNext();
}

async function loadPackages() {
    try {
        const data = await api('package/user/package/list');
        state.packages = (data && data.list) || [];
        renderPackages();
    } catch (e) {
        state.packages = [];
        $('#pkgCount').textContent = '';
        $('#pkgGrid').innerHTML = `<div class="pkg-empty err-line">套餐加载失败：${esc(e.message)}</div>`;
    }
    renderKpis();
}

async function loadOrders() {
    try {
        const data = await api('order/user/list');
        state.orders = (data && data.list) || [];
        renderOrders();
    } catch (e) {
        state.orders = [];
        $('#orderCount').textContent = '';
        $('#orderGrid').innerHTML = `<div class="pkg-empty err-line">订单加载失败：${esc(e.message)}</div>`;
    }
}

async function loadAll() {
    const btn = $('#btnRefreshAll');
    if (btn.disabled) return;
    const label = $('.btn-label', btn);
    btn.disabled = true;
    btn.classList.add('is-busy');
    label.textContent = '刷新中…';
    try {
        await Promise.allSettled([loadProfile(), loadSeat(), loadSigns(), loadReserves(), loadPackages(), loadOrders()]);
    } finally {
        btn.disabled = false;
        btn.classList.remove('is-busy');
        label.textContent = '刷新数据';
    }
}

/* ========================= 交互 ========================= */

async function cancelReserve(userReserveId, btn) {
    const restore = setBusy(btn, '取消中…');
    try {
        const tip = await api('reserve/user/cancel/tip', {query: {userReserveId}});
        const tipDesc = (tip && tip.tipDesc) || '确认取消该预约？';
        if (!(await studyConfirm(tipDesc, {title: '取消预约', okText: '确认取消', danger: true}))) return;
        await api('reserve/user/cancel', {method: 'POST', body: {userReserveId: Number(userReserveId)}});
        toast('预约已取消');
        loadReserves();
    } catch (e) {
        toast('取消失败：' + e.message, false);
    } finally {
        restore();
    }
}

const REFRESH = {
    seat: () => loadSeat(),
    sign: () => loadSigns(),
    reserve: () => loadReserves(),
    packages: () => loadPackages(),
    orders: () => loadOrders()
};

$$('[data-refresh]').forEach(btn => {
    btn.addEventListener('click', () => {
        const fn = REFRESH[btn.dataset.refresh];
        if (!fn) return;
        const restore = setBusy(btn, '…');
        Promise.resolve(fn()).finally(restore);
    });
});

$$('.seg-btn').forEach(btn => {
    btn.addEventListener('click', () => {
        const range = Number(btn.dataset.range) || 14;
        if (range === state.range) return;
        state.range = range;
        $$('.seg-btn').forEach(b => b.classList.toggle('is-on', b === btn));
        renderRhythm(stats());
    });
});

$('#btnRefreshAll').addEventListener('click', loadAll);
$('#reserveStatus').addEventListener('change', () => {
    expanded.reserves = false;
    loadReserves();
});
document.addEventListener('click', e => {
    const btn = e.target.closest('[data-expand]');
    if (!btn) return;
    const key = btn.dataset.expand;
    if (!(key in expanded)) return;
    expanded[key] = !expanded[key];
    if (key === 'packages') renderPackages();
    else if (key === 'orders') renderOrders();
    else if (key === 'reserves') renderReserveTable();
    else if (key === 'signs') renderSignTable();
});
$('#tbReserve').addEventListener('click', e => {
    const btn = e.target.closest('[data-cancel]');
    if (btn) cancelReserve(btn.dataset.cancel, btn);
});
$('#sessionBody').addEventListener('click', e => {
    if (e.target.closest('[data-retry]')) loadSeat();
});

StudyTokenGuard.ensure(() => {
    initReserveStatusOptions();
    loadAll();
});
