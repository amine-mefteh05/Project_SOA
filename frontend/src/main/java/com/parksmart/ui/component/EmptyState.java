package com.parksmart.ui.component;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/** Message affiché lorsqu'une liste est vide. */
public class EmptyState extends VBox {
    public EmptyState(Ikon icon, String title, String text) {
        super(8);
        setAlignment(Pos.CENTER);
        getStyleClass().add("empty-state");
        Label t = new Label(title);
        t.getStyleClass().add("empty-title");
        Label d = new Label(text);
        d.getStyleClass().add("muted");
        d.setWrapText(true);
        getChildren().addAll(Icons.of(icon, 42, "empty-icon"), t, d);
    }
}
