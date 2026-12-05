package com.parksmart.ui.controller.admin;

import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Stats;
import com.parksmart.ui.service.AdminApi;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Statistiques détaillées : activité par jour, revenus et occupation par parking. */
public class AdminStatsController {

    @FXML private VBox root;

    private final AreaChart<String, Number> activity = new AreaChart<>(new CategoryAxis(), new NumberAxis());
    private final BarChart<String, Number> revenue = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final TableView<Stats.ParkingStats> table = new TableView<>();
    private final StatCard total = new StatCard("Réservations", "—", "toutes périodes", MaterialDesignC.CALENDAR_MULTIPLE, "primary");
    private final StatCard revenueCard = new StatCard("Chiffre d'affaires", "—", "hors annulations", MaterialDesignC.CASH_MULTIPLE, "success");
    private final StatCard cancelRate = new StatCard("Taux d'annulation", "—", "", MaterialDesignC.CALENDAR_REMOVE_OUTLINE, "danger");
    private final StatCard avgBasket = new StatCard("Panier moyen", "—", "par réservation", MaterialDesignT.TICKET_PERCENT_OUTLINE, "cyan");

    @FXML
    private void initialize() {
        activity.setLegendVisible(false);
        activity.setPrefHeight(300);
        activity.setAnimated(false);
        revenue.setLegendVisible(false);
        revenue.setPrefHeight(300);
        revenue.setAnimated(false);
        ((NumberAxis) revenue.getYAxis()).setLabel("TND");
        VBox actCard = AdminDashboardController.chartCard("Activité de J-6 à J+7 (réservations par jour de début)",
                MaterialDesignC.CHART_AREASPLINE, activity);
        VBox revCard = AdminDashboardController.chartCard("Revenus par parking", MaterialDesignC.CHART_BAR, revenue);
        HBox.setHgrow(actCard, Priority.ALWAYS);
        revCard.setPrefWidth(480);

        table.getColumns().setAll(List.of(
                Tables.col("Code", Stats.ParkingStats::code, 90),
                Tables.col("Parking", Stats.ParkingStats::name, 240),
                Tables.col("Places", Stats.ParkingStats::totalSpots, 80),
                Tables.col("Occupées", Stats.ParkingStats::occupiedNow, 90),
                Tables.nodeCol("Occupation", p -> {
                    ProgressBar bar = new ProgressBar(p.occupancyRate() / 100.0);
                    bar.setPrefWidth(150);
                    bar.getStyleClass().add(p.occupancyRate() > 70 ? "bar-danger" : p.occupancyRate() > 40 ? "bar-warning" : "bar-success");
                    Label l = new Label(Formats.percent(p.occupancyRate()));
                    l.getStyleClass().add("strong-small");
                    HBox h = new HBox(10, bar, l);
                    h.setAlignment(Pos.CENTER_LEFT);
                    return h;
                }, 230),
                Tables.col("Réservations", Stats.ParkingStats::reservations, 110),
                Tables.col("Revenus", p -> Formats.money(p.revenue()), 120)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(400);
        Label tt = new Label("Performance par parking");
        tt.getStyleClass().add("card-title");
        VBox tableCard = new VBox(12, tt, table);
        tableCard.getStyleClass().add("card");

        root.getChildren().addAll(new HBox(16, total, revenueCard, cancelRate, avgBasket), new HBox(16, actCard, revCard), tableCard);
        Async.run(AdminApi::stats, this::show, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void show(Stats s) {
        total.setValue(String.valueOf(s.totalReservations()));
        revenueCard.setValue(Formats.money(s.estimatedRevenue()));
        cancelRate.setValue(Formats.percent(s.totalReservations() == 0 ? 0 : s.cancelledReservations() * 100.0 / s.totalReservations()));
        cancelRate.setCaption(s.cancelledReservations() + " annulation(s)");
        long paid = s.confirmedReservations() + s.completedReservations();
        avgBasket.setValue(paid == 0 ? "—" : Formats.money(s.estimatedRevenue().divide(java.math.BigDecimal.valueOf(paid), 2, java.math.RoundingMode.HALF_UP)));

        DateTimeFormatter f = DateTimeFormatter.ofPattern("EEE dd", Locale.FRANCE);
        XYChart.Series<String, Number> count = new XYChart.Series<>();
        count.setName("Réservations");
        XYChart.Series<String, Number> rev = new XYChart.Series<>();
        rev.setName("Revenus (TND)");
        for (Stats.DailyStats d : s.lastDays()) {
            String label = LocalDate.parse(d.date()).format(f);
            count.getData().add(new XYChart.Data<>(label, d.reservations()));
            rev.getData().add(new XYChart.Data<>(label, d.revenue()));
        }
        activity.getData().setAll(List.of(count)); // les revenus sont détaillés dans le graphique en barres

        XYChart.Series<String, Number> perParking = new XYChart.Series<>();
        s.perParking().forEach(p -> perParking.getData().add(new XYChart.Data<>(p.code(), p.revenue())));
        revenue.getData().setAll(List.of(perParking));
        table.getItems().setAll(s.perParking());
    }
}
