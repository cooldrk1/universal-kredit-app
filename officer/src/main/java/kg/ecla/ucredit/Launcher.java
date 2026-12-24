package kg.ecla.ucredit;

/**
 * Start class for the installer. Java refuses to start a class that extends Application when
 * JavaFX is on the classpath, so the installer starts this ordinary class instead.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
