App.screen('calc', {
  tab: 'home',
  render: st => {
    const p = product(st.product);
    const m = monthly(st.amount, p.rate, st.months);
    return `
    ${header('Расчёт', 'Предварительный, решение примет специалист', 'home')}
    <div class="body">
      <select onchange="App.state.product=this.value; App.refresh()">
        ${Data.products.map(x => `<option value="${x.id}" ${x.id === st.product ? 'selected' : ''}>${x.name} ${x.rate}%</option>`).join('')}
      </select>
      ${amountCard(st)}
      <div class="row"><span class="muted">Всего вернёте</span><b>${som(m * st.months)}</b></div>
      <button class="btn ghost" onclick="App.go('schedule')">График платежей</button>
      <button class="btn" onclick="App.go('apply')">Подать заявку</button>
    </div>`;
  },
});
