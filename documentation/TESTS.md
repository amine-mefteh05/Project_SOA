# ParkSmart AI — Rapport d'exécution des tests

**Date d'exécution :** 4 décembre 2026 (version finale du code).
**Environnement :** Windows 11, JDK Temurin 17.0.21, Maven 3.10, MariaDB 10.4.32 (XAMPP, compatible MySQL),
JavaFX 21.0.5, SoapUI 5.10.0, newman 6, clé Gemini configurée (modèle `gemini-3.5-flash-lite`).

Tous les résultats ci-dessous ont été **réellement exécutés** ; aucun n'est estimé.

## 1. Synthèse

| Campagne | Commande | Résultat |
|---|---|---|
| Build complet + tests backend | `mvn clean install` | BUILD SUCCESS — **49 tests, 0 échec, 0 erreur** |
| Interface JavaFX de bout en bout | `mvn -pl frontend test -Pui-tests` | **7 scénarios, 0 échec** — 21 captures |
| API REST (Postman / newman) | `npx newman run tests/postman/ParkSmartAI.postman_collection.json` | **69 requêtes, 117 assertions, 0 échec** |
| Service SOAP (SoapUI) | `testrunner.bat tests/soapui/ParkSmartAI-soapui-project.xml` | **4 cas, 10 étapes, 32 assertions, 0 échec** |
| Démo XML (console) | `mvn -q -pl backend exec:java -Dexec.mainClass=com.parksmart.xml.XmlDemo` | sortie : `documentation/xml-demo-output.txt` |
| Client SOAP généré par wsimport (console) | `SoapClientDemo 5 82` | sortie : `documentation/soap-client-demo-output.txt` |

## 2. Tests backend (JUnit 5)

Les tests utilisent une base **H2 en mémoire** (mode MySQL, schéma créé à partir des entités) : ils
s'exécutent sans MySQL. Les tests `*IT` démarrent de **vrais serveurs** (Endpoint JAX-WS et Grizzly/Jersey)
sur des ports libres et les appellent par HTTP.

