// F-03 График платежей по текущему расчёту
App.screen('schedule', {
  tab: 'home',
  render: st => {
    const p = product(st.product), rows = schedule(st.amount, p.rate, st.months);
    const f = n => Math.round(n).toLocaleString('ru-RU');
    return `${header('График платежей', `${som(st.amount)} · ${st.months} мес. · ${p.rate}% · аннуитет`, 'calc')}
    <div class="body"><div class="card"><table>
      <tr><th>№</th><th>Осн. долг</th><th>Проценты</th><th>Остаток</th></tr>
      ${rows.map(r => `<tr><td>${r.n}</td><td>${f(r.main)}</td><td>${f(r.pct)}</td><td>${f(r.left)}</td></tr>`).join('')}
      <tr><th>Итого</th><th>${f(st.amount)}</th><th>${f(rows.reduce((s, r) => s + r.pct, 0))}</th><th></th></tr>
    </table></div>
    <button class="btn ghost" onclick="alert('Скачать PDF: заглушка')">⬇ Скачать PDF</button></div>`;
  },
});
