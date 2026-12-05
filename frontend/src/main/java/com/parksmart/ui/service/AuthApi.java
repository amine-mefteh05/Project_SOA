package com.parksmart.ui.service;

import com.parksmart.ui.model.LoginResult;

import java.util.Map;

/** Authentification via l'API REST (/auth). */
public final class AuthApi {

    private AuthApi() {
    }

    public static LoginResult login(String email, String password) {
        return ApiClient.get().post("/auth/login", Map.of("email", email, "password", password), LoginResult.class);
    }

    public static LoginResult register(String fullName, String email, String phone, String password) {
        return ApiClient.get().post("/auth/register",
                Map.of("fullName", fullName, "email", email, "phone", phone == null ? "" : phone, "password", password),
                LoginResult.class);
    }

    public static void logout() {
        try {
            ApiClient.get().post("/auth/logout", null, Void.class);
        } catch (ApiException ignored) {
            // déconnexion locale même si le serveur est injoignable
        }
    }

    public static Map<String, Object> health() {
        @SuppressWarnings("unchecked")
        Map<String, Object> m = ApiClient.get().get("/health", Map.class);
        return m;
    }
}
