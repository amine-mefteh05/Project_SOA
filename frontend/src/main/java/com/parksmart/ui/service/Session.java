package com.parksmart.ui.service;

import com.parksmart.ui.model.LoginResult;
import com.parksmart.ui.model.UserInfo;

/** Utilisateur connecté et jeton d'authentification (mémoire uniquement). */
public final class Session {

    private static LoginResult current;

    private Session() {
    }

    public static void open(LoginResult login) {
        current = login;
        ApiClient.get().setToken(login.token());
    }

    public static void close() {
        current = null;
        ApiClient.get().setToken(null);
    }

    public static UserInfo user() {
        return current == null ? null : current.user();
    }

    public static boolean isAdmin() {
        return current != null && current.user().isAdmin();
    }
}
