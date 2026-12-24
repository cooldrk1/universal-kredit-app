package kg.ecla.ucredit.db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import kg.ecla.ucredit.model.Product;

/** Loan products. The list comes from docs/SRS.md, table F-04. */
public class ProductDao {

    private static final List<Product> DEFAULTS = List.of(
            product(1, "Потребительский кредит", "29.2", "1000000", 48),
            product(2, "Кредиты на развитие бизнеса", "29.59", "3000000", 60),
            product(3, "Женское предпринимательство", "29.59", "3000000", 60),
            product(4, "Кредит «Мигрант»", "29.59", "3000000", 60),
            product(5, "Кредит на приобретение товара", "29.2", "150000", 24),
            product(6, "Развитие сельского хозяйства", "29.59", "3000000", 48),
            product(7, "Ремонт и строительство", "29.59", "3000000", 48),
            product(8, "Устойчивое развитие (зелёные)", "29.59", "3000000", 60));

    private final Database db;

    public ProductDao(Database db) {
        this.db = db;
    }

    /** Fills the table on the first run. */
    public void insertDefaults() {
        String sql = "INSERT OR IGNORE INTO products(id, name, rate, max_amount, max_months) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = db.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (Product product : DEFAULTS) {
                ps.setLong(1, product.id());
                ps.setString(2, product.name());
                ps.setString(3, product.rate().toPlainString());
                ps.setString(4, product.maxAmount().toPlainString());
                ps.setInt(5, product.maxMonths());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public List<Product> findAll() {
        String sql = "SELECT id, name, rate, max_amount, max_months FROM products ORDER BY id";
        try (Connection con = db.connect();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Product> products = new ArrayList<>();
            while (rs.next()) {
                products.add(new Product(rs.getLong("id"), rs.getString("name"),
                        new BigDecimal(rs.getString("rate")), new BigDecimal(rs.getString("max_amount")),
                        rs.getInt("max_months")));
            }
            return products;
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    private static Product product(long id, String name, String rate, String maxAmount, int maxMonths) {
        return new Product(id, name, new BigDecimal(rate), new BigDecimal(maxAmount), maxMonths);
    }
}
