// Заявка на кредит: 4 шага. Поля формы хранятся в draft; тексты шагов — в STEP_NAMES.
const STEP_NAMES = ['Условия', 'Личные данные', 'Доход и фото', 'Подписание'];
const PURPOSES = ['Оборотные средства', 'Оборудование', 'Ремонт', 'Покупка техники', 'Авто', 'Другое'];
const INCOME_SOURCES = ['Свой бизнес', 'По найму', 'Хозяйство'];

let applyStep = 1;
const PHOTOS_REQUIRED = false; // false — можно подать заявку без фото (только для локального просмотра демо)
const draft = {
  purpose: 'Покупка техники', fio: 'Асанова Айгуль Маратовна', pin: '21503199000123', passportTill: '2031-08-14',
  phone2: '', address: 'Чуйская обл., г. Кант, ул. Ленина 12', branch: 'Кант, ул. Ленина 90а',
  source: 'Свой бизнес', activity: 'Торговля одеждой, рынок «Дордой»', income: 60000, expenses: 15000,
  photos: {}, consent: true,
};

// Поле формы: f('ключ', 'Подпись', тип)
const f = (key, label, type = 'text') =>
  `<div class="muted">${label}</div><input type="${type}" value="${esc(draft[key])}" oninput="draft['${key}']=${type === 'number' ? '+this.value' : 'this.value'}">`;

// Фото: камера на телефоне, выбор файла на компьютере. Превью хранится в draft.photos.
const photo = (key, label) => `<label class="radio ${draft.photos[key] ? 'on' : ''}" style="display:block;text-align:center">
  ${draft.photos[key] ? `<img src="${draft.photos[key]}" style="max-height:70px;border-radius:8px"><br>✓ ${label}` : icon('camera') + ' ' + label}
  <input type="file" accept="image/*" capture="environment" hidden onchange="takePhoto(this,'${key}')"></label>`;

function takePhoto(input, key) {
  const r = new FileReader();
  r.onload = () => {
    // Уменьшаем до 1280 px: снимок с камеры весит несколько мегабайт
    const im = new Image();
    im.onload = () => {
      const k = Math.min(1, 1280 / Math.max(im.width, im.height)), c = document.createElement('canvas');
      c.width = Math.round(im.width * k); c.height = Math.round(im.height * k);
      c.getContext('2d').drawImage(im, 0, 0, c.width, c.height);
      draft.photos[key] = c.toDataURL('image/jpeg', 0.8); App.refresh();
    };
    im.onerror = () => alert('Не удалось открыть фото. Выберите JPG или PNG');
    im.src = r.result;
  };
  if (input.files[0]) r.readAsDataURL(input.files[0]);
}

// Возраст по ПИН (цифры 2–9 = ДДММГГГГ)
function ageFromPin(pin) {
  const d = pin.slice(1, 3), m = pin.slice(3, 5), y = pin.slice(5, 9);
  const age = (Date.now() - new Date(`${y}-${m}-${d}`)) / 31557600000;
  return isNaN(age) ? 0 : Math.floor(age);
}

// Проверки шагов: вернуть текст ошибки или ''
const stepErrors = {
  2: () => !/^[12]\d{13}$/.test(draft.pin) ? 'ПИН: 14 цифр, начинается с 1 или 2'
         : (ageFromPin(draft.pin) < 21 || ageFromPin(draft.pin) > 70) ? 'Кредит выдаётся с 21 до 70 лет'
         : new Date(draft.passportTill) < new Date() ? 'Паспорт просрочен' : '',
  // Фото паспорта и селфи обязательны; для локального показа можно поставить PHOTOS_REQUIRED = false.
  3: () => PHOTOS_REQUIRED && !(draft.photos.front && draft.photos.back && draft.photos.selfie) ? 'Добавьте 3 фото: паспорт с двух сторон и селфи с паспортом'
         : !draft.consent ? 'Нужно согласие на проверку' : '',
};

