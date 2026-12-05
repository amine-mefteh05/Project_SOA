# -*- coding: utf-8 -*-
"""
Rapport technique ParkSmart AI (version restructurée, centrée sur l'implémentation réelle).
  python build_rapport.py [chrome.exe]  -> rapport.html, ../Annexes_Code.md, ../Compte_Rendu_ParkSmart_AI.pdf
  python html2docx.py rapport.html ../Compte_Rendu_ParkSmart_AI.docx
Base : ancien rapport (documentation/report/Rapport_ParkSmartAI), affirmations vérifiées dans le code.
"""
import json, os, subprocess, sys
import xml.dom.minidom as minidom
from rapport_lib import *
import rapport_lib as L

FIGD = os.path.join(HERE, "..", "figures")
D = []

soap_req = open(os.path.join(FIGD, "soap_calculatePrice_request.xml"), encoding="utf-8").read().strip()
soap_resp = open(os.path.join(FIGD, "soap_calculatePrice_response.xml"), encoding="utf-8").read().strip()
rest_quote = json.load(open(os.path.join(FIGD, "rest_quote_response.json"), encoding="utf-8"))
resa = json.load(open(os.path.join(FIGD, "rest_reservation_exchange.json"), encoding="utf-8"))


def xml_console(title, x, keep=None):
    out = minidom.parseString(x.encode("utf-8")).toprettyxml(indent="  ")
    lines = [l for l in out.splitlines() if l.strip() and not l.startswith("<?xml")]
    if keep:
        lines = [l for l in lines if any(k in l for k in keep)]
    return console(title, [(l, "#D4D4D4") for l in lines])


def json_console(title, obj, keys=None, color="#D4D4D4"):
    if keys:
        obj = {k: obj[k] for k in keys if k in obj}
    return console(title, [(l, color) for l in json.dumps(obj, ensure_ascii=False, indent=2).splitlines()])


def note_capture(t):
    return f'<p class="cap"><i>Capture suggérée : {t}</i></p>'


# ================================================================== PAGE DE GARDE
D.append("""<div class="cover">
<table class="cvhead" width="100%" cellspacing="0"><col width="16%"><col width="56%"><col width="28%">
<tr><td valign="middle"><p class="img" style="text-align:left"><img src="../figures/cover/logo_fss.png" width="96"></p></td>
<td valign="middle"><p class="cv-inst"><b>Université de Sfax</b></p><p class="cv-inst"><b>Faculté des Sciences de Sfax</b></p>
<p class="cv-inst2">Département d'Informatique et des Communications</p></td>
<td valign="middle"><p class="cv-right">Année universitaire</p><p class="cv-right"><b>2026 – 2027</b></p><p class="cv-right">Licence LSI 3</p></td></tr></table>
<p class="cv-rule">&nbsp;</p>
<p class="cv-lbl">RAPPORT DE MINI-PROJET</p>
<p class="cv-mod">Architecture SOA et services web</p>
<p class="img cv-logo"><img src="../figures/cover/logo_parksmart.png" width="112"></p>
<table class="cvband" width="100%" cellspacing="0"><tr><td style="background:#14243A">
<p class="cv-title">ParkSmart AI</p><p class="cv-sub">Smart Parking Management System</p></td></tr></table>
<p class="cv-desc">Application de gestion et de réservation de parkings fondée sur une architecture orientée services :
services web REST et SOAP, traitement XML et persistance MySQL, avec un assistant intelligent Gemini.</p>
<table class="cvteam" width="100%" cellspacing="0"><col width="50%"><col width="50%">
<tr><th>Réalisé par</th><th>Encadré par</th></tr>
<tr><td valign="top"><p class="cv-name">Amine Mefteh</p><p class="cv-name">Chedi Dammak</p><p class="cv-name">Mohamed Amine Amri</p></td>
<td valign="top"><p class="cv-name">Amel Zayeni</p><p class="cv-role">responsable du cours</p>
<p class="cv-name">Neder Ben Mohamed</p><p class="cv-role">responsable des TP</p></td></tr></table>
<p class="cv-date">Décembre 2026</p></div>""")
D.append(br())
D.append(h1("Sommaire"))
D.append(ol("Présentation de ParkSmart AI et problématique", "Besoins et fonctionnalités",
            "Architecture et séparation des responsabilités", "Services web REST et SOAP",
            "Données : MySQL, JPA et Hibernate", "Traitement XML : XML, XSD, XPath et JAXP",
            "JAXB, JAX-WS et WSDL", "Scénarios fonctionnels de bout en bout", "Tests et validation",
            "Conclusion et perspectives"))
D.append(p("Les extraits de code sont lus dans le dépôt (numéros de ligne réels, lignes importantes surlignées en bleu ; "
           "« ⋮ » sépare deux passages d'un même fichier). Les échanges REST et SOAP présentés sont des réponses réelles du "
           "serveur, capturées le 5 décembre 2026. Les chemins " + C("backend/…") + " désignent "
           + C("backend/src/main/java/com/parksmart/") + " et " + C("frontend/…") + " désigne " + C("frontend/src/main/java/com/parksmart/ui/") + "."))

# ================================================================== 1
D.append(br())
D.append(h1("1. Présentation de ParkSmart AI et problématique"))
D.append(p("Le stationnement en centre-ville fait perdre du temps : le conducteur ignore où se trouvent les places libres, "
           "combien coûtera son stationnement et s'il trouvera encore une place à son arrivée. Le gestionnaire, lui, manque "
           "d'outils pour suivre l'occupation et les revenus.",
           "<b>Problématique.</b> Comment permettre à un conducteur de trouver et de réserver une place disponible au bon prix, "
           "tout en garantissant qu'une même place ne sera jamais vendue deux fois, et en exposant ces fonctionnalités sous forme "
           "de services réutilisables par n'importe quel client ?",
           "<b>ParkSmart AI</b> répond par une architecture orientée services : un serveur Java expose un service <b>REST</b> "
           "(port 8080) et un service <b>SOAP</b> (port 8081) qui partagent la même couche métier et la même base <b>MySQL</b> ; "
           "un client <b>JavaFX</b> consomme ces deux services. Un module XML (XSD, XPath) et un assistant en langage naturel "
           "(Gemini) complètent l'ensemble."))
