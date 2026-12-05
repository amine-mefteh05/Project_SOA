package com.parksmart.config;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

/**
 * Création de l'EntityManagerFactory JPA (Hibernate) à partir de META-INF/persistence.xml.
 * Les paramètres de connexion sont injectés depuis {@link AppConfig} : aucun mot de passe dans le XML.
 */
public final class PersistenceConfig {

    public static final String PERSISTENCE_UNIT = "parksmartPU";

    private PersistenceConfig() {
    }

    /** Connexion à MySQL avec la configuration de l'application. */
    public static EntityManagerFactory createMySqlEntityManagerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put("jakarta.persistence.jdbc.url", AppConfig.dbUrl());
        props.put("jakarta.persistence.jdbc.user", AppConfig.dbUser());
        props.put("jakarta.persistence.jdbc.password", AppConfig.dbPassword());
        props.put("hibernate.hbm2ddl.auto", AppConfig.dbSchemaMode());
        return create(props);
    }

    /** Création avec des propriétés personnalisées (utilisé par les tests avec H2 en mémoire). */
    public static EntityManagerFactory create(Map<String, Object> overrides) {
        return Persistence.createEntityManagerFactory(PERSISTENCE_UNIT, overrides);
    }
}
