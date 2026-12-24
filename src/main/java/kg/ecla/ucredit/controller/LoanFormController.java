package kg.ecla.ucredit.controller;

import java.math.BigDecimal;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Client;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.Product;
import kg.ecla.ucredit.service.LoanCalculator;
import kg.ecla.ucredit.service.Money;
import kg.ecla.ucredit.service.UserException;
import kg.ecla.ucredit.service.Validator;

/** Adds a loan or changes an existing one; shows the monthly payment while the user types. */
public class LoanFormController {

    private final AppContext app;
    private final Loan loan;

    @FXML private Label titleLabel;
    @FXML private ComboBox<Client> clientBox;
    @FXML private ComboBox<Product> productBox;
    @FXML private TextField amountField;
    @FXML private TextField monthsField;
    @FXML private DatePicker datePicker;
    @FXML private Label paymentLabel;
    @FXML private Label errorLabel;

    /** @param loan null for a new loan */
    LoanFormController(AppContext app, Loan loan) {
        this.app = app;
        this.loan = loan;
    }

    @FXML
    private void initialize() {
        Ui.show(errorLabel, false);
        titleLabel.setText(loan == null ? "Новый кредит" : "Договор " + loan.contractNo());
        List<Client> clients = app.credit().clients();
        List<Product> products = app.credit().products();
        clientBox.getItems().setAll(clients);
        productBox.getItems().setAll(products);
        Ui.setUpDate(datePicker, loan == null ? app.credit().today() : loan.issuedOn());
        if (loan == null) {
            productBox.setValue(products.get(0));
        } else {
            clientBox.setValue(clients.stream().filter(c -> c.id() == loan.clientId()).findFirst().orElse(null));
            productBox.setValue(loan.product());
            amountField.setText(Money.plain(loan.amount()));
            monthsField.setText(String.valueOf(loan.months()));
        }
        clientBox.valueProperty().addListener((obs, old, value) -> showPayment());
        productBox.valueProperty().addListener((obs, old, value) -> showPayment());
        amountField.textProperty().addListener((obs, old, value) -> showPayment());
        monthsField.textProperty().addListener((obs, old, value) -> showPayment());
        showPayment();
    }

    private void showPayment() {
        Product product = productBox.getValue();
        try {
            BigDecimal amount = Validator.positive(amountField.getText(), "Сумма");
            int months = Validator.months(monthsField.getText());
            Validator.terms(product, amount, months);
            BigDecimal payment = LoanCalculator.monthlyPayment(amount, product.rate(), months);
            String text = "Платёж: " + Money.format(payment) + " в месяц";
            Client client = clientBox.getValue();
            // The rule of the company (SRS, F-06): warn when the payment is over half of the income.
            if (client != null && payment.multiply(BigDecimal.TWO).compareTo(client.income()) > 0) {
                text += "\nВнимание: это больше половины дохода клиента.";
            }
            paymentLabel.setText(text);
        } catch (UserException e) {
            paymentLabel.setText("Ставка " + Money.plain(product.rate()) + "% · до "
                    + Money.format(product.maxAmount()) + " · до " + product.maxMonths() + " мес.");
        }
    }

    @FXML
    private void onSave() {
        boolean saved = Ui.attempt(errorLabel, () -> {
            if (loan == null) {
                app.credit().addLoan(clientBox.getValue(), productBox.getValue(),
                        amountField.getText(), monthsField.getText(), datePicker.getValue());
            } else {
                app.credit().updateLoan(loan, clientBox.getValue(), productBox.getValue(),
                        amountField.getText(), monthsField.getText(), datePicker.getValue());
            }
        });
        if (saved) {
            onCancel();
        } else {
            amountField.getScene().getWindow().sizeToScene();
        }
    }

    @FXML
    private void onCancel() {
        ((Stage) amountField.getScene().getWindow()).close();
    }
}
