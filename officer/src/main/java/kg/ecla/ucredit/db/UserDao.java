package kg.ecla.ucredit.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import kg.ecla.ucredit.model.User;

/** The account and the counter of wrong passwords. */
public class UserDao {

    private final Database db;

    public UserDao(Database db) {
        this.db = db;
    }

    public int count() {
        return (int) readNumber("SELECT COUNT(*) FROM users");
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, key_salt FROM users WHERE username = ?";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(new User(rs.getLong("id"), rs.getString("username"),
                                rs.getString("password_hash"), rs.getString("key_salt")))
                        : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void insert(String username, String passwordHash, String keySalt) {
        String sql = "INSERT INTO users(username, password_hash, key_salt) VALUES (?, ?, ?)";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, keySalt);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public int fails() {
        return (int) readNumber("SELECT fails FROM login_guard");
    }

    /** @return time in milliseconds until which login is blocked, 0 = not blocked */
    public long lockedUntil() {
        return readNumber("SELECT locked_until FROM login_guard");
    }

    public void saveFails(int fails, long lockedUntil) {
        String sql = "UPDATE login_guard SET fails = ?, locked_until = ?";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, fails);
            ps.setLong(2, lockedUntil);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    private long readNumber(String sql) {
        try (Connection con = db.connect();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }
}
