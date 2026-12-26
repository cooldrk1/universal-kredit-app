// Общий код: навигация, состояние, хелперы.
// Новый экран = файл в js/screens/ с App.screen('имя', {title, tab, render}) + <script> в index.html.
const App = {
  screens: {},
  state: { amount: 150000, months: 12, product: 'consumer' },
  tabs: [['home', 'Главная', 'home'], ['loans', 'Кредиты', 'loans'], ['branches', 'Филиалы', 'pin'], ['profile', 'Профиль', 'user']],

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

  refresh() { const y = window.scrollY; this.go(this.current, true); window.scrollTo(0, y); },

  // «Назад»: на предыдущий экран, а если истории нет — на fallback (или главную)
  // Экраны входа и «Заявка отправлена» пропускаем: на них не возвращаются.
  back(fallback = 'home') {
    let prev;
    do prev = this.history.pop(); while (prev && (prev === 'sent' || (prev === 'login' && Data.user.loggedIn)));
    this.go(prev || fallback, true);
  },

  renderTabs(active) {
    document.getElementById('tabbar').innerHTML = this.tabs
      .map(([id, label, ic]) => `<button class="${id === active ? 'on' : ''}" onclick="App.go('${id}')">${icon(ic)}${label}</button>`).join('');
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
// Неразрывные пробелы: сумма не переносится посередине. Проценты всегда с двумя знаками, чтобы столбец был ровным
const som = n => Math.round(n).toLocaleString('ru-RU').replace(/\s/g, '\u00a0') + '\u00a0сом';
const pct = n => n.toFixed(2).replace('.', ',') + '%';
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
  else if (back !== false && App.next !== 'home' && !App.tabs.some(t => t[0] === App.next)) click = `App.back('${back || 'home'}')`;
  const b = click ? `<button class="back" onclick="${click}" aria-label="Назад">${icon('back')}</button>` : '';
  return `<div class="head"><div style="display:flex;align-items:center">${b}<h1>${title}</h1></div>${sub ? `<small>${sub}</small>` : ''}</div>`;
}

// Блок «сумма + срок», общий для главной, калькулятора и заявки
function amountCard(st, terms = [6, 12, 24, 36, 48]) {
  const p = product(st.product), at = n => (n - 10000) / (p.max - 10000) * 100 + '%';
  st.amount = Math.min(st.amount, p.max); st.months = Math.min(st.months, p.months);
  amountCard.at = at;
  return `<div class="card">
    <div class="muted">Сумма кредита</div>
    <div class="big" id="amt">${som(st.amount)}</div>
    <input type="range" min="10000" max="${p.max}" step="5000" value="${st.amount}" style="--at:${at(st.amount)}" aria-label="Сумма кредита"
      oninput="App.state.amount=+this.value; amt.textContent=som(this.value); this.style.setProperty('--at', amountCard.at(+this.value))" onchange="App.refresh()">
    <div class="muted">Срок, месяцев</div>
    <div class="chips">${terms.filter(t => t <= p.months).map(t => `<span class="chip ${t === st.months ? 'on' : ''}"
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
const listItem = (ic, text, onclick, right = '') =>
  `<button class="line" onclick="${onclick}">${icon(ic)}<span>${text}</span><span class="end">${right || icon('next')}</span></button>`;
