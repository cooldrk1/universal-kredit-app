package kg.ecla.ucredit.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Installment;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.service.Money;

public class PaymentFormController {

    private final AppContext app;
    private final Loan loan;

    @FXML private Label leftLabel;
    @FXML private TextField amountField;
    @FXML private DatePicker datePicker;
    @FXML private Label errorLabel;

    PaymentFormController(AppContext app, Loan loan) {
        this.app = app;
        this.loan = loan;
    }

    @FXML
    private void initialize() {
        Ui.show(errorLabel, false);
        leftLabel.setText("Осталось выплатить: " + Money.format(loan.left()));
        Ui.setUpDate(datePicker, app.credit().today());
        onNextPayment();
    }

    /** The overdue sum if there is one, otherwise the next payment of the schedule. */
    @FXML
    private void onNextPayment() {
        LocalDate today = app.credit().today();
        BigDecimal overdue = loan.overdue(today);
        BigDecimal next = loan.nextUnpaid().map(Installment::payment).orElse(BigDecimal.ZERO);
        amountField.setText(Money.plain(overdue.signum() > 0 ? overdue : next.min(loan.left())));
    }

    @FXML
    private void onAll() {
        amountField.setText(Money.plain(loan.left()));
    }

    @FXML
    private void onSave() {
        if (Ui.attempt(errorLabel, () ->
                app.credit().addPayment(loan, amountField.getText(), datePicker.getValue()))) {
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
