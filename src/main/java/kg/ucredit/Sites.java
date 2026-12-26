package kg.ucredit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Два независимых сайта на разных портах.
 * Клиентский (8085) виден телефонам в той же сети и ничего не знает о кабинете.
 * Сайт сотрудника (8086) открыт только на этом компьютере и требует вход.
 */
final class Sites implements AutoCloseable {
    private interface Api {
        Object handle(HttpExchange ex, String[] path, JsonObject in) throws Exception;
    }

    private static final int MAX_BODY = 12 * 1024 * 1024;
    private static final Set<String> LOCAL = Set.of("127.0.0.1", "localhost");
    private static final Map<String, String> TYPES = Map.of("html", "text/html; charset=utf-8", "css", "text/css; charset=utf-8",
            "js", "application/javascript; charset=utf-8", "png", "image/png", "woff2", "font/woff2", "woff", "font/woff");
    private final Gson gson = new Gson();
    private final HttpServer client, staff;
    private final ExecutorService pool = Executors.newFixedThreadPool(8);

    Sites(Path root, Applications apps, StaffAuth auth, String clientHost, int clientPort, int staffPort) throws IOException {
        client = HttpServer.create(new InetSocketAddress(clientHost, clientPort), 0);
        client.createContext("/", ex -> file(ex, root.resolve("app"), false));
        client.createContext("/api/", ex -> api(ex, true, (x, path, in) -> clientApi(apps, x, path, in)));
        // Только этот компьютер: телефон или другой ноутбук к порту 8086 не подключится
        staff = HttpServer.create(new InetSocketAddress("127.0.0.1", staffPort), 0);
        staff.createContext("/", ex -> { if (localHost(ex)) file(ex, root.resolve("staff"), true); else send(ex, 403, "text/plain", new byte[0]); });
        staff.createContext("/api/", ex -> api(ex, false, (x, path, in) -> staffApi(apps, auth, x, path, in)));
        client.setExecutor(pool);
        staff.setExecutor(pool);
        client.start();
        staff.start();
    }

    int clientPort() { return client.getAddress().getPort(); }

    int staffPort() { return staff.getAddress().getPort(); }

