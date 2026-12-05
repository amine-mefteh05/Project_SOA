package com.parksmart.ui.controller.driver;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Dialogs;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Parking;
import com.parksmart.ui.model.PriceQuote;
import com.parksmart.ui.model.Reservation;
import com.parksmart.ui.model.SearchContext;
import com.parksmart.ui.model.Spot;
import com.parksmart.ui.model.Tariff;
import com.parksmart.ui.model.Ticket;
import com.parksmart.ui.model.ValidationOutcome;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.navigation.ViewController;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ParkingApi;
import com.parksmart.ui.service.ReservationApi;
import com.parksmart.ui.service.Session;
import com.parksmart.ui.service.SoapReservationClient;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import com.parksmart.ui.util.TimeSlots;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignE;
import org.kordamp.ikonli.materialdesign2.MaterialDesignG;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;
import org.kordamp.ikonli.materialdesign2.MaterialDesignW;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Détails d'un parking + réservation.
 * Enchaînement démontrant la SOA : REST (parking, places) → SOAP calculatePrice → SOAP validateReservation
 * → REST POST /reservations → SOAP generateTicket → affichage du ticket.
 */
public class ParkingDetailsController implements ViewController {

    @FXML private VBox headerCard;
    @FXML private ComboBox<String> levelFilter;
    @FXML private ComboBox<String> typeFilter;
    @FXML private Label periodLabel;
    @FXML private HBox legend;
    @FXML private FlowPane spotGrid;
    @FXML private VBox tariffCard;
    @FXML private Label selectedLabel;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> timeBox;
    @FXML private Spinner<Integer> durationSpinner;
    @FXML private TextField plateField;
    @FXML private Button priceButton;
    @FXML private VBox priceBox;
    @FXML private Button reserveButton;

    private long parkingId;
    private Parking parking;
    private List<Spot> spots = List.of();
    private Spot selected;
    private boolean loading;

