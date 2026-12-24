package kg.ecla.ucredit.db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import kg.ecla.ucredit.model.Client;
import kg.ecla.ucredit.security.Crypto;
import kg.ecla.ucredit.security.Session;

/**
 * Clients. Phone, PIN, address and income are encrypted before saving and decrypted after reading,
 * so the rest of the application works with plain values.
 */
public class ClientDao {

    private final Database db;
    private final Session session;

    public ClientDao(Database db, Session session) {
        this.db = db;
        this.session = session;
    }

    public List<Client> findAll() {
        String sql = """
                SELECT c.id, c.full_name, c.phone_enc, c.pin_enc, c.address_enc, c.income_enc,
                       COUNT(l.id) AS loan_count
                  FROM clients c
                  LEFT JOIN loans l ON l.client_id = c.id
                 GROUP BY c.id
                 ORDER BY c.full_name""";
        Crypto crypto = session.crypto();
        try (Connection con = db.connect();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Client> clients = new ArrayList<>();
            while (rs.next()) {
                clients.add(new Client(rs.getLong("id"), rs.getString("full_name"),
                        crypto.decrypt(rs.getString("phone_enc")),
                        crypto.decrypt(rs.getString("pin_enc")),
                        crypto.decrypt(rs.getString("address_enc")),
                        new BigDecimal(crypto.decrypt(rs.getString("income_enc"))),
                        rs.getInt("loan_count")));
            }
            return clients;
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void insert(Client client) {
        String sql = """
                INSERT INTO clients(full_name, phone_enc, pin_enc, address_enc, income_enc)
                VALUES (?, ?, ?, ?, ?)""";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            setFields(ps, client);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void update(Client client) {
        String sql = """
                UPDATE clients
                   SET full_name = ?, phone_enc = ?, pin_enc = ?, address_enc = ?, income_enc = ?
                 WHERE id = ?""";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            setFields(ps, client);
            ps.setLong(6, client.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void delete(long id) {
        try (Connection con = db.connect();
             PreparedStatement ps = con.prepareStatement("DELETE FROM clients WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    private void setFields(PreparedStatement ps, Client client) throws SQLException {
        Crypto crypto = session.crypto();
        ps.setString(1, client.fullName());
        ps.setString(2, crypto.encrypt(client.phone()));
        ps.setString(3, crypto.encrypt(client.pin()));
        ps.setString(4, crypto.encrypt(client.address()));
        ps.setString(5, crypto.encrypt(client.income().toPlainString()));
    }
}
