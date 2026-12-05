package com.parksmart.ui.controller.driver;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.model.AssistantReply;
import com.parksmart.ui.model.SearchContext;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.AssistantApi;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;
import org.kordamp.ikonli.materialdesign2.MaterialDesignS;

import java.util.ArrayList;
import java.util.List;

/**
 * Assistant intelligent : le texte est envoyé au backend (REST POST /assistant/ask).
 * Les parkings et prix affichés proviennent de la base de données ; Gemini ne fait que comprendre
 * la demande et rédiger l'explication.
 */
public class AssistantController {

    private static final List<String> EXAMPLES = List.of(
            "Je cherche un parking près du centre-ville pour trois heures avec un budget limité.",
            "Demain à 14h, une place électrique pour 2 heures",
            "Parking couvert à Sfax El Jadida pour 4h, max 10 DT",
            "Une place près de la fac toute la journée");

    @FXML private HBox headerBox;
    @FXML private ScrollPane scroll;
    @FXML private VBox messages;
    @FXML private FlowPane suggestions;
    @FXML private TextField input;
    @FXML private Button sendButton;

    private final Label modeBadge = Badge.of("Connexion…", "muted");

    @FXML
    private void initialize() {
        StackPane avatar = new StackPane(Icons.of(MaterialDesignR.ROBOT_OUTLINE, 20));
        avatar.getStyleClass().add("bot-avatar");
        Label title = new Label("ParkSmart Assistant");
        title.getStyleClass().add("card-title");
        Label sub = new Label("Comprend votre demande, interroge les disponibilités RÉELLES et vous recommande les meilleurs parkings.");
        sub.getStyleClass().add("muted-small");
        VBox texts = new VBox(2, title, sub);
        HBox.setHgrow(texts, Priority.ALWAYS);
        headerBox.getChildren().addAll(avatar, texts, modeBadge);

        sendButton.setGraphic(Icons.of(MaterialDesignS.SEND, 16));
        sendButton.setOnAction(e -> send(input.getText()));
        for (String ex : EXAMPLES) {
            Label chip = new Label(ex);
            chip.getStyleClass().addAll("chip", "chip-action");
            chip.setOnMouseClicked(e -> send(ex));
            suggestions.getChildren().add(chip);
        }
        messages.heightProperty().addListener((o, a, b) -> scroll.setVvalue(1.0));

        botMessage(new Label("Bonjour ! Décrivez votre besoin : lieu, durée, budget, type de place… "
                + "Je vous propose uniquement des parkings ayant réellement des places libres."));
        Async.run(AssistantApi::status, s -> {
            boolean gemini = Boolean.TRUE.equals(s.get("geminiConfigured"));
            modeBadge.setText(gemini ? "Gemini actif · " + s.get("model") : "Mode secours (règles)");
            modeBadge.getStyleClass().removeAll("badge-muted");
            modeBadge.getStyleClass().add(gemini ? "badge-success" : "badge-warning");
        }, ex -> modeBadge.setText("Hors ligne"));
    }

    private void send(String text) {
        if (text == null || text.isBlank()) return;
        String message = text.trim();
        input.clear();
        userMessage(message);
        Label thinking = new Label("L'assistant analyse votre demande…");
        thinking.getStyleClass().add("muted");
        HBox pending = botMessage(thinking);
        sendButton.setDisable(true);
        Async.run(() -> AssistantApi.ask(message), reply -> {
            messages.getChildren().remove(pending);
            sendButton.setDisable(false);
            showReply(reply);
        }, ex -> {
            messages.getChildren().remove(pending);
            sendButton.setDisable(false);
            Label err = new Label(ApiException.userMessage(ex));
            err.getStyleClass().add("form-error");
            botMessage(err);
        });
    }

    private void userMessage(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.getStyleClass().add("bubble-user");
        l.setMaxWidth(560);
        HBox row = new HBox(l);
        row.setAlignment(Pos.CENTER_RIGHT);
        messages.getChildren().add(row);
    }