const applySteps = {
  1: st => {
    const p = product(st.product), m = monthly(st.amount, p.rate, st.months);
    const g = Data.productInfo.guarantors.find((_, i, all) => st.amount <= [100000, 200000, 400000, Infinity][i]);
    return `${amountCard(st)}
    <div class="card"><div class="muted">Цель кредита</div><div class="chips">${PURPOSES.map(x =>
      `<span class="chip ${x === draft.purpose ? 'on' : ''}" onclick="draft.purpose='${x}'; App.refresh()">${x}</span>`).join('')}</div></div>
    <div class="card" style="background:var(--soft)">Для ${som(st.amount)}: ${g[1]} (новый клиент)</div>
    <div class="card pay">
      <div class="row"><span class="muted">Платёж в месяц*</span><b style="font-size:20px">${som(m)}</b></div>
      <div class="row"><span class="muted">Ставка</span><span>${pct(p.rate)}</span></div>
      <div class="row"><span class="muted">Переплата</span><span>${som(m * st.months - st.amount)}</span></div>
    </div>`;
  },
  2: () => `<div class="card">${f('fio', 'ФИО')}${f('pin', 'ПИН (14 цифр)')}
    <div class="muted">Возраст по ПИН: ${ageFromPin(draft.pin)}</div><br>
    ${f('passportTill', 'Паспорт действует до', 'date')}
    <div class="muted">Телефон (вход)</div><input value="${Data.user.phone}" disabled>
    ${f('phone2', 'Доп. телефон (необязательно)')}${f('address', 'Адрес проживания')}
    <div class="muted">Ближайший филиал</div><select onchange="draft.branch=this.value">${Data.branches.map(b =>
      `<option ${draft.branch.startsWith(b.city) ? 'selected' : ''}>${b.city}, ${b.addr}</option>`).join('')}</select></div>`,
  3: st => {
    const m = monthly(st.amount, product(st.product).rate, st.months);
    const heavy = m > (draft.income - draft.expenses) / 2;
    return `<div class="card"><div class="muted">Источник дохода</div><div class="chips">${INCOME_SOURCES.map(x =>
      `<span class="chip ${x === draft.source ? 'on' : ''}" onclick="draft.source='${x}'; App.refresh()">${x}</span>`).join('')}</div><br>
      ${f('activity', 'Вид деятельности / место работы')}${f('income', 'Доход в месяц, сом', 'number')}${f('expenses', 'Расходы и кредиты в месяц, сом', 'number')}
      <button class="chip" onclick="App.refresh()">Пересчитать нагрузку</button></div>
    ${heavy ? `<div class="card" style="background:var(--warn)">Платёж может быть слишком высоким для вашего дохода. Подать заявку всё равно можно.</div>` : ''}
    <div class="card"><div class="muted">Фото для проверки личности${PHOTOS_REQUIRED ? '' : ' (пока необязательно)'}</div>
      ${photo('front', 'Паспорт, лицевая')}${photo('back', 'Паспорт, обратная')}${photo('selfie', 'Селфи с паспортом')}</div>
    <label class="card muted" style="display:block"><input type="checkbox" ${draft.consent ? 'checked' : ''} style="width:auto"
      onchange="draft.consent=this.checked"> Согласен(на) на обработку данных, проверку через Тундук и запрос в кредитное бюро «Ишеним»</label>`;
  },
  4: st => `<div class="card">
    <div class="row"><span class="muted">Продукт</span><b>${product(st.product).name}</b></div>
    <div class="row"><span class="muted">Сумма · срок</span><b>${som(st.amount)} · ${st.months} мес.</b></div>
    <div class="row"><span class="muted">Цель</span><b>${draft.purpose}</b></div>
    <div class="row"><span class="muted">Филиал</span><b>${draft.branch}</b></div>
    <a class="muted" style="cursor:pointer" onclick="applyStep=1; App.refresh()">Изменить данные</a></div>
    <div class="card" style="text-align:center"><b>Код из SMS</b><div class="muted">Отправили на ${Data.user.phone} (любые 4 цифры)</div>
      <input id="sms" maxlength="4" placeholder="••••" style="font-size:24px;text-align:center"></div>
    <div class="muted" style="text-align:center">Код — простая электронная подпись заявки. Он не обязывает брать кредит.</div>`,
};

function applyNext() {
  const err = stepErrors[applyStep] && stepErrors[applyStep]();
  if (err) return alert(err);
  if (applyStep < 4) { applyStep++; return App.go('apply', true); }
  if (!/^\d{4}$/.test(document.getElementById('sms').value)) return alert('Введите 4 цифры кода');
  submitApplication();
}

function submitApplication() {
  const st = App.state;
  Store.add({ ...draft, product: product(st.product).name, amount: st.amount, months: st.months, phone: Data.user.phone },
    () => { applyStep = 1; draft.photos = {}; App.go('sent'); });
}

App.screen('apply', {
  tab: 'home',
  render: st => {
    if (!Data.user.loggedIn) return `${header('Заявка на кредит', '', 'home')}<div class="body"><div class="card">
      Чтобы подать заявку и видеть свои кредиты, войдите по номеру телефона.
      <button class="btn orange" onclick="App.go('login')">Войти</button></div></div>`;
    const open = Store.last();
    if (open && ['waiting', 'review', 'docs', 'approved'].includes(open.status)) return `${header('Заявка на кредит', '', 'home')}<div class="body"><div class="card">
      У вас уже есть открытая заявка ${open.id}. Новую можно подать, когда эта закроется.
      <button class="btn" onclick="App.go('status')">Открыть заявку</button></div></div>`;
    return `${header('Заявка на кредит', `Шаг ${applyStep} из 4 · ${STEP_NAMES[applyStep - 1]}`, applyStep > 1 ? { js: 'applyStep--; App.refresh()' } : 'home')}
    <div class="body">
      ${applySteps[applyStep](st)}
      <button class="btn ${applyStep === 4 ? 'orange' : ''}" onclick="applyNext()">${applyStep === 4 ? 'Подписать и отправить' : 'Далее'}</button>
      ${applyStep > 1 ? `<button class="btn ghost" onclick="applyStep--; App.refresh()">Назад</button>` : ''}
    </div>`;
  },
});

App.screen('sent', {
  noTabs: true,
  render: () => `<div style="padding:80px 24px;text-align:center">
    <div style="font-size:64px;background:linear-gradient(135deg,var(--orange),var(--orange2));color:#fff;width:120px;height:120px;border-radius:50%;margin:0 auto;display:grid;place-items:center">✓</div>
    <h2 style="color:var(--accent)">${Store.pending() ? 'Заявка сохранена' : 'Заявка отправлена!'}</h2>
    <div class="muted">${Store.pending() ? 'Ноутбук специалиста не на связи. Отправим сами, когда он появится в этой сети Wi-Fi.' : 'Специалист уже видит её на своём компьютере. Решение придёт сюда.'}</div><br>
    ${Store.pending() ? '' : `<span class="badge">№ ${Store.last().id}</span><br><br>`}
    <button class="btn" onclick="App.go('status')">Отслеживать статус</button>
    <button class="btn ghost" onclick="App.go('home')">На главную</button></div>`,
});
