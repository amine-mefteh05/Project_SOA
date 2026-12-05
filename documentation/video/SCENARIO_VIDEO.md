# ParkSmart AI — Scénario de la vidéo de présentation

**Durée cible : 8 min 30** (fourchette 7 à 9 min). Une version courte de 3 min est proposée à la fin
si l'enseignant impose une durée plus courte.

| # | Partie | Intervenant | Durée | Cumul |
|---|---|---|---|---|
| 1 | Introduction | Amri Mohamed Amine | 0:45 | 0:45 |
| 2 | Architecture | Amri Mohamed Amine | 1:00 | 1:45 |
| 3 | Organisation du code | Amine Mefteh | 0:40 | 2:25 |
| 4 | XML, XSD et XPath | Amri Mohamed Amine | 0:55 | 3:20 |
| 5 | SOAP | Amri Mohamed Amine | 1:15 | 4:35 |
| 6 | REST, JPA et MySQL | Amine Mefteh | 1:20 | 5:55 |
| 7 | Interface et démonstration (+ Gemini, QR Code) | Chedi Dammak | 2:00 | 7:55 |
| 8 | Conclusion | Chedi Dammak | 0:35 | 8:30 |

Temps de parole : Amri ≈ 3 min 55 · Amine ≈ 2 min · Chedi ≈ 2 min 35. Amine anime aussi la partie 3.

---

## Préparation (à faire avant d'enregistrer)

1. **Recharger la base** (dates relatives à maintenant) :
   `setup-database.cmd root`, ou `mysql -u root -p < database/schema.sql` puis `mysql -u root -p parksmart < database/seed.sql`.
