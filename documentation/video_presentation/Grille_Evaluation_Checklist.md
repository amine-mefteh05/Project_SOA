# ParkSmart AI — Grille d'évaluation et couverture par la vidéo

Légende : 🟢 ✅ réalisé et vérifié · 🟡 ⚠️ partiellement réalisé ou à vérifier · 🔴 ❌ non réalisé.

## 0. Quelle grille ?

Le fichier fourni `TPS/Enoncé du mini projet DAR_1.pdf` est la grille d'une **autre matière** :
« Développement d'applications réparties » (responsable : Amal ABID). Elle note la maîtrise de Socket, RMI, JNDI,
CORBA ou JMS (10 points sur 20) et demande une vidéo de **2 à 3 minutes**. ParkSmart AI n'utilise aucune de ces
technologies : il s'appuie sur SOAP, REST, XML et JPA. **Appliquée telle quelle, cette grille ne correspond pas au projet.**

L'équipe a donc retenu la **grille du mini-projet « Architecture SOA et services web »** (10 critères notés sur 2), déjà
suivie dans `documentation/CONFORMITE_BAREME.md`. Les critères généraux de la grille DAR qui s'appliquent aussi à la
vidéo (démonstration, explication de l'architecture, justification des choix) sont repris en section 3.

> ⚠️ **À vérifier par l'équipe :**
> - **Durée.** La vidéo dure 3 min 55. Si l'enseignant impose 2 à 3 minutes, il faut la raccourcir.
> - **Noms des enseignants.** La vidéo affiche les noms donnés dans la demande : « Amel Zayeni » (cours) et
>   « Neder Ben Mohamed » (TP). Les PDF des TP écrivent « Corinne Amel ZAYANI » et citent comme enseignantes
>   « Hela Hakim, Rim Mohamed ». Corriger `_source/render.py` (scène `titre`) puis relancer le rendu si nécessaire.

## 1. Grille SOA : critère par critère

| # | Critère (/2) | Attendu | Preuve dans le projet | Moment dans la vidéo | État |
|---|---|---|---|---|---|
| 1 | **Technologies XML** | XML, XSD, XPath | `xml/reservations.xml`, `xml/reservation.xsd` (motifs, énumérations, bornes, `xs:unique`), `XmlValidationService` (SchemaFactory → Validator), `XPathReservationService` (4 requêtes + `count`/`sum`) ; `XmlModuleTest` 9 tests OK ; sortie réelle `documentation/xml-demo-output.txt` (12 erreurs détectées) | 0:50 – 1:29 (lien TP1, XML, XSD, validation, XPath) | 🟢 ✅ |
| 2 | **Compétences techniques de base** | Orientation service, SOAP, REST | Client lié aux seuls contrats ; REST et SOAP partagent la couche `service/*` ; DTO, erreurs centralisées, transactions | 0:30 – 0:50 (architecture), 2:33 – 2:52 (pourquoi les deux) | 🟢 ✅ |
| 3 | **SOAP avec Jakarta / JAXB** | Cycle de vie d'un service web | SEI `ParkingSoapService` (`@WebService`, `@WebMethod`, `@WebParam`), `ParkingSoapServiceImpl`, `SoapServer` (`Endpoint.publish`), WSDL et XSD générés, types JAXB (`ReservationRequest` + adaptateur `xs:dateTime`), proxy `wsimport`, `ReservationFault` (`@WebFault`) ; `SoapServiceIT` 5 tests ; SoapUI 10 étapes / 32 assertions / 0 échec (`tests/soapui/results/`) | 1:29 – 2:11 (frise du TP2, contrat, publication, WSDL, JAXB, proxy et squelette, SOAP Fault) | 🟢 ✅ |
| 4 | **REST avec base de données** | Service REST connecté à une base | Ressources Jersey (`rest/*`) → services → repositories JPA → MySQL ; `RestApiIT` 6 scénarios ; newman 69 requêtes / 117 assertions / 0 échec (`tests/postman/results/`) | 2:11 – 2:33 (REST), 2:52 – 3:08 (base) | 🟢 ✅ |
| 5 | **CRUD** | Create, Read, Update, Delete, bonnes pratiques | `ParkingResource` : POST 201 + `Location`, PUT 200, DELETE 204 ; codes 400/401/403/404/409 ; annulation logique des réservations ; verrou pessimiste + `@Version` | 2:11 – 2:33 (extrait CRUD + tableau des codes) | 🟢 ✅ |
| 6 | **Interface graphique au lieu de la console** | Interface qui remplace la console | JavaFX : 16 écrans ; `UiTourTest` 7 scénarios ; 21 captures réelles (`documentation/screenshots/`) | 3:08 – 3:25 (démonstration), 3:25 – 3:44 (assistant) | 🟢 ✅ |
| 7 | **Vidéo explicative** | Architecture et justification des choix | `Video_ParkSmart_AI.mp4` (3:55, 1920×1080) : problème, architecture, XML, SOAP, REST, pourquoi les deux, base de données, démonstration, Gemini | toute la vidéo | 🟡 ⚠️ une seule voix de synthèse pour toute la vidéo ; démonstration faite à partir de captures réelles, pas d'une capture d'écran en direct |
| 8 | **Choix du sujet** | Originalité, valeur ajoutée | Assistant Gemini limité aux données réelles + `AnswerGuard`, QR Code, tarification par type de place, concurrence maîtrisée | 0:09 – 0:30, 3:25 – 3:44 | 🟢 ✅ |
| 9 | **Correspondance services web ↔ applications réparties** | Lien entre les concepts | Vidéo : proxy (stub) généré par `wsimport`, squelette JAX-WS, publication de l'Endpoint, exception distante (`ReservationFault`). Tableau complet (contrat, stub, squelette, sérialisation, annuaire, transport) : `documentation/architecture/ARCHITECTURE.md` §7 | 1:48 – 2:11 | 🟡 ⚠️ traité brièvement dans la vidéo, en détail dans la documentation |
| 10 | **Évaluation par les pairs** | Feedback aux autres équipes | Grille prête : `documentation/peer-evaluation/GRILLE_EVALUATION_PAIRS.md` | — | 🔴 ❌ à faire par l'équipe |

**Excellence / distinction** (ligne sans points dans la grille SOA) : API externe Gemini avec mode secours et garde-fou
(3:25 – 3:44), concurrence prouvée par un test JUnit à 8 threads (2:52 – 3:08), contrôles d'accès côté serveur
(`@Secured(Role.ADMIN)` et codes 401/403 visibles à 2:11 – 2:33 ; BCrypt et jetons sont documentés dans le README mais
non détaillés dans la vidéo). 🟢 ✅

## 2. État réel des fonctionnalités (aucune n'est présentée au-delà de ce qui existe)

| Fonctionnalité | État | Preuve |
|---|---|---|
| XML, XSD, validation JAXP, XPath, export JAXB | 🟢 implémenté et vérifié | `XmlModuleTest`, `xml-demo-output.txt` |
| Service SOAP (3 opérations, fault, WSDL, client `wsimport`) | 🟢 implémenté et vérifié | `SoapServiceIT`, SoapUI, `soap-client-demo-output.txt` |
| API REST (CRUD parkings, places, réservations, utilisateurs, tarifs, statistiques) | 🟢 implémenté et vérifié | `RestApiIT`, newman |
| Persistance JPA / MySQL, transactions, verrou pessimiste | 🟢 implémenté et vérifié | `PersistenceCrudTest`, `ReservationServiceTest` (concurrence) |
| Interface JavaFX (conducteur + administrateur) | 🟢 implémenté et vérifié | `UiTourTest`, captures |
| Assistant Gemini + mode secours + `AnswerGuard` | 🟢 implémenté et vérifié | `AssistantServiceTest` (8 tests), capture 11 |
| Authentification du service SOAP (WS-Security) | 🔴 absent (limite documentée dans le README) | — |
| Persistance des jetons de session | 🟡 partiel : en mémoire, perdus au redémarrage | README, « Limites connues » |

Résultats de tests : les rapports JUnit `backend/target/surefire-reports/` (49 tests, 0 échec) ont été relus pour
cette vidéo. Les résultats Postman et SoapUI cités sont ceux enregistrés dans `tests/*/results/` ; ils n'ont pas été
relancés pendant la préparation de la vidéo.

## 3. Critères « capsule vidéo » de la grille DAR qui s'appliquent aussi ici

| Critère | Couverture | État |
|---|---|---|
| Qualité et clarté, avec une démonstration | Sous-titres, une notion par scène, démonstration 3:08 – 3:25 et assistant 3:25 – 3:44 (captures réelles) | 🟡 ⚠️ démonstration à partir de captures, pas d'une capture d'écran en direct |
| Explication de l'architecture et justification des choix (interactions, répartition des rôles) | 0:30 – 0:50 et 2:33 – 2:52 ; une seule voix, sans répartition des parties entre les membres | 🟢 ✅ |
| Durée de 2 à 3 minutes | 3:55, conforme à la demande de l'équipe (3 à 4 min) | 🟡 ⚠️ à raccourcir si la grille DAR s'applique |
| Technologies réparties (Socket, RMI, JNDI, CORBA, JMS) | Non utilisées par ParkSmart AI | 🔴 ❌ hors sujet pour ce projet |

## 4. Lien avec les TP (vérifié dans `TPS/`)

| TP | Contenu réel du TP | Réutilisation dans ParkSmart AI | Moment |
|---|---|---|---|
| TP1 — Modélisation XML et XPath | Domaine en XML, schéma XSD, validation avec SchemaFactory / Validator, interrogation avec XPathFactory | `reservations.xml`, `reservation.xsd`, `XmlValidationService`, `XPathReservationService` | 0:50 – 1:29 |
| TP2 — Jakarta XML Web Services (CalculatriceWS) | Interface et classe annotées `@WebService` / `@WebMethod` / `@WebParam`, `Endpoint.publish`, lecture du WSDL et du XSD, tests SoapUI | `ParkingSoapService`, `SoapServer`, WSDL, `tests/soapui/` | 1:29 – 2:11 |
| TP3 — Service REST Calculatrice (JAX-RS / Jersey) | `@Path`, `@GET`, `@QueryParam`, `@Produces`, tests Postman | `rest/*Resource` sur Jersey (serveur Grizzly au lieu de Tomcat), `tests/postman/` | 2:11 – 2:33 |
