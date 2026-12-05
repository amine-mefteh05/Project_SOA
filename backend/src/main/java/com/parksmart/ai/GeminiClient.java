package com.parksmart.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

/**
 * Client HTTP minimal de l'API Google Gemini (endpoint REST generateContent).
 * La clé est lue dans la variable d'environnement GEMINI_API_KEY et transmise dans l'en-tête
 * {@code x-goog-api-key} : elle n'apparaît ni dans le code, ni dans l'URL, ni dans les journaux.
 */
public class GeminiClient {

    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";

    private final Optional<String> apiKey;
    private final String model;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public GeminiClient(Optional<String> apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    public boolean isConfigured() {
        return apiKey.isPresent();
    }

    public String getModel() {
        return model;
    }

    /**
     * Envoie une requête et renvoie le texte produit par le modèle.
     *
     * @param jsonOutput true pour exiger une réponse JSON (responseMimeType = application/json)
     */
    public String generate(String systemInstruction, String userPrompt, boolean jsonOutput) throws GeminiException {
        if (apiKey.isEmpty()) {
            throw new GeminiException("GEMINI_API_KEY non configurée");
        }
        try {
            ObjectNode body = mapper.createObjectNode();
            body.putObject("system_instruction").putArray("parts").addObject().put("text", systemInstruction);
            ArrayNode contents = body.putArray("contents");
            ObjectNode user = contents.addObject();
            user.put("role", "user");
            user.putArray("parts").addObject().put("text", userPrompt);
            ObjectNode config = body.putObject("generationConfig");
            config.put("temperature", 0.2);
            config.put("maxOutputTokens", 2048);
            if (jsonOutput) config.put("responseMimeType", "application/json");

            HttpRequest request = HttpRequest.newBuilder(URI.create(String.format(ENDPOINT, model)))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey.get())
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new GeminiException("Gemini a répondu HTTP " + response.statusCode());
            }
            return extractText(mapper.readTree(response.body()));
        } catch (IOException e) {
            throw new GeminiException("Appel Gemini impossible : " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GeminiException("Appel Gemini interrompu", e);
        }
    }

    /** Extrait candidates[0].content.parts[*].text de la réponse JSON de Gemini. */
    static String extractText(JsonNode root) throws GeminiException {
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            throw new GeminiException("Réponse Gemini vide ou bloquée");
        }
        StringBuilder sb = new StringBuilder();
        for (JsonNode p : parts) {
            if (p.path("thought").asBoolean(false)) continue; // parties de « réflexion » du modèle
            sb.append(p.path("text").asText(""));
        }
        String text = sb.toString().trim();
        if (text.isEmpty()) throw new GeminiException("Réponse Gemini sans texte");
        return text;
    }
}
