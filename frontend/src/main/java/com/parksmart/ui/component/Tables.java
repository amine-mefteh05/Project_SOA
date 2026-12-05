package com.parksmart.ui.component;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.Ikon;

import java.util.function.Consumer;
import java.util.function.Function;

/** Fabrique de colonnes pour TableView (les modèles sont des records Java). */
public final class Tables {

    private Tables() {
    }

    public static <T> TableColumn<T, Object> col(String title, Function<T, Object> getter, double width) {
        TableColumn<T, Object> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(getter.apply(cd.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    /** Colonne affichant un nœud graphique (badge, icône...). */
    public static <T> TableColumn<T, T> nodeCol(String title, Function<T, Node> factory, double width) {
        TableColumn<T, T> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue()));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : factory.apply(item));
            }
        });
        c.setPrefWidth(width);
        c.setSortable(false);
        return c;
    }

    public static Button iconButton(Ikon icon, String tooltip, String style, Runnable action) {
        Button b = new Button(null, Icons.of(icon, 17));
        b.getStyleClass().addAll("btn-icon", style);
        b.setTooltip(new Tooltip(tooltip));
        b.setOnAction(e -> action.run());
        return b;
    }

    @SafeVarargs
    public static <T> TableColumn<T, T> actions(String title, double width, Function<T, Button>... buttons) {
        return nodeCol(title, item -> {
            HBox box = new HBox(6);
            box.setAlignment(Pos.CENTER_LEFT);
            for (Function<T, Button> f : buttons) {
                Button b = f.apply(item);
                if (b != null) box.getChildren().add(b);
            }
            return box;
        }, width);
    }

    public static <T> Consumer<T> noop() {
        return t -> {
        };
    }
}
