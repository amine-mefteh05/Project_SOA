# ParkSmart AI — Architecture logicielle

> Ce document décrit l'architecture **réellement implémentée**. Tous les noms de classes, de paquets
> et d'URL correspondent au code source du dépôt.

## 1. Vue d'ensemble

ParkSmart AI suit une **architecture orientée services (SOA) en couches**. Le client JavaFX ne connaît
que des **contrats de services** : il consomme un service **REST** (JSON) et un service **SOAP**
(XML, contrat WSDL). Il n'a **aucun accès** à MySQL. Les deux services partagent **la même couche
métier**, donc les règles de gestion ne sont écrites qu'une fois.

```mermaid
flowchart TB
    subgraph CLIENT["Poste client : application JavaFX (module frontend)"]
        UI["Écrans FXML + contrôleurs<br/>(controller/*)"]
        SVC["Clients de services<br/>ParkingApi, ReservationApi, AdminApi,<br/>AssistantApi (REST/JSON)"]
        SOAPC["SoapReservationClient<br/>proxy généré par wsimport (WSDL)"]
        UI --> SVC
        UI --> SOAPC
    end

    subgraph SERVER["Serveur : backend Java 17 (module backend, un seul processus)"]
        REST["Couche REST : Jersey 3 sur Grizzly<br/>http://localhost:8080/api<br/>ressources rest/*, filtre de sécurité, mappers d'erreurs"]
        SOAP["Couche SOAP : JAX-WS (Metro)<br/>http://localhost:8081/ws/parking?wsdl<br/>ParkingSoapService / ParkingSoapServiceImpl"]
        BUS["Couche métier : service/*<br/>ReservationService, PricingService, TicketService,<br/>ParkingService, StatisticsService, AuthService…"]
        AI["Module IA : ai/*<br/>AssistantService, GeminiClient, règles de secours"]
        XML["Module XML : xml/*<br/>JAXP (XSD, XPath) + JAXB"]
        DAO["Accès aux données : repository/*<br/>JPA / Hibernate 6 + TransactionManager"]
        REST --> BUS
        SOAP --> BUS
        REST --> AI
        REST --> XML
        AI --> BUS
        BUS --> DAO
        XML --> DAO
    end

    DB[("MySQL 8 / MariaDB<br/>base parksmart<br/>users, parking, parking_spot,<br/>reservation, ticket")]
    GEM["API Google Gemini<br/>(facultative)"]
    FILES["xml/reservations.xml<br/>xml/reservation.xsd"]

    SVC -- "HTTP + JSON<br/>Bearer token" --> REST
    SOAPC -- "HTTP + SOAP 1.1 (XML)" --> SOAP
    DAO -- "JDBC (HikariCP)" --> DB
    AI -. "HTTPS (clé GEMINI_API_KEY)" .-> GEM
    XML --> FILES
```

### Rôle de chaque composant

