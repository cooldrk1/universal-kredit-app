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
  render: () => `${header('Асанова Айгуль', Data.user.phone)}
    <div class="body">
      <div class="list">
        ${listItem('doc', 'История заявок', "App.go('status')", Store.cache.length)}
        ${listItem('loans', 'История платежей', "App.go('loans')")}
        ${listItem('doc', 'Документы и справки', "alert('Заглушка')")}
      </div>
      <div class="list">
        ${listItem('moon', 'Тёмная тема', "Theme.toggle(); App.refresh()", Theme.dark ? 'Вкл' : 'Выкл')}
        ${listItem('globe', 'Язык', "alert('Кыргызский / Русский')", 'Русский')}
        ${listItem('lock', 'Сменить PIN-код', "login.step='pin'; App.go('login')")}
        ${Store.web ? '' : listItem('laptop', 'Найти ноутбук', 'Store.find(true)', Store.online ? 'На связи' : 'Нет связи')}
        ${Store.web ? '' : listItem('globe', 'Ввести адрес вручную', 'if (Store.askServer()) App.refresh()')}
        ${listItem('chat', 'Поддержка', "App.go('support')")}
      </div>
      <button class="btn ghost danger" onclick="Data.user.loggedIn=false; App.go('login')">Выйти</button>
    </div>`,
});

App.screen('support', {
  tab: 'profile',
  render: () => `${header('Поддержка', '', 'profile')}
    <div class="body">
      <div class="card"><a href="tel:${Data.support.phone}" style="font-size:20px;font-weight:700;color:var(--accent)">${Data.support.phone}</a>
        <div class="muted">Горячая линия ${Data.support.hotline}</div></div>
      <div class="card"><h3>Частые вопросы</h3>
        ${Data.faq.map(([q, a]) => `<details><summary>${q}</summary><div class="muted" style="margin-top:6px">${a}</div></details>`).join('')}
      </div>
    </div>`,
});
