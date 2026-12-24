package kg.ecla.ucredit.controller;

import java.math.BigDecimal;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Installment;
import kg.ecla.ucredit.model.Product;
import kg.ecla.ucredit.service.LoanCalculator;
import kg.ecla.ucredit.service.Money;
import kg.ecla.ucredit.service.Validator;

public class CalculatorController {

    private final AppContext app;

    @FXML private ComboBox<Product> productBox;
    @FXML private TextField amountField;
    @FXML private TextField monthsField;
    @FXML private Label limitsLabel;
    @FXML private Label errorLabel;
    @FXML private Label paymentLabel;
    @FXML private Label overpayLabel;
    @FXML private Label totalLabel;
    @FXML private TableView<Installment> table;

    CalculatorController(AppContext app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        Ui.show(errorLabel, false);
        Ui.numberColumn(table, "№", 50, Installment::number);
        Ui.dateColumn(table, "Дата", 100, Installment::dueOn);
        Ui.moneyColumn(table, "Основной долг", 125, Installment::principal);
        Ui.moneyColumn(table, "Проценты", 110, Installment::interest);
        Ui.moneyColumn(table, "Платёж", 110, Installment::payment);
        Ui.moneyColumn(table, "Остаток", 120, Installment::balance);
        Ui.fitColumns(table);
        productBox.getItems().setAll(app.credit().products());
        productBox.valueProperty().addListener((obs, old, product) -> showLimits(product));
        productBox.setValue(productBox.getItems().get(0));
        onCalculate();
    }

    private void showLimits(Product product) {
        limitsLabel.setText("Ставка " + Money.plain(product.rate()) + "% годовых, до "
                + Money.format(product.maxAmount()) + ", до " + product.maxMonths() + " мес.");
    }

    @FXML
    private void onCalculate() {
        Ui.attempt(errorLabel, () -> {
            Product product = productBox.getValue();
            BigDecimal amount = Validator.positive(amountField.getText(), "Сумма");
            int months = Validator.months(monthsField.getText());
            Validator.terms(product, amount, months);
            List<Installment> schedule =
                    LoanCalculator.schedule(amount, product.rate(), months, app.credit().today());
            BigDecimal total = schedule.stream().map(Installment::payment).reduce(BigDecimal.ZERO, BigDecimal::add);
            paymentLabel.setText(Money.format(schedule.get(0).payment()));
            overpayLabel.setText(Money.format(total.subtract(amount)));
            totalLabel.setText(Money.format(total));
            table.setItems(FXCollections.observableArrayList(schedule));
        });
    }
}
