package com.parksmart.ui.controller.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.service.AdminApi;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.util.Async;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignD;
import org.kordamp.ikonli.materialdesign2.MaterialDesignF;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;

import java.util.ArrayList;
import java.util.List;

/** Démonstration du module XML : validation XSD (JAXP), requêtes XPath et export JAXB de la base. */
public class AdminXmlController {

    @FXML private VBox actions;
    @FXML private Label resultTitle;
    @FXML private Label expression;
    @FXML private Label resultInfo;
    @FXML private StackPane resultArea;

    @FXML
    private void initialize() {
        Button validOk = button("Valider reservations.xml", MaterialDesignC.CHECK_DECAGRAM, "btn-primary", () -> validate(false));
        Button validKo = button("Valider le document invalide", MaterialDesignF.FILE_ALERT_OUTLINE, "btn-ghost", () -> validate(true));
        VBox validation = section("1. Validation XSD (JAXP)",
                "SchemaFactory + Validator : le document est contrôlé par rapport à reservation.xsd.", validOk, validKo);

        TextField idField = new TextField("RES001");
        Button byId = button("Rechercher par identifiant", MaterialDesignM.MAGNIFY, "btn-ghost", () -> query("id", idField.getText().trim()));
        ComboBox<String> status = new ComboBox<>();
        status.getItems().setAll("CONFIRMEE", "ANNULEE", "TERMINEE", "EN_ATTENTE");
        status.setValue("CONFIRMEE");
        status.setMaxWidth(Double.MAX_VALUE);
        Button byStatus = button("Réservations par statut", MaterialDesignM.MAGNIFY, "btn-ghost", () -> query("statut", status.getValue()));
        Spinner<Integer> minDuration = new Spinner<>(0, 72, 2);
        minDuration.setEditable(true);
        minDuration.setMaxWidth(Double.MAX_VALUE);
        Button byDuration = button("Durée supérieure à (h)", MaterialDesignM.MAGNIFY, "btn-ghost", () -> query("minDuree", String.valueOf(minDuration.getValue())));
        Button all = button("Toutes les réservations", MaterialDesignM.MAGNIFY, "btn-ghost", () -> query(null, null));
        VBox xpath = section("2. Requêtes XPath (javax.xml.xpath)", "Le fichier XML est chargé en DOM puis interrogé.",
                new HBox(8, grow(idField), byId), new HBox(8, grow(status), byStatus), new HBox(8, grow(minDuration), byDuration), all);

        Button export = button("Exporter la base MySQL en XML", MaterialDesignD.DATABASE_EXPORT_OUTLINE, "btn-cyan", this::export);
        VBox jaxb = section("3. Export JAXB", "Les réservations de la base sont converties en XML (marshalling) et validées par le XSD.", export);
        actions.getChildren().addAll(validation, xpath, jaxb);
        expression.setText("Choisissez une action à gauche");
    }

    private void validate(boolean invalid) {
        Async.run(() -> AdminApi.xmlValidate(invalid), r -> {
            boolean valid = r.path("valid").asBoolean();
            resultTitle.setText("Validation de " + r.path("document").asText());
            expression.setText("SchemaFactory.newInstance(W3C_XML_SCHEMA_NS_URI).newSchema(reservation.xsd).newValidator().validate(...)");
            List<String> errors = new ArrayList<>();
            r.path("errors").forEach(e -> errors.add("[" + e.path("severity").asText() + "] ligne " + e.path("line").asInt()
                    + ", col. " + e.path("column").asInt() + " : " + e.path("message").asText()));
            resultInfo.setText(valid ? "Le document respecte le schéma XSD." : errors.size() + " erreur(s) détectée(s) :");
            Label badge = Badge.of(valid ? "DOCUMENT VALIDE" : "DOCUMENT INVALIDE", valid ? "success" : "danger");
            if (errors.isEmpty()) {
                resultArea.getChildren().setAll(new VBox(badge));
            } else {
                ListView<String> list = new ListView<>();
                list.getItems().setAll(errors);
                VBox.setVgrow(list, Priority.ALWAYS);
                resultArea.getChildren().setAll(new VBox(10, badge, list));
            }
        }, this::error);
    }

    private void query(String param, String value) {
        Async.run(() -> AdminApi.xmlQuery(param, value), r -> {
            resultTitle.setText("Résultat XPath");
            expression.setText(r.path("xpath").asText());
            resultInfo.setText(r.path("count").asInt() + " nœud(s) sélectionné(s) sur " + r.path("totalInDocument").asInt()
                    + " · sum(//reservation[statut='CONFIRMEE']/prix) = " + r.path("confirmedRevenue").asText() + " TND");
            TableView<JsonNode> table = new TableView<>();
            table.getColumns().setAll(List.of(
                    Tables.col("@id", n -> n.path("id").asText(), 80),
                    Tables.col("clientId", n -> n.path("clientId").asText(), 80),
                    Tables.col("parkingId", n -> n.path("parkingId").asText(), 90),
                    Tables.col("placeId", n -> n.path("placeId").asText(), 80),
                    Tables.col("dateDebut", n -> n.path("dateDebut").asText().replace('T', ' '), 150),
                    Tables.col("duree", n -> n.path("duree").asInt() + " h", 70),
                    Tables.col("prix", n -> n.path("prix").asText() + " " + n.path("devise").asText(), 100),
                    Tables.nodeCol("statut", n -> Badge.of(n.path("statut").asText(), switch (n.path("statut").asText()) {
                        case "CONFIRMEE" -> "success";
                        case "ANNULEE" -> "danger";
                        case "EN_ATTENTE" -> "warning";
                        default -> "muted";
                    }), 110)));
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            r.path("results").forEach(table.getItems()::add);
            resultArea.getChildren().setAll(table);
        }, this::error);
    }

    private void export() {
        Async.run(AdminApi::xmlExport, xml -> {
            resultTitle.setText("Export JAXB de la base de données");
            expression.setText("JAXBContext.newInstance(XmlReservations.class).createMarshaller() + setSchema(reservation.xsd)");
            resultInfo.setText(xml.split("<reservation ").length - 1 + " réservation(s) exportée(s) · document validé par le XSD pendant la génération");
            TextArea area = new TextArea(xml);
            area.setEditable(false);
            area.getStyleClass().add("code-area");
            resultArea.getChildren().setAll(area);
        }, this::error);
    }

    private void error(Throwable ex) {
        Toast.error(ApiException.userMessage(ex));
    }

    private static VBox section(String title, String text, javafx.scene.Node... nodes) {
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        Label d = new Label(text);
        d.setWrapText(true);
        d.getStyleClass().add("muted-small");
        VBox box = new VBox(10, t, d);
        box.getChildren().addAll(nodes);
        box.getStyleClass().add("card");
        return box;
    }

    private static Button button(String text, Ikon icon, String style, Runnable action) {
        Button b = new Button(text, Icons.of(icon, 16));
        b.getStyleClass().add(style);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> action.run());
        return b;
    }

    private static <T extends javafx.scene.layout.Region> T grow(T node) {
        HBox.setHgrow(node, Priority.ALWAYS);
        node.setMaxWidth(Double.MAX_VALUE);
        return node;
    }
}
