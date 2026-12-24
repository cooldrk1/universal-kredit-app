package kg.ecla.ucredit.service;

import java.time.LocalDate;
import java.util.List;
import kg.ecla.ucredit.model.Client;
import kg.ecla.ucredit.model.Installment;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.Product;

/** Invented clients and loans for a first look at the program. */
public final class DemoData {

    /** Name, phone, PIN, address, income; then product number, amount, months, months ago, payments made. */
    private static final List<String[]> ROWS = List.of(
            row("Асанова Айгуль Маратовна", "+996700123456", "21503199000123", "г. Кант, ул. Ленина 12", "65000", "1", "150000", "12", "5", "5"),
            row("Маматов Бек Эрланович", "+996555204118", "10411198500417", "г. Бишкек, мкр. Асанбай 14", "120000", "2", "600000", "36", "9", "9"),
            row("Токтосунова Мээрим", "+996772310905", "22207199300288", "с. Сокулук, ул. Фрунзе 40", "48000", "3", "300000", "24", "7", "5"),
            row("Петренко Олег Иванович", "+996709118822", "11802197800951", "г. Токмок, ул. Мира 7", "54000", "5", "90000", "10", "11", "10"),
            row("Уланов Данияр Уланович", "+996550667301", "10509199600734", "г. Ош, ул. Курманжан Датки 88", "80000", "6", "420000", "36", "4", "3"),
            row("Жумабаева Нургуль", "+996704559013", "23011198900562", "г. Кара-Балта, ул. Жусупа 3", "72000", "7", "250000", "24", "2", "2"),
            row("Садыков Азамат Болотович", "+996777402266", "11406198200349", "г. Бишкек, ул. Киевская 101", "150000", "4", "900000", "48", "12", "12"),
            row("Ким Елена Викторовна", "+996500781244", "20108199700815", "г. Бишкек, ул. Токтогула 55", "95000", "1", "200000", "18", "1", "0"));

    private DemoData() {
    }

    public static void fill(CreditService service) {
        if (!service.clients().isEmpty()) {
            throw new UserException("Примеры можно добавить только в пустую базу.");
        }
        List<Product> products = service.products();
        for (String[] row : ROWS) {
            service.saveClient(0, row[0], row[1], row[2], row[3], row[4]);
            Client client = service.clients().stream()
                    .filter(c -> c.pin().equals(row[2])).findFirst().orElseThrow();
            // Payments are due a few days before today, so that nothing depends on the exact date.
            LocalDate issuedOn = service.today().minusMonths(Long.parseLong(row[8])).minusDays(4);
            service.addLoan(client, products.get(Integer.parseInt(row[5]) - 1), row[6], row[7], issuedOn);
            Loan loan = service.loans().stream()
                    .filter(l -> l.clientId() == client.id()).findFirst().orElseThrow();
            for (Installment line : loan.schedule().subList(0, Integer.parseInt(row[9]))) {
                service.addPayment(service.loan(loan.id()), line.payment().toPlainString(), line.dueOn().minusDays(1));
            }
        }
    }

    private static String[] row(String... values) {
        return values;
    }
}
