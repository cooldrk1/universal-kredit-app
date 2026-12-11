// F-04 Список продуктов и карточка продукта
App.screen('products', {
  tab: 'home',
  render: () => `${header('Кредиты', Data.products.length + ' продуктов · сумма от 10 000 сом', 'home')}
    <div class="body">${Data.products.map(p => `<div class="card row" style="cursor:pointer"
      onclick="App.state.product='${p.id}'; App.go('product')">
      <div><b>${p.name}</b><div class="muted">до ${som(p.max)} · до ${p.months} мес.</div></div>
      <b style="color:var(--orange2)">${p.rate}%</b></div>`).join('')}</div>`,
});

App.screen('product', {
  tab: 'home',
  render: st => {
    const p = product(st.product), i = Data.productInfo;
    return `${header(p.name, `до ${som(p.max)} · ${p.rate}% · до ${p.months} мес.`, 'products')}
    <div class="body">
      <div class="card">
        <div class="row"><span class="muted">Комиссия</span><b>${i.commission}</b></div>
        <div class="row"><span class="muted">Эффективная ставка</span><b>${i.effRate}</b></div>
        <div class="row"><span class="muted">Цели</span><span>${i.goals}</span></div>
      </div>
      <div class="card"><div class="muted">ОБЕСПЕЧЕНИЕ · НОВЫЙ КЛИЕНТ</div>
        ${i.guarantors.map(([a, b]) => `<div class="row"><span>${a}</span><b>${b}</b></div>`).join('')}</div>
      <button class="btn ghost" onclick="App.go('calc')">Рассчитать</button>
      <button class="btn orange" onclick="App.go('apply')">Подать заявку</button>
    </div>`;
  },
});
