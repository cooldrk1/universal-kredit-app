// Кабинет сотрудника: очередь заявок и решение по заявке.
// Решения пишутся в Store (localStorage) — клиент видит их в приложении.
let selected = null;

const field = (label, value) => `<div class="row"><span class="muted">${label}</span><b>${value ?? '—'}</b></div>`;
const check = (title, c) => `<div class="check">${c.ok ? '✅' : '⚠️'} <b>${title}</b><div class="muted">${c.text}</div></div>`;
const img = (src, label) => `<div><div class="muted">${label}</div>${src ? `<img src="${src}">` : '<div class="card muted">нет фото</div>'}</div>`;

function renderQueue() {
  const apps = Store.apps().slice().reverse();
  document.getElementById('queue').innerHTML = `<h3>Заявки (${apps.length})</h3>` + (apps.length ? apps.map(a => `
    <div class="card qitem ${a.id === selected ? 'sel' : ''}" onclick="selected='${a.id}'; render()">
      <div class="row"><b>${a.id}</b><span class="badge ${STATUS[a.status].cls}">${STATUS[a.status].label}</span></div>
      <div>${a.fio}</div><div class="muted">${a.product} · ${som(a.amount)} · ${a.months} мес.</div>
    </div>`).join('') : '<div class="card muted">Пока пусто. Подайте заявку в приложении клиента (index.html).</div>');
}

function renderDetail() {
  const a = selected && Store.app(selected), el = document.getElementById('detail');
  if (!a) { el.innerHTML = '<div class="card muted">Выберите заявку слева</div>'; return; }
  const load = Math.round(a.monthly / Math.max(1, a.income - a.expenses) * 100);
  const canDecide = ['review', 'docs'].includes(a.status);
  el.innerHTML = `
    <div class="card"><div class="row"><h2 style="margin:0">${a.id} · ${a.fio}</h2><span class="badge ${STATUS[a.status].cls}">${STATUS[a.status].label}</span></div>
      <div class="muted">Подана ${a.created} · ${a.phone}</div></div>
    <div class="grid2">
      <div class="card"><h3>Кредит</h3>${field('Продукт', a.product)}${field('Сумма', som(a.amount))}${field('Срок', a.months + ' мес.')}
        ${field('Ставка', a.rate + '%')}${field('Платёж', som(a.monthly))}${field('Цель', a.purpose)}${field('Филиал', a.branch)}</div>
      <div class="card"><h3>Клиент</h3>${field('ПИН', a.pin)}${field('Возраст', ageFromPinStaff(a.pin))}${field('Паспорт до', a.passportTill)}
        ${field('Адрес', a.address)}${field('Доход', a.source + ' · ' + som(a.income))}${field('Деятельность', a.activity)}
        ${field('Расходы', som(a.expenses))}${field('Нагрузка платежа', load + '% свободного дохода')}</div>
    </div>
    <div class="card"><h3>Автоматические проверки</h3>
      ${check('Паспорт и селфи', a.checks.passport)}${check('Тундук (ГРС)', a.checks.tunduk)}${check('Кредитное бюро «Ишеним»', a.checks.bureau)}</div>
    <div class="card"><h3>Фото</h3><div class="grid2 photos">
      ${img(a.photos.front, 'Паспорт, лицевая')}${img(a.photos.back, 'Паспорт, обратная')}${img(a.photos.selfie, 'Селфи с паспортом')}${a.extraDoc ? img(a.extraDoc, 'Дозагруженный документ') : ''}</div></div>
    ${canDecide ? `<div class="card"><h3>Решение</h3>
      <div class="muted">Одобренная сумма, сом</div><input id="appr" type="number" value="${a.amount}">
      <div class="muted">Комментарий клиенту / что дозагрузить</div><input id="cmt" placeholder="например: справка о доходе и паспорт поручителя">
      <div class="muted">Причина отказа (клиент её не видит)</div><select id="reason">${REJECT_REASONS.map(r => `<option>${r}</option>`).join('')}</select>
      <div class="actions">
        <button class="btn" style="background:var(--ok)" onclick="decide('approved')">✓ Одобрить</button>
        <button class="btn ghost" onclick="decide('docs')">📎 Запросить документы</button>
        <button class="btn" style="background:#c62828" onclick="decide('rejected')">✕ Отказать</button>
      </div></div>` : ''}
    <div class="card"><h3>История</h3>${a.history.map(h => `<div class="row"><span>${h.note}</span><span class="muted">${h.t}</span></div>`).join('')}</div>`;
}

function decide(status) {
  const v = id => document.getElementById(id).value;
  if (status === 'approved') Store.update(selected, { status, approvedAmount: +v('appr'), comment: v('cmt') }, `Одобрено ${som(+v('appr'))}`);
  if (status === 'docs') { if (!v('cmt')) return alert('Напишите, какие документы нужны'); Store.update(selected, { status, comment: v('cmt') }, 'Запрошены документы: ' + v('cmt')); }
  if (status === 'rejected') Store.update(selected, { status, reason: v('reason') }, 'Отказ: ' + v('reason'));
  render();
}

function ageFromPinStaff(pin) { const y = +pin.slice(5, 9); return y ? new Date().getFullYear() - y : '—'; }
function resetDemo() { if (confirm('Удалить все демо-заявки и выданные кредиты?')) { Store.reset(); selected = null; render(); } }
function render() { if (!selected && Store.apps().length) selected = Store.last().id; renderQueue(); renderDetail(); }

Store.onChange(render); // новая заявка от клиента появится сама
render();
