package kg.ecla.ucredit.controller;

import java.util.Arrays;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.service.UserException;

/** Login; on the first run the same screen creates the account. */
public class LoginController {

    private final AppContext app;
    private final Navigator navigator;
    private final boolean firstRun;
    private final Timeline countdown = new Timeline(new KeyFrame(Duration.millis(250), event -> showLock()));

    @FXML private Label titleLabel;
    @FXML private Label hintLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private VBox confirmBox;
    @FXML private PasswordField confirmField;
    @FXML private Label errorLabel;
    @FXML private Button submitButton;

    LoginController(AppContext app, Navigator navigator) {
        this.app = app;
        this.navigator = navigator;
        this.firstRun = !app.auth().hasAccount();
    }

    @FXML
    private void initialize() {
        if (firstRun) {
            titleLabel.setText("Создайте аккаунт");
            hintLabel.setText("Пароль — минимум 8 символов. Запомните его: без пароля данные восстановить нельзя.");
        }
        submitButton.setText(submitText());
        Ui.show(confirmBox, firstRun);
        Ui.show(errorLabel, false);
        countdown.setCycleCount(Timeline.INDEFINITE);
        showLock();
        Platform.runLater(usernameField::requestFocus);
    }

    /** PBKDF2 is slow on purpose, so it runs in the background and the window does not freeze. */
    @FXML
    private void onSubmit() {
        String username = usernameField.getText();
        char[] password = passwordField.getText().toCharArray();
        char[] confirm = confirmField.getText().toCharArray();
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                if (firstRun) {
                    app.auth().createAccount(username, password, confirm);
                } else {
                    app.auth().login(username, password);
                }
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            wipe(password, confirm);
            countdown.stop();
            navigator.showMain();
        });
        task.setOnFailed(event -> {
            wipe(password, confirm);
            showFailure(task.getException());
        });
        submitButton.setDisable(true);
        submitButton.setText("Проверяем…");
        new Thread(task, "login").start();
    }

    private void showFailure(Throwable error) {
        submitButton.setDisable(false);
        submitButton.setText(submitText());
        passwordField.clear();
        confirmField.clear();
        if (error instanceof UserException) {
            errorLabel.setText(error.getMessage());
            Ui.show(errorLabel, true);
            passwordField.requestFocus();
        } else {
            Dialogs.unexpected(error);
        }
        showLock();
    }

    private void showLock() {
        long seconds = app.auth().secondsLocked();
        if (seconds > 0) {
            errorLabel.setText("Слишком много попыток. Подождите " + seconds + " сек.");
            Ui.show(errorLabel, true);
            submitButton.setDisable(true);
            countdown.play();
        } else if (countdown.getStatus() == Timeline.Status.RUNNING) {
            countdown.stop();
            submitButton.setDisable(false);
            Ui.show(errorLabel, false);
        }
    }

    private String submitText() {
        return firstRun ? "Создать аккаунт" : "Войти";
    }

    private void wipe(char[]... secrets) {
        for (char[] secret : secrets) {
            Arrays.fill(secret, '\0');
        }
    }
}
