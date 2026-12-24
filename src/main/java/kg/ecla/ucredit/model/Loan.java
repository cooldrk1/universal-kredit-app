package kg.ecla.ucredit.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import kg.ecla.ucredit.service.LoanCalculator;

/** A loan together with its client, product, schedule and the sum already paid. */
public class Loan {

    private final long id;
    private final String contractNo;
    private final long clientId;
    private final String clientName;
    private final Product product;
    private final BigDecimal amount;
    private final int months;
    private final LocalDate issuedOn;
    private final BigDecimal paid;
    private final List<Installment> schedule;

    public Loan(long id, String contractNo, long clientId, String clientName, Product product,
                BigDecimal amount, int months, LocalDate issuedOn, BigDecimal paid) {
        this.id = id;
        this.contractNo = contractNo;
        this.clientId = clientId;
        this.clientName = clientName;
        this.product = product;
        this.amount = amount;
        this.months = months;
        this.issuedOn = issuedOn;
        this.paid = paid;
        this.schedule = LoanCalculator.schedule(amount, product.rate(), months, issuedOn);
    }

    /** Everything the client has to pay: the principal and the interest. */
    public BigDecimal total() {
        return schedule.stream().map(Installment::payment).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal left() {
        return total().subtract(paid);
    }

    /** What should have been paid before today but was not. */
    public BigDecimal overdue(LocalDate today) {
        BigDecimal due = schedule.stream().filter(line -> line.dueOn().isBefore(today))
                .map(Installment::payment).reduce(BigDecimal.ZERO, BigDecimal::add);
        return due.subtract(paid).max(BigDecimal.ZERO);
    }

    public long overdueDays(LocalDate today) {
        return overdue(today).signum() == 0 ? 0
                : nextUnpaid().map(line -> ChronoUnit.DAYS.between(line.dueOn(), today)).orElse(0L);
    }

    /** The first line of the schedule that is not fully covered by payments. */
    public Optional<Installment> nextUnpaid() {
        return schedule.stream().filter(line -> !isPaid(line)).findFirst();
    }

    /** Payments cover the schedule from the first line to the last. */
    public boolean isPaid(Installment line) {
        BigDecimal upToLine = schedule.stream().limit(line.number())
                .map(Installment::payment).reduce(BigDecimal.ZERO, BigDecimal::add);
        return paid.compareTo(upToLine) >= 0;
    }

    public LoanStatus status(LocalDate today) {
        if (left().signum() <= 0) {
            return LoanStatus.CLOSED;
        }
        return overdue(today).signum() > 0 ? LoanStatus.OVERDUE : LoanStatus.ACTIVE;
    }

    public long id() {
        return id;
    }

    public String contractNo() {
        return contractNo;
    }

    public long clientId() {
        return clientId;
    }

    public String clientName() {
        return clientName;
    }

    public Product product() {
        return product;
    }

    public BigDecimal amount() {
        return amount;
    }

    public int months() {
        return months;
    }

    public LocalDate issuedOn() {
        return issuedOn;
    }

    public BigDecimal paid() {
        return paid;
    }

    public List<Installment> schedule() {
        return schedule;
    }
}
