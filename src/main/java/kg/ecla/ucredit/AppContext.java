package kg.ecla.ucredit;

import java.nio.file.Path;
import java.time.Clock;
import kg.ecla.ucredit.db.ClientDao;
import kg.ecla.ucredit.db.Database;
import kg.ecla.ucredit.db.LoanDao;
import kg.ecla.ucredit.db.PaymentDao;
import kg.ecla.ucredit.db.ProductDao;
import kg.ecla.ucredit.db.UserDao;
import kg.ecla.ucredit.security.Session;
import kg.ecla.ucredit.service.AuthService;
import kg.ecla.ucredit.service.CreditService;

/** All parts of the program connected to one database file. */
public record AppContext(Database database, Session session, AuthService auth, CreditService credit) {

    public static AppContext open(Path file, Clock clock) {
        Database db = new Database(file);
        Session session = new Session();
        PaymentDao payments = new PaymentDao(db, session);
        CreditService credit = new CreditService(new ClientDao(db, session), new ProductDao(db),
                new LoanDao(db, session, payments), payments, clock);
        return new AppContext(db, session, new AuthService(new UserDao(db), session, clock), credit);
    }
}
