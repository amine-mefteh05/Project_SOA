package com.parksmart.ui.controller.driver;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.QrImage;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.Ticket;
import com.parksmart.ui.navigation.Navigator;
import com.parksmart.ui.navigation.View;
import com.parksmart.ui.navigation.ViewController;
import com.parksmart.ui.util.Formats;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignD;
import org.kordamp.ikonli.materialdesign2.MaterialDesignH;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;

/** Ticket de stationnement avec QR Code (généré par ZXing côté serveur). */
public class TicketController implements ViewController {

    @FXML private StackPane root;

    @Override
    public void onShow(Object parameter) {
        Ticket t = (Ticket) parameter;

        // En-tête
        Label title = new Label(t.valid() ? "Réservation confirmée" : "Ticket " + Formats.statusLabel(t.reservationStatus()).toLowerCase());
        title.getStyleClass().add("ticket-header-title");
        Label sub = new Label("Référence " + t.reservationReference() + " · émis le " + Formats.shortDateTime(t.issuedAt()));
        sub.getStyleClass().add("ticket-header-sub");
        HBox header = new HBox(14, Icons.of(t.valid() ? MaterialDesignC.CHECK_DECAGRAM : MaterialDesignC.CLOSE_OCTAGON, 34),
                new VBox(2, title, sub));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("ticket-header");

        // QR Code
        StackPane qr = new StackPane(QrImage.of(t.qrCodePngBase64(), 230));
        qr.getStyleClass().add("qr-frame");
        Label number = new Label(t.ticketNumber());
        number.getStyleClass().add("ticket-number");
        Label scan = new Label("À présenter à la borne d'entrée");
        scan.getStyleClass().add("muted-small");
        VBox qrBox = new VBox(10, qr, number, scan);
        qrBox.setAlignment(Pos.CENTER);
        qrBox.setMinWidth(280);

        // Détails
        Label parking = new Label(t.parkingName());
        parking.getStyleClass().add("h2");
        Label address = new Label(t.parkingAddress(), Icons.of(MaterialDesignM.MAP_MARKER_OUTLINE, 15));
        address.getStyleClass().add("muted");
        var details = DriverDashboardController.kv(new String[][]{
                {"Place", t.spotCode()},
                {"Arrivée", Formats.dateTime(t.startTime())},
                {"Départ", Formats.dateTime(t.endTime())},
                {"Véhicule", t.vehiclePlate() == null ? "—" : t.vehiclePlate()},
                {"Montant", Formats.money(t.price())},
                {"Valide jusqu'au", Formats.dateTime(t.validUntil())}});
        HBox badges = new HBox(8, Badge.status(t.reservationStatus()),
                Badge.of(t.valid() ? "Ticket valide" : "Ticket non valide", t.valid() ? "success" : "danger"));
        Label privacy = new Label("Le QR Code contient uniquement le numéro de ticket et un jeton aléatoire : aucune donnée personnelle.");
        privacy.setWrapText(true);
        privacy.getStyleClass().add("muted-small");
        VBox info = new VBox(12, badges, parking, address, details, privacy);
        info.setPadding(new javafx.geometry.Insets(0, 0, 0, 28));
        info.getStyleClass().add("dashed");
        HBox.setHgrow(info, Priority.ALWAYS);

        HBox body = new HBox(10, qrBox, info);
        body.setAlignment(Pos.CENTER_LEFT);
        body.setStyle("-fx-padding: 26 30 18 24;");

        // Actions
        Button save = new Button("Enregistrer le QR Code", Icons.of(MaterialDesignD.DOWNLOAD, 17));
        save.getStyleClass().add("btn-ghost");
        save.setOnAction(e -> save(t));
        Button history = new Button("Mes réservations", Icons.of(MaterialDesignH.HISTORY, 17));
        history.getStyleClass().add("btn-ghost");
        history.setOnAction(e -> Navigator.navigate(View.HISTORY));
        Button search = new Button("Nouvelle recherche", Icons.of(MaterialDesignM.MAGNIFY, 17));
        search.getStyleClass().add("btn-primary");
        search.setOnAction(e -> Navigator.navigate(View.SEARCH));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox actions = new HBox(10, save, sp, history, search);
        actions.setStyle("-fx-padding: 0 30 24 30;");

        VBox card = new VBox(header, body, actions);
        card.getStyleClass().add("ticket-card");
        card.setMaxWidth(880);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        root.getChildren().setAll(card);
        StackPane.setAlignment(card, Pos.TOP_CENTER);
    }

    private void save(Ticket t) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Enregistrer le QR Code");
        fc.setInitialFileName(t.ticketNumber() + ".png");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Image PNG", "*.png"));
        File f = fc.showSaveDialog(Navigator.stage());
        if (f == null) return;
        try {
            Files.write(f.toPath(), Base64.getDecoder().decode(t.qrCodePngBase64()));
            Toast.success("QR Code enregistré : " + f.getName());
        } catch (IOException ex) {
            Toast.error("Enregistrement impossible : " + ex.getMessage());
        }
    }
}
