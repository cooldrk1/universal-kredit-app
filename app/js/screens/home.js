App.screen('home', {
  render: st => `
    ${header('Ваша история успеха начинается здесь', 'Добрый день, ' + Data.user.name)}
    <div class="body">
      ${amountCard(st)}
      <button class="btn orange" onclick="App.go('apply')">Получить кредит →</button>
      <div class="card pay" style="margin-top:12px">
        <div class="row"><div><div class="muted">Платёж до ${Data.loans[0].date}</div><b style="font-size:20px">${som(Data.loans[0].next)}</b></div>
        <span class="badge" onclick="App.go('loans')">Оплатить</span></div>
      </div>
      <h3>Продукты</h3>
      ${Data.products.map(p => `<div class="card row"><div><b>${p.name}</b><div class="muted">до ${som(p.max)} · до ${p.months} мес.</div></div>
        <b style="color:var(--orange2)">${p.rate}%</b></div>`).join('')}
    </div>`,
});
