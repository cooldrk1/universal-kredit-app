package kg.ecla.ucredit.db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.Product;
import kg.ecla.ucredit.security.Crypto;
import kg.ecla.ucredit.security.Session;

/** Loans joined with their clients and products. The amount is encrypted. */
public class LoanDao {

    private final Database db;
    private final Session session;
    private final PaymentDao payments;

    public LoanDao(Database db, Session session, PaymentDao payments) {
        this.db = db;
        this.session = session;
        this.payments = payments;
    }

    public List<Loan> findAll() {
        String sql = """
                SELECT l.id, l.contract_no, l.amount_enc, l.months, l.issued_on,
                       c.id AS client_id, c.full_name,
                       p.id AS product_id, p.name, p.rate, p.max_amount, p.max_months
                  FROM loans l
                  JOIN clients c  ON c.id = l.client_id
                  JOIN products p ON p.id = l.product_id
                 ORDER BY l.issued_on DESC, l.id DESC""";
        // Sums cannot be counted in SQL: SQLite sees only encrypted text.
        Map<Long, BigDecimal> paid = payments.totalsByLoan();
        Crypto crypto = session.crypto();
        try (Connection con = db.connect();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Loan> loans = new ArrayList<>();
            while (rs.next()) {
                Product product = new Product(rs.getLong("product_id"), rs.getString("name"),
                        new BigDecimal(rs.getString("rate")), new BigDecimal(rs.getString("max_amount")),
                        rs.getInt("max_months"));
                loans.add(new Loan(rs.getLong("id"), rs.getString("contract_no"),
                        rs.getLong("client_id"), rs.getString("full_name"), product,
                        new BigDecimal(crypto.decrypt(rs.getString("amount_enc"))),
                        rs.getInt("months"), LocalDate.parse(rs.getString("issued_on")),
                        paid.getOrDefault(rs.getLong("id"), BigDecimal.ZERO)));
            }
            return loans;
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void insert(long clientId, long productId, BigDecimal amount, int months, LocalDate issuedOn) {
        String sql = """
                INSERT INTO loans(contract_no, client_id, product_id, amount_enc, months, issued_on)
                VALUES (?, ?, ?, ?, ?, ?)""";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nextContractNo(con, issuedOn));
            ps.setLong(2, clientId);
            ps.setLong(3, productId);
            ps.setString(4, session.crypto().encrypt(amount.toPlainString()));
            ps.setInt(5, months);
            ps.setString(6, issuedOn.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void update(long id, long clientId, long productId, BigDecimal amount, int months, LocalDate issuedOn) {
        String sql = """
                UPDATE loans SET client_id = ?, product_id = ?, amount_enc = ?, months = ?, issued_on = ?
                 WHERE id = ?""";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, clientId);
            ps.setLong(2, productId);
            ps.setString(3, session.crypto().encrypt(amount.toPlainString()));
            ps.setInt(4, months);
            ps.setString(5, issuedOn.toString());
            ps.setLong(6, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    /** The payments of the loan are deleted by the database (ON DELETE CASCADE). */
    public void delete(long id) {
        try (Connection con = db.connect();
             PreparedStatement ps = con.prepareStatement("DELETE FROM loans WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    /** Month, year and a running number, for example 12-2026-0007. */
    private static String nextContractNo(Connection con, LocalDate issuedOn) throws SQLException {
        String sql = "SELECT COALESCE(MAX(CAST(substr(contract_no, 9) AS INTEGER)), 0) + 1 FROM loans";
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return "%02d-%d-%04d".formatted(issuedOn.getMonthValue(), issuedOn.getYear(), rs.getInt(1));
        }
    }
}
