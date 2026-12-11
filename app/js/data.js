// Моковые данные. Позже заменить на ответы сервера (MFSys).
const Data = {
  user: { name: 'Айгуль', phone: '+996 700 123 456' },
  products: [
    { id: 'consumer', name: 'Потребительский', rate: 29.2, max: 1000000, months: 48 },
    { id: 'business', name: 'Развитие бизнеса', rate: 29.59, max: 3000000, months: 60 },
    { id: 'migrant',  name: 'Кредит «Мигрант»', rate: 29.59, max: 3000000, months: 60 },
    { id: 'goods',    name: 'Товар в кредит', rate: 29.2, max: 150000, months: 24 },
    { id: 'agro',     name: 'Сельское хозяйство', rate: 29.59, max: 3000000, months: 48 },
  ],
  application: { id: 'UK-48213', product: 'Потребительский', amount: 150000, months: 12, step: 1 },
  statusSteps: ['Заявка принята', 'На рассмотрении', 'Встреча со специалистом', 'Решение и договор', 'Выдача средств'],
  loans: [
    { name: 'Развитие бизнеса', no: '04-2026-1187', left: 240561, next: 16711, date: '25.12', paid: 6, total: 24, state: 'Активен' },
    { name: 'Товар в кредит', no: '05-2026-0412', left: 38200, next: 6480, date: '08.12', paid: 4, total: 10, state: 'Просрочка 3 дн.' },
  ],
};
