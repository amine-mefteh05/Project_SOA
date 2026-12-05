package com.parksmart.ui.component;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/** Carte d'indicateur : icône colorée, valeur, libellé et sous-texte. */
public class StatCard extends HBox {

    private final Label value = new Label();
    private final Label caption = new Label();

    public StatCard(String title, String value, String caption, Ikon icon, String accent) {
        getStyleClass().addAll("card", "stat-card");
        setSpacing(16);
        setAlignment(Pos.CENTER_LEFT);
        StackPane bubble = new StackPane(Icons.of(icon, 22));
        bubble.getStyleClass().addAll("stat-icon", "accent-" + accent);
        Label t = new Label(title);
        t.getStyleClass().add("stat-title");
        this.value.setText(value);
        this.value.getStyleClass().add("stat-value");
        this.caption.setText(caption);
        this.caption.getStyleClass().add("stat-caption");
        VBox texts = new VBox(2, t, this.value, this.caption);
        HBox.setHgrow(texts, Priority.ALWAYS);
        getChildren().addAll(bubble, texts);
        setMinWidth(210);
        HBox.setHgrow(this, Priority.ALWAYS);
    }

    public void setValue(String v) {
        value.setText(v);
    }

    public void setCaption(String c) {
        caption.setText(c);
    }
}
