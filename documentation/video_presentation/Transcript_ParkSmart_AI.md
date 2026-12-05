# ParkSmart AI — Transcription de la vidéo

Durée : **3:55.0** · format 1920×1080, 30 i/s · fichier `Video_ParkSmart_AI.mp4` · sous-titres : `Sous_titres_ParkSmart_AI.srt`.

> **Voix :** une seule voix de synthèse française (edge-tts, `fr-FR-RemyMultilingualNeural`) lit toute la vidéo ; les parties ne sont pas réparties entre les membres. Les horodatages ci-dessous sont ceux de la vidéo.

## 0:00.0 – 0:08.9 · ParkSmart AI

**Partie :** Problématique

- `0:01.1` « Bonjour ! Nous sommes Chedi Dammak, Amine Mefteh et Mohamed Amine Amri, étudiants en LSI 3. »
- `0:06.6` « Voici notre projet : ParkSmart AI. »

**À l'écran :** Fond bleu nuit. Logo « P » (dégradé bleu → turquoise) qui apparaît en zoom léger, titre « ParkSmart AI », sous-titre « Smart Parking Management System ». Trois cartes avec les noms des membres glissent vers le haut. Ligne d'information : LSI 3 · FSS · 2026–2027 · cours et TP.

**Transition :** Fondu vers fond clair (scène Problème).

## 0:08.9 – 0:29.9 · Le problème du stationnement

**Partie :** Problématique

- `0:09.4` « En ville, trouver une place fait perdre du temps : informations dispersées, aucune vue des places libres, réservations non centralisées. »
- `0:15.4` « Et chaque partie du système doit communiquer de façon fiable. »
- `0:18.1` « ParkSmart AI permet de chercher un parking, de voir les places libres, de réserver et de recevoir un ticket avec QR Code. »
- `0:23.6` « Nous nous concentrons ici sur le cœur du cours : XML, les services web SOAP et REST, et la communication avec la base de données. »

**À l'écran :** Phrase 1 : trois cartes « problème » (accent rouge) apparaissent l'une après l'autre : informations dispersées, places libres inconnues, réservations non centralisées. Phrase 2 : bandeau ambre « communication fiable ». Phrase 3 : les cartes s'effacent ; le panneau ParkSmart AI apparaît avec le parcours Rechercher → Places libres → Réserver → Ticket + QR Code (flèches animées). Phrase 4 : quatre pastilles « notions du cours » : XML·XSD·XPath, SOAP·WSDL·JAXB, REST·HTTP·JSON, Base de données·JPA.

**Transition :** Fondu ; la barre de progression passe à « Architecture ».

## 0:29.9 – 0:50.2 · Une architecture orientée services

**Partie :** Architecture

- `0:30.4` « Notre architecture est orientée services : le client JavaFX ne touche jamais la base de données. »
- `0:34.7` « Il ne connaît que deux contrats. REST, sur le port 8080, échange du JSON. »
- `0:39.5` « SOAP, sur le port 8081, échange du XML décrit par un WSDL. »
- `0:44.0` « Les deux services délèguent à la même couche métier, qui accède à MySQL grâce à JPA. »
- `0:48.1` « Chaque règle n'est donc écrite qu'une seule fois. »

**À l'écran :** Schéma animé construit au rythme de la voix : client JavaFX, puis ligne rouge pointillée « aucun accès direct à la base » ; API REST :8080 avec paquets « { JSON } » qui circulent ; service SOAP :8081 avec paquets « <XML/> » ; couche métier + MySQL (JPA) ; les paquets parcourent alors tout le chemin jusqu'à la base ; halo turquoise sur la couche métier et pastille « Une seule implémentation des règles ».

**Captures montrées :** `Architecture_ParkSmart_AI.png (version fixe du schéma)`

**Transition :** Fondu vers la partie XML.

## 0:50.2 – 1:04.0 · XML : représenter les données

**Partie :** XML · XSD · XPath

- `0:50.7` « Au TP 1, nous avions modélisé un domaine en XML avec son XSD, puis validé et interrogé le document en Java. »
- `0:56.2` « Nous avons repris cette démarche : reservations.xml décrit chaque réservation, avec son parking, sa place, sa durée, son prix et son statut. »

**À l'écran :** Carte « TP 1 · Modélisation XML et interrogation XPath » (4 étapes du TP), puis pastille « réutilisé dans ParkSmart AI → ». À droite, xml/reservations.xml (lignes 8–18) ; surlignage progressif de l'attribut id, du parking et de la place, puis durée, prix et statut.

**Captures montrées :** `Captures_Code/02_document_xml.png`

**Transition :** Fondu enchaîné vers le XSD.

## 1:04.0 – 1:19.7 · XSD : le contrat des données

**Partie :** XML · XSD · XPath

- `1:04.4` « Le XSD fixe les règles : identifiant au format RES suivi de chiffres, durée de 1 à 72 heures, statut dans une liste fermée. »
- `1:10.9` « Une contrainte xs:unique interdit deux réservations avec le même identifiant. »
- `1:14.3` « Sur notre fichier volontairement invalide, le validateur JAXP détecte 12 erreurs, avec la ligne et la colonne. »

