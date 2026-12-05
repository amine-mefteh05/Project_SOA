package com.parksmart.ui.controller.admin;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Dialogs;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Parking;
import com.parksmart.ui.model.Reservation;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ParkingApi;
import com.parksmart.ui.service.ReservationApi;
import com.parksmart.ui.service.SoapReservationClient;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Gestion de toutes les réservations (ADMIN) : recherche, filtres, ticket et annulation. */
public class AdminReservationsController {

    @FXML private HBox summary;
    @FXML private HBox toolbar;
    @FXML private TableView<Reservation> table;

    private final ObservableList<Reservation> data = FXCollections.observableArrayList();
    private final FilteredList<Reservation> filtered = new FilteredList<>(data);
    private final TextField search = new TextField();
    private final ComboBox<String> parkingBox = new ComboBox<>();
    private final ComboBox<String> statusBox = new ComboBox<>();
    private final List<Parking> parkings = new ArrayList<>();
    private final StatCard shown = new StatCard("Résultats", "—", "réservation(s) affichée(s)", MaterialDesignC.CALENDAR_SEARCH, "primary");
    private final StatCard amount = new StatCard("Montant", "—", "hors annulations", MaterialDesignC.CASH_MULTIPLE, "success");

    @FXML
    private void initialize() {
        summary.getChildren().addAll(shown, amount);
        search.setPromptText("Référence, conducteur, place…");
        search.setPrefWidth(280);
        search.textProperty().addListener((o, a, b) -> applyFilter());
        parkingBox.getItems().add("Tous les parkings");
        parkingBox.setValue("Tous les parkings");
        parkingBox.valueProperty().addListener((o, a, b) -> load());
        statusBox.getItems().setAll("Tous les statuts", "CONFIRMEE", "TERMINEE", "ANNULEE");
        statusBox.setValue("Tous les statuts");
        statusBox.valueProperty().addListener((o, a, b) -> load());
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button refresh = new Button("Actualiser", Icons.of(MaterialDesignR.REFRESH, 16));
        refresh.getStyleClass().add("btn-ghost");
        refresh.setOnAction(e -> load());
        toolbar.getChildren().addAll(search, parkingBox, statusBox, sp, refresh);

        table.getColumns().setAll(List.of(
                Tables.col("Référence", Reservation::reference, 100),
                Tables.col("Conducteur", Reservation::userName, 160),
                Tables.col("Parking", Reservation::parkingName, 200),
                Tables.col("Place", Reservation::spotCode, 65),
                Tables.col("Début", r -> Formats.shortDateTime(r.startTime()), 130),
                Tables.col("Fin", r -> Formats.shortDateTime(r.endTime()), 130),
                Tables.col("Prix", r -> Formats.money(r.price()), 95),
                Tables.nodeCol("Statut", r -> Badge.status(r.status()), 105),
                Tables.actions("Actions", 100,
                        r -> "ANNULEE".equals(r.status()) ? null
                                : Tables.iconButton(MaterialDesignT.TICKET_CONFIRMATION_OUTLINE, "Ticket (SOAP)", "primary", () -> ticket(r)),
                        r -> r.isCancellable() ? Tables.iconButton(MaterialDesignC.CLOSE_CIRCLE_OUTLINE, "Annuler", "danger", () -> cancel(r)) : null)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setItems(filtered);

        Async.run(() -> ParkingApi.list(true), list -> {
            parkings.addAll(list);
            list.forEach(p -> parkingBox.getItems().add(p.code() + " · " + p.name()));
        }, ex -> {
        });
        load();
    }

    private void load() {
        Long parkingId = null;
        int idx = parkingBox.getSelectionModel().getSelectedIndex();
        if (idx > 0 && idx - 1 < parkings.size()) parkingId = parkings.get(idx - 1).id();
        String status = statusBox.getValue() == null || statusBox.getValue().startsWith("Tous") ? null : statusBox.getValue();
        Long pid = parkingId;
        Async.run(() -> ReservationApi.all(pid, status), list -> {
            data.setAll(list);
            applyFilter();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void applyFilter() {
        String q = search.getText().toLowerCase(Locale.ROOT).trim();
        filtered.setPredicate(r -> q.isEmpty()
                || (r.reference() + " " + r.userName() + " " + r.userEmail() + " " + r.spotCode() + " " + r.parkingName())
                .toLowerCase(Locale.ROOT).contains(q));
        shown.setValue(String.valueOf(filtered.size()));
        amount.setValue(Formats.money(filtered.stream().filter(r -> !"ANNULEE".equals(r.status()))
                .map(Reservation::price).reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    private void ticket(Reservation r) {
        Async.run(() -> SoapReservationClient.generateTicket(r.id()), t -> Navigator.navigate(View.TICKET, t),
                ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void cancel(Reservation r) {
        if (!Dialogs.confirm("Annuler " + r.reference() + " ?", r.userName() + " · " + r.parkingName() + " · place "
                + r.spotCode() + "\nLa réservation restera dans l'historique avec le statut « Annulée ».", "Annuler la réservation", true)) {
            return;
        }
        Async.run(() -> {
            ReservationApi.cancel(r.id());
            return null;
        }, x -> {
            Toast.success("Réservation " + r.reference() + " annulée.");
            load();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }
}
