// Кабинет сотрудника: вход, очередь заявок, решение. Без входа сервер не отдаёт ни одной заявки.
const $ = id => document.getElementById(id);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const som = n => Math.round(n).toLocaleString('ru-RU') + ' сом';
const STATUS = {
  review: ['На рассмотрении', ''], docs: ['Нужны документы', ''], approved: ['Одобрена', 'ok'],
  issued: ['Выдана', 'ok'], rejected: ['Отказ', 'bad'], cancelled: ['Отменена', 'bad'],
};
const badge = s => `<span class="badge ${STATUS[s][1]}">${STATUS[s][0]}</span>`;
const field = (label, value) => `<div class="row"><span class="muted">${label}</span><b>${esc(value) || '—'}</b></div>`;
const check = (title, c) => `<div class="check">${c.ok ? '✅' : '⚠️'} <b>${title}</b><div class="muted">${esc(c.text)}</div></div>`;
const img = (src, label) => `<div><div class="muted">${label}</div>${src ? `<img src="${esc(src)}" alt="${label}">` : '<div class="card muted">нет фото</div>'}</div>`;

let setup = false, selected = null, shown = '', queueText = '', reasons = [];

function api(method, path, body, done) {
  const x = new XMLHttpRequest();
  x.open(method, '/api/' + path);
  x.setRequestHeader('X-Staff', '1');
  x.onload = () => {
    let r = {};
    try { r = JSON.parse(x.responseText); } catch (e) { /* покажем общую ошибку */ }
    if (x.status === 401 && !$('cabinet').hidden) return start();
    x.status === 200 ? done(null, r) : done(r.error || 'Ошибка сервера');
  };
  x.onerror = () => done('Сервер не отвечает. Проверьте, что программа запущена');
  if (body) x.setRequestHeader('Content-Type', 'application/json');
  x.send(body ? JSON.stringify(body) : null);
}

function start() {
  api('GET', 'me', null, (err, me) => {
    $('gate').hidden = !err && !!me.name;
    $('cabinet').hidden = $('who').hidden = !$('gate').hidden;
    $('gateError').textContent = err || '';
    selected = null; shown = queueText = ''; $('queue').innerHTML = $('detail').innerHTML = '';
    if (err) return;
    if (me.name) {
      $('name').textContent = me.name;
      return api('GET', 'reasons', null, (e, r) => { reasons = r || []; load(); });
    }
    setup = me.setup;
    $('gateTitle').textContent = setup ? 'Создайте аккаунт сотрудника' : 'Вход для сотрудника';
    $('gateHint').textContent = setup ? 'Пароль не короче 8 символов. Восстановить его нельзя.' : 'Заявки видны только после входа.';
    $('enter').textContent = setup ? 'Создать аккаунт' : 'Войти';
    $('repeatBox').hidden = !setup;
    $('password').value = $('repeat').value = '';
    $('login').focus();
  });
}

function enter() {
  if (setup && $('password').value !== $('repeat').value) return $('gateError').textContent = 'Пароли не совпадают';
  $('enter').disabled = true;
  api('POST', setup ? 'setup' : 'login', { name: $('login').value.trim(), password: $('password').value }, err => {
    $('enter').disabled = false;
    err ? $('gateError').textContent = err : start();
  });
}

function load() {
  if ($('cabinet').hidden) return;
  api('GET', 'apps', null, (err, apps) => {
    if (err) return;
    if (!selected && apps.length) selected = apps[0].id;
    const text = JSON.stringify(apps) + selected;
    if (text === queueText) return;
    queueText = text;
    $('queue').innerHTML = `<h3>Заявки (${apps.length})</h3>` + (apps.map(a => `
      <div class="card qitem ${a.id === selected ? 'sel' : ''}" data-id="${esc(a.id)}" tabindex="0">
        <div class="row"><b>${esc(a.id)}</b>${badge(a.status)}</div>
        <div>${esc(a.fio)}</div><div class="muted">${esc(a.product)} · ${som(a.amount)} · ${a.months} мес.</div>
      </div>`).join('') || '<div class="card muted">Пока пусто. Заявки из приложения появятся здесь сами.</div>');
    const now = apps.find(a => a.id === selected);
    // Карточку перерисовываем, только если сменилась заявка или её статус: иначе пропадёт набранный комментарий
    if (now && now.id + now.status !== shown) details(now.id);
  });
}

