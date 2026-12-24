package kg.ecla.ucredit.service;

/** The action is not possible; the message is shown to the user as is. */
public class UserException extends RuntimeException {

    public UserException(String message) {
        super(message);
    }
}
