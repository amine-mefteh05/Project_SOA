# -*- coding: utf-8 -*-
"""Génère Transcript_ParkSmart_AI.md et Storyboard_ParkSmart_AI.md à partir de la timeline réelle."""
import json, os, sys
from narration import SCENES, TEAM, PARTS, VOICE

WORK, OUT = sys.argv[1], sys.argv[2]
FPS = 30
plan = json.load(open(os.path.join(WORK, "timeline.json")))
PART_NAME = dict(PARTS)


def mmss(x):
    return f"{int(x // 60)}:{x % 60:04.1f}"


VIS = {
    "titre": {
        "visuel": "Fond bleu nuit. Logo « P » (dégradé bleu → turquoise) qui apparaît en zoom léger, titre « ParkSmart AI », "
                  "sous-titre « Smart Parking Management System ». Trois cartes avec les noms des membres glissent vers le haut. "
                  "Ligne d'information : LSI 3 · FSS · 2026–2027 · cours et TP.",
        "captures": [], "transition": "Fondu vers fond clair (scène Problème)."},
    "probleme": {
        "visuel": "Phrase 1 : trois cartes « problème » (accent rouge) apparaissent l'une après l'autre : informations dispersées, "
                  "places libres inconnues, réservations non centralisées. Phrase 2 : bandeau ambre « communication fiable ». "
                  "Phrase 3 : les cartes s'effacent ; le panneau ParkSmart AI apparaît avec le parcours Rechercher → Places libres → "
                  "Réserver → Ticket + QR Code (flèches animées). Phrase 4 : quatre pastilles « notions du cours » : XML·XSD·XPath, "
                  "SOAP·WSDL·JAXB, REST·HTTP·JSON, Base de données·JPA.",
        "captures": [], "transition": "Fondu ; la barre de progression passe à « Architecture »."},
    "archi": {
        "visuel": "Schéma animé construit au rythme de la voix : client JavaFX, puis ligne rouge pointillée « aucun accès direct à "
                  "la base » ; API REST :8080 avec paquets « { JSON } » qui circulent ; service SOAP :8081 avec paquets « <XML/> » ; "
                  "couche métier + MySQL (JPA) ; les paquets parcourent alors tout le chemin jusqu'à la base ; halo turquoise sur la "
                  "couche métier et pastille « Une seule implémentation des règles ».",
        "captures": ["Architecture_ParkSmart_AI.png (version fixe du schéma)"],
        "transition": "Fondu vers la partie XML."},
    "xml": {
        "visuel": "Carte « TP 1 · Modélisation XML et interrogation XPath » (4 étapes du TP), puis pastille « réutilisé dans "
                  "ParkSmart AI → ». À droite, xml/reservations.xml (lignes 8–18) ; surlignage progressif de l'attribut id, "
                  "du parking et de la place, puis durée, prix et statut.",
        "captures": ["Captures_Code/02_document_xml.png"], "transition": "Fondu enchaîné vers le XSD."},
    "xsd": {
        "visuel": "xml/reservation.xsd (lignes 42–46, 75–79, 106–111) : surlignage du xs:pattern, de DureeType (max 72), puis de "
                  "l'énumération du statut. À droite : xs:unique (lignes 12–15). Puis console « XmlDemo · validation JAXP (sortie "
                  "réelle) » : reservations.xml VALIDE, reservations-invalid.xml INVALIDE (12 erreurs) et quatre erreurs avec "
                  "ligne et colonne.",
        "captures": ["Captures_Code/03_schema_xsd.png", "Captures_Code/04_validation_jaxp.png"],
        "transition": "Fondu vers XPath."},
    "xpath": {
        "visuel": "XPathReservationService.java (lignes 33, 55, 68, 73, 89) avec surlignage synchronisé ; quatre cartes de "
                  "résultats réels : RES001, 5 confirmées, 6 de plus de 2 h, total 37.88 TND (sortie de XmlDemo).",
        "captures": ["Captures_Code/05_requetes_xpath.png"], "transition": "Fondu ; la barre passe à « SOAP & REST »."},
    "soap": {
        "visuel": "Frise « TP 2 · CalculatriceWS → même cycle de vie » : 1 Contrat, 2 Implémentation, 3 Endpoint.publish, 4 WSDL + XSD, "
                  "5 Proxy wsimport, 6 Tests SoapUI (l'étape en cours est allumée). ParkingSoapService.java : @WebService, "
                  "@WebMethod, @WebParam surlignés ; pastilles des 3 opérations. Puis SoapServer.java (Endpoint.create / publish) "
                  "et le WSDL (portType, opérations, adresse du service).",
        "captures": ["Captures_Code/06_contrat_soap_annotations.png", "Captures_Code/07_publication_endpoint.png",
                     "Captures_Code/10_wsdl.png"],
        "transition": "Enchaînement direct (même frise)."},
    "soap2": {
        "visuel": "ReservationRequest.java (JAXB) à gauche, flèche « JAXB », type XSD généré à droite ; surlignage de "
                  "@XmlJavaTypeAdapter / @XmlSchemaType ↔ xs:dateTime. Puis diagramme Client → Proxy (stub, wsimport) → Squelette "
                  "JAX-WS → ParkingSoapServiceImpl ; une enveloppe « <soap:Envelope> » circule. Extrait SoapReservationClient.java "
                  "(getParkingServicePort, port().calculatePrice, catch ReservationFault). Enfin, une enveloppe rouge "
                  "« <soap:Fault> » revient et la console réelle SoapClientDemo affiche RESERVATION_NOT_CONFIRMED.",
        "captures": ["Captures_Code/08_conversion_jaxb.png", "Captures_Code/09_schema_genere_wsdl.png",
                     "Captures_Code/11_client_soap_proxy.png", "Captures_Code/12_soap_fault.png"],
        "transition": "Fondu vers REST."},
    "rest": {
        "visuel": "Bandeau « TP 3 · Calculatrice REST ». ParkingResource.java (@Path, @Produces/@Consumes, @GET + @QueryParam) ; "
                  "pastilles des URI /api/parkings, /api/spots, /api/reservations, /api/users. Puis extrait CRUD (POST → 201 + "
                  "Location, PUT, DELETE → 204) synchronisé avec le tableau des méthodes, et pastilles des codes 400/401/403/404/409. "
                  "Badge « Postman / newman : 69 requêtes · 117 assertions · 0 échec ».",
        "captures": ["Captures_Code/13_ressource_rest.png", "Captures_Code/14_crud_rest.png"],
        "transition": "Fondu vers la comparaison."},
    "pourquoi": {
        "visuel": "Deux cartes : REST (exemples d'URI réelles) et SOAP (3 opérations, champs typés par le WSDL, ReservationFault). "
                  "Puis le parcours réel de l'écran « Détails du parking » : Prix (SOAP) → Vérification (SOAP) → Réservation "
                  "(REST POST) → Ticket (SOAP). Enfin, bandeau vert « Couche métier partagée ».",
        "captures": [], "transition": "Fondu ; la barre passe à « Données & démo »."},
    "bd": {
        "visuel": "Schéma relationnel des 5 tables (colonnes clés, PK/FK) ; les relations 1-N et 1-0..1 se tracent une à une ; "
                  "carte « JPA / Hibernate ». Puis le schéma s'efface : ReservationService.create (verrou + chevauchement) et "
                  "carte « Verrou pessimiste » (PESSIMISTIC_WRITE → SELECT … FOR UPDATE, test JUnit 8 réservations simultanées).",
        "captures": ["Captures_Code/15_entites_relations.png", "Captures_Code/16_reservation_concurrence.png"],
        "transition": "Fondu vers la démonstration."},
    "demo": {
        "visuel": "Captures réelles (UiTourTest) avec zoom lent : recherche → détails du parking + prix SOAP (zoom sur le prix) "
                  "→ dialogue de confirmation → ticket QR Code → historique → annulation. À droite, « Services appelés » : "
                  "chaque appel REST / SOAP s'ajoute au moment où l'écran l'utilise.",
        "captures": ["documentation/screenshots/04, 05, 06, 07, 08, 10"], "transition": "Fondu vers l'assistant."},
    "ia": {
        "visuel": "Capture réelle de l'assistant (zoom lent) ; à droite, la chaîne en 5 étapes : demande → Gemini (critères JSON) "
                  "→ backend ParkingService + MySQL → Gemini (rédaction) → AnswerGuard ; puis pastille « mode secours ».",
        "captures": ["documentation/screenshots/11-assistant-intelligent.png", "Captures_Code/17_integration_gemini.png"],
        "transition": "Fondu vers fond bleu nuit."},
    "fin": {
        "visuel": "Trois piliers : Données (XML·XSD·XPath·JAXB), Communication (SOAP+WSDL · REST+HTTP/JSON), Persistance "
                  "(JPA·MySQL·une seule couche métier). Puis « Merci pour votre attention » et les noms.",
        "captures": [], "transition": "Fin (1,8 s de silence)."},
}

