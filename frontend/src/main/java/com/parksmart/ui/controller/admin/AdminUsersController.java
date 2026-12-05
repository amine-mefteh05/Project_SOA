package com.parksmart.ui.controller.admin;

import com.parksmart.ui.component.Badge;
import com.parksmart.ui.component.Dialogs;
import com.parksmart.ui.component.FormDialog;
import com.parksmart.ui.component.Icons;
import com.parksmart.ui.component.StatCard;
import com.parksmart.ui.component.Tables;
import com.parksmart.ui.component.Toast;
import com.parksmart.ui.model.UserInfo;
import com.parksmart.ui.service.AdminApi;
import com.parksmart.ui.service.ApiException;
import com.parksmart.ui.util.Async;
import com.parksmart.ui.util.Formats;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignD;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignS;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gestion des utilisateurs (REST /users, réservé ADMIN). */
public class AdminUsersController {

    @FXML private HBox summary;
    @FXML private HBox toolbar;
    @FXML private TableView<UserInfo> table;

    private final TextField search = new TextField();
    private final ComboBox<String> roleBox = new ComboBox<>();
    private final StatCard drivers = new StatCard("Conducteurs", "—", "", MaterialDesignA.ACCOUNT_OUTLINE, "primary");
    private final StatCard admins = new StatCard("Administrateurs", "—", "", MaterialDesignS.SHIELD_ACCOUNT_OUTLINE, "violet");
    private final StatCard inactive = new StatCard("Comptes désactivés", "—", "", MaterialDesignA.ACCOUNT_CANCEL_OUTLINE, "danger");

    @FXML
    private void initialize() {
        summary.getChildren().addAll(drivers, admins, inactive);
        search.setPromptText("Nom ou e-mail…");
        search.setPrefWidth(280);
        search.setOnAction(e -> load());
        search.textProperty().addListener((o, a, b) -> load());
        roleBox.getItems().setAll("Tous les rôles", "DRIVER", "ADMIN");
        roleBox.setValue("Tous les rôles");
        roleBox.valueProperty().addListener((o, a, b) -> load());
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button add = new Button("Nouvel utilisateur", Icons.of(MaterialDesignP.PLUS, 17));
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> edit(null));
        toolbar.getChildren().addAll(search, roleBox, sp, add);

        table.getColumns().setAll(List.of(
                Tables.nodeCol("Utilisateur", u -> {
                    Label i = new Label(Formats.initials(u.fullName()));
                    i.getStyleClass().add("avatar-text");
                    StackPane av = new StackPane(i);
                    av.getStyleClass().addAll("avatar", "avatar-small");
                    Label n = new Label(u.fullName());
                    n.getStyleClass().add("strong-small");
                    Label e = new Label(u.email());
                    e.getStyleClass().add("muted-small");
                    HBox h = new HBox(10, av, new VBox(1, n, e));
                    h.setAlignment(Pos.CENTER_LEFT);
                    return h;
                }, 280),
                Tables.col("Téléphone", u -> u.phone() == null ? "—" : u.phone(), 140),
                Tables.nodeCol("Rôle", u -> Badge.status(u.role()), 130),
                Tables.nodeCol("Compte", u -> Badge.of(u.active() ? "Actif" : "Désactivé", u.active() ? "success" : "danger"), 110),
                Tables.col("Réservations", UserInfo::reservationCount, 110),
                Tables.col("Inscrit le", u -> Formats.shortDateTime(u.createdAt()), 140),
                Tables.actions("Actions", 100,
                        u -> Tables.iconButton(MaterialDesignP.PENCIL_OUTLINE, "Modifier", "primary", () -> edit(u)),
                        u -> Tables.iconButton(MaterialDesignD.DELETE_OUTLINE, "Supprimer", "danger", () -> delete(u)))));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        load();
    }

    private void load() {
        String role = roleBox.getValue() == null || roleBox.getValue().startsWith("Tous") ? null : roleBox.getValue();
        Async.run(() -> AdminApi.users(search.getText(), role), list -> {
            table.getItems().setAll(list);
            drivers.setValue(String.valueOf(list.stream().filter(u -> "DRIVER".equals(u.role())).count()));
            admins.setValue(String.valueOf(list.stream().filter(u -> "ADMIN".equals(u.role())).count()));
            inactive.setValue(String.valueOf(list.stream().filter(u -> !u.active()).count()));
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }

    private void edit(UserInfo u) {
        boolean creation = u == null;
        FormDialog form = new FormDialog(creation ? "Nouvel utilisateur" : "Modifier " + u.fullName(),
                creation ? "Le mot de passe sera haché (BCrypt) par le serveur." : "Laissez le mot de passe vide pour le conserver.")
                .text("fullName", "Nom complet", creation ? "" : u.fullName(), "")
                .text("email", "E-mail", creation ? "" : u.email(), "")
                .text("phone", "Téléphone", creation || u.phone() == null ? "" : u.phone(), "+216 ...")
                .combo("role", "Rôle", List.of("DRIVER", "ADMIN"), creation ? "DRIVER" : u.role())
                .check("active", "Compte actif", creation || u.active())
                .password("password", "Mot de passe", creation ? "8 caractères min." : "(inchangé)");
        form.show(creation ? "Créer" : "Enregistrer", v -> {
            Map<String, Object> body = new HashMap<>(v);
            body.put("active", Boolean.parseBoolean(v.get("active")));
            if (v.get("password") == null || v.get("password").isBlank()) body.remove("password");
            return creation ? AdminApi.createUser(body) : AdminApi.updateUser(u.id(), body);
        }, saved -> {
            Toast.success("Utilisateur " + saved.fullName() + (creation ? " créé." : " mis à jour."));
            load();
        });
    }

    private void delete(UserInfo u) {
        if (!Dialogs.confirm("Supprimer " + u.fullName() + " ?", u.reservationCount() > 0
                ? "Cet utilisateur a " + u.reservationCount() + " réservation(s) : le serveur refusera (409). Désactivez plutôt le compte."
                : "Cette action est définitive.", "Supprimer", true)) return;
        Async.run(() -> {
            AdminApi.deleteUser(u.id());
            return null;
        }, x -> {
            Toast.success("Utilisateur supprimé.");
            load();
        }, ex -> Toast.error(ApiException.userMessage(ex)));
    }
}
