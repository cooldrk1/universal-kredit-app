// Заявки клиента. Хранятся на сервере, приложение видит только свои: сервер узнаёт его по случайному ключу.
// Кабинет сотрудника — отдельный сайт (папка staff/), из приложения он недоступен.

// Статусы заявки: подпись и цвет плашки.
const STATUS = {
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
  askServer() {
    const typed = prompt('Адрес сервера. Он показан в кабинете сотрудника', this.server() || 'http://192.168.');
    if (typed === null) return false;
    const url = typed.trim().replace(/\/+$/, '');
    if (!/^https?:\/\/[\w.-]+(:\d+)?$/.test(url)) { alert('Адрес должен быть вида http://192.168.1.5:8085'); return false; }
    localStorage.setItem('uk-server', url);
    this.poll();
    return true;
  },

  request(method, path, body, done) {
    if (!this.web && !this.server()) return done('Не указан адрес сервера');
    const x = new XMLHttpRequest();
    x.open(method, this.server() + '/api/' + path);
    x.timeout = 20000;
    x.setRequestHeader('X-Client', this.key());
    x.onload = () => {
      let r = {};
      try { r = JSON.parse(x.responseText); } catch (e) { return done('Сервер ответил непонятно. Проверьте адрес'); }
      x.status === 200 ? done(null, r) : done(r.error || 'Ошибка сервера');
    };
    x.onerror = x.ontimeout = () => done('Нет связи с сервером. Проверьте Wi-Fi и адрес');
    if (body) x.setRequestHeader('Content-Type', 'application/json');
    x.send(body ? JSON.stringify(body) : null);
  },

  // Отправить изменение; ok вызывается только после ответа сервера
  busy: false,
  send(path, body, ok) {
    if (!this.web && !this.server() && !this.askServer()) return;
    if (this.busy) return;
    this.busy = true;
    this.request('POST', path, body, (err, app) => {
      this.busy = false;
      if (err) return alert(err);
      this.cache = this.cache.filter(a => a.id !== app.id).concat(app);
      ok(app);
    });
  },
  add(app, ok) { this.send('apps', app, ok); },
  act(id, action, body, ok) { this.send(`apps/${id}/${action}`, body || {}, ok); },

  last() { return this.cache[this.cache.length - 1]; },
  // Выданные кредиты считаем из подписанных заявок
  loans() {
    return this.cache.filter(a => a.status === 'issued').reverse().map(a => {
      const [y, m, d] = a.issued.split('-').map(Number), next = new Date(y, m, Math.min(d, 28));
      return { name: a.product, no: '06-2026-' + a.id.slice(3), left: a.approvedAmount, next: Math.round(monthly(a.approvedAmount, a.rate, a.months)),
        date: String(next.getDate()).padStart(2, '0') + '.' + String(next.getMonth() + 1).padStart(2, '0'), paid: 0, total: a.months, state: 'Активен' };
    });
  },

  onChange(cb) { this.listeners.push(cb); },
  poll() {
    if (this.busy) return;
    this.request('GET', 'apps', null, (err, apps) => {
      this.online = !err;
      if (err || this.busy || JSON.stringify(apps) === JSON.stringify(this.cache)) return;
      this.cache = apps;
      this.listeners.forEach(cb => cb());
    });
  },
  start() { this.poll(); setInterval(() => this.poll(), 3000); },
};
