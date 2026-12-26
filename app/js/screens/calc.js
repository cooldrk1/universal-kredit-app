App.screen('calc', {
  tab: 'home',
  render: st => {
    const p = product(st.product);
    const m = monthly(st.amount, p.rate, st.months);
    return `
    ${header('Калькулятор', 'Предварительный расчёт', 'home')}
    <div class="body">
      <div class="card"><select onchange="App.state.product=this.value; App.refresh()">
        ${Data.products.map(x => `<option value="${x.id}" ${x.id === st.product ? 'selected' : ''}>${x.name} · ${pct(x.rate)}</option>`).join('')}
      </select></div>
      ${amountCard(st)}
      <div class="card pay">
        <div class="row"><span class="muted">Платёж в месяц</span><b style="font-size:22px">${som(m)}</b></div>
        <div class="row"><span class="muted">Переплата</span><span>${som(m * st.months - st.amount)}</span></div>
        <div class="row"><span class="muted">Всего к возврату</span><span>${som(m * st.months)}</span></div>
      </div>
      <button class="btn ghost" onclick="App.go('schedule')">График платежей</button>
      <button class="btn" onclick="App.go('apply')">Подать заявку</button>
    </div>`;
  },
});
