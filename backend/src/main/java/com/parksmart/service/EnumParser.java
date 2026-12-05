package com.parksmart.service;

import com.parksmart.exception.BusinessValidationException;

import java.util.Arrays;
import java.util.Locale;

/** Conversion texte → enum avec un message d'erreur clair (400) en cas de valeur inconnue. */
public final class EnumParser {

    private EnumParser() {
    }

    public static <E extends Enum<E>> E parse(Class<E> type, String value, String fieldName) {
        if (value == null || value.isBlank()) return null;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessValidationException("Valeur invalide pour " + fieldName + " : '" + value
                    + "'. Valeurs possibles : " + Arrays.toString(type.getEnumConstants()));
        }
    }
}
