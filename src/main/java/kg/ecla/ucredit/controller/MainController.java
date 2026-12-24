package kg.ecla.ucredit.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Loan;

/** The main window: menu on the left, the chosen screen on the right. */
public class MainController {

    private final AppContext app;
    private final Navigator navigator;

    @FXML private VBox menu;
    @FXML private Button reportButton;
    @FXML private Button clientsButton;
    @FXML private Button loansButton;
    @FXML private Button calculatorButton;
    @FXML private Button dataButton;
    @FXML private Label userLabel;
    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private StackPane content;

    MainController(AppContext app, Navigator navigator) {
        this.app = app;
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        userLabel.setText(app.session().username());
        showReport();
    }

    @FXML
    void showReport() {
        open("report", new ReportController(app, this), reportButton, "Обзор", "Портфель кредитов на сегодня");
    }

    @FXML
    void showClients() {
        open("clients", new ClientsController(app, this), clientsButton, "Клиенты", "Поиск, добавление и изменение");
    }

    @FXML
    void showLoans() {
        open("loans", new LoansController(app, this), loansButton, "Кредиты", "Договоры клиентов и их состояние");
    }

    void showLoan(long loanId) {
        Loan loan = app.credit().loan(loanId);
        open("loan-card", new LoanCardController(app, this, loan), loansButton,
                "Договор " + loan.contractNo(), loan.clientName() + " · " + loan.product().name());
    }

    @FXML
    void showCalculator() {
        open("calculator", new CalculatorController(app), calculatorButton, "Калькулятор",
                "Предварительный расчёт платежа");
    }

    @FXML
    void showData() {
        open("data", new DataController(app, this), dataButton, "Данные", "Резервная копия и восстановление");
    }

    @FXML
    void logout() {
        navigator.logout();
    }

    Window window() {
        return navigator.stage();
    }

    private void open(String view, Object controller, Button menuItem, String title, String subtitle) {
        content.getChildren().setAll(Navigator.load(view, controller));
        titleLabel.setText(title);
        subtitleLabel.setText(subtitle);
        for (Node item : menu.getChildren()) {
            item.getStyleClass().remove("active");
        }
        menuItem.getStyleClass().add("active");
        content.requestFocus();
    }
}
