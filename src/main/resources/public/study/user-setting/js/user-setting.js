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
    }
}

/* 小程序 appid 下拉：原生 select 只存值，展示与交互交给项目风格的自定义菜单 */
let appidCombo = null;

function initAppidCombo() {
    const combo = document.querySelector('.select-combo[data-select-id="appid"]');
    if (!combo) return null;
    const select = combo.querySelector('select');
    const input = combo.querySelector('.select-combo-input');
    const toggle = combo.querySelector('.combo-toggle');
    const menu = combo.querySelector('.combo-menu');
    const optionsBox = combo.querySelector('.combo-options');
    if (!select || !input || !toggle || !menu || !optionsBox) return null;

    let active = -1;
    const optionId = index => 'appidOpt' + index;
    const currentOption = () => select.options[select.selectedIndex] || null;

    const syncDisplay = () => {
        const option = currentOption();
        const text = option ? option.textContent.trim() : '';
        input.value = option && option.value ? text : '';
        input.placeholder = text || '请选择小程序';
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

    const choose = index => {
        const option = select.options[index];
        if (!option) return;
        const changed = select.selectedIndex !== index;
        select.selectedIndex = index;
        syncDisplay();
        close();
        if (changed) select.dispatchEvent(new Event('change', {bubbles: true}));
        input.focus();
    };

    const move = step => {
        const size = select.options.length;
        if (!size) return;
        active = active < 0 ? 0 : (active + step + size) % size;
        renderMenu();
    };

    input.addEventListener('click', open);
    input.addEventListener('keydown', e => {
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
        } else if (e.key === 'Home') {
            e.preventDefault();
            active = 0;
            renderMenu();
        } else if (e.key === 'End') {
            e.preventDefault();
            active = select.options.length - 1;
            renderMenu();
        }
    });
    input.addEventListener('blur', e => {
        if (!combo.contains(e.relatedTarget)) close();
    });
    toggle.addEventListener('mousedown', e => e.preventDefault());
    toggle.addEventListener('click', () => {
        if (menu.hidden) open();
        else close();
    });
    optionsBox.addEventListener('mousedown', e => e.preventDefault());
    optionsBox.addEventListener('click', e => {
        const option = e.target.closest('.combo-option');
        if (option) choose(Number(option.dataset.index));
    });
    optionsBox.addEventListener('mouseover', e => {
        const option = e.target.closest('.combo-option');
        if (!option) return;
        const index = Number(option.dataset.index);
        if (index === active) return;
        active = index;
        optionsBox.querySelectorAll('.combo-option').forEach(el => {
            el.classList.toggle('is-active', Number(el.dataset.index) === index);
        });
        input.setAttribute('aria-activedescendant', optionId(index));
    });
    document.addEventListener('pointerdown', e => {
        if (!menu.hidden && !combo.contains(e.target)) close();
    });

    return {
        refresh: () => {
            syncDisplay();
            if (!menu.hidden) renderMenu();
        },
        close
    };
}

/* 小程序 appid 下拉选项：由后端枚举生成，当前值在 loadSetting 中回填 */
async function loadAppidOptions() {
    const list = await api('user-setting/appid-options');
    const select = $('#appid');
    const current = select.value;
    select.innerHTML = '<option value="">请选择小程序</option>'
        + (list || []).map(option => '<option value="' + esc(option.value) + '">'
            + esc(option.label) + '</option>').join('');
    if (current) select.value = current;
    if (appidCombo) appidCombo.refresh();
}

async function loadSetting() {
    const data = await api('user-setting/me');
    const cfg = (data && data.config) || {};
    $('#appid').value = (data && data.appid) || '';
    $('#releaseTime').value = normTime(cfg.releaseTime);
    $('#signInEnable').checked = Number(cfg.signInEnable) === 1;
    $('#signOutEnable').checked = Number(cfg.signOutEnable) === 1;
    $('#token').value = (data && data.token) || '';
    $('#barkUrl').value = cfg.barkUrl || '';
    syncSignInText();
    syncSignOutText();
    if (appidCombo) appidCombo.refresh();
    setDirty(false);
}

/* 保存状态：有改动时在页头提示，保存或重新加载后复位 */
function setDirty(value) {
    const el = $('#saveState');
    if (!el) return;
    el.textContent = value ? '有未保存的修改' : '未修改';
    el.classList.toggle('is-dirty', !!value);
}

function markDirty() {
    setDirty(true);
}

function syncSignInText() {
    $('#signInText').textContent = $('#signInEnable').checked ? '开启' : '关闭';
}

function syncSignOutText() {
    $('#signOutText').textContent = $('#signOutEnable').checked ? '开启' : '关闭';
}

async function save() {
    const payload = {
        appid: $('#appid').value,
        token: $('#token').value.trim(),
        config: {
            releaseTime: normTime($('#releaseTime').value),
            signInEnable: $('#signInEnable').checked ? 1 : 0,
            signOutEnable: $('#signOutEnable').checked ? 1 : 0,
            barkUrl: $('#barkUrl').value.trim()
        }
    };
    if (!payload.appid) {
        toast('请选择小程序 appid', false);
        return;
    }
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
        setDirty(false);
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
['#releaseTime', '#signInEnable', '#signOutEnable', '#barkUrl', '#appid', '#token'].forEach(sel => {
    const el = $(sel);
    if (!el) return;
    el.addEventListener('input', markDirty);
    el.addEventListener('change', markDirty);
});
$('#btnToggle').addEventListener('click', () => {
    const t = $('#token');
    const isPwd = t.type === 'password';
    t.type = isPwd ? 'text' : 'password';
    $('#btnToggle').textContent = isPwd ? '隐藏' : '显示';
});
$('#btnSave').addEventListener('click', save);
$('#btnReload').addEventListener('click', initPage);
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

async function initPage() {
    try {
        await loadAppidOptions();
    } catch (e) {
        toast('小程序列表加载失败：' + e.message, false);
    }
    loadProfile();
    loadSetting().catch(e => toast('设置加载失败：' + e.message, false));
}

appidCombo = initAppidCombo();
initPage();
