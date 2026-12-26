// F-08 Статус заявки. Данные берутся из Store, статус меняет сотрудник на отдельном сайте.
const STATUS_STEPS = ['Заявка принята', 'На рассмотрении', 'Решение', 'Подписание договора', 'Выдача средств'];
const stepIndex = { waiting: 0, review: 1, docs: 1, approved: 3, issued: 5, rejected: 2, cancelled: 1 };

// Блок под шкалой для каждого статуса. Добавить статус = добавить ключ сюда и в STATUS (store.js).
const statusBlocks = {
  waiting: () => `<div class="card warn">Ноутбук специалиста сейчас не на связи. Заявка сохранена на телефоне и уйдёт сама, когда телефон и ноутбук будут в одной сети Wi-Fi. Приложение должно быть открыто.</div>
    <button class="btn" onclick="Store.flush(true)">Отправить сейчас</button>
    <button class="btn ghost danger" onclick="if (confirm('Удалить заявку?')) { Store.drop(); App.refresh(); }">Удалить заявку</button>`,
  review: a => `<button class="btn ghost danger" onclick="cancelApp('${a.id}')">Отменить заявку</button>`,
  docs: a => `<div class="card" style="background:var(--warn-bg)"><b>Комментарий специалиста:</b> ${esc(a.comment)}</div>
    <div class="card">${photo('extra', 'Загрузить документ')}</div>
    <button class="btn" onclick="sendDocs('${a.id}')">Отправить специалисту</button>
    <div class="muted" style="text-align:center">После загрузки заявка вернётся на рассмотрение</div>`,
  approved: a => `<div class="card good">
      <div class="row"><span>Платёж в месяц</span><b>${som(monthly(a.approvedAmount, a.rate, a.months))}</b></div>
      <div class="row"><span>Срок</span><b>${monthsText(a.months)}</b></div>
      <div class="row"><span>Ставка</span><b>${String(a.rate).replace('.', ',')}%</b></div>
      ${a.approvedAmount < a.amount ? `<div class="muted">Вы просили ${som(a.amount)}, одобрили меньше.</div>` : ''}</div>
    ${a.comment ? `<div class="card"><div class="muted">Комментарий специалиста</div>${esc(a.comment)}</div>` : ''}
    <div class="card"><label for="sign"><b>Код из SMS</b><span class="muted" style="display:block">Он заменяет подпись. В демо подойдут любые 4 цифры</span></label>
      <input id="sign" class="code" maxlength="4" inputmode="numeric" placeholder="••••"></div>
    <button class="btn orange" onclick="signContract('${a.id}')">Подписать договор</button>
    <button class="btn ghost" onclick="cancelApp('${a.id}')">Отказаться</button>`,
  issued: () => `<div class="card">Кредит появился в разделе «Кредиты».</div>
    <button class="btn" onclick="App.go('loans')">Открыть кредит</button>`,
  rejected: () => `<div class="card" ><b>Сейчас мы не можем выдать кредит</b>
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
    const now = stepIndex[a.status];
    const title = { waiting: 'Заявка ждёт отправки', review: 'Заявка на рассмотрении', docs: 'Нужен ещё один документ', approved: 'Одобрено ' + som(a.approvedAmount || 0),
      issued: 'Деньги выданы', rejected: 'В кредите отказано', cancelled: 'Заявка отменена' }[a.status];
    return `${header(title, `${a.id ? `Заявка ${a.id}, ` : ''}${som(a.amount)} на ${monthsText(a.months)}`, 'home')}
    <div class="body">
      <div class="card"><ol class="steps">${STATUS_STEPS.map((x, i) => a.status === 'waiting' && !i ? 'Отправка заявки' : x).map((x, i) => `<li class="${i < now ? 'done' : i === now ? 'now' : ''}">${x}</li>`).join('')}</ol></div>
      ${statusBlocks[a.status](a)}
      <div class="list"><a class="line" style="text-decoration:none" href="tel:+996708151024">${icon('phone')}<span>Бакыт Кадыров<small>Ваш специалист, ${esc(a.branch)}</small></span></a></div>
    </div>`;
  },
});

// Автообновление, когда сотрудник меняет статус на своём сайте
Store.onChange(() => { if (App.current === 'status' || App.current === 'home') App.refresh(); });
