# -*- coding: utf-8 -*-
"""Captures de code livrées dans Captures_Code/ (extraits RÉELS, numéros de ligne réels)."""
import os, sys
from gfx import ROOT, annotated_capture

B = "backend/src/main/java/com/parksmart/"
F = "frontend/src/main/java/com/parksmart/ui/"


def package_tree():
    """Arborescence réelle des packages (générée depuis le disque)."""
    roles = {
        "ai": "assistant (Gemini + règles + garde-fou)", "config": "configuration (.env, JPA, contexte)",
        "dto": "objets JSON échangés par REST", "exception": "exceptions métier -> HTTP / SOAP Fault",
        "model": "entités JPA", "repository": "accès aux données (JPA, transactions)",
        "rest": "ressources REST (Jersey)", "rest/error": "erreurs JSON uniformes",
        "security": "BCrypt, jetons, filtre @Secured", "service": "couche métier (règles)",
        "soap": "service SOAP (contrat, implémentation, fault)", "soap/types": "types JAXB des messages",
        "xml": "XSD, XPath, JAXB",
        "controller": "écrans (conducteur, admin)", "service ": "clients REST + client SOAP (proxy)",
        "component": "composants graphiques", "navigation": "navigation", "model ": "modèles d'affichage",
        "util": "utilitaires",
    }
    out = ["backend/  (serveur : REST :8080 + SOAP :8081)", "  com.parksmart"]
    base = os.path.join(ROOT, B)
    for d in sorted(os.listdir(base)):
        p = os.path.join(base, d)
        if os.path.isdir(p):
            out.append(f"    {d + '/':<14}{roles.get(d, '')}")
            for sd in sorted(os.listdir(p)):
                if os.path.isdir(os.path.join(p, sd)):
                    out.append(f"      {sd + '/':<12}{roles.get(d + '/' + sd, '')}")
    out.append("frontend/  (client JavaFX : ne connaît que les URL des services)")
    out.append("  com.parksmart.ui")
    base = os.path.join(ROOT, F)
    for d in sorted(os.listdir(base)):
        if os.path.isdir(os.path.join(base, d)):
            key = d + " " if d in ("service", "model") else d
            out.append(f"    {d + '/':<14}{roles.get(key, '')}")
    out.append("    soap.generated/  proxy généré par wsimport (à la compilation)")
    return "\n".join(out) + "\n"


