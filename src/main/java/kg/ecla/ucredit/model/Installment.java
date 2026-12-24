package kg.ecla.ucredit.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One line of the payment schedule. {@code balance} is the principal left after the payment. */
public record Installment(int number, LocalDate dueOn, BigDecimal principal, BigDecimal interest,
                          BigDecimal payment, BigDecimal balance) {
}
