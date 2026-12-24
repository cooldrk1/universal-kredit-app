package kg.ecla.ucredit.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Money as the user sees it: "150 000 сом", "16 711,25 сом". */
public final class Money {

    private Money() {
    }

    public static String format(BigDecimal value) {
        return plain(value) + " сом";
    }

    public static String plain(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        boolean whole = value.stripTrailingZeros().scale() <= 0;
        DecimalFormat format = new DecimalFormat(whole ? "#,##0" : "#,##0.00", symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(value);
    }

    static BigDecimal parse(String text, String field) {
        String number = text.replaceAll("[\\s\\u00a0]", "").replace(',', '.');
        if (!number.matches("\\d{1,10}(\\.\\d{1,2})?")) {
            throw new UserException(field + ": введите число, например 25000.");
        }
        return new BigDecimal(number);
    }
}
