# ParkSmart AI — Storyboard

Vidéo de présentation technique (3 à 4 min) centrée sur les notions du cours : XML / XSD / XPath, SOAP (WSDL, JAXB, proxy, fault), REST (URI, méthodes, codes HTTP), base de données et architecture orientée services. L'interface n'est montrée que comme moyen d'utiliser les services.

## Identité visuelle

| Élément | Choix |
|---|---|
| Palette | bleu nuit `#14243A` · bleu `#3478F6` · turquoise `#22C7B8` · blanc cassé `#F7F9FC` · gris clair `#E8EDF4` · vert `#22A06B` (+ ambre et rouge pour alertes et erreurs) |
| Typographie | Segoe UI (titres et texte), Cascadia Mono (code) |
| Code | extraits RÉELS lus dans les fichiers du dépôt, numéros de ligne réels, coloration syntaxique ; seules l'indentation commune est retirée et les lignes trop longues sont coupées par « … » |
| Habillage | puce de partie + titre en haut à gauche, sous-titres en bas, barre de progression par partie ; une seule voix |
| Mouvement | apparitions en fondu + glissement (0,5 s, sortie cubique), surlignage progressif des lignes, paquets JSON / XML qui circulent sur les flèches, zoom lent sur les captures d'écran, fondu court entre scènes |

## Découpage