D.append(table(["Difficulté", "Réponse de ParkSmart AI"],
               [["Cohérence : deux conducteurs peuvent réserver la même place au même instant", "contrôle côté serveur, dans une transaction, avec un verrou sur la place"],
                ["Interopérabilité : certaines opérations exigent un contrat formel et des erreurs typées", "SOAP pour le prix, la validation et le ticket ; REST pour la gestion des ressources"],
                ["Échange de données contrôlé", "documents XML validés par un schéma XSD"],
                ["Ergonomie : s'exprimer naturellement sans que l'assistant invente des places ou des prix", "Gemini comprend la demande ; les données viennent toujours de MySQL"]], [48, 52]))

# ================================================================== 2
D.append(h1("2. Besoins et fonctionnalités"))
D.append(fig("../figures/cas_utilisation.png", "Cas d'utilisation",
             "Le conducteur recherche, réserve et suit ses réservations ; l'administrateur gère le catalogue, les utilisateurs, les tarifs, les statistiques et le module XML.", 470))
D.append(table(["Objectif", "Critère de réussite", "État"],
               [["Rechercher et réserver une place", "recherche multicritère, disponibilités sur la période, réservation confirmée avec ticket QR Code", "🟢"],
                ["Garantir l'absence de double réservation", "contrôle transactionnel côté serveur, testé en concurrence (8 requêtes → 1 succès)", "🟢"],
                ["Mettre en œuvre XML / XSD / XPath", "validation JAXP, document invalide détecté, requêtes XPath exécutées", "🟢"],
                ["Exposer un service SOAP complet", "contrat, publication, WSDL, client généré, JAXB, SOAP Fault", "🟢"],
                ["Exposer une API REST connectée à MySQL", "CRUD complet, codes HTTP adaptés, erreurs centralisées, JPA", "🟢"],
                ["Remplacer la console", "application JavaFX consommant REST et SOAP, sans accès à la base", "🟢"],
                ["Valeur ajoutée", "assistant Gemini limité aux données réelles, avec mode secours", "🟢"]], [30, 62, 8]))
D.append(table(["N°", "Règle métier", "Mise en œuvre"],
               [["1", "Un parking possède plusieurs places", C("@OneToMany(cascade = ALL, orphanRemoval = true)")],
                ["2", "Un utilisateur effectue plusieurs réservations", C("Reservation.user") + " @ManyToOne"],
                ["3", "Une réservation concerne une place et une période", C("startTime") + ", " + C("endTime") + ", contrainte SQL end_time &gt; start_time"],
                ["4", "Pas de chevauchement de réservations confirmées", "verrou pessimiste sur la place + " + C("findOverlapping") + " dans la même transaction"],
                ["5", "Une réservation annulée reste dans l'historique", "statut ANNULEE + " + C("cancelledAt") + " ; DELETE REST = annulation logique"],
                ["6", "Un ticket est associé à une réservation confirmée", C("TicketService.issue") + " lors de la création"],
                ["7", "Le prix respecte le tarif du parking", C("PricingService") + " (§ 3.2)"]], [6, 40, 54]))
D.append(p("<b>Non réalisé :</b> l'authentification du service SOAP (WS-Security). <b>Partiel :</b> les jetons de session sont conservés en mémoire et perdus au redémarrage du serveur."))

# ================================================================== 3
D.append(br())
D.append(h1("3. Architecture et séparation des responsabilités"))
D.append(fig("../Architecture_ParkSmart_AI.png", "Architecture de ParkSmart AI",
             "Le client ne connaît que deux contrats ; REST et SOAP délèguent à la même couche métier, seule à accéder à MySQL."))
D.append(table(["Couche", "Package", "Responsabilité"],
               [["Présentation", C("frontend/…/controller") + ", FXML", "affichage et saisie ; aucune règle métier"],
                ["Communication client", C("frontend/…/service"), C("ApiClient") + " (HTTP/JSON) et " + C("SoapReservationClient") + " (proxy wsimport)"],
                ["Services web", C("rest") + ", " + C("soap"), "exposition REST (JSON) et SOAP (XML), traduction des erreurs"],
                ["Métier", C("service"), "validation, tarification, conflits, annulation, tickets, statistiques"],
                ["Accès aux données", C("repository") + ", " + C("model"), "entités JPA, requêtes JPQL, transactions"],
                ["Transverses", C("xml") + ", " + C("ai") + ", " + C("security"), "module XML, assistant, authentification"]], [20, 30, 50]))
D.append(h2("3.1 JavaFX ne communique jamais avec MySQL"))
D.append(p("Le module " + C("frontend") + " ne contient aucune dépendance JDBC, MySQL ou Hibernate. Il ne connaît que les deux "
           "adresses des services :"))
D.append(code(F + "util/UiConfig.java", [(12, 13), (17, 18)], [13, 18]))
D.append(p("Une requête suit donc toujours le même chemin : écran JavaFX → client REST ou proxy SOAP → ressource Jersey ou "
           "implémentation JAX-WS → service métier → repository JPA → MySQL, puis le chemin inverse pour la réponse. "
           "La base peut changer sans toucher au client, et l'interface ne peut pas contourner les règles."))
D.append(h2("3.2 Une seule couche métier pour REST et SOAP : l'exemple de PricingService"))
D.append(p("La règle de prix (jours au tarif journalier, heures restantes plafonnées, coefficient du type de place) est écrite "
           "<b>une seule fois</b>, dans " + C("PricingService") + ". " + C("ApplicationContext") + " crée une instance unique de chaque "
           "service et la donne à la fois aux ressources REST (injection HK2) et à l'implémentation SOAP :"))
