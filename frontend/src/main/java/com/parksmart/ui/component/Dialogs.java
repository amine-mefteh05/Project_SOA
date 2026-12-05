package com.parksmart.ui.component;

import com.parksmart.ui.navigation.Navigator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignH;

import java.util.Objects;

/** Fenêtres de confirmation au style de l'application. */
public final class Dialogs {

    private Dialogs() {
    }

    public static boolean confirm(String title, String message, String confirmLabel, boolean danger) {
        Dialog<ButtonType> d = base(title);
        Ikon ikon = danger ? MaterialDesignA.ALERT_OUTLINE : MaterialDesignH.HELP_CIRCLE_OUTLINE;
        StackPane bubble = new StackPane(Icons.of(ikon, 26));
        bubble.getStyleClass().addAll("dialog-icon", danger ? "accent-danger" : "accent-primary");
        Label t = new Label(title);
        t.getStyleClass().add("dialog-title");
        Label m = new Label(message);
        m.setWrapText(true);
        m.getStyleClass().add("muted");
        m.setMaxWidth(380);
        HBox content = new HBox(16, bubble, new VBox(6, t, m));
        content.setAlignment(Pos.TOP_LEFT);
        content.setPadding(new Insets(8, 4, 4, 4));
        d.getDialogPane().setContent(content);
        ButtonType ok = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        d.getDialogPane().getButtonTypes().setAll(cancel, ok);
        d.getDialogPane().lookupButton(ok).getStyleClass().add(danger ? "btn-danger" : "btn-primary");
        d.getDialogPane().lookupButton(cancel).getStyleClass().add("btn-ghost");
        return d.showAndWait().filter(b -> b == ok).isPresent();
    }

    static <T> Dialog<T> base(String title) {
        Dialog<T> d = new Dialog<>();
        d.setTitle(title);
        if (Navigator.stage() != null) d.initOwner(Navigator.stage());
        d.getDialogPane().getStylesheets().add(
                Objects.requireNonNull(Dialogs.class.getResource("/css/app.css")).toExternalForm());
        d.getDialogPane().getStyleClass().add("app-dialog");
        return d;
    }
}
