# Grille d'évaluation par les pairs — Mini-projet Architecture SOA et services web

Critère du barème : *« Évaluation par les pairs : évaluer et donner un feedback constructif aux autres équipes » (/2)*.
Cette grille reprend **les critères officiels du barème** pour évaluer le projet d'une autre équipe de
façon homogène. Une grille par équipe évaluée.

**Équipe évaluatrice :** ParkSmart AI — Amri Mohamed Amine · Amine Mefteh · Chedi Dammak
**Équipe évaluée :** ............................................   **Projet :** ............................................
**Date :** ..... / ..... / 2026   **Support évalué :** ☐ vidéo   ☐ dépôt GitHub   ☐ démonstration

## 1. Notation par critère

Échelle : **0** absent · **0,5** ébauché · **1** partiel · **1,5** satisfaisant · **2** complet et bien expliqué.

| # | Critère (barème) | Ce que l'on vérifie | Note /2 | Justification (une phrase factuelle) |
|---|---|---|---|---|
| 1 | Technologies XML | Document XML, schéma XSD validé par programme, requêtes XPath réellement exécutées | | |
| 2 | Compétences techniques basiques | Notions du cours appliquées : orientation service, SOAP, REST, séparation des couches | | |
| 3 | SOAP avec Jakarta / JAXB | Cycle de vie complet : contrat `@WebService`, publication, WSDL, client (proxy), JAXB, SOAP Fault | | |
| 4 | REST avec BD | Service REST connecté à une base, persistance réelle via des endpoints RESTful | | |
| 5 | Exploitation de CRUD | Create, Read, Update, Delete sur les entités, bons verbes HTTP et codes, cohérence des données | | |
| 6 | Interface graphique au lieu de console | Interface (JavaFX, Swing, web, Android) qui consomme réellement les services | | |
| 7 | Vidéo explicative | Architecture expliquée, choix technologiques justifiés, démonstration réelle | | |
| 8 | Choix du sujet | Originalité et valeur ajoutée par rapport aux exemples du cours | | |
| 9 | Correspondance SW / applications réparties | Lien expliqué entre services web et concepts répartis (stub, contrat, sérialisation, annuaire) | | |
| | **Total indicatif (critères 1 à 9)** | | **/18** | |

## 2. Feedback constructif

Règles : être **précis** (citer un écran, un fichier, une minute de la vidéo), **bienveillant**, et
proposer une **action concrète**. Éviter les jugements vagues (« c'est bien », « c'est nul »).

**Trois points forts**
1. ......................................................................................................
2. ......................................................................................................
3. ......................................................................................................

**Deux axes d'amélioration (avec une proposition concrète pour chacun)**
1. Constat : ................................................ → Proposition : ................................................
2. Constat : ................................................ → Proposition : ................................................

**Une question technique pour l'équipe**
......................................................................................................

**Appréciation globale (2 à 3 phrases)**
......................................................................................................

## 3. Exemples de formulations constructives

| À éviter | À préférer |
|---|---|
| « Le SOAP ne marche pas. » | « À 3:10, l'appel `calculatePrice` renvoie une erreur 500 sans SOAP Fault : déclarer une exception `@WebFault` rendrait l'erreur exploitable par le client. » |
| « L'interface est moche. » | « Les tableaux n'ont pas de recherche : un filtre sur le nom faciliterait la démonstration. » |
| « Pas de base de données. » | « Les données semblent stockées en mémoire : relier le service REST à MySQL via JPA validerait le critère "REST avec BD". » |
| « La vidéo est trop longue. » | « La partie installation (1:30–3:00) pourrait être coupée pour laisser plus de temps à la démonstration. » |

## 4. Engagement

Nous avons évalué ce projet de manière honnête, à partir des éléments réellement observés.

Signatures : Amri Mohamed Amine ............   Amine Mefteh ............   Chedi Dammak ............
