// Кабинет сотрудника: вход, очередь заявок, решение. Без входа сервер не отдаёт ни одной заявки.
const $ = id => document.getElementById(id);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const som = n => Math.round(n).toLocaleString('ru-RU').replace(/\s/g, '\u00a0') + '\u00a0сом';
const STATUS = {
  review: ['На рассмотрении', ''], docs: ['Нужны документы', ''], approved: ['Одобрена', 'ok'],
  issued: ['Выдана', 'ok'], rejected: ['Отказ', 'bad'], cancelled: ['Отменена', 'bad'],
};
const GROUPS = { fresh: ['Новые', ['review']], client: ['Ждут клиента', ['docs', 'approved']], closed: ['Закрытые', ['issued', 'rejected', 'cancelled']] };
const groupOf = status => Object.keys(GROUPS).find(g => GROUPS[g][1].includes(status));
const field = (label, value) => `<div><span>${label}</span>${esc(value) || 'не указано'}</div>`;
const check = (title, c) => `<div class="check ${c.ok ? '' : 'bad'}"><i>${c.ok ? '✓' : '!'}</i><div><b>${title}</b><br><span>${esc(c.text)}</span></div></div>`;
const img = (src, label) => `<figure>${src ? `<img src="${esc(src)}" alt="${label}">` : '<div>Клиент не добавил</div>'}<figcaption>${label}</figcaption></figure>`;

let group = 'fresh', all = [], known = null;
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
    selected = known = null; group = 'fresh'; shown = queueText = ''; $('fresh').hidden = true; $('queue').innerHTML = $('detail').innerHTML = '';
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
    $('link').textContent = err ? 'Нет связи с программой' : 'Телефоны находят этот компьютер сами';
    if (err) return;
    // Заявки, которых не было при прошлой проверке. Открытую карточку не трогаем, только сообщаем
    const added = known ? apps.filter(a => !known.has(a.id)) : [];
    known = new Set(apps.map(a => a.id));
    all = apps;
    if (!selected && apps.length) { const first = apps.find(a => a.status === 'review') || apps[0]; selected = first.id; group = groupOf(first.status); }
    else if (added.length) {
      $('fresh').textContent = `Новая заявка с телефона: ${added[0].fio}, ${som(added[0].amount)}. Открыть`;
      $('fresh').dataset.id = added[0].id; $('fresh').hidden = false;
    }
    draw();
  });
}

function draw() {
  const list = all.filter(a => groupOf(a.status) === group), text = JSON.stringify(all) + selected + group;
  if (text !== queueText) {
    queueText = text;
    $('tabs').innerHTML = Object.keys(GROUPS).map(g => { const n = all.filter(a => groupOf(a.status) === g).length;
      return `<button data-g="${g}" class="${g === group ? 'on' : ''}">${GROUPS[g][0]}${n ? ' ' + n : ''}</button>`; }).join('');
    $('queue').innerHTML = list.map(a => `<button class="q ${a.id === selected ? 'sel' : ''} ${a.status === 'review' ? 'new' : ''}" data-id="${esc(a.id)}">
      <div><b>${esc(a.fio)}</b><span class="sum">${som(a.amount)}</span></div>
      <div><small>${esc(a.product)}</small><small>${group === 'fresh' ? esc(a.created) : STATUS[a.status][0]}</small></div></button>`).join('')
      || `<p class="empty">${all.length ? 'В этом разделе пусто.' : 'Заявок пока нет. Как только клиент отправит заявку с телефона, она появится здесь.'}</p>`;
  }
  // Карточку перерисовываем, только если сменилась заявка или её статус: иначе пропадёт набранный комментарий
  const now = all.find(a => a.id === selected);
  if (now && now.id + now.status !== shown) details(now.id);
}

