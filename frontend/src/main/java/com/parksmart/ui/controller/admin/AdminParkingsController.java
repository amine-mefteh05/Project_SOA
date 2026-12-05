package com.parksmart.ui.controller.admin;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Dialogs;
import com.parksmart.ui.component.FormDialog;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Parking;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ParkingApi;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignD;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** CRUD des parkings (REST POST / PUT / DELETE /parkings). */
public class AdminParkingsController {

    @FXML private HBox summary;
    @FXML private HBox toolbar;
    @FXML private TableView<Parking> table;

    private final ObservableList<Parking> data = FXCollections.observableArrayList();
    private final FilteredList<Parking> filtered = new FilteredList<>(data);
    private final StatCard count = new StatCard("Parkings", "—", "", MaterialDesignP.PARKING, "primary");
    private final StatCard capacity = new StatCard("Capacité", "—", "places au total", MaterialDesignC.CAR_BRAKE_PARKING, "cyan");
    private final StatCard free = new StatCard("Places libres", "—", "en ce moment", MaterialDesignC.CHECK_CIRCLE_OUTLINE, "success");

    @FXML
    private void initialize() {
        summary.getChildren().addAll(count, capacity, free);
        TextField search = new TextField();
        search.setPromptText("Rechercher (nom, code, zone, ville)…");
        search.setPrefWidth(320);
        search.textProperty().addListener((o, a, b) -> {
            String q = b.toLowerCase(Locale.ROOT);
            filtered.setPredicate(p -> (p.code() + " " + p.name() + " " + p.zone() + " " + p.city()).toLowerCase(Locale.ROOT).contains(q));
        });
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button add = new Button("Nouveau parking", Icons.of(MaterialDesignP.PLUS, 17));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> edit(null));
        toolbar.getChildren().addAll(search, sp, add);

        table.getColumns().setAll(List.of(
                Tables.col("Code", Parking::code, 85),
                Tables.nodeCol("Parking", p -> {
                    Label n = new Label(p.name());
                    n.getStyleClass().add("strong-small");
                    Label a = new Label(p.address());
                    a.getStyleClass().add("muted-small");
                    return new VBox(1, n, a);
                }, 260),
                Tables.col("Zone", Parking::zone, 120),
                Tables.col("Ville", Parking::city, 80),
                Tables.col("Tarif / h", p -> Formats.money(p.hourlyRate()), 95),
                Tables.col("Plafond / j", p -> Formats.money(p.dailyRate()), 100),
                Tables.col("Places", Parking::totalSpots, 70),
                Tables.nodeCol("Occupation", p -> {
                    ProgressBar bar = new ProgressBar(p.occupancyRate() / 100);
                    bar.setPrefWidth(90);
                    bar.getStyleClass().add("bar-primary");
                    Label l = new Label(Formats.percent(p.occupancyRate()));
                    l.getStyleClass().add("muted-small");
                    HBox h = new HBox(8, bar, l);
                    h.setAlignment(Pos.CENTER_LEFT);
                    return h;
                }, 150),
                Tables.nodeCol("État", p -> Badge.of(p.active() ? "Actif" : "Inactif", p.active() ? "success" : "muted"), 80),
                Tables.actions("Actions", 100,
                        p -> Tables.iconButton(MaterialDesignP.PENCIL_OUTLINE, "Modifier", "primary", () -> edit(p)),
                        p -> Tables.iconButton(MaterialDesignD.DELETE_OUTLINE, "Supprimer", "danger", () -> delete(p)))));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setItems(filtered);
        table.setRowFactory(tv -> {
            var row = new javafx.scene.control.TableRow<Parking>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) edit(row.getItem());
            });
            return row;
        });
        load();
    }

    private void load() {
        Async.run(() -> ParkingApi.list(true), list -> {
            data.setAll(list);
            count.setValue(String.valueOf(list.size()));
            count.setCaption(list.stream().filter(Parking::active).count() + " actif(s)");
            capacity.setValue(String.valueOf(list.stream().mapToInt(Parking::totalSpots).sum()));
            free.setValue(String.valueOf(list.stream().mapToInt(Parking::availableSpotsNow).sum()));
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void edit(Parking p) {
        boolean creation = p == null;
        FormDialog form = new FormDialog(creation ? "Nouveau parking" : "Modifier " + p.code(),
                "Les données sont validées par le serveur (REST).")
                .text("code", "Code", creation ? "" : p.code(), "PARK009")
                .text("name", "Nom", creation ? "" : p.name(), "Parking ...")
                .text("address", "Adresse", creation ? "" : p.address(), "")
                .text("city", "Ville", creation ? "Sfax" : p.city(), "")
                .text("zone", "Zone", creation ? "" : p.zone(), "Centre-ville")
                .text("hourlyRate", "Tarif horaire (TND)", creation ? "" : p.hourlyRate().toPlainString(), "2.00")
                .text("dailyRate", "Plafond journalier", creation ? "" : p.dailyRate().toPlainString(), "15.00")
                .text("openingHours", "Horaires", creation ? "24h/24 - 7j/7" : p.openingHours(), "")
                .text("latitude", "Latitude", creation || p.latitude() == null ? "" : p.latitude().toString(), "34.74")
                .text("longitude", "Longitude", creation || p.longitude() == null ? "" : p.longitude().toString(), "10.76")
                .check("covered", "Couvert", !creation && p.covered())
                .check("evCharging", "Bornes électriques", !creation && p.evCharging())
                .check("active", "Actif", creation || p.active())
                .area("description", "Description", creation ? "" : p.description());
        form.show(creation ? "Créer" : "Enregistrer", v -> {
            Map<String, Object> body = new LinkedHashMap<>(v);
            body.put("hourlyRate", decimal(v.get("hourlyRate")));
            body.put("dailyRate", decimal(v.get("dailyRate")));
            body.put("latitude", decimal(v.get("latitude")));
            body.put("longitude", decimal(v.get("longitude")));
            body.put("covered", Boolean.parseBoolean(v.get("covered")));
            body.put("evCharging", Boolean.parseBoolean(v.get("evCharging")));
            body.put("active", Boolean.parseBoolean(v.get("active")));
            return creation ? ParkingApi.create(body) : ParkingApi.update(p.id(), body);
        }, saved -> {
            Toast.success("Parking " + saved.code() + (creation ? " créé." : " mis à jour."));
            load();
        });
    }

    private void delete(Parking p) {
        if (!Dialogs.confirm("Supprimer " + p.name() + " ?",
                "Le parking et ses " + p.totalSpots() + " places seront supprimés. Si des réservations existent, "
                        + "le serveur refusera (409) : désactivez-le plutôt.", "Supprimer", true)) return;
        Async.run(() -> {
            ParkingApi.delete(p.id());
            return null;
        }, x -> {
            Toast.success("Parking supprimé.");
            load();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    static BigDecimal decimal(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ApiException(400, "VALIDATION_ERROR", "Valeur numérique invalide : " + s, List.of());
        }
    }
}
