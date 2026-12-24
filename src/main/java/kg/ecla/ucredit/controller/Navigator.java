package kg.ecla.ucredit.controller;

import java.io.IOException;
import java.io.UncheckedIOException;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import kg.ecla.ucredit.App;
import kg.ecla.ucredit.AppContext;

/** Switches between the login screen and the main window. */
public class Navigator {

    private final AppContext app;
    private final Stage stage;

    public Navigator(AppContext app, Stage stage) {
        this.app = app;
        this.stage = stage;
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
    }

    public void showLogin() {
        show("login", new LoginController(app, this));
    }

    void showMain() {
        show("main", new MainController(app, this));
    }

    /** Logout: the key is forgotten and the screens with decrypted data are thrown away. */
    void logout() {
        app.auth().logout();
        showLogin();
    }

    Stage stage() {
        return stage;
    }

    static Parent load(String view, Object controller) {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("view/" + view + ".fxml"));
        loader.setControllerFactory(type -> controller);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void addStyles(Scene scene) {
        scene.getStylesheets().add(App.class.getResource("style.css").toExternalForm());
    }

    private void show(String view, Object controller) {
        Parent root = load(view, controller);
        stage.setTitle("Универсал Кредит");
        if (stage.getScene() == null) {
            Rectangle2D screen = Screen.getPrimary().getVisualBounds();
            Scene scene = new Scene(root, Math.min(1240, screen.getWidth() - 40), Math.min(800, screen.getHeight() - 50));
            addStyles(scene);
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }
    }
}
