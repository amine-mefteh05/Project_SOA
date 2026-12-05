package com.parksmart.ui.controller.admin;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Reservation;
import com.parksmart.ui.model.Stats;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.service.AdminApi;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ReservationApi;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignG;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;

import java.util.List;

/** Tableau de bord administrateur : indicateurs et graphiques calculés par le backend (GET /stats). */
public class AdminDashboardController {

    @FXML private VBox root;

    private final StatCard parkings = new StatCard("Parkings", "—", "", MaterialDesignP.PARKING, "primary");
    private final StatCard spots = new StatCard("Places totales", "—", "", MaterialDesignC.CAR_BRAKE_PARKING, "cyan");
    private final StatCard free = new StatCard("Places disponibles", "—", "en ce moment", MaterialDesignC.CHECK_CIRCLE_OUTLINE, "success");
    private final StatCard occupancy = new StatCard("Taux d'occupation", "—", "", MaterialDesignG.GAUGE, "warning");
    private final StatCard confirmed = new StatCard("Réservations confirmées", "—", "en cours ou à venir", MaterialDesignC.CALENDAR_CHECK_OUTLINE, "primary");
    private final StatCard cancelled = new StatCard("Réservations annulées", "—", "conservées dans l'historique", MaterialDesignC.CALENDAR_REMOVE_OUTLINE, "danger");
    private final StatCard completed = new StatCard("Réservations terminées", "—", "", MaterialDesignC.CALENDAR_CLOCK, "violet");
    private final StatCard revenue = new StatCard("Revenus estimés", "—", "confirmées + terminées", MaterialDesignC.CASH_MULTIPLE, "success");
    private final PieChart statusChart = new PieChart();
    private final BarChart<String, Number> occupancyChart = new BarChart<>(new CategoryAxis(), new NumberAxis(0, 100, 20));
    private final TableView<Reservation> latest = new TableView<>();

    @FXML
    private void initialize() {
        Button refresh = new Button("Actualiser", Icons.of(MaterialDesignR.REFRESH, 16));
        refresh.getStyleClass().add("btn-ghost");
        refresh.setOnAction(e -> load());
        Label title = new Label("Indicateurs clés");
        title.getStyleClass().add("h2");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox head = new HBox(10, title, sp, refresh);

        statusChart.setLegendVisible(true);
        statusChart.setLabelsVisible(true);
        statusChart.setPrefHeight(300);
        occupancyChart.setLegendVisible(false);
        occupancyChart.setPrefHeight(300);
        occupancyChart.setAnimated(false);
        ((NumberAxis) occupancyChart.getYAxis()).setLabel("% occupé");
        VBox pieCard = chartCard("Répartition des réservations", MaterialDesignC.CHART_DONUT, statusChart);
        VBox barCard = chartCard("Occupation actuelle par parking", MaterialDesignC.CHART_BAR, occupancyChart);
        HBox.setHgrow(barCard, Priority.ALWAYS);
        pieCard.setPrefWidth(420);

        latest.getColumns().setAll(List.of(
                Tables.col("Référence", Reservation::reference, 110),
                Tables.col("Conducteur", Reservation::userName, 170),
                Tables.col("Parking", Reservation::parkingName, 220),
                Tables.col("Place", Reservation::spotCode, 70),
                Tables.col("Début", r -> Formats.shortDateTime(r.startTime()), 140),
                Tables.col("Prix", r -> Formats.money(r.price()), 100),
                Tables.nodeCol("Statut", r -> Badge.status(r.status()), 110)));
        latest.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        latest.setPrefHeight(330);
        Button all = new Button("Toutes les réservations", Icons.of(MaterialDesignA.ARROW_RIGHT, 15));
        all.getStyleClass().add("btn-link");
        all.setOnAction(e -> Navigator.navigate(View.ADMIN_RESERVATIONS));
        Label lt = new Label("Dernières réservations");
        lt.getStyleClass().add("card-title");
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        VBox latestCard = new VBox(12, new HBox(lt, sp2, all), latest);
        latestCard.getStyleClass().add("card");

        root.getChildren().addAll(head, new HBox(16, parkings, spots, free, occupancy),
                new HBox(16, confirmed, cancelled, completed, revenue), new HBox(16, pieCard, barCard), latestCard);
        load();
    }

    private void load() {
        Async.run(AdminApi::stats, this::show, ex -> Toast.error(ApiException.userMessage(ex)));
        Async.run(() -> ReservationApi.all(null, null), list -> latest.getItems().setAll(list.stream().limit(10).toList()),
                ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void show(Stats s) {
        parkings.setValue(String.valueOf(s.totalParkings()));
        parkings.setCaption(s.activeParkings() + " actif(s)");
        spots.setValue(String.valueOf(s.totalSpots()));
        spots.setCaption(s.outOfServiceSpots() + " hors service");
        free.setValue(String.valueOf(s.availableSpotsNow()));
        free.setCaption(s.occupiedSpotsNow() + " occupée(s) en ce moment");
        occupancy.setValue(Formats.percent(s.occupancyRate()));
        occupancy.setCaption("des places en service");
        confirmed.setValue(String.valueOf(s.confirmedReservations()));
        cancelled.setValue(String.valueOf(s.cancelledReservations()));
        completed.setValue(String.valueOf(s.completedReservations()));
        completed.setCaption(s.totalDrivers() + " conducteur(s) inscrit(s)");
        revenue.setValue(Formats.money(s.estimatedRevenue()));

        statusChart.getData().setAll(
                new PieChart.Data("Confirmées (" + s.confirmedReservations() + ")", s.confirmedReservations()),
                new PieChart.Data("Terminées (" + s.completedReservations() + ")", s.completedReservations()),
                new PieChart.Data("Annulées (" + s.cancelledReservations() + ")", s.cancelledReservations()));
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        s.perParking().forEach(p -> series.getData().add(new XYChart.Data<>(p.code(), p.occupancyRate())));
        occupancyChart.getData().setAll(List.of(series));
    }

    static VBox chartCard(String title, Ikon icon, javafx.scene.Node chart) {
        Label t = new Label(title, Icons.of(icon, 18));
        t.getStyleClass().add("card-title");
        t.setGraphicTextGap(10);
        VBox card = new VBox(8, t, chart);
        card.getStyleClass().add("card");
        VBox.setVgrow(chart, Priority.ALWAYS);
        return card;
    }
}
