package kg.ecla.ucredit.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A client of the company. Phone, PIN, address and income are encrypted in the database.
 *
 * @param pin       14-digit personal number; it contains the birth date
 * @param loanCount how many loans the client has
 */
public record Client(long id, String fullName, String phone, String pin, String address,
                     BigDecimal income, int loanCount) {

    /** The PIN looks like 2 15031999 00123: sex, birth date (ddMMyyyy), number. */
    public LocalDate birthDate() {
        return LocalDate.of(Integer.parseInt(pin.substring(5, 9)),
                Integer.parseInt(pin.substring(3, 5)), Integer.parseInt(pin.substring(1, 3)));
    }

    @Override
    public String toString() {
        return fullName;
    }
}
