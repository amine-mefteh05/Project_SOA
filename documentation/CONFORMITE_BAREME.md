# ParkSmart AI — Conformité au barème d'évaluation

Barème du mini-projet (Architecture SOA et services web) : **10 critères notés chacun sur 2, total 20 points**.
Le total affiché correspond donc bien à une note sur 20.

> **Remarque sur le barème :** une ligne « Excellence/Distinction » apparaît entre « SOAP avec JAKARTA/JAXB »
> et « REST avec BD », **sans description ni nombre de points**. Elle n'est pas comptée dans le total
> ci-dessus (nous n'avons pas modifié les points). La section 3 liste néanmoins les éléments du projet
> qui pourraient relever d'une distinction, au cas où l'enseignant la prendrait en compte.

## 1. Tableau de conformité

| Critère du barème (/2) | Ce qui est demandé | Implémentation | Fichiers concernés | Preuve de validation (exécutée) | Partie vidéo |
|---|---|---|---|---|---|
| **Technologies XML** | XML, XSD, XPath | Document de 10 réservations ; XSD avec types simples, motifs, énumérations, bornes, attribut, `xs:unique` ; validation JAXP de tout le document (toutes les erreurs, avec ligne et colonne) ; 3 requêtes XPath obligatoires + `count`/`sum` ; JAXB (lecture et export de la base) | `xml/*`, `backend/.../xml/*` | `XmlModuleTest` : 9 tests OK ; sortie console `documentation/xml-demo-output.txt` (document valide ; document invalide : 12 erreurs ; RES001 ; 5 confirmées ; 6 de plus de 2 h) ; Postman dossier 09 ; capture `19-admin-xml-validation-xsd.png`, `20-admin-xml-xpath.png` | Partie 4 (Amri) |
| **Compétences techniques basiques** | Orientation service, SOAP, REST… | Architecture SOA en couches ; client lié uniquement aux contrats ; deux styles de services réutilisant la même couche métier ; DTO, gestion centralisée des erreurs, transactions, sécurité côté serveur | `ARCHITECTURE.md`, `config/ApplicationContext.java`, `rest/*`, `soap/*`, `service/*` | Diagrammes Mermaid validés ; 49 tests backend OK ; le client JavaFX ne contient aucune dépendance JDBC (`frontend/pom.xml`) | Parties 2 et 3 |
| **SOAP avec Jakarta / JAXB** | Cycle de vie d'un SW | Contrat SEI (`@WebService`, `@WebMethod`, `@WebParam`, `@WebResult`) → implémentation → `Endpoint.publish` → WSDL/XSD générés → proxy `wsimport` → invocation → `ReservationFault` (`@WebFault`) → arrêt ; types JAXB avec adaptateur `xs:dateTime` et `base64Binary` | `soap/*`, `soap/types/*`, `frontend/src/main/wsdl/*`, `SoapReservationClient.java`, `SoapClientDemo.java` | `SoapServiceIT` : 5 tests sur un serveur publié réellement ; **SoapUI : 10 étapes, 32 assertions, 0 échec** (`tests/soapui/results/`) ; démo console du proxy (3 opérations + fault) ; WSDL consulté par HTTP (200) | Partie 5 (Amri) |
| **REST avec BD** | Service REST connecté à une base, persistance, endpoints RESTful | Jersey + JPA/Hibernate + MySQL : ressources parkings, places, réservations, tickets, utilisateurs, tarifs, statistiques, assistant ; schéma validé par Hibernate au démarrage | `rest/*`, `repository/*`, `model/*`, `database/*` | `RestApiIT` : 6 scénarios sur un serveur Grizzly réel ; **newman : 69 requêtes, 117 assertions, 0 échec** contre MariaDB (`tests/postman/results/`) | Partie 6 (Amine) |
| **Exploitation de CRUD** | Create, Read, Update, Delete, bonnes pratiques REST, cohérence | CRUD complet parkings, places, utilisateurs, réservations (DELETE = annulation logique) et tarifs ; codes 200/201 (+ `Location`)/204/400/401/403/404/409 ; contraintes SQL, `@Version`, verrou pessimiste ; suppression refusée (409) si un historique existe | `rest/*Resource.java`, `service/*Service.java`, `database/schema.sql` | `PersistenceCrudTest` (CRUD + relations) ; `RestApiIT.crudParkingsAvecCodesHttp`, `crudPlaces`, `cycleDeVieReservation` ; dossiers Postman 02 à 06 ; test de concurrence (8 threads, 1 succès) | Partie 6 (Amine) |
| **Interface graphique au lieu de console** | Interface remplaçant la console | JavaFX : 16 écrans FXML (6 conducteur, 8 administrateur, connexion, squelette), thème CSS, icônes, cartes, graphiques, tableaux filtrables, formulaires validés par le serveur, notifications, dialogues | `frontend/src/main/**` | **`UiTourTest` : 7 scénarios de bout en bout OK** (connexion, recherche, prix SOAP, réservation, ticket, annulation, assistant, 8 écrans admin, XML) ; 21 captures réelles `documentation/screenshots/` | Partie 7 (Chedi) |
| **Vidéo explicative** | Architecture + justification des choix | Scénario minuté pour les 3 membres : architecture, cycle SOAP, REST, démonstration en direct, justification SOAP / REST / JPA / Gemini | `documentation/video/SCENARIO_VIDEO.md`, `documentation/presentation/*` | Scénario rédigé ; **la vidéo elle-même reste à enregistrer par l'équipe** | Toutes |
| **Choix du sujet** | Originalité, valeur ajoutée | Parking intelligent avec disponibilités en temps réel, QR Code, assistant IA en langage naturel limité aux données réelles, tarification par type de place, concurrence gérée | `ai/*`, `QrCodeService.java`, `PricingService.java` | `AssistantServiceTest` (8 tests) ; appel Gemini réel vérifié (mode GEMINI) ; capture `11-assistant-intelligent.png`, `07-ticket-qr-code.png` | Parties 1 et 7 |
| **Correspondance SW / applications réparties** | Lien entre les concepts | Tableau contrat / stub / squelette / sérialisation / annuaire / transport / exceptions / concurrence, comparant RMI-CORBA et SOAP-REST | `ARCHITECTURE.md` section 7, rapport chapitre 4, diapositive dédiée | Document rédigé et relié au code (`ParkingService.getParkingServicePort()` = stub, `Endpoint.publish` = enregistrement, `ReservationFault` = exception distante) | Parties 2 et 5 |
| **Évaluation par les pairs** | Évaluer et donner un feedback constructif aux autres équipes | Grille reprenant les critères officiels, échelle commune, règles et exemples de feedback | `documentation/peer-evaluation/GRILLE_EVALUATION_PAIRS.md` | Grille prête ; **l'évaluation des autres équipes reste à faire par l'équipe** | — |

## 2. Récapitulatif des preuves d'exécution

| Campagne | Résultat | Emplacement de la preuve |
|---|---|---|
| JUnit backend (`mvn -pl backend test`) | 49 tests, 0 échec | `backend/target/surefire-reports/` (régénéré à chaque build) et `documentation/TESTS.md` |
| Interface JavaFX (`mvn -pl frontend test -Pui-tests`) | 7 scénarios, 0 échec | `documentation/screenshots/*.png` |
| Postman / newman | 69 requêtes, 117 assertions, 0 échec | `tests/postman/results/newman-report.txt`, `newman-junit.xml` |
| SoapUI testrunner | 4 cas, 10 étapes, 32 assertions, 0 échec | `tests/soapui/results/TEST-ParkSmart_SOAP_TestSuite.xml`, `testrunner-console.txt` |
| Démo XML | Valide / invalide (12 erreurs) / XPath conformes | `documentation/xml-demo-output.txt` |

## 3. Éléments relevant d'une éventuelle « Excellence / Distinction »

* Intégration d'une **API externe** (Gemini) avec mode de secours et garde-fou anti-hallucination.
* **Concurrence** maîtrisée (verrou `SELECT … FOR UPDATE` + verrou optimiste `@Version`), prouvée par un test multi-thread.
* **Sécurité** : BCrypt, jetons, autorisations vérifiées par le serveur (401/403), secrets hors du dépôt.
* **Tests automatisés à quatre niveaux** : unitaires, intégration SOAP/REST réels, Postman, SoapUI, interface graphique.
* Export JAXB de la base **validé par le XSD** pendant la génération.

## 4. Points qui dépendent encore de l'équipe

| Élément | Action |
|---|---|
| Vidéo | Enregistrer selon `SCENARIO_VIDEO.md` (8 min 30 ; version courte de 3 min fournie) |
| Dépôt GitHub | Créer le dépôt, pousser avec des commits par membre (voir `REPARTITION_TRAVAIL.md`) |
| Évaluation par les pairs | Remplir une grille par équipe évaluée |
| Entretien éventuel | Relire `ARCHITECTURE.md` (sections 6 et 7) et le chapitre « Difficultés » du rapport |
