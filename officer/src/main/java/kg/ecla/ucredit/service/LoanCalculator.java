package kg.ecla.ucredit.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import kg.ecla.ucredit.model.Installment;

/** Annuity loans: the same payment every month, A = S·r·(1+r)^n / ((1+r)^n − 1). */
public final class LoanCalculator {

    private static final MathContext PRECISION = MathContext.DECIMAL64;
    private static final BigDecimal MONTHS_AND_PERCENT = new BigDecimal(1200);

    private LoanCalculator() {
    }

    public static BigDecimal monthlyPayment(BigDecimal amount, BigDecimal yearlyRate, int months) {
        BigDecimal rate = yearlyRate.divide(MONTHS_AND_PERCENT, PRECISION);
        BigDecimal growth = BigDecimal.ONE.add(rate).pow(months, PRECISION);
        return amount.multiply(rate).multiply(growth)
                .divide(growth.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
    }

    public static List<Installment> schedule(BigDecimal amount, BigDecimal yearlyRate, int months, LocalDate issuedOn) {
        BigDecimal rate = yearlyRate.divide(MONTHS_AND_PERCENT, PRECISION);
        BigDecimal payment = monthlyPayment(amount, yearlyRate, months);
        BigDecimal balance = amount;
        List<Installment> lines = new ArrayList<>();
        for (int number = 1; number <= months; number++) {
            BigDecimal interest = balance.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            // The last payment closes the balance exactly, whatever was lost by rounding.
            BigDecimal principal = number == months ? balance : payment.subtract(interest);
            balance = balance.subtract(principal);
            lines.add(new Installment(number, issuedOn.plusMonths(number), principal, interest,
                    principal.add(interest), balance));
        }
        return lines;
    }
}