    private HBox botMessage(Node... content) {
        StackPane avatar = new StackPane(Icons.of(MaterialDesignR.ROBOT_OUTLINE, 17));
        avatar.getStyleClass().add("bot-avatar");
        VBox bubble = new VBox(10, content);
        bubble.getStyleClass().add("bubble-bot");
        bubble.setMaxWidth(760);
        bubble.setPrefWidth(720);
        for (Node n : content) if (n instanceof Label l) l.setWrapText(true);
        HBox row = new HBox(10, avatar, bubble);
        row.setAlignment(Pos.TOP_LEFT);
        messages.getChildren().add(row);
        Platform.runLater(() -> scroll.setVvalue(1.0));
        return row;
    }

    private void showReply(AssistantReply r) {
        List<Node> parts = new ArrayList<>();
        HBox meta = new HBox(6, Badge.of("GEMINI".equals(r.mode()) ? "Analyse Gemini" : "Analyse par règles",
                "GEMINI".equals(r.mode()) ? "success" : "warning"));
        AssistantReply.Criteria c = r.criteria();
        if (c != null) {
            if (c.zone() != null) meta.getChildren().add(Badge.of(c.zone(), "info"));
            if (c.durationHours() != null) meta.getChildren().add(Badge.of(c.durationHours() + " h", "info"));
            if (c.maxBudget() != null) meta.getChildren().add(Badge.of("≤ " + Formats.money(c.maxBudget()), "info"));
            else if (c.preferCheapest()) meta.getChildren().add(Badge.of("petit budget", "info"));
            if (c.spotType() != null) meta.getChildren().add(Badge.of(c.spotType(), "info"));
            if (Boolean.TRUE.equals(c.covered())) meta.getChildren().add(Badge.of("couvert", "info"));
            if (c.startTime() != null) meta.getChildren().add(Badge.of(Formats.shortDateTime(c.startTime()), "info"));
        }
        parts.add(meta);
        Label answer = new Label(r.answer());
        answer.setWrapText(true);
        parts.add(answer);
        int rank = 1;
        for (AssistantReply.Recommendation reco : r.recommendations()) {
            parts.add(recoCard(rank++, reco, c));
        }
        if (r.notice() != null) {
            Label notice = new Label(r.notice(), Icons.of(MaterialDesignA.ALERT_CIRCLE_OUTLINE, 15));
            notice.setWrapText(true);
            notice.getStyleClass().add("notice");
            parts.add(notice);
        }
        Label source = new Label("Disponibilités et prix issus de la base ParkSmart (MySQL) au moment de la demande.");
        source.getStyleClass().add("muted-small");
        parts.add(source);
        botMessage(parts.toArray(Node[]::new));
    }

    private HBox recoCard(int rank, AssistantReply.Recommendation reco, AssistantReply.Criteria c) {
        Label r = new Label(String.valueOf(rank));
        r.getStyleClass().add("reco-rank");
        Label name = new Label(reco.name());
        name.getStyleClass().add("strong-small");
        Label reasons = new Label(String.join(" · ", reco.reasons()));
        reasons.setWrapText(true);
        reasons.getStyleClass().add("muted-small");
        VBox texts = new VBox(3, name, reasons);
        HBox.setHgrow(texts, Priority.ALWAYS);
        Label price = new Label(Formats.money(reco.estimatedPrice()));
        price.getStyleClass().add("price");
        price.setMinWidth(Region.USE_PREF_SIZE);
        Button go = new Button("Réserver", Icons.of(MaterialDesignA.ARROW_RIGHT, 15));
        go.getStyleClass().add("btn-primary");
        go.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        go.setMinWidth(Region.USE_PREF_SIZE);
        go.setOnAction(e -> Navigator.navigate(View.PARKING_DETAILS, new SearchContext(reco.parkingId(),
                c == null ? null : c.startTime(), reco.durationHours(), c == null ? null : c.spotType())));
        Region sp = new Region();
        sp.setMinWidth(6);
        HBox card = new HBox(12, r, texts, price, sp, go);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("reco-card");
        return card;
    }
}
