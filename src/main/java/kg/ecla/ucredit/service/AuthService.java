package kg.ecla.ucredit.service;

import java.security.GeneralSecurityException;
import java.time.Clock;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;
import kg.ecla.ucredit.db.UserDao;
import kg.ecla.ucredit.model.User;
import kg.ecla.ucredit.security.Crypto;
import kg.ecla.ucredit.security.PasswordUtil;
import kg.ecla.ucredit.security.Session;

/** Account creation, login with lockout, logout. */
public class AuthService {

    public static final int MIN_PASSWORD = 8;
    private static final int MAX_FAILS = 5;
    private static final int LOCK_SECONDS = 30;

    private final UserDao users;
    private final Session session;
    private final Clock clock;

    public AuthService(UserDao users, Session session, Clock clock) {
        this.users = users;
        this.session = session;
        this.clock = clock;
    }

    public boolean hasAccount() {
        return users.count() > 0;
    }

    public void createAccount(String username, char[] password, char[] confirm) {
        String name = username.strip();
        if (hasAccount()) {
            throw new UserException("Аккаунт уже создан. Войдите в него.");
        }
        if (!name.matches("[\\p{L}\\d._-]{3,30}")) {
            throw new UserException("Логин: от 3 до 30 букв, цифр, точек или дефисов.");
        }
        if (password.length < MIN_PASSWORD) {
            throw new UserException("Пароль — минимум " + MIN_PASSWORD + " символов.");
        }
        if (!Arrays.equals(password, confirm)) {
            throw new UserException("Пароли не совпадают.");
        }
        try {
            byte[] keySalt = PasswordUtil.newSalt();
            users.insert(name, PasswordUtil.hash(password), Base64.getEncoder().encodeToString(keySalt));
            session.open(name, new Crypto(password, keySalt));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** One general message for a wrong name and a wrong password, so that names cannot be guessed. */
    public void login(String username, char[] password) {
        if (secondsLocked() > 0) {
            throw new UserException("Слишком много попыток. Подождите " + secondsLocked() + " сек.");
        }
        try {
            Optional<User> user = users.findByUsername(username.strip());
            if (user.isEmpty() || !PasswordUtil.verify(password, user.get().passwordHash())) {
                registerFail();
                throw new UserException("Неверный логин или пароль.");
            }
            users.saveFails(0, 0);
            byte[] keySalt = Base64.getDecoder().decode(user.get().keySalt());
            session.open(user.get().username(), new Crypto(password, keySalt));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Seconds until the next attempt is allowed. Kept in the database: a restart does not help. */
    public long secondsLocked() {
        long millis = users.lockedUntil() - clock.millis();
        return millis <= 0 ? 0 : (millis + 999) / 1000;
    }

    public void logout() {
        session.clear();
    }

    private void registerFail() {
        int fails = users.fails() + 1;
        if (fails >= MAX_FAILS) {
            users.saveFails(0, clock.millis() + LOCK_SECONDS * 1000L);
        } else {
            users.saveFails(fails, 0);
        }
    }
}
