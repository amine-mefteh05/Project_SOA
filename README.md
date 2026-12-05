# ParkSmart AI — Smart Parking Management System

**Faculté des Sciences de Sfax** · Département Informatique et Communications · **LSI3** · 2026–2027
**Matière :** Architecture SOA et services web
**Équipe :** Amri Mohamed Amine · Amine Mefteh · Chedi Dammak

![Tableau de bord conducteur](documentation/screenshots/03-conducteur-tableau-de-bord.png)

---

## 1. Présentation

ParkSmart AI est une application de gestion de parkings intelligents. Un **conducteur** recherche un
parking, consulte les places libres et les tarifs, réserve une place, reçoit un **ticket avec QR Code**,
consulte son historique et peut annuler une réservation. Un **assistant intelligent** (API Gemini)
comprend des demandes en langage naturel (« un parking près du centre-ville pour trois heures avec un
budget limité ») et recommande des parkings **à partir des données réelles** de la base.
Un **administrateur** gère les parkings, les places, les réservations, les utilisateurs et les tarifs,
et suit les statistiques.

Le projet démontre une **architecture orientée services** : un client JavaFX consomme un service
**REST** (JSON) et un service **SOAP** (XML/WSDL) qui partagent la même couche métier, avec persistance
**JPA/MySQL** et un module **XML / XSD / XPath**.

## 2. Objectifs pédagogiques

| Objectif | Réalisation |
|---|---|
| XML, XSD, XPath | `xml/reservations.xml`, `xml/reservation.xsd`, validation JAXP, 3 requêtes XPath obligatoires + agrégats |
| Services SOAP (Jakarta XML WS + JAXB) | `ParkingSoapService` : `validateReservation`, `calculatePrice`, `generateTicket`, SOAP Fault `@WebFault`, WSDL publié, client `wsimport` |
| Services REST (Jakarta REST / Jersey) | ~45 endpoints JSON, CRUD complet, codes HTTP 200/201/204/400/401/403/404/409/500 |
| Persistance JPA / MySQL | 5 entités, relations 1-N / 1-1, repositories, transactions, verrou pessimiste |
| Consommation depuis JavaFX | Interface moderne (16 écrans) qui appelle REST et SOAP via des classes clientes dédiées |

## 3. Technologies

| Domaine | Technologie (version) |
|---|---|
| Langage / build | Java 17, Maven 3 (multi-modules) |
| Interface | JavaFX 21.0.5 (FXML + CSS), Ikonli Material Design 2 |
| SOAP | Jakarta XML Web Services 4.0 (Metro `jaxws-rt` 4.0.2), JAXB 4, `jaxws-maven-plugin` (wsimport) |
| REST | Jakarta REST 3.1 — Jersey 3.1.9 sur Grizzly, Jackson 2.17 |
| Persistance | Jakarta Persistence 3.1 — Hibernate 6.6, HikariCP, MySQL Connector/J 8.4 |
| Base de données | MySQL 8 (testé sur **MariaDB 10.4 de XAMPP**, compatible MySQL) |
| XML | JAXP (SchemaFactory, Validator, DOM, XPath), JAXB |
| IA | API Google Gemini (REST `generateContent`, modèle configurable) + mode de secours à base de règles |
| QR Code | ZXing 3.5.3 |
| Sécurité | BCrypt (jBCrypt), jetons Bearer, filtre JAX-RS `@Secured` |
| Tests | JUnit 5, H2 (tests), Postman/newman, SoapUI 5.10 |

Toutes les API utilisent les paquets `jakarta.*` (Jakarta EE 10) : aucun mélange avec `javax.*`
(hormis les API JAXP du JDK `javax.xml.*`, qui font partie de Java SE).

## 4. Architecture

```mermaid
flowchart LR
    UI["JavaFX<br/>(frontend)"] -- "REST / JSON :8080" --> REST["Jersey<br/>rest/*"]
    UI -- "SOAP / XML :8081<br/>proxy wsimport" --> SOAP["JAX-WS<br/>soap/*"]
    REST --> BUS["Couche métier<br/>service/*"]
    SOAP --> BUS
    REST --> AI["Assistant IA<br/>ai/*"] -.-> GEM["Gemini"]
    REST --> XMLM["Module XML<br/>xml/*"]
    AI --> BUS
    BUS --> DAO["Repositories JPA<br/>repository/*"]
    DAO --> DB[("MySQL")]
```

* L'interface **ne touche jamais** à MySQL : elle ne connaît que les URL des services.
* REST et SOAP **partagent** la couche métier (une seule implémentation des règles).
* Diagrammes complets (composants, cas d'utilisation, classes, séquence de réservation, cycle de vie SOAP,
  correspondance SW ↔ applications réparties) : [`documentation/architecture/ARCHITECTURE.md`](documentation/architecture/ARCHITECTURE.md).

