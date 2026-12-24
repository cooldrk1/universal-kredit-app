package kg.ecla.ucredit.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Payment(long id, long loanId, LocalDate paidOn, BigDecimal amount) {
}
