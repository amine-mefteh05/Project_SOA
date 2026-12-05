package com.parksmart.ui.component;

import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.util.Async;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Formulaire modal générique (création / modification).
 * Les données sont envoyées au service web ; si le serveur refuse (400, 409...), le message d'erreur
 * s'affiche DANS la fenêtre, qui reste ouverte pour correction.
 */
public class FormDialog {

    private final Dialog<ButtonType> dialog;
    private final GridPane grid = new GridPane();
    private final Map<String, Control> fields = new LinkedHashMap<>();
    private final Label error = new Label();
    private int row;

    public FormDialog(String title, String subtitle) {
        dialog = Dialogs.base(title);
        Label t = new Label(title);
        t.getStyleClass().add("dialog-title");
        Label s = new Label(subtitle);
        s.getStyleClass().add("muted");
        grid.setHgap(14);
        grid.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints(150);
        ColumnConstraints c2 = new ColumnConstraints(260, 320, Double.MAX_VALUE);
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);
        error.getStyleClass().add("form-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        error.setMaxWidth(460);
        VBox box = new VBox(14, new VBox(2, t, s), grid, error);
        box.setPadding(new Insets(6, 4, 4, 4));
        dialog.getDialogPane().setContent(box);
    }

    public FormDialog text(String key, String label, String value, String prompt) {
        TextField f = new TextField(value == null ? "" : value);
        f.setPromptText(prompt);
        return add(key, label, f);
    }

    public FormDialog password(String key, String label, String prompt) {
        PasswordField f = new PasswordField();
        f.setPromptText(prompt);
        return add(key, label, f);
    }

    public FormDialog area(String key, String label, String value) {
        TextArea a = new TextArea(value == null ? "" : value);
        a.setPrefRowCount(3);
        a.setWrapText(true);
        return add(key, label, a);
    }

    public FormDialog combo(String key, String label, List<String> options, String value) {
        ComboBox<String> c = new ComboBox<>();
        c.getItems().setAll(options);
        c.setValue(value);
        c.setMaxWidth(Double.MAX_VALUE);
        return add(key, label, c);
    }

    public FormDialog check(String key, String label, boolean value) {
        CheckBox c = new CheckBox();
        c.setSelected(value);
        return add(key, label, c);
    }

    private FormDialog add(String key, String label, Control control) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        grid.add(l, 0, row);
        grid.add(control, 1, row++);
        fields.put(key, control);
        return this;
    }

    /**
     * Affiche le formulaire. {@code action} est exécutée en arrière-plan (appel du service web) ;
     * en cas de succès la fenêtre se ferme et {@code onDone} reçoit le résultat.
     */
    public <R> void show(String submitLabel, Function<Map<String, String>, R> action, Consumer<R> onDone) {
        ButtonType ok = new ButtonType(submitLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(cancel, ok);
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ok);
        okButton.getStyleClass().add("btn-primary");
        dialog.getDialogPane().lookupButton(cancel).getStyleClass().add("btn-ghost");
        okButton.addEventFilter(ActionEvent.ACTION, e -> {
            e.consume(); // la fenêtre reste ouverte jusqu'à la réponse du serveur
            okButton.setDisable(true);
            error.setVisible(false);
            error.setManaged(false);
            Map<String, String> values = values();
            Async.run(() -> action.apply(values), result -> {
                dialog.setResult(ok);
                dialog.close();
                onDone.accept(result);
            }, ex -> {
                okButton.setDisable(false);
                error.setText(ApiException.userMessage(ex));
                error.setVisible(true);
                error.setManaged(true);
                dialog.getDialogPane().getScene().getWindow().sizeToScene();
            });
        });
        dialog.showAndWait();
    }

    public Map<String, String> values() {
        Map<String, String> m = new LinkedHashMap<>();
        fields.forEach((k, c) -> m.put(k, valueOf(c)));
        return m;
    }

    public Node field(String key) {
        return fields.get(key);
    }

    private static String valueOf(Control c) {
        if (c instanceof TextField t) return t.getText().trim();
        if (c instanceof TextArea a) return a.getText().trim();
        if (c instanceof ComboBox<?> cb) return cb.getValue() == null ? null : cb.getValue().toString();
        if (c instanceof CheckBox cb) return String.valueOf(cb.isSelected());
        return null;
    }
}