| # | Temps | Partie | Plan | Éléments visuels |
|---|---|---|---|---|
| 1 | 0:00.0–0:08.9 | Problématique | ParkSmart AI | Fond bleu nuit. Logo « P » (dégradé bleu → turquoise) qui apparaît en zoom léger, titre « ParkSmart AI », sous-titre « Smart Parking Management System ». Trois cartes avec les noms des membres glissent vers le haut. Ligne d'information : LSI 3 · FSS · 2026–2027 · cours et TP. |
| 2 | 0:08.9–0:29.9 | Problématique | Le problème du stationnement | Phrase 1 : trois cartes « problème » (accent rouge) apparaissent l'une après l'autre : informations dispersées, places libres inconnues, réservations non centralisées. Phrase 2 : bandeau ambre « communication fiable ». Phrase 3 : les cartes s'effacent ; le panneau ParkSmart AI apparaît avec le parcours Rechercher → Places libres → Réserver → Ticket + QR Code (flèches animées). Phrase 4 : quatre pastilles « notions du cours » : XML·XSD·XPath, SOAP·WSDL·JAXB, REST·HTTP·JSON, Base de données·JPA. |
| 3 | 0:29.9–0:50.2 | Architecture | Une architecture orientée services | Schéma animé construit au rythme de la voix : client JavaFX, puis ligne rouge pointillée « aucun accès direct à la base » ; API REST :8080 avec paquets « { JSON } » qui circulent ; service SOAP :8081 avec paquets « <XML/> » ; couche métier + MySQL (JPA) ; les paquets parcourent alors tout le chemin jusqu'à la base ; halo turquoise sur la couche métier et pastille « Une seule implémentation des règles ». |
| 4 | 0:50.2–1:04.0 | XML · XSD · XPath | XML : représenter les données | Carte « TP 1 · Modélisation XML et interrogation XPath » (4 étapes du TP), puis pastille « réutilisé dans ParkSmart AI → ». À droite, xml/reservations.xml (lignes 8–18) ; surlignage progressif de l'attribut id, du parking et de la place, puis durée, prix et statut. |
| 5 | 1:04.0–1:19.7 | XML · XSD · XPath | XSD : le contrat des données | xml/reservation.xsd (lignes 42–46, 75–79, 106–111) : surlignage du xs:pattern, de DureeType (max 72), puis de l'énumération du statut. À droite : xs:unique (lignes 12–15). Puis console « XmlDemo · validation JAXP (sortie réelle) » : reservations.xml VALIDE, reservations-invalid.xml INVALIDE (12 erreurs) et quatre erreurs avec ligne et colonne. |
| 6 | 1:19.7–1:29.6 | XML · XSD · XPath | XPath : interroger le document | XPathReservationService.java (lignes 33, 55, 68, 73, 89) avec surlignage synchronisé ; quatre cartes de résultats réels : RES001, 5 confirmées, 6 de plus de 2 h, total 37.88 TND (sortie de XmlDemo). |
| 7 | 1:29.6–1:48.0 | SOAP & REST | SOAP : un contrat de service | Frise « TP 2 · CalculatriceWS → même cycle de vie » : 1 Contrat, 2 Implémentation, 3 Endpoint.publish, 4 WSDL + XSD, 5 Proxy wsimport, 6 Tests SoapUI (l'étape en cours est allumée). ParkingSoapService.java : @WebService, @WebMethod, @WebParam surlignés ; pastilles des 3 opérations. Puis SoapServer.java (Endpoint.create / publish) et le WSDL (portType, opérations, adresse du service). |
| 8 | 1:48.0–2:11.6 | SOAP & REST | JAXB, proxy et SOAP Fault | ReservationRequest.java (JAXB) à gauche, flèche « JAXB », type XSD généré à droite ; surlignage de @XmlJavaTypeAdapter / @XmlSchemaType ↔ xs:dateTime. Puis diagramme Client → Proxy (stub, wsimport) → Squelette JAX-WS → ParkingSoapServiceImpl ; une enveloppe « <soap:Envelope> » circule. Extrait SoapReservationClient.java (getParkingServicePort, port().calculatePrice, catch ReservationFault). Enfin, une enveloppe rouge « <soap:Fault> » revient et la console réelle SoapClientDemo affiche RESERVATION_NOT_CONFIRMED. |
| 9 | 2:11.6–2:33.3 | SOAP & REST | REST : gérer les ressources | Bandeau « TP 3 · Calculatrice REST ». ParkingResource.java (@Path, @Produces/@Consumes, @GET + @QueryParam) ; pastilles des URI /api/parkings, /api/spots, /api/reservations, /api/users. Puis extrait CRUD (POST → 201 + Location, PUT, DELETE → 204) synchronisé avec le tableau des méthodes, et pastilles des codes 400/401/403/404/409. Badge « Postman / newman : 69 requêtes · 117 assertions · 0 échec ». |
| 10 | 2:33.3–2:52.2 | SOAP & REST | Pourquoi SOAP et REST ? | Deux cartes : REST (exemples d'URI réelles) et SOAP (3 opérations, champs typés par le WSDL, ReservationFault). Puis le parcours réel de l'écran « Détails du parking » : Prix (SOAP) → Vérification (SOAP) → Réservation (REST POST) → Ticket (SOAP). Enfin, bandeau vert « Couche métier partagée ». |
| 11 | 2:52.2–3:08.6 | Données & démo | La base de données | Schéma relationnel des 5 tables (colonnes clés, PK/FK) ; les relations 1-N et 1-0..1 se tracent une à une ; carte « JPA / Hibernate ». Puis le schéma s'efface : ReservationService.create (verrou + chevauchement) et carte « Verrou pessimiste » (PESSIMISTIC_WRITE → SELECT … FOR UPDATE, test JUnit 8 réservations simultanées). |
| 12 | 3:08.6–3:25.1 | Données & démo | Démonstration | Captures réelles (UiTourTest) avec zoom lent : recherche → détails du parking + prix SOAP (zoom sur le prix) → dialogue de confirmation → ticket QR Code → historique → annulation. À droite, « Services appelés » : chaque appel REST / SOAP s'ajoute au moment où l'écran l'utilise. |
| 13 | 3:25.1–3:44.8 | Gemini & conclusion | Assistant Gemini | Capture réelle de l'assistant (zoom lent) ; à droite, la chaîne en 5 étapes : demande → Gemini (critères JSON) → backend ParkingService + MySQL → Gemini (rédaction) → AnswerGuard ; puis pastille « mode secours ». |
| 14 | 3:44.8–3:55.0 | Gemini & conclusion | Conclusion | Trois piliers : Données (XML·XSD·XPath·JAXB), Communication (SOAP+WSDL · REST+HTTP/JSON), Persistance (JPA·MySQL·une seule couche métier). Puis « Merci pour votre attention » et les noms. |

## Correspondance avec le plan demandé

| Partie demandée | Créneau demandé | Créneau réel |
|---|---|---|
| Problématique | 0:00–0:30 | 0:00.0–0:29.9 |
| Architecture | 0:30–0:55 | 0:29.9–0:50.2 |
| XML · XSD · XPath | 0:55–1:30 | 0:50.2–1:29.6 |
| SOAP & REST | 1:30–2:35 | 1:29.6–2:52.2 |
| Données & démo | 2:35–3:10 | 2:52.2–3:25.1 |
| Gemini & conclusion | 3:10–3:40 | 3:25.1–3:55.0 |

La partie SOAP & REST dure environ 1 min 20 au lieu de 1 min 05 : c'est le cœur technique demandé. La durée totale reste sous 4 minutes.

## Régénérer la vidéo

```bash
cd documentation/video_presentation/_source
python tts.py <dossier_travail> +18%          # voix (edge-tts, connexion Internet)
python render.py <dossier_travail> plan        # timeline + piste audio + .srt
python render.py <dossier_travail> scene titre,probleme,archi,xml,xsd,xpath,soap,soap2,rest,pourquoi,bd,demo,ia,fin
python render.py <dossier_travail> final ../Video_ParkSmart_AI.mp4
python captures.py ../Captures_Code            # captures de code annotées
python render.py <dossier_travail> arch ../Architecture_ParkSmart_AI.png
```

Dépendances Python : Pillow, Pygments, numpy, edge-tts, imageio-ffmpeg. Le texte de la narration est dans `_source/narration.py` (texte affiché + variante de prononciation).