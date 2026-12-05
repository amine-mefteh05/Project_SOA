package com.parksmart.xml;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Requêtes XPath (API JAXP javax.xml.xpath) sur le fichier reservations.xml.
 * Le document est chargé en DOM, puis interrogé avec des expressions XPath.
 */
public class XPathReservationService {

    private static final Pattern RESERVATION_ID = Pattern.compile("RES[0-9]{3,6}");
    private static final List<String> STATUSES = List.of("EN_ATTENTE", "CONFIRMEE", "ANNULEE", "TERMINEE");

    private final Document document;
    private final XPath xpath = XPathFactory.newInstance().newXPath();

    public XPathReservationService(Path xmlFile) {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // anti-XXE
            dbf.setNamespaceAware(false);
            DocumentBuilder builder = dbf.newDocumentBuilder();
            this.document = builder.parse(xmlFile.toFile());
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de charger " + xmlFile + " : " + e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------- Requêtes demandées

    /** {@code //reservation[@id='RES001']} */
    public Optional<XmlReservation> findById(String id) {
        if (id == null || !RESERVATION_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Identifiant invalide (format attendu RES000) : " + id);
        }
        return query("//reservation[@id='" + id + "']").stream().findFirst();
    }

    /** {@code //reservation[statut='CONFIRMEE']} */
    public List<XmlReservation> findConfirmed() {
        return findByStatus("CONFIRMEE");
    }

    /** {@code //reservation[statut='...']} */
    public List<XmlReservation> findByStatus(String status) {
        if (!STATUSES.contains(status)) {
            throw new IllegalArgumentException("Statut inconnu : " + status + " (valeurs : " + STATUSES + ")");
        }
        return query("//reservation[statut='" + status + "']");
    }

    /** {@code //reservation[duree > 2]} */
    public List<XmlReservation> findLongerThan(int hours) {
        return query("//reservation[duree > " + hours + "]");
    }

    public List<XmlReservation> findAll() {
        return query("//reservation");
    }

    // ---------------------------------------------------------------- Requêtes complémentaires

    /** {@code count(//reservation)} */
    public int count() {
        return ((Double) evaluate("count(//reservation)", XPathConstants.NUMBER)).intValue();
    }

    /** {@code sum(//reservation[statut='CONFIRMEE']/prix)} : chiffre d'affaires confirmé. */
    public BigDecimal confirmedRevenue() {
        Double sum = (Double) evaluate("sum(//reservation[statut='CONFIRMEE']/prix)", XPathConstants.NUMBER);
        return BigDecimal.valueOf(sum).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /** {@code //reservation[parkingId='PARK001']/@id} */
    public List<String> idsForParking(String parkingCode) {
        if (!parkingCode.matches("PARK[0-9]{3}")) throw new IllegalArgumentException("Code parking invalide");
        NodeList nodes = (NodeList) evaluate("//reservation[parkingId='" + parkingCode + "']/@id", XPathConstants.NODESET);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) ids.add(nodes.item(i).getNodeValue());
        return ids;
    }

    /** Exécute une expression XPath qui renvoie des éléments {@code <reservation>}. */
    public List<XmlReservation> query(String expression) {
        NodeList nodes = (NodeList) evaluate(expression, XPathConstants.NODESET);
        List<XmlReservation> result = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node instanceof Element e && "reservation".equals(e.getTagName())) {
                result.add(toReservation(e));
            }
        }
        return result;
    }

    private Object evaluate(String expression, javax.xml.namespace.QName type) {
        try {
            return xpath.evaluate(expression, document, type);
        } catch (XPathExpressionException e) {
            throw new IllegalArgumentException("Expression XPath invalide : " + expression, e);
        }
    }

    private static XmlReservation toReservation(Element e) {
        return new XmlReservation(
                e.getAttribute("id"),
                text(e, "clientId"),
                text(e, "parkingId"),
                text(e, "placeId"),
                text(e, "vehicule"),
                LocalDateTime.parse(text(e, "dateDebut")),
                Integer.parseInt(text(e, "duree")),
                new BigDecimal(text(e, "prix")),
                text(e, "statut"));
    }

    private static String text(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() == 0 ? null : list.item(0).getTextContent().trim();
    }
}
