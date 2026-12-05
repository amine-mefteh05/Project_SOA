package com.parksmart.ui.controller.driver;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.EmptyState;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.ParkingAvailability;
import com.parksmart.ui.model.Reservation;
import com.parksmart.ui.model.SearchContext;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.ParkingApi;
import com.parksmart.ui.service.ReservationApi;
import com.parksmart.ui.service.Session;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Tableau de bord du conducteur. */
public class DriverDashboardController {

    @FXML private VBox root;

    private final StatCard active = new StatCard("En cours", "—", "stationnement(s) actif(s)", MaterialDesignC.CAR, "primary");
    private final StatCard upcoming = new StatCard("À venir", "—", "réservation(s) confirmée(s)", MaterialDesignC.CALENDAR_CLOCK, "cyan");
    private final StatCard spent = new StatCard("Total dépensé", "—", "hors réservations annulées", MaterialDesignC.CASH_MULTIPLE, "success");
    private final StatCard parkings = new StatCard("Parkings disponibles", "—", "avec des places libres maintenant", MaterialDesignP.PARKING, "violet");
    private final VBox nextBox = new VBox(12);
    private final VBox recoBox = new VBox(10);
    private final VBox recentBox = new VBox(0);

    @FXML
    private void initialize() {
        String firstName = Session.user().fullName().split(" ")[0];
        Label title = new Label("Bonjour " + firstName + ", où stationnez-vous aujourd'hui ?");
        title.getStyleClass().add("hero-title");
        Label text = new Label("Recherchez une place libre, réservez-la en quelques clics et recevez votre ticket QR Code.");
        text.getStyleClass().add("hero-text");
        Button search = new Button("Rechercher un parking", Icons.of(MaterialDesignM.MAGNIFY, 18));
        search.getStyleClass().add("btn-white");
        search.setOnAction(e -> Navigator.navigate(View.SEARCH));
        Button ask = new Button("Demander à l'assistant", Icons.of(MaterialDesignR.ROBOT_OUTLINE, 18));
        ask.getStyleClass().add("btn-light");
        ask.setOnAction(e -> Navigator.navigate(View.ASSISTANT));
        VBox heroText = new VBox(8, title, text, new HBox(10, search, ask));
        HBox.setHgrow(heroText, Priority.ALWAYS);
        StackPane heroIcon = new StackPane(Icons.of(MaterialDesignC.CAR_SPORTS, 84));
        heroIcon.setOpacity(0.35);
        HBox hero = new HBox(20, heroText, heroIcon);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("hero");

        HBox stats = new HBox(16, active, upcoming, spent, parkings);

        VBox nextCard = card("Prochaine réservation", MaterialDesignT.TICKET_CONFIRMATION_OUTLINE, nextBox);
        VBox recoCard = card("Parkings recommandés maintenant", MaterialDesignP.PARKING, recoBox);
        HBox.setHgrow(nextCard, Priority.ALWAYS);
        HBox.setHgrow(recoCard, Priority.ALWAYS);
        nextCard.setPrefWidth(480);
        recoCard.setPrefWidth(480);
        HBox middle = new HBox(16, nextCard, recoCard);

        VBox recentCard = card("Activité récente", MaterialDesignC.CLOCK_OUTLINE, recentBox);
        root.getChildren().addAll(hero, stats, middle, recentCard);
        load();
    }

    private void load() {
        Async.run(ReservationApi::mine, this::showReservations, ex -> Toast.error(ApiException.userMessage(ex)));
        Async.run(() -> ParkingApi.search(null, null, null, LocalDateTime.now(), 2, null, null),
                this::showRecommendations, ex -> recoBox.getChildren().setAll(new Label(ApiException.userMessage(ex))));
    }