**À l'écran :** xml/reservation.xsd (lignes 42–46, 75–79, 106–111) : surlignage du xs:pattern, de DureeType (max 72), puis de l'énumération du statut. À droite : xs:unique (lignes 12–15). Puis console « XmlDemo · validation JAXP (sortie réelle) » : reservations.xml VALIDE, reservations-invalid.xml INVALIDE (12 erreurs) et quatre erreurs avec ligne et colonne.

**Captures montrées :** `Captures_Code/03_schema_xsd.png`, `Captures_Code/04_validation_jaxp.png`

**Transition :** Fondu vers XPath.

## 1:19.7 – 1:29.6 · XPath : interroger le document

**Partie :** XML · XSD · XPath

- `1:20.1` « XPath nous évite de parcourir le document à la main. »
- `1:22.6` « Une expression suffit pour trouver une réservation par identifiant, filtrer les confirmées ou celles de plus de deux heures, et sum calcule le total. »

**À l'écran :** XPathReservationService.java (lignes 33, 55, 68, 73, 89) avec surlignage synchronisé ; quatre cartes de résultats réels : RES001, 5 confirmées, 6 de plus de 2 h, total 37.88 TND (sortie de XmlDemo).

**Captures montrées :** `Captures_Code/05_requetes_xpath.png`

**Transition :** Fondu ; la barre passe à « SOAP & REST ».

## 1:29.6 – 1:48.0 · SOAP : un contrat de service

**Partie :** SOAP & REST

- `1:30.1` « Pour SOAP, nous avons suivi le cycle de vie vu au TP 2 avec la calculatrice. »
- `1:33.9` « L'interface ParkingSoapService est le contrat : @WebService, @WebMethod et @WebParam y définissent trois opérations. »
- `1:39.4` « Valider une réservation, calculer un prix et générer un ticket. »
- `1:42.6` « Endpoint.publish publie le service, et JAX-WS génère automatiquement le WSDL et son schéma. »

**À l'écran :** Frise « TP 2 · CalculatriceWS → même cycle de vie » : 1 Contrat, 2 Implémentation, 3 Endpoint.publish, 4 WSDL + XSD, 5 Proxy wsimport, 6 Tests SoapUI (l'étape en cours est allumée). ParkingSoapService.java : @WebService, @WebMethod, @WebParam surlignés ; pastilles des 3 opérations. Puis SoapServer.java (Endpoint.create / publish) et le WSDL (portType, opérations, adresse du service).

**Captures montrées :** `Captures_Code/06_contrat_soap_annotations.png`, `Captures_Code/07_publication_endpoint.png`, `Captures_Code/10_wsdl.png`

**Transition :** Enchaînement direct (même frise).

## 1:48.0 – 2:11.6 · JAXB, proxy et SOAP Fault

**Partie :** SOAP & REST

- `1:48.5` « JAXB convertit Java en XML : ReservationRequest devient un type du schéma, et sa date un xs:dateTime. »
- `1:54.1` « Côté client, wsimport lit le WSDL et génère un proxy : l'appel port.calculatePrice ressemble à un appel local. »
- `2:00.5` « En réalité, il envoie une enveloppe SOAP, que le squelette JAX-WS décode côté serveur avant d'appeler notre implémentation. »
- `2:06.4` « Si l'on demande le ticket d'une réservation annulée, le client reçoit un SOAP Fault typé : ReservationFault. »

**À l'écran :** ReservationRequest.java (JAXB) à gauche, flèche « JAXB », type XSD généré à droite ; surlignage de @XmlJavaTypeAdapter / @XmlSchemaType ↔ xs:dateTime. Puis diagramme Client → Proxy (stub, wsimport) → Squelette JAX-WS → ParkingSoapServiceImpl ; une enveloppe « <soap:Envelope> » circule. Extrait SoapReservationClient.java (getParkingServicePort, port().calculatePrice, catch ReservationFault). Enfin, une enveloppe rouge « <soap:Fault> » revient et la console réelle SoapClientDemo affiche RESERVATION_NOT_CONFIRMED.

**Captures montrées :** `Captures_Code/08_conversion_jaxb.png`, `Captures_Code/09_schema_genere_wsdl.png`, `Captures_Code/11_client_soap_proxy.png`, `Captures_Code/12_soap_fault.png`

**Transition :** Fondu vers REST.

## 2:11.6 – 2:33.3 · REST : gérer les ressources

**Partie :** SOAP & REST

- `2:12.0` « REST, que nous avons découvert au TP 3 avec Jersey, sert à gérer les ressources. »
- `2:16.1` « Chaque ressource a son URI : parkings, spots, reservations, users. »
- `2:20.3` « La méthode HTTP exprime l'action : GET lit, POST crée et répond 201, PUT modifie, DELETE répond 204. »
- `2:26.7` « Les erreurs ont un code précis : 400, 401, 403, 404, ou 409 en cas de conflit. »

