package com.parksmart.security;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Hachage des mots de passe avec BCrypt (sel aléatoire intégré, coût 10).
 * Le mot de passe en clair n'est jamais stocké ni journalisé.
 */
public final class PasswordHasher {

    private static final int COST = 10;

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(COST));
    }

    public static boolean matches(String rawPassword, String hash) {
        if (rawPassword == null || hash == null || !hash.startsWith("$2")) return false;
        try {
            return BCrypt.checkpw(rawPassword, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Outil en ligne de commande pour générer un hash (utilisé pour database/seed.sql). */
    public static void main(String[] args) {
        for (String pwd : args) {
            System.out.println(pwd + " -> " + hash(pwd));
        }
    }
}
