package com.parksmart.ui.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.parksmart.ui.model.Stats;
import com.parksmart.ui.model.UserInfo;

import java.util.List;
import java.util.Map;

import static com.parksmart.ui.service.ApiClient.params;
import static com.parksmart.ui.service.ApiClient.query;

/** Fonctions d'administration : statistiques, utilisateurs, module XML. */
public final class AdminApi {

    private AdminApi() {
    }

    public static Stats stats() {
        return ApiClient.get().get("/stats", Stats.class);
    }

    public static List<UserInfo> users(String search, String role) {
        return ApiClient.get().get("/users" + query(params("q", search, "role", role)), new TypeReference<>() {
        });
    }

    public static UserInfo createUser(Map<String, Object> body) {
        return ApiClient.get().post("/users", body, UserInfo.class);
    }

    public static UserInfo updateUser(long id, Map<String, Object> body) {
        return ApiClient.get().put("/users/" + id, body, UserInfo.class);
    }

    public static void deleteUser(long id) {
        ApiClient.get().delete("/users/" + id);
    }

    // -------- Module XML
    public static JsonNode xmlValidate(boolean invalidFile) {
        return ApiClient.get().get("/xml/validate" + (invalidFile ? "?file=invalid" : ""), JsonNode.class);
    }

    public static JsonNode xmlQuery(String param, String value) {
        return ApiClient.get().get("/xml/reservations" + (param == null ? "" : query(params(param, value))), JsonNode.class);
    }

    public static String xmlExport() {
        return ApiClient.get().getText("/xml/export");
    }
}
