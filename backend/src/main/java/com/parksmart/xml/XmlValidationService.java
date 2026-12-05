package com.parksmart.xml;

import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.transform.Source;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Validation d'un document XML par rapport à reservation.xsd avec l'API JAXP
 * ({@link SchemaFactory} → {@link Schema} → {@link Validator}).
 * <p>
 * Toutes les erreurs sont collectées (et pas seulement la première) grâce à un ErrorHandler personnalisé.

 Elle utilise JAXP pour :
 1. Charger le fichier XML.
 2. Charger le schéma XSD.
 3. Vérifier la conformité.
 4. Détecter les erreurs.
 5. Retourner les erreurs avec leurs lignes et colonnes.
 JAXP = Java API for XML Processing.

 Elle permet de traiter, parser et valider des documents XML.*/
public class XmlValidationService {

    private final Schema schema;
    private final Path xsdPath;

    public XmlValidationService(Path xsdPath) {
        this.xsdPath = xsdPath;
        try {
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            // Sécurité : interdit le chargement de ressources externes (protection XXE)
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "file");
            this.schema = factory.newSchema(xsdPath.toFile());
        } catch (SAXException e) {
            throw new IllegalStateException("Schéma XSD invalide : " + xsdPath + " (" + e.getMessage() + ")", e);
        }
    }

    public Schema getSchema() {
        return schema;
    }

    public Path getXsdPath() {
        return xsdPath;
    }

    public XmlValidationResult validate(Path xmlFile) {
        if (!Files.isRegularFile(xmlFile)) {
            return new XmlValidationResult(xmlFile.toString(), false,
                    List.of(new XmlValidationResult.XmlError("FATAL", 0, 0, "Fichier introuvable : " + xmlFile)));
        }
        return validate(new StreamSource(xmlFile.toFile()), xmlFile.getFileName().toString());
    }

    public XmlValidationResult validateContent(String xmlContent, String name) {
        return validate(new StreamSource(new StringReader(xmlContent == null ? "" : xmlContent)), name);
    }

    private XmlValidationResult validate(Source source, String name) {
        List<XmlValidationResult.XmlError> errors = new ArrayList<>();
        Validator validator = schema.newValidator();
        try {
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        } catch (SAXException ignored) {
            // propriété non supportée par l'implémentation : sans incidence sur la validation
        }
        validator.setErrorHandler(new ErrorHandler() {
            @Override public void warning(SAXParseException e) { errors.add(toError("AVERTISSEMENT", e)); }
            @Override public void error(SAXParseException e) { errors.add(toError("ERREUR", e)); }
            @Override public void fatalError(SAXParseException e) throws SAXException {
                errors.add(toError("FATALE", e));
                throw e; // XML mal formé : impossible de continuer
            }
        });
        try {
            validator.validate(source);
        } catch (SAXException e) {
            if (errors.isEmpty()) errors.add(new XmlValidationResult.XmlError("FATALE", 0, 0, e.getMessage()));
        } catch (IOException e) {
            errors.add(new XmlValidationResult.XmlError("FATALE", 0, 0, "Lecture impossible : " + e.getMessage()));
        }
        boolean valid = errors.stream().noneMatch(err -> !err.severity().equals("AVERTISSEMENT"));
        return new XmlValidationResult(name, valid, List.copyOf(errors));
    }

    private static XmlValidationResult.XmlError toError(String severity, SAXParseException e) {
        return new XmlValidationResult.XmlError(severity, e.getLineNumber(), e.getColumnNumber(), friendly(e.getMessage()));
    }

    /** Retire le préfixe technique « cvc-xxx: » des messages Xerces pour un affichage plus lisible. */
    static String friendly(String message) {
        if (message == null) return "Erreur inconnue";
        // « cvc-pattern-valid: » (anglais) ou « cvc-pattern-valid : » (messages localisés en français)
        return message.replaceFirst("^cvc-[a-zA-Z0-9.\\-]+\\s*:\\s*", "");
    }
}
