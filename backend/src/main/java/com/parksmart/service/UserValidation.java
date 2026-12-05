package com.parksmart.service;

import java.util.List;
import java.util.regex.Pattern;

/** Règles de validation communes aux utilisateurs. */
final class UserValidation {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9 ]{8,15}$");

    private UserValidation() {
    }

    static void validateIdentity(String fullName, String email, String phone, List<String> errors) {
        if (fullName == null || fullName.trim().length() < 3) {
            errors.add("Le nom complet doit contenir au moins 3 caractères.");
        } else if (fullName.length() > 100) {
            errors.add("Le nom complet ne doit pas dépasser 100 caractères.");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            errors.add("Adresse e-mail invalide.");
        }
        if (phone != null && !phone.isBlank() && !PHONE.matcher(phone.trim()).matches()) {
            errors.add("Numéro de téléphone invalide (8 à 15 chiffres).");
        }
    }

    static void validatePassword(String password, List<String> errors) {
        if (password == null || password.length() < 8
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            errors.add("Le mot de passe doit contenir au moins 8 caractères, dont une lettre et un chiffre.");
        }
    }
}