| Composant | Paquet / fichier | Rôle |
|---|---|---|
| Interface JavaFX | `frontend/.../ui/controller`, `resources/fxml`, `resources/css/app.css` | Affichage, saisie, navigation. Aucune règle métier ni SQL. |
| Couche de communication (client) | `frontend/.../ui/service` | `ApiClient` (HTTP/JSON, jeton) et `SoapReservationClient` (proxy JAX-WS généré). Les contrôleurs n'appellent jamais le réseau directement. |
| Couche REST | `backend/.../rest` | Ressources Jakarta REST (`@Path`, `@GET`…), JSON (Jackson), codes HTTP, gestion centralisée des erreurs (`rest/error`). |
| Couche SOAP | `backend/.../soap` | Contrat `ParkingSoapService` (`@WebService`), implémentation, types JAXB (`soap/types`), SOAP Fault `ReservationFault` (`@WebFault`), publication `SoapServer`. |
| Couche métier | `backend/.../service` | Règles de gestion : validation, tarification, conflits, annulation, tickets, statistiques. **Partagée** par REST et SOAP. |
| Accès aux données | `backend/.../repository` | Repositories JPA (CRUD + requêtes JPQL), `TransactionManager` (transactions explicites). |
| Modèle | `backend/.../model` | Entités JPA `User`, `Parking`, `ParkingSpot`, `Reservation`, `Ticket` + énumérations. |
| Module XML | `backend/.../xml`, dossier `xml/` | Validation XSD (JAXP `SchemaFactory`/`Validator`), XPath (`javax.xml.xpath`), export/lecture JAXB. |
| Module IA | `backend/.../ai` | Compréhension du langage naturel (Gemini ou règles), recommandations **issues de la base**, garde-fou anti-hallucination. |
| Sécurité | `backend/.../security` | BCrypt, jetons de session, filtre `AuthenticationFilter` + annotation `@Secured(Role…)`. |
| Configuration | `backend/.../config` | `AppConfig` (variables d'environnement / `.env`), `PersistenceConfig`, `ApplicationContext` (assemblage). |

### Pourquoi cette séparation ?

* **Couplage faible** : le client dépend d'un *contrat* (WSDL, ressources REST), pas de l'implémentation.
  On peut changer la base ou réécrire un service sans toucher au client.
* **Une seule source de vérité métier** : `ReservationService` est appelé par REST (création) **et** par
  SOAP (`validateReservation`). La règle « pas de chevauchement » n'existe qu'à un seul endroit.
* **Sécurité** : JavaFX ne possède aucun identifiant MySQL. Toutes les autorisations sont vérifiées par le serveur.
* **Testabilité** : chaque couche est testée séparément (JUnit), puis de bout en bout (Postman, SoapUI, test JavaFX).

## 2. Diagramme de composants

```mermaid
flowchart LR
    subgraph frontend
        MainApp --> Navigator
        Navigator --> Controllers["Contrôleurs JavaFX"]
        Controllers --> ApiClient
        Controllers --> SoapReservationClient
        SoapReservationClient --> Proxy["Proxy wsimport<br/>ParkingService / ParkingSoapService"]
    end
    subgraph backend
        ParkSmartServer --> RestApplication
        ParkSmartServer --> SoapServer
        RestApplication --> Resources["ParkingResource, SpotResource,<br/>ReservationResource, UserResource,<br/>TariffResource, StatsResource,<br/>AssistantResource, XmlResource, AuthResource"]
        RestApplication --> AuthenticationFilter
        SoapServer --> ParkingSoapServiceImpl
        Resources --> Services["Services métier"]
        ParkingSoapServiceImpl --> Services
        Services --> Repositories
        Repositories --> TransactionManager
        TransactionManager --> EMF["EntityManagerFactory (Hibernate)"]
    end
    ApiClient -- "REST/JSON :8080" --> RestApplication
    Proxy -- "SOAP/XML :8081" --> SoapServer
    EMF --> MySQL[(MySQL)]
```

## 3. Diagramme de cas d'utilisation

```mermaid
flowchart LR
    D(("👤 Conducteur<br/>DRIVER"))
    A(("🛡️ Administrateur<br/>ADMIN"))
    G(["Gemini<br/>(système externe)"])

    subgraph ParkSmart AI
        UC1([S'inscrire / se connecter])
        UC2([Rechercher un parking disponible])
        UC3([Consulter places et tarifs])
        UC4([Calculer le prix — SOAP])
        UC5([Réserver une place])
        UC6([Obtenir le ticket QR Code — SOAP])
        UC7([Consulter l'historique])
        UC8([Annuler une réservation])
        UC9([Interroger l'assistant intelligent])
        UC10([Gérer les parkings])
        UC11([Gérer les places])
        UC12([Gérer les réservations])
        UC13([Gérer les utilisateurs])
        UC14([Gérer les tarifs])
        UC15([Consulter les statistiques])
        UC16([Valider / interroger le XML])
    end

    D --- UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7 & UC8 & UC9
    A --- UC1 & UC10 & UC11 & UC12 & UC13 & UC14 & UC15 & UC16
    UC5 -.->|include| UC4
    UC5 -.->|include| UC6
    UC9 -.- G
```

## 4. Diagramme de classes (modèle de données)

```mermaid
classDiagram
    direction LR
    class User {
        Long id
        String fullName
        String email
        String passwordHash
        String phone
        Role role
        boolean active
        LocalDateTime createdAt
    }
    class Parking {
        Long id
        String code
        String name
        String address
        String city
        String zone
        BigDecimal hourlyRate
        BigDecimal dailyRate
        boolean covered
        boolean evCharging
        boolean active
        addSpot(ParkingSpot)
    }
    class ParkingSpot {
        Long id
        String code
        int level
        SpotType type
        SpotStatus status
    }
    class Reservation {
        Long id
        String reference
        LocalDateTime startTime
        LocalDateTime endTime
        int durationHours
        BigDecimal price
        ReservationStatus status
        String vehiclePlate
        LocalDateTime cancelledAt
        int version
        overlaps(start, end) boolean
    }
    class Ticket {
        Long id
        String ticketNumber
        String qrToken
        LocalDateTime issuedAt
        LocalDateTime validUntil
        qrContent() String
    }
    class Role {
        <<enumeration>>
        ADMIN
        DRIVER
    }
    class SpotType {
        <<enumeration>>
        STANDARD
        COMPACT
        ELECTRIQUE
        PMR
    }
    class SpotStatus {
        <<enumeration>>
        EN_SERVICE
        HORS_SERVICE
    }
    class ReservationStatus {
        <<enumeration>>
        CONFIRMEE
        ANNULEE
        TERMINEE
    }

    Parking "1" *-- "0..*" ParkingSpot : possède
    User "1" -- "0..*" Reservation : effectue
    ParkingSpot "1" -- "0..*" Reservation : concerne
    Reservation "1" -- "0..1" Ticket : génère
    User ..> Role
    ParkingSpot ..> SpotType
    ParkingSpot ..> SpotStatus
    Reservation ..> ReservationStatus
```

### Couche métier (extrait)

```mermaid
classDiagram
    direction TB
    class ReservationService {
        create(UserPrincipal, ReservationRequest) ReservationDto
        validate(userId, spotId, start, duration, plate) ValidationReport
        update(UserPrincipal, id, ReservationRequest) ReservationDto
        cancel(UserPrincipal, id) ReservationDto
        completeExpiredReservations() int
    }
    class PricingService {
        calculate(Parking, SpotType, hours) PriceCalculation
    }
    class TicketService {
        issue(Reservation) Ticket
        generateForReservation(id) TicketDto
        verify(code) TicketDto
    }
    class ParkingSoapService {
        <<interface>>
        validateReservation(request) ValidationResult
        calculatePrice(parkingId, duration, type) PriceQuote
        generateTicket(reservationId) TicketInfo
    }
    class ParkingSoapServiceImpl
    class ReservationResource {
        <<REST /api/reservations>>
    }
    ParkingSoapServiceImpl ..|> ParkingSoapService
    ParkingSoapServiceImpl --> ReservationService
    ParkingSoapServiceImpl --> TicketService
    ReservationResource --> ReservationService
    ReservationService --> PricingService
    ReservationService --> TicketService
    ReservationService --> ReservationRepository
    ReservationService --> ParkingSpotRepository
```

## 5. Diagramme de séquence : réservation d'une place

Enchaînement réellement exécuté par `ParkingDetailsController` (frontend) :

```mermaid
sequenceDiagram
    autonumber
    actor C as Conducteur
    participant UI as JavaFX<br/>ParkingDetailsController
    participant SC as SoapReservationClient<br/>(proxy wsimport)
    participant WS as SOAP<br/>ParkingSoapServiceImpl
    participant AC as ApiClient (REST)
    participant R as REST<br/>ReservationResource
    participant RS as ReservationService
    participant DB as MySQL

    C->>UI: choisit une place, une date, une durée
    UI->>AC: GET /parkings/{id}/spots?start&duration
    AC->>R: HTTP GET (JSON)
    R->>DB: places + réservations confirmées qui chevauchent
    R-->>UI: places avec available=true/false
    C->>UI: « Calculer le prix »
    UI->>SC: calculatePrice(parkingId, durée, type)
    SC->>WS: enveloppe SOAP calculatePrice
    WS-->>SC: priceQuote (JAXB → XML)
    C->>UI: « Réserver cette place »
    UI->>SC: validateReservation(request)
    SC->>WS: SOAP validateReservation
    WS->>RS: validate(...) sans enregistrement
    RS-->>WS: ValidationReport (valid / erreurs)
    WS-->>UI: validationResult
    UI->>C: fenêtre de confirmation (récapitulatif + montant)
    C->>UI: confirme
    UI->>AC: POST /reservations {spotId, startTime, durationHours, plate}
    AC->>R: HTTP POST + Authorization: Bearer
    R->>RS: create(principal, request)
    activate RS
    RS->>DB: BEGIN puis SELECT … FROM parking_spot WHERE id=? FOR UPDATE
    RS->>DB: SELECT réservations CONFIRMEE qui chevauchent
    alt chevauchement
        RS-->>R: ConflictException → 409 RESERVATION_CONFLICT
    else place libre
        RS->>DB: INSERT reservation (prix PricingService) + INSERT ticket puis COMMIT
        RS-->>R: ReservationDto
        R-->>UI: 201 Created + Location
    end
    deactivate RS
    UI->>SC: generateTicket(reservationId)
    SC->>WS: SOAP generateTicket
    WS-->>UI: ticket (numéro, QR Code PNG en base64Binary)
    UI->>C: écran du ticket avec QR Code
```

## 6. Cycle de vie du service web SOAP (Jakarta XML Web Services)

```mermaid
flowchart LR
    A["1. Contrat Java (SEI)<br/>ParkingSoapService<br/>@WebService @WebMethod @WebParam"] --> B["2. Implémentation<br/>ParkingSoapServiceImpl<br/>(endpointInterface)"]
    B --> C["3. Publication<br/>Endpoint.create(impl).publish(url)<br/>SoapServer"]
    C --> D["4. WSDL + XSD générés<br/>/ws/parking?wsdl<br/>/ws/parking?xsd=1"]
    D --> E["5. Génération du client<br/>wsimport (jaxws-maven-plugin)<br/>→ proxy ParkingService"]
    E --> F["6. Invocation<br/>port.calculatePrice(…)<br/>JAXB : objet ⇄ XML"]
    F --> G["7. Réponse ou SOAP Fault<br/>ReservationFault (@WebFault)<br/>detail = ReservationFaultInfo"]
    G --> H["8. Arrêt<br/>endpoint.stop()<br/>(hook d'arrêt du serveur)"]
```

* **Contrat** : l'interface annotée définit les opérations ; JAX-WS produit le **WSDL**
  (`portType`, `binding` document/literal, `service`) et le **XSD** des types JAXB.
* **Proxy client** : `wsimport` lit le WSDL (copie versionnée dans `frontend/src/main/wsdl`) et génère
  `ParkingService`, `ParkingSoapService`, les classes JAXB et l'exception `ReservationFault`.
  L'appel `port.generateTicket(5)` ressemble à un appel local mais envoie une enveloppe SOAP sur HTTP.
* **JAXB** : `LocalDateTime` ↔ `xs:dateTime` grâce à `LocalDateTimeAdapter`, `byte[]` ↔ `xs:base64Binary`
  (image du QR Code), `BigDecimal` ↔ `xs:decimal`.

## 7. Correspondance entre services web et applications réparties

Les services web sont une forme d'**application répartie** : un client et un serveur, sur des machines
potentiellement différentes, communiquent par messages à travers le réseau.

| Concept des applications réparties | Équivalent RMI / CORBA (cours DAR) | Réalisation dans ParkSmart AI |
|---|---|---|
| Interface distante (contrat) | Interface `Remote` / IDL | WSDL généré depuis `ParkingSoapService` ; ressources REST documentées |
| Stub / proxy client | Stub RMI, stub CORBA | Proxy `wsimport` (`ParkingService.getParkingServicePort()`) |
| Squelette serveur | Skeleton / POA | Runtime JAX-WS (Metro) et Jersey qui désérialisent puis appellent l'implémentation |
| Sérialisation | Sérialisation Java / CDR | XML via JAXB (SOAP), JSON via Jackson (REST) |
| Annuaire / localisation | `rmiregistry`, JNDI, service de nommage | URL du WSDL (`…/ws/parking?wsdl`) et URL de base REST (configurables) |
| Transport | JRMP, IIOP | HTTP |
| Exceptions distantes | `RemoteException` | SOAP Fault (`ReservationFault`) / codes HTTP 4xx-5xx |
| Concurrence côté serveur | Un thread par appel RMI | Pool de threads (`Endpoint.setExecutor`, Grizzly) + transactions et verrou `SELECT … FOR UPDATE` |
| Hétérogénéité | Java ↔ Java (RMI), multi-langage (CORBA) | Tout client SOAP/REST (Java, SoapUI, Postman, Python…) : interopérabilité par standards ouverts |

**SOAP ou REST ?** SOAP apporte un **contrat formel** (WSDL/XSD), des types stricts, des faults typés :
il est utilisé pour les opérations « transactionnelles » critiques (validation, calcul du prix, ticket).
REST est plus **léger** (JSON, verbes HTTP, ressources) : il est utilisé pour le CRUD et la navigation.
Les deux exposent la **même logique métier**, ce qui illustre le principe SOA de **réutilisation des services**.

## 8. Règles métier et leur emplacement

| N° | Règle | Implémentation | Test |
|---|---|---|---|
| 1 | Un parking possède plusieurs places | `Parking.spots` `@OneToMany(cascade=ALL, orphanRemoval)` | `PersistenceCrudTest.crudParkingAvecCascadeSurLesPlaces` |
| 2 | Un utilisateur effectue plusieurs réservations | `Reservation.user` `@ManyToOne` | `PersistenceCrudTest.relationsReservationUtilisateurPlaceTicket` |
| 3 | Une réservation = une place + une période | `startTime`, `endTime`, `durationHours` ; contrainte SQL `end_time > start_time` | `ReservationServiceTest.creationAvecPrixReferenceEtTicket` |
| 4 | Pas de chevauchement de réservations confirmées | `ReservationRepository.findOverlapping` + verrou `PESSIMISTIC_WRITE` sur la place | `chevauchementRefuseAvec409`, `reservationsConcurrentesUneSeuleReussit` (8 threads) |
| 5 | Annulation conservée dans l'historique | statut `ANNULEE` + `cancelledAt` (DELETE REST = annulation logique) | `annulationConserveHistoriqueEtLibereLaPlace` |
| 6 | Ticket associé à une réservation confirmée | `TicketService.issue` appelé dans la transaction de création | `ticketAvecQrCodeLisible`, `SoapServiceIT.generateTicketPourReservationConfirmee` |
| 7 | Prix cohérent avec le tarif | `PricingService.calculate` (jours × plafond + heures × tarif, × coefficient) | `PricingServiceTest` (5 tests) |
