# Универсал Кредит — рабочее место кредитного специалиста

Настольная программа для сотрудника микрокредитной компании: клиенты, кредитные договоры, графики платежей и отчёт. Личные данные хранятся в зашифрованной базе SQLite.

Учебный проект курса Java Programming Language (E|C LA, Fall 2026). Проект не связан с компанией «Универсал Кредит» официально; все клиенты в примерах вымышлены.

Окно выглядит как мобильное приложение: одна колонка и меню внизу. Устанавливается программа на Windows.

| Обзор | Клиенты | Кредиты | Договор |
|---|---|---|---|
| ![Обзор](docs/screenshots/report.png) | ![Клиенты](docs/screenshots/clients.png) | ![Кредиты](docs/screenshots/loans.png) | ![Договор](docs/screenshots/loan.png) |

- **Установка:** скачайте `UniversalKredit-1.0.0.exe` со страницы [Releases](https://github.com/cooldrk1/universal-kredit-app/releases). Java не нужна.
- **Руководство пользователя:** [docs/USER_GUIDE.pdf](docs/USER_GUIDE.pdf)
- **Скринкаст:** ссылка будет добавлена после записи.

## Возможности

- Создание аккаунта при первом запуске, вход, выход, блокировка на 30 секунд после 5 неверных паролей
- Клиенты: добавление, изменение, удаление с подтверждением, поиск по ФИО, телефону и ПИН
- Кредиты: 8 продуктов с лимитами, расчёт платежа, поиск и фильтр по статусу
- График платежей, приём платежей, просрочка
- Калькулятор
- Отчёт: итоги, пять самых больших остатков, кредиты по продуктам, платежи по месяцам
- Резервная копия в файл и восстановление из него

## Сборка из исходников

Нужен JDK 25. Maven ставить не нужно: он скачается сам.

```
mvnw.cmd javafx:run     запуск (база ucredit.db создаётся в папке проекта)
mvnw.cmd test           тесты
```

На macOS и Linux — `./mvnw`.

## Сборка установщика

Нужны Windows, JDK 25 и [WiX Toolset 3.14](https://github.com/wixtoolset/wix3/releases); папка `bin` от WiX должна быть в `PATH`.

```
build-installer.bat
```

Готовый файл: `dist\UniversalKredit-1.0.0.exe`. То же самое делает GitHub Actions ([release.yml](.github/workflows/release.yml)): тег `v1.0.0` собирает установщик и публикует Release.

Установленная программа хранит данные в `C:\Users\<имя>\.universalkredit\ucredit.db`.

## Таблицы

```
products 1 ──< loans >── 1 clients
                 │ 1
                 └──< payments
```

| Таблица | Столбцы | Зашифровано (AES-GCM) |
|---|---|---|
| `users` | username, password_hash, key_salt | пароля в базе нет, только хэш PBKDF2 с солью |
| `login_guard` | fails, locked_until | — |
| `products` | name, rate, max_amount, max_months | — |
| `clients` | full_name, phone_enc, pin_enc, address_enc, income_enc | телефон, ПИН, адрес, доход |
| `loans` | contract_no, client_id, product_id, amount_enc, months, issued_on | сумма |
| `payments` | loan_id, paid_on, amount_enc | сумма |

Так зашифрованные столбцы выглядят в просмотрщике баз:

![Зашифрованные столбцы](docs/screenshots/encrypted.png)

## Как защищены данные

1. Пароль хэшируется PBKDF2 (600 000 итераций, случайная соль). При входе хэши сравниваются.
2. Из того же пароля и **второй** соли получается ключ AES. Он есть только в памяти (`Session`) и забывается при выходе.
3. У каждого значения свой случайный IV, поэтому одинаковые телефоны в базе выглядят по-разному.
4. Во всех запросах с данными — `PreparedStatement` с `?`. Шифрование и расшифровка находятся в DAO.

Если забыть пароль, данные восстановить нельзя.

## Структура

```
src/main/java/kg/ecla/ucredit/
├── App, Launcher      запуск (Launcher нужен установщику)
├── controller/        контроллеры экранов
├── model/             Client, Loan, Payment, Product …
├── db/                Database (таблицы, копия) и DAO с SQL
├── security/          PasswordUtil (хэш), Crypto (AES-GCM), Session (ключ в памяти)
└── service/           правила: вход, проверка полей, расчёт кредита, отчёт
src/main/resources/kg/ecla/ucredit/   FXML, стили, шрифты
```

Папки `docs/SRS.md`, `design/` и `pitch/` — требования, макеты и презентация идеи. В `prototype/` лежит первый прототип: мобильное приложение клиента на HTML (`cd prototype`, затем `..\mvnw.cmd javafx:run`).

Использование AI описано в [AI_LOG.md](AI_LOG.md).
