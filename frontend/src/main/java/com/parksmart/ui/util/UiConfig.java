package com.parksmart.ui.util;

/**
 * Adresses des services consommés par le client (modifiables par variables d'environnement).
 * Le client ne connaît QUE les services web : il n'a aucun accès à MySQL.
 */
public final class UiConfig {

    private UiConfig() {
    }

    public static String restBaseUrl() {
        String v = get("PARKSMART_API_URL", "http://localhost:8080/api");
        return v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
    }

    public static String soapUrl() {
        return get("PARKSMART_SOAP_URL", "http://localhost:8081/ws/parking");
    }

    private static String get(String key, String def) {
        String v = System.getProperty(key);
        if (v == null) v = System.getenv(key);
        return v == null || v.isBlank() ? def : v;
    }
}
