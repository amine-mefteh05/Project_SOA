package com.parksmart.xml;

import com.parksmart.config.AppConfig;

import java.nio.file.Path;
import java.util.List;

/**
 * Démonstration console du module XML (à montrer dans la vidéo) :
 * <ol>
 *   <li>validation de reservations.xml avec reservation.xsd (JAXP) ;</li>
 *   <li>validation d'un document volontairement invalide ;</li>
 *   <li>requêtes XPath ;</li>
 *   <li>lecture JAXB (unmarshalling) du document en objets Java.</li>
 * </ol>
 * Lancement : {@code mvn -q -pl backend exec:java -Dexec.mainClass=com.parksmart.xml.XmlDemo}
 */
public final class XmlDemo {

    private XmlDemo() {
    }

    public static void main(String[] args) {
        Path dir = AppConfig.xmlDirectory();
        Path xsd = dir.resolve("reservation.xsd");
        Path valid = dir.resolve("reservations.xml");
        Path invalid = dir.resolve("reservations-invalid.xml");

        title("1. VALIDATION XSD (JAXP) - document valide");
        XmlValidationService validation = new XmlValidationService(xsd);
        print(validation.validate(valid));

        title("2. VALIDATION XSD (JAXP) - document invalide");
        print(validation.validate(invalid));

        XPathReservationService xp = new XPathReservationService(valid);
        title("3. XPATH //reservation[@id='RES001']");
        xp.findById("RES001").ifPresentOrElse(r -> System.out.println("  " + r),
                () -> System.out.println("  (aucun résultat)"));

        title("4. XPATH //reservation[statut='CONFIRMEE']");
        printList(xp.findConfirmed());

        title("5. XPATH //reservation[duree > 2]");
        printList(xp.findLongerThan(2));

        title("6. XPATH - fonctions d'agrégation");
        System.out.println("  count(//reservation)                        = " + xp.count());
        System.out.println("  sum(//reservation[statut='CONFIRMEE']/prix) = " + xp.confirmedRevenue() + " TND");
        System.out.println("  //reservation[parkingId='PARK001']/@id      = " + xp.idsForParking("PARK001"));

        title("7. JAXB - unmarshalling validé du document en objets Java");
        XmlExportService jaxb = new XmlExportService(null, null, validation);
        XmlReservations doc = jaxb.unmarshal(valid);
        System.out.println("  source = " + doc.getSource() + ", generatedAt = " + doc.getGeneratedAt()
                + ", " + doc.getReservations().size() + " réservation(s) chargée(s)");
        System.out.println();
    }

    private static void title(String t) {
        System.out.println();
        System.out.println("=== " + t + " " + "=".repeat(Math.max(3, 70 - t.length())));
    }

    private static void print(XmlValidationResult r) {
        System.out.println("  Document : " + r.document() + " -> " + (r.valid() ? "VALIDE ✔" : "INVALIDE ✘ ("
                + r.errors().size() + " erreur(s))"));
        r.errors().forEach(e -> System.out.println("    " + e));
    }

    private static void printList(List<XmlReservation> list) {
        System.out.println("  " + list.size() + " résultat(s)");
        list.forEach(r -> System.out.println("  " + r));
    }
}