D.append(code(B + "config/ApplicationContext.java", [(73, 73), (78, 78), (80, 81), (95, 97)], [73, 78, 80, 96]))
D.append(fig("../figures/partage_metier.png", "Partage de la couche métier",
             "Quatre points d'entrée (2 REST, 2 SOAP) aboutissent à la même règle de prix ; seuls les repositories accèdent à MySQL.", 640))
D.append(p("<b>Preuve par l'exécution.</b> Le même devis, demandé une fois en SOAP et une fois en REST, donne exactement le même résultat :"))
D.append(xml_console("Réponse SOAP réelle — calculatePrice(1, 3, ELECTRIQUE)", soap_resp,
                     keep=["priceQuote>", "<parkingName", "<multiplier", "<basePrice", "<totalPrice", "<currency"]))
D.append(json_console("Réponse REST réelle — GET /api/tariffs/quote?parkingId=1&duration=3&spotType=ELECTRIQUE", rest_quote,
                      keys=["parkingName", "multiplier", "basePrice", "totalPrice", "currency"]))
D.append(p("Sans ce partage, la règle serait dupliquée dans la ressource REST et dans le service SOAP, et une correction "
           "oubliée d'un côté donnerait deux prix différents pour la même place. Le même calcul fixe aussi le prix enregistré "
           "lors d'une réservation (" + C("ReservationService.create") + ") et le prix estimé renvoyé par " + C("validateReservation") + "."))
D.append(h2("3.3 Services web et applications réparties"))
D.append(table(["Concept réparti", "RMI / CORBA", "ParkSmart AI"],
               [["Contrat d'interface", "interface Remote / IDL", "WSDL généré depuis " + C("ParkingSoapService")],
                ["Proxy client", "stub", "proxy wsimport " + C("getParkingServicePort()")],
                ["Squelette serveur", "skeleton / POA", "runtimes JAX-WS (Metro) et Jersey"],
                ["Sérialisation", "sérialisation Java / CDR", "JAXB (XML) et Jackson (JSON)"],
                ["Localisation", "rmiregistry, JNDI", "URL du WSDL et URL de base de l'API"],
                ["Exception distante", "RemoteException", C("ReservationFault") + " (SOAP), codes HTTP (REST)"]], [24, 28, 48]))

# ================================================================== 4
D.append(br())
D.append(h1("4. Services web REST et SOAP"))
D.append(h2("4.1 REST (port 8080) : la gestion des ressources"))
D.append(p("L'API REST est développée avec <b>Jersey</b> (implémentation de JAX-RS, comme au TP3) et publiée sur un serveur "
           "<b>Grizzly</b> embarqué à l'adresse " + C("http://localhost:8080/api") + ". Chaque ressource a une URI ; la méthode HTTP "
           "exprime l'action ; les données circulent en JSON (Jackson)."))
D.append(table(["Ressource", "Opérations implémentées"],
               [[C("/parkings"), "GET (liste, filtres), GET /search (disponibles), GET/POST/PUT/DELETE, GET /{id}/spots"],
                [C("/spots"), "GET, GET /{id}, POST, PUT, DELETE"],
                [C("/reservations"), "GET (ADMIN : toutes ; DRIVER : les siennes), /me, GET /{id}, POST, PUT, DELETE (annulation), PUT /{id}/cancel, GET /{id}/ticket"],
                [C("/users"), "GET, GET /{id}, POST, PUT, DELETE, GET /{id}/reservations"],
                [C("/tariffs"), "GET, GET /{parkingId}, PUT /{parkingId}, GET /quote"],
                [C("/stats") + ", " + C("/assistant") + ", " + C("/xml") + ", " + C("/auth") + ", " + C("/tickets"), "statistiques, assistant, module XML, authentification, QR Code"]], [24, 76]))
D.append(p("<b>Le CRUD dans le code</b> — " + C("ParkingResource") + " associe chaque méthode Java à une URI et à une méthode HTTP :"))
D.append(code(B + "rest/ParkingResource.java", [(33, 35), (42, 43), (81, 86), (89, 92), (96, 101)], [33, 42, 81, 85, 89, 96, 101]))
D.append(p(C("@Path") + " fixe l'URI, " + C("@PathParam") + " et " + C("@QueryParam") + " lisent l'URI, " + C("@Produces") + "/" + C("@Consumes") +
           " imposent le JSON. " + C("Response.created(...)") + " produit le code 201 et l'en-tête " + C("Location") + " ; " +
           C("noContent()") + " produit 204. La ressource ne contient aucune règle : elle appelle " + C("parkingService") + "."))
D.append(p("<b>Échange JSON réel</b> — création d'une réservation, puis même demande une seconde fois :"))
D.append(json_console("Requête — POST /api/reservations (Authorization: Bearer …)", resa["request"]["body"]))
D.append(json_console("Réponse — 201 Created · Location: " + resa["response_201"]["Location"].replace("127.0.0.1", "localhost"),
                      resa["response_201"]["body"], keys=["id", "reference", "parkingName", "spotCode", "startTime", "endTime",
                                                          "price", "status", "ticketNumber"]))
D.append(json_console("Même requête — 409 Conflict", resa["response_409_same_request"]["body"], keys=["status", "code", "message"],
                      color="#FF9E7A"))
D.append(p("La seconde demande est refusée par la règle 4 ; " + C("DELETE /api/reservations/94") + " a ensuite répondu 204 "
           "(annulation logique : la ligne reste, au statut ANNULEE)."))
