package com.parksmart.ui.component;

import com.parksmart.ui.model.Parking;
import com.parksmart.ui.util.Formats;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignE;
import org.kordamp.ikonli.materialdesign2.MaterialDesignG;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;

import java.math.BigDecimal;

/** Carte de résultat de recherche : nom, adresse, disponibilité, tarif et prix estimé. */
public class ParkingCard extends VBox {

    public ParkingCard(Parking p, int freeSpots, BigDecimal estimatedPrice, int duration, Runnable onOpen) {
        getStyleClass().addAll("card", "parking-card");
        setSpacing(12);
        setPrefWidth(330);

        Label zone = Badge.of(p.zone(), "info");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label code = new Label(p.code());
        code.getStyleClass().add("muted-small");
        HBox top = new HBox(8, zone, spacer, code);
        top.setAlignment(Pos.CENTER_LEFT);

        Label name = new Label(p.name());
        name.getStyleClass().add("card-title");
        name.setWrapText(true);
        Label address = new Label(p.address() + ", " + p.city(), Icons.of(MaterialDesignM.MAP_MARKER_OUTLINE, 15));
        address.getStyleClass().add("muted");
        address.setWrapText(true);

        FlowPane features = new FlowPane(6, 6);
        features.getChildren().add(chip(Icons.of(MaterialDesignC.CLOCK_OUTLINE, 13), p.openingHours()));
        if (p.covered()) features.getChildren().add(chip(Icons.of(MaterialDesignG.GARAGE, 13), "Couvert"));
        if (p.evCharging()) features.getChildren().add(chip(Icons.of(MaterialDesignE.EV_STATION, 13), "Recharge"));

        double ratio = p.spotsInService() == 0 ? 0 : (double) freeSpots / p.spotsInService();
        ProgressBar bar = new ProgressBar(ratio);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.getStyleClass().add(ratio < 0.2 ? "bar-danger" : ratio < 0.5 ? "bar-warning" : "bar-success");
        Label free = new Label(freeSpots + " place(s) libre(s) sur " + p.spotsInService());
        free.getStyleClass().add("strong-small");

        VBox priceBox = new VBox(0);
        Label price = new Label(estimatedPrice == null ? Formats.money(p.hourlyRate()) : Formats.money(estimatedPrice));
        price.getStyleClass().add("price");
        Label priceCaption = new Label(estimatedPrice == null ? "par heure" : "estimé pour " + duration + " h · "
                + Formats.money(p.hourlyRate()) + "/h");
        priceCaption.getStyleClass().add("muted-small");
        priceBox.getChildren().addAll(price, priceCaption);
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        Button open = new Button("Réserver", Icons.of(MaterialDesignA.ARROW_RIGHT, 16));
        open.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        open.getStyleClass().add("btn-primary");
        open.setOnAction(e -> onOpen.run());
        HBox bottom = new HBox(10, priceBox, sp2, open);
        bottom.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(top, name, address, features, new VBox(6, free, bar), bottom);
        setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) onOpen.run();
        });
    }

    private static Label chip(javafx.scene.Node icon, String text) {
        Label l = new Label(text, icon);
        l.getStyleClass().add("chip");
        return l;
    }
}
