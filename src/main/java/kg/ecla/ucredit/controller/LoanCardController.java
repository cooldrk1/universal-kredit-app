package kg.ecla.ucredit.controller;

import java.time.LocalDate;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Installment;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.LoanStatus;
import kg.ecla.ucredit.model.Payment;
import kg.ecla.ucredit.service.Money;

/** One loan: totals, payment schedule and payments. */
public class LoanCardController {

    private final AppContext app;
    private final MainController main;
    private final Loan loan;

    @FXML private Label amountLabel;
    @FXML private Label termsLabel;
    @FXML private Label issuedLabel;
    @FXML private Label paidLabel;
    @FXML private Label leftLabel;
    @FXML private Label nextLabel;
    @FXML private Label nextHint;
    @FXML private HBox statusBox;
    @FXML private Button payButton;
    @FXML private Button deletePaymentButton;
    @FXML private TableView<Installment> scheduleTable;
    @FXML private TableView<Payment> paymentTable;

    LoanCardController(AppContext app, MainController main, Loan loan) {
        this.app = app;
        this.main = main;
        this.loan = loan;
    }

    @FXML
    private void initialize() {
        LocalDate today = app.credit().today();
        LoanStatus status = loan.status(today);
        amountLabel.setText(Money.format(loan.amount()));
        termsLabel.setText(loan.months() + " мес. · " + Money.plain(loan.product().rate()) + "% годовых");
        issuedLabel.setText("выдан " + Ui.date(loan.issuedOn()));
        paidLabel.setText(Money.format(loan.paid()));
        leftLabel.setText(Money.format(loan.left()));
        statusBox.getChildren().add(Ui.badge(status));
        loan.nextUnpaid().ifPresentOrElse(line -> {
            nextLabel.setText(Money.format(line.payment()));
            nextHint.setText("платёж до " + Ui.date(line.dueOn()));
        }, () -> {
            nextLabel.setText("—");
            nextHint.setText("кредит погашен");
        });
        if (status == LoanStatus.OVERDUE) {
            nextLabel.setText(Money.format(loan.overdue(today)));
            nextHint.setText("просрочено · дней: " + loan.overdueDays(today));
            nextLabel.getStyleClass().add("danger-text");
        }
        payButton.setDisable(status == LoanStatus.CLOSED);
        fillSchedule(today);
        fillPayments();
    }

    private void fillSchedule(LocalDate today) {
        Ui.numberColumn(scheduleTable, "№", 45, Installment::number);
        Ui.dateColumn(scheduleTable, "Дата", 90, Installment::dueOn);
        Ui.moneyColumn(scheduleTable, "Основной долг", 115, Installment::principal);
        Ui.moneyColumn(scheduleTable, "Проценты", 95, Installment::interest);
        Ui.moneyColumn(scheduleTable, "Платёж", 95, Installment::payment);
        Ui.moneyColumn(scheduleTable, "Остаток", 105, Installment::balance);
        Ui.fitColumns(scheduleTable);
        scheduleTable.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Installment line, boolean empty) {
                super.updateItem(line, empty);
                getStyleClass().removeAll("paid", "late");
                if (!empty && line != null) {
                    if (loan.isPaid(line)) {
                        getStyleClass().add("paid");
                    } else if (line.dueOn().isBefore(today)) {
                        getStyleClass().add("late");
                    }
                }
            }
        });
        scheduleTable.setItems(FXCollections.observableArrayList(loan.schedule()));
    }

    private void fillPayments() {
        Ui.dateColumn(paymentTable, "Дата", 110, Payment::paidOn);
        Ui.moneyColumn(paymentTable, "Сумма, сом", 130, Payment::amount);
        Ui.fitColumns(paymentTable);
        paymentTable.setPlaceholder(new Label("Платежей ещё не было."));
        paymentTable.setItems(FXCollections.observableArrayList(app.credit().payments(loan)));
        deletePaymentButton.disableProperty().bind(
                Bindings.isNull(paymentTable.getSelectionModel().selectedItemProperty()));
    }

    @FXML
    private void onBack() {
        main.showLoans();
    }

    @FXML
    private void onPay() {
        Dialogs.form(main.window(), "payment-form", new PaymentFormController(app, loan), "Новый платёж");
        main.showLoan(loan.id());
    }

    @FXML
    private void onDeletePayment() {
        Payment selected = paymentTable.getSelectionModel().getSelectedItem();
        if (Dialogs.confirm(main.window(), "Удалить платёж " + Money.format(selected.amount()) + " от "
                + Ui.date(selected.paidOn()) + "?", "Удалить")) {
            app.credit().deletePayment(selected);
            main.showLoan(loan.id());
        }
    }
}
