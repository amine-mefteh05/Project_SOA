package com.parksmart.xml;

import com.parksmart.model.Reservation;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TransactionManager;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;

import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Pont entre la base de données et le format XML d'échange :
 * les réservations MySQL sont converties en objets JAXB puis « marshallées » en XML.
 * Le schéma XSD est attaché au Marshaller : un document non conforme ne peut pas être produit.
 */
public class XmlExportService {

    private final TransactionManager tm;
    private final ReservationRepository reservations;
    private final XmlValidationService validation;
    private final JAXBContext context;

    public XmlExportService(TransactionManager tm, ReservationRepository reservations, XmlValidationService validation) {
        this.tm = tm;
        this.reservations = reservations;
        this.validation = validation;
        try {
            this.context = JAXBContext.newInstance(XmlReservations.class);
        } catch (JAXBException e) {
            throw new IllegalStateException("Initialisation JAXB impossible", e);
        }
    }

    /** Exporte toutes les réservations de la base au format XML validé par reservation.xsd. */
    public String exportAll() {
        List<XmlReservation> list = tm.inTransaction(() -> reservations.search(null, null, null).stream()
                .map(XmlExportService::toXml).toList());
        return marshal(new XmlReservations("ParkSmart AI - export base MySQL", LocalDateTime.now().withNano(0), list));
    }

    public String marshal(XmlReservations data) {
        try {
            Marshaller m = context.createMarshaller();
            m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
            m.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");
            m.setSchema(validation.getSchema()); // validation XSD pendant la génération
            StringWriter out = new StringWriter();
            m.marshal(data, out);
            return out.toString();
        } catch (JAXBException e) {
            throw new IllegalStateException("Export XML non conforme au schéma : " + rootMessage(e), e);
        }
    }

    /** Lecture d'un fichier XML en objets Java (unmarshalling JAXB avec validation XSD). */
    public XmlReservations unmarshal(Path xmlFile) {
        try {
            Unmarshaller u = context.createUnmarshaller();
            u.setSchema(validation.getSchema());
            return (XmlReservations) u.unmarshal(xmlFile.toFile());
        } catch (JAXBException e) {
            throw new IllegalArgumentException("Document XML invalide : " + rootMessage(e), e);
        }
    }

    public XmlReservations unmarshal(String xml) {
        try {
            Unmarshaller u = context.createUnmarshaller();
            u.setSchema(validation.getSchema());
            return (XmlReservations) u.unmarshal(new StringReader(xml));
        } catch (JAXBException e) {
            throw new IllegalArgumentException("Document XML invalide : " + rootMessage(e), e);
        }
    }

    static XmlReservation toXml(Reservation r) {
        return new XmlReservation(r.getReference(),
                String.format("CL%03d", r.getUser().getId()),
                r.getSpot().getParking().getCode(),
                String.format("PL%03d", r.getSpot().getId()),
                r.getVehiclePlate(),
                r.getStartTime(),
                r.getDurationHours(),
                r.getPrice(),
                r.getStatus().name());
    }

    private static String rootMessage(JAXBException e) {
        Throwable t = e.getLinkedException() != null ? e.getLinkedException() : e;
        while (t.getCause() != null && t.getCause() != t) t = t.getCause();
        return XmlValidationService.friendly(t.getMessage());
    }
}