# ------------------------------------------------------------------ transcription
L = ["# ParkSmart AI — Transcription de la vidéo", "",
     f"Durée : **{mmss(sum(p['frames'] for p in plan) / FPS)}** · format 1920×1080, 30 i/s · fichier `Video_ParkSmart_AI.mp4` · "
     "sous-titres : `Sous_titres_ParkSmart_AI.srt`.", "",
     "> **Voix :** une seule voix de synthèse française (edge-tts, `" + VOICE + "`) lit toute la vidéo ; "
     "les parties ne sont pas réparties entre les membres. Les horodatages ci-dessous sont ceux de la vidéo."]
L.append("")
for p, sc in zip(plan, SCENES):
    t0 = p["start_frame"] / FPS
    t1 = t0 + p["frames"] / FPS
    v = VIS[sc["id"]]
    L += [f"## {mmss(t0)} – {mmss(t1)} · {sc['title']}", "",
          f"**Partie :** {PART_NAME[sc['part']]}", ""]
    for (a, b), (sub, _) in zip(p["cues"], sc["sentences"]):
        L.append(f"- `{mmss(t0 + a)}` « {sub} »")
    L += ["", f"**À l'écran :** {v['visuel']}", ""]
    if v["captures"]:
        L.append("**Captures montrées :** " + ", ".join(f"`{c}`" for c in v["captures"]))
        L.append("")
    L += [f"**Transition :** {v['transition']}", ""]
