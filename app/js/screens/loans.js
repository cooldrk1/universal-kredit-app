// Кредиты: выданные в демо (Store) + тестовые (Data)
const allLoans = () => [...Store.loans(), ...Data.loans];

App.screen('loans', {
  render: () => `
    ${header('Мои кредиты', allLoans().length + ' активных')}
    <div class="body">
      ${allLoans().map((l, i) => `<div class="card">
        <div class="row"><b>${l.name}</b><span class="badge ${l.state === 'Активен' ? 'ok' : 'bad'}">${l.state}</span></div>
        <div class="muted">Договор № ${l.no} · погашено ${l.paid} из ${l.total}</div>
        <div class="bar" style="margin:8px 0"><i style="width:${l.paid / l.total * 100}%"></i></div>
        <div class="row"><div><div class="muted">Остаток</div><b>${som(l.left)}</b></div>
          <div style="text-align:right"><div class="muted">Платёж ${l.date}</div><b style="color:var(--orange2)">${som(l.next)}</b></div></div>
        <button class="btn orange" onclick="pay.loan=${i}; App.go('pay')">Оплатить</button>
      </div>`).join('')}
    </div>`,
});
