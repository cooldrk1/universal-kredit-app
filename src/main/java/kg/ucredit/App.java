package kg.ucredit;

import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

/** Программа сотрудника: запускает оба сайта и показывает кабинет. Клиенты заходят с телефона по адресу внизу окна. */
public class App extends Application {
    private Database db;
    private Sites sites;
    private Discovery discovery;

    @Override
    public void start(Stage stage) {
        try {
            Path data = Path.of(System.getProperty("uk.data", System.getProperty("user.home") + "/.universalkredit/server"));
            Files.createDirectories(data);
            db = new Database(data.resolve("server.db"), new Vault(data.resolve("server.key")));
            Path root = Path.of(System.getProperty("web.root", ".")).normalize();
            Applications apps = new Applications(db);
            apps.onNew(() -> java.awt.Toolkit.getDefaultToolkit().beep());
            sites = new Sites(root, apps, new StaffAuth(db), "0.0.0.0", 8085, 8086);
            discovery = new Discovery(Discovery.PORT, sites.clientPort(), data.resolve("server.id"));
        } catch (java.net.BindException e) {
            new Alert(Alert.AlertType.ERROR, "Программа уже запущена: порт 8084, 8085 или 8086 занят.").showAndWait();
            Platform.exit();
            return;
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Не удалось запустить: " + e.getMessage()).showAndWait();
            Platform.exit();
            return;
        }
        WebView view = new WebView();
        view.getEngine().load("http://127.0.0.1:" + sites.staffPort() + "/");

        List<String> phones = addresses();
        TextField address = new TextField(phones.isEmpty() ? "Нет сети: подключите компьютер к Wi-Fi и перезапустите программу"
                : "Приложение на Android найдёт этот ноутбук само. Вручную или для iPhone: " + String.join("  или  ", phones));
        address.setEditable(false);
        address.setPadding(new Insets(10));
        BorderPane box = new BorderPane(view);
        box.setBottom(address);
        stage.setTitle("Универсал Кредит — кабинет сотрудника 3.0 (демо)");
        stage.setScene(new Scene(box, 1100, 820));
        stage.show();
    }

    private List<String> addresses() {
        try {
            return NetworkInterface.networkInterfaces().flatMap(NetworkInterface::inetAddresses)
                    .filter(a -> a instanceof Inet4Address && a.isSiteLocalAddress())
                    .map(a -> "http://" + a.getHostAddress() + ":" + sites.clientPort()).distinct().toList();
        } catch (java.net.SocketException e) {
            return List.of();
        }
    }

    @Override
    public void stop() throws Exception {
        if (discovery != null) discovery.close();
        if (sites != null) sites.close();
        if (db != null) db.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
