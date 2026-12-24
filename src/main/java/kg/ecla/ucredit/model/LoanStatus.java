package kg.ecla.ucredit.model;

public enum LoanStatus {
    ACTIVE("Активен"), OVERDUE("Просрочен"), CLOSED("Погашен");

    private final String title;

    LoanStatus(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
