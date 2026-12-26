// Заявки клиента. Хранятся на сервере, приложение видит только свои: сервер узнаёт его по случайному ключу.
// Кабинет сотрудника — отдельный сайт (папка staff/), из приложения он недоступен.

// Статусы заявки: подпись и цвет плашки.
const STATUS = {
  waiting:  { label: 'Ждёт отправки',   cls: '' },
  review:   { label: 'На рассмотрении', cls: '' },
  docs:     { label: 'Нужны документы', cls: '' },
  approved: { label: 'Одобрена',        cls: 'ok' },
  issued:   { label: 'Выдана',          cls: 'ok' },
  rejected: { label: 'Отказ',           cls: 'bad' },
  cancelled:{ label: 'Отменена',        cls: 'bad' },
};

// Текст от пользователя или с сервера перед вставкой в HTML
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

const Store = {
  web: location.protocol.startsWith('http'), // открыто с сервера; иначе приложение на телефоне
  cache: [], listeners: [], online: null,

  key() {
    let k = localStorage.getItem('uk-key');
    if (!k) {
      k = [...crypto.getRandomValues(new Uint8Array(32))].map(b => b.toString(16).padStart(2, '0')).join('');
      localStorage.setItem('uk-key', k);
    }
    return k;
  },
  server() { return this.web ? '' : localStorage.getItem('uk-server'); },
  setServer(url, id) {
    localStorage.setItem('uk-server', url);
    id ? localStorage.setItem('uk-id', id) : localStorage.removeItem('uk-id');
    this.poll();
  },
  askServer() {
    const typed = prompt('Адрес сервера. Он показан внизу окна на ноутбуке', this.server() || 'http://192.168.');
    if (typed === null) return false;
    const url = typed.trim().replace(/\/+$/, '');
    if (!/^https?:\/\/[\w.-]+(:\d+)?$/.test(url)) { alert('Адрес должен быть вида http://192.168.1.5:8085'); return false; }
    this.setServer(url);
    return true;
  },

  // Поиск ноутбука в Wi-Fi делает Android-оболочка, ответ приходит в found()
  lastFind: 0, refused: null,
  find(now) {
    if (this.web || !window.Phone || (!now && Date.now() - this.lastFind < 12000)) return;
    this.lastFind = Date.now();
    if (now) this.refused = null;
    Phone.find();
  },
  found(url, id, name) {
    if (localStorage.getItem('uk-id') === id) { if (this.server() !== url) this.setServer(url, id); return; } // свой ноутбук, сменился адрес
    if (this.server() && this.online || this.refused === id) return;
    if (confirm(`Найден ноутбук «${name}». Отправлять заявки на него?`)) this.setServer(url, id);
    else this.refused = id;
  },

  request(method, path, body, done) {
    if (!this.web && !this.server()) return done('Ноутбук ещё не найден. Подключите телефон к той же сети Wi-Fi', null, true);
    const x = new XMLHttpRequest();
    x.open(method, this.server() + '/api/' + path);
    x.timeout = 20000;
    x.setRequestHeader('X-Client', this.key());
    x.onload = () => {
      let r = {};
      try { r = JSON.parse(x.responseText); } catch (e) { return done('Сервер ответил непонятно. Проверьте адрес'); }
      x.status === 200 ? done(null, r) : done(r.error || 'Ошибка сервера', null, false, x.status);
    };
    x.onerror = x.ontimeout = () => done('Нет связи с ноутбуком. Подключите телефон к той же сети Wi-Fi и откройте программу на ноутбуке', null, true);
    if (body) x.setRequestHeader('Content-Type', 'application/json');
    x.send(body ? JSON.stringify(body) : null);
  },

  // Отправить изменение; ok вызывается только после ответа сервера
  busy: false,
  send(path, body, ok, fail) {
    if (this.busy) return;
    this.busy = true;
    this.request('POST', path, body, (err, app, offline, code) => {
      this.busy = false;
      if (err) return fail ? fail(err, offline, code) : alert(err);
      this.cache = this.cache.filter(a => a.id !== app.id).concat(app);
      ok(app);
    });
  },
  act(id, action, body, ok) { this.send(`apps/${id}/${action}`, body || {}, ok); },

  // Новая заявка. Нет связи — ждёт на телефоне и уходит сама, когда ноутбук снова рядом
  pending() { try { return JSON.parse(localStorage.getItem('uk-pending')); } catch (e) { return null; } },
  add(app, ok) {
    this.send('apps', app, ok, (err, offline) => {
      if (!offline) return alert(err);
      try { localStorage.setItem('uk-pending', JSON.stringify(app)); } catch (e) { return alert(err); } // фото не поместились
      this.find(); ok();
    });
  },
  flush(loud) {
    const app = this.pending();
    if (!app) return;
    const clear = () => { localStorage.removeItem('uk-pending'); this.changed(); };
    this.send('apps', app, clear, (err, offline, code) => {
      if (offline) return loud && (this.find(true), alert(err));
      if (code >= 500) return;
      clear();                       // 409 — сервер получил её в прошлый раз, ответ потерялся
      if (code !== 409) alert('Заявка не принята: ' + err);
      this.poll();
    });
  },
  drop() { localStorage.removeItem('uk-pending'); },

  last() {
    const p = this.pending();
    return p ? { ...p, id: '', status: 'waiting', rate: product(App.state.product).rate } : this.cache[this.cache.length - 1];
  },
  // Выданные кредиты считаем из подписанных заявок
  loans() {
    return this.cache.filter(a => a.status === 'issued').reverse().map(a => {
      const [y, m, d] = a.issued.split('-').map(Number), next = new Date(y, m, Math.min(d, 28));
      return { name: a.product, no: '06-2026-' + a.id.slice(3), left: a.approvedAmount, next: Math.round(monthly(a.approvedAmount, a.rate, a.months)),
        date: String(next.getDate()).padStart(2, '0') + '.' + String(next.getMonth() + 1).padStart(2, '0'), paid: 0, total: a.months, state: 'Активен' };
    });
  },

  onChange(cb) { this.listeners.push(cb); },
  changed() { this.listeners.forEach(cb => cb()); },
  poll() {
    if (this.busy) return;
    this.request('GET', 'apps', null, (err, apps) => {
      this.online = !err;
      if (err) return this.find();
      if (this.busy) return;
      if (this.pending()) this.flush();
      if (JSON.stringify(apps) === JSON.stringify(this.cache)) return;
      this.cache = apps;
      this.changed();
    });
  },
  start() { this.poll(); setInterval(() => this.poll(), 3000); },
};
