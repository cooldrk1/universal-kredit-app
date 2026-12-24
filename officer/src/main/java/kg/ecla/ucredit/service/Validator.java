package kg.ecla.ucredit.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Period;
import kg.ecla.ucredit.model.Client;
import kg.ecla.ucredit.model.Product;

/** Checks what the user typed and turns it into model objects. Rules are from docs/SRS.md. */
public final class Validator {

    private static final int MIN_AGE = 21;
    private static final int MAX_AGE = 70;
    private static final LocalDate EARLIEST_LOAN = LocalDate.of(2010, 1, 1);

    private Validator() {
    }

    public static Client client(long id, String name, String phone, String pin, String address,
                                String income, LocalDate today) {
        String cleanName = name.strip().replaceAll("\\s+", " ");
        if (!cleanName.matches("[\\p{L}-]+( [\\p{L}-]+){1,2}") || cleanName.length() > 100) {
            throw new UserException("ФИО: 2–3 слова, только буквы и дефис.");
        }
        String cleanAddress = address.strip().replaceAll("\\s+", " ");
        if (cleanAddress.length() < 5 || cleanAddress.length() > 150) {
            throw new UserException("Адрес: от 5 до 150 символов.");
        }
        Client client = new Client(id, cleanName, phone(phone), pin.strip(), cleanAddress,
                positive(income, "Доход"), 0);
        checkPin(client, today);
        return client;
    }

    /** Accepts +996 700 123 456, 0700123456 and similar; stores +996700123456. */
    static String phone(String text) {
        String digits = text.replaceAll("[\\s()-]", "");
        if (digits.matches("0\\d{9}")) {
            digits = "+996" + digits.substring(1);
        }
        if (!digits.matches("\\+996\\d{9}")) {
            throw new UserException("Телефон: +996 и 9 цифр, например +996 700 123 456.");
        }
        return digits;
    }

    private static void checkPin(Client client, LocalDate today) {
        if (!client.pin().matches("[12]\\d{13}")) {
            throw new UserException("ПИН: 14 цифр, первая — 1 или 2.");
        }
        int age;
        try {
            age = Period.between(client.birthDate(), today).getYears();
        } catch (DateTimeException e) {
            throw new UserException("ПИН: цифры 2–9 должны быть датой рождения (ДДММГГГГ).");
        }
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new UserException("Возраст клиента по ПИН — " + age + ". Кредит выдают с "
                    + MIN_AGE + " до " + MAX_AGE + " лет.");
        }
    }

    public static void loan(Client client, Product product, BigDecimal amount, int months,
                            LocalDate issuedOn, LocalDate today) {
        if (client == null) {
            throw new UserException("Выберите клиента.");
        }
        terms(product, amount, months);
        if (issuedOn == null || issuedOn.isAfter(today) || issuedOn.isBefore(EARLIEST_LOAN)) {
            throw new UserException("Дата выдачи: не позже сегодняшней и не раньше 2010 года.");
        }
    }

    /** Limits of the product; also used by the calculator. */
    public static void terms(Product product, BigDecimal amount, int months) {
        if (product == null) {
            throw new UserException("Выберите продукт.");
        }
        if (amount.compareTo(Product.MIN_AMOUNT) < 0 || amount.compareTo(product.maxAmount()) > 0) {
            throw new UserException("Сумма для этого продукта: от " + Money.format(Product.MIN_AMOUNT)
                    + " до " + Money.format(product.maxAmount()) + ".");
        }
        if (months < Product.MIN_MONTHS || months > product.maxMonths()) {
            throw new UserException("Срок для этого продукта: от " + Product.MIN_MONTHS
                    + " до " + product.maxMonths() + " месяцев.");
        }
    }

    public static BigDecimal positive(String text, String field) {
        BigDecimal value = Money.parse(text, field);
        if (value.signum() <= 0) {
            throw new UserException(field + ": введите число больше 0.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static int months(String text) {
        if (!text.strip().matches("\\d{1,3}")) {
            throw new UserException("Срок: введите целое число месяцев.");
        }
        return Integer.parseInt(text.strip());
    }
}