    /** Клиента узнаём по случайному ключу, который приложение создало на телефоне. В базе лежит только его хэш. */
    private Object clientApi(Applications apps, HttpExchange ex, String[] p, JsonObject in) throws Exception {
        String key = ex.getRequestHeaders().getFirst("X-Client");
        if (key == null || !key.matches("[0-9a-f]{64}")) throw new UserError(401, "Нет ключа клиента");
        String who = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.US_ASCII)));
        if (p.length == 1 && p[0].equals("apps")) return get(ex) ? apps.ofClient(who) : apps.submit(who, in);
        if (p.length == 3 && p[0].equals("apps") && !get(ex)) return apps.clientAction(who, p[1], p[2], in);
        throw new UserError(404, "Не найдено");
    }

    private Object staffApi(Applications apps, StaffAuth auth, HttpExchange ex, String[] p, JsonObject in) throws Exception {
        // Чужая страница в браузере не сможет поставить этот заголовок, а подменённый адрес не пройдёт по Host
        if (!localHost(ex) || !"1".equals(ex.getRequestHeaders().getFirst("X-Staff"))) throw new UserError(403, "Запрещено");
        String session = cookie(ex), route = String.join("/", p);
        if (route.equals("me")) {
            JsonObject me = new JsonObject();
            me.addProperty("setup", auth.needsSetup());
            me.addProperty("name", auth.user(session));
            return me;
        }
        if (!get(ex) && (route.equals("setup") || route.equals("login"))) {
            String name = Applications.text(in, "name", 40, false);
            JsonElement raw = in.get("password");
            String password = raw != null && raw.isJsonPrimitive() && raw.getAsString().length() <= 200 ? raw.getAsString() : "";
            setCookie(ex, route.equals("setup") ? auth.setup(name, password) : auth.login(name, password), "");
            return new JsonObject();
        }
        if (!get(ex) && route.equals("logout")) {
            auth.logout(session);
            setCookie(ex, "", "; Max-Age=0");
            return new JsonObject();
        }
        String name = auth.user(session);
        if (name == null) throw new UserError(401, "Войдите в кабинет");
        if (get(ex) && route.equals("apps")) return apps.queue();
        if (get(ex) && route.equals("reasons")) return Applications.REASONS;
        if (p.length == 2 && p[0].equals("apps") && get(ex)) return apps.details(p[1]);
        if (p.length == 3 && p[0].equals("apps") && p[2].equals("decide") && !get(ex)) return apps.decide(p[1], name, in);
        throw new UserError(404, "Не найдено");
    }

    private void api(HttpExchange ex, boolean cors, Api api) throws IOException {
        if (cors) { // приложение на телефоне открывает страницы из APK; ключ в заголовке, cookie не используются
            ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            ex.getResponseHeaders().set("Access-Control-Allow-Headers", "X-Client, Content-Type");
            if ("OPTIONS".equals(ex.getRequestMethod())) { send(ex, 204, null, new byte[0]); return; }
        }
        int code = 200;
        Object out;
        try {
            if (!Set.of("GET", "POST").contains(ex.getRequestMethod())) throw new UserError(405, "Метод не поддерживается");
            byte[] body = ex.getRequestBody().readNBytes(MAX_BODY + 1);
            if (body.length > MAX_BODY) throw new UserError(413, "Фото слишком большие");
            JsonElement in = body.length == 0 ? new JsonObject() : JsonParser.parseString(new String(body, StandardCharsets.UTF_8));
            if (!in.isJsonObject()) throw new UserError(400, "Неверный запрос");
            out = api.handle(ex, ex.getRequestURI().getPath().substring("/api/".length()).split("/"), in.getAsJsonObject());
        } catch (UserError e) {
            code = e.code;
            out = error(e.getMessage());
        } catch (JsonParseException e) {
            code = 400;
            out = error("Неверный запрос");
        } catch (Exception e) {
            e.printStackTrace();
            code = 500;
            out = error("Ошибка сервера");
        }
        send(ex, code, "application/json; charset=utf-8", gson.toJson(out).getBytes(StandardCharsets.UTF_8));
    }

    private static JsonObject error(String text) {
        JsonObject o = new JsonObject();
        o.add("error", new JsonPrimitive(text));
        return o;
    }

    private static boolean get(HttpExchange ex) {
        return "GET".equals(ex.getRequestMethod());
    }

    private static boolean localHost(HttpExchange ex) {
        String host = ex.getRequestHeaders().getFirst("Host");
        return host != null && LOCAL.contains(host.replaceFirst(":\\d+$", ""));
    }

    private static String cookie(HttpExchange ex) {
        String all = ex.getRequestHeaders().getFirst("Cookie");
        if (all != null) for (String c : all.split(";")) if (c.strip().startsWith("staff=")) return c.strip().substring(6).replace("\"", "");
        return null;
    }

    private static void setCookie(HttpExchange ex, String value, String extra) {
        ex.getResponseHeaders().add("Set-Cookie", "staff=" + value + "; Path=/; HttpOnly; SameSite=Strict" + extra);
    }

    private static void file(HttpExchange ex, Path root, boolean strict) throws IOException {
        String p = ex.getRequestURI().getPath().substring(1);
        Path file = root.resolve(p.isEmpty() ? "index.html" : p).normalize();
        String name = file.toString(), type = TYPES.get(name.substring(name.lastIndexOf('.') + 1));
        if (!get(ex) || type == null || !file.startsWith(root) || !Files.isRegularFile(file)) { send(ex, 404, "text/plain", "Not found".getBytes()); return; }
        if (strict) ex.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'");
        send(ex, 200, type, Files.readAllBytes(file));
    }

    private static void send(HttpExchange ex, int code, String type, byte[] body) throws IOException {
        if (type != null) ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.sendResponseHeaders(code, body.length == 0 ? -1 : body.length);
        if (body.length > 0) ex.getResponseBody().write(body);
        ex.close();
    }

    @Override
    public void close() {
        client.stop(0);
        staff.stop(0);
        pool.shutdownNow();
    }
}
