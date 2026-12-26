// F-10 Погашение: выбор суммы и способа, затем квитанция
const pay = { loan: 0, amountType: 'next', method: 0 };

App.screen('pay', {
  tab: 'loans',
  render: () => {
    const l = allLoans()[pay.loan];
    const amounts = { next: ['Очередной платёж', l.next], full: ['Досрочно', l.left] };
    const opt = (k) => `<span class="chip ${pay.amountType === k ? 'on' : ''}" onclick="pay.amountType='${k}'; App.refresh()">${amounts[k][0]}</span>`;
    return `${header('Погашение', `${l.name}, договор ${l.no}`, 'loans')}
    <div class="body">
      <div class="card"><div class="muted">Сумма к оплате</div><div class="big">${som(amounts[pay.amountType][1])}</div>
        <div class="chips">${opt('next')}${opt('full')}</div></div>
      <div class="muted" style="margin:8px 0">Способ оплаты</div>
      ${Data.payMethods.map((m, i) => `<div class="radio ${i === pay.method ? 'on' : ''}" onclick="pay.method=${i}; App.refresh()">
        <b>${m.name}</b><div class="muted">${m.note}</div></div>`).join('')}
      <button class="btn orange" onclick="App.go('receipt')">Оплатить через ${Data.payMethods[pay.method].name}</button>
    </div>`;
  },
});

App.screen('receipt', {
  tab: 'loans',
  render: () => {
    const l = allLoans()[pay.loan], sum = pay.amountType === 'next' ? l.next : l.left;
    return `${header('Платёж принят', '', 'loans')}
    <div class="body"><div class="card" style="text-align:center">
      <div style="color:var(--ok);zoom:1.8">${icon('check')}</div><div class="big">${som(sum)}</div>
      <div class="muted">${new Date().toLocaleString('ru-RU')}</div></div>
      <div class="card">
        <div class="row"><span class="muted">Договор</span><b>№ ${l.no}</b></div>
        <div class="row"><span class="muted">Канал</span><b>${Data.payMethods[pay.method].name}</b></div>
        <div class="row"><span class="muted">Остаток после зачисления</span><b>${som(l.left - sum)}</b></div>
      </div>
      <button class="btn ghost" onclick="alert('Квитанция: заглушка')">Квитанция</button>
      <button class="btn" onclick="App.go('loans')">Готово</button></div>`;
  },
});