## 5. Organisation des dossiers

```text
ParkSmartAI/
├── pom.xml                       POM parent (modules backend + frontend)
├── README.md · .env.example · .gitignore
├── run-backend.cmd · run-frontend.cmd · setup-database.cmd
├── backend/                      Serveur : REST + SOAP + JPA + XML + IA
│   └── src/main/java/com/parksmart/
│       ├── ParkSmartServer.java  point d'entrée (Grizzly + Endpoint.publish)
│       ├── config/               AppConfig (.env), PersistenceConfig, ApplicationContext
│       ├── model/                entités JPA + énumérations
│       ├── dto/                  objets JSON (records)
│       ├── repository/           TransactionManager + repositories JPA
│       ├── service/              règles métier (réservation, prix, ticket, stats…)
│       ├── rest/ (+ error/)      ressources Jersey + gestion centralisée des erreurs
│       ├── soap/ (+ types/)      contrat SEI, implémentation, JAXB, SOAP Fault, publication
│       ├── xml/                  validation XSD, XPath, JAXB, XmlDemo
│       ├── ai/                   assistant (Gemini + règles + garde-fou)
│       ├── security/             BCrypt, jetons, filtre @Secured
│       └── exception/            exceptions métier → HTTP / SOAP Fault
│   └── src/test/java/            49 tests JUnit (H2, serveurs SOAP/REST réels)
├── frontend/                     Client JavaFX
│   ├── src/main/wsdl/            contrat WSDL + XSD (entrée de wsimport)
│   └── src/main/java/com/parksmart/ui/
│       ├── MainApp, Launcher, SoapClientDemo
│       ├── controller/ (driver/, admin/)   contrôleurs des écrans
│       ├── service/              ApiClient, *Api (REST), SoapReservationClient (SOAP)
│       ├── component/            cartes, badges, toasts, dialogues, tableaux
│       ├── navigation/ · model/ · util/
│   └── src/main/resources/       fxml/, css/app.css
│   └── src/test/java/            UiTourTest (parcours complet + captures)
├── xml/                          reservations.xml, reservation.xsd, reservations-invalid.xml, xpath-examples.txt
├── database/                     schema.sql, seed.sql, README.md
├── tests/
│   ├── postman/                  collection (69 requêtes) + résultats newman
│   └── soapui/                   projet SoapUI (10 étapes, 32 assertions) + requêtes + résultats
└── documentation/
    ├── architecture/             ARCHITECTURE.md (diagrammes Mermaid)
    ├── report/                   rapport PDF + source HTML
    ├── presentation/             support de présentation (PPTX + PDF)
    ├── video/                    scénario détaillé de la vidéo
    ├── peer-evaluation/          répartition du travail + grille d'évaluation par les pairs
    ├── screenshots/              captures réelles (générées par UiTourTest)
    ├── CONFORMITE_BAREME.md      tableau de conformité au barème
    └── TESTS.md                  rapport d'exécution des tests
```

## 6. Configuration de MySQL

1. Démarrer MySQL 8 (ou MariaDB/XAMPP).
2. Créer la base et les données :
   ```bat
   setup-database.cmd root
   ```
   ou manuellement :
   ```bash
   mysql -u root -p < database/schema.sql
   mysql -u root -p parksmart < database/seed.sql
   ```
3. Renseigner la connexion dans `.env` (copie de `.env.example`) si elle diffère des valeurs par défaut :
   ```properties
   DB_URL=jdbc:mysql://localhost:3306/parksmart?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8
   DB_USER=root
   DB_PASSWORD=
   ```
Au démarrage, Hibernate **valide** le schéma (`DB_SCHEMA_MODE=validate`) : une différence entre
`schema.sql` et les entités est signalée immédiatement. Détails : [`database/README.md`](database/README.md).

> Les données de démonstration utilisent des dates **relatives à `NOW()`** : il y a toujours des
> réservations passées, en cours et à venir. Rechargez `seed.sql` avant une démonstration.

## 7. Configuration de Gemini

1. Créer une clé sur Google AI Studio.
2. La placer **uniquement** dans `.env` (ignoré par Git) ou dans une variable d'environnement :
   ```properties
   GEMINI_API_KEY=votre_cle
   GEMINI_MODEL=gemini-3.5-flash-lite
   ```
