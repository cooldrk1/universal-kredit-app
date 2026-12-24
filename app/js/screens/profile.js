// F-12 Уведомления, F-13 Профиль, F-14 Поддержка
App.screen('notifications', {
  tab: 'home',
  render: () => `${header('Уведомления', '', 'home')}
    <div class="body"><div class="card">
      ${Data.notifications.map(n => `<div class="item ${n.unread ? 'unread' : ''}" onclick="this.classList.remove('unread')">
        <b>${n.title}</b><div>${n.text}</div><div class="muted">${n.time}</div></div>`).join('')}
    </div></div>`,
});

App.screen('profile', {
  render: () => `${header('Асанова Айгуль', Data.user.phone + ' · ПИН •••• 0012')}
    <div class="body">
      <div class="card">
        ${listItem('🕘', 'История заявок', "App.go('status')", Store.cache.length)}
        ${listItem('💳', 'История платежей', "App.go('loans')")}
        ${listItem('📄', 'Документы и справки', "alert('Заглушка')")}
      </div>
      <div class="card">
        ${listItem('🌙', 'Тёмная тема', "Theme.toggle(); App.refresh()", Theme.dark ? 'Вкл' : 'Выкл')}
        ${listItem('🌐', 'Язык', "alert('Кыргызский / Русский')", 'Русский')}
        ${listItem('🔒', 'Сменить PIN-код', "login.step='pin'; App.go('login')")}
        ${Store.web ? '' : listItem('📡', 'Адрес сервера', "if (Store.askServer()) App.refresh()", Store.online ? 'На связи' : 'Нет связи')}
        ${listItem('💬', 'Поддержка', "App.go('support')")}
      </div>
      <button class="btn ghost" style="color:#c62828" onclick="Data.user.loggedIn=false; App.go('login')">Выйти</button>
    </div>`,
});

App.screen('support', {
  tab: 'profile',
  render: () => `${header('Поддержка', '', 'profile')}
    <div class="body">
      <div class="card"><a href="tel:${Data.support.phone}" style="font-size:20px;font-weight:700;color:var(--blue)">📞 ${Data.support.phone}</a>
        <div class="muted">Горячая линия · ${Data.support.hotline}</div></div>
      <div class="quick"><div><b>💬</b>WhatsApp</div><div><b>📞</b>Перезвоните</div><div><b>📷</b>Instagram</div><div><b>✉</b>Почта</div></div>
      <div class="card"><div class="muted">ЧАСТЫЕ ВОПРОСЫ</div>
        ${Data.faq.map(([q, a]) => `<details><summary>${q}</summary><div class="muted" style="margin-top:6px">${a}</div></details>`).join('')}
      </div>
    </div>`,
});
