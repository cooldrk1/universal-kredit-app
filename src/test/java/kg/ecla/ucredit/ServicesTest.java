package kg.ecla.ucredit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import kg.ecla.ucredit.model.Client;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.LoanStatus;
import kg.ecla.ucredit.model.Report;
import kg.ecla.ucredit.security.Crypto;
import kg.ecla.ucredit.security.PasswordUtil;
import kg.ecla.ucredit.service.DemoData;
import kg.ecla.ucredit.service.LoanCalculator;
import kg.ecla.ucredit.service.Money;
import kg.ecla.ucredit.service.UserException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

class ServicesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);

    @TempDir
    Path dir;

    private Path file;
    private MovingClock clock;
    private AppContext app;

    @BeforeEach
    void setUp() {
        file = dir.resolve("test.db");
        clock = new MovingClock();
        app = AppContext.open(file, clock);
        app.auth().createAccount("nikolai", "password1".toCharArray(), "password1".toCharArray());
    }

    private Client addClient() {
        app.credit().saveClient(0, "Асанова Айгуль", "0700 123 456", "21503199000123", "г. Кант, ул. Ленина 12", "65000");
        return app.credit().clients().get(0);
    }

    private Loan addLoan(String amount, String months, LocalDate issuedOn) {
        app.credit().addLoan(addClient(), app.credit().products().get(0), amount, months, issuedOn);
        return app.credit().loans().get(0);
    }

    // ---------- Security ----------

    @Test
    void passwordIsHashedWithRandomSalt() throws Exception {
        String first = PasswordUtil.hash("password1".toCharArray());
        assertNotEquals(first, PasswordUtil.hash("password1".toCharArray()));
        assertTrue(PasswordUtil.verify("password1".toCharArray(), first));
        assertFalse(PasswordUtil.verify("Password1".toCharArray(), first));
    }

    @Test
    void encryptedValuesDifferAndCannotBeChanged() throws Exception {
        Crypto crypto = new Crypto("password1".toCharArray(), new byte[16]);
        String first = crypto.encrypt("+996700123456");
        assertNotEquals(first, crypto.encrypt("+996700123456"));
        assertEquals("+996700123456", crypto.decrypt(first));
        String damaged = (first.charAt(20) == 'A' ? "B" : "A") + first.substring(1);
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(damaged));
        Crypto other = new Crypto("password2".toCharArray(), new byte[16]);
        assertThrows(IllegalStateException.class, () -> other.decrypt(first));
    }

    @Test
    void databaseFileHasNoSensitiveText() throws Exception {
        addLoan("150000", "12", TODAY.minusMonths(1));
        String raw = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(raw.contains("Асанова Айгуль")); // names are not encrypted: they are searched and sorted
        for (String secret : new String[] {"+996700123456", "21503199000123", "Ленина", "65000", "150000.00", "password1"}) {
            assertFalse(raw.contains(secret), secret);
        }
    }

    @Test
    void locksForThirtySecondsAfterFiveWrongPasswords() {
        app.auth().logout();
        for (int i = 0; i < 5; i++) {
            fails("Неверный логин или пароль.", () -> app.auth().login("nikolai", "wrong".toCharArray()));
        }
        fails("Слишком много попыток", () -> app.auth().login("nikolai", "password1".toCharArray()));
        app = AppContext.open(file, clock); // restarting the program does not help
        assertEquals(30, app.auth().secondsLocked());
        clock.plusSeconds(30);
        app.auth().login("nikolai", "password1".toCharArray());
        assertTrue(app.session().isOpen());
    }

    @Test
    void wrongNameAndWrongPasswordLookTheSame() {
        fails("Неверный логин или пароль.", () -> app.auth().login("nobody", "password1".toCharArray()));
    }

    @Test
    void logoutRemovesTheKey() {
        addClient();
        app.auth().logout();
        assertThrows(IllegalStateException.class, () -> app.credit().clients());
    }

    @Test
    void accountRules() {
        AppContext fresh = AppContext.open(dir.resolve("fresh.db"), clock);
        fails("минимум 8", () -> fresh.auth().createAccount("nikolai", "short".toCharArray(), "short".toCharArray()));
        fails("не совпадают", () -> fresh.auth().createAccount("nikolai", "password1".toCharArray(), "password2".toCharArray()));
        fails("уже создан", () -> app.auth().createAccount("second", "password1".toCharArray(), "password1".toCharArray()));
    }

    // ---------- Clients ----------

    @Test
    void clientIsCreatedChangedAndDeleted() {
        Client client = addClient();
        assertEquals("+996700123456", client.phone());
        app.credit().saveClient(client.id(), "Асанова Айгуль Маратовна", "+996 555 00-00-00", client.pin(), client.address(), "70 000");
        Client changed = app.credit().clients().get(0);
        assertEquals("+996555000000", changed.phone());
        assertEquals(0, new BigDecimal("70000").compareTo(changed.income()));
        app.credit().deleteClient(changed);
        assertTrue(app.credit().clients().isEmpty());
    }

    @Test
    void clientFormIsValidated() {
        addClient();
        fails("ФИО", () -> save("Айгуль", "0700123456", "21503199100123", "65000"));
        fails("ФИО", () -> save("Айгуль 5", "0700123456", "21503199100123", "65000"));
        fails("Телефон", () -> save("Асан Асанов", "12345", "21503199100123", "65000"));
        fails("ПИН: 14", () -> save("Асан Асанов", "0700123456", "123", "65000"));
        fails("датой рождения", () -> save("Асан Асанов", "0700123456", "13202199100123", "65000"));
        fails("Возраст", () -> save("Асан Асанов", "0700123456", "11503201500123", "65000"));
        fails("Доход", () -> save("Асан Асанов", "0700123456", "21503199100123", "много"));
        fails("Доход", () -> save("Асан Асанов", "0700123456", "21503199100123", "0"));
        fails("уже есть", () -> save("Асан Асанов", "0700123456", "21503199000123", "65000"));
    }

    private void save(String name, String phone, String pin, String income) {
        app.credit().saveClient(0, name, phone, pin, "г. Кант, ул. Ленина 12", income);
    }

    // ---------- Loans ----------

    @Test
    void scheduleClosesTheLoanExactly() {
        var schedule = LoanCalculator.schedule(new BigDecimal("150000"), new BigDecimal("29.2"), 12, TODAY);
        assertEquals(12, schedule.size());
        assertEquals(0, schedule.get(11).balance().signum());
        assertEquals(LocalDate.of(2027, 1, 24), schedule.get(0).dueOn());
        // checked by hand: 150000 * r * (1+r)^12 / ((1+r)^12 - 1), r = 0.292/12
        assertEquals(new BigDecimal("14564.11"), schedule.get(0).payment());
        assertEquals(new BigDecimal("3650.00"), schedule.get(0).interest());
    }

    @Test
    void loanGoesFromOverdueToClosed() {
        Loan loan = addLoan("30000", "3", TODAY.minusMonths(2).minusDays(5));
        assertEquals(LoanStatus.OVERDUE, loan.status(TODAY));
        assertEquals(35, loan.overdueDays(TODAY));
        for (int i = 0; i < 2; i++) {
            pay(loan, loan.schedule().get(i).payment().toPlainString());
        }
        loan = app.credit().loan(loan.id());
        assertEquals(LoanStatus.ACTIVE, loan.status(TODAY));
        Loan active = loan;
        fails("больше остатка", () -> pay(active, "30000"));
        fails("Сумма платежа", () -> pay(active, "-5"));
        pay(loan, loan.left().toPlainString());
        assertEquals(LoanStatus.CLOSED, app.credit().loan(loan.id()).status(TODAY));
        assertEquals(3, app.credit().payments(loan).size());
    }

    private void pay(Loan loan, String amount) {
        app.credit().addPayment(app.credit().loan(loan.id()), amount, TODAY);
    }

    @Test
    void loanLimitsDependOnProduct() {
        Client client = addClient();
        var goods = app.credit().products().get(4);
        fails("Сумма для этого продукта", () -> app.credit().addLoan(client, goods, "150001", "12", TODAY));
        fails("Срок для этого продукта", () -> app.credit().addLoan(client, goods, "50000", "25", TODAY));
        fails("Дата выдачи", () -> app.credit().addLoan(client, goods, "50000", "12", TODAY.plusDays(1)));
        fails("Выберите клиента", () -> app.credit().addLoan(null, goods, "50000", "12", TODAY));
    }

    @Test
    void clientWithLoansIsNotDeleted() {
        Loan loan = addLoan("30000", "3", TODAY.minusMonths(1));
        fails("есть кредиты", () -> app.credit().deleteClient(app.credit().clients().get(0)));
        pay(loan, "1000");
        app.credit().deleteLoan(loan); // payments are deleted together with the loan
        app.credit().deleteClient(app.credit().clients().get(0));
        assertTrue(app.credit().clients().isEmpty());
    }

    @Test
    void reportCountsDemoData() {
        DemoData.fill(app.credit());
        Report report = app.credit().report();
        assertEquals(8, report.clients());
        assertEquals(7, report.activeLoans());
        assertEquals(3, report.overdueLoans());
        assertEquals(5, report.topDebts().size());
        assertEquals("2 910 000 сом", Money.format(report.issued()));
        assertEquals(6, report.paymentsByMonth().size());
        fails("пустую базу", () -> DemoData.fill(app.credit()));
    }

    // ---------- Backup ----------

    @Test
    void backupBringsDeletedDataBack() throws Exception {
        Client client = addClient();
        Path copy = dir.resolve("Моя копия 1.db");
        app.database().backup(copy);
        app.credit().deleteClient(client);
        assertTrue(app.credit().clients().isEmpty());

        app.database().restore(copy);
        app.auth().logout();
        app.auth().login("nikolai", "password1".toCharArray());
        assertEquals("+996700123456", app.credit().clients().get(0).phone());
        assertFalse(Files.readString(copy, StandardCharsets.ISO_8859_1).contains("+996700123456"));
    }

    @Test
    void foreignFileIsNotRestored() throws Exception {
        addClient();
        Path text = Files.writeString(dir.resolve("note.db"), "это не база данных, а просто текст");
        fails("не резервная копия", () -> app.database().restore(text));
        assertEquals(1, app.credit().clients().size());
    }

    private static void fails(String message, Executable action) {
        String actual = assertThrows(UserException.class, action).getMessage();
        assertTrue(actual.contains(message), actual);
    }

    private static final class MovingClock extends Clock {
        private Instant now = TODAY.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant();

        void plusSeconds(long seconds) {
            now = now.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.systemDefault();
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