| Classe | Tests | Ce qui est vérifié |
|---|---|---|
| `XmlModuleTest` | 9 | XML valide ; XML invalide (≥ 6 erreurs localisées) ; XML mal formé ; XPath par id (avec protection contre l'injection), confirmées (5), durée > 2 (6) ; `count` = 10, `sum` = 37.88 ; JAXB lecture puis écriture validée ; JAXB refuse un objet non conforme |
| `PersistenceCrudTest` | 4 | CRUD parking avec cascade sur les places ; CRUD utilisateur + contrainte d'unicité ; relations réservation → utilisateur / place / parking / ticket ; recherches par filtre |
| `PricingServiceTest` | 5 | Prix horaire ; plafond journalier ; jours + heures restantes ; coefficients STANDARD / ELECTRIQUE / PMR / COMPACT ; durées hors bornes |
| `ReservationServiceTest` | 11 | Création (référence, prix, ticket) ; **chevauchement → 409** ; périodes adjacentes acceptées ; annulation conservée + place libérée + double annulation refusée ; validation (4 erreurs) ; propriété (403) ; modification avec recalcul et conflit ; validation SOAP sans écriture ; **8 réservations simultanées → 1 seule réussit** ; QR Code décodé = contenu sans donnée personnelle ; planificateur `TERMINEE` |
| `StatisticsServiceTest` | 1 | Occupation, places libres, revenus (annulations exclues), taux, activité sur 14 jours |
| `AssistantServiceTest` | 8 | Extraction de la phrase du cahier des charges (Centre-ville, 3 h, budget limité) ; budget, heure, type ; synonymes ; mode secours signalé ; recommandations issues de la base ; aucune disponibilité inventée ; garde-fou des montants ; lecture de la réponse Gemini ; rejet des zones inventées |
| `SoapServiceIT` | 5 | WSDL publié (3 opérations + fault) ; `calculatePrice` ; `validateReservation` valide / invalide ; `generateTicket` (QR décodable, idempotent) ; **SOAP Faults** `RESERVATION_NOT_FOUND`, `VALIDATION_ERROR`, `RESERVATION_NOT_CONFIRMED` |
| `RestApiIT` | 6 | Authentification (200, 400, 401, 201, 409) ; CRUD parkings (401, 403, 201 + Location, 200, 409, 400, 204, 404) ; CRUD places ; cycle de vie d'une réservation (201, 409, 400 JSON mal formé, 400 date, 200, 403, PUT, DELETE 204, 409) ; recherche, tarifs, statistiques, utilisateurs, URL inconnue (404) ; assistant et module XML |

## 3. Test de l'interface JavaFX (`UiTourTest`)

Le test lance la **vraie application** contre le backend et MySQL, agit sur les composants (saisie,
boutons, clic sur une place, fenêtres de confirmation) et vérifie l'état de chaque écran.

| Scénario | Vérifications | Captures |
|---|---|---|
| Connexion conducteur | Statut serveur affiché ; onglet inscription ; connexion ; tableau de bord chargé | 01, 02, 03 |
| Recherche | Résultats affichés avec boutons « Réserver » | 04 |
| Réservation complète | Plan des places ; prix **SOAP** affiché ; validation **SOAP** ; fenêtre de confirmation ; création **REST** ; ticket **SOAP** (numéro `TCK-`, « Ticket valide ») | 05, 06, 07 |
| Historique et annulation | Tableau rempli ; confirmation ; notification d'annulation | 08, 09, 10 |
| Assistant | Statut Gemini ; réponse avec recommandations cliquables | 11 |
| Administrateur | Tableau de bord ; parkings ; places ; réservations ; utilisateurs ; tarifs + simulation SOAP ; statistiques | 12 à 18 |
| Module XML | Validation XSD du document invalide ; XPath `statut='CONFIRMEE'` = 5 nœuds | 19, 20 |

## 4. Postman (newman)

Exécuté contre le backend réel connecté à MariaDB, après rechargement de `seed.sql`.
Résultat complet : `tests/postman/results/newman-report.txt` (format JUnit : `newman-junit.xml`).

```text
requests      69 executed, 0 failed
assertions   117 executed, 0 failed
```

Couverture : santé, authentification, CRUD parkings / places / utilisateurs, réservations (création,
**conflit 409**, données invalides 400, JSON mal formé 400, sans jeton 401, accès interdit 403, ressource
inexistante 404, modification, ticket, annulation DELETE 204, double annulation 409, place libérée),
tarifs, statistiques, assistant, module XML.

## 5. SoapUI

Résultat : `tests/soapui/results/TEST-ParkSmart_SOAP_TestSuite.xml` et `testrunner-console.txt`.

```text
Total TestCases: 4 (0 failed) · Total TestSteps: 10 · Total Request Assertions: 32 · Total Failed Assertions: 0
```

## 6. Anomalies détectées par les tests puis corrigées

| Anomalie | Détectée par | Correction |
|---|---|---|
| Le code d'erreur reprenait l'accent du nom (`RÉSERVATION_NOT_FOUND`) | `SoapServiceIT` | Normalisation ASCII du code dans `ResourceNotFoundException` |
| Requêtes REST bloquées (délai dépassé) avec `java.net.http.HttpClient` | `RestApiIT` | Le client tentait une mise à niveau HTTP/2 non gérée par Grizzly : HTTP/1.1 forcé (test + `ApiClient` du frontend) |
| `xs:dateTime` invalide envoyé au service SOAP (`2026-12-05T10:00`, sans secondes) | `UiTourTest` + `SoapClientDemo` | Format explicite `yyyy-MM-dd'T'HH:mm:ss` dans `SoapReservationClient` |
| Textes invisibles (messages de l'assistant, légendes) dans les zones défilantes | Captures de `UiTourTest` | `-fx-background` des `ScrollPane` défini sur une couleur claire (JavaFX en déduit la couleur du texte) |
| Libellés et boutons rétrécis (« … ») | Captures de `UiTourTest` | `setMinWidth(USE_PREF_SIZE)` |
| Dates de création futures dans les données de démonstration | Test SOAP manuel (`issuedAt` futur) | Générateur de `seed.sql` corrigé |
| Préfixe technique `cvc-… :` non retiré des messages XSD en français | Démo XML | Expression régulière adaptée |
| Markdown (`**`) dans les réponses de Gemini | Capture de l'assistant | Nettoyage du texte côté serveur |

## 7. Ce qui n'a pas pu être testé ou reste à la charge de l'équipe

* **MySQL 8 « officiel »** : les tests ont été exécutés sur **MariaDB 10.4** (XAMPP), seul SGBD compatible
  MySQL présent sur la machine. Le pilote `mysql-connector-j` et le dialecte `MySQLDialect` visent MySQL 8 ;
  Hibernate affiche un avertissement de version sur MariaDB 10.4, sans impact sur les fonctionnalités testées.
* **Mode Gemini** : testé avec la clé fournie (critères extraits, réponse rédigée, garde-fou validé). Les
  réponses du modèle varient d'un appel à l'autre ; seuls les critères et les recommandations (issus de la
  base) sont déterministes. Le **mode secours** est couvert par les tests unitaires (sans clé).
* **Vidéo, dépôt GitHub et évaluation des autres équipes** : livrables à produire par l'équipe.
* **Test d'interface** : il s'exécute sur un poste avec écran (fenêtre JavaFX visible pendant ~35 s) ;
  il n'est pas lancé par `mvn install` (profil `ui-tests`).
