package com.parksmart.ui.component;

import com.parksmart.ui.util.Formats;
import javafx.scene.control.Label;

/** Pastille colorée pour un statut ou une étiquette. */
public final class Badge {

    private Badge() {
    }

    public static Label status(String status) {
        Label l = new Label(Formats.statusLabel(status));
        l.getStyleClass().addAll("badge", switch (status == null ? "" : status) {
            case "CONFIRMEE", "EN_SERVICE" -> "badge-success";
            case "ANNULEE", "HORS_SERVICE" -> "badge-danger";
            case "TERMINEE" -> "badge-muted";
            case "ADMIN" -> "badge-primary";
            default -> "badge-info";
        });
        return l;
    }

    public static Label of(String text, String variant) {
        Label l = new Label(text);
        l.getStyleClass().addAll("badge", "badge-" + variant);
        return l;
    }
}