    private void showReservations(List<Reservation> list) {
        LocalDateTime now = LocalDateTime.now();
        long running = list.stream().filter(r -> "CONFIRMEE".equals(r.status()) && !r.startTime().isAfter(now)
                && r.endTime().isAfter(now)).count();
        List<Reservation> future = list.stream().filter(r -> "CONFIRMEE".equals(r.status()) && r.startTime().isAfter(now))
                .sorted(Comparator.comparing(Reservation::startTime)).toList();
        BigDecimal total = list.stream().filter(r -> !"ANNULEE".equals(r.status())).map(Reservation::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        active.setValue(String.valueOf(running));
        upcoming.setValue(String.valueOf(future.size()));
        spent.setValue(Formats.money(total));
        spent.setCaption(list.size() + " réservation(s) au total");

        Reservation next = list.stream().filter(r -> "CONFIRMEE".equals(r.status()) && r.endTime().isAfter(now))
                .min(Comparator.comparing(Reservation::startTime)).orElse(null);
        if (next == null) {
            nextBox.getChildren().setAll(new EmptyState(MaterialDesignC.CALENDAR_BLANK_OUTLINE, "Aucune réservation à venir",
                    "Lancez une recherche pour réserver votre prochaine place."));
        } else {
            boolean running1 = !next.startTime().isAfter(now);
            Label name = new Label(next.parkingName());
            name.getStyleClass().add("h3");
            Label when = new Label(Formats.dateTime(next.startTime()) + "  →  " + Formats.time(next.endTime()),
                    Icons.of(MaterialDesignC.CLOCK_OUTLINE, 15));
            when.getStyleClass().add("muted");
            Label place = new Label("Place " + next.spotCode() + " · " + next.durationHours() + " h · " + Formats.money(next.price()),
                    Icons.of(MaterialDesignC.CAR, 15));
            place.getStyleClass().add("muted");
            Button ticket = new Button("Afficher le ticket", Icons.of(MaterialDesignT.TICKET_CONFIRMATION_OUTLINE, 17));
            ticket.getStyleClass().add("btn-primary");
            ticket.setOnAction(e -> Async.run(() -> ReservationApi.ticket(next.id()),
                    t -> Navigator.navigate(View.TICKET, t), ex -> Toast.error(ApiException.userMessage(ex))));
            HBox head = new HBox(10, Badge.of(running1 ? "En cours" : "Confirmée", running1 ? "primary" : "success"),
                    Badge.of(next.reference(), "muted"));
            nextBox.getChildren().setAll(head, name, when, place, ticket);
        }

        recentBox.getChildren().clear();
        list.stream().limit(5).forEach(r -> {
            Label ref = new Label(r.reference());
            ref.getStyleClass().add("strong-small");
            ref.setMinWidth(90);
            Label p = new Label(r.parkingName() + " · place " + r.spotCode());
            Label d = new Label(Formats.shortDateTime(r.startTime()));
            d.getStyleClass().add("muted");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label price = new Label(Formats.money(r.price()));
            price.getStyleClass().add("strong-small");
            HBox row = new HBox(14, ref, p, sp, d, price, Badge.status(r.status()));
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 11 4 11 4; -fx-border-color: transparent transparent #F1F5F9 transparent;");
            recentBox.getChildren().add(row);
        });
        if (list.isEmpty()) recentBox.getChildren().add(new EmptyState(MaterialDesignC.CLOCK_OUTLINE,
                "Pas encore d'activité", "Vos réservations apparaîtront ici."));
    }

    private void showRecommendations(List<ParkingAvailability> list) {
        parkings.setValue(String.valueOf(list.size()));
        recoBox.getChildren().clear();
        list.stream().limit(4).forEach(a -> {
            Label name = new Label(a.parking().name());
            name.getStyleClass().add("strong-small");
            Label info = new Label(a.parking().zone() + " · " + a.freeSpots() + " place(s) libre(s)");
            info.getStyleClass().add("muted-small");
            VBox texts = new VBox(2, name, info);
            HBox.setHgrow(texts, Priority.ALWAYS);
            Label price = new Label(Formats.money(a.parking().hourlyRate()) + "/h");
            price.getStyleClass().add("strong-small");
            Button go = new Button(null, Icons.of(MaterialDesignA.ARROW_RIGHT, 16));
            go.getStyleClass().addAll("btn-icon", "primary");
            go.setOnAction(e -> Navigator.navigate(View.PARKING_DETAILS,
                    new SearchContext(a.parking().id(), null, 2, null)));
            HBox row = new HBox(12, texts, price, go);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("reco-card");
            recoBox.getChildren().add(row);
        });
    }

    static VBox card(String title, org.kordamp.ikonli.Ikon icon, javafx.scene.Node body) {
        Label t = new Label(title, Icons.of(icon, 18));
        t.getStyleClass().add("card-title");
        t.setGraphicTextGap(10);
        VBox card = new VBox(14, t, body);
        card.getStyleClass().add("card");
        return card;
    }

    static GridPane kv(String[][] rows) {
        GridPane g = new GridPane();
        g.setHgap(18);
        g.setVgap(8);
        for (int i = 0; i < rows.length; i++) {
            Label k = new Label(rows[i][0]);
            k.getStyleClass().add("kv-key");
            Label v = new Label(rows[i][1]);
            v.getStyleClass().add("kv-value");
            v.setWrapText(true);
            g.add(k, 0, i);
            g.add(v, 1, i);
        }
        return g;
    }
}