D.append(table(["Code", "Cas dans ParkSmart AI"],
               [["200 / 201 / 204", "lecture ou modification / création avec Location / suppression, annulation par DELETE, déconnexion"],
                ["400", "données invalides, JSON mal formé, date incorrecte"],
                ["401 / 403", "jeton absent ou expiré, identifiants incorrects / rôle insuffisant (ex. conducteur sur /stats)"],
                ["404", "ressource ou URL inexistante"],
                ["409", "chevauchement de réservation, e-mail ou code déjà utilisé, suppression d'une ressource avec historique"],
                ["500", "erreur imprévue (trace journalisée côté serveur uniquement)"]], [18, 82]))
D.append(p("Les exceptions métier portent leur statut ; des " + C("ExceptionMapper") + " (" + C("rest/error/*") + ") produisent un JSON unique "
           + C("{status, code, message, details, path, timestamp}") + ". Les ressources protégées sont annotées " + C("@Secured") +
           " (avec un rôle éventuel) : " + C("AuthenticationFilter") + " vérifie le jeton Bearer puis le rôle avant la méthode ; "
           "les mots de passe sont hachés avec BCrypt."))
D.append(note_capture("collection Postman exécutée par newman (69 requêtes, 117 assertions, 0 échec)."))

D.append(h2("4.2 SOAP (port 8081) : des opérations métier sous contrat"))
D.append(p("Trois opérations demandent un contrat formel et des erreurs typées : <b>calculatePrice</b>, <b>validateReservation</b> "
           "(vérifie une demande sans l'enregistrer) et <b>generateTicket</b>. Nous suivons l'approche <b>Code-First</b> vue au TP2 : "
           "nous écrivons le contrat en Java et JAX-WS génère le WSDL et son XSD (l'approche Contract-First partirait d'un WSDL écrit à la main)."))
D.append(code(B + "soap/ParkingSoapService.java", [(21, 23), (29, 32), (35, 40), (43, 46)], [21, 22, 29, 30, 32, 35, 43]))
D.append(table(["Annotation", "Où dans ParkSmart AI", "Effet sur le service"],
               [[C("@WebService"), C("ParkingSoapService") + " (contrat) et " + C("ParkingSoapServiceImpl") + " (" + C("endpointInterface") + ")", "le contrat devient le portType ; " + C("serviceName") + "/" + C("portName") + " deviennent &lt;service&gt; et &lt;port&gt;"],
                [C("@SOAPBinding"), "contrat, DOCUMENT / LITERAL", "le corps du message est un document décrit par le XSD"],
                [C("@WebMethod"), "3 méthodes du contrat", "une &lt;operation&gt; par méthode"],
                [C("@WebParam"), "paramètres (" + C("parkingId") + ", " + C("durationHours") + "…)", "noms des éléments XML du message d'entrée"],
                [C("@WebResult"), C("priceQuote") + ", " + C("validationResult") + ", " + C("ticket"), "nom de l'élément XML de la réponse"],
                [C("@WebFault"), C("ReservationFault"), "erreur déclarée dans le WSDL et renvoyée en &lt;soap:Fault&gt;"]], [16, 40, 44]))
D.append(p("<b>Implémentation.</b> " + C("ParkingSoapServiceImpl") + " ne contient aucune règle : chaque opération appelle la couche métier "
           "à travers " + C("call()") + ", qui traduit toute exception métier en SOAP Fault avec un code fonctionnel "
           "(" + C("RESERVATION_NOT_FOUND") + ", " + C("RESERVATION_NOT_CONFIRMED") + ", " + C("VALIDATION_ERROR") + ", " + C("PARKING_NOT_FOUND") + ", " + C("INVALID_REQUEST") + ")."))
D.append(code(B + "soap/ParkingSoapServiceImpl.java", [(70, 72), (117, 121)], [72, 117, 120, 121]))
D.append(code(B + "soap/SoapServer.java", [(28, 31)], [28, 31]))
D.append(p(C("Endpoint.publish") + " démarre le service sur " + C("http://localhost:8081/ws/parking") + " avec un pool de 8 threads ; "
           "le WSDL est servi à " + C("?wsdl") + " (chapitre 7)."))
D.append(p("<b>Échange SOAP réel.</b> Le client envoie une enveloppe dont le corps porte l'opération et ses paramètres ; la réponse "
           "porte l'élément " + C("priceQuote") + " sérialisé par JAXB :"))
D.append(xml_console("Requête SOAP — calculatePrice", soap_req))
D.append(xml_console("Réponse SOAP réelle", soap_resp, keep=["Envelope", "Body", "calculatePriceResponse", "priceQuote>", "<parkingId",
                                                            "<spotType", "<durationHours", "<hourlyRate", "<multiplier", "<totalPrice", "<currency"]))
D.append(console("SOAP Fault réel — generateTicket(82) sur une réservation annulée (SoapClientDemo)",
                 [("SOAP Fault reçu : code = RESERVATION_NOT_CONFIRMED", "#FF9E7A"),
                  ("message = La réservation RES000082 est annulée : aucun ticket ne peut être délivré.", "#D4D4D4")]))
D.append(note_capture("projet SoapUI (4 cas, 10 étapes, 32 assertions) avec une requête et sa réponse."))

D.append(h2("4.3 Pourquoi REST et SOAP dans le même projet ?"))
D.append(table(["", "REST", "SOAP"],
               [["Nature", "style d'architecture", "protocole"],
                ["Contrat", "URI + méthodes HTTP + codes", "WSDL + XSD générés"],
                ["Format", "JSON (Jackson)", "XML (JAXB)"],
                ["Erreurs", "codes HTTP + JSON " + C("ApiError"), C("ReservationFault") + " typé"],
                ["Client", C("ApiClient") + " (HttpClient)", "proxy généré par wsimport"],
                ["Usage", "CRUD parkings, places, utilisateurs, réservations, tarifs ; statistiques ; assistant", C("calculatePrice") + ", " + C("validateReservation") + ", " + C("generateTicket")]], [14, 43, 43]))
