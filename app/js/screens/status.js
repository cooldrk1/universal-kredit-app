// F-08 Статус заявки. Данные берутся из Store, статус меняет сотрудник в staff.html.
const STATUS_STEPS = ['Заявка принята', 'На рассмотрении', 'Решение', 'Подписание договора', 'Выдача средств'];
const stepIndex = { review: 1, docs: 1, approved: 3, issued: 5, rejected: 2, cancelled: 1 };

// Блок под шкалой для каждого статуса. Добавить статус = добавить ключ сюда и в STATUS (store.js).
const statusBlocks = {
  review: a => `<button class="btn ghost" style="color:#c62828" onclick="cancelApp('${a.id}')">Отменить заявку</button>`,
  docs: a => `<div class="card" style="background:var(--warn)"><b>Комментарий специалиста:</b> ${a.comment}</div>
    <div class="card">${photo('extra', 'Загрузить документ')}</div>
    <button class="btn" onclick="sendDocs('${a.id}')">Отправить специалисту</button>
    <div class="muted" style="text-align:center">После загрузки заявка вернётся на рассмотрение</div>`,
  approved: a => `<div class="card" style="background:var(--ok);color:#fff">
      <div class="row"><span>Одобрено</span><b style="font-size:26px">${som(a.approvedAmount)}</b></div>
      <div class="row"><span>Срок · ставка</span><span>${a.months} мес. · ${a.rate}%</span></div>
      <div class="row"><span>Платёж в месяц</span><span>${som(monthly(a.approvedAmount, a.rate, a.months))}</span></div></div>
    ${a.approvedAmount < a.amount ? `<div class="card" style="background:var(--soft)">Одобрено меньше, чем вы запрашивали (${som(a.amount)}).</div>` : ''}
    ${a.comment ? `<div class="card">💬 ${a.comment}</div>` : ''}
    <div class="card"><b>Подписание договора кодом из SMS</b><div class="muted">Любые 4 цифры</div>
      <input id="sign" maxlength="4" placeholder="••••" style="font-size:24px;text-align:center"></div>
    <button class="btn orange" onclick="signContract('${a.id}')">Принять условия и подписать</button>
    <button class="btn ghost" onclick="cancelApp('${a.id}')">Отказаться</button>`,
  issued: () => `<div class="card">✅ Деньги выданы. Кредит появился в разделе «Кредиты».</div>
    <button class="btn" onclick="App.go('loans')">Открыть кредит</button>`,
  rejected: () => `<div class="card" style="text-align:center"><div style="font-size:40px;color:#c62828">ⓘ</div>
    <b>К сожалению, сейчас мы не можем выдать кредит</b>
    <div class="muted">Спасибо, что выбрали нас. Новую заявку можно подать через 30 дней.</div></div>
    <button class="btn ghost" onclick="App.go('support')">Есть вопросы? Поддержка</button>`,
  cancelled: () => `<div class="card">Вы отменили заявку.</div><button class="btn" onclick="App.go('apply')">Подать новую</button>`,
};

function cancelApp(id) { if (confirm('Отменить заявку?')) { Store.update(id, { status: 'cancelled' }, 'Клиент отменил заявку'); App.refresh(); } }
function sendDocs(id) {
  if (!draft.photos.extra) return alert('Сначала добавьте фото документа');
  Store.update(id, { status: 'review', extraDoc: draft.photos.extra, comment: '' }, 'Клиент дозагрузил документы');
  delete draft.photos.extra; App.refresh();
}
function signContract(id) {
  if (!/^\d{4}$/.test(document.getElementById('sign').value)) return alert('Введите 4 цифры кода');
  const a = Store.update(id, { status: 'issued' }, 'Клиент подписал договор кодом из SMS, средства выданы');
  const m = Math.round(monthly(a.approvedAmount, a.rate, a.months));
  Store.addLoan({ name: a.product, no: '06-2026-' + a.id.slice(3), left: a.approvedAmount, next: m, date: '11.01',
    paid: 0, total: a.months, state: 'Активен', amount: a.approvedAmount, rate: a.rate, issued: new Date().toLocaleDateString('ru-RU') });
  App.refresh();
}

App.screen('status', {
  tab: 'home',
  render: () => {
    const a = Store.last();
    if (!a) return `${header('Моя заявка', '', 'home')}<div class="body"><div class="card">Заявок пока нет.
      <button class="btn orange" onclick="App.go('apply')">Подать заявку</button></div></div>`;
    const now = stepIndex[a.status], s = STATUS[a.status];
    return `${header('Заявка ' + a.id, `${a.product} · ${a.months} мес. · ${som(a.amount)}`, 'home')}
    <div class="body">
      <div class="card"><span class="badge ${s.cls}">${s.label}</span>
        ${STATUS_STEPS.map((x, i) => `<div class="step"><span class="dot ${i < now ? 'done' : i === now ? 'now' : ''}"></span>
          <div ${i > now ? 'class="muted"' : ''}>${x}</div></div>`).join('')}
        <div class="muted" style="margin-top:8px">🔄 Статус обновляется автоматически</div>
      </div>
      ${statusBlocks[a.status](a)}
      <div class="card row"><div><b>Бакыт Кадыров</b><div class="muted">Кредитный специалист · ${a.branch}</div></div>
        <a class="chip" href="tel:+996708151024">📞</a></div>
    </div>`;
  },
});

// Автообновление, когда сотрудник меняет статус в другой вкладке
Store.onChange(() => { if (App.current === 'status' || App.current === 'home') App.refresh(); });
