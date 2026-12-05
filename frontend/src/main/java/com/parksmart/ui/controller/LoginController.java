package com.parksmart.ui.controller;

import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.LoginResult;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.service.AuthApi;
import com.parksmart.ui.service.Session;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.UiConfig;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignQ;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;
import org.kordamp.ikonli.materialdesign2.MaterialDesignS;

import java.util.function.Supplier;

/** Écran de connexion et d'inscription (appels REST /auth/login et /auth/register). */
public class LoginController {

    @FXML private HBox brandHeader;
    @FXML private VBox featureList;
    @FXML private Label teamLabel;
    @FXML private Label formTitle;
    @FXML private Label formSubtitle;
    @FXML private ToggleButton loginTab;
    @FXML private ToggleButton registerTab;
    @FXML private VBox loginForm;
    @FXML private VBox registerForm;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Button demoDriverButton;
    @FXML private Button demoAdminButton;
    @FXML private TextField regNameField;
    @FXML private TextField regEmailField;
    @FXML private TextField regPhoneField;
    @FXML private PasswordField regPasswordField;
    @FXML private Button registerButton;
    @FXML private Label errorLabel;
    @FXML private HBox statusBox;

    @FXML
    private void initialize() {
        StackPane logo = new StackPane(Icons.of(MaterialDesignP.PARKING, 30));
        logo.getStyleClass().addAll("logo", "logo-large");
        Label name = new Label("ParkSmart AI");
        name.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");
        Label sub = new Label("Smart Parking Management System");
        sub.setStyle("-fx-text-fill: rgba(255,255,255,0.8); -fx-font-size: 12px;");
        brandHeader.getChildren().addAll(logo, new VBox(2, name, sub));

        featureList.getChildren().addAll(
                feature(MaterialDesignP.PARKING, "Disponibilités en temps réel", "Places libres calculées à partir des réservations confirmées."),
                feature(MaterialDesignR.ROBOT_OUTLINE, "Assistant intelligent Gemini", "« Un parking au centre-ville pour 3 h, pas cher » : il s'occupe du reste."),
                feature(MaterialDesignQ.QRCODE, "Ticket avec QR Code", "Un QR Code sécurisé, sans donnée personnelle, généré à la réservation."),
                feature(MaterialDesignS.SHIELD_CHECK_OUTLINE, "Architecture SOA", "Services REST + SOAP, persistance JPA / MySQL, échanges XML."));
        teamLabel.setText("Faculté des Sciences de Sfax · LSI3 · Architecture SOA et services web · 2026–2027\n"
                + "Amri Mohamed Amine · Amine Mefteh · Chedi Dammak");

        ToggleGroup tabs = new ToggleGroup();
        loginTab.setToggleGroup(tabs);
        registerTab.setToggleGroup(tabs);
        tabs.selectedToggleProperty().addListener((obs, o, n) -> {
            if (n == null) {
                o.setSelected(true);
                return;
            }
            boolean login = n == loginTab;
            show(loginForm, login);
            show(registerForm, !login);
            formTitle.setText(login ? "Bon retour parmi nous" : "Créer un compte");
            formSubtitle.setText(login ? "Connectez-vous pour gérer vos stationnements."
                    : "Inscription gratuite en tant que conducteur.");
            hideError();
        });

        loginButton.setOnAction(e -> submit(loginButton, () -> AuthApi.login(emailField.getText().trim(), passwordField.getText())));
        registerButton.setOnAction(e -> submit(registerButton, () -> AuthApi.register(regNameField.getText().trim(),
                regEmailField.getText().trim(), regPhoneField.getText().trim(), regPasswordField.getText())));
        demoDriverButton.setOnAction(e -> fill("conducteur@parksmart.tn", "Driver@2026"));
        demoAdminButton.setOnAction(e -> fill("admin@parksmart.tn", "Admin@2026"));
        checkServer();
    }

    private void fill(String email, String password) {
        loginTab.setSelected(true);
        emailField.setText(email);
        passwordField.setText(password);
    }

    private void submit(Button button, Supplier<LoginResult> call) {
        hideError();
        button.setDisable(true);
        String original = button.getText();
        button.setText("Veuillez patienter…");
        Async.run(call::get, result -> {
            Session.open(result);
            Navigator.showMain();
            Toast.success("Bienvenue, " + result.user().fullName() + " !");
        }, ex -> {
            button.setDisable(false);
            button.setText(original);
            errorLabel.setText(ApiException.userMessage(ex));
            show(errorLabel, true);
        });
    }

    private void checkServer() {
        Region dot = new Region();
        dot.getStyleClass().add("dot");
        Label text = new Label("Connexion au serveur " + UiConfig.restBaseUrl() + "…");
        text.getStyleClass().add("muted-small");
        statusBox.getChildren().setAll(dot, text);
        Async.run(AuthApi::health, h -> {
            dot.getStyleClass().add("dot-up");
            text.setText("Serveur connecté · base " + h.get("database") + " · assistant " + h.get("assistant"));
        }, ex -> {
            dot.getStyleClass().add("dot-down");
            text.setText("Serveur injoignable : démarrez le backend (" + UiConfig.restBaseUrl() + ")");
        });
    }

    private HBox feature(Ikon icon, String title, String text) {
        StackPane bubble = new StackPane(Icons.of(icon, 20));
        bubble.getStyleClass().add("feature-icon");
        Label t = new Label(title);
        t.getStyleClass().add("feature-title");
        Label d = new Label(text);
        d.getStyleClass().add("feature-text");
        d.setWrapText(true);
        HBox row = new HBox(14, bubble, new VBox(2, t, d));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void hideError() {
        show(errorLabel, false);
    }

    private static void show(javafx.scene.Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }
}
