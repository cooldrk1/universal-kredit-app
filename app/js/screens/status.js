App.screen('status', {
  render: st => {
    const a = Data.application, now = 1; // индекс текущего шага статуса
    return `
    ${header('Заявка ' + a.id, som(st.amount) + ' · ' + st.months + ' мес.')}
    <div class="body">
      <div class="card"><span class="badge">На рассмотрении</span>
        ${Data.statusSteps.map((s, i) => `<div class="step"><span class="dot ${i < now ? 'done' : i === now ? 'now' : ''}"></span>
          <div ${i > now ? 'class="muted"' : ''}>${s}</div></div>`).join('')}
      </div>
      <div class="card row"><div><b>Бакыт Кадыров</b><div class="muted">Кредитный специалист · Кант</div></div>
        <button class="btn" style="width:auto;margin:0;padding:10px 14px">📞</button></div>
      <button class="btn ghost" onclick="App.go('home')">На главную</button>
    </div>`;
  },
});
