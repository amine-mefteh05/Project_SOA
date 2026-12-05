package com.parksmart.ui.component;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

/** Fabrique d'icônes vectorielles (Ikonli Material Design 2). */
public final class Icons {

    private Icons() {
    }

    public static FontIcon of(Ikon ikon, int size) {
        FontIcon icon = new FontIcon(ikon);
        icon.setIconSize(size);
        icon.getStyleClass().add("icon");
        return icon;
    }

    public static FontIcon of(Ikon ikon, int size, String styleClass) {
        FontIcon icon = of(ikon, size);
        icon.getStyleClass().add(styleClass);
        return icon;
    }
}
