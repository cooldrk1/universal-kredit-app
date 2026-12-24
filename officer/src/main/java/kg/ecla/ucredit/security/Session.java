package kg.ecla.ucredit.security;

/** Who is signed in and their encryption key. Exists only in memory. */
public class Session {

    private String username;
    private Crypto crypto;

    public void open(String username, Crypto crypto) {
        this.username = username;
        this.crypto = crypto;
    }

    /** Logout: after this nothing can be decrypted until the password is entered again. */
    public void clear() {
        username = null;
        crypto = null;
    }

    public boolean isOpen() {
        return crypto != null;
    }

    public String username() {
        return username;
    }

    public Crypto crypto() {
        if (crypto == null) {
            throw new IllegalStateException("Сначала войдите в аккаунт");
        }
        return crypto;
    }
}
