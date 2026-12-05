# -*- coding: utf-8 -*-
"""
Narration de la vidéo ParkSmart AI : source unique pour la voix (TTS), les sous-titres,
la transcription et le rendu. Chaque phrase = (texte affiché, texte prononcé ou None).
Le texte prononcé ne sert qu'à corriger la prononciation de la voix de synthèse.
"""

# Voix unique pour toute la vidéo (celle utilisée au départ pour l'introduction)
VOICE = "fr-FR-RemyMultilingualNeural"
TEAM = ["Chedi Dammak", "Amine Mefteh", "Mohamed Amine Amri"]

# Parties affichées dans la barre de progression
PARTS = [
    ("intro", "Problématique"),
    ("archi", "Architecture"),
    ("xml", "XML · XSD · XPath"),
    ("ws", "SOAP & REST"),
    ("bd", "Données & démo"),
    ("ia", "Gemini & conclusion"),
]

S = lambda sub, say=None: (sub, say)

SCENES = [
    {"id": "titre", "part": "intro", "title": "ParkSmart AI", "sentences": [
        S("Bonjour ! Nous sommes Chedi Dammak, Amine Mefteh et Mohamed Amine Amri, étudiants en LSI 3.",
          "Bonjour ! Nous sommes Chedi Dammak, Amine Mefteh et Mohamed Amine Amri, étudiants en L S I 3."),
        S("Voici notre projet : ParkSmart AI."),
    ]},
    {"id": "probleme", "part": "intro", "title": "Le problème du stationnement", "sentences": [
        S("En ville, trouver une place fait perdre du temps : informations dispersées, aucune vue des places libres, réservations non centralisées."),
        S("Et chaque partie du système doit communiquer de façon fiable."),
        S("ParkSmart AI permet de chercher un parking, de voir les places libres, de réserver et de recevoir un ticket avec QR Code."),
        S("Nous nous concentrons ici sur le cœur du cours : XML, les services web SOAP et REST, et la communication avec la base de données.",
          "Nous nous concentrons ici sur le cœur du cours : X M L, les services web SOAP et REST, et la communication avec la base de données."),
    ]},
    {"id": "archi", "part": "archi", "title": "Une architecture orientée services", "sentences": [
        S("Notre architecture est orientée services : le client JavaFX ne touche jamais la base de données.",
          "Notre architecture est orientée services : le client Java F X ne touche jamais la base de données."),
        S("Il ne connaît que deux contrats. REST, sur le port 8080, échange du JSON.",
          "Il ne connaît que deux contrats. REST, sur le port 8080, échange du jaissonne."),
        S("SOAP, sur le port 8081, échange du XML décrit par un WSDL.",
          "SOAP, sur le port 8081, échange du X M L décrit par un W S D L."),
        S("Les deux services délèguent à la même couche métier, qui accède à MySQL grâce à JPA.",
          "Les deux services délèguent à la même couche métier, qui accède à My S Q L grâce à J P A."),
        S("Chaque règle n'est donc écrite qu'une seule fois."),
    ]},
    {"id": "xml", "part": "xml", "title": "XML : représenter les données", "sentences": [
        S("Au TP 1, nous avions modélisé un domaine en XML avec son XSD, puis validé et interrogé le document en Java.",
          "Au T P 1, nous avions modélisé un domaine en X M L avec son X S D, puis validé et interrogé le document en Java."),
        S("Nous avons repris cette démarche : reservations.xml décrit chaque réservation, avec son parking, sa place, sa durée, son prix et son statut.",
          "Nous avons repris cette démarche : réservations point X M L décrit chaque réservation, avec son parking, sa place, sa durée, son prix et son statut."),
    ]},
    {"id": "xsd", "part": "xml", "title": "XSD : le contrat des données", "sentences": [
        S("Le XSD fixe les règles : identifiant au format RES suivi de chiffres, durée de 1 à 72 heures, statut dans une liste fermée.",
          "Le X S D fixe les règles : identifiant au format R E S suivi de chiffres, durée de 1 à 72 heures, statut dans une liste fermée."),
        S("Une contrainte xs:unique interdit deux réservations avec le même identifiant.",
          "Une contrainte X S unique interdit deux réservations avec le même identifiant."),
        S("Sur notre fichier volontairement invalide, le validateur JAXP détecte 12 erreurs, avec la ligne et la colonne.",
          "Sur notre fichier volontairement invalide, le validateur jaxe P détecte 12 erreurs, avec la ligne et la colonne."),
    ]},
    {"id": "xpath", "part": "xml", "title": "XPath : interroger le document", "sentences": [
        S("XPath nous évite de parcourir le document à la main.", "X Path nous évite de parcourir le document à la main."),
        S("Une expression suffit pour trouver une réservation par identifiant, filtrer les confirmées ou celles de plus de deux heures, et sum calcule le total.",
          "Une expression suffit pour trouver une réservation par identifiant, filtrer les confirmées ou celles de plus de deux heures, et la fonction somme calcule le total."),
    ]},
    {"id": "soap", "part": "ws", "title": "SOAP : un contrat de service", "sentences": [
        S("Pour SOAP, nous avons suivi le cycle de vie vu au TP 2 avec la calculatrice.",
          "Pour SOAP, nous avons suivi le cycle de vie vu au T P 2 avec la calculatrice."),
        S("L'interface ParkingSoapService est le contrat : @WebService, @WebMethod et @WebParam y définissent trois opérations.",
          "L'interface Parking Soap Service est le contrat : Web Service, Web Method et Web Param y définissent trois opérations."),
        S("Valider une réservation, calculer un prix et générer un ticket."),
        S("Endpoint.publish publie le service, et JAX-WS génère automatiquement le WSDL et son schéma.",
          "Endpoint point publish publie le service, et Jax W S génère automatiquement le W S D L et son schéma."),
    ]},
    {"id": "soap2", "part": "ws", "title": "JAXB, proxy et SOAP Fault", "sentences": [
        S("JAXB convertit Java en XML : ReservationRequest devient un type du schéma, et sa date un xs:dateTime.",
          "Jax B convertit Java en X M L : Reservation Request devient un type du schéma, et sa date un X S date time."),
        S("Côté client, wsimport lit le WSDL et génère un proxy : l'appel port.calculatePrice ressemble à un appel local.",
          "Côté client, W S import lit le W S D L et génère un proxy : l'appel port point calculate Price ressemble à un appel local."),
        S("En réalité, il envoie une enveloppe SOAP, que le squelette JAX-WS décode côté serveur avant d'appeler notre implémentation.",
          "En réalité, il envoie une enveloppe SOAP, que le squelette Jax W S décode côté serveur avant d'appeler notre implémentation."),
        S("Si l'on demande le ticket d'une réservation annulée, le client reçoit un SOAP Fault typé : ReservationFault.",
          "Si l'on demande le ticket d'une réservation annulée, le client reçoit un SOAP Fault typé : Reservation Fault."),
    ]},
    {"id": "rest", "part": "ws", "title": "REST : gérer les ressources", "sentences": [
        S("REST, que nous avons découvert au TP 3 avec Jersey, sert à gérer les ressources.",
          "REST, que nous avons découvert au T P 3 avec Jersey, sert à gérer les ressources."),
        S("Chaque ressource a son URI : parkings, spots, reservations, users.",
          "Chaque ressource a son U R I : parkings, spots, réservations, users."),
        S("La méthode HTTP exprime l'action : GET lit, POST crée et répond 201, PUT modifie, DELETE répond 204.",
          "La méthode H T T P exprime l'action : GET lit, POST crée et répond 201, PUT modifie, DELETE répond 204."),
        S("Les erreurs ont un code précis : 400, 401, 403, 404, ou 409 en cas de conflit."),
    ]},
    {"id": "pourquoi", "part": "ws", "title": "Pourquoi SOAP et REST ?", "sentences": [
        S("Pourquoi les deux ? REST couvre la gestion des ressources : lister, créer, modifier, annuler."),
        S("SOAP expose des opérations métier sous un contrat strict : chaque champ est typé par le WSDL, et les erreurs sont des faults déclarés.",
          "SOAP expose des opérations métier sous un contrat strict : chaque champ est typé par le W S D L, et les erreurs sont des faults déclarés."),
        S("L'interface utilise donc SOAP pour le prix, la validation et le ticket, et REST pour tout le reste."),
        S("Et les deux appellent les mêmes services métier."),
    ]},
    {"id": "bd", "part": "bd", "title": "La base de données", "sentences": [
        S("La base MySQL compte cinq tables : users, parking, parking_spot, reservation et ticket.",
          "La base My S Q L compte cinq tables : users, parking, parking spot, réservation et ticket."),
        S("Un parking possède plusieurs places, une place plusieurs réservations, et une réservation a au plus un ticket."),
        S("Pour éviter une double réservation, la place est verrouillée par un SELECT FOR UPDATE, puis les chevauchements sont vérifiés.",
          "Pour éviter une double réservation, la place est verrouillée par un select for update, puis les chevauchements sont vérifiés."),
    ]},
    {"id": "demo", "part": "bd", "title": "Démonstration", "sentences": [
        S("Voici l'application. Le conducteur recherche un parking disponible."),
        S("Il voit les places libres, et le prix est calculé par le service SOAP."),
        S("La réservation est créée par REST, puis le ticket et son QR Code sont générés par SOAP."),
        S("Il retrouve ensuite son historique et peut annuler une réservation."),
    ]},
    {"id": "ia", "part": "ia", "title": "Assistant Gemini", "sentences": [
        S("Enfin, l'assistant Gemini comprend une demande en langage naturel, comme : un parking près du centre-ville pour trois heures, avec un budget limité."),
        S("Gemini extrait seulement les critères et rédige l'explication. Les parkings, les places et les prix viennent toujours de notre backend.",
          "Gemini extrait seulement les critères et rédige l'explication. Les parkings, les places et les prix viennent toujours de notre back-end."),
        S("Un garde-fou rejette une réponse qui cite un prix absent des données, et sans clé, un mode de secours à base de règles prend le relais."),
    ]},
    {"id": "fin", "part": "ia", "title": "Conclusion", "sentences": [
        S("ParkSmart AI met ainsi en pratique le cours : XML et XSD pour les données, SOAP et REST pour communiquer, et une seule couche métier devant la base.",
          "ParkSmart AI met ainsi en pratique le cours : X M L et X S D pour les données, SOAP et REST pour communiquer, et une seule couche métier devant la base."),
        S("Merci pour votre attention !"),
    ]},
]
