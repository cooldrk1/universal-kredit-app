// Заявка из 3 шагов. Шаг хранится в Data.application.step.
const applySteps = {
  1: st => `${amountCard(st)}
    <div class="card pay"><div class="row"><span class="muted">Платёж в месяц*</span>
      <b style="font-size:20px">${som(monthly(st.amount, product(st.product).rate, st.months))}</b></div></div>`,
  2: () => `<div class="card">
    <div class="muted">ФИО</div><input value="Асанова Айгуль Маратовна">
    <div class="muted">ПИН (14 цифр)</div><input placeholder="21503199000123" maxlength="14">
    <div class="muted">Телефон</div><input value="${Data.user.phone}">
    <div class="muted">Ближайший филиал</div><select><option>Кант, ул. Ленина 90а</option><option>Бишкек, головной офис</option></select>
    <label class="muted"><input type="checkbox" checked style="width:auto"> Согласен(на) на обработку данных и запрос в кредитное бюро</label>
  </div>`,
  3: st => `<div class="card">
    <div class="row"><span class="muted">Продукт</span><b>${product(st.product).name}</b></div>
    <div class="row"><span class="muted">Сумма · срок</span><b>${som(st.amount)} · ${st.months} мес.</b></div>
    <div class="muted" style="margin-top:12px">Код из SMS</div><input placeholder="••••" maxlength="4">
  </div>`,
};

function applyNext() {
  const a = Data.application;
  if (a.step < 3) { a.step++; App.refresh(); }
  else { a.step = 1; App.go('status'); }
}

App.screen('apply', {
  tab: 'home',
  render: st => {
    const step = Data.application.step;
    const names = ['Условия', 'Данные', 'Подтверждение'];
    return `
    ${header('Заявка на кредит', `Шаг ${step} из 3 · ${names[step - 1]}`, 'home')}
    <div class="body">
      ${applySteps[step](st)}
      <button class="btn ${step === 3 ? 'orange' : ''}" onclick="applyNext()">${step === 3 ? 'Подписать и отправить' : 'Далее →'}</button>
    </div>`;
  },
});
