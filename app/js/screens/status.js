// F-08 Статус заявки. Данные берутся из Store, статус меняет сотрудник на отдельном сайте.
const STATUS_STEPS = ['Заявка принята', 'На рассмотрении', 'Решение', 'Подписание договора', 'Выдача средств'];
const stepIndex = { waiting: 0, review: 1, docs: 1, approved: 3, issued: 5, rejected: 2, cancelled: 1 };

// Блок под шкалой для каждого статуса. Добавить статус = добавить ключ сюда и в STATUS (store.js).
const statusBlocks = {
  waiting: () => `<div class="card" style="background:var(--warn)">Ноутбук специалиста сейчас не на связи. Заявка сохранена на телефоне и уйдёт сама, когда телефон и ноутбук будут в одной сети Wi-Fi. Приложение должно быть открыто.</div>
    <button class="btn orange" onclick="Store.flush(true)">Отправить сейчас</button>
    <button class="btn ghost" style="color:#c62828" onclick="if (confirm('Удалить заявку?')) { Store.drop(); App.refresh(); }">Удалить заявку</button>`,
  review: a => `<button class="btn ghost" style="color:#c62828" onclick="cancelApp('${a.id}')">Отменить заявку</button>`,
  docs: a => `<div class="card" style="background:var(--warn)"><b>Комментарий специалиста:</b> ${esc(a.comment)}</div>
    <div class="card">${photo('extra', 'Загрузить документ')}</div>
    <button class="btn" onclick="sendDocs('${a.id}')">Отправить специалисту</button>
    <div class="muted" style="text-align:center">После загрузки заявка вернётся на рассмотрение</div>`,
  approved: a => `<div class="card" style="background:var(--ok);color:#fff">
      <div class="row"><span>Одобрено</span><b style="font-size:26px">${som(a.approvedAmount)}</b></div>
      <div class="row"><span>Срок · ставка</span><span>${a.months} мес. · ${pct(a.rate)}</span></div>
      <div class="row"><span>Платёж в месяц</span><span>${som(monthly(a.approvedAmount, a.rate, a.months))}</span></div></div>
    ${a.approvedAmount < a.amount ? `<div class="card" style="background:var(--soft)">Одобрено меньше, чем вы запрашивали (${som(a.amount)}).</div>` : ''}
    ${a.comment ? `<div class="card">${esc(a.comment)}</div>` : ''}
    <div class="card"><b>Подписание договора кодом из SMS</b><div class="muted">Любые 4 цифры</div>
      <input id="sign" maxlength="4" placeholder="••••" style="font-size:24px;text-align:center"></div>
    <button class="btn orange" onclick="signContract('${a.id}')">Принять условия и подписать</button>
    <button class="btn ghost" onclick="cancelApp('${a.id}')">Отказаться</button>`,
  issued: () => `<div class="card">Деньги выданы. Кредит появился в разделе «Кредиты».</div>
    <button class="btn" onclick="App.go('loans')">Открыть кредит</button>`,
  rejected: () => `<div class="card" style="text-align:center"><div style="font-size:40px;color:#c62828">ⓘ</div>
    <b>К сожалению, сейчас мы не можем выдать кредит</b>
    <div class="muted">Спасибо, что выбрали нас. Новую заявку можно подать через 30 дней.</div></div>
    <button class="btn ghost" onclick="App.go('support')">Есть вопросы? Поддержка</button>`,
  cancelled: () => `<div class="card">Вы отменили заявку.</div><button class="btn" onclick="App.go('apply')">Подать новую</button>`,
};

function cancelApp(id) { if (confirm('Отменить заявку?')) Store.act(id, 'cancel', null, () => App.refresh()); }
function sendDocs(id) {
  if (!draft.photos.extra) return alert('Сначала добавьте фото документа');
  Store.act(id, 'docs', { photo: draft.photos.extra }, () => { delete draft.photos.extra; App.refresh(); });
}
function signContract(id) {
  if (!/^\d{4}$/.test(document.getElementById('sign').value)) return alert('Введите 4 цифры кода');
  Store.act(id, 'sign', null, () => App.refresh());
}

App.screen('status', {
  tab: 'home',
  render: () => {
    const a = Store.last();
    if (!a) return `${header('Моя заявка', '', 'home')}<div class="body"><div class="card">Заявок пока нет.
      <button class="btn orange" onclick="App.go('apply')">Подать заявку</button></div></div>`;
    const now = stepIndex[a.status], s = STATUS[a.status];
    return `${header(a.id ? 'Заявка ' + a.id : 'Новая заявка', `${a.product} · ${a.months} мес. · ${som(a.amount)}`, 'home')}
    <div class="body">
      <div class="card"><span class="badge ${s.cls}">${s.label}</span>
        ${STATUS_STEPS.map((x, i) => a.status === 'waiting' && !i ? 'Отправка заявки' : x).map((x, i) => `<div class="step"><span class="dot ${i < now ? 'done' : i === now ? 'now' : ''}"></span>
          <div ${i > now ? 'class="muted"' : ''}>${x}</div></div>`).join('')}
        <div class="muted" style="margin-top:8px">Статус обновляется автоматически</div>
      </div>
      ${statusBlocks[a.status](a)}
      <div class="card row"><div><b>Бакыт Кадыров</b><div class="muted">Кредитный специалист · ${esc(a.branch)}</div></div>
        <a class="chip" href="tel:+996708151024">${icon('phone')}</a></div>
    </div>`;
  },
});

// Автообновление, когда сотрудник меняет статус на своём сайте
Store.onChange(() => { if (App.current === 'status' || App.current === 'home') App.refresh(); });