3. Sans clé (ou si l'API ne répond pas), l'assistant passe automatiquement en **mode secours** (règles
   simples) et l'interface l'indique clairement (« Mode secours (règles) »).

**Garanties :** la liste des parkings, les places libres et les prix sont **toujours calculés par le
backend** (MySQL). Gemini ne sert qu'à (1) extraire les critères de la phrase et (2) rédiger
l'explication. Les critères inventés (zone inexistante, durée hors bornes) sont ignorés et la réponse
rédigée est rejetée si elle cite un montant absent des données (`AnswerGuard`).

## 8. Installation

Prérequis : **JDK 17+** (`JAVA_HOME`), **Maven 3.8+**, MySQL 8 / MariaDB, connexion Internet au premier build.

```bash
git clone <url-du-depot> ParkSmartAI && cd ParkSmartAI
copy .env.example .env        # puis adapter si nécessaire
setup-database.cmd root
```

## 9. Compilation

```bash
mvn clean install            # compile les 2 modules + exécute les 49 tests backend (sans MySQL)
mvn -DskipTests clean install
```

## 10. Lancement du backend

```bash
run-backend.cmd
# ou : mvn -pl backend -am compile exec:java
```
Console attendue :
```text
  ParkSmart AI backend démarré
  REST  : http://localhost:8080/api/parkings   (santé : http://localhost:8080/api/health)
  SOAP  : http://localhost:8081/ws/parking
  WSDL  : http://localhost:8081/ws/parking?wsdl
  IA    : Assistant Gemini actif
```
Option démonstration : `SOAP_DUMP=true` affiche les enveloppes SOAP reçues et envoyées.

## 11. Lancement du frontend

Backend démarré au préalable :
```bash
run-frontend.cmd
# ou : mvn -pl frontend -am compile javafx:run
```
Démo console du client SOAP (proxy wsimport, enveloppes affichées) :
```bash
mvn -q -pl frontend exec:java -Dexec.mainClass=com.parksmart.ui.SoapClientDemo -Dexec.args="5 82"
```
Démo console du module XML :
```bash
mvn -q -pl backend exec:java -Dexec.mainClass=com.parksmart.xml.XmlDemo
```

## 12. Accès au WSDL

* WSDL : <http://localhost:8081/ws/parking?wsdl>
* Schéma des types : <http://localhost:8081/ws/parking?xsd=1>
* Copie versionnée (entrée de `wsimport`) : `frontend/src/main/wsdl/ParkingService.wsdl`

| Opération | Entrée | Sortie | SOAP Fault (`ReservationFault`) |
|---|---|---|---|
| `validateReservation` | `reservationRequest` (userId, spotId, startTime, durationHours, vehiclePlate) | `validationResult` (valid, error*, endTime, estimatedPrice…) | `INVALID_REQUEST` |
| `calculatePrice` | parkingId, durationHours, spotType | `priceQuote` (tarifs, coefficient, détail du calcul) | `VALIDATION_ERROR`, `PARKING_NOT_FOUND` |
| `generateTicket` | reservationId | `ticket` (numéro, période, QR Code PNG en base64Binary) | `RESERVATION_NOT_FOUND`, `RESERVATION_NOT_CONFIRMED` |

## 13. Endpoints REST

Base : `http://localhost:8080/api` · JSON · authentification `Authorization: Bearer <token>` (obtenu par `/auth/login`).

| Méthode | Chemin | Accès | Description |
|---|---|---|---|
| GET | `/health` | public | État du serveur et de la base |
| POST | `/auth/login` · `/auth/register` | public | Connexion (200/401) · inscription conducteur (201/400/409) |
| GET · POST | `/auth/me` · `/auth/logout` | connecté | Profil · déconnexion (204) |
| GET | `/parkings` `?city&zone&q&all` | public | Liste des parkings avec places libres maintenant |
| GET | `/parkings/search` `?city&zone&start&duration&spotType&maxPrice` | public | **Parkings disponibles** sur une période, triés par prix |
| GET | `/parkings/{id}` · `/parkings/{id}/spots?start&duration` · `/parkings/filters` | public | Détail · places avec disponibilité · filtres |
| POST · PUT · DELETE | `/parkings` · `/parkings/{id}` | ADMIN | CRUD (201 / 200 / 204, 409 si historique) |
| GET | `/spots` `?parkingId&type&status` · `/spots/{id}` | public | Places |
| POST · PUT · DELETE | `/spots` · `/spots/{id}` | ADMIN | CRUD des places |
| GET | `/reservations` `?userId&parkingId&status` | connecté | ADMIN : toutes ; DRIVER : les siennes |
| GET | `/reservations/me` · `/users/{id}/reservations` | propriétaire / ADMIN | **Réservations d'un utilisateur** |
| GET | `/reservations/{id}` · `/reservations/{id}/ticket` | propriétaire / ADMIN | Détail · ticket + QR Code |
| POST | `/reservations` | connecté | Création (201, 400, **409 conflit**) |
| PUT | `/reservations/{id}` | propriétaire / ADMIN | Modification (recalcul du prix, contrôle des conflits) |
| DELETE · PUT | `/reservations/{id}` · `/reservations/{id}/cancel` | propriétaire / ADMIN | **Annulation** logique (204 / 200), historique conservé |
| GET · PUT | `/tariffs` · `/tariffs/{parkingId}` · `/tariffs/quote` | public / ADMIN | **Gestion des tarifs** et devis |
| GET · POST · PUT · DELETE | `/users` · `/users/{id}` | ADMIN | **Gestion des utilisateurs** |
| GET | `/stats` | ADMIN | **Statistiques** (occupation, revenus, statuts, activité) |
| GET · POST | `/assistant/status` · `/assistant/ask` | public / connecté | Assistant intelligent |
| GET | `/tickets/{numero}/qrcode` · `/tickets/verify?code=` | connecté / ADMIN | Image PNG · contrôle d'un QR scanné |
| GET · POST | `/xml/validate` · `/xml/reservations?id|statut|minDuree` · `/xml/export` | ADMIN | Module XML |

Format d'erreur unique : `{"status":409,"code":"RESERVATION_CONFLICT","message":"…","details":[],"path":"/reservations","timestamp":"…"}`

## 14. Tests

| Campagne | Commande | Résultat obtenu |
|---|---|---|
| Unitaires + intégration backend (XML, JPA, règles métier, concurrence, SOAP réel, REST réel, IA) | `mvn -pl backend test` | **49 tests, 0 échec** |
| Interface JavaFX de bout en bout (backend + MySQL démarrés) | `mvn -pl frontend test -Pui-tests` | **7 scénarios, 0 échec**, 21 captures |
| API REST (Postman) | `npx newman run tests/postman/ParkSmartAI.postman_collection.json` | **69 requêtes, 117 assertions, 0 échec** |
| Service SOAP (SoapUI) | `testrunner.bat tests/soapui/ParkSmartAI-soapui-project.xml` | **10 étapes, 32 assertions, 0 échec** |

Détail, preuves et limites : [`documentation/TESTS.md`](documentation/TESTS.md).

## 15. Comptes de démonstration

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Administrateur | `admin@parksmart.tn` | `Admin@2026` |
| Conducteur (démo principale) | `conducteur@parksmart.tn` | `Driver@2026` |
| Autres conducteurs | `mariem.trabelsi@…`, `ahmed.kammoun@…`, `salma.chaabane@…`, `omar.jlassi@…`, `ines.feki@parksmart.tn` | `Driver@2026` |
| Compte désactivé (test 401) | `karim.ayadi@parksmart.tn` | `Driver@2026` |

L'écran de connexion propose deux boutons « Comptes de démonstration » qui remplissent les champs.

## 16. Fonctionnalités réalisées

**Conducteur** : connexion / inscription · tableau de bord (stationnements en cours, à venir, dépenses,
recommandations) · recherche multicritère (ville, zone, date, heure, durée, type, budget) · liste des
parkings disponibles · détails d'un parking (plan des places coloré par disponibilité, tarifs,
coefficients) · calcul du prix **par SOAP** · validation **par SOAP** · réservation **par REST** avec
confirmation · ticket **par SOAP** avec QR Code (enregistrable en PNG) · historique filtrable ·
annulation · assistant intelligent (Gemini ou secours).

