package kg.ecla.ucredit.controller;

import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Client;

public class ClientsController {

    private final AppContext app;
    private final MainController main;
    private final ObservableList<Client> clients = FXCollections.observableArrayList();
    private final FilteredList<Client> filtered = new FilteredList<>(clients);

    @FXML private TextField searchField;
    @FXML private TableView<Client> table;
    @FXML private Label countLabel;
    @FXML private Label errorLabel;
    @FXML private Button editButton;
    @FXML private Button deleteButton;

    ClientsController(AppContext app, MainController main) {
        this.app = app;
        this.main = main;
    }

    @FXML
    private void initialize() {
        Ui.textColumn(table, "ФИО", 240, Client::fullName);
        Ui.textColumn(table, "Телефон", 135, Client::phone);
        Ui.textColumn(table, "ПИН", 135, Client::pin);
        Ui.textColumn(table, "Адрес", 230, Client::address);
        Ui.moneyColumn(table, "Доход, сом", 105, Client::income);
        Ui.numberColumn(table, "Кредитов", 85, Client::loanCount);
        Ui.fitColumns(table);
        SortedList<Client> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setPlaceholder(new Label("Клиентов нет. Нажмите «+ Новый клиент»."));
        table.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                onEdit();
            }
        });
        var nothingSelected = Bindings.isNull(table.getSelectionModel().selectedItemProperty());
        editButton.disableProperty().bind(nothingSelected);
        deleteButton.disableProperty().bind(nothingSelected);
        searchField.textProperty().addListener((obs, old, text) -> filter(text));
        Ui.show(errorLabel, false);
        refresh();
    }

    /** Searches the name, phone and PIN. Encrypted columns can be searched only here, after decryption. */
    private void filter(String text) {
        String wanted = text.strip().toLowerCase(Locale.ROOT);
        String digits = wanted.replaceAll("[\\s()-]", "").replaceFirst("^0(?=\\d{3})", "+996");
        filtered.setPredicate(client -> wanted.isEmpty()
                || client.fullName().toLowerCase(Locale.ROOT).contains(wanted)
                || client.phone().contains(digits)
                || client.pin().contains(digits));
        countLabel.setText("Найдено: " + filtered.size());
    }

    private void refresh() {
        clients.setAll(app.credit().clients());
        filter(searchField.getText());
    }

    @FXML
    private void onAdd() {
        openForm(null);
    }

    @FXML
    private void onEdit() {
        Client selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected);
        }
    }

    private void openForm(Client client) {
        Dialogs.form(main.window(), "client-form", new ClientFormController(app, client),
                client == null ? "Новый клиент" : "Изменить клиента");
        Ui.show(errorLabel, false);
        refresh();
    }

    @FXML
    private void onDelete() {
        Client selected = table.getSelectionModel().getSelectedItem();
        if (Dialogs.confirm(main.window(), "Удалить клиента «" + selected.fullName()
                + "»? Это нельзя отменить.", "Удалить")) {
            Ui.attempt(errorLabel, () -> app.credit().deleteClient(selected));
            refresh();
        }
    }
}