D.append(p("Les opérations de gestion correspondent naturellement à des ressources et à des méthodes HTTP : REST est simple et "
           "léger pour cela. Les trois opérations métier sont des actions aux entrées et sorties structurées, que le WSDL type "
           "champ par champ et dont il déclare les erreurs. Les deux styles ne sont pas interchangeables dans le projet, mais ils "
           "ne dupliquent rien (§ 3.2). SOAP n'est pas « plus sécurisé » ici : il n'a pas de WS-Security."))

# ================================================================== 5
D.append(br())
D.append(h1("5. Données : MySQL, JPA et Hibernate"))
D.append(p("MySQL est la <b>source principale des données</b>. La base est créée par " + C("database/schema.sql") + " : 5 tables, clés "
           "primaires et étrangères, unicités, contraintes CHECK (rôles, statuts, durée de 1 à 72 h, période cohérente, tarifs) "
           "et un index dédié aux chevauchements. " + C("seed.sql") + " fournit 8 parkings, 134 places, 8 utilisateurs et 88 réservations, "
           "avec des dates relatives à l'heure courante. Les tests ont été exécutés sur MariaDB 10.4 (XAMPP), compatible MySQL."))
D.append(fig("../figures/schema_relationnel.png", "Modèle relationnel",
             "1-N : users → reservation, parking → parking_spot, parking_spot → reservation ; 1-0..1 : reservation → ticket.", 600))
D.append(table(["Élément", "Rôle dans ParkSmart AI"],
               [["JPA (Jakarta Persistence 3.1)", "spécification : annotations d'entités, " + C("EntityManager") + ", JPQL"],
                ["Hibernate 6.6", "implémentation de JPA : traduit les opérations sur les objets en SQL MySQL ; valide le schéma au démarrage"],
                [C("EntityManager"), "manipule les entités : " + C("persist") + ", " + C("find") + ", " + C("merge") + ", requêtes"],
                ["HikariCP", "pool de connexions JDBC (10 au maximum)"]], [28, 72]))
D.append(code(B + "model/Reservation.java", [(27, 29), (39, 45), (74, 74), (79, 80)], [27, 39, 43, 74, 79]))
D.append(code(B + "repository/GenericRepository.java", [(37, 45)], [39, 45]))
D.append(p(C("persist") + " rend l'entité managée : au commit, Hibernate génère l'" + C("INSERT") + " et récupère l'identifiant "
           "auto-incrémenté. " + C("merge") + " sert aux mises à jour. Chaque opération métier s'exécute dans "
           + C("TransactionManager.inTransaction") + " (begin, commit, ou rollback en cas d'exception)."))
D.append(h2("Cohérence des réservations"))
D.append(code(B + "service/ReservationService.java", [(71, 73), (76, 80)], [72, 78, 79]))
D.append(p(C("findByIdForUpdate") + " lit la place avec " + C("LockModeType.PESSIMISTIC_WRITE") + " : Hibernate émet "
           + C("SELECT … FOR UPDATE") + ". Une seconde réservation simultanée de la même place attend la fin de la première, puis "
           "voit le chevauchement (" + C("r.startTime &lt; :end AND r.endTime &gt; :start") + ") et reçoit un 409. "
           + C("@Version") + " ajoute un verrouillage optimiste sur les modifications. Le test "
           + C("reservationsConcurrentesUneSeuleReussit") + " lance 8 réservations simultanées : une seule réussit."))

# ================================================================== 6
D.append(br())
D.append(h1("6. Traitement XML : XML, XSD, XPath et JAXP"))
D.append(p("XML intervient à trois endroits, sans jamais remplacer MySQL :"))
D.append(ul("<b>Jeu de réservations</b> " + C("xml/reservations.xml") + " (10 réservations) et son schéma " + C("xml/reservation.xsd") +
            " : un document fixe, sur le modèle du TP1, qui sert à la validation et aux requêtes XPath. L'application n'y ajoute pas les nouvelles réservations.",
            "<b>Export à la demande</b> : " + C("GET /api/xml/export") + " (administrateur) génère un document XML à partir des réservations de MySQL (chapitre 7).",
            "<b>Messages SOAP</b> : chaque appel SOAP est un document XML (§ 4.2)."))
D.append(h2("6.1 XML : représenter une réservation"))
D.append(code("xml/reservations.xml", [(8, 18)], [8, 9, 15, 16]))
D.append(p("L'identifiant est un attribut obligatoire ; les données métier sont des éléments ; " + C("prix") + " porte une valeur et un attribut " + C("devise") + "."))
D.append(h2("6.2 XSD : les règles de structure"))
D.append(code("xml/reservation.xsd", [(12, 14), (27, 32), (42, 46), (75, 79), (106, 111)], [12, 28, 32, 44, 77, 108]))
D.append(p(C("xs:unique") + " interdit deux identifiants identiques, " + C("xs:sequence") + " impose l'ordre des éléments, " + C("minOccurs=\"0\"") +
           " rend le véhicule facultatif, " + C("xs:pattern") + " impose RES suivi de 3 à 6 chiffres, la durée est un entier de 1 à 72, "
           "le statut appartient à une énumération fermée."))
D.append(p("<b>Pourquoi un fichier volontairement invalide ?</b> Un validateur qui n'a jamais refusé de document n'a rien prouvé. "
           + C("xml/reservations-invalid.xml") + " contient une erreur de chaque type ; " + C("XmlValidationService") + " doit toutes les "
           "détecter, avec ligne et colonne. Résultat : <b>12 erreurs</b> (identifiant trop court, statut hors énumération, élément "
           "parkingId manquant, durée négative, prix à trois décimales, identifiant dupliqué)."))