2. Vérifier que `.env` contient `GEMINI_API_KEY` (sinon, l'assistant montrera le mode secours, ce qui est aussi démontrable).
3. Ouvrir à l'avance :
   * IntelliJ IDEA ou VS Code sur le dossier du projet ;
   * un terminal à la racine du projet ;
   * le navigateur sur <http://localhost:8081/ws/parking?wsdl> (après le démarrage du backend) ;
   * SoapUI avec `tests/soapui/ParkSmartAI-soapui-project.xml` importé ;
   * Postman avec `tests/postman/ParkSmartAI.postman_collection.json` importée ;
   * phpMyAdmin ou la console MySQL sur la base `parksmart` ;
   * le diagramme d'architecture : `documentation/architecture/ARCHITECTURE.md` (aperçu Markdown) ou la diapositive 3 du support.
4. Démarrer le backend avec les enveloppes SOAP visibles : `set SOAP_DUMP=true` puis `run-backend.cmd`.
5. Démarrer l'interface : `run-frontend.cmd`. Fenêtre en plein écran (1440×900 ou plus).
6. Enregistrement : OBS Studio (ou Xbox Game Bar sous Windows), 1080p, micro testé, notifications désactivées.
7. Chaque intervenant enregistre sa partie face à l'écran ; montage final avec titres (nom + partie).

---

## Partie 1 — Introduction · Amri Mohamed Amine · 0:45

* **Écran :** diapositive 1 (titre), puis l'écran de connexion de l'application.
* **Fichiers :** `documentation/presentation/ParkSmartAI-presentation.pptx` (diapositives 1 et 2).

**Texte :**
> Bonjour. Nous sommes Amri Mohamed Amine, Amine Mefteh et Chedi Dammak, étudiants en LSI3 à la Faculté
> des Sciences de Sfax. Nous vous présentons ParkSmart AI, notre mini-projet d'Architecture SOA et services web.
>
> Le problème est simple : en centre-ville, on perd du temps à chercher une place, sans connaître ni la
> disponibilité ni le prix. ParkSmart AI permet de rechercher un parking, de voir les places libres et les
> tarifs, de réserver, puis de recevoir un ticket avec QR Code. Un assistant intelligent comprend aussi
> des demandes en langage naturel.
>
> Notre objectif pédagogique : construire une vraie architecture orientée services, avec XML, SOAP, REST,
> JPA et MySQL, consommée par une interface JavaFX.

**Résultat attendu :** le jury connaît le sujet, l'équipe et l'objectif.

## Partie 2 — Architecture · Amri Mohamed Amine · 1:00

* **Écran :** diagramme d'architecture (`ARCHITECTURE.md`, section 1, ou diapositive 3), puis le diagramme de séquence (section 5).

**Texte :**
> Voici l'architecture. À gauche, le client JavaFX. Il ne contient aucune requête SQL : il ne connaît que
> deux services.
>
> Le premier est un service REST, développé avec Jersey : il échange du JSON et sert pour le CRUD et la
> navigation. Le second est un service SOAP, développé avec Jakarta XML Web Services : il expose un contrat
> WSDL strict pour les opérations sensibles, comme la validation d'une réservation, le calcul du prix et
> la génération du ticket.
>
> Les deux services appellent la même couche métier. La règle « pas deux réservations sur la même place
> au même moment » n'est donc écrite qu'une seule fois. En dessous, la couche d'accès aux données utilise
> JPA avec Hibernate et MySQL.
>
> On a séparé les responsabilités pour réduire le couplage : on peut changer la base ou un service sans
> toucher au client. C'est aussi plus sûr, puisque l'interface n'a jamais les identifiants de la base,
> et plus facile à tester, couche par couche.

**Résultat attendu :** les couches et les flux JavaFX → REST/SOAP → métier → MySQL sont clairs.

## Partie 3 — Organisation du code · Amine Mefteh · 0:40

* **Écran :** arborescence dans l'IDE ; déplier `backend/src/main/java/com/parksmart`, puis `frontend/.../ui`.
* **Fichiers à survoler :** `pom.xml` (modules), `backend/pom.xml` (dépendances jaxws-rt, jersey, hibernate).

**Texte :**
> Le projet est un projet Maven multi-modules : `backend` pour le serveur, `frontend` pour JavaFX.
> Dans le backend, chaque paquet a une responsabilité : `model` pour les entités JPA, `repository` pour
> l'accès aux données, `service` pour les règles métier, `rest` et `soap` pour les deux types de services
> web, `xml` pour XML, XSD et XPath, et `ai` pour l'assistant. Dans le frontend, `controller` gère les
> écrans, et `service` contient les clients REST et SOAP : les contrôleurs n'appellent jamais le réseau
> directement. Les fichiers XML sont dans le dossier `xml`, et les scripts SQL dans `database`.

## Partie 4 — XML, XSD et XPath · Amri Mohamed Amine · 0:55

* **Fichiers :** `xml/reservations.xml`, `xml/reservation.xsd` (montrer `ReservationIdType`, `StatutType`,
  `xs:unique`), `backend/.../xml/XmlValidationService.java` (méthode `validate`),
  `XPathReservationService.java` (méthodes `findById`, `findConfirmed`, `findLongerThan`).
* **Commande :** `mvn -q -pl backend exec:java -Dexec.mainClass=com.parksmart.xml.XmlDemo`
* **Variante dans l'interface :** espace admin → Module XML → « Valider le document invalide », puis « Réservations par statut ».

**Texte :**
> XML contient les données : ici, dix réservations. XSD définit les règles : la structure, les types, les
> éléments obligatoires et les contraintes. Par exemple, un identifiant doit respecter le motif RES suivi
> de chiffres, le statut appartient à une liste fermée, la durée est comprise entre 1 et 72 heures, et
> deux réservations ne peuvent pas avoir le même identifiant.
>
> En Java, on valide avec JAXP : SchemaFactory, Schema, puis Validator. Notre gestionnaire d'erreurs
> récupère toutes les erreurs avec leur ligne. Le document valide passe ; le document invalide produit
> 12 erreurs localisées.
>
> XPath est le langage de requête : `//reservation[@id='RES001']`, `//reservation[statut='CONFIRMEE']`
> qui renvoie 5 réservations, et `//reservation[duree > 2]` qui en renvoie 6. On utilise aussi `count` et
> `sum` pour calculer le chiffre d'affaires confirmé : 37,88 dinars.

**Résultat attendu :** sortie console identique à `documentation/xml-demo-output.txt`.

## Partie 5 — SOAP · Amri Mohamed Amine · 1:15

* **Fichiers :** `soap/ParkingSoapService.java` (`@WebService`, `@WebMethod`, `@WebParam`),
  `soap/ParkingSoapServiceImpl.java` (méthode `call` qui traduit les exceptions),
  `soap/ReservationFault.java` (`@WebFault`), `soap/types/TicketInfo.java` (annotations JAXB),
  `soap/SoapServer.java` (`Endpoint.publish`), `frontend/.../service/SoapReservationClient.java`.
* **Navigateur :** <http://localhost:8081/ws/parking?wsdl> (montrer `portType`, `operation`, `fault`).
* **SoapUI :** lancer la TestSuite ; ouvrir « calculatePrice 3 h place électrique » puis « generateTicket - réservation annulée ».
* **Commande facultative :** `mvn -q -pl frontend exec:java -Dexec.mainClass=com.parksmart.ui.SoapClientDemo -Dexec.args="5 82"`

**Texte :**
> Le service SOAP suit le cycle de vie d'un service web. D'abord le contrat : cette interface annotée
> `@WebService`, avec trois `@WebMethod` : validateReservation, calculatePrice et generateTicket.
> Ensuite l'implémentation, qui délègue à la couche métier. Puis la publication avec `Endpoint.publish`.
>
> JAX-WS génère alors le WSDL, que l'on voit ici : les opérations, les messages et le fault. Les objets
> échangés sont des classes JAXB : par exemple le ticket, dont l'image du QR Code est envoyée en
> base64Binary.
>
> Côté client, on n'écrit pas le XML à la main : wsimport lit le WSDL et génère un proxy. Appeler
> `port.calculatePrice` ressemble à un appel local, mais une enveloppe SOAP part sur HTTP. C'est le même
> principe que le stub en RMI.
>
> Dans SoapUI, les 32 assertions passent. Et voici un SOAP Fault personnalisé : on demande le ticket d'une
> réservation annulée, et le serveur renvoie un fault avec le code RESERVATION_NOT_CONFIRMED, déclaré par
> `@WebFault`.

**Résultat attendu :** WSDL visible ; SoapUI tout vert ; fault visible dans la réponse.

## Partie 6 — REST, JPA et MySQL · Amine Mefteh · 1:20

* **Fichiers :** `rest/ReservationResource.java` (`@Path`, `@POST`, `@DELETE`, `@PathParam`, `@QueryParam`,
  `Response.created`), `rest/error/ParkSmartExceptionMapper.java`, `model/Reservation.java`,
  `repository/ReservationRepository.java` (méthode `findOverlapping`),
  `service/ReservationService.java` (méthode `create` : verrou `findByIdForUpdate`, contrôle du chevauchement).
* **MySQL :** `SELECT * FROM v_reservation_details ORDER BY start_time DESC LIMIT 10;`
* **Postman :** Run collection → résumé 69 requêtes, 117 assertions ; ouvrir « Conflit de réservation (409) ».

**Texte :**
> L'API REST est développée avec Jersey. Chaque ressource correspond à une entité : parkings, places,
> réservations, utilisateurs et tarifs. On utilise GET pour lire, POST pour créer, PUT pour modifier et
> DELETE pour supprimer. Les codes de retour ont un sens : 201 à la création, 204 après une suppression,
> 400 pour des données invalides, 401 sans jeton, 403 sans le bon rôle, 404 si la ressource n'existe pas,
> et 409 en cas de conflit. Toutes les erreurs passent par un mapper central, au même format JSON.
>
> La persistance utilise JPA : cinq entités, avec leurs relations. Un parking possède plusieurs places,
> un utilisateur plusieurs réservations, et chaque réservation a un ticket.
>
> La règle la plus importante : une place ne peut pas avoir deux réservations confirmées qui se
> chevauchent. Dans la transaction, on verrouille la place avec `SELECT … FOR UPDATE`, puis on cherche
> les chevauchements. Un test lance huit réservations simultanées sur la même place : une seule réussit.
> Enfin, une annulation ne supprime rien : le statut passe à ANNULEE, et l'historique reste dans MySQL.
>
> Dans Postman, les 69 requêtes passent, dont ce conflit qui renvoie bien 409.

## Partie 7 — Interface et démonstration · Chedi Dammak · 2:00

Démonstration **en direct** dans l'application (aucune capture statique).

| Étape | Action à l'écran | Phrase |
|---|---|---|
| 1 | Connexion : bouton « Conducteur », puis « Se connecter » | « Je me connecte comme conducteur. Le mot de passe est vérifié côté serveur, et il est stocké haché avec BCrypt. » |
| 2 | Tableau de bord | « Le tableau de bord montre mes stationnements en cours, à venir, mes dépenses et des parkings recommandés. » |
| 3 | Rechercher → zone Centre-ville, demain 10:00, 3 h → Rechercher | « La recherche appelle l'API REST : seuls les parkings avec des places libres sur la période sont affichés, triés par prix. » |
| 4 | Réserver sur une carte → plan des places | « Les places vertes sont libres, les rouges déjà réservées, les grises hors service. » |
| 5 | Choisir une place, saisir l'immatriculation, « Calculer le prix (SOAP) » | « Ce prix est calculé par le service SOAP calculatePrice, avec le détail du calcul. » |
| 6 | « Réserver cette place » → fenêtre de confirmation → Confirmer | « Le service SOAP valide la demande, je confirme, puis l'API REST crée la réservation dans une transaction. » |
| 7 | Écran du ticket | « Le ticket arrive par l'opération SOAP generateTicket. Le QR Code est généré par ZXing ; il contient seulement un numéro et un jeton aléatoire, sans donnée personnelle. » |
| 8 | Mes réservations → filtre, puis annuler une réservation future | « Dans l'historique, je peux annuler : la réservation reste visible avec le statut Annulée. » |
| 9 | Assistant IA → taper : « Je cherche un parking près du centre-ville pour trois heures avec un budget limité. » | « Gemini extrait les critères : centre-ville, trois heures, petit budget. Mais les parkings, les places et les prix viennent de notre base MySQL. Gemini ne fait que rédiger l'explication, et un garde-fou rejette tout montant inventé. Sans clé, l'assistant passe en mode secours à base de règles. » |
| 10 | Se déconnecter → bouton « Administrateur » → Se connecter → tableau de bord | « Côté administrateur : les indicateurs et les graphiques sont calculés par le backend : places disponibles, taux d'occupation, réservations confirmées et annulées, revenus. » |
| 11 | Survol rapide : Parkings, Places, Utilisateurs, Tarifs (« Calculer via SOAP »), Statistiques | « L'administrateur gère les parkings, les places, les utilisateurs et les tarifs. Si un conducteur appelle ces services, le serveur répond 403 : la sécurité ne dépend pas des boutons affichés. » |

**Résultat attendu :** parcours complet réussi en direct (ce parcours est aussi testé automatiquement par `UiTourTest`).

## Partie 8 — Conclusion · Chedi Dammak · 0:35

* **Écran :** diapositive « Bilan » du support de présentation.

**Texte :**
> Pour conclure, ParkSmart AI réunit XML avec XSD et XPath, un service SOAP avec WSDL, JAXB et SOAP Fault,
> une API REST complète connectée à MySQL par JPA, et une interface JavaFX qui consomme les deux.
>
> SOAP nous a apporté un contrat strict et des erreurs typées ; REST, la simplicité du JSON pour le CRUD.
> Les deux réutilisent la même logique métier : c'est l'idée centrale de la SOA.
>
> Nos principales difficultés : la compatibilité Jakarta avec Java 17, la gestion des réservations
> concurrentes, et la garantie que l'IA n'invente rien. Nous les avons résolues par des dépendances
> alignées, un verrou en base, et des recommandations construites uniquement à partir de nos données.
>
> Comme perspectives : le paiement en ligne, la sécurisation WS-Security du service SOAP, une carte
> interactive et une application mobile. Merci pour votre attention.

---

## Version courte (≈ 3 min), si la durée est imposée

| Temps | Intervenant | Contenu |
|---|---|---|
| 0:00–0:20 | Amri | Sujet, équipe, objectif |
| 0:20–1:00 | Amri | Diagramme d'architecture + WSDL + SoapUI (fault) |
| 1:00–1:40 | Amine | Ressource REST + règle de conflit + Postman (409) + table MySQL |
| 1:40–2:40 | Chedi | Démo : recherche → prix SOAP → réservation → ticket QR → assistant → dashboard admin |
| 2:40–3:00 | Chedi | Bilan et perspectives |

## Check-list de tournage

- [ ] Base rechargée juste avant l'enregistrement
- [ ] Backend démarré, WSDL accessible
- [ ] Police de l'IDE agrandie (taille 16 ou plus)
- [ ] Aucune clé API visible à l'écran (ne jamais ouvrir `.env` pendant la vidéo)
- [ ] Les trois membres apparaissent et parlent
- [ ] Durée vérifiée au montage
