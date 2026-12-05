package com.parksmart.ai;

/** Erreur d'appel à l'API Gemini (clé absente, réseau, quota, réponse illisible...). */
public class GeminiException extends Exception {
    public GeminiException(String message) {
        super(message);
    }

    public GeminiException(String message, Throwable cause) {
        super(message, cause);
    }
}