    @FXML
    private void initialize() {
        durationSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 72, 2));
        timeBox.getItems().setAll(TimeSlots.all());
        priceButton.setGraphic(Icons.of(MaterialDesignC.CALCULATOR_VARIANT_OUTLINE, 17));
        reserveButton.setGraphic(Icons.of(MaterialDesignC.CHECK_CIRCLE_OUTLINE, 17));
        priceButton.setOnAction(e -> calculatePrice());
        reserveButton.setOnAction(e -> reserve());
        legend.getChildren().addAll(swatch("spot-free", "Libre"), swatch("spot-busy", "Réservée"),
                swatch("spot-off", "Hors service"), swatch("spot-selected", "Votre choix"));
        datePicker.valueProperty().addListener((o, a, b) -> reloadSpots());
        timeBox.valueProperty().addListener((o, a, b) -> reloadSpots());
        durationSpinner.valueProperty().addListener((o, a, b) -> reloadSpots());
        levelFilter.valueProperty().addListener((o, a, b) -> renderSpots());
        typeFilter.valueProperty().addListener((o, a, b) -> renderSpots());
    }

    @Override
    public void onShow(Object parameter) {
        SearchContext ctx = (SearchContext) parameter;
        parkingId = ctx.parkingId();
        LocalDateTime start = ctx.start() == null || ctx.start().isBefore(LocalDateTime.now().minusMinutes(10))
                ? TimeSlots.nextSlot() : ctx.start();
        loading = true;
        datePicker.setValue(start.toLocalDate());
        timeBox.setValue(TimeSlots.format(start));
        durationSpinner.getValueFactory().setValue(ctx.durationHours() <= 0 ? 2 : ctx.durationHours());
        typeFilter.getItems().setAll("Tous les types", "STANDARD", "COMPACT", "ELECTRIQUE", "PMR");
        typeFilter.setValue(ctx.spotType() == null ? "Tous les types" : ctx.spotType());
        loading = false;
        Async.run(() -> ParkingApi.get(parkingId), this::showParking, ex -> Toast.error(ApiException.userMessage(ex)));
        Async.run(() -> ParkingApi.tariff(parkingId), this::showTariff, ex -> {
        });
        reloadSpots();
    }

    private LocalDateTime start() {
        return TimeSlots.combine(datePicker.getValue(), timeBox.getValue());
    }

    // ------------------------------------------------------------------ Affichage

    private void showParking(Parking p) {
        parking = p;
        Button back = new Button("Retour aux résultats", Icons.of(MaterialDesignA.ARROW_LEFT, 16));
        back.getStyleClass().add("btn-link");
        back.setOnAction(e -> Navigator.navigate(View.SEARCH));
        Label name = new Label(p.name());
        name.getStyleClass().add("h1");
        Label address = new Label(p.address() + ", " + p.city(), Icons.of(MaterialDesignM.MAP_MARKER_OUTLINE, 16));
        address.getStyleClass().add("muted");
        HBox chips = new HBox(8, Badge.of(p.zone(), "info"), Badge.of(p.openingHours(), "muted"));
        if (p.covered()) chips.getChildren().add(Badge.of("Couvert", "primary"));
        if (p.evCharging()) chips.getChildren().add(Badge.of("Bornes électriques", "success"));
        Label desc = new Label(p.description());
        desc.setWrapText(true);
        desc.getStyleClass().add("muted");
        VBox left = new VBox(6, back, name, address, chips, desc);
        HBox.setHgrow(left, Priority.ALWAYS);

        Label free = new Label(p.availableSpotsNow() + " / " + p.spotsInService());
        free.getStyleClass().add("price-big");
        Label freeCaption = new Label("places libres maintenant · occupation " + Formats.percent(p.occupancyRate()));
        freeCaption.getStyleClass().add("muted-small");
        VBox right = new VBox(2, free, freeCaption);
        right.setAlignment(Pos.CENTER_RIGHT);
        HBox row = new HBox(20, left, right);
        row.setAlignment(Pos.CENTER_LEFT);
        headerCard.getChildren().setAll(row);
    }

    private void showTariff(Tariff t) {
        Label title = new Label("Tarifs", Icons.of(MaterialDesignC.CASH_MULTIPLE, 18));
        title.getStyleClass().add("card-title");
        HBox rates = new HBox(24, rate(Formats.money(t.hourlyRate()), "par heure"), rate(Formats.money(t.dailyRate()), "plafond / 24 h"));
        VBox multipliers = new VBox(6);
        Map<String, String> labels = Map.of("STANDARD", "Standard", "COMPACT", "Compacte", "ELECTRIQUE", "Électrique", "PMR", "PMR");
        t.spotTypeMultipliers().forEach((type, m) -> {
            Label l = new Label(labels.getOrDefault(type, type));
            l.setMinWidth(Region.USE_PREF_SIZE);
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label v = new Label("× " + m);
            v.getStyleClass().add("strong-small");
            multipliers.getChildren().add(new HBox(l, sp, v));
        });
        Label hint = new Label("Prix = heures × tarif horaire (plafonné par jour) × coefficient du type de place.");
        hint.setWrapText(true);
        hint.getStyleClass().add("muted-small");
        tariffCard.getChildren().setAll(title, rates, multipliers, hint);
    }

    private static VBox rate(String value, String caption) {
        Label v = new Label(value);
        v.getStyleClass().add("price");
        Label c = new Label(caption);
        c.getStyleClass().add("muted-small");
        return new VBox(0, v, c);
    }

    private void reloadSpots() {
        if (loading || datePicker.getValue() == null || timeBox.getValue() == null) return;
        LocalDateTime start = start();
        int duration = durationSpinner.getValue();
        periodLabel.setText("Disponibilités du " + Formats.dateTime(start) + " au " + Formats.dateTime(start.plusHours(duration)));
        clearPrice();
        Async.run(() -> ParkingApi.spotsWithAvailability(parkingId, start, duration), list -> {
            spots = list;
            TreeSet<Integer> levels = new TreeSet<>();
            list.forEach(s -> levels.add(s.level()));
            String current = levelFilter.getValue();
            levelFilter.getItems().setAll("Tous les niveaux");
            levels.forEach(l -> levelFilter.getItems().add(levelName(l)));
            levelFilter.setValue(current != null && levelFilter.getItems().contains(current) ? current : "Tous les niveaux");
            if (selected != null) {
                selected = list.stream().filter(s -> s.id().equals(selected.id()) && Boolean.TRUE.equals(s.available()))
                        .findFirst().orElse(null);
            }
            renderSpots();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void renderSpots() {
        spotGrid.getChildren().clear();
        String level = levelFilter.getValue();
        String type = typeFilter.getValue();
        for (Spot s : spots) {
            if (level != null && !level.startsWith("Tous") && !levelName(s.level()).equals(level)) continue;
            if (type != null && !type.startsWith("Tous") && !type.equals(s.type())) continue;
            spotGrid.getChildren().add(tile(s));
        }
        updateSelection();
    }

    private VBox tile(Spot s) {
        Label code = new Label(s.code());
        code.getStyleClass().add("spot-code");
        javafx.scene.Node icon = switch (s.type()) {
            case "ELECTRIQUE" -> Icons.of(MaterialDesignE.EV_STATION, 16);
            case "PMR" -> Icons.of(MaterialDesignW.WHEELCHAIR_ACCESSIBILITY, 16);
            case "COMPACT" -> Icons.of(MaterialDesignC.CAR_HATCHBACK, 16);
            default -> Icons.of(MaterialDesignC.CAR_SIDE, 16);
        };
        Label type = new Label(s.typeLabel().split(" ")[0]);
        type.getStyleClass().add("spot-type");
        VBox tile = new VBox(2, icon, code, type);
        tile.setAlignment(Pos.CENTER);
        tile.getStyleClass().add("spot-tile");
        boolean off = "HORS_SERVICE".equals(s.status());
        boolean free = !off && Boolean.TRUE.equals(s.available());
        boolean isSelected = selected != null && selected.id().equals(s.id());
        tile.getStyleClass().add(isSelected ? "spot-selected" : off ? "spot-off" : free ? "spot-free" : "spot-busy");
        javafx.scene.control.Tooltip.install(tile, new javafx.scene.control.Tooltip(s.code() + " · " + s.typeLabel()
                + " · niveau " + s.level() + (off ? " · hors service" : free ? " · libre" : " · déjà réservée")));
        if (free) {
            tile.setOnMouseClicked(e -> {
                selected = s;
                clearPrice();
                renderSpots();
            });
        }
        return tile;
    }

    private void updateSelection() {
        boolean has = selected != null;
        reserveButton.setDisable(!has);
        selectedLabel.getStyleClass().removeAll("badge-muted", "badge-primary");
        selectedLabel.getStyleClass().add(has ? "badge-primary" : "badge-muted");
        selectedLabel.setText(has ? "Place " + selected.code() + " · " + selected.typeLabel() + " · niveau " + selected.level()
                : "Sélectionnez une place libre sur le plan");
    }

    // ------------------------------------------------------------------ SOAP : prix

    private void calculatePrice() {
        String type = selected != null ? selected.type() : "STANDARD";
        int duration = durationSpinner.getValue();
        priceButton.setDisable(true);
        Async.run(() -> SoapReservationClient.calculatePrice(parkingId, duration, type), q -> {
            priceButton.setDisable(false);
            showPrice(q);
        }, ex -> {
            priceButton.setDisable(false);
            Toast.error("SOAP calculatePrice : " + ApiException.userMessage(ex));
        });
    }

    private void showPrice(PriceQuote q) {
        Label caption = new Label("Prix calculé par le service SOAP calculatePrice");
        caption.getStyleClass().add("muted-small");
        Label total = new Label(Formats.money(q.totalPrice()));
        total.getStyleClass().add("price-big");
        Label detail = new Label(q.explanation());
        detail.setWrapText(true);
        detail.getStyleClass().add("muted-small");
        priceBox.getChildren().setAll(caption, total, detail);
        priceBox.setVisible(true);
        priceBox.setManaged(true);
    }

    private void clearPrice() {
        priceBox.setVisible(false);
        priceBox.setManaged(false);
    }

    // ------------------------------------------------------------------ Réservation

    private void reserve() {
        if (selected == null) return;
        Spot spot = selected;
        LocalDateTime start = start();
        int duration = durationSpinner.getValue();
        String plate = plateField.getText().trim();
        reserveButton.setDisable(true);
        // 1) Validation métier par le service SOAP (aucun enregistrement)
        Async.run(() -> SoapReservationClient.validateReservation(Session.user().id(), spot.id(), start, duration, plate), v -> {
            reserveButton.setDisable(false);
            if (!v.valid()) {
                Toast.error("Réservation impossible :\n• " + String.join("\n• ", v.errors()));
                reloadSpots();
                return;
            }
            confirmAndCreate(spot, start, duration, plate, v);
        }, ex -> {
            reserveButton.setDisable(false);
            Toast.error(ApiException.userMessage(ex));
        });
    }

    private void confirmAndCreate(Spot spot, LocalDateTime start, int duration, String plate, ValidationOutcome v) {
        String summary = (parking == null ? "" : parking.name() + "\n") + "Place " + spot.code() + " (" + spot.typeLabel() + ")\n"
                + Formats.dateTime(start) + " → " + Formats.time(v.endTime()) + " (" + duration + " h)\n"
                + (plate.isBlank() ? "" : "Véhicule " + plate.toUpperCase() + "\n")
                + "Montant : " + Formats.money(v.estimatedPrice());
        if (!Dialogs.confirm("Confirmer la réservation", summary, "Confirmer et payer sur place", false)) return;
        reserveButton.setDisable(true);
        // 2) Création par l'API REST (transaction + contrôle des conflits côté serveur)
        // 3) Ticket par le service SOAP generateTicket
        Async.run(() -> {
            Reservation r = ReservationApi.create(spot.id(), start, duration, plate.isBlank() ? null : plate);
            return SoapReservationClient.generateTicket(r.id());
        }, (Ticket t) -> {
            Toast.success("Réservation " + t.reservationReference() + " confirmée !");
            Navigator.navigate(View.TICKET, t);
        }, ex -> {
            reserveButton.setDisable(false);
            Toast.error(ApiException.userMessage(ex));
            reloadSpots();
        });
    }

    // ------------------------------------------------------------------ utilitaires

    private static String levelName(int level) {
        return level == 0 ? "Rez-de-chaussée" : level < 0 ? "Sous-sol " + (-level) : "Niveau " + level;
    }

    private static HBox swatch(String style, String text) {
        Region r = new Region();
        r.getStyleClass().addAll("legend-swatch", style);
        Label l = new Label(text);
        l.getStyleClass().add("muted-small");
        HBox h = new HBox(6, r, l);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }
}
