// Общий код: навигация, состояние, хелперы.
// Новый экран = файл в js/screens/ с App.screen('имя', {title, tab, render}) + <script> в index.html.
const App = {
  screens: {},
  state: { amount: 150000, months: 12, product: 'consumer' },
  tabs: [['home', 'Главная'], ['loans', 'Кредиты'], ['branches', 'Филиалы'], ['profile', 'Профиль']],

  screen(name, def) { this.screens[name] = def; },

  history: [],

  // back = true: переход «назад», в историю не записываем
  go(name, back = false) {
    if (!back && this.current && this.current !== name) {
      this.history.push(this.current);
      if (this.history.length > 30) this.history.shift();
    }
    this.next = name;
    const s = this.screens[name];
    document.getElementById('screen').innerHTML = s.render(this.state);
    if (s.mounted) s.mounted(this.state);
    this.current = name;
    this.renderTabs(s.tab || name);
    document.getElementById('tabbar').style.display = s.noTabs ? 'none' : 'flex';
    window.scrollTo(0, 0);
  },

  refresh() { this.go(this.current, true); },

  // «Назад»: на предыдущий экран, а если истории нет — на fallback (или главную)
  // Экраны входа и «Заявка отправлена» пропускаем: на них не возвращаются.
  back(fallback = 'home') {
    let prev;
    do prev = this.history.pop(); while (prev && (prev === 'sent' || (prev === 'login' && Data.user.loggedIn)));
    this.go(prev || fallback, true);
  },

  renderTabs(active) {
    document.getElementById('tabbar').innerHTML = this.tabs
      .map(([id, label]) => `<button class="${id === active ? 'on' : ''}" onclick="App.go('${id}')">${label}</button>`).join('');
  },

  start(name) { this.go(Data.user.loggedIn ? name : 'login'); },
};

// Тёмная тема: включается в Профиле, запоминается в localStorage
const Theme = {
  dark: localStorage.getItem('uk-theme') === 'dark',
  apply() { document.documentElement.classList.toggle('dark', this.dark); },
  toggle() { this.dark = !this.dark; localStorage.setItem('uk-theme', this.dark ? 'dark' : 'light'); this.apply(); },
};
Theme.apply();

// Хелперы
const som = n => Math.round(n).toLocaleString('ru-RU') + ' сом';
const product = id => Data.products.find(p => p.id === id);

// Аннуитетный платёж в месяц
function monthly(amount, ratePct, months) {
  const r = ratePct / 100 / 12;
  return amount * r / (1 - Math.pow(1 + r, -months));
}

// Шапка экрана (оранжевая) с кнопкой «назад» на всех экранах, кроме главной.
// back: '' — на предыдущий экран; 'имя' — на предыдущий, а если его нет, на этот экран;
// {js: '...'} — свой обработчик (шаги внутри экрана); false — без кнопки.
function header(title, sub = '', back = '') {
  let click = '';
  if (back && back.js) click = back.js;
  else if (back !== false && App.next !== 'home') click = `App.back('${back || 'home'}')`;
  const b = click ? `<button class="back" onclick="${click}" title="Назад">‹</button>` : '';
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

// График платежей (аннуитет): [{n, main, pct, left}]
function schedule(amount, ratePct, months) {
  const r = ratePct / 100 / 12, m = monthly(amount, ratePct, months), rows = [];
  let left = amount;
  for (let n = 1; n <= months; n++) {
    const pct = left * r, main = m - pct;
    left = Math.max(0, left - main);
    rows.push({ n, main, pct, left });
  }
  return rows;
}

// Строка-ссылка в списке (иконка, текст, переход)
const listItem = (icon, text, onclick, right = '›') =>
  `<div class="row item" onclick="${onclick}"><span>${icon} ${text}</span><span class="muted">${right}</span></div>`;
