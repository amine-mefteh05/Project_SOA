package com.parksmart.ui.navigation;

import com.parksmart.ui.controller.MainLayoutController;
import com.parksmart.ui.service.Session;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

/** Navigation entre les écrans : charge les FXML et les place dans la zone de contenu. */
public final class Navigator {

    private static Stage stage;
    private static final StackPane root = new StackPane();
    private static MainLayoutController layout;
    private static View current;

    private Navigator() {
    }

    public static void init(Stage s) {
        stage = s;
        root.getStyleClass().add("app-root");
        Scene scene = new Scene(root, 1360, 860);
        scene.getStylesheets().add(Objects.requireNonNull(Navigator.class.getResource("/css/app.css")).toExternalForm());
        stage.setScene(scene);
    }

    public static Stage stage() {
        return stage;
    }

    /** Racine de la scène (utilisée par les notifications « toast »). */
    public static StackPane root() {
        return root;
    }

    public static void showLogin() {
        layout = null;
        current = null;
        root.getChildren().setAll(load("/fxml/login.fxml").root);
    }

    public static void showMain() {
        Loaded l = load("/fxml/main-layout.fxml");
        layout = (MainLayoutController) l.controller;
        root.getChildren().setAll(l.root);
        navigate(Session.isAdmin() ? View.ADMIN_DASHBOARD : View.DRIVER_DASHBOARD, null);
    }

    public static void navigate(View view) {
        navigate(view, null);
    }

    public static void navigate(View view, Object parameter) {
        if (layout == null) return;
        if (view.isAdmin() && !Session.isAdmin()) return; // simple confort visuel : la vraie sécurité est côté serveur
        Loaded l = load(view.fxml());
        layout.setContent(view, l.root);
        current = view;
        if (l.controller instanceof ViewController vc) vc.onShow(parameter);
    }

    public static View current() {
        return current;
    }

    public static <T> T loadComponent(String fxml) {
        return load(fxml).controllerAs();
    }

    private static Loaded load(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(Navigator.class.getResource(fxml));
            Parent p = loader.load();
            return new Loaded(p, loader.getController());
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de charger " + fxml, e);
        }
    }

    private record Loaded(Parent root, Object controller) {
        @SuppressWarnings("unchecked")
        <T> T controllerAs() {
            return (T) controller;
        }
    }
}