open(os.path.join(OUT, "Transcript_ParkSmart_AI.md"), "w", encoding="utf-8").write("\n".join(L))

# ------------------------------------------------------------------ storyboard
S = ["# ParkSmart AI — Storyboard", "",
     "Vidéo de présentation technique (3 à 4 min) centrée sur les notions du cours : XML / XSD / XPath, SOAP (WSDL, JAXB, "
     "proxy, fault), REST (URI, méthodes, codes HTTP), base de données et architecture orientée services. L'interface n'est "
     "montrée que comme moyen d'utiliser les services.", "",
     "## Identité visuelle", "",
     "| Élément | Choix |", "|---|---|",
     "| Palette | bleu nuit `#14243A` · bleu `#3478F6` · turquoise `#22C7B8` · blanc cassé `#F7F9FC` · gris clair `#E8EDF4` · vert `#22A06B` (+ ambre et rouge pour alertes et erreurs) |",
     "| Typographie | Segoe UI (titres et texte), Cascadia Mono (code) |",
     "| Code | extraits RÉELS lus dans les fichiers du dépôt, numéros de ligne réels, coloration syntaxique ; seules l'indentation commune est retirée et les lignes trop longues sont coupées par « … » |",
     "| Habillage | puce de partie + titre en haut à gauche, sous-titres en bas, barre de progression par partie ; une seule voix |",
     "| Mouvement | apparitions en fondu + glissement (0,5 s, sortie cubique), surlignage progressif des lignes, paquets JSON / XML qui circulent sur les flèches, zoom lent sur les captures d'écran, fondu court entre scènes |", "",
     "## Découpage", "",
     "| # | Temps | Partie | Plan | Éléments visuels |", "|---|---|---|---|---|"]
for i, (p, sc) in enumerate(zip(plan, SCENES)):
    t0 = p["start_frame"] / FPS
    t1 = t0 + p["frames"] / FPS
    S.append(f"| {i + 1} | {mmss(t0)}–{mmss(t1)} | {PART_NAME[sc['part']]} | "
             f"{sc['title']} | {VIS[sc['id']]['visuel']} |")
S += ["", "## Correspondance avec le plan demandé", "",
      "| Partie demandée | Créneau demandé | Créneau réel |", "|---|---|---|"]
want = {"intro": "0:00–0:30", "archi": "0:30–0:55", "xml": "0:55–1:30", "ws": "1:30–2:35", "bd": "2:35–3:10", "ia": "3:10–3:40"}
for pk, label in PARTS:
    ps = [(p, sc) for p, sc in zip(plan, SCENES) if sc["part"] == pk]
    a = ps[0][0]["start_frame"] / FPS
    b = (ps[-1][0]["start_frame"] + ps[-1][0]["frames"]) / FPS
    S.append(f"| {label} | {want[pk]} | {mmss(a)}–{mmss(b)} |")
S += ["", "La partie SOAP & REST dure environ 1 min 20 au lieu de 1 min 05 : c'est le cœur technique demandé. La durée "
      "totale reste sous 4 minutes.", "",
      "## Régénérer la vidéo", "",
      "```bash",
      "cd documentation/video_presentation/_source",
      "python tts.py <dossier_travail> +18%          # voix (edge-tts, connexion Internet)",
      "python render.py <dossier_travail> plan        # timeline + piste audio + .srt",
      "python render.py <dossier_travail> scene titre,probleme,archi,xml,xsd,xpath,soap,soap2,rest,pourquoi,bd,demo,ia,fin",
      "python render.py <dossier_travail> final ../Video_ParkSmart_AI.mp4",
      "python captures.py ../Captures_Code            # captures de code annotées",
      "python render.py <dossier_travail> arch ../Architecture_ParkSmart_AI.png",
      "```", "",
      "Dépendances Python : Pillow, Pygments, numpy, edge-tts, imageio-ffmpeg. Le texte de la narration est dans "
      "`_source/narration.py` (texte affiché + variante de prononciation)."]
open(os.path.join(OUT, "Storyboard_ParkSmart_AI.md"), "w", encoding="utf-8").write("\n".join(S))
print("docs ok")
