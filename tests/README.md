# Tests de l'API (Postman) et du service SOAP (SoapUI)

Prérequis : backend démarré (`run-backend.cmd`) et base rechargée (`database/schema.sql` puis `seed.sql`).

## Postman — `postman/ParkSmartAI.postman_collection.json`

* 69 requêtes réparties en 10 dossiers (santé, authentification, parkings, places, réservations, tarifs,
  utilisateurs, statistiques, assistant, XML) et 117 assertions (codes HTTP, format d'erreur, valeurs).
* Les jetons sont capturés automatiquement (`driverToken`, `adminToken`) ; la date de réservation est
  calculée (J+20 à 10:00) par le script de pré-requête de la collection.
* Exécution graphique : importer la collection dans Postman, puis **Run collection**.
* Exécution en ligne de commande :
  ```bash
  npx newman run tests/postman/ParkSmartAI.postman_collection.json --reporters cli,junit --reporter-junit-export tests/postman/results/newman-junit.xml
  ```
* Résultats obtenus : `postman/results/newman-report.txt` et `postman/results/newman-junit.xml`.

## SoapUI — `soapui/ParkSmartAI-soapui-project.xml`

* Interface importée depuis `http://localhost:8081/ws/parking?wsdl`.
* TestSuite « ParkSmart SOAP TestSuite » : 4 cas de test, 10 étapes, 32 assertions
  (SOAP Response, Not SOAP Fault / SOAP Fault, conformité au schéma, contenu) :
  1. `calculatePrice` (3 h électrique = 9.38 TND ; 26 h = plafond journalier) ;
  2. `validateReservation` (demande valide, demande invalide) ;
  3. `generateTicket` (réservation confirmée, QR Code en base64Binary) ;
  4. SOAP Faults : réservation introuvable, réservation annulée, durée hors bornes, parking inexistant, requête vide.
* Exécution graphique : File → Import Project, puis lancer la TestSuite.
* Ligne de commande (PowerShell) :
  ```powershell
  & "C:\Program Files\SmartBear\SoapUI-5.10.0\bin\testrunner.bat" -r -j -f "$PWD\tests\soapui\results" "$PWD\tests\soapui\ParkSmartAI-soapui-project.xml"
  ```
* Résultats obtenus : `soapui/results/TEST-ParkSmart_SOAP_TestSuite.xml` (format JUnit) et `soapui/results/testrunner-console.txt`.
* `soapui/requests/*.xml` : enveloppes SOAP brutes, utilisables avec curl ou dans l'onglet « Raw » de SoapUI :
  ```bash
  curl -H "Content-Type: text/xml; charset=utf-8" --data-binary @tests/soapui/requests/calculatePrice-3h-electrique.xml http://localhost:8081/ws/parking
  ```

## Régénérer le contrat WSDL du client

Si le contrat SOAP change, recopier le WSDL publié dans le client puis recompiler (wsimport) :
```bash
curl -s "http://localhost:8081/ws/parking?wsdl" -o frontend/src/main/wsdl/ParkingService.wsdl
curl -s "http://localhost:8081/ws/parking?xsd=1" -o frontend/src/main/wsdl/ParkingService_schema1.xsd
# dans le WSDL : remplacer schemaLocation="http://localhost:8081/ws/parking?xsd=1" par schemaLocation="ParkingService_schema1.xsd"
mvn -pl frontend clean compile
```
