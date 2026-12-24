// F-11 Филиалы с фильтром по городу
let branchCity = 'Все';

App.screen('branches', {
  render: () => {
    const cities = ['Все', ...new Set(Data.branches.map(b => b.city))];
    const list = Data.branches.filter(b => branchCity === 'Все' || b.city === branchCity).sort((a, b) => a.km - b.km);
    return `${header('Филиалы', '15 офисов в 4 регионах')}
    <div class="body">
      <div class="card" style="height:140px;display:grid;place-items:center;color:var(--muted)">🗺 Здесь будет карта</div>
      <div class="chips" style="margin-bottom:12px">${cities.map(c => `<span class="chip ${c === branchCity ? 'on' : ''}"
        onclick="branchCity='${c}'; App.refresh()">${c}</span>`).join('')}</div>
      ${list.map(b => `<div class="card">
        <div class="row"><b>${b.city}, ${b.addr}</b><span class="muted">${b.km} км</span></div>
        <div class="muted">${b.phone}</div>
        <div class="chips" style="margin-top:8px"><a class="chip" href="tel:${b.phone}">📞 Позвонить</a>
          <span class="chip on" onclick="alert('Маршрут: заглушка')">➤ Маршрут</span></div>
      </div>`).join('')}
    </div>`;
  },
});
