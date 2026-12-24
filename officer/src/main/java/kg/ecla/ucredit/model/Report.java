package kg.ecla.ucredit.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/** Numbers for the overview screen. */
public record Report(int clients, int activeLoans, int overdueLoans, BigDecimal issued, BigDecimal left,
                     BigDecimal overdue, BigDecimal averageLoan, List<ProductLine> products,
                     List<Loan> topDebts, Map<YearMonth, BigDecimal> paymentsByMonth) {

    public record ProductLine(String product, int loans, BigDecimal issued, BigDecimal left) {
    }
}
