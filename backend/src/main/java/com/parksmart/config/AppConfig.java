package com.parksmart.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Configuration centralisée de l'application.
 * <p>
 * Ordre de priorité : propriété système (-Dcle) &gt; variable d'environnement &gt; fichier {@code .env} &gt; valeur par défaut.
 * Les secrets (mot de passe MySQL, clé Gemini) ne sont JAMAIS écrits dans le code source :
 * ils viennent de l'environnement ou du fichier {@code .env} (ignoré par Git).
 */
public final class AppConfig {

    private static final Map<String, String> DOT_ENV = loadDotEnv();

    private AppConfig() {
    }

    // ---------- Base de données ----------
    public static String dbUrl() {
        return get("DB_URL", "jdbc:mysql://localhost:3306/parksmart?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8");
    }

    public static String dbUser() {
        return get("DB_USER", "root");
    }

    public static String dbPassword() {
        return get("DB_PASSWORD", "");
    }

    /** validate (par défaut) : Hibernate vérifie que database/schema.sql correspond aux entités. */
    public static String dbSchemaMode() {
        return get("DB_SCHEMA_MODE", "validate");
    }

    // ---------- Serveurs ----------
    public static String restBaseUri() {
        return get("REST_BASE_URI", "http://localhost:8080/api/");
    }

    public static String soapAddress() {
        return get("SOAP_ADDRESS", "http://localhost:8081/ws/parking");
    }

    public static int tokenTtlMinutes() {
        return Integer.parseInt(get("TOKEN_TTL_MINUTES", "480"));
    }

    // ---------- Intelligence artificielle ----------
    public static Optional<String> geminiApiKey() {
        String key = get("GEMINI_API_KEY", "");
        return key.isBlank() ? Optional.empty() : Optional.of(key.trim());
    }

    public static String geminiModel() {
        return get("GEMINI_MODEL", "gemini-3.5-flash-lite");
    }

    // ---------- Module XML ----------
    /** Dossier contenant reservations.xml et reservation.xsd (dossier xml/ à la racine du projet). */
    public static Path xmlDirectory() {
        String configured = get("XML_DIR", System.getProperty("parksmart.xml.dir", ""));
        if (!configured.isBlank()) {
            return Path.of(configured).toAbsolutePath().normalize();
        }
        for (String candidate : List.of("xml", "../xml")) {
            Path p = Path.of(candidate);
            if (Files.exists(p.resolve("reservation.xsd"))) {
                return p.toAbsolutePath().normalize();
            }
        }
        return Path.of("xml").toAbsolutePath().normalize();
    }

    // ---------- Lecture générique ----------
    public static String get(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null) value = System.getenv(key);
        if (value == null) value = DOT_ENV.get(key);
        return value == null ? defaultValue : value;
    }

    /** Lecture très simple d'un fichier .env (CLE=valeur, lignes # ignorées) à la racine du projet. */
    private static Map<String, String> loadDotEnv() {
        Map<String, String> values = new HashMap<>();
        for (String candidate : List.of(".env", "../.env")) {
            Path path = Path.of(candidate);
            if (!Files.isRegularFile(path)) continue;
            try {
                for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#") || !trimmed.contains("=")) continue;
                    int idx = trimmed.indexOf('=');
                    String k = trimmed.substring(0, idx).trim();
                    String v = trimmed.substring(idx + 1).trim();
                    if (v.length() >= 2 && (v.startsWith("\"") && v.endsWith("\""))) {
                        v = v.substring(1, v.length() - 1);
                    }
                    values.putIfAbsent(k, v);
                }
            } catch (IOException e) {
                System.err.println("[config] Impossible de lire " + path + " : " + e.getMessage());
            }
            break;
        }
        return values;
    }
}
