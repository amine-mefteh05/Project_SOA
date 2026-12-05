package com.parksmart.xml;

import com.parksmart.config.AppConfig;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests du module XML : validation XSD (JAXP), requêtes XPath, JAXB. */
class XmlModuleTest {

    private final Path dir = AppConfig.xmlDirectory();
    private final XmlValidationService validation = new XmlValidationService(dir.resolve("reservation.xsd"));
    private final XPathReservationService xpath = new XPathReservationService(dir.resolve("reservations.xml"));

    @Test
    void documentValideSelonLeXsd() {
        XmlValidationResult r = validation.validate(dir.resolve("reservations.xml"));
        assertTrue(r.valid(), () -> "Erreurs inattendues : " + r.errors());
        assertTrue(r.errors().isEmpty());
    }

    @Test
    void documentInvalideDetecteAvecToutesLesErreurs() {
        XmlValidationResult r = validation.validate(dir.resolve("reservations-invalid.xml"));
        assertFalse(r.valid());
        r.errors().forEach(e -> System.out.println("  " + e));
        // id trop court, statut inconnu, parkingId manquant, durée négative, prix à 3 décimales, id dupliqué
        assertTrue(r.errors().size() >= 6, "au moins 6 erreurs attendues, obtenu " + r.errors().size());
        assertTrue(r.errors().stream().allMatch(e -> e.line() > 0), "chaque erreur est localisée par sa ligne");
    }

    @Test
    void xmlMalFormeRefuse() {
        XmlValidationResult r = validation.validateContent("<reservations><reservation>", "tronqué");
        assertFalse(r.valid());
    }

    @Test
    void xpathParIdentifiant() {
        XmlReservation r = xpath.findById("RES001").orElseThrow();
        assertEquals("CL001", r.getClientId());
        assertEquals("PARK001", r.getParkingId());
        assertEquals("PL015", r.getPlaceId());
        assertEquals(2, r.getDuree());
        assertEquals(new BigDecimal("5.00"), r.getPrix());
        assertEquals(LocalDateTime.of(2026, 12, 3, 10, 0), r.getDateDebut());
        assertTrue(xpath.findById("RES999").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> xpath.findById("RES001' or '1'='1"));
    }

    @Test
    void xpathReservationsConfirmees() {
        List<String> ids = xpath.findConfirmed().stream().map(XmlReservation::getId).toList();
        assertEquals(List.of("RES001", "RES002", "RES006", "RES008", "RES010"), ids);
    }

    @Test
    void xpathDureeSuperieureA2Heures() {
        List<String> ids = xpath.findLongerThan(2).stream().map(XmlReservation::getId).toList();
        assertEquals(List.of("RES002", "RES004", "RES006", "RES007", "RES009", "RES010"), ids);
    }

    @Test
    void xpathFonctionsAgregation() {
        assertEquals(10, xpath.count());
        assertEquals(new BigDecimal("37.88"), xpath.confirmedRevenue());
        assertEquals(List.of("RES001", "RES006", "RES007"), xpath.idsForParking("PARK001"));
    }

    @Test
    void jaxbUnmarshalPuisMarshalValide() {
        XmlExportService jaxb = new XmlExportService(null, null, validation);
        XmlReservations doc = jaxb.unmarshal(dir.resolve("reservations.xml"));
        assertEquals(10, doc.getReservations().size());
        String xml = jaxb.marshal(doc);
        assertTrue(validation.validateContent(xml, "re-généré").valid(), "le XML produit par JAXB respecte le XSD");
    }

    @Test
    void jaxbRefuseUnObjetNonConforme() {
        XmlExportService jaxb = new XmlExportService(null, null, validation);
        XmlReservation bad = new XmlReservation("BAD1", "CL001", "PARK001", "PL001", null,
                LocalDateTime.of(2026, 12, 5, 10, 0), 2, new BigDecimal("5.00"), "CONFIRMEE");
        assertThrows(IllegalStateException.class,
                () -> jaxb.marshal(new XmlReservations("test", null, List.of(bad))));
    }
}
