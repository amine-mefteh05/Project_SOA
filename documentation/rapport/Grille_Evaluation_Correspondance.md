# ParkSmart AI — Correspondance avec la grille d'évaluation

États : 🟢 réalisé et vérifié · 🟡 partiellement réalisé / à vérifier · 🔴 non réalisé.

## Grille utilisée

- Le seul document de grille présent dans le dépôt, `TPS/Enoncé du mini projet DAR_1.pdf`, est celui d'une **autre matière** (« Développement d'applications réparties » : Socket, RMI, JNDI, CORBA, JMS). Il ne correspond pas à ParkSmart AI, qui repose sur SOAP, REST, XML et JPA.
- Le tableau ci-dessous suit donc la **grille du mini-projet « Architecture SOA et services web »** (10 critères notés sur 2), reprise de `documentation/CONFORMITE_BAREME.md`.
- **À vérifier par l'équipe :** l'énoncé officiel SOA n'est pas dans le dépôt. Les critères ne peuvent donc pas être recoupés avec le document source.

## Correspondance

| # | Critère | Notion du cours | Implémentation dans ParkSmart AI | Fichier / preuve | Rapport | État |
|---|---|---|---|---|---|---|
| 1 | Technologies XML | XML, XSD, XPath | 10 réservations en XML ; XSD avec motifs, énumérations, bornes, `xs:unique` ; validation JAXP (toutes les erreurs, ligne et colonne) ; 5 requêtes XPath dont `count` et `sum` ; JAXB | `xml/*`, `backend/.../xml/*` ; `XmlModuleTest` (9 tests OK) ; `documentation/xml-demo-output.txt` (12 erreurs détectées) | ch. 6 | 🟢 |
| 2 | Compétences techniques de base | orientation service, SOAP, REST | client lié aux seuls contrats ; REST et SOAP partagent la couche `service/*` ; erreurs centralisées ; transactions | `rest/*`, `soap/*`, `service/*`, `ApplicationContext.java` | ch. 3, 4.3 | 🟢 |
| 3 | SOAP avec Jakarta / JAXB | cycle de vie d'un service web | SEI annotée → implémentation → `Endpoint.publish` → WSDL/XSD générés → proxy `wsimport` → `ReservationFault` (`@WebFault`) | `soap/*`, `frontend/src/main/wsdl/*`, `SoapReservationClient.java` ; `SoapServiceIT` (5 tests OK) ; SoapUI : 10 étapes, 32 assertions, 0 échec | ch. 4.2, 7 | 🟢 |
| 4 | REST avec base de données | service REST + persistance | Jersey (Grizzly) → services → repositories JPA → MySQL ; schéma validé au démarrage | `rest/*`, `repository/*`, `model/*`, `database/*` ; `RestApiIT` (6 scénarios OK) ; newman : 69 requêtes, 117 assertions, 0 échec | ch. 4.1, 5 | 🟢 |
| 5 | Exploitation du CRUD | Create, Read, Update, Delete | CRUD parkings, places, utilisateurs, tarifs ; réservations (DELETE = annulation logique) ; codes 200/201/204/400/401/403/404/409 | `ParkingResource.java`, `ReservationResource.java` ; `PersistenceCrudTest` ; `RestApiIT` | ch. 4.1 | 🟢 |
| 6 | Interface graphique au lieu de la console | client graphique | JavaFX, 16 écrans (conducteur + administrateur) | `frontend/src/main/**` ; `UiTourTest` (7 scénarios OK, 21 captures) | ch. 8 | 🟢 |
| 7 | Vidéo explicative | architecture + justification des choix | vidéo de 3 min 55, en 1920×1080 | `documentation/video_presentation/` | — | 🟡 voix de synthèse ; démo à partir de captures réelles |
| 8 | Choix du sujet | originalité, valeur ajoutée | assistant Gemini limité aux données réelles + `AnswerGuard`, QR Code, tarification par type de place, concurrence maîtrisée | `ai/*`, `QrCodeService.java`, `PricingService.java` ; `AssistantServiceTest` (8 tests OK) | ch. 1, 8.3 | 🟢 |
| 9 | Correspondance services web ↔ applications réparties | stub, skeleton, sérialisation, publication | proxy `wsimport` = stub ; runtime JAX-WS = skeleton ; JAXB = sérialisation ; `Endpoint.publish` = publication ; `ReservationFault` = exception distante | rapport § 3.3 et 7.3 ; `documentation/architecture/ARCHITECTURE.md` §7 | ch. 3.3, 7.3 | 🟢 |
| 10 | Évaluation par les pairs | feedback aux autres équipes | grille préparée | `documentation/peer-evaluation/GRILLE_EVALUATION_PAIRS.md` | — | 🔴 à faire par l'équipe |

## Fonctionnalités : état réel

| Fonctionnalité | État |
|---|---|
| XML, XSD, validation, XPath, export JAXB | 🟢 implémenté et testé |
| Service SOAP (3 opérations, fault, WSDL, client `wsimport`) | 🟢 implémenté et testé |
| API REST (CRUD, statistiques, assistant, module XML) | 🟢 implémenté et testé |
| Persistance JPA, transactions, verrou pessimiste | 🟢 implémenté et testé |
| Interface JavaFX | 🟢 implémenté et testé |
| Assistant Gemini, mode secours, garde-fou | 🟢 implémenté et testé |
| Jetons de session | 🟡 en mémoire : perdus au redémarrage du backend |
| Authentification du service SOAP (WS-Security) | 🔴 absent (piste d'amélioration) |

## Sources des résultats

- JUnit : rapports dans `backend/target/surefire-reports/`, relus au moment de la rédaction (49 tests, 0 échec).
- Postman et SoapUI : résultats enregistrés dans `tests/postman/results/` et `tests/soapui/results/`. Ils n'ont pas été relancés pendant la rédaction.
- Les tests ont été exécutés sur MariaDB 10.4 (XAMPP), compatible MySQL.
