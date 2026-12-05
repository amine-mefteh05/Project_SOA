
package com.parksmart.rest;

// DTO : objets utilisés pour transférer les données
import com.parksmart.dto.ReservationDto;
import com.parksmart.dto.ReservationRequest;
import com.parksmart.dto.TicketDto;

// Sécurité et identification de l'utilisateur connecté
import com.parksmart.security.Secured;
import com.parksmart.security.UserPrincipal;

// Services contenant la logique métier
import com.parksmart.service.ReservationService;
import com.parksmart.service.TicketService;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import java.util.List;

/**
 * Resource REST responsable de la gestion des réservations.
 *
 * Toutes les opérations nécessitent une authentification.
 * DRIVER : accède uniquement à ses propres réservations.
 * ADMIN : peut consulter toutes les réservations.
 */
@Path("reservations") // URL de base : /api/reservations
@Secured // Protège toutes les méthodes de cette classe
@Produces(MediaType.APPLICATION_JSON) // Les réponses sont au format JSON
@Consumes(MediaType.APPLICATION_JSON) // Les requêtes reçues sont au format JSON
public class ReservationResource {

    // Injection du service qui gère les opérations sur les réservations
    @Inject
    private ReservationService reservationService;

    // Injection du service qui gère les tickets
    @Inject
    private TicketService ticketService;

    /**
     * GET /api/reservations
     *
     * ADMIN : consulte toutes les réservations avec des filtres.
     * DRIVER : consulte uniquement ses propres réservations.
     */
    @GET
    public List<ReservationDto> list(
            @Context SecurityContext sc,
            @QueryParam("userId") Long userId,
            @QueryParam("parkingId") Long parkingId,
            @QueryParam("status") String status) {

        // Récupérer l'utilisateur authentifié à partir du contexte de sécurité
        UserPrincipal p = RestSupport.principal(sc);

        // Si l'utilisateur est administrateur, il peut rechercher
        // les réservations de tous les utilisateurs
        if (p.isAdmin()) {
            return reservationService.search(userId, parkingId, status);
        }

        // Sinon, on force son propre identifiant pour empêcher
        // un conducteur de consulter les réservations des autres
        return reservationService.search(p.id(), parkingId, status);
    }

    /**
     * GET /api/reservations/me
     *
     * Retourne l'historique des réservations de l'utilisateur connecté.
     * Possibilité de filtrer par statut.
     */
    @GET
    @Path("me")
    public List<ReservationDto> mine(
            @Context SecurityContext sc,
            @QueryParam("status") String status) {

        // Identifier l'utilisateur connecté
        UserPrincipal p = RestSupport.principal(sc);

        // Rechercher uniquement ses réservations
        // null signifie qu'aucun filtre de parking n'est appliqué
        return reservationService.search(p.id(), null, status);
    }

    /**
     * GET /api/reservations/{id}
     *
     * Consulter les détails d'une réservation par son identifiant.
     */
    @GET
    @Path("{id}")
    public ReservationDto get(
            @Context SecurityContext sc,
            @PathParam("id") Long id) {

        // Transmettre l'utilisateur et l'identifiant au service
        // Le service vérifie les droits d'accès à la réservation
        return reservationService.get(RestSupport.principal(sc), id);
    }

    /**
     * POST /api/reservations
     *
     * Créer une nouvelle réservation.
     * 201 Created : création réussie.
     * 400 Bad Request : données invalides.
     * 409 Conflict : place déjà réservée.
     */
    @POST
    public Response create(
            @Context SecurityContext sc,
            ReservationRequest request,
            @Context UriInfo uri) {

        // Appeler le service pour effectuer la création
        ReservationDto created =
                reservationService.create(RestSupport.principal(sc), request);

        // Construire l'URL de la nouvelle réservation
        // Exemple : /api/reservations/15
        // Retourner HTTP 201 Created avec :
        // - l'en-tête Location contenant l'URL créée
        // - le corps JSON contenant la réservation
        return Response.created(
                uri.getAbsolutePathBuilder()
                        .path(String.valueOf(created.id()))
                        .build()
        ).entity(created).build();
    }

    /**
     * PUT /api/reservations/{id}
     *
     * Modifier une réservation existante.
     * Exemple : période, place ou immatriculation.
     */
    @PUT
    @Path("{id}")
    public ReservationDto update(
            @Context SecurityContext sc,
            @PathParam("id") Long id,
            ReservationRequest request) {

        // Transmettre l'utilisateur, l'identifiant et les nouvelles données
        // Le service applique les règles métier et vérifie les autorisations
        return reservationService.update(
                RestSupport.principal(sc), id, request);
    }

    /**
     * DELETE /api/reservations/{id}
     *
     * Annulation logique de la réservation.
     * La réservation n'est pas supprimée de la base de données :
     * son statut devient ANNULEE.
     *
     * 204 No Content : annulation réussie, sans corps de réponse.
     */
    @DELETE
    @Path("{id}")
    public Response delete(
            @Context SecurityContext sc,
            @PathParam("id") Long id) {

        // Demander au service d'annuler la réservation
        reservationService.cancel(RestSupport.principal(sc), id);

        // Retourner HTTP 204 : opération réussie sans contenu
        return Response.noContent().build();
    }

    /**
     * PUT /api/reservations/{id}/cancel
     *
     * Autre possibilité pour annuler une réservation.
     * Contrairement à DELETE, cette méthode retourne
     * la réservation mise à jour au format JSON (200 OK).
     */
    @PUT
    @Path("{id}/cancel")
    public ReservationDto cancel(
            @Context SecurityContext sc,
            @PathParam("id") Long id) {

        // Annuler et retourner la réservation avec son nouveau statut
        return reservationService.cancel(
                RestSupport.principal(sc), id);
    }

    /**
     * GET /api/reservations/{id}/ticket
     *
     * Récupérer le ticket associé à une réservation.
     */
    @GET
    @Path("{id}/ticket")
    public TicketDto ticket(
            @Context SecurityContext sc,
            @PathParam("id") Long id) {

        // Rechercher le ticket correspondant à la réservation
        // Le service vérifie également les droits d'accès
        return ticketService.getByReservation(
                RestSupport.principal(sc), id);
    }
}
