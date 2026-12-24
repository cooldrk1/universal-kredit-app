package kg.ecla.ucredit.db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import kg.ecla.ucredit.model.Payment;
import kg.ecla.ucredit.security.Session;

/** Payments for loans. The amount is encrypted. */
public class PaymentDao {

    private final Database db;
    private final Session session;

    public PaymentDao(Database db, Session session) {
        this.db = db;
        this.session = session;
    }

    public List<Payment> findAll() {
        String sql = "SELECT id, loan_id, paid_on, amount_enc FROM payments ORDER BY paid_on DESC, id DESC";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            return read(ps);
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public List<Payment> findByLoan(long loanId) {
        String sql = """
                SELECT id, loan_id, paid_on, amount_enc FROM payments
                 WHERE loan_id = ? ORDER BY paid_on DESC, id DESC""";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, loanId);
            return read(ps);
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    Map<Long, BigDecimal> totalsByLoan() {
        Map<Long, BigDecimal> totals = new HashMap<>();
        for (Payment payment : findAll()) {
            totals.merge(payment.loanId(), payment.amount(), BigDecimal::add);
        }
        return totals;
    }

    public void insert(long loanId, LocalDate paidOn, BigDecimal amount) {
        String sql = "INSERT INTO payments(loan_id, paid_on, amount_enc) VALUES (?, ?, ?)";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, loanId);
            ps.setString(2, paidOn.toString());
            ps.setString(3, session.crypto().encrypt(amount.toPlainString()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void delete(long id) {
        try (Connection con = db.connect();
             PreparedStatement ps = con.prepareStatement("DELETE FROM payments WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    private List<Payment> read(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Payment> payments = new ArrayList<>();
            while (rs.next()) {
                payments.add(new Payment(rs.getLong("id"), rs.getLong("loan_id"),
                        LocalDate.parse(rs.getString("paid_on")),
                        new BigDecimal(session.crypto().decrypt(rs.getString("amount_enc")))));
            }
            return payments;
        }
    }
}
