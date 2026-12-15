// Общее хранилище заявок для приложения клиента и кабинета сотрудника.
// Живёт в localStorage браузера, поэтому решение сотрудника видно у клиента
// (откройте index.html и staff.html в одном браузере). В реальной системе здесь будет сервер/MFSys.

// Статусы заявки: подпись и цвет плашки. Меняйте тексты здесь.
const STATUS = {
  review:   { label: 'На рассмотрении', cls: '' },
  docs:     { label: 'Нужны документы', cls: '' },
  approved: { label: 'Одобрена',        cls: 'ok' },
  issued:   { label: 'Выдана',          cls: 'ok' },
  rejected: { label: 'Отказ',           cls: 'bad' },
  cancelled:{ label: 'Отменена',        cls: 'bad' },
};

// Причины отказа (видит только сотрудник; клиенту — вежливый текст без причины)
const REJECT_REASONS = ['Высокая долговая нагрузка', 'Плохая кредитная история', 'Паспорт не прошёл проверку', 'Не подтверждён доход', 'Другое'];

const Store = {
  KEY: 'uk-demo',
  // Запущено через Java (mvn javafx:run) — данные хранит Java-сервер, общий для обоих окон.
  // Открыто файлом в браузере — данные в localStorage.
  server: location.protocol.startsWith('http'),
  raw() {
    if (!this.server) return localStorage.getItem(this.KEY);
    const x = new XMLHttpRequest(); x.open('GET', '/api/store', false); x.send(); return x.responseText || null;
  },
  load() { return JSON.parse(this.raw() || '{"apps":[],"loans":[]}'); },
  save(db) {
    const s = JSON.stringify(db);
    if (!this.server) return localStorage.setItem(this.KEY, s);
    const x = new XMLHttpRequest(); x.open('PUT', '/api/store', false); x.send(s);
  },
  apps() { return this.load().apps; },
  app(id) { return this.apps().find(a => a.id === id); },
  // Последняя заявка клиента (в демо клиент один)
  last() { const a = this.apps(); return a[a.length - 1]; },
  add(app) { const db = this.load(); db.apps.push(app); this.save(db); return app; },
  update(id, patch, note) {
    const db = this.load(), a = db.apps.find(x => x.id === id);
    Object.assign(a, patch);
    if (note) a.history.push({ t: new Date().toLocaleString('ru-RU'), note });
    this.save(db); return a;
  },
  loans() { return this.load().loans; },
  addLoan(loan) { const db = this.load(); db.loans.unshift(loan); this.save(db); },
  reset() { this.server ? this.save({ apps: [], loans: [] }) : localStorage.removeItem(this.KEY); },
  // Вызвать cb, когда данные поменялись в другом окне (событие браузера + проверка раз в 1,5 с для окон JavaFX)
  onChange(cb) {
    let last = this.raw();
    const check = () => { const now = this.raw(); if (now !== last) { last = now; cb(); } };
    window.addEventListener('storage', check);
    setInterval(check, 1500);
  },
};

// Имитация внешних проверок (паспорт + селфи, Тундук, кредитное бюро «Ишеним»).
// Результаты подставные; правьте под нужный сценарий показа.
function runChecks(app) {
  const debt = app.expenses || 0, income = app.income || 0;
  return {
    passport: app.photos && app.photos.front && app.photos.selfie
      ? { ok: true, text: 'Лицо на селфи совпадает с фото в паспорте (совпадение 94%)' }
      : { ok: false, text: 'Фото паспорта и селфи не загружены — проверьте личность в филиале' },
    tunduk:   { ok: true, text: `ФИО и ПИН подтверждены в ГРС через Тундук. Паспорт действителен до ${app.passportTill || '—'}` },
    bureau:   { ok: debt < income / 2, text: `«Ишеним»: 2 закрытых кредита без просрочек, активных — ${debt ? 1 : 0}, рейтинг ${debt < income / 2 ? 'B+' : 'C'}` },
  };
}
