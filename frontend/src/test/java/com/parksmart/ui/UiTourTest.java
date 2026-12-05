package com.parksmart.ui;

import com.parksmart.ui.model.SearchContext;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import javax.imageio.ImageIO;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test de l'interface JavaFX de bout en bout (nécessite le backend démarré + base chargée).
 * Lance la vraie application, effectue le parcours conducteur puis administrateur, vérifie l'état de
 * chaque écran et enregistre des captures dans documentation/screenshots.
 * <pre>mvn -pl frontend test -Pui-tests</pre>
 */
@Tag("ui")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UiTourTest {

    private static Stage stage;
    private static Path shots;

    @BeforeAll
    static void startApp() throws Exception {
        shots = Path.of(System.getProperty("user.dir")).resolve("../documentation/screenshots").normalize();
        Files.createDirectories(shots);
        CompletableFuture<Void> started = new CompletableFuture<>();
        Platform.startup(() -> {
            try {
                stage = new Stage();
                new MainApp().start(stage);
                stage.setWidth(1440);
                stage.setHeight(900);
                stage.centerOnScreen();
                started.complete(null);
            } catch (Exception e) {
                started.completeExceptionally(e);
            }
        });
        started.get(30, TimeUnit.SECONDS);
    }

    @AfterAll
    static void stop() {
        Platform.runLater(() -> stage.close());
    }

    // ================================================================= Conducteur

    @Test
    @Order(1)
    void connexionConducteur() {
        waitFor("statut du serveur", () -> fx(() -> labelContaining("Serveur connecté").isPresent()), 20);
        snap("01-connexion");
        fx(() -> {
            find(Button.class, b -> "Inscription".equals(b.getText())).ifPresent(Button::fire);
            return null;
        });
        pause(400);
        snap("02-inscription");
        fx(() -> {
            find(Button.class, b -> "Connexion".equals(b.getText())).ifPresent(Button::fire);
            ((TextField) lookup("#emailField")).setText("conducteur@parksmart.tn");
            ((TextField) lookup("#passwordField")).setText("Driver@2026");
            ((Button) lookup("#loginButton")).fire();
            return null;
        });
        waitFor("tableau de bord conducteur", () -> fx(() -> pageTitle().equals("Tableau de bord")), 20);
        waitFor("données du tableau de bord", () -> fx(() -> labelContaining("Prochaine réservation").isPresent()
                && labelContaining("place(s) libre(s)").isPresent()), 20);
        pause(800);
        snap("03-conducteur-tableau-de-bord");
    }

    @Test
    @Order(2)
    void recherche() {
        go(View.SEARCH, null);
        waitFor("résultats de recherche", () -> fx(() -> labelContaining("parking(s) disponible(s)").isPresent()), 20);
        pause(800);
        snap("04-recherche-parkings");
        assertTrue(fx(() -> find(Button.class, b -> "Réserver".equals(b.getText())).isPresent()), "cartes de parkings affichées");
    }

    @Test
    @Order(3)
    void reservationCompleteAvecTicket() {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
        go(View.PARKING_DETAILS, new SearchContext(1, start, 3, null));
        waitFor("plan des places", () -> fx(() -> !all(Node.class, n -> n.getStyleClass().contains("spot-free")).isEmpty()), 20);
        waitFor("tarifs", () -> fx(() -> labelContaining("plafond / 24 h").isPresent()), 10);
        // Sélection d'une place libre
        fx(() -> {
            Node tile = all(Node.class, n -> n.getStyleClass().contains("spot-free")).get(4);
            tile.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
                    false, false, false, false, true, false, false, true, false, false, null));
            ((TextField) lookup("#plateField")).setText("215 TU 4521");
            ((Button) lookup("#priceButton")).fire();
            return null;
        });
        waitFor("prix SOAP", () -> fx(() -> labelContaining("Prix calculé par le service SOAP").isPresent()), 20);
        pause(500);
        snap("05-details-parking-prix-soap");

        // Réservation : validation SOAP -> boîte de confirmation
        Platform.runLater(() -> ((Button) lookup("#reserveButton")).fire());
        waitFor("fenêtre de confirmation", () -> fx(() -> dialog().isPresent()), 20);
        pause(500);
        snapWindow("06-confirmation-reservation", fx(() -> dialog().get().getScene()));
        fx(() -> {
            DialogPane pane = (DialogPane) dialog().get().getScene().getRoot();
            pane.lookupAll(".button").stream().filter(n -> n instanceof Button b && b.getText().startsWith("Confirmer"))
                    .map(Button.class::cast).findFirst().orElseThrow().fire();
            return null;
        });
        // REST POST /reservations puis SOAP generateTicket -> écran du ticket
        waitFor("ticket", () -> fx(() -> pageTitle().equals("Ticket de stationnement")), 25);
        pause(1200);
        snap("07-ticket-qr-code");
        assertTrue(fx(() -> labelContaining("TCK-").isPresent()), "numéro de ticket affiché");
        assertTrue(fx(() -> labelContaining("Ticket valide").isPresent()), "ticket valide");
    }

    @Test
    @Order(4)
    void historiqueEtAnnulation() {
        go(View.HISTORY, null);
        waitFor("historique", () -> fx(() -> !((TableView<?>) lookup("#table")).getItems().isEmpty()), 20);
        pause(800);
        snap("08-historique-reservations");
        // Annulation de la réservation la plus récente (confirmée, future)
        Platform.runLater(() -> {
            Button cancel = (Button) all(Node.class, n -> n instanceof Button b && b.getStyleClass().contains("danger")).get(0);
            cancel.fire();
        });
        waitFor("confirmation d'annulation", () -> fx(() -> dialog().isPresent()), 10);
        pause(400);
        snapWindow("09-confirmation-annulation", fx(() -> dialog().get().getScene()));
        fx(() -> {
            DialogPane pane = (DialogPane) dialog().get().getScene().getRoot();
            pane.lookupAll(".button").stream().filter(n -> n instanceof Button b && b.getText().startsWith("Oui"))
                    .map(Button.class::cast).findFirst().orElseThrow().fire();
            return null;
        });
        waitFor("notification d'annulation", () -> fx(() -> labelContaining("annulée.").isPresent()), 15);
        pause(600);
        snap("10-annulation-effectuee");
    }

    @Test
    @Order(5)
    void assistantIntelligent() {
        go(View.ASSISTANT, null);
        waitFor("statut assistant", () -> fx(() -> labelContaining("Gemini actif").isPresent()
                || labelContaining("Mode secours").isPresent()), 15);
        fx(() -> {
            ((TextField) lookup("#input")).setText("Je cherche un parking près du centre-ville pour trois heures avec un budget limité.");
            ((Button) lookup("#sendButton")).fire();
            return null;
        });
        waitFor("réponse de l'assistant", () -> fx(() -> labelContaining("Disponibilités et prix issus de la base").isPresent()), 60);
        pause(800);
        snap("11-assistant-intelligent");
        assertTrue(fx(() -> find(Button.class, b -> "Réserver".equals(b.getText())).isPresent()), "recommandations cliquables");
    }

    // ================================================================= Administrateur

    @Test
    @Order(6)
    void connexionAdministrateurEtEcransDeGestion() {
        fx(() -> {
            find(Button.class, b -> "Se déconnecter".equals(b.getText())).orElseThrow().fire();
            return null;
        });
        waitFor("écran de connexion", () -> fx(() -> lookup("#emailField") != null), 10);
        fx(() -> {
            ((TextField) lookup("#emailField")).setText("admin@parksmart.tn");
            ((TextField) lookup("#passwordField")).setText("Admin@2026");
            ((Button) lookup("#loginButton")).fire();
            return null;
        });
        waitFor("tableau de bord admin", () -> fx(() -> labelContaining("Indicateurs clés").isPresent()), 20);
        waitFor("statistiques chargées", () -> fx(() -> labelContaining("TND").isPresent()), 20);
        pause(1500);
        snap("12-admin-tableau-de-bord");

        screen(View.ADMIN_PARKINGS, "13-admin-parkings", () -> tableFilled());
        fx(() -> {
            find(Button.class, b -> "Nouveau parking".equals(b.getText())).orElseThrow();
            return null;
        });
        screen(View.ADMIN_SPOTS, "14-admin-places", () -> tableFilled());
        screen(View.ADMIN_RESERVATIONS, "15-admin-reservations", () -> tableFilled());
        screen(View.ADMIN_USERS, "16-admin-utilisateurs", () -> tableFilled());
        screen(View.ADMIN_TARIFFS, "17-admin-tarifs", () -> tableFilled());
        fx(() -> {
            find(Button.class, b -> "Calculer via SOAP".equals(b.getText())).orElseThrow().fire();
            return null;
        });
        waitFor("simulation SOAP", () -> fx(() -> labelContaining("Électrique").isPresent() || labelContaining("Standard ×").isPresent()), 15);
        pause(500);
        snap("17b-admin-tarifs-simulation-soap");
        screen(View.ADMIN_STATS, "18-admin-statistiques", () -> labelContaining("Performance par parking").isPresent());
    }

    @Test
    @Order(7)
    void moduleXml() {
        go(View.ADMIN_XML, null);
        pause(500);
        fx(() -> {
            find(Button.class, b -> "Valider le document invalide".equals(b.getText())).orElseThrow().fire();
            return null;
        });
        waitFor("validation XSD", () -> fx(() -> labelContaining("DOCUMENT INVALIDE").isPresent()), 15);
        pause(500);
        snap("19-admin-xml-validation-xsd");
        fx(() -> {
            find(Button.class, b -> "Réservations par statut".equals(b.getText())).orElseThrow().fire();
            return null;
        });
        waitFor("requête XPath", () -> fx(() -> labelContaining("//reservation[statut='CONFIRMEE']").isPresent()), 15);
        pause(500);
        snap("20-admin-xml-xpath");
        assertTrue(fx(() -> labelContaining("5 nœud(s)").isPresent()), "5 réservations confirmées dans reservations.xml");
    }

    // ================================================================= utilitaires

    private void screen(View view, String name, Supplier<Boolean> ready) {
        go(view, null);
        waitFor(view.title(), () -> fx(ready::get), 20);
        pause(1000);
        snap(name);
    }

    private static boolean tableFilled() {
        Node t = lookup("#table");
        return t instanceof TableView<?> tv && !tv.getItems().isEmpty();
    }

    private static void go(View view, Object param) {
        fx(() -> {
            Navigator.navigate(view, param);
            return null;
        });
        assertEquals(view.title(), fx(UiTourTest::pageTitle));
    }

    private static String pageTitle() {
        Node n = stage.getScene().lookup(".page-title");
        return n instanceof Label l ? l.getText() : "";
    }

    private static Node lookup(String selector) {
        return stage.getScene().lookup(selector);
    }

    private static Optional<Label> labelContaining(String text) {
        return find(Label.class, l -> l.getText() != null && l.getText().contains(text));
    }

    private static <T extends Node> Optional<T> find(Class<T> type, java.util.function.Predicate<T> p) {
        return all(type, p).stream().findFirst();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Node> List<T> all(Class<T> type, java.util.function.Predicate<T> p) {
        List<T> out = new ArrayList<>();
        collect(stage.getScene().getRoot(), type, p, out);
        return out;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Node> void collect(Node n, Class<T> type, java.util.function.Predicate<T> p, List<T> out) {
        if (type.isInstance(n) && p.test((T) n) && n.isVisible()) out.add((T) n);
        if (n instanceof javafx.scene.control.ScrollPane sp && sp.getContent() != null) collect(sp.getContent(), type, p, out);
        if (n instanceof Parent parent) for (Node c : parent.getChildrenUnmodifiable()) collect(c, type, p, out);
    }

    private static Optional<Stage> dialog() {
        return Window.getWindows().stream().filter(w -> w != stage && w.isShowing() && w instanceof Stage
                && w.getScene() != null && w.getScene().getRoot() instanceof DialogPane).map(Stage.class::cast).findFirst();
    }

    private static <T> T fx(Supplier<T> action) {
        if (Platform.isFxApplicationThread()) return action.get();
        CompletableFuture<T> f = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                f.complete(action.get());
            } catch (Throwable t) {
                f.completeExceptionally(t);
            }
        });
        try {
            return f.get(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new AssertionError("Action JavaFX en échec : " + e.getMessage(), e);
        }
    }

    private static void waitFor(String what, BooleanSupplier condition, int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            try {
                if (condition.getAsBoolean()) return;
            } catch (RuntimeException | AssertionError ignored) {
                // l'écran est en cours de construction
            }
            pause(200);
        }
        snap("ECHEC-" + what.replaceAll("[^a-zA-Z0-9]+", "-"));
        assertFalse(true, "Délai dépassé en attendant : " + what);
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void snap(String name) {
        snapWindow(name, fx(() -> stage.getScene()));
    }

    private static void snapWindow(String name, Scene scene) {
        fx(() -> {
            try {
                File f = shots.resolve(name + ".png").toFile();
                ImageIO.write(SwingFXUtils.fromFXImage(scene.snapshot(null), null), "png", f);
                System.out.println("[capture] " + f.getName());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return null;
        });
    }
}
