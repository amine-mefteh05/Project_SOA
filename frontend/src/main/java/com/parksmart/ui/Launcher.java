package com.parksmart.ui;

/**
 * Point d'entrée « classpath » : lancer une sous-classe d'Application directement depuis le classpath
 * provoque l'erreur « JavaFX runtime components are missing ». Ce lanceur contourne le problème.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