D.append(h2("6.3 Validation avec JAXP"))
D.append(code(B + "xml/XmlValidationService.java", [(34, 34), (38, 38), (66, 66), (73, 73), (82, 82)], [34, 38, 66, 82]))
D.append(p(C("SchemaFactory") + " compile le XSD, un " + C("Validator") + " valide le document et l'" + C("ErrorHandler") +
           " collecte toutes les erreurs au lieu de s'arrêter à la première. L'accès aux entités externes est désactivé (protection XXE)."))
D.append(console("documentation/xml-demo-output.txt (extrait réel)",
                 [("reservations.xml -> VALIDE", "#7EE2A8"), ("reservations-invalid.xml -> INVALIDE (12 erreur(s))", "#FF9E7A"),
                  ("ligne 13, colonne 29 : La valeur 'RES01' n'est pas un facet valide … 'RES[0-9]{3,6}'", "#D4D4D4"),
                  ("ligne 20, colonne 33 : La valeur 'VALIDEE' n'est pas un facet valide … énumération", "#D4D4D4"),
                  ("ligne 39, colonne 30 : Valeur unique en double [RES103] … uniqueReservationId", "#D4D4D4")]))
D.append(h2("6.4 XPath : interroger le document"))
D.append(code(B + "xml/XPathReservationService.java", [(33, 33), (55, 55), (68, 68), (73, 73), (84, 84), (89, 89)], [55, 68, 73, 84, 89]))
D.append(table(["Requête", "Méthode", "Résultat réel"],
               [[C("//reservation[@id='RES001']"), C("findById(\"RES001\")"), "CL001, PARK001, 2 h, 5.00 TND"],
                [C("//reservation[statut='CONFIRMEE']"), C("findConfirmed()"), "5 réservations"],
                [C("//reservation[duree &gt; 2]"), C("findLongerThan(2)"), "6 réservations"],
                [C("count(//reservation)"), C("count()"), "10"],
                [C("sum(//reservation[statut='CONFIRMEE']/prix)"), C("confirmedRevenue()"), "37.88 TND"]], [44, 26, 30]))
D.append(p("<b>En résumé :</b> XML représente les données, XSD valide leur structure, XPath les interroge. Les trois sont "
           "exposés à l'administrateur par " + C("/api/xml/validate") + " et " + C("/api/xml/reservations") + "."))

# ================================================================== 7
D.append(br())
D.append(h1("7. JAXB, JAX-WS et WSDL"))
D.append(table(["API", "Rôle", "Où dans ParkSmart AI"],
               [["<b>JAXP</b> (javax.xml)", "traiter les documents XML : parsing DOM, validation XSD, XPath", C("XmlValidationService") + ", " + C("XPathReservationService")],
                ["<b>JAXB</b> (jakarta.xml.bind)", "convertir objets Java ↔ XML (marshal / unmarshal)", C("soap/types/*") + " (messages SOAP), " + C("XmlExportService") + " (export), " + C("LocalDateTimeAdapter")],
                ["<b>JAX-WS</b> (jakarta.xml.ws, Metro)", "créer, publier et consommer des services SOAP ; générer le WSDL", C("soap/*") + " côté serveur, " + C("wsimport") + " + " + C("SoapReservationClient") + " côté client"]], [22, 38, 40]))
D.append(p("Les trois collaborent : lors d'un appel SOAP, <b>JAX-WS</b> reçoit l'enveloppe et confie à <b>JAXB</b> la conversion du "
           "corps XML en objets Java ; dans le module XML, <b>JAXP</b> valide et interroge les documents, et l'export <b>JAXB</b> "
           "réutilise le schéma compilé par JAXP (" + C("m.setSchema(...)") + ") : un document non conforme ne peut pas être produit."))
D.append(h2("7.1 JAXB : les objets échangés"))
D.append(code(B + "soap/types/ReservationRequest.java", [(14, 15), (19, 24)], [15, 19, 22, 23]))
D.append(code("frontend/src/main/wsdl/ParkingService_schema1.xsd", [(23, 28)], [23, 27]))
D.append(p(C("@XmlType") + " devient le " + C("complexType") + " du WSDL ; " + C("@XmlElement(required = true)") + " rend l'élément obligatoire ; "
           "l'adaptateur transforme " + C("LocalDateTime") + " en " + C("xs:dateTime") + ". L'image PNG du QR Code (" + C("byte[]") + ") est "
           "transmise en " + C("xs:base64Binary") + "."))
D.append(code(B + "xml/XmlExportService.java", [(49, 54)], [49, 52, 54]))
D.append(p("Pour l'export, c'est notre code qui appelle JAXB : " + C("createMarshaller") + " (Java → XML), avec le schéma attaché. "
           "L'opération inverse (" + C("createUnmarshaller") + ") relit " + C("reservations.xml") + " en objets dans " + C("XmlDemo") + "."))
D.append(h2("7.2 WSDL : le contrat du service SOAP"))
D.append(p("Le WSDL est publié à " + C("http://localhost:8081/ws/parking?wsdl") + " ; une copie versionnée, "
           + C("frontend/src/main/wsdl/ParkingService.wsdl") + ", permet de compiler le client sans serveur démarré."))
D.append(code("frontend/src/main/wsdl/ParkingService.wsdl", [(28, 29), (45, 46), (84, 86)], [28, 45, 86]))
D.append(table(["Partie", "Ce qu'elle dit au client", "Origine dans notre code"],
               [[C("types"), "structure des données (XSD)", "classes JAXB " + C("soap/types/*")],
                [C("message"), "messages d'entrée et de sortie", "paramètres et retours des méthodes"],
                [C("portType"), "opérations disponibles", "interface " + C("@WebService")],
                [C("binding"), "SOAP sur HTTP, document/literal", C("@SOAPBinding")],
                [C("service / port"), "adresse " + C("http://localhost:8081/ws/parking"), C("serviceName") + ", " + C("portName") + ", " + C("Endpoint.publish")]], [18, 42, 40]))
