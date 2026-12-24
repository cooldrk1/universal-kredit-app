package kg.ecla.ucredit.db;

import java.sql.SQLException;

/** Unexpected database failure. */
public class DbException extends RuntimeException {

    public DbException(SQLException cause) {
        super(cause);
    }
}
