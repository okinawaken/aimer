/* 自习室 · 用户设置页面逻辑 */

/* 归一化 LocalTime：HH:mm -> HH:mm:00 */
function normTime(v) {
    if (!v) return '20:00:00';
    const s = String(v);
    if (s.length === 5) return s + ':00';
    return s.slice(0, 8);
}

async function loadProfile() {
    try {
        const u = await api('user/index');
        if (u) {
            $('#nick').textContent = u.nickName || u.userName || '未命名';
            $('#mobile').textContent = u.mobile ? ('手机号 ' + u.mobile) : '未绑定手机号';
            $('#studyTime').textContent = dash(u.studyTotalTimeStr);
            $('#signNum').textContent = dash(u.signTotalNum);
            const avatar = $('#avatar');
            if (u.headImg) {
                avatar.style.backgroundImage = `url("${encodeURI(u.headImg).replace(/"/g, '%22')}")`;
                avatar.classList.add('has-img');
            } else {
                avatar.textContent = (u.nickName || u.userName || '').slice(0, 1);
            }
        }
    } catch (e) {
        $('#nick').textContent = '尚未绑定';
        $('#mobile').textContent = '保存小程序 Token 后将自动加载账号信息';
        $('#studyTime').textContent = '—';
        $('#signNum').textContent = '—';
    }
}

async function loadSetting() {
    const data = await api('user-setting/me');
    const cfg = (data && data.config) || {};
    $('#releaseTime').value = normTime(cfg.releaseTime);
    $('#signInEnable').checked = Number(cfg.signInEnable) === 1;
    $('#signOutEnable').checked = Number(cfg.signOutEnable) === 1;
    $('#token').value = (data && data.token) || '';
    $('#barkUrl').value = cfg.barkUrl || '';
    syncSignInText();
    syncSignOutText();
}

function syncSignInText() {
    $('#signInText').textContent = $('#signInEnable').checked ? '开启' : '关闭';
}

function syncSignOutText() {
    $('#signOutText').textContent = $('#signOutEnable').checked ? '开启' : '关闭';
}

async function save() {
    const payload = {
        token: $('#token').value.trim(),
        config: {
            releaseTime: normTime($('#releaseTime').value),
            signInEnable: $('#signInEnable').checked ? 1 : 0,
            signOutEnable: $('#signOutEnable').checked ? 1 : 0,
            barkUrl: $('#barkUrl').value.trim()
        }
    };
    if (!payload.token) {
        toast('请先填写小程序 Token', false);
        return;
    }
    const btn = $('#btnSave');
    if (btn.disabled) return;
    btn.disabled = true;
    const label = btn.textContent;
    btn.textContent = '保存中…';
    try {
        await api('user-setting/me', {method: 'PUT', body: payload});
        toast('已保存');
        loadProfile();
    } catch (e) {
        toast(e.message || '保存失败', false);
    } finally {
        btn.disabled = false;
        btn.textContent = label;
    }
}

$('#signInEnable').addEventListener('change', syncSignInText);
$('#signOutEnable').addEventListener('change', syncSignOutText);
$('#btnToggle').addEventListener('click', () => {
    const t = $('#token');
    const isPwd = t.type === 'password';
    t.type = isPwd ? 'text' : 'password';
    $('#btnToggle').textContent = isPwd ? '隐藏' : '显示';
});
$('#btnSave').addEventListener('click', save);
$('#btnReload').addEventListener('click', () => {
    loadProfile();
    loadSetting();
});
$('#token').addEventListener('keydown', e => {
    if (e.key === 'Enter') {
        e.preventDefault();
        save();
    }
});

(function initHero() {
    const d = new Date();
    const wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    $('#heroDate').textContent = `用户设置 · ${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${wd}`;
    $('#heroWatermark').textContent = `${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`;
})();

loadProfile();
loadSetting();
