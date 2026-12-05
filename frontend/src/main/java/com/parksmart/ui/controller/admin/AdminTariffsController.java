package com.parksmart.ui.controller.admin;

import com.parksmart.ui.component.FormDialog;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Tariff;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ParkingApi;
import com.parksmart.ui.service.SoapReservationClient;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;

import java.util.List;
import java.util.Map;

/** Gestion des tarifs (REST PUT /tariffs/{id}) + simulateur de prix utilisant le service SOAP. */
public class AdminTariffsController {

    @FXML private TableView<Tariff> table;
    @FXML private VBox multipliersCard;
    @FXML private VBox simulatorCard;

    private final ComboBox<Tariff> parkingBox = new ComboBox<>();
    private final Spinner<Integer> duration = new Spinner<>(1, 72, 3);
    private final ComboBox<String> typeBox = new ComboBox<>();
    private final VBox result = new VBox(4);

    @FXML
    private void initialize() {
        table.getColumns().setAll(List.of(
                Tables.col("Code", Tariff::parkingCode, 85),
                Tables.col("Parking", Tariff::parkingName, 230),
                Tables.col("Zone", Tariff::zone, 130),
                Tables.col("Tarif horaire", t -> Formats.money(t.hourlyRate()), 120),
                Tables.col("Plafond 24 h", t -> Formats.money(t.dailyRate()), 120),
                Tables.col("Heures avant plafond", t -> t.dailyRate().divide(t.hourlyRate(), 1, java.math.RoundingMode.HALF_UP) + " h", 150),
                Tables.actions("", 60, t -> Tables.iconButton(MaterialDesignP.PENCIL_OUTLINE, "Modifier le tarif", "primary", () -> edit(t)))));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setRowFactory(tv -> {
            TableRow<Tariff> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) edit(row.getItem());
            });
            return row;
        });

        Label mt = new Label("Coefficients par type de place", Icons.of(MaterialDesignT.TAG_MULTIPLE_OUTLINE, 18));
        mt.getStyleClass().add("card-title");
        multipliersCard.getChildren().add(mt);

        Label st = new Label("Simulateur de prix (service SOAP)", Icons.of(MaterialDesignC.CALCULATOR_VARIANT_OUTLINE, 18));
        st.getStyleClass().add("card-title");
        Label sd = new Label("Appelle l'opération SOAP calculatePrice : même règle de calcul que les réservations.");
        sd.setWrapText(true);
        sd.getStyleClass().add("muted-small");
        parkingBox.setMaxWidth(Double.MAX_VALUE);
        parkingBox.setConverter(new StringConverter<>() {
            @Override public String toString(Tariff t) { return t == null ? "" : t.parkingCode() + " · " + t.parkingName(); }
            @Override public Tariff fromString(String s) { return null; }
        });
        duration.setEditable(true);
        duration.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 72, 3));
        typeBox.getItems().setAll("STANDARD", "COMPACT", "ELECTRIQUE", "PMR");
        typeBox.setValue("STANDARD");
        typeBox.setMaxWidth(Double.MAX_VALUE);
        Button calc = new Button("Calculer via SOAP", Icons.of(MaterialDesignC.CALCULATOR_VARIANT_OUTLINE, 16));
        calc.getStyleClass().add("btn-cyan");
        calc.setMaxWidth(Double.MAX_VALUE);
        calc.setOnAction(e -> simulate());
        result.getStyleClass().add("price-box");
        result.setVisible(false);
        result.setManaged(false);
        HBox row = new HBox(10, field("Durée (h)", duration), field("Type", typeBox));
        simulatorCard.getChildren().addAll(st, sd, field("Parking", parkingBox), row, calc, result);
        load();
    }

    private void load() {
        Async.run(ParkingApi::tariffs, list -> {
            table.getItems().setAll(list);
            parkingBox.getItems().setAll(list);
            if (!list.isEmpty() && parkingBox.getValue() == null) parkingBox.setValue(list.get(0));
            if (!list.isEmpty() && multipliersCard.getChildren().size() == 1) {
                Map<String, String> labels = Map.of("STANDARD", "Standard", "COMPACT", "Compacte (-20 %)",
                        "ELECTRIQUE", "Électrique (+25 %, borne)", "PMR", "PMR (-50 %)");
                list.get(0).spotTypeMultipliers().forEach((type, m) -> {
                    Label l = new Label(labels.getOrDefault(type, type));
            l.setMinWidth(Region.USE_PREF_SIZE);
                    Region sp = new Region();
                    HBox.setHgrow(sp, Priority.ALWAYS);
                    Label v = new Label("× " + m);
                    v.getStyleClass().add("strong-small");
                    multipliersCard.getChildren().add(new HBox(l, sp, v));
                });
            }
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void edit(Tariff t) {
        new FormDialog("Tarif · " + t.parkingName(), "Le plafond journalier doit être supérieur ou égal au tarif horaire.")
                .text("hourlyRate", "Tarif horaire (TND)", t.hourlyRate().toPlainString(), "")
                .text("dailyRate", "Plafond 24 h (TND)", t.dailyRate().toPlainString(), "")
                .show("Enregistrer", v -> ParkingApi.updateTariff(t.parkingId(),
                        AdminParkingsController.decimal(v.get("hourlyRate")), AdminParkingsController.decimal(v.get("dailyRate"))),
                        saved -> {
                            Toast.success("Tarif de " + saved.parkingName() + " mis à jour.");
                            load();
                        });
    }

    private void simulate() {
        Tariff t = parkingBox.getValue();
        if (t == null) return;
        int h = duration.getValue();
        String type = typeBox.getValue();
        Async.run(() -> SoapReservationClient.calculatePrice(t.parkingId(), h, type), q -> {
            Label total = new Label(Formats.money(q.totalPrice()));
            total.getStyleClass().add("price-big");
            Label exp = new Label(q.explanation());
            exp.setWrapText(true);
            exp.getStyleClass().add("muted-small");
            result.getChildren().setAll(total, exp);
            result.setVisible(true);
            result.setManaged(true);
        }, ex -> Toast.error("SOAP Fault : " + ApiException.userMessage(ex)));
    }

    private static VBox field(String label, javafx.scene.Node control) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        VBox v = new VBox(6, l, control);
        HBox.setHgrow(v, Priority.ALWAYS);
        return v;
    }
}
