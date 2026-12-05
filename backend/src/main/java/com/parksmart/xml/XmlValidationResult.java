package com.parksmart.xml;

import java.util.List;

/** Résultat de la validation d'un document XML par rapport au schéma XSD. */
public record XmlValidationResult(String document, boolean valid, List<XmlError> errors) {

    /** Une erreur localisée dans le document (ligne / colonne) avec un message lisible. */
    public record XmlError(String severity, int line, int column, String message) {
        @Override
        public String toString() {
            return "[" + severity + "] ligne " + line + ", colonne " + column + " : " + message;
        }
    }
}