function details(id) {
  api('GET', 'apps/' + id, null, (err, a) => {
    if (err) return $('detail').innerHTML = `<p class="error">${esc(err)}</p>`;
    if (id !== selected) return;
    shown = a.id + a.status;
    const free = a.income - a.expenses - a.monthly, part = n => Math.max(0, Math.min(100, n / Math.max(1, a.income) * 100));
    const easy = a.monthly * 2 <= a.income - a.expenses, open = ['review', 'docs'].includes(a.status);
    $('detail').innerHTML = `<div class="cols"><div><div class="box">
      <h2 class="title">${esc(a.fio)}</h2>
      <p class="ask">Просит ${som(a.amount)} на ${a.months} мес. ${esc(a.purpose)}</p>
      </div><div class="box"><h3>Хватит ли дохода</h3>
      <div class="money"><i class="spent" style="width:${part(a.expenses)}%"></i><i class="pay" style="width:${part(a.monthly)}%"></i></div>
      <div class="moneyKey"><div style="--c:var(--blue)">Расходы<b>${som(a.expenses)}</b></div><div style="--c:var(--orange)">Платёж по кредиту<b>${som(a.monthly)}</b></div><div style="--c:#dde3ec">Останется<b>${som(free)}</b></div></div>
      <p class="verdict ${easy ? 'ok' : 'bad'}">${easy ? 'Платёж меньше половины свободных денег' : 'Платёж больше половины свободных денег'}</p>
      </div><div class="box"><h3>Проверки, имитация</h3>${check('Паспорт и селфи', a.checks.passport)}${check('Тундук', a.checks.tunduk)}${check('Кредитное бюро', a.checks.bureau)}
      </div><div class="box"><h3>Клиент</h3><div class="facts">${field('Телефон', a.phone)}${field('ПИН', a.pin)}${field('Возраст', a.age)}${field('Паспорт действует до', a.passportTill.split('-').reverse().join('.'))}
        ${field('Доход', som(a.income) + ', ' + a.source.toLowerCase())}${field('Чем занимается', a.activity)}${field('Адрес', a.address)}${field('Филиал', a.branch)}</div>
      </div><div class="box"><h3>Кредит</h3><div class="facts">${field('Продукт', a.product)}${field('Ставка', a.rate.toFixed(2).replace('.', ',') + '%')}${field('Номер заявки', a.id)}${field('Подана', a.created)}</div>
      </div><div class="box"><h3>Фото</h3><div class="photos">${img(a.photos.front, 'Паспорт, лицевая')}${img(a.photos.back, 'Паспорт, обратная')}${img(a.photos.selfie, 'Селфи с паспортом')}${a.extraDoc ? img(a.extraDoc, 'Документ по запросу') : ''}</div>
      </div><div class="box"><h3>История</h3><ul class="log">${a.history.map(h => `<li><span>${esc(h.t)}</span>${esc(h.note)}</li>`).join('')}</ul></div></div>
    <div class="panel">${open ? `<h3>Решение</h3>
      <label for="appr">Сколько одобрить, сом</label><input id="appr" type="number" value="${a.amount}">
      <label for="cmt">Комментарий клиенту</label><input id="cmt" maxlength="500" placeholder="Например: нужна справка о доходе">
      <button class="btn yes" data-do="approved">Одобрить</button><button class="btn" data-do="docs">Запросить документы</button>
      <label for="reason" style="margin-top:14px">Причина отказа, клиент её не увидит</label><select id="reason">${reasons.map(r => `<option>${esc(r)}</option>`).join('')}</select>
      <button class="btn no" data-do="rejected">Отказать</button><div id="decideError" class="error" role="alert"></div>`
      : `<h3>${STATUS[a.status][0]}</h3><p>${{ approved: 'Ждём, когда клиент подпишет договор в приложении.', issued: 'Договор подписан, кредит выдан.', rejected: 'Причина: ' + esc(a.reason), cancelled: 'Клиент отменил заявку сам.' }[a.status]}</p>
        ${a.approvedAmount ? `<p style="margin-top:10px">Одобрено <b>${som(a.approvedAmount)}</b></p>` : ''}`}</div></div>`;
  });
}

function decide(status) {
  const buttons = document.querySelectorAll('[data-do]');
  buttons.forEach(b => b.disabled = true);
  api('POST', `apps/${selected}/decide`, { status, amount: +$('appr').value, comment: $('cmt').value, reason: $('reason').value }, err => {
    buttons.forEach(b => b.disabled = false);
    if (err) return $('decideError').textContent = err;
    group = groupOf(status); load();
  });
}

const choose = id => { selected = id; shown = ''; group = groupOf(all.find(a => a.id === id).status); if ($('fresh').dataset.id === id) $('fresh').hidden = true; draw(); };
$('queue').addEventListener('click', e => { const q = e.target.closest('.q'); if (q) choose(q.dataset.id); });
$('tabs').addEventListener('click', e => { if (e.target.dataset.g) { group = e.target.dataset.g; draw(); } });
$('fresh').addEventListener('click', () => choose($('fresh').dataset.id));
$('detail').addEventListener('click', e => { if (e.target.dataset.do) decide(e.target.dataset.do); });
$('enter').addEventListener('click', enter);
$('gate').addEventListener('keydown', e => { if (e.key === 'Enter' && e.target.tagName === 'INPUT') enter(); });
$('logout').addEventListener('click', () => api('POST', 'logout', {}, start));
start();
setInterval(load, 2000);
