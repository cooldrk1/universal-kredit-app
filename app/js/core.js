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
const som = n => Math.round(n).toLocaleString('ru-RU') + ' сом';
const product = id => Data.products.find(p => p.id === id);

// Аннуитетный платёж в месяц
function monthly(amount, ratePct, months) {
  const r = ratePct / 100 / 12;
  return amount * r / (1 - Math.pow(1 + r, -months));
}

// Шапка экрана с кнопкой «назад» на всех экранах, кроме главной.
// back: '' — на предыдущий экран; 'имя' — на предыдущий, а если его нет, на этот экран;
// {js: '...'} — свой обработчик (шаги внутри экрана); false — без кнопки.
function header(title, sub = '', back = '') {
  let click = '';
  if (back && back.js) click = back.js;
  else if (back !== false && App.next !== 'home' && !App.tabs.some(t => t[0] === App.next)) click = `App.back('${back || 'home'}')`;
  const b = click ? `<button class="back" onclick="${click}" aria-label="Назад">${icon('back')}</button>` : '';
  return `<div class="head">${b}<h1>${title}</h1>${sub ? `<p>${sub}</p>` : ''}</div>`;
}

// Форма кредита: столбик = месяц, высота показывает платёж, оранжевая часть = проценты.
// Чем длиннее срок, тем ниже столбики и тем больше оранжевого.
const loanShape = {
  bars(st) {
    const p = product(st.product), rows = schedule(st.amount, p.rate, st.months);
    const top = monthly(st.amount, p.rate, 6), pay = monthly(st.amount, p.rate, st.months);
    const size = .75 + .25 * Math.sqrt(st.amount / p.max);
    return Array.from({ length: p.months }, (_, i) => rows[i]
      ? `<i style="height:${Math.max(6, Math.sqrt(pay / top) * 100 * size)}%"><u style="height:${rows[i].pct / pay * 100}%"></u></i>` : '<i class="no"></i>').join('');
  },
  paint() {
    const st = App.state, p = product(st.product), m = monthly(st.amount, p.rate, st.months), el = id => document.getElementById(id);
    if (!el('shape')) return;
    el('amt').textContent = Math.round(st.amount).toLocaleString('ru-RU');
    el('shape').innerHTML = this.bars(st);
    el('perMonth').textContent = som(m);
    el('extra').textContent = som(m * st.months - st.amount);
    el('range').style.setProperty('--at', (st.amount - 10000) / (p.max - 10000) * 100 + '%');
  },
};
const plural = (n, one, few, many) => n % 10 === 1 && n % 100 !== 11 ? one : [2, 3, 4].includes(n % 10) && ![12, 13, 14].includes(n % 100) ? few : many;
const monthsText = n => `${n} ${plural(n, 'месяц', 'месяца', 'месяцев')}`;

// Блок «сумма + срок», общий для главной, калькулятора и заявки
function amountCard(st, terms = [6, 12, 24, 36, 48, 60]) {
  const p = product(st.product);
  st.amount = Math.min(st.amount, p.max); st.months = Math.min(st.months, p.months);
  setTimeout(() => loanShape.paint());
  return `<section class="loan">
    <label class="ask" for="range">Сумма кредита</label>
    <div class="sum"><span id="amt"></span> <small>сом</small></div>
    <input type="range" id="range" min="10000" max="${p.max}" step="5000" value="${st.amount}" oninput="App.state.amount=+this.value; loanShape.paint()">
    <div class="shape" id="shape" role="img" aria-label="Платежи по месяцам"></div>
    <div class="legend"><span>долг</span><span>проценты</span></div>
    <div class="pair"><div><b id="perMonth"></b>в месяц</div><div><b id="extra"></b>переплата</div></div>
    <div class="chips" role="group" aria-label="Срок в месяцах">${terms.filter(t => t <= p.months).map(t => `<button class="chip ${t === st.months ? 'on' : ''}"
      onclick="App.state.months=${t}; App.refresh()">${t}${t === st.months ? ' мес.' : ''}</button>`).join('')}</div>
  </section>`;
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
