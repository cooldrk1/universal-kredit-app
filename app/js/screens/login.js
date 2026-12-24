// F-01 Вход: телефон → код из SMS → PIN. Шаг в App.state.loginStep.
const login = { step: 'phone', pin: '' };

function pinKey(k) {
  login.pin = k === '⌫' ? login.pin.slice(0, -1) : (login.pin + k).slice(0, 4);
  if (login.pin.length === 4) { Data.user.loggedIn = true; login.step = 'phone'; login.pin = ''; App.go('home'); }
  else App.refresh();
}

const loginSteps = {
  phone: () => `${header('Добро пожаловать!', 'Войдите по номеру телефона — пароль не нужен')}
    <div class="body"><div class="card">
      <div class="muted">Номер телефона</div><input value="${Data.user.phone}">
      <button class="btn orange" onclick="login.step='sms'; App.refresh()">Получить код →</button>
      <label class="muted"><input type="checkbox" checked style="width:auto"> Принимаю условия и даю согласие на обработку данных</label>
    </div>
    <button class="btn ghost" onclick="App.go('home')">Продолжить как гость</button></div>`,
  sms: () => `${header('Вход', 'Код отправлен на ' + Data.user.phone, { js: "login.step='phone'; App.refresh()" })}
    <div class="body"><div class="card">
      <div class="muted">Введите код из SMS (любые 4 цифры)</div><input maxlength="4" placeholder="••••" style="font-size:24px;text-align:center">
      <button class="btn" onclick="login.step='pin'; App.refresh()">Подтвердить</button>
      <div class="muted">Код действует 5 минут. После 5 неверных попыток вход блокируется на 30 минут.</div>
    </div></div>`,
  pin: () => `${header('Защита входа', 'Придумайте PIN-код из 4 цифр',
    Data.user.loggedIn ? { js: "login.pin=''; login.step='phone'; App.back('profile')" } : { js: "login.pin=''; login.step='sms'; App.refresh()" })}
    <div class="body"><div class="card">
      <div class="pin">${[0, 1, 2, 3].map(i => `<i class="${i < login.pin.length ? 'f' : ''}"></i>`).join('')}</div>
      <div class="keys">${[1, 2, 3, 4, 5, 6, 7, 8, 9, '', 0, '⌫'].map(k => k === '' ? '<span></span>' : `<button onclick="pinKey('${k}')">${k}</button>`).join('')}</div>
    </div></div>`,
};

App.screen('login', { noTabs: true, render: () => loginSteps[login.step]() });
