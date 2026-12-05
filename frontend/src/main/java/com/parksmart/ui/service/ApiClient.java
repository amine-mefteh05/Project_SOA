package com.parksmart.ui.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.parksmart.ui.util.UiConfig;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client HTTP générique de l'API REST (JSON). Toutes les classes *Api passent par lui :
 * aucun contrôleur JavaFX n'effectue d'appel réseau directement.
 */
public final class ApiClient {

    private static final ApiClient INSTANCE = new ApiClient();

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1) // Grizzly ne gère pas la mise à niveau HTTP/2 « h2c »
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    private final String baseUrl = UiConfig.restBaseUrl();
    private volatile String token;

    private ApiClient() {
    }

    public static ApiClient get() {
        return INSTANCE;
    }

    void setToken(String token) {
        this.token = token;
    }

    public ObjectMapper mapper() {
        return mapper;
    }

    public <T> T get(String path, Class<T> type) {
        return read(send("GET", path, null), type);
    }

    public <T> T get(String path, TypeReference<T> type) {
        return read(send("GET", path, null), type);
    }

    public <T> T post(String path, Object body, Class<T> type) {
        return read(send("POST", path, body), type);
    }

    public <T> T put(String path, Object body, Class<T> type) {
        return read(send("PUT", path, body), type);
    }

    public void delete(String path) {
        send("DELETE", path, null);
    }

    public String getText(String path) {
        return send("GET", path, null);
    }

    /** Construit une query string en ignorant les valeurs nulles ou vides. */
    public static String query(Map<String, Object> params) {
        List<String> parts = new ArrayList<>();
        params.forEach((k, v) -> {
            if (v != null && !v.toString().isBlank()) {
                parts.add(k + "=" + URLEncoder.encode(v.toString(), StandardCharsets.UTF_8));
            }
        });
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }

    public static Map<String, Object> params(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i].toString(), kv[i + 1]);
        return m;
    }

    private String send(String method, String path, Object body) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(45))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json; charset=utf-8");
            if (token != null) b.header("Authorization", "Bearer " + token);
            HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body), StandardCharsets.UTF_8);
            HttpResponse<String> r = http.send(b.method(method, publisher).build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() >= 400) throw toException(r);
            return r.body();
        } catch (ConnectException e) {
            throw new ApiException(0, "SERVER_UNREACHABLE",
                    "Serveur ParkSmart injoignable (" + baseUrl + "). Démarrez le backend.", List.of());
        } catch (HttpTimeoutException e) {
            throw new ApiException(0, "TIMEOUT", "Le serveur ne répond pas (délai dépassé).", List.of());
        } catch (IOException e) {
            throw new ApiException(0, "NETWORK_ERROR", "Erreur réseau : " + e.getMessage(), List.of());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "INTERRUPTED", "Requête interrompue", List.of());
        }
    }

    private ApiException toException(HttpResponse<String> r) {
        try {
            JsonNode n = mapper.readTree(r.body());
            List<String> details = new ArrayList<>();
            n.path("details").forEach(d -> details.add(d.asText()));
            return new ApiException(r.statusCode(), n.path("code").asText("HTTP_" + r.statusCode()),
                    n.path("message").asText("Erreur HTTP " + r.statusCode()), details);
        } catch (IOException e) {
            return new ApiException(r.statusCode(), "HTTP_" + r.statusCode(), "Erreur HTTP " + r.statusCode(), List.of());
        }
    }

    private <T> T read(String body, Class<T> type) {
        try {
            return body == null || body.isBlank() || type == Void.class ? null : mapper.readValue(body, type);
        } catch (IOException e) {
            throw new ApiException(0, "BAD_RESPONSE", "Réponse JSON illisible : " + e.getMessage(), List.of());
        }
    }

    private <T> T read(String body, TypeReference<T> type) {
        try {
            return mapper.readValue(body, type);
        } catch (IOException e) {
            throw new ApiException(0, "BAD_RESPONSE", "Réponse JSON illisible : " + e.getMessage(), List.of());
        }
    }
}
