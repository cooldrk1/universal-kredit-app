package kg.ucredit;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Вход сотрудника: PBKDF2, пауза после пяти ошибок, сессия на 30 минут без действий. */
final class StaffAuth {
    private record Session(String name, long until) { }

    private static final long IDLE = 30 * 60_000L, LOCK = 30_000L;
    private static final String WRONG = "Неверный логин или пароль";
    private final Database db;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final String dummy;

    StaffAuth(Database db) throws GeneralSecurityException {
        this.db = db;
        dummy = PasswordUtil.hash("no such user".toCharArray());
    }

    boolean needsSetup() {
        return !db.hasStaff();
    }

    synchronized String setup(String name, String password) throws GeneralSecurityException {
        if (!needsSetup()) throw new UserError(409, "Аккаунт уже создан");
        if (!name.matches("[\\p{L}\\d._ -]{3,40}")) throw new UserError(400, "Логин: от 3 до 40 букв и цифр");
        if (password.length() < 8) throw new UserError(400, "Пароль: не меньше 8 символов");
        db.addStaff(name, PasswordUtil.hash(password.toCharArray()));
        return open(name);
    }

    synchronized String login(String name, String password) throws GeneralSecurityException {
        Database.Staff s = db.staff(name);
        long now = System.currentTimeMillis();
        if (s == null) {
            PasswordUtil.verify(password.toCharArray(), dummy); // то же время, что и для настоящего логина
            throw new UserError(401, WRONG);
        }
        if (s.lockedUntil() > now) throw new UserError(429, "Слишком много ошибок. Подождите " + ((s.lockedUntil() - now) / 1000 + 1) + " с");
        if (!PasswordUtil.verify(password.toCharArray(), s.hash())) {
            boolean lock = s.fails() + 1 >= 5;
            db.guard(name, lock ? 0 : s.fails() + 1, lock ? now + LOCK : 0);
            throw new UserError(401, WRONG);
        }
        db.guard(name, 0, 0);
        return open(name);
    }

    private String open(String name) {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        sessions.put(id, new Session(name, System.currentTimeMillis() + IDLE));
        return id;
    }

    /** @return имя сотрудника или null */
    String user(String session) {
        if (session == null) return null;
        Session s = sessions.computeIfPresent(session, (k, v) ->
                v.until < System.currentTimeMillis() ? null : new Session(v.name, System.currentTimeMillis() + IDLE));
        return s == null ? null : s.name;
    }

    void logout(String session) {
        if (session != null) sessions.remove(session);
    }
}
