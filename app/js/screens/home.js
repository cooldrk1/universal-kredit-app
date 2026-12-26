// F-02 Главная: расчёт, заявка, ближайший платёж, продукты
App.screen('home', {
  render: st => {
    const a = Store.last(), unread = Data.notifications.filter(n => n.unread).length, l = Data.loans[0];
    return `<div class="hello">${Data.user.loggedIn ? 'Здравствуйте, ' + Data.user.name : 'Здравствуйте!'}
      <button class="bell" onclick="App.go('notifications')" aria-label="Уведомления: ${unread}">${icon('bell')}${unread ? `<i>${unread}</i>` : ''}</button></div>
    ${amountCard(st)}
    <div class="body">
      <button class="btn orange" style="margin-top:16px" onclick="App.go('apply')">Подать заявку</button>
      ${a ? `<div class="list"><button class="line" onclick="App.go('status')">${icon('doc')}<span><b>${a.id ? 'Заявка ' + a.id : 'Новая заявка'}</b><small>${som(a.approvedAmount || a.amount)} на ${monthsText(a.months)}</small></span>
        <span class="badge ${STATUS[a.status].cls}">${STATUS[a.status].label}</span></button></div>` : ''}
      <div class="list"><button class="line" onclick="pay.loan=${Store.loans().length}; App.go('pay')">${icon('clock')}<span><b>${som(l.next)} до ${l.date}</b><small>${l.name}</small></span>
        <span class="end" style="color:var(--accent);font-weight:700">Оплатить</span></button></div>
      <div class="tiles">
        <button onclick="App.go('calc')">${icon('calc')}Расчёт</button><button onclick="App.go('pay')">${icon('loans')}Погасить</button>
        <button onclick="App.go('branches')">${icon('pin')}Филиалы</button><button onclick="App.go('support')">${icon('chat')}Помощь</button>
      </div>
      <div class="sec">Кредиты<button onclick="App.go('products')">Все ${Data.products.length}</button></div>
      <div class="list">${Data.products.slice(0, 3).map(productLine).join('')}</div>
    </div>`;
  },
});
