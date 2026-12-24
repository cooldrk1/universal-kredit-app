package kg.ecla.ucredit.controller;

import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.LoanStatus;
import kg.ecla.ucredit.service.UserException;

/** All loans joined with their clients and products. */
public class LoansController {

    private static final String ALL = "Все статусы";

    private final AppContext app;
    private final MainController main;
    private final ObservableList<Loan> loans = FXCollections.observableArrayList();
    private final FilteredList<Loan> filtered = new FilteredList<>(loans);

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusBox;
    @FXML private TableView<Loan> table;
    @FXML private Label countLabel;
    @FXML private Label errorLabel;
    @FXML private Button openButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;

    LoansController(AppContext app, MainController main) {
        this.app = app;
        this.main = main;
    }

    @FXML
    private void initialize() {
        Ui.textColumn(table, "Договор", 130, Loan::contractNo);
        Ui.textColumn(table, "Клиент", 180, Loan::clientName);
        Ui.textColumn(table, "Продукт", 165, loan -> loan.product().name());
        Ui.moneyColumn(table, "Сумма, сом", 92, Loan::amount);
        Ui.numberColumn(table, "Срок", 60, Loan::months);
        Ui.dateColumn(table, "Выдан", 103, Loan::issuedOn);
        Ui.moneyColumn(table, "Осталось, сом", 115, Loan::left);
        Ui.statusColumn(table, "Статус", 115, this::status);
        Ui.fitColumns(table);
        SortedList<Loan> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setPlaceholder(new Label("Кредитов нет."));
        table.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                onOpen();
            }
        });
        var nothingSelected = Bindings.isNull(table.getSelectionModel().selectedItemProperty());
        openButton.disableProperty().bind(nothingSelected);
        editButton.disableProperty().bind(nothingSelected);
        deleteButton.disableProperty().bind(nothingSelected);

        statusBox.getItems().add(ALL);
        for (LoanStatus status : LoanStatus.values()) {
            statusBox.getItems().add(status.toString());
        }
        statusBox.setValue(ALL);
        statusBox.valueProperty().addListener((obs, old, value) -> filter());
        searchField.textProperty().addListener((obs, old, text) -> filter());
        Ui.show(errorLabel, false);
        refresh();
    }

    private LoanStatus status(Loan loan) {
        return loan.status(app.credit().today());
    }

    private void filter() {
        String wanted = searchField.getText().strip().toLowerCase(Locale.ROOT);
        String status = statusBox.getValue();
        filtered.setPredicate(loan -> (status.equals(ALL) || status(loan).toString().equals(status))
                && (loan.clientName().toLowerCase(Locale.ROOT).contains(wanted)
                || loan.contractNo().contains(wanted)
                || loan.product().name().toLowerCase(Locale.ROOT).contains(wanted)));
        countLabel.setText("Найдено: " + filtered.size());
    }

    private void refresh() {
        loans.setAll(app.credit().loans());
        filter();
    }

    @FXML
    private void onAdd() {
        if (Ui.attempt(errorLabel, this::requireClients)) {
            openForm(null);
        }
    }

    private void requireClients() {
        if (app.credit().clients().isEmpty()) {
            throw new UserException("Сначала добавьте клиента в разделе «Клиенты».");
        }
    }

    @FXML
    private void onOpen() {
        Loan selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            main.showLoan(selected.id());
        }
    }

    @FXML
    private void onEdit() {
        openForm(table.getSelectionModel().getSelectedItem());
    }

    private void openForm(Loan loan) {
        Dialogs.form(main.window(), "loan-form", new LoanFormController(app, loan),
                loan == null ? "Новый кредит" : "Изменить кредит");
        refresh();
    }

    @FXML
    private void onDelete() {
        Loan selected = table.getSelectionModel().getSelectedItem();
        if (Dialogs.confirm(main.window(), "Удалить договор " + selected.contractNo()
                + " вместе с его платежами? Это нельзя отменить.", "Удалить")) {
            app.credit().deleteLoan(selected);
            refresh();
        }
    }
}
