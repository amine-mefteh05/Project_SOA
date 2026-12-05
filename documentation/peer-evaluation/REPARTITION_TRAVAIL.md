# ParkSmart AI — Répartition du travail

Projet réalisé par **Amri Mohamed Amine**, **Amine Mefteh** et **Chedi Dammak** (LSI3, FSS, 2026–2027).
La répartition ci-dessous indique le **responsable principal** de chaque partie. Le code final est
**intégré** : les trois parties partagent les mêmes DTO, la même couche métier et les mêmes conventions.

## Amri Mohamed Amine — XML et SOAP

| Tâche | Fichiers |
|---|---|
| Conception du module XML et du jeu de données | `xml/reservations.xml`, `xml/reservations-invalid.xml`, `xml/xpath-examples.txt` |
| Schéma XSD (types, motifs, énumérations, unicité) | `xml/reservation.xsd` |
| Validation JAXP et requêtes XPath | `backend/.../xml/XmlValidationService.java`, `XPathReservationService.java`, `XmlDemo.java` |
| Mapping JAXB et export XML de la base | `xml/XmlReservation.java`, `XmlReservations.java`, `XmlExportService.java`, `LocalDateTimeAdapter.java` |
| Contrat et implémentation du service SOAP | `soap/ParkingSoapService.java`, `ParkingSoapServiceImpl.java`, `soap/types/*` |
| SOAP Fault personnalisé et publication | `soap/ReservationFault.java`, `ReservationFaultInfo.java`, `SoapServer.java` |
| Client SOAP (proxy wsimport) et démo console | `frontend/pom.xml` (wsimport), `frontend/src/main/wsdl/*`, `SoapReservationClient.java`, `SoapClientDemo.java` |
| Tests SOAP et XML | `XmlModuleTest.java`, `SoapServiceIT.java`, `tests/soapui/*` |

## Amine Mefteh — Base de données, JPA, métier et REST

| Tâche | Fichiers |
|---|---|
| Conception de la base MySQL (tables, contraintes, index, vue) | `database/schema.sql`, `database/seed.sql`, `database/README.md` |
| Entités JPA et relations | `backend/.../model/*` |
| Repositories et transactions | `repository/*` (dont `TransactionManager`, `findOverlapping`, `findByIdForUpdate`) |
| Couche métier | `service/ReservationService.java`, `PricingService.java`, `TicketService.java`, `ParkingService.java`, `SpotService.java`, `UserService.java`, `StatisticsService.java` |
| API REST, sécurité et gestion des erreurs | `rest/*`, `rest/error/*`, `security/*`, `exception/*` |
| Tests REST et persistance | `PersistenceCrudTest.java`, `ReservationServiceTest.java`, `PricingServiceTest.java`, `StatisticsServiceTest.java`, `RestApiIT.java`, `tests/postman/*` |

## Chedi Dammak — Interface JavaFX, intégration, Gemini et QR Code

| Tâche | Fichiers |
|---|---|
| Design de l'interface (thème, composants) | `frontend/src/main/resources/css/app.css`, `ui/component/*` |
| Écrans conducteur et administrateur, navigation | `resources/fxml/**`, `ui/controller/**`, `ui/navigation/*` |
| Intégration des clients REST et SOAP | `ui/service/ApiClient.java`, `*Api.java`, utilisation de `SoapReservationClient` dans les écrans |
| Assistant intelligent (Gemini + secours + garde-fou) | `backend/.../ai/*`, `ui/controller/driver/AssistantController.java` |
| QR Code (ZXing) et ticket | `service/QrCodeService.java`, `ui/controller/driver/TicketController.java` |
| Tests de l'interface | `frontend/src/test/java/.../UiTourTest.java`, `documentation/screenshots/*`, `AssistantServiceTest.java` |

## Travail collectif

| Tâche | Livrable |
|---|---|
| Architecture générale et choix techniques | `documentation/architecture/ARCHITECTURE.md` |
| Intégration et tests globaux | `documentation/TESTS.md` |
| Documentation | `README.md`, READMEs des dossiers |
| Rapport | `documentation/report/Rapport_ParkSmartAI.pdf` |
| Vidéo et présentation | `documentation/video/SCENARIO_VIDEO.md`, `documentation/presentation/*` |
| Conformité au barème | `documentation/CONFORMITE_BAREME.md` |

## Traçabilité Git conseillée

Le barème valorise une contribution traçable. Chaque membre devrait pousser **ses** parties avec **son**
compte GitHub, en commits réguliers et explicites. Exemple de découpage :

```bash
# Amri
git add xml backend/src/main/java/com/parksmart/xml backend/src/main/java/com/parksmart/soap frontend/src/main/wsdl tests/soapui
git commit -m "XML/XSD/XPath et service SOAP (contrat, implémentation, fault, client wsimport)"
# Amine
git add database backend/src/main/java/com/parksmart/{model,repository,service,rest,security,exception}
git commit -m "Base MySQL, entités JPA, couche métier et API REST"
# Chedi
git add frontend/src/main backend/src/main/java/com/parksmart/ai
git commit -m "Interface JavaFX, assistant Gemini et QR Code"
```

## Auto-évaluation de l'équipe (à compléter par les membres)

| Membre | Contribution estimée (%) | Points forts | Commentaire des coéquipiers |
|---|---|---|---|
| Amri Mohamed Amine | | | |
| Amine Mefteh | | | |
| Chedi Dammak | | | |