function details(id) {
  api('GET', 'apps/' + id, null, (err, a) => {
    if (err) return $('detail').innerHTML = `<div class="card">${esc(err)}</div>`;
    if (id !== selected) return;
    shown = a.id + a.status;
    const load = Math.round(a.monthly / Math.max(1, a.income - a.expenses) * 100);
    $('detail').innerHTML = `
    <div class="card"><div class="row"><h2 style="margin:0">${esc(a.id)} · ${esc(a.fio)}</h2>${badge(a.status)}</div>
      <div class="muted">Подана ${esc(a.created)} · ${esc(a.phone)}</div></div>
    <div class="grid2">
      <div class="card"><h3>Кредит</h3>${field('Продукт', a.product)}${field('Сумма', som(a.amount))}${field('Срок', a.months + ' мес.')}
        ${field('Ставка', a.rate + '%')}${field('Платёж', som(a.monthly))}${field('Цель', a.purpose)}${field('Филиал', a.branch)}</div>
      <div class="card"><h3>Клиент</h3>${field('ПИН', a.pin)}${field('Возраст', a.age)}${field('Паспорт до', a.passportTill)}
        ${field('Адрес', a.address)}${field('Доход', a.source + ' · ' + som(a.income))}${field('Деятельность', a.activity)}
        ${field('Расходы', som(a.expenses))}${field('Нагрузка платежа', load + '% свободного дохода')}</div>
    </div>
    <div class="card"><h3>Проверки (имитация)</h3>
      ${check('Паспорт и селфи', a.checks.passport)}${check('Тундук (ГРС)', a.checks.tunduk)}${check('Кредитное бюро «Ишеним»', a.checks.bureau)}</div>
    <div class="card"><h3>Фото</h3><div class="grid2 photos">
      ${img(a.photos.front, 'Паспорт, лицевая')}${img(a.photos.back, 'Паспорт, обратная')}${img(a.photos.selfie, 'Селфи с паспортом')}${a.extraDoc ? img(a.extraDoc, 'Дозагруженный документ') : ''}</div></div>
    ${['review', 'docs'].includes(a.status) ? `<div class="card"><h3>Решение</h3>
      <label class="muted" for="appr">Одобренная сумма, сом</label><input id="appr" type="number" value="${a.amount}">
      <label class="muted" for="cmt">Комментарий клиенту / что дозагрузить</label><input id="cmt" maxlength="500" placeholder="например: справка о доходе">
      <label class="muted" for="reason">Причина отказа (клиент её не видит)</label><select id="reason">${reasons.map(r => `<option>${esc(r)}</option>`).join('')}</select>
      <div class="actions"><button class="btn yes" data-do="approved">✓ Одобрить</button>
        <button class="btn ghost" data-do="docs">📎 Запросить документы</button><button class="btn no" data-do="rejected">✕ Отказать</button></div>
      <div id="decideError" class="error" role="alert"></div></div>` : ''}
    <div class="card"><h3>История</h3>${a.history.map(h => `<div class="row"><span>${esc(h.note)}</span><span class="muted">${esc(h.t)}</span></div>`).join('')}</div>`;
  });
}

function decide(status) {
  const buttons = document.querySelectorAll('[data-do]');
  buttons.forEach(b => b.disabled = true);
  api('POST', `apps/${selected}/decide`, { status, amount: +$('appr').value, comment: $('cmt').value, reason: $('reason').value }, err => {
    buttons.forEach(b => b.disabled = false);
    err ? $('decideError').textContent = err : load();
  });
}

const choose = el => { const q = el.closest('.qitem'); if (q) { selected = q.dataset.id; shown = ''; load(); } };
$('queue').addEventListener('click', e => choose(e.target));
$('queue').addEventListener('keydown', e => { if (e.key === 'Enter') choose(e.target); });
$('detail').addEventListener('click', e => { if (e.target.dataset.do) decide(e.target.dataset.do); });
$('enter').addEventListener('click', enter);
$('gate').addEventListener('keydown', e => { if (e.key === 'Enter' && e.target.tagName === 'INPUT') enter(); });
$('logout').addEventListener('click', () => api('POST', 'logout', {}, start));
start();
setInterval(load, 2000);