D.append(h2("7.3 Le client : wsimport et proxy"))
D.append(p("Le plugin " + C("jaxws-maven-plugin") + " (" + C("frontend/pom.xml") + ") exécute <b>wsimport</b> sur le WSDL : il génère les classes "
           "JAXB, l'interface du service et le proxy dans " + C("com.parksmart.ui.soap.generated") + ". C'est ainsi que le client connaît "
           "les opérations, les paramètres attendus et les réponses, sans voir le code du serveur."))
D.append(code(F + "service/SoapReservationClient.java", [(41, 44), (56, 56), (59, 60)], [42, 43, 56, 59]))
D.append(fig("../figures/appel_soap.png", "Parcours d'un appel SOAP",
             "Le proxy (stub) sérialise l'appel en enveloppe SOAP ; le runtime JAX-WS (squelette) la décode et appelle l'implémentation.", 640))
D.append(note_capture("le WSDL ouvert dans un navigateur à http://localhost:8081/ws/parking?wsdl."))

# ================================================================== 8
D.append(br())
D.append(h1("8. Scénarios fonctionnels de bout en bout"))
D.append(h2("8.1 Réserver une place"))
D.append(p("<b>Problème résolu :</b> réserver une place libre au bon prix, sans double réservation. "
           "<b>Composants :</b> " + C("ParkingDetailsController") + ", " + C("SoapReservationClient") + ", " + C("ApiClient") + ", "
           + C("ParkingSoapServiceImpl") + ", " + C("ReservationResource") + ", " + C("ReservationService") + ", " + C("PricingService") + ", "
           + C("TicketService") + ", repositories JPA, MySQL."))
D.append(ol("Le conducteur choisit une place, une date et une durée ; l'écran charge les places par " + C("GET /parkings/{id}/spots") + " (REST).",
            "Le prix est demandé à l'opération SOAP " + C("calculatePrice") + " → " + C("PricingService") + " (9.38 TND pour 3 h en place électrique).",
            C("validateReservation") + " (SOAP) vérifie la demande sans l'enregistrer ; une fenêtre récapitule la réservation.",
            "Le conducteur confirme : " + C("POST /reservations") + " (REST, JSON). Dans une transaction, la place est verrouillée, les "
            "chevauchements sont vérifiés, le prix est calculé, la réservation et son ticket sont enregistrés.",
            "Le serveur répond 201 + Location ; l'écran appelle " + C("generateTicket") + " (SOAP) et affiche le ticket et son QR Code.",
            "Aucun document XML n'est écrit à cette occasion : un export XML de la base reste possible à la demande (§ 8.4)."))
D.append(fig("../figures/sequence_reservation.png", "Séquence d'une réservation",
             "Les deux styles de services s'enchaînent : REST pour les données, SOAP pour le prix, la validation et le ticket.", 560))
D.append(figs2((SHOT + "05-details-parking-prix-soap.png", "Places et prix", "Disponibilités (REST) et prix calculé par SOAP."),
               (SHOT + "07-ticket-qr-code.png", "Ticket", "Ticket et QR Code reçus par " + C("generateTicket") + ".")))
D.append(h2("8.2 Annuler une réservation"))
D.append(p("Depuis l'historique (" + C("GET /reservations/me") + "), le conducteur annule : " + C("DELETE /reservations/{id}") + " → "
           + C("ReservationService.cancel") + ". Le statut passe à ANNULEE et " + C("cancelledAt") + " est renseigné ; la ligne reste dans "
           "l'historique (règle 5). Une réservation déjà terminée ou annulée est refusée (409). Une demande de ticket sur une "
           "réservation annulée renvoie le SOAP Fault " + C("RESERVATION_NOT_CONFIRMED") + "."))
D.append(h2("8.3 Interroger l'assistant"))
D.append(p("<b>Problème résolu :</b> chercher en langage naturel (« un parking près du centre-ville pour trois heures avec un budget limité »). "
           + C("POST /api/assistant/ask") + " → " + C("AssistantService") + " :"))
D.append(ol("Compréhension : Gemini extrait les critères en JSON (zone, ville, durée, budget, type, horaire) ; les valeurs incohérentes avec la base sont ignorées ; sans clé ou en cas d'erreur, un extracteur à base de règles prend le relais.",
            "Recherche : " + C("ParkingService.searchAvailable") + " calcule les places libres et les prix dans MySQL ; les recommandations viennent uniquement de ces résultats.",
            "Explication : Gemini rédige un court texte à partir de ces seules données ; " + C("AnswerGuard") + " le rejette s'il cite un montant absent, et un texte standard est affiché."))
D.append(p("L'assistant ne réserve rien : la réservation passe par le scénario 8.1. La clé " + C("GEMINI_API_KEY") + " est lue dans "
           + C(".env") + " (non versionné) et transmise dans l'en-tête " + C("x-goog-api-key") + "."))
D.append(fig(SHOT + "11-assistant-intelligent.png", "Assistant (mode Gemini)", "Critères extraits par Gemini ; parkings et prix issus de MySQL.", 500))
D.append(h2("8.4 Contrôler et exporter les données XML (administrateur)"))
D.append(p("L'écran « Module XML » valide un document (" + C("/api/xml/validate") + ", JAXP), exécute des requêtes XPath sur "
           + C("reservations.xml") + " (" + C("/api/xml/reservations") + ") et exporte les réservations de MySQL en XML validé "
           "(" + C("GET /api/xml/export") + ", JAXB)."))
D.append(fig(SHOT + "19-admin-xml-validation-xsd.png", "Validation XSD dans l'espace administrateur",
             "Les erreurs sont listées avec leur ligne et leur colonne.", 500))

