package com.parksmart.ui.controller;

import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.UserInfo;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.service.AssistantApi;
import com.parksmart.ui.service.AuthApi;
import com.parksmart.ui.service.Session;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import com.parksmart.ui.util.UiConfig;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.kordamp.ikonli.materialdesign2.MaterialDesignL;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/** Squelette de l'application : barre latérale, en-tête et zone de contenu. */
public class MainLayoutController {

    @FXML private HBox logoBox;
    @FXML private Label sectionLabel;
    @FXML private VBox navBox;
    @FXML private VBox servicesCard;
    @FXML private Button logoutButton;
    @FXML private Label pageTitle;
    @FXML private Label pageSubtitle;
    @FXML private Label dateLabel;
    @FXML private HBox userBox;
    @FXML private StackPane contentArea;

    private final Map<View, Button> navButtons = new EnumMap<>(View.class);

    @FXML
    private void initialize() {
        StackPane logo = new StackPane(Icons.of(MaterialDesignP.PARKING, 22));
        logo.getStyleClass().add("logo");
        Label name = new Label("ParkSmart");
        name.getStyleClass().add("logo-text");
        Label ai = new Label("AI · SMART PARKING");
        ai.getStyleClass().add("logo-sub");
        logoBox.getChildren().addAll(logo, new VBox(0, name, ai));

        boolean admin = Session.isAdmin();
        sectionLabel.setText(admin ? "ADMINISTRATION" : "ESPACE CONDUCTEUR");
        for (View v : View.values()) {
            if (!v.inMenu() || v.isAdmin() != admin) continue;
            Button b = new Button(v.title(), Icons.of(v.icon(), 19));
            b.getStyleClass().add("nav-button");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> Navigator.navigate(v));
            navButtons.put(v, b);
            navBox.getChildren().add(b);
        }
        if (!admin) navButtons.get(View.ASSISTANT).setText("Assistant IA");

        logoutButton.setGraphic(Icons.of(MaterialDesignL.LOGOUT, 19));
        logoutButton.setOnAction(e -> {
            Async.run(() -> {
                AuthApi.logout();
                return null;
            }, r -> {
            }, ex -> {
            });
            Session.close();
            Navigator.showLogin();
            Toast.info("Vous êtes déconnecté.");
        });

        UserInfo u = Session.user();
        Label initials = new Label(Formats.initials(u.fullName()));
        initials.getStyleClass().add("avatar-text");
        StackPane avatar = new StackPane(initials);
        avatar.getStyleClass().add("avatar");
        Label userName = new Label(u.fullName());
        userName.getStyleClass().add("user-name");
        Label role = new Label(admin ? "Administrateur" : "Conducteur");
        role.getStyleClass().add("muted-small");
        userBox.getChildren().addAll(avatar, new VBox(0, userName, role));
        dateLabel.setText(Formats.day(LocalDateTime.now()));

        buildServicesCard();
    }

    /** Affiche une vue dans la zone de contenu avec un léger fondu. */
    public void setContent(View view, Parent node) {
        pageTitle.setText(view.title());
        pageSubtitle.setText(view.subtitle());
        navButtons.forEach((v, b) -> b.getStyleClass().remove("active"));
        View highlighted = switch (view) {
            case PARKING_DETAILS -> View.SEARCH;
            case TICKET -> View.HISTORY;
            default -> view;
        };
        Button active = navButtons.get(highlighted);
        if (active != null) active.getStyleClass().add("active");
        contentArea.getChildren().setAll(node);
        node.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(220), node);
        ft.setToValue(1);
        ft.play();
    }

    /** État des services consommés (REST, SOAP, IA) : utile pendant la démonstration. */
    private void buildServicesCard() {
        Label title = new Label("SERVICES");
        title.getStyleClass().add("muted-small");
        title.setStyle("-fx-font-weight: bold;");
        HBox rest = serviceRow("API REST (Jersey)");
        HBox soap = serviceRow("Service SOAP (JAX-WS)");
        HBox ai = serviceRow("Assistant IA");
        servicesCard.getChildren().setAll(title, rest, soap, ai);

        Async.run(AuthApi::health, h -> setState(rest, true, null), ex -> setState(rest, false, null));
        Async.run(() -> {
            HttpClient c = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
            return c.send(HttpRequest.newBuilder(URI.create(UiConfig.soapUrl() + "?wsdl")).GET().build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode();
        }, code -> setState(soap, code == 200, null), ex -> setState(soap, false, null));
        Async.run(AssistantApi::status, s -> {
            boolean gemini = Boolean.TRUE.equals(s.get("geminiConfigured"));
            setState(ai, true, gemini ? "Gemini" : "Mode secours");
            if (!gemini) ((Region) ai.getChildren().get(0)).getStyleClass().add("dot-warn");
        }, ex -> setState(ai, false, null));
    }

    private HBox serviceRow(String name) {
        Region dot = new Region();
        dot.getStyleClass().add("dot");
        Label l = new Label(name);
        l.getStyleClass().add("muted-small");
        HBox row = new HBox(8, dot, l);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void setState(HBox row, boolean up, String suffix) {
        Region dot = (Region) row.getChildren().get(0);
        dot.getStyleClass().add(up ? "dot-up" : "dot-down");
        if (suffix != null) {
            Label l = (Label) row.getChildren().get(1);
            l.setText(l.getText() + " · " + suffix);
        }
    }
}
