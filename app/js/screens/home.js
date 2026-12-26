App.screen('home', {
  render: st => `
    ${header('Ваша история успеха начинается здесь', (Data.user.loggedIn ? 'Добрый день, ' + Data.user.name : 'Добрый день!') +
      ` <span style="float:right;cursor:pointer" onclick="App.go('notifications')">${icon('bell')} ${Data.notifications.filter(n => n.unread).length}</span>`)}
    <div class="body">
      ${amountCard(st)}
      <button class="btn orange" onclick="App.go('apply')">Получить кредит</button>
      <div class="quick">
        <div onclick="App.go('calc')"><b>${icon('calc')}</b>Калькулятор</div><div onclick="App.go('pay')"><b>${icon('loans')}</b>Погасить</div>
        <div onclick="App.go('branches')"><b>${icon('pin')}</b>Филиалы</div><div onclick="App.go('support')"><b>${icon('chat')}</b>Поддержка</div>
      </div>
      ${Store.last() ? `<div class="card row link" onclick="App.go('status')"><div><b>${Store.last().id ? 'Заявка ' + Store.last().id : 'Новая заявка'}</b>
        <div class="muted">${Store.last().product} · ${som(Store.last().amount)}</div></div>
        <span class="badge ${STATUS[Store.last().status].cls}">${STATUS[Store.last().status].label}</span></div>` : ''}
      <div class="card pay" style="margin-top:12px">
        <div class="row"><div><div class="muted">Платёж до ${Data.loans[0].date}</div><b style="font-size:20px">${som(Data.loans[0].next)}</b></div>
        <span class="badge" style="cursor:pointer" onclick="pay.loan=${Store.loans().length}; App.go('pay')">Оплатить</span></div>
      </div>
      <div class="row"><h3 style="margin:10px 0 4px">Продукты</h3><a class="muted" style="cursor:pointer" onclick="App.go('products')">Все</a></div>
      ${Data.products.slice(0, 3).map(p => `<div class="card row link" onclick="App.state.product='${p.id}'; App.go('product')"><div><b>${p.name}</b><div class="muted">до ${som(p.max)} · до ${p.months} мес.</div></div>
        <b style="color:var(--orange2)">${pct(p.rate)}</b></div>`).join('')}
    </div>`,
});
