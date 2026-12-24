package kg.ecla.ucredit.controller;

import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Confirmations, messages and modal forms. */
public final class Dialogs {

    private Dialogs() {
    }

    static boolean confirm(Window owner, String question, String action) {
        ButtonType yes = new ButtonType(action, ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        return alert(owner, question, yes, no).showAndWait().orElse(no) == yes;
    }

    static void message(Window owner, String text) {
        alert(owner, text, ButtonType.OK).showAndWait();
    }

    /** Opens a form in its own window and waits until it is closed. */
    static void form(Window owner, String view, Object controller, String title) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(title);
        dialog.setResizable(false);
        Scene scene = new Scene(Navigator.load(view, controller));
        Navigator.addStyles(scene);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    /** The last line of defence: an unexpected error is shown as a message, not as a crash. */
    public static void unexpected(Throwable error) {
        error.printStackTrace();
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        Alert alert = new Alert(Alert.AlertType.ERROR, String.valueOf(cause.getMessage()));
        alert.setTitle("Универсал Кредит");
        alert.setHeaderText("Что-то пошло не так");
        alert.show();
    }

    private static Alert alert(Window owner, String text, ButtonType... buttons) {
        Alert alert = new Alert(Alert.AlertType.NONE, text, buttons);
        alert.initOwner(owner);
        alert.setTitle("Универсал Кредит");
        Navigator.addStyles(alert.getDialogPane().getScene());
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert;
    }
}
