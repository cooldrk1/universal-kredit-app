package kg.ecla.ucredit.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Client;
import kg.ecla.ucredit.service.Money;

/** Adds a client or changes an existing one. */
public class ClientFormController {

    private final AppContext app;
    private final Client client;

    @FXML private Label titleLabel;
    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField pinField;
    @FXML private TextField addressField;
    @FXML private TextField incomeField;
    @FXML private Label errorLabel;

    /** @param client null for a new client */
    ClientFormController(AppContext app, Client client) {
        this.app = app;
        this.client = client;
    }

    @FXML
    private void initialize() {
        Ui.show(errorLabel, false);
        titleLabel.setText(client == null ? "Новый клиент" : "Изменить клиента");
        if (client != null) {
            nameField.setText(client.fullName());
            phoneField.setText(client.phone());
            pinField.setText(client.pin());
            addressField.setText(client.address());
            incomeField.setText(Money.plain(client.income()));
        }
    }

    @FXML
    private void onSave() {
        boolean saved = Ui.attempt(errorLabel, () -> app.credit().saveClient(client == null ? 0 : client.id(),
                nameField.getText(), phoneField.getText(), pinField.getText(),
                addressField.getText(), incomeField.getText()));
        if (saved) {
            onCancel();
        } else {
            nameField.getScene().getWindow().sizeToScene();
        }
    }

    @FXML
    private void onCancel() {
        ((Stage) nameField.getScene().getWindow()).close();
    }
}
