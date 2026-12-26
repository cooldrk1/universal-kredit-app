// Кредиты: выданные в демо (Store) + тестовые (Data)
const allLoans = () => [...Store.loans(), ...Data.loans];

App.screen('loans', {
  render: () => {
    const all = allLoans();
    return `${header('Мои кредиты', `Осталось вернуть ${som(all.reduce((s, l) => s + l.left, 0))}`)}
    <div class="body">
      ${all.map((l, i) => { const ok = l.state === 'Активен'; return `<div class="card">
        <div class="row" style="padding-top:0"><b style="font-size:18px">${l.name}</b>${ok ? '' : `<span class="badge bad">${l.state}</span>`}</div>
        <div class="big">${som(l.left)}</div><div class="muted">осталось, оплачено ${l.paid} из ${monthsText(l.total)}</div>
        <div class="months" role="img" aria-label="Оплачено ${l.paid} из ${l.total}">${Array.from({ length: l.total }, (_, n) => `<i class="${n < l.paid ? 'paid' : n === l.paid ? (ok ? 'next' : 'late') : ''}"></i>`).join('')}</div>
        <button class="btn ${ok ? '' : 'orange'}" style="margin-bottom:0" onclick="pay.loan=${i}; App.go('pay')">${ok ? `Оплатить ${som(l.next)} до ${l.date}` : `Погасить просрочку, ${som(l.next)}`}</button>
      </div>`; }).join('')}
    </div>`;
  },
});
