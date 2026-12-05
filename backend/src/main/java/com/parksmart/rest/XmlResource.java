package com.parksmart.rest;

import com.parksmart.config.ApplicationContext;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.exception.ResourceNotFoundException;
import com.parksmart.model.Role;
import com.parksmart.security.Secured;
import com.parksmart.xml.XPathReservationService;
import com.parksmart.xml.XmlReservation;
import com.parksmart.xml.XmlValidationResult;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Module XML exposé à l'administrateur : validation XSD, requêtes XPath, export JAXB. */
@Path("xml")
@Secured(Role.ADMIN)
public class XmlResource {

    @Inject
    private ApplicationContext ctx;

    /** Valide xml/reservations.xml (ou reservations-invalid.xml avec ?file=invalid). */
    @GET
    @Path("validate")
    @Produces(MediaType.APPLICATION_JSON)
    public XmlValidationResult validateFile(@QueryParam("file") String file) {
        String name = "invalid".equalsIgnoreCase(file) ? "reservations-invalid.xml" : "reservations.xml";
        return ctx.xmlValidationService.validate(ctx.xmlDirectory.resolve(name));
    }

    /** Valide un document XML envoyé dans le corps de la requête (Content-Type: application/xml). */
    @POST
    @Path("validate")
    @Consumes({MediaType.APPLICATION_XML, MediaType.TEXT_XML, MediaType.TEXT_PLAIN})
    @Produces(MediaType.APPLICATION_JSON)
    public XmlValidationResult validateBody(String xml) {
        return ctx.xmlValidationService.validateContent(xml, "document envoyé");
    }

    /** Requêtes XPath : ?id=RES001 | ?statut=CONFIRMEE | ?minDuree=2 (sans paramètre : toutes). */
    @GET
    @Path("reservations")
    @Produces(MediaType.APPLICATION_JSON)
    public Map<String, Object> query(@QueryParam("id") String id, @QueryParam("statut") String statut,
                                     @QueryParam("minDuree") Integer minDuree) {
        XPathReservationService xp = ctx.xpathService();
        String expression;
        List<XmlReservation> result;
        try {
            if (id != null) {
                expression = "//reservation[@id='" + id + "']";
                result = xp.findById(id).map(List::of)
                        .orElseThrow(() -> new ResourceNotFoundException("Réservation XML", id));
            } else if (statut != null) {
                expression = "//reservation[statut='" + statut + "']";
                result = xp.findByStatus(statut.toUpperCase());
            } else if (minDuree != null) {
                expression = "//reservation[duree > " + minDuree + "]";
                result = xp.findLongerThan(minDuree);
            } else {
                expression = "//reservation";
                result = xp.findAll();
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessValidationException(e.getMessage());
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("xpath", expression);
        m.put("count", result.size());
        m.put("results", result);
        m.put("totalInDocument", xp.count());
        m.put("confirmedRevenue", xp.confirmedRevenue());
        return m;
    }

    /** Export des réservations MySQL au format XML (JAXB) validé par reservation.xsd. */
    @GET
    @Path("export")
    @Produces(MediaType.APPLICATION_XML)
    public String export() {
        return ctx.xmlExportService.exportAll();
    }
}