CAPTURES = [
    {"name": "01_architecture_packages", "file": "packages.txt", "plain": None, "ranges": None,
     "title": "01 · Organisation des packages",
     "subtitle": "Arborescence réelle de backend/ et frontend/ : une responsabilité par package",
     "notes": []},
    {"name": "02_document_xml", "file": "xml/reservations.xml", "ranges": [(8, 18)],
     "title": "02 · Document XML", "subtitle": "xml/reservations.xml : 10 réservations (extrait)",
     "notes": [(8, "Élément racine <reservations> avec attributs source et generatedAt."),
               (9, "Chaque <reservation> porte un attribut id obligatoire (format RES + chiffres)."),
               ((14, 16), "Durée, prix (attribut devise) et statut : les champs contrôlés par le XSD.")]},
    {"name": "03_schema_xsd", "file": "xml/reservation.xsd", "ranges": [(10, 16), (42, 46), (74, 79), (106, 113)],
     "title": "03 · Schéma XSD", "subtitle": "xml/reservation.xsd : le contrat des données",
     "notes": [((12, 14), "xs:unique : deux réservations ne peuvent pas avoir le même identifiant."),
               (44, "xs:pattern : l'identifiant doit respecter RES[0-9]{3,6}."),
               ((76, 77), "Durée : entier positif, au plus 72 heures."),
               ((108, 111), "Statut : énumération fermée (EN_ATTENTE, CONFIRMEE, ANNULEE, TERMINEE).")]},
    {"name": "04_validation_jaxp", "file": B + "xml/XmlValidationService.java", "ranges": [(33, 38), (64, 66), (81, 83)],
     "title": "04 · Validation XML / XSD (JAXP)",
     "subtitle": "Même démarche qu'au TP1 : SchemaFactory -> Schema -> Validator",
     "notes": [(34, "SchemaFactory pour le langage W3C XML Schema."),
               (38, "Compilation du schéma reservation.xsd."),
               (66, "Un Validator par validation ; un ErrorHandler collecte toutes les erreurs (ligne, colonne)."),
               (82, "Validation du document : 12 erreurs détectées sur reservations-invalid.xml.")]},
    {"name": "05_requetes_xpath", "file": B + "xml/XPathReservationService.java", "ranges": [(33, 33), (50, 55), (63, 74), (87, 90)],
     "title": "05 · Requêtes XPath", "subtitle": "XPathReservationService.java : interrogation du document XML",
     "notes": [(33, "XPathFactory -> XPath (API JAXP, comme au TP1)."),
               (55, "//reservation[@id='RES001'] : recherche par identifiant."),
               (68, "//reservation[statut='CONFIRMEE'] : 5 résultats."),
               (73, "//reservation[duree > 2] : 6 résultats."),
               (89, "sum(//reservation[statut='CONFIRMEE']/prix) = 37.88 TND.")]},
    {"name": "06_contrat_soap_annotations", "file": B + "soap/ParkingSoapService.java", "ranges": [(21, 46)],
     "title": "06 · Contrat SOAP et annotations", "subtitle": "ParkingSoapService.java : interface SEI, source du WSDL",
     "notes": [(21, "@WebService : l'interface devient le portType du WSDL (namespace du service)."),
               (22, "Style document / literal."),
               (29, "@WebMethod : chaque méthode devient une opération (3 opérations)."),
               (32, "@WebParam : nom de l'élément XML du message d'entrée ; throws ReservationFault -> <fault>.")]},
    {"name": "07_publication_endpoint", "file": B + "soap/SoapServer.java", "ranges": [(27, 33)],
     "title": "07 · Publication du service", "subtitle": "SoapServer.java : Endpoint (comme ServeurJWS au TP2)",
     "notes": [(28, "Endpoint.create : l'implémentation annotée devient un point d'accès SOAP."),
               (31, "publish : le WSDL est généré et servi à http://localhost:8081/ws/parking?wsdl")]},
    {"name": "08_conversion_jaxb", "file": B + "soap/types/ReservationRequest.java", "ranges": [(14, 27)],
     "title": "08 · Conversion JAXB (Java <-> XML)", "subtitle": "ReservationRequest.java : type du message validateReservation",
     "notes": [(15, "@XmlType : nom du type XSD et ordre des éléments."),
               (19, "@XmlElement(required = true) : l'élément est obligatoire dans le schéma."),
               ((22, 23), "Adaptateur : LocalDateTime <-> xs:dateTime.")]},
    {"name": "09_schema_genere_wsdl", "file": "frontend/src/main/wsdl/ParkingService_schema1.xsd", "ranges": [(23, 31)],
     "title": "09 · Type XSD généré par JAX-WS", "subtitle": "ParkingService_schema1.xsd (copie versionnée, entrée de wsimport)",
     "notes": [(23, "La classe JAXB ReservationRequest devient le complexType reservationRequest."),
               (27, "startTime est typé xs:dateTime grâce à l'adaptateur JAXB.")]},
    {"name": "10_wsdl", "file": "frontend/src/main/wsdl/ParkingService.wsdl", "ranges": [(28, 44), (84, 87)], "cols": 92,
     "title": "10 · WSDL", "subtitle": "ParkingService.wsdl : contrat publié (lignes longues tronquées par …)",
     "notes": [(28, "portType : les 3 opérations issues de l'interface Java."),
               (32, "<fault> : ReservationFault déclaré pour chaque opération."),
               (84, "service / port : adresse réelle http://localhost:8081/ws/parking.")]},
    {"name": "11_client_soap_proxy", "file": F + "service/SoapReservationClient.java", "ranges": [(38, 61)],
     "title": "11 · Client SOAP et proxy", "subtitle": "SoapReservationClient.java : utilise le proxy généré par wsimport",
     "notes": [(41, "ParkingService (généré) lit le WSDL."),
               (42, "getParkingServicePort() : renvoie le proxy (stub) qui implémente l'interface."),
               (56, "port.calculatePrice(...) : appel local en apparence, enveloppe SOAP en réalité."),
               (59, "ReservationFault : le SOAP Fault redevient une exception Java typée.")]},
    {"name": "12_soap_fault", "file": B + "soap/ReservationFault.java", "ranges": [(11, 29)],
     "title": "12 · SOAP Fault personnalisé", "subtitle": "ReservationFault.java",
     "notes": [(11, "@WebFault : l'exception est déclarée dans le WSDL."),
               (27, "getFaultInfo : code + message envoyés dans <detail> (ex. RESERVATION_NOT_CONFIRMED).")]},
    {"name": "13_ressource_rest", "file": B + "rest/ParkingResource.java", "ranges": [(33, 46)],
     "title": "13 · Ressource REST", "subtitle": "ParkingResource.java : URI /api/parkings (Jersey, comme au TP3)",
     "notes": [(33, "@Path : l'URI de la ressource."),
               ((34, 35), "@Produces / @Consumes : représentation JSON."),
               (42, "@GET + @QueryParam : lecture filtrée (ville, zone, texte).")]},
    {"name": "14_crud_rest", "file": B + "rest/ParkingResource.java", "ranges": [(81, 102)],
     "title": "14 · CRUD REST et codes HTTP", "subtitle": "ParkingResource.java : création, modification, suppression",
     "notes": [(81, "POST : création -> 201 Created + en-tête Location."),
               (82, "@Secured(Role.ADMIN) : sinon 401 / 403."),
               (89, "PUT /parkings/{id} : modification -> 200."),
               (96, "DELETE /parkings/{id} -> 204 No Content (409 si un historique existe).")]},
    {"name": "15_entites_relations", "file": B + "model/Reservation.java", "ranges": [(27, 29), (39, 45), (73, 80)],
     "title": "15 · Entités JPA et relations", "subtitle": "Reservation.java (table reservation)",
     "notes": [(27, "@Entity : la classe est associée à la table reservation."),
               ((39, 40), "N-1 vers users (user_id)."),
               ((43, 44), "N-1 vers parking_spot (spot_id)."),
               (74, "@Version : verrouillage optimiste."),
               (79, "1-1 avec ticket.")]},
    {"name": "16_reservation_concurrence", "file": B + "service/ReservationService.java", "ranges": [(67, 80)],
     "title": "16 · Réservation et concurrence", "subtitle": "ReservationService.create : transaction + verrou + chevauchements",
     "notes": [(67, "Une seule transaction pour toute la création."),
               ((72, 73), "findByIdForUpdate : PESSIMISTIC_WRITE (SELECT … FOR UPDATE)."),
               ((78, 79), "Chevauchement -> ConflictException -> HTTP 409.")]},
    {"name": "17_integration_gemini", "file": B + "ai/AssistantService.java", "ranges": [(24, 32)],
     "title": "17 · Intégration de Gemini", "subtitle": "AssistantService.java : rôle exact de l'IA",
     "notes": [(27, "Gemini extrait les critères (sinon : règles simples)."),
               (28, "Les parkings disponibles viennent de ParkingService (MySQL)."),
               (29, "La rédaction de Gemini est vérifiée par AnswerGuard."),
               (32, "Gemini ne produit jamais la liste, les prix ou les disponibilités.")]},
]


def build(outdir):
    os.makedirs(outdir, exist_ok=True)
    for c in CAPTURES:
        if c["name"].startswith("01_"):
            txt = package_tree()
            c["plain"] = txt
            c["ranges"] = [(1, txt.count("\n"))]
            c["notes"] = [(1, "Le backend sépare contrat (rest, soap), règles (service) et données (repository, model)."),
                          (c["ranges"][0][1], "Le proxy SOAP est généré depuis le WSDL : le client ne dépend que du contrat.")]
        annotated_capture(c, os.path.join(outdir, c["name"] + ".png"))
        print("capture", c["name"])


if __name__ == "__main__":
    build(sys.argv[1])
