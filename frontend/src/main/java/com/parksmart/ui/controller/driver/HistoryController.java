package com.parksmart.ui.controller.driver;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Dialogs;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Reservation;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ReservationApi;
import com.parksmart.ui.service.SoapReservationClient;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/** Historique des réservations du conducteur + annulation + accès au ticket. */
public class HistoryController {

    @FXML private HBox summary;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Button refreshButton;
    @FXML private TableView<Reservation> table;

    private final FilteredList<Reservation> filtered = new FilteredList<>(FXCollections.observableArrayList());
    private final StatCard total = new StatCard("Réservations", "—", "depuis l'inscription", MaterialDesignC.CALENDAR_CHECK_OUTLINE, "primary");
    private final StatCard confirmed = new StatCard("Confirmées", "—", "en cours ou à venir", MaterialDesignC.CHECK_CIRCLE_OUTLINE, "success");
    private final StatCard cancelled = new StatCard("Annulées", "—", "conservées dans l'historique", MaterialDesignC.CLOSE_CIRCLE_OUTLINE, "danger");
    private final StatCard spent = new StatCard("Total dépensé", "—", "hors annulations", MaterialDesignC.CASH_MULTIPLE, "cyan");

    @FXML
    private void initialize() {
        summary.getChildren().addAll(total, confirmed, cancelled, spent);
        statusFilter.getItems().setAll("Tous les statuts", "CONFIRMEE", "TERMINEE", "ANNULEE");
        statusFilter.setValue("Tous les statuts");
        refreshButton.setGraphic(Icons.of(MaterialDesignR.REFRESH, 16));
        refreshButton.setOnAction(e -> load());
        searchField.textProperty().addListener((o, a, b) -> applyFilter());
        statusFilter.valueProperty().addListener((o, a, b) -> applyFilter());

        table.getColumns().setAll(List.of(
                Tables.col("Référence", Reservation::reference, 110),
                Tables.col("Parking", Reservation::parkingName, 220),
                Tables.col("Place", Reservation::spotCode, 70),
                Tables.col("Début", r -> Formats.shortDateTime(r.startTime()), 140),
                Tables.col("Durée", r -> r.durationHours() + " h", 70),
                Tables.col("Prix", r -> Formats.money(r.price()), 100),
                Tables.nodeCol("Statut", r -> Badge.status(r.status()), 110),
                Tables.actions("Actions", 110,
                        r -> "ANNULEE".equals(r.status()) ? null
                                : Tables.iconButton(MaterialDesignT.TICKET_CONFIRMATION_OUTLINE, "Afficher le ticket", "primary", () -> openTicket(r)),
                        r -> r.isCancellable() ? Tables.iconButton(MaterialDesignC.CLOSE_CIRCLE_OUTLINE, "Annuler", "danger", () -> cancel(r)) : null)));
        table.setItems(filtered);
        table.setPlaceholder(new Label("Aucune réservation"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        load();
    }

    private void load() {
        Async.run(ReservationApi::mine, list -> {
            ((javafx.collections.ObservableList<Reservation>) filtered.getSource()).setAll(list);
            total.setValue(String.valueOf(list.size()));
            confirmed.setValue(String.valueOf(list.stream().filter(r -> "CONFIRMEE".equals(r.status())).count()));
            cancelled.setValue(String.valueOf(list.stream().filter(r -> "ANNULEE".equals(r.status())).count()));
            spent.setValue(Formats.money(list.stream().filter(r -> !"ANNULEE".equals(r.status()))
                    .map(Reservation::price).reduce(BigDecimal.ZERO, BigDecimal::add)));
            applyFilter();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void applyFilter() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String st = statusFilter.getValue();
        filtered.setPredicate(r -> (st == null || st.startsWith("Tous") || st.equals(r.status()))
                && (q.isEmpty() || (r.reference() + " " + r.parkingName() + " " + r.spotCode()).toLowerCase(Locale.ROOT).contains(q)));
    }

    private void openTicket(Reservation r) {
        // Le ticket est obtenu via l'opération SOAP generateTicket (idempotente)
        Async.run(() -> SoapReservationClient.generateTicket(r.id()), t -> Navigator.navigate(View.TICKET, t),
                ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void cancel(Reservation r) {
        boolean ok = Dialogs.confirm("Annuler la réservation " + r.reference() + " ?",
                r.parkingName() + " · place " + r.spotCode() + "\n" + Formats.dateTime(r.startTime())
                        + "\n\nLa place sera libérée. La réservation restera visible dans votre historique.",
                "Oui, annuler", true);
        if (!ok) return;
        Async.run(() -> {
            ReservationApi.cancel(r.id());
            return null;
        }, x -> {
            Toast.success("Réservation " + r.reference() + " annulée.");
            load();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }
}
