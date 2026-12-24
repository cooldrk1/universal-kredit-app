package kg.ucredit;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQLite: сотрудники и заявки. Вся анкета зашифрована, открыты только номер, статус и хэш ключа клиента. */
final class Database implements AutoCloseable {
    record Staff(String name, String hash, int fails, long lockedUntil) { }

    private final Connection con;
    private final Vault vault;

    Database(Path file, Vault vault) throws SQLException {
        this.vault = vault;
        con = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement s = con.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS staff (name TEXT PRIMARY KEY, password_hash TEXT NOT NULL,"
                    + " fails INTEGER NOT NULL DEFAULT 0, locked_until INTEGER NOT NULL DEFAULT 0)");
            s.execute("CREATE TABLE IF NOT EXISTS applications (id INTEGER PRIMARY KEY AUTOINCREMENT, client_hash TEXT NOT NULL,"
                    + " status TEXT NOT NULL, body_enc TEXT NOT NULL)");
            s.execute("CREATE INDEX IF NOT EXISTS applications_client ON applications(client_hash)");
        }
    }

    synchronized boolean hasStaff() {
        try (Statement s = con.createStatement(); ResultSet r = s.executeQuery("SELECT 1 FROM staff LIMIT 1")) {
            return r.next();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    synchronized void addStaff(String name, String hash) {
        run("INSERT INTO staff(name, password_hash) VALUES (?, ?)", name, hash);
    }

    synchronized Staff staff(String name) {
        try (PreparedStatement p = con.prepareStatement("SELECT * FROM staff WHERE name = ?")) {
            p.setString(1, name);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? new Staff(r.getString("name"), r.getString("password_hash"), r.getInt("fails"), r.getLong("locked_until")) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    synchronized void guard(String name, int fails, long lockedUntil) {
        run("UPDATE staff SET fails = ?, locked_until = ? WHERE name = ?", fails, lockedUntil, name);
    }

    /** @return заявка вместе с номером */
    synchronized JsonObject add(String clientHash, JsonObject app) {
        run("INSERT INTO applications(client_hash, status, body_enc) VALUES (?, ?, ?)",
                clientHash, app.get("status").getAsString(), vault.encrypt(app.toString()));
        return find("SELECT * FROM applications WHERE id = last_insert_rowid()").get(0);
    }

    synchronized void save(JsonObject app) {
        JsonObject body = app.deepCopy();
        body.remove("id");
        run("UPDATE applications SET status = ?, body_enc = ? WHERE id = ?",
                app.get("status").getAsString(), vault.encrypt(body.toString()), number(app.get("id").getAsString()));
    }

    synchronized List<JsonObject> all() {
        return find("SELECT * FROM applications ORDER BY id DESC");
    }

    synchronized List<JsonObject> ofClient(String clientHash) {
        return find("SELECT * FROM applications WHERE client_hash = ? ORDER BY id", clientHash);
    }

    synchronized JsonObject byId(String id) {
        List<JsonObject> found = find("SELECT * FROM applications WHERE id = ?", number(id));
        return found.isEmpty() ? null : found.get(0);
    }

    private static long number(String id) {
        try {
            return Long.parseLong(id.replaceFirst("^UK-", "")) - 48212;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private List<JsonObject> find(String sql, Object... args) {
        try (PreparedStatement p = con.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
            List<JsonObject> out = new ArrayList<>();
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    JsonObject app = JsonParser.parseString(vault.decrypt(r.getString("body_enc"))).getAsJsonObject();
                    app.addProperty("id", "UK-" + (48212 + r.getLong("id")));
                    out.add(app);
                }
            }
            return out;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private void run(String sql, Object... args) {
        try (PreparedStatement p = con.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
            p.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public synchronized void close() throws SQLException {
        con.close();
    }
}
