// F-11 Филиалы с фильтром по городу
let branchCity = 'Все';

App.screen('branches', {
  render: () => {
    const cities = ['Все', ...new Set(Data.branches.map(b => b.city))];
    const list = Data.branches.filter(b => branchCity === 'Все' || b.city === branchCity).sort((a, b) => a.km - b.km);
    return `${header('Филиалы', 'Адреса и телефоны')}
    <div class="body">
      <div class="card"><div class="chips">${cities.map(c => `<span class="chip ${c === branchCity ? 'on' : ''}"
        onclick="branchCity='${c}'; App.refresh()">${c}</span>`).join('')}</div></div>
      ${list.map(b => `<div class="card">
        <div class="row"><b>${b.city}, ${b.addr}</b><span class="muted">${String(b.km).replace('.', ',')} км</span></div>
        <div class="muted">${b.phone}</div>
        <div class="chips" style="margin-top:8px"><a class="chip" href="tel:${b.phone}">Позвонить</a>
          <span class="chip on" onclick="alert('Маршрут: заглушка')">Маршрут</span></div>
      </div>`).join('')}
    </div>`;
  },
});
