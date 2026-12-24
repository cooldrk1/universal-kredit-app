package kg.ecla.ucredit.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import kg.ecla.ucredit.db.ClientDao;
import kg.ecla.ucredit.db.LoanDao;
import kg.ecla.ucredit.db.PaymentDao;
import kg.ecla.ucredit.db.ProductDao;
import kg.ecla.ucredit.model.Client;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.LoanStatus;
import kg.ecla.ucredit.model.Payment;
import kg.ecla.ucredit.model.Product;
import kg.ecla.ucredit.model.Report;

/** Rules for clients, loans and payments, and the report. */
public class CreditService {

    private static final int REPORT_MONTHS = 6;
    private static final int TOP = 5;

    private final ClientDao clients;
    private final ProductDao products;
    private final LoanDao loans;
    private final PaymentDao payments;
    private final Clock clock;

    public CreditService(ClientDao clients, ProductDao products, LoanDao loans, PaymentDao payments, Clock clock) {
        this.clients = clients;
        this.products = products;
        this.loans = loans;
        this.payments = payments;
        this.clock = clock;
        products.insertDefaults();
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    // ---------- Clients ----------

    public List<Client> clients() {
        return clients.findAll();
    }

    /** @param id 0 for a new client */
    public void saveClient(long id, String name, String phone, String pin, String address, String income) {
        Client client = Validator.client(id, name, phone, pin, address, income, today());
        // Equal PINs look different when encrypted, so the check is made here and not by a UNIQUE index.
        boolean taken = clients.findAll().stream()
                .anyMatch(other -> other.id() != id && other.pin().equals(client.pin()));
        if (taken) {
            throw new UserException("Клиент с таким ПИН уже есть.");
        }
        if (id == 0) {
            clients.insert(client);
        } else {
            clients.update(client);
        }
    }

    public void deleteClient(Client client) {
        if (client.loanCount() > 0) {
            throw new UserException("У клиента есть кредиты. Сначала удалите их.");
        }
        clients.delete(client.id());
    }

    // ---------- Loans and payments ----------

    public List<Product> products() {
        return products.findAll();
    }

    public List<Loan> loans() {
        return loans.findAll();
    }

    public Loan loan(long id) {
        return loans.findAll().stream().filter(loan -> loan.id() == id).findFirst()
                .orElseThrow(() -> new UserException("Кредит не найден."));
    }

    public void addLoan(Client client, Product product, String amountText, String monthsText, LocalDate issuedOn) {
        BigDecimal amount = Validator.positive(amountText, "Сумма");
        int months = Validator.months(monthsText);
        Validator.loan(client, product, amount, months, issuedOn, today());
        loans.insert(client.id(), product.id(), amount, months, issuedOn);
    }

    public void updateLoan(Loan old, Client client, Product product, String amountText, String monthsText,
                           LocalDate issuedOn) {
        BigDecimal amount = Validator.positive(amountText, "Сумма");
        int months = Validator.months(monthsText);
        Validator.loan(client, product, amount, months, issuedOn, today());
        Loan changed = new Loan(old.id(), old.contractNo(), client.id(), client.fullName(), product,
                amount, months, issuedOn, old.paid());
        if (changed.left().signum() < 0) {
            throw new UserException("Клиент уже заплатил больше, чем нужно по новым условиям.");
        }
        if (payments.findByLoan(old.id()).stream().anyMatch(p -> p.paidOn().isBefore(issuedOn))) {
            throw new UserException("По кредиту есть платежи раньше новой даты выдачи.");
        }
        loans.update(old.id(), client.id(), product.id(), amount, months, issuedOn);
    }

    public void deleteLoan(Loan loan) {
        loans.delete(loan.id());
    }

    public List<Payment> payments(Loan loan) {
        return payments.findByLoan(loan.id());
    }

    public void addPayment(Loan loan, String amountText, LocalDate paidOn) {
        BigDecimal amount = Validator.positive(amountText, "Сумма платежа");
        if (amount.compareTo(loan.left()) > 0) {
            throw new UserException("Платёж больше остатка: осталось " + Money.format(loan.left()) + ".");
        }
        if (paidOn == null || paidOn.isBefore(loan.issuedOn()) || paidOn.isAfter(today())) {
            throw new UserException("Дата платежа: от даты выдачи кредита до сегодняшнего дня.");
        }
        payments.insert(loan.id(), paidOn, amount);
    }

    public void deletePayment(Payment payment) {
        payments.delete(payment.id());
    }

    // ---------- Report ----------

    public Report report() {
        LocalDate today = today();
        List<Loan> all = loans.findAll();
        List<Loan> open = all.stream().filter(loan -> loan.status(today) != LoanStatus.CLOSED).toList();
        List<Loan> overdue = open.stream().filter(loan -> loan.status(today) == LoanStatus.OVERDUE).toList();
        BigDecimal issued = sum(all.stream().map(Loan::amount).toList());
        BigDecimal average = all.isEmpty() ? BigDecimal.ZERO
                : issued.divide(BigDecimal.valueOf(all.size()), 0, RoundingMode.HALF_UP);
        List<Loan> top = open.stream().sorted(Comparator.comparing(Loan::left).reversed()).limit(TOP).toList();
        return new Report(clients.findAll().size(), open.size(), overdue.size(), issued,
                sum(open.stream().map(Loan::left).toList()),
                sum(overdue.stream().map(loan -> loan.overdue(today)).toList()),
                average, productLines(all), top, paymentsByMonth(today));
    }

    private static List<Report.ProductLine> productLines(List<Loan> all) {
        Map<String, List<Loan>> byProduct = all.stream()
                .collect(Collectors.groupingBy(loan -> loan.product().name()));
        return byProduct.entrySet().stream()
                .map(entry -> new Report.ProductLine(entry.getKey(), entry.getValue().size(),
                        sum(entry.getValue().stream().map(Loan::amount).toList()),
                        sum(entry.getValue().stream().map(Loan::left).toList())))
                .sorted(Comparator.comparing(Report.ProductLine::issued).reversed())
                .toList();
    }

    private Map<YearMonth, BigDecimal> paymentsByMonth(LocalDate today) {
        Map<YearMonth, BigDecimal> months = new LinkedHashMap<>();
        for (int ago = REPORT_MONTHS - 1; ago >= 0; ago--) {
            months.put(YearMonth.from(today).minusMonths(ago), BigDecimal.ZERO);
        }
        for (Payment payment : payments.findAll()) {
            months.computeIfPresent(YearMonth.from(payment.paidOn()), (m, total) -> total.add(payment.amount()));
        }
        return months;
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
