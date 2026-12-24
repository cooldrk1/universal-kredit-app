package kg.ecla.ucredit.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;
import kg.ecla.ucredit.model.LoanStatus;
import kg.ecla.ucredit.service.Money;
import kg.ecla.ucredit.service.UserException;

/** Small helpers shared by the screens. */
final class Ui {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static final double SCROLL_BAR = 24;

    private Ui() {
    }

    static String date(LocalDate date) {
        return DATE.format(date);
    }

    static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    /** Runs an action; if a rule is broken, writes the reason into the label. */
    static boolean attempt(Label error, Runnable action) {
        try {
            action.run();
            show(error, false);
            return true;
        } catch (UserException e) {
            error.setText(e.getMessage());
            show(error, true);
            return false;
        }
    }

    /** A date can only be picked from the calendar, so it cannot be mistyped. */
    static void setUpDate(DatePicker picker, LocalDate value) {
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : date(date);
            }

            @Override
            public LocalDate fromString(String text) {
                return text.isBlank() ? null : LocalDate.parse(text, DATE);
            }
        });
        picker.setEditable(false);
        picker.setValue(value);
    }

    /** Adds a column; numbers and dates are sorted by value, not by text. */
    static <T, V extends Comparable<? super V>> void column(TableView<T> table, String title, double width,
                                                            Function<T, V> value, Function<V, String> text,
                                                            String styleClass) {
        TableColumn<T, V> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(row -> new SimpleObjectProperty<>(value.apply(row.getValue())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(V item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : text.apply(item));
            }
        });
        column.getStyleClass().add(styleClass);
        table.getColumns().add(column);
    }

    static <T> void textColumn(TableView<T> table, String title, double width, Function<T, String> value) {
        column(table, title, width, value, text -> text, "text-column");
    }

    static <T> void dateColumn(TableView<T> table, String title, double width, Function<T, LocalDate> value) {
        // LocalDate is comparable only through ChronoLocalDate, so it is sorted as "yyyy-MM-dd"
        column(table, title, width, row -> value.apply(row).toString(),
                text -> date(LocalDate.parse(text)), "text-column");
    }

    static <T> void moneyColumn(TableView<T> table, String title, double width,
                                Function<T, BigDecimal> value) {
        column(table, title, width, value, Money::plain, "number-column");
    }

    static <T> void numberColumn(TableView<T> table, String title, double width, Function<T, Integer> value) {
        column(table, title, width, value, String::valueOf, "number-column");
    }

    static <T> void statusColumn(TableView<T> table, String title, double width, Function<T, LoanStatus> value) {
        TableColumn<T, LoanStatus> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(row -> new SimpleObjectProperty<>(value.apply(row.getValue())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(LoanStatus status, boolean empty) {
                super.updateItem(status, empty);
                setGraphic(empty || status == null ? null : badge(status));
            }
        });
        table.getColumns().add(column);
    }

    /** Shares the whole width of the table between its columns in proportion to their initial widths. */
    static void fitColumns(TableView<?> table) {
        double total = table.getColumns().stream().mapToDouble(TableColumn::getPrefWidth).sum();
        for (TableColumn<?, ?> column : table.getColumns()) {
            double share = column.getPrefWidth() / total;
            column.prefWidthProperty().bind(table.widthProperty().subtract(SCROLL_BAR).multiply(share));
        }
    }

    static Label badge(LoanStatus status) {
        Label badge = new Label(status.toString());
        badge.getStyleClass().addAll("badge", status.name().toLowerCase(Locale.ROOT));
        return badge;
    }
}
