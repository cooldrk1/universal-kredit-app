package kg.ecla.ucredit;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import kg.ecla.ucredit.controller.Dialogs;
import kg.ecla.ucredit.controller.Navigator;

public class App extends Application {

    private static final List<String> FONTS = List.of("Roboto_400Regular.ttf", "Roboto_700Bold.ttf",
            "Montserrat_700Bold.ttf", "Montserrat_800ExtraBold.ttf");

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> Dialogs.unexpected(error));
        for (String font : FONTS) {
            Font.loadFont(App.class.getResource("fonts/" + font).toExternalForm(), 14);
        }
        stage.getIcons().add(new Image(App.class.getResource("icon.png").toExternalForm()));
        new Navigator(AppContext.open(databaseFile(), Clock.systemDefaultZone()), stage).showLogin();
        stage.show();
    }

    /** The program folder is read-only after installation, so the data is kept in the user's home folder. */
    private static Path databaseFile() {
        String custom = System.getProperty("ucredit.db");
        return custom != null ? Path.of(custom)
                : Path.of(System.getProperty("user.home"), ".universalkredit", "ucredit.db");
    }
}