**Administrateur** : tableau de bord (8 indicateurs, graphiques statuts et occupation, dernières
réservations) · CRUD parkings · CRUD places (mise hors service) · gestion des réservations (filtres,
ticket, annulation) · CRUD utilisateurs (rôles, désactivation) · gestion des tarifs + simulateur SOAP ·
statistiques (activité J-6→J+7, revenus et occupation par parking) · module XML (validation XSD, XPath,
export JAXB de la base).

**Transversal** : mots de passe BCrypt · autorisations vérifiées côté serveur (401/403) · secrets dans
`.env` · détection des conflits protégée contre la concurrence · passage automatique des réservations
échues en `TERMINEE` · erreurs JSON uniformes et SOAP Faults typés.

### Limites connues

* Les jetons de session sont conservés en mémoire : un redémarrage du backend déconnecte les utilisateurs.
* Le service SOAP n'exige pas d'authentification (WS-Security non mis en œuvre) ; il n'expose ni mot de passe
  ni donnée personnelle. Piste d'amélioration documentée.
* Avec MariaDB 10.4, Hibernate affiche un avertissement de version (MariaDB s'annonce « 5.5.5 » au pilote
  MySQL) ; toutes les fonctionnalités et tous les tests ont été exécutés sans erreur dans cet environnement.

## Documentation complémentaire

* Architecture et diagrammes : `documentation/architecture/ARCHITECTURE.md`
* Rapport : `documentation/report/Rapport_ParkSmartAI.pdf`
* Scénario vidéo : `documentation/video/SCENARIO_VIDEO.md`
* Conformité au barème : `documentation/CONFORMITE_BAREME.md`
* Répartition du travail et évaluation par les pairs : `documentation/peer-evaluation/`
