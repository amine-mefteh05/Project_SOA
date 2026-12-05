package com.parksmart.ui.controller.admin;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Dialogs;
import com.parksmart.ui.component.FormDialog;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Parking;
import com.parksmart.ui.model.Spot;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ParkingApi;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.util.StringConverter;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignD;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** CRUD des places (REST /spots), filtrées par parking. */
public class AdminSpotsController {

    @FXML private HBox summary;
    @FXML private HBox toolbar;
    @FXML private TableView<Spot> table;

    private final ComboBox<Parking> parkingBox = new ComboBox<>();
    private final StatCard total = new StatCard("Places", "—", "dans ce parking", MaterialDesignC.CAR_BRAKE_PARKING, "primary");
    private final StatCard inService = new StatCard("En service", "—", "", MaterialDesignC.CHECK_CIRCLE_OUTLINE, "success");
    private final StatCard off = new StatCard("Hors service", "—", "maintenance", MaterialDesignW.WRENCH_OUTLINE, "danger");

    @FXML
    private void initialize() {
        summary.getChildren().addAll(total, inService, off);
        parkingBox.setPrefWidth(320);
        parkingBox.setConverter(new StringConverter<>() {
            @Override public String toString(Parking p) { return p == null ? "" : p.code() + " · " + p.name(); }
            @Override public Parking fromString(String s) { return null; }
        });
        parkingBox.valueProperty().addListener((o, a, b) -> load());
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button add = new Button("Nouvelle place", Icons.of(MaterialDesignP.PLUS, 17));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> edit(null));
        toolbar.getChildren().addAll(parkingBox, sp, add);

        table.getColumns().setAll(List.of(
                Tables.col("Code", Spot::code, 90),
                Tables.col("Parking", Spot::parkingName, 230),
                Tables.col("Niveau", Spot::level, 80),
                Tables.col("Type", Spot::typeLabel, 170),
                Tables.col("Coefficient", s -> "× " + s.priceMultiplier(), 100),
                Tables.nodeCol("Statut", s -> Badge.status(s.status()), 120),
                Tables.actions("Actions", 140,
                        s -> Tables.iconButton(MaterialDesignP.PENCIL_OUTLINE, "Modifier", "primary", () -> edit(s)),
                        s -> Tables.iconButton("EN_SERVICE".equals(s.status()) ? MaterialDesignW.WRENCH_OUTLINE : MaterialDesignC.CHECK,
                                "EN_SERVICE".equals(s.status()) ? "Passer hors service" : "Remettre en service", "primary", () -> toggle(s)),
                        s -> Tables.iconButton(MaterialDesignD.DELETE_OUTLINE, "Supprimer", "danger", () -> delete(s)))));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Async.run(() -> ParkingApi.list(true), list -> {
            parkingBox.getItems().setAll(list);
            if (!list.isEmpty()) parkingBox.setValue(list.get(0));
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void load() {
        Parking p = parkingBox.getValue();
        if (p == null) return;
        Async.run(() -> ParkingApi.spots(p.id()), list -> {
            table.getItems().setAll(list);
            total.setValue(String.valueOf(list.size()));
            long ok = list.stream().filter(s -> "EN_SERVICE".equals(s.status())).count();
            inService.setValue(String.valueOf(ok));
            off.setValue(String.valueOf(list.size() - ok));
            inService.setCaption(Formats.percent(list.isEmpty() ? 0 : ok * 100.0 / list.size()) + " du parc");
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void edit(Spot s) {
        Parking p = parkingBox.getValue();
        if (p == null) return;
        boolean creation = s == null;
        FormDialog form = new FormDialog(creation ? "Nouvelle place · " + p.code() : "Modifier la place " + s.code(), p.name())
                .text("code", "Code", creation ? "" : s.code(), "A-25")
                .text("level", "Niveau", creation ? "0" : String.valueOf(s.level()), "0, -1, 1...")
                .combo("type", "Type", List.of("STANDARD", "COMPACT", "ELECTRIQUE", "PMR"), creation ? "STANDARD" : s.type())
                .combo("status", "Statut", List.of("EN_SERVICE", "HORS_SERVICE"), creation ? "EN_SERVICE" : s.status());
        form.show(creation ? "Créer" : "Enregistrer", v -> {
            Map<String, Object> body = new HashMap<>(v);
            body.put("parkingId", p.id());
            body.put("level", parseInt(v.get("level")));
            return creation ? ParkingApi.createSpot(body) : ParkingApi.updateSpot(s.id(), body);
        }, saved -> {
            Toast.success("Place " + saved.code() + (creation ? " créée." : " mise à jour."));
            load();
        });
    }

    private void toggle(Spot s) {
        Map<String, Object> body = new HashMap<>();
        body.put("parkingId", s.parkingId());
        body.put("code", s.code());
        body.put("status", "EN_SERVICE".equals(s.status()) ? "HORS_SERVICE" : "EN_SERVICE");
        Async.run(() -> ParkingApi.updateSpot(s.id(), body), x -> {
            Toast.success("Place " + s.code() + " : " + Formats.statusLabel(x.status()).toLowerCase());
            load();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void delete(Spot s) {
        if (!Dialogs.confirm("Supprimer la place " + s.code() + " ?",
                "Si la place a déjà été réservée, le serveur refusera la suppression (409) pour préserver l'historique.",
                "Supprimer", true)) return;
        Async.run(() -> {
            ParkingApi.deleteSpot(s.id());
            return null;
        }, x -> {
            Toast.success("Place supprimée.");
            load();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private static Integer parseInt(String s) {
        try {
            return s == null || s.isBlank() ? 0 : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new ApiException(400, "VALIDATION_ERROR", "Le niveau doit être un nombre entier.", List.of());
        }
    }
}
