package kg.ucredit;

/** Ошибка, текст которой можно показать пользователю. */
final class UserError extends RuntimeException {
    final int code;

    UserError(int code, String message) {
        super(message);
        this.code = code;
    }
}
