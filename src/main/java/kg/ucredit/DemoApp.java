package kg.ucredit;

import com.sun.net.httpserver.HttpServer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Демо «Универсал Кредит».
 * Экраны лежат в папке app/ (HTML/CSS/JS) — их и меняйте, Java только показывает их в окнах.
 * Запускается маленький локальный сервер для app/ и два окна: телефон клиента и кабинет сотрудника.
 * Окна общие по данным (хранятся в этом сервере, /api/store), поэтому решение сотрудника видно у клиента.
 */
public class DemoApp extends Application {

    // Настройки окон: меняйте размеры и заголовки здесь
    static final int PORT = 8085;
    // Из исходников — папка app/, в установленной программе путь передаёт установщик (-Dweb.root)
    static final Path WEB_ROOT = Path.of(System.getProperty("web.root", "app")).normalize();

    private HttpServer server;
    /** Общие данные демо (заявки, кредиты) для обоих окон. Живут, пока запущено приложение. */
    private volatile String store = "";

    @Override
    public void start(Stage clientStage) throws IOException {
        server = startServer();
        String base = "http://localhost:" + PORT + "/";

        openWindow(clientStage, "Универсал Кредит — приложение клиента", base + "index.html", 430, 880, 40);
        openWindow(new Stage(), "Универсал Кредит — кабинет сотрудника", base + "staff.html", 1100, 880, 500);
    }

    private void openWindow(Stage stage, String title, String url, int w, int h, int x) {
        WebView view = new WebView();
        WebEngine engine = view.getEngine();
        // В WebView alert/confirm по умолчанию не работают — показываем обычные диалоги
        engine.setOnAlert(e -> new Alert(Alert.AlertType.INFORMATION, e.getData(), ButtonType.OK).showAndWait());
        engine.setConfirmHandler(msg -> new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.OK, ButtonType.CANCEL)
                .showAndWait().filter(b -> b == ButtonType.OK).isPresent());
        engine.load(url);

        stage.setTitle(title);
        stage.setScene(new Scene(view, w, h));
        stage.setX(x);
        stage.setY(30);
        stage.setOnCloseRequest(e -> Platform.exit());
        stage.show();
    }

    /** Отдаёт файлы из app/. Файлы читаются при каждом запросе, поэтому после правок HTML/CSS/JS достаточно перезапустить демо. */
    private HttpServer startServer() throws IOException {
        Map<String, String> types = Map.of("html", "text/html; charset=utf-8", "css", "text/css; charset=utf-8",
                "js", "application/javascript; charset=utf-8", "png", "image/png", "svg", "image/svg+xml");
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        s.createContext("/api/store", ex -> {
            if ("PUT".equals(ex.getRequestMethod())) store = new String(ex.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            byte[] body = store.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            ex.sendResponseHeaders(200, body.length == 0 ? -1 : body.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(body); }
        });
        s.createContext("/", ex -> {
            String p = ex.getRequestURI().getPath().substring(1);
            Path file = WEB_ROOT.resolve(p.isEmpty() ? "index.html" : p).normalize();
            boolean ok = file.startsWith(WEB_ROOT) && Files.isRegularFile(file);
            byte[] body = ok ? Files.readAllBytes(file) : "Not found".getBytes();
            String ext = file.toString().substring(file.toString().lastIndexOf('.') + 1);
            ex.getResponseHeaders().set("Content-Type", types.getOrDefault(ext, "application/octet-stream"));
            ex.getResponseHeaders().set("Cache-Control", "no-store");
            ex.sendResponseHeaders(ok ? 200 : 404, body.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(body); }
        });
        s.start();
        return s;
    }

    @Override
    public void stop() {
        if (server != null) server.stop(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
