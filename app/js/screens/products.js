// F-04 Список продуктов и карточка продукта
const productLine = p => `<button class="line" onclick="App.state.product='${p.id}'; App.go('product')">
  <span>${p.name}<small>до ${som(p.max)}, до ${monthsText(p.months)}</small></span><span class="end"><b>${String(p.rate).replace('.', ',')}%</b></span></button>`;

App.screen('products', {
  tab: 'home',
  render: () => `${header('Кредиты', 'От 10 000 сом', 'home')}
    <div class="body"><div class="list">${Data.products.map(productLine).join('')}</div></div>`,
});

App.screen('product', {
  tab: 'home',
  render: st => {
    const p = product(st.product), i = Data.productInfo;
    return `${header(p.name, `До ${som(p.max)} на срок до ${monthsText(p.months)}, ставка ${String(p.rate).replace('.', ',')}%`, 'products')}
    <div class="body">
      <div class="card">
        <div class="row"><span class="muted">Комиссия</span><b>${i.commission}</b></div>
        <div class="row"><span class="muted">Эффективная ставка</span><b>${i.effRate}</b></div>
        <div class="row"><span class="muted">Цели</span><span>${i.goals}</span></div>
      </div>
      <div class="card"><div class="muted"><b style="color:var(--text)">Что нужно новому клиенту</b></div>
        ${i.guarantors.map(([a, b]) => `<div class="row"><span>${a}</span><b>${b}</b></div>`).join('')}</div>
      <button class="btn ghost" onclick="App.go('calc')">Рассчитать</button>
      <button class="btn orange" onclick="App.go('apply')">Подать заявку</button>
    </div>`;
  },
});