**À l'écran :** Bandeau « TP 3 · Calculatrice REST ». ParkingResource.java (@Path, @Produces/@Consumes, @GET + @QueryParam) ; pastilles des URI /api/parkings, /api/spots, /api/reservations, /api/users. Puis extrait CRUD (POST → 201 + Location, PUT, DELETE → 204) synchronisé avec le tableau des méthodes, et pastilles des codes 400/401/403/404/409. Badge « Postman / newman : 69 requêtes · 117 assertions · 0 échec ».

**Captures montrées :** `Captures_Code/13_ressource_rest.png`, `Captures_Code/14_crud_rest.png`

**Transition :** Fondu vers la comparaison.

## 2:33.3 – 2:52.2 · Pourquoi SOAP et REST ?

**Partie :** SOAP & REST

- `2:33.8` « Pourquoi les deux ? REST couvre la gestion des ressources : lister, créer, modifier, annuler. »
- `2:39.3` « SOAP expose des opérations métier sous un contrat strict : chaque champ est typé par le WSDL, et les erreurs sont des faults déclarés. »
- `2:45.5` « L'interface utilise donc SOAP pour le prix, la validation et le ticket, et REST pour tout le reste. »
- `2:50.3` « Et les deux appellent les mêmes services métier. »

**À l'écran :** Deux cartes : REST (exemples d'URI réelles) et SOAP (3 opérations, champs typés par le WSDL, ReservationFault). Puis le parcours réel de l'écran « Détails du parking » : Prix (SOAP) → Vérification (SOAP) → Réservation (REST POST) → Ticket (SOAP). Enfin, bandeau vert « Couche métier partagée ».

**Transition :** Fondu ; la barre passe à « Données & démo ».

## 2:52.2 – 3:08.6 · La base de données

**Partie :** Données & démo

- `2:52.7` « La base MySQL compte cinq tables : users, parking, parking_spot, reservation et ticket. »
- `2:57.9` « Un parking possède plusieurs places, une place plusieurs réservations, et une réservation a au plus un ticket. »
- `3:03.0` « Pour éviter une double réservation, la place est verrouillée par un SELECT FOR UPDATE, puis les chevauchements sont vérifiés. »

**À l'écran :** Schéma relationnel des 5 tables (colonnes clés, PK/FK) ; les relations 1-N et 1-0..1 se tracent une à une ; carte « JPA / Hibernate ». Puis le schéma s'efface : ReservationService.create (verrou + chevauchement) et carte « Verrou pessimiste » (PESSIMISTIC_WRITE → SELECT … FOR UPDATE, test JUnit 8 réservations simultanées).

**Captures montrées :** `Captures_Code/15_entites_relations.png`, `Captures_Code/16_reservation_concurrence.png`

**Transition :** Fondu vers la démonstration.

## 3:08.6 – 3:25.1 · Démonstration

**Partie :** Données & démo

- `3:09.1` « Voici l'application. Le conducteur recherche un parking disponible. »
- `3:13.4` « Il voit les places libres, et le prix est calculé par le service SOAP. »
- `3:17.0` « La réservation est créée par REST, puis le ticket et son QR Code sont générés par SOAP. »
- `3:21.4` « Il retrouve ensuite son historique et peut annuler une réservation. »

**À l'écran :** Captures réelles (UiTourTest) avec zoom lent : recherche → détails du parking + prix SOAP (zoom sur le prix) → dialogue de confirmation → ticket QR Code → historique → annulation. À droite, « Services appelés » : chaque appel REST / SOAP s'ajoute au moment où l'écran l'utilise.

**Captures montrées :** `documentation/screenshots/04, 05, 06, 07, 08, 10`

**Transition :** Fondu vers l'assistant.

## 3:25.1 – 3:44.8 · Assistant Gemini

**Partie :** Gemini & conclusion

- `3:25.5` « Enfin, l'assistant Gemini comprend une demande en langage naturel, comme : un parking près du centre-ville pour trois heures, avec un budget limité. »
- `3:32.5` « Gemini extrait seulement les critères et rédige l'explication. Les parkings, les places et les prix viennent toujours de notre backend. »
- `3:38.9` « Un garde-fou rejette une réponse qui cite un prix absent des données, et sans clé, un mode de secours à base de règles prend le relais. »

**À l'écran :** Capture réelle de l'assistant (zoom lent) ; à droite, la chaîne en 5 étapes : demande → Gemini (critères JSON) → backend ParkingService + MySQL → Gemini (rédaction) → AnswerGuard ; puis pastille « mode secours ».

**Captures montrées :** `documentation/screenshots/11-assistant-intelligent.png`, `Captures_Code/17_integration_gemini.png`

**Transition :** Fondu vers fond bleu nuit.

## 3:44.8 – 3:55.0 · Conclusion

**Partie :** Gemini & conclusion

- `3:45.2` « ParkSmart AI met ainsi en pratique le cours : XML et XSD pour les données, SOAP et REST pour communiquer, et une seule couche métier devant la base. »
- `3:52.3` « Merci pour votre attention ! »

**À l'écran :** Trois piliers : Données (XML·XSD·XPath·JAXB), Communication (SOAP+WSDL · REST+HTTP/JSON), Persistance (JPA·MySQL·une seule couche métier). Puis « Merci pour votre attention » et les noms.

**Transition :** Fin (1,8 s de silence).
