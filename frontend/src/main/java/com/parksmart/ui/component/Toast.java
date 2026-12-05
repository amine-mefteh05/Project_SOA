package com.parksmart.ui.component;

import com.parksmart.ui.navigation.Navigator;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignI;

/** Notifications visuelles éphémères (succès, erreur, information) en bas à droite. */
public final class Toast {

    private static VBox container;

    private Toast() {
    }

    public static void success(String message) {
        show("toast-success", message, Icons.of(MaterialDesignC.CHECK_CIRCLE, 20));
    }

    public static void error(String message) {
        show("toast-error", message, Icons.of(MaterialDesignA.ALERT_CIRCLE, 20));
    }

    public static void info(String message) {
        show("toast-info", message, Icons.of(MaterialDesignI.INFORMATION, 20));
    }

    private static void show(String style, String message, javafx.scene.Node icon) {
        StackPane root = Navigator.root();
        if (container == null || !root.getChildren().contains(container)) {
            container = new VBox(10);
            container.setPickOnBounds(false);
            container.setAlignment(Pos.BOTTOM_RIGHT);
            container.setPadding(new Insets(22));
            container.setMaxWidth(440);
            StackPane.setAlignment(container, Pos.BOTTOM_RIGHT);
            root.getChildren().add(container);
        }
        Label text = new Label(message);
        text.setWrapText(true);
        text.setMaxWidth(360);
        HBox toast = new HBox(12, icon, text);
        toast.setAlignment(Pos.CENTER_LEFT);
        toast.getStyleClass().addAll("toast", style);
        toast.setOpacity(0);
        container.getChildren().add(toast);

        FadeTransition in = new FadeTransition(Duration.millis(180), toast);
        in.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(180), toast);
        slide.setFromX(30);
        slide.setToX(0);
        PauseTransition stay = new PauseTransition(Duration.seconds(message.length() > 90 ? 6 : 3.8));
        FadeTransition out = new FadeTransition(Duration.millis(300), toast);
        out.setToValue(0);
        out.setOnFinished(e -> container.getChildren().remove(toast));
        in.play();
        slide.play();
        new SequentialTransition(stay, out).play();
    }
}
