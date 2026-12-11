// Общий код: навигация, состояние, хелперы.
// Новый экран = файл в js/screens/ с App.screen('имя', {title, tab, render}) + <script> в index.html.
const App = {
  screens: {},
  state: { amount: 150000, months: 12, product: 'consumer' },
  tabs: [['home', 'Главная'], ['calc', 'Калькулятор'], ['loans', 'Кредиты'], ['status', 'Заявка']],

  screen(name, def) { this.screens[name] = def; },

  go(name) {
    const s = this.screens[name];
    document.getElementById('screen').innerHTML = s.render(this.state);
    if (s.mounted) s.mounted(this.state);
    this.current = name;
    this.renderTabs(s.tab || name);
    window.scrollTo(0, 0);
  },

  refresh() { this.go(this.current); },

  renderTabs(active) {
    document.getElementById('tabbar').innerHTML = this.tabs
      .map(([id, label]) => `<button class="${id === active ? 'on' : ''}" onclick="App.go('${id}')">${label}</button>`).join('');
  },

  start(name) { this.go(name); },
};

// Хелперы
const som = n => Math.round(n).toLocaleString('ru-RU') + ' сом';
const product = id => Data.products.find(p => p.id === id);

// Аннуитетный платёж в месяц
function monthly(amount, ratePct, months) {
  const r = ratePct / 100 / 12;
  return amount * r / (1 - Math.pow(1 + r, -months));
}

// Шапка экрана (оранжевая), back = имя экрана для кнопки «назад»
function header(title, sub = '', back = '') {
  const b = back ? `<button class="back" onclick="App.go('${back}')">‹</button>` : '';
  return `<div class="head"><div style="display:flex;align-items:center">${b}<h1>${title}</h1></div><small>${sub}</small></div>`;
}

// Блок «сумма + срок», общий для главной, калькулятора и заявки
function amountCard(st, terms = [6, 12, 24, 36, 48]) {
  return `<div class="card">
    <div class="muted">Сумма кредита</div>
    <div class="big" id="amt">${som(st.amount)}</div>
    <input type="range" min="10000" max="${product(st.product).max}" step="5000" value="${st.amount}"
      oninput="App.state.amount=+this.value; amt.textContent=som(this.value)" onchange="App.refresh()">
    <div class="muted">Срок, месяцев</div>
    <div class="chips">${terms.map(t => `<span class="chip ${t === st.months ? 'on' : ''}"
      onclick="App.state.months=${t}; App.refresh()">${t}</span>`).join('')}</div>
  </div>`;
}
