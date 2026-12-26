package kg.ucredit;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SitesTest {
    private static final String A = "a".repeat(64), B = "b".repeat(64);
    @TempDir Path dir;
    private Database db;
    private Sites sites;
    private final HttpClient http = HttpClient.newHttpClient();
    private String cookie = "";

    @BeforeEach
    void start() throws Exception {
        db = new Database(dir.resolve("t.db"), new Vault(dir.resolve("t.key")));
        sites = new Sites(Path.of("").toAbsolutePath(), new Applications(db), new StaffAuth(db), "127.0.0.1", 0, 0);
    }

    @AfterEach
    void stop() throws Exception {
        sites.close();
        db.close();
    }

    private HttpResponse<String> send(int port, String method, String path, Object body, String... headers) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body.toString()));
        if (headers.length > 0) b.headers(headers);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> client(String key, String method, String path, Object body) throws Exception {
        return send(sites.clientPort(), method, "/api/" + path, body, "X-Client", key);
    }

    private HttpResponse<String> staff(String method, String path, Object body) throws Exception {
        HttpResponse<String> r = send(sites.staffPort(), method, "/api/" + path, body, "X-Staff", "1", "Cookie", cookie.isEmpty() ? "x=1" : cookie);
        r.headers().firstValue("Set-Cookie").ifPresent(c -> cookie = c.split(";")[0]);
        return r;
    }

    private static JsonObject form() {
        return JsonParser.parseString("""
            {"product":"Потребительский","amount":150000,"months":12,"purpose":"Ремонт","fio":"Тестов <b>Тест</b>","pin":"21503199000123",
             "passportTill":"2099-01-01","phone":"+996700000000","phone2":"","address":"Кант","branch":"Кант","source":"По найму",
             "activity":"Учитель","income":60000,"expenses":15000,"consent":true,"photos":{},"status":"approved","approvedAmount":999}""").getAsJsonObject();
    }

    private static JsonObject json(HttpResponse<String> r) {
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

    private void login() throws Exception {
        assertEquals(200, staff("POST", "setup", "{\"name\":\"boss\",\"password\":\"password-1\"}").statusCode());
    }

    @Test
    void fullPathFromApplicationToLoan() throws Exception {
        HttpResponse<String> sent = client(A, "POST", "apps", form());
        assertEquals(200, sent.statusCode(), sent.body());
        String id = json(sent).get("id").getAsString();
        assertEquals("UK-48213", id);
        assertEquals("review", json(sent).get("status").getAsString(), "клиент не может прислать готовый статус");
        assertEquals(409, client(A, "POST", "apps/" + id + "/sign", "{}").statusCode(), "нельзя подписать до одобрения");
        login();
        assertEquals(200, staff("POST", "apps/" + id + "/decide", "{\"status\":\"approved\",\"amount\":100000,\"comment\":\"\"}").statusCode());
        assertEquals(409, staff("POST", "apps/" + id + "/decide", "{\"status\":\"rejected\",\"reason\":\"Другое\"}").statusCode());
        assertEquals(100000, json(client(A, "POST", "apps/" + id + "/sign", "{}")).get("approvedAmount").getAsInt());
    }

    @Test
    void staffSiteIsClosedWithoutLogin() throws Exception {
        client(A, "POST", "apps", form());
        for (String p : new String[]{"apps", "apps/UK-48213", "reasons"}) assertEquals(401, staff("GET", p, null).statusCode(), p);
        assertEquals(401, staff("POST", "apps/UK-48213/decide", "{\"status\":\"approved\",\"amount\":100000}").statusCode());
        login();
        assertEquals(200, staff("GET", "apps", null).statusCode());
        assertEquals(409, staff("POST", "setup", "{\"name\":\"evil\",\"password\":\"password-2\"}").statusCode());
        assertEquals(403, send(sites.staffPort(), "GET", "/api/apps", null, "Cookie", cookie).statusCode(), "запрос с чужой страницы");
        String old = cookie;
        staff("POST", "logout", "{}");
        cookie = old;
        assertEquals(401, staff("GET", "apps", null).statusCode(), "после выхода старая сессия не работает");
    }

    @Test
    void clientSiteKnowsNothingAboutStaff() throws Exception {
        for (String p : new String[]{"/staff.html", "/staff/index.html", "/staff.js", "/../staff/index.html", "/%2e%2e/staff/index.html", "/../pom.xml"})
            assertEquals(404, send(sites.clientPort(), "GET", p, null).statusCode(), p);
        assertEquals(200, send(sites.clientPort(), "GET", "/index.html", null).statusCode());
        client(A, "POST", "apps", form());
        assertEquals(404, client(A, "POST", "apps/UK-48213/decide", "{\"status\":\"approved\",\"amount\":100000}").statusCode());
    }

    @Test
    void clientsDoNotSeeEachOther() throws Exception {
        client(A, "POST", "apps", form());
        assertEquals("[]", client(B, "GET", "apps", null).body());
        assertEquals(404, client(B, "POST", "apps/UK-48213/cancel", "{}").statusCode());
        assertEquals(401, client("short", "GET", "apps", null).statusCode());
        assertEquals(409, client(A, "POST", "apps", form()).statusCode(), "вторая открытая заявка");
    }

    @Test
    void clientDoesNotSeeRejectReason() throws Exception {
        client(A, "POST", "apps", form());
        login();
        assertEquals(200, staff("POST", "apps/UK-48213/decide", "{\"status\":\"rejected\",\"reason\":\"Плохая кредитная история\"}").statusCode());
        JsonArray mine = JsonParser.parseString(client(A, "GET", "apps", null).body()).getAsJsonArray();
        assertEquals("rejected", mine.get(0).getAsJsonObject().get("status").getAsString());
        assertFalse(mine.toString().contains("история"));
        assertFalse(mine.toString().contains("21503199000123"));
    }

    @Test
    void serverChecksTheForm() throws Exception {
        String[][] bad = {{"pin", "123"}, {"pin", "21503201500123"}, {"passportTill", "2020-01-01"}, {"product", "Нет такого"}, {"fio", ""}, {"amount", "99999999"}};
        for (String[] b : bad) {
            JsonObject f = form();
            f.addProperty(b[0], b[1]);
            assertEquals(400, client(A, "POST", "apps", f).statusCode(), b[0] + "=" + b[1]);
        }
        JsonObject f = form();
        f.getAsJsonObject("photos").addProperty("front", "data:text/html;base64,AAAA");
        assertEquals(400, client(A, "POST", "apps", f).statusCode());
        assertEquals(400, client(A, "POST", "apps", "[]").statusCode());
    }

    @Test
    void fiveWrongPasswordsLockTheLogin() throws Exception {
        login();
        for (int i = 0; i < 5; i++) assertEquals(401, staff("POST", "login", "{\"name\":\"boss\",\"password\":\"wrong\"}").statusCode());
        assertEquals(429, staff("POST", "login", "{\"name\":\"boss\",\"password\":\"password-1\"}").statusCode());
    }

    @Test
    void databaseFileHasNoPersonalData() throws Exception {
        client(A, "POST", "apps", form());
        login();
        String raw = Files.readString(dir.resolve("t.db"), java.nio.charset.StandardCharsets.ISO_8859_1);
        assertFalse(raw.contains("21503199000123"));
        assertFalse(raw.contains("password-1"));
        assertFalse(raw.contains(A), "ключ клиента хранится только хэшем");
    }

    @Test
    void phoneFindsTheLaptop() throws Exception {
        String first;
        try (Discovery d = new Discovery(0, 8085, dir.resolve("t.id"))) { first = ask(d.port(), "UK-FIND"); assertNull(ask(d.port(), "hello")); }
        assertTrue(first.startsWith("UK-HERE 8085 "), first);
        try (Discovery d = new Discovery(0, 8085, dir.resolve("t.id"))) { assertEquals(first, ask(d.port(), "UK-FIND"), "номер установки не меняется"); }
    }

    private static String ask(int port, String text) throws Exception {
        try (java.net.DatagramSocket s = new java.net.DatagramSocket()) {
            s.setSoTimeout(500);
            s.send(new java.net.DatagramPacket(text.getBytes(), text.length(), java.net.InetAddress.getLoopbackAddress(), port));
            java.net.DatagramPacket in = new java.net.DatagramPacket(new byte[512], 512);
            s.receive(in);
            return new String(in.getData(), 0, in.getLength(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.net.SocketTimeoutException e) {
            return null;
        }
    }
}
