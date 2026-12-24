package kg.ecla.ucredit.model;

import java.math.BigDecimal;

/** A loan product and its limits. {@code rate} is the yearly rate in percent. */
public record Product(long id, String name, BigDecimal rate, BigDecimal maxAmount, int maxMonths) {

    public static final BigDecimal MIN_AMOUNT = new BigDecimal("10000");
    public static final int MIN_MONTHS = 3;

    @Override
    public String toString() {
        return name;
    }
}
