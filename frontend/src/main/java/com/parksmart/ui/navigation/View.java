package com.parksmart.ui.navigation;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignF;
import org.kordamp.ikonli.materialdesign2.MaterialDesignH;
import org.kordamp.ikonli.materialdesign2.MaterialDesignM;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignR;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.kordamp.ikonli.materialdesign2.MaterialDesignV;

/** Écrans de l'application : fichier FXML, titre, icône et rôle requis. */
public enum View {
    // ----- Espace conducteur
    DRIVER_DASHBOARD("driver/dashboard.fxml", "Tableau de bord", "Vue d'ensemble de vos stationnements", MaterialDesignV.VIEW_DASHBOARD_OUTLINE, false, true),
    SEARCH("driver/search.fxml", "Rechercher un parking", "Trouvez une place libre selon vos critères", MaterialDesignM.MAGNIFY, false, true),
    PARKING_DETAILS("driver/parking-details.fxml", "Détails du parking", "Places, tarifs et réservation", MaterialDesignP.PARKING, false, false),
    TICKET("driver/ticket.fxml", "Ticket de stationnement", "Présentez ce QR Code à l'entrée du parking", MaterialDesignT.TICKET_CONFIRMATION_OUTLINE, false, false),
    HISTORY("driver/history.fxml", "Mes réservations", "Historique, tickets et annulations", MaterialDesignH.HISTORY, false, true),
    ASSISTANT("driver/assistant.fxml", "Assistant intelligent", "Décrivez votre besoin en langage naturel", MaterialDesignR.ROBOT_OUTLINE, false, true),
    // ----- Espace administrateur
    ADMIN_DASHBOARD("admin/dashboard.fxml", "Tableau de bord", "Activité du réseau de parkings en temps réel", MaterialDesignV.VIEW_DASHBOARD_OUTLINE, true, true),
    ADMIN_PARKINGS("admin/parkings.fxml", "Parkings", "Créer, modifier et supprimer les parkings", MaterialDesignP.PARKING, true, true),
    ADMIN_SPOTS("admin/spots.fxml", "Places", "Gestion des places par parking", MaterialDesignC.CAR_BRAKE_PARKING, true, true),
    ADMIN_RESERVATIONS("admin/reservations.fxml", "Réservations", "Suivi et annulation des réservations", MaterialDesignC.CALENDAR_CHECK_OUTLINE, true, true),
    ADMIN_USERS("admin/users.fxml", "Utilisateurs", "Comptes conducteurs et administrateurs", MaterialDesignA.ACCOUNT_GROUP_OUTLINE, true, true),
    ADMIN_TARIFFS("admin/tariffs.fxml", "Tarifs", "Tarifs horaires, plafonds journaliers et simulation SOAP", MaterialDesignC.CASH_MULTIPLE, true, true),
    ADMIN_STATS("admin/stats.fxml", "Statistiques", "Occupation, revenus et activité", MaterialDesignC.CHART_BOX_OUTLINE, true, true),
    ADMIN_XML("admin/xml.fxml", "Module XML", "Validation XSD, requêtes XPath et export JAXB", MaterialDesignF.FILE_CODE_OUTLINE, true, true);

    private final String fxml;
    private final String title;
    private final String subtitle;
    private final Ikon icon;
    private final boolean admin;
    private final boolean inMenu;

    View(String fxml, String title, String subtitle, Ikon icon, boolean admin, boolean inMenu) {
        this.fxml = fxml;
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.admin = admin;
        this.inMenu = inMenu;
    }

    public String fxml() { return "/fxml/" + fxml; }
    public String title() { return title; }
    public String subtitle() { return subtitle; }
    public Ikon icon() { return icon; }
    public boolean isAdmin() { return admin; }
    public boolean inMenu() { return inMenu; }
}
