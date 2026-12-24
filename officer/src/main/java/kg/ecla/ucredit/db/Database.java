package kg.ecla.ucredit.db;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import kg.ecla.ucredit.service.UserException;

/** The SQLite file: connections, tables, backup and restore. */
public class Database {

    private static final List<String> TABLES = List.of("""
            CREATE TABLE IF NOT EXISTS users (
                id            INTEGER PRIMARY KEY,
                username      TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                key_salt      TEXT NOT NULL
            )""", """
            CREATE TABLE IF NOT EXISTS login_guard (
                id           INTEGER PRIMARY KEY CHECK (id = 1),
                fails        INTEGER NOT NULL,
                locked_until INTEGER NOT NULL
            )""", """
            CREATE TABLE IF NOT EXISTS products (
                id         INTEGER PRIMARY KEY,
                name       TEXT NOT NULL UNIQUE,
                rate       TEXT NOT NULL,
                max_amount TEXT NOT NULL,
                max_months INTEGER NOT NULL
            )""", """
            CREATE TABLE IF NOT EXISTS clients (
                id          INTEGER PRIMARY KEY,
                full_name   TEXT NOT NULL,
                phone_enc   TEXT NOT NULL,
                pin_enc     TEXT NOT NULL,
                address_enc TEXT NOT NULL,
                income_enc  TEXT NOT NULL
            )""", """
            CREATE TABLE IF NOT EXISTS loans (
                id          INTEGER PRIMARY KEY,
                contract_no TEXT NOT NULL UNIQUE,
                client_id   INTEGER NOT NULL REFERENCES clients(id),
                product_id  INTEGER NOT NULL REFERENCES products(id),
                amount_enc  TEXT NOT NULL,
                months      INTEGER NOT NULL,
                issued_on   TEXT NOT NULL
            )""", """
            CREATE TABLE IF NOT EXISTS payments (
                id         INTEGER PRIMARY KEY,
                loan_id    INTEGER NOT NULL REFERENCES loans(id) ON DELETE CASCADE,
                paid_on    TEXT NOT NULL,
                amount_enc TEXT NOT NULL
            )""",
            "CREATE INDEX IF NOT EXISTS idx_loans_client ON loans(client_id)",
            "CREATE INDEX IF NOT EXISTS idx_payments_loan ON payments(loan_id)",
            "INSERT OR IGNORE INTO login_guard(id, fails, locked_until) VALUES (1, 0, 0)");

    private final Path file;

    public Database(Path file) {
        this.file = file.toAbsolutePath();
        try {
            Files.createDirectories(this.file.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        createTables();
    }

    /** SQLite checks foreign keys only when asked, and it has to be asked on every connection. */
    public Connection connect() throws SQLException {
        Connection con = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return con;
    }

    /** Copies the whole database. Encrypted columns are copied as they are, still encrypted. */
    public void backup(Path target) {
        if (target.toAbsolutePath().equals(file)) {
            throw new UserException("Выберите другой файл: это рабочая база приложения.");
        }
        run("backup to " + quote(target));
    }

    /** Replaces all current data with the data of a backup file. */
    public void restore(Path source) {
        if (!isBackup(source)) {
            throw new UserException("Это не резервная копия «Универсал Кредит».");
        }
        run("restore from " + quote(source));
        createTables();
    }

    /** A backup must have an account and our tables; anything else would destroy the current data. */
    private static boolean isBackup(Path source) {
        String sql = """
                SELECT (SELECT COUNT(*) FROM users)
                 WHERE (SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name IN (?, ?, ?, ?)) = 4""";
        if (!Files.isRegularFile(source)) {
            return false;
        }
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:" + source.toAbsolutePath());
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "clients");
            ps.setString(2, "loans");
            ps.setString(3, "payments");
            ps.setString(4, "products");
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            return false; // not an SQLite file at all, or a foreign one
        }
    }

    private void createTables() {
        for (String sql : TABLES) {
            run(sql);
        }
    }

    /** Only for fixed commands without user data; queries with values use PreparedStatement in the DAOs. */
    private void run(String sql) {
        try (Connection con = connect(); Statement st = con.createStatement()) {
            st.executeUpdate(sql);
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    /** The driver's backup command cannot take a "?", so the path is checked and quoted here. */
    private static String quote(Path path) {
        String text = path.toAbsolutePath().toString();
        if (text.contains("\"")) {
            throw new UserException("Имя файла не должно содержать кавычек.");
        }
        return "\"" + text + "\"";
    }
}