# ================================================================== 9
D.append(br())
D.append(h1("9. Tests et validation"))
D.append(table(["Campagne", "Outil", "Résultat"],
               [["Backend : XML, JPA, règles métier, concurrence, SOAP et REST sur serveurs réels, IA", "JUnit 5 + H2", "49 tests, 0 échec"],
                ["Parcours complet de l'interface", C("UiTourTest") + " (JavaFX)", "7 scénarios, 0 échec, 21 captures"],
                ["API REST", "Postman / newman", "69 requêtes, 117 assertions, 0 échec"],
                ["Service SOAP", "SoapUI 5.10 testrunner", "4 cas, 10 étapes, 32 assertions, 0 échec"],
                ["Module XML", C("XmlDemo"), "document valide ; invalide : 12 erreurs ; XPath conformes"],
                ["Échanges présentés dans ce rapport", "appels manuels, 5 décembre 2026", "devis identique SOAP/REST ; 201, 409, 204"]], [46, 24, 30]))
D.append(p("Les tests ont révélé de vraies anomalies, corrigées : un client HTTP qui tentait une mise à niveau HTTP/2 non gérée par "
           "Grizzly, une date " + C("xs:dateTime") + " mal formée envoyée au service SOAP, des textes invisibles dans l'interface, un code "
           "d'erreur accentué. Le détail figure dans " + C("documentation/TESTS.md") + "."))

# ================================================================== 10
D.append(h1("10. Conclusion et perspectives"))
D.append(p("ParkSmart AI atteint ses objectifs : un service REST connecté à MySQL avec un CRUD complet, un service SOAP au cycle de vie "
           "complet (contrat Java, publication, WSDL, proxy, JAXB, SOAP Fault), un module XML (XSD, JAXP, XPath, export JAXB) et une "
           "interface JavaFX qui consomme les deux styles. La règle centrale — une place n'est jamais vendue deux fois — est "
           "garantie côté serveur et vérifiée par des tests.",
           "Le projet nous a surtout montré l'intérêt de la séparation des responsabilités : une seule couche métier, deux contrats "
           "complémentaires, et un client qui n'a besoin que de ces contrats."))
D.append(table(["Difficulté", "Solution retenue"],
               [["JAX-WS absent de Java 17, risque de mélange javax / jakarta", "dépendances Jakarta EE 10 alignées (jaxws-rt 4, Jersey 3, Hibernate 6), une seule implémentation JAXB"],
                ["Réservations simultanées", "transaction + verrou pessimiste + @Version ; test multi-thread"],
                ["Compiler le client SOAP sans serveur", "copie versionnée du WSDL et du XSD utilisée par wsimport"],
                [C("LocalDateTime") + " inconnu de JAXB", C("XmlAdapter") + " dédié + " + C("@XmlSchemaType(name = \"dateTime\")")],
                ["Empêcher l'IA d'inventer des données", "recommandations construites par le backend, critères filtrés, garde-fou, mode secours"]], [40, 60]))
D.append(p("<b>Perspectives (non réalisées) :</b> WS-Security et HTTPS pour le service SOAP ; jetons signés et sessions partagées ; "
           "paiement en ligne ; carte interactive et capteurs d'occupation ; application mobile sur la même API REST ; déploiement conteneurisé."))



COVER_CSS = """
.cover { text-align: center; padding-top: 0; }
table.cvhead { border-collapse: collapse; } table.cvhead td { border: none; padding: 0 4px; vertical-align: middle; }
p.cv-inst { text-align: left; font-size: 12.5pt; color: #14243A; margin: 0 0 1px; }
p.cv-inst2 { text-align: left; font-size: 10.5pt; color: #4a5a72; margin: 2px 0 0; }
p.cv-right { text-align: right; font-size: 10.5pt; color: #4a5a72; margin: 0 0 1px; }
p.cv-rule { border-bottom: 3px solid #3478F6; margin: 10px 0 0; font-size: 2pt; line-height: 2pt; }
p.cv-lbl { font-size: 13pt; font-weight: bold; color: #3478F6; letter-spacing: 3px; margin: 86px 0 4px; }
p.cv-mod { font-size: 12pt; color: #4a5a72; margin: 0 0 30px; }
p.cv-logo { margin: 0 0 22px; }
table.cvband { border-collapse: collapse; } table.cvband td { background: #14243A; padding: 26px 10px 24px; border: none; }
p.cv-title { font-family: 'Segoe UI', Calibri, sans-serif; font-size: 40pt; font-weight: bold; color: #ffffff; margin: 0; line-height: 1.1; }
p.cv-sub { font-size: 16pt; color: #22C7B8; margin: 6px 0 0; }
p.cv-desc { font-size: 11pt; color: #4a5a72; font-style: italic; margin: 22px 40px 0; }
table.cvteam { border-collapse: collapse; margin-top: 96px; }
table.cvteam th { background: #14243A; color: #ffffff; text-align: center; padding: 6px; border: 1px solid #14243A; font-size: 11pt; }
table.cvteam td { border: 1px solid #D5DCE6; padding: 10px 6px 8px; text-align: center; }
p.cv-name { font-size: 12pt; font-weight: bold; color: #14243A; margin: 2px 0; }
p.cv-role { font-size: 10pt; color: #4a5a72; margin: 0 0 8px; }
p.cv-date { font-size: 12pt; color: #14243A; margin: 40px 0 0; }
"""

def build():
    body = "".join(D)
    doc = ('<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><title>Rapport ParkSmart AI</title>'
           f'<style>{CSS}{COVER_CSS}</style></head><body>{body}</body></html>')
    open(OUT_HTML, "w", encoding="utf-8").write(doc)
    L.write_annex()
    print("HTML + annexes :", OUT_HTML, "| figures :", L.FIG[0])


if __name__ == "__main__":
    build()
    if len(sys.argv) > 1:
        url = "file:///" + OUT_HTML.replace("\\", "/")
        subprocess.run([sys.argv[1], "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                        f"--print-to-pdf={os.path.abspath(OUT_PDF)}", url], check=True, timeout=180)
        print("PDF :", os.path.abspath(OUT_PDF))
