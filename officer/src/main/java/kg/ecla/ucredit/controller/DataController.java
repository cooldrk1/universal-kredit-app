package kg.ecla.ucredit.controller;

import java.io.File;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.service.DemoData;

/** Backup, restore and example data. */
public class DataController {

    private final AppContext app;
    private final MainController main;

    @FXML private Label messageLabel;
    @FXML private Label errorLabel;
    @FXML private VBox demoCard;

    DataController(AppContext app, MainController main) {
        this.app = app;
        this.main = main;
    }

    @FXML
    private void initialize() {
        Ui.show(messageLabel, false);
        Ui.show(errorLabel, false);
        Ui.show(demoCard, app.credit().clients().isEmpty());
    }

    @FXML
    private void onBackup() {
        FileChooser chooser = chooser("Сохранить резервную копию");
        chooser.setInitialFileName("ucredit-" + app.credit().today() + ".db");
        File file = chooser.showSaveDialog(main.window());
        if (file != null) {
            Ui.show(messageLabel, false);
            if (Ui.attempt(errorLabel, () -> app.database().backup(file.toPath()))) {
                messageLabel.setText("Копия сохранена: " + file.getAbsolutePath());
                Ui.show(messageLabel, true);
            }
        }
    }

    @FXML
    private void onRestore() {
        File file = chooser("Выбрать резервную копию").showOpenDialog(main.window());
        if (file == null || !Dialogs.confirm(main.window(), "Все текущие данные будут заменены данными из файла «"
                + file.getName() + "». После этого нужно войти заново с паролем этой копии.", "Восстановить")) {
            return;
        }
        Ui.show(messageLabel, false);
        if (Ui.attempt(errorLabel, () -> app.database().restore(file.toPath()))) {
            main.logout();
        }
    }

    @FXML
    private void onDemo() {
        if (Ui.attempt(errorLabel, () -> DemoData.fill(app.credit()))) {
            main.showReport();
        }
    }

    private static FileChooser chooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Резервная копия (*.db)", "*.db"));
        return chooser;
    }
}
