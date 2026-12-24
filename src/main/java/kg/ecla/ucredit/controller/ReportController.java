package kg.ecla.ucredit.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.TextStyle;
import java.util.Locale;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import kg.ecla.ucredit.AppContext;
import kg.ecla.ucredit.model.Loan;
import kg.ecla.ucredit.model.Report;
import kg.ecla.ucredit.service.Money;

/** The report: totals, top 5 debts, products and payments by month. */
public class ReportController {

    private final AppContext app;
    private final MainController main;

    @FXML private Label clientsLabel;
    @FXML private Label activeLabel;
    @FXML private Label leftLabel;
    @FXML private Label overdueLabel;
    @FXML private Label overdueHint;
    @FXML private Label issuedLabel;
    @FXML private Label averageLabel;
    @FXML private TableView<Loan> topTable;
    @FXML private TableView<Report.ProductLine> productTable;
    @FXML private BarChart<String, Number> chart;

    ReportController(AppContext app, MainController main) {
        this.app = app;
        this.main = main;
    }

    @FXML
    private void initialize() {
        Report report = app.credit().report();
        clientsLabel.setText(String.valueOf(report.clients()));
        activeLabel.setText(String.valueOf(report.activeLoans()));
        leftLabel.setText(whole(report.left()));
        overdueLabel.setText(whole(report.overdue()));
        overdueHint.setText("просрочено · кредитов: " + report.overdueLoans());
        issuedLabel.setText(whole(report.issued()));
        averageLabel.setText(whole(report.averageLoan()));

        Ui.textColumn(topTable, "Клиент", 190, Loan::clientName);
        Ui.moneyColumn(topTable, "Осталось, сом", 125, Loan::left);
        Ui.statusColumn(topTable, "Статус", 105, loan -> loan.status(app.credit().today()));
        Ui.fitColumns(topTable);
        topTable.setItems(FXCollections.observableArrayList(report.topDebts()));
        topTable.setOnMouseClicked(event -> {
            Loan selected = topTable.getSelectionModel().getSelectedItem();
            if (event.getClickCount() == 2 && selected != null) {
                main.showLoan(selected.id());
            }
        });

        Ui.textColumn(productTable, "Продукт", 245, Report.ProductLine::product);
        Ui.numberColumn(productTable, "Кредитов", 85, Report.ProductLine::loans);
        Ui.moneyColumn(productTable, "Выдано, сом", 115, Report.ProductLine::issued);
        Ui.moneyColumn(productTable, "Осталось, сом", 125, Report.ProductLine::left);
        Ui.fitColumns(productTable);
        productTable.setItems(FXCollections.observableArrayList(report.products()));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        report.paymentsByMonth().forEach((month, sum) -> series.getData().add(new XYChart.Data<>(
                month.getMonth().getDisplayName(TextStyle.SHORT_STANDALONE, Locale.forLanguageTag("ru")),
                sum.divide(BigDecimal.valueOf(1000)))));
        chart.getData().add(series);
    }

    /** Tiles show whole soms: tyiyns are only noise in totals. */
    private static String whole(BigDecimal value) {
        return Money.format(value.setScale(0, RoundingMode.HALF_UP));
    }
}
