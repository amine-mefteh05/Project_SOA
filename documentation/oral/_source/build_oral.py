# -*- coding: utf-8 -*-
"""
Génère le guide de présentation orale (HTML puis PDF) avec le code RÉEL coloré comme dans un IDE.
  python build_oral.py            -> ../Guide_Oral_ParkSmart_AI.html  +  ../../Code_Explique_Oral_ParkSmart_AI.pdf
Le code est lu dans les fichiers du dépôt : numéros de ligne réels, contenu non modifié.
"""
import html, os, subprocess, sys
from pygments import lex
from pygments.lexers import JavaLexer, XmlLexer, BashLexer, TextLexer
from pygments.token import Token

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
OUT_HTML = os.path.join(HERE, "..", "Guide_Oral_ParkSmart_AI.html")
OUT_PDF = os.path.join(ROOT, "documentation", "Code_Explique_Oral_ParkSmart_AI.pdf")
B = "backend/src/main/java/com/parksmart/"
F = "frontend/src/main/java/com/parksmart/ui/"

# ------------------------------------------------------------------ couleurs (thème type VS Code Dark+)
COL = {"kw": "#569CD6", "type": "#4EC9B0", "ann": "#C586C0", "str": "#CE9178", "com": "#6A9955",
       "num": "#B5CEA8", "fn": "#DCDCAA", "tag": "#569CD6", "attr": "#9CDCFE", "txt": "#D4D4D4", "op": "#D4D4D4"}


def color(tt):
    if tt in Token.Comment:
        return COL["com"], True
    if tt in Token.Name.Decorator:
        return COL["ann"], False
    if tt in Token.Keyword.Type or tt in Token.Keyword.Declaration and False:
        return COL["kw"], False
    if tt in Token.Keyword:
        return COL["kw"], False
    if tt in Token.Literal.String:
        return COL["str"], False
    if tt in Token.Literal.Number:
        return COL["num"], False
    if tt in Token.Name.Tag:
        return COL["tag"], False
    if tt in Token.Name.Attribute:
        return COL["attr"], False
    if tt in Token.Name.Class or tt in Token.Name.Namespace:
        return COL["type"], False
    if tt in Token.Name.Function:
        return COL["fn"], False
    return COL["txt"], False


def lexer_for(path):
    ext = os.path.splitext(path)[1].lower()
    if ext == ".java":
        return JavaLexer()
    if ext in (".xml", ".xsd", ".wsdl"):
        return XmlLexer()
    if ext in (".sh", ".cmd"):
        return BashLexer()
    return TextLexer()


def tokenized(path, text=None):
    if text is None:
        with open(os.path.join(ROOT, path), encoding="utf-8") as f:
            text = f.read().expandtabs(4)
    lines, cur = [], []
    for tt, val in lex(text, lexer_for(path)):
        parts = val.split("\n")
        for i, p in enumerate(parts):
            if p:
                cur.append((tt, p))
            if i < len(parts) - 1:
                lines.append(cur)
                cur = []
    if cur:
        lines.append(cur)
    return lines


def code(path, ranges, hl=(), title=None, text=None, numbers=True):
    """Bloc de code réel : ranges = [(début, fin), ...] en numéros de ligne du fichier."""
    toks = tokenized(path, text)
    hl = set(hl)
    allnums = [n for a, b in ranges for n in range(a, b + 1)]
    for n in hl:
        assert n in allnums, f"{path}: ligne surlignée {n} hors des extraits"
    # retrait commun (affichage seulement)
    raws = ["".join(v for _, v in toks[n - 1]) for n in allnums if n - 1 < len(toks)]
    ind = min((len(r) - len(r.lstrip(" ")) for r in raws if r.strip()), default=0)
    width = len(str(max(allnums)))
    rows = []
    for k, (a, b) in enumerate(ranges):
        if k:
            rows.append('<div class="ln gap"><span class="no"></span><span class="src">⋮</span></div>')
        for n in range(a, b + 1):
            spans, skip = [], ind
            for tt, val in toks[n - 1] if n - 1 < len(toks) else []:
                if skip:
                    s = min(skip, len(val) - len(val.lstrip(" ")))
                    val, skip = val[s:], skip - s
                    if not val:
                        continue
                    skip = 0
                c, it = color(tt)
                style = f"color:{c}" + (";font-style:italic" if it else "")
                spans.append(f'<span style="{style}">{html.escape(val)}</span>')
            cls = "ln hl" if n in hl else "ln"
            no = f'<span class="no">{str(n).rjust(width)}</span>' if numbers else ""
            rows.append(f'<div class="{cls}">{no}<span class="src">{"".join(spans) or "&nbsp;"}</span></div>')
    head = html.escape(title or path)
    return f'<div class="code"><div class="code-head"><span class="dots"><i></i><i></i><i></i></span>{head}</div>' \
           f'<div class="code-body">{"".join(rows)}</div></div>'


def snippet(text, kind, title):
    """Petit bloc non issu d'un fichier (commandes, sortie console réelle)."""
    path = {"bash": "x.sh", "text": "x.txt", "xml": "x.xml", "java": "x.java"}[kind]
    n = text.count("\n") + 1
    return code(path, [(1, n)], title=title, text=text, numbers=False)


def table(head, rows):
    h = "".join(f"<th>{c}</th>" for c in head)
    r = "".join("<tr>" + "".join(f"<td>{c}</td>" for c in row) + "</tr>" for row in rows)
    return f'<table><thead><tr>{h}</tr></thead><tbody>{r}</tbody></table>'


def say(*items):
    li = "".join(f"<li>{i}</li>" for i in items)
    return f'<div class="say"><div class="box-title">Ce que je dis</div><ul>{li}</ul></div>'


def qa(*pairs):
    li = "".join(f'<div class="q"><b>{q}</b><br>{a}</div>' for q, a in pairs)
    return f'<div class="qa"><div class="box-title">Si le prof demande</div>{li}</div>'


def keys(*items):
    li = "".join(f"<li><code>l. {n}</code> {t}</li>" for n, t in items)
    return f'<div class="keys"><div class="box-title">Lignes clés (surlignées)</div><ul>{li}</ul></div>'


def section(num, title, essential, files, *parts):
    tag = '<span class="tag must">À PRÉSENTER</span>' if essential else '<span class="tag opt">SI LE PROF DEMANDE</span>'
    f = "".join(f"<code>{x}</code>" for x in files)
    return f'<section><h2><span class="num">{num}</span>{title}{tag}</h2>' \
           f'<div class="files">Fichiers à ouvrir : {f}</div>{"".join(parts)}</section>'


# =================================================================== CONTENU
S = []

S.append(section("1", "Architecture : qui parle à qui", True,
    ["documentation/video_presentation/Architecture_ParkSmart_AI.png"],
    '<img class="arch" src="../video_presentation/Architecture_ParkSmart_AI.png" alt="Architecture">',
    say("ParkSmart AI suit une <b>architecture orientée services</b> : le client JavaFX ne touche jamais la base de données.",
        "Il ne connaît que deux contrats : <b>REST</b> sur le port 8080 (JSON) et <b>SOAP</b> sur le port 8081 (XML décrit par un WSDL).",
        "REST et SOAP délèguent à la <b>même couche métier</b> (<code>service/*</code>), qui accède à MySQL par JPA : chaque règle est écrite une seule fois.",
        "Si on change la base ou l'interface, le reste ne bouge pas : c'est l'intérêt de séparer contrat, métier et données."),
    qa(("Pourquoi le client n'accède pas directement à MySQL ?",
        "Il dépend seulement des contrats (URL REST, WSDL). La base peut changer sans modifier le client ; la sécurité et les règles restent côté serveur."),
       ("Où sont démarrés les deux services ?",
        "Dans <code>ParkSmartServer.java</code> : Jersey sur Grizzly pour REST (<code>GrizzlyHttpServerFactory</code>) et <code>SoapServer</code> (<code>Endpoint.publish</code>) pour SOAP, dans le même processus."))))

S.append(section("2", "XML : représenter les réservations", True, ["xml/reservations.xml"],
    code("xml/reservations.xml", [(8, 18)], hl=[8, 9, 15, 16]),
    keys((8, "élément racine <code>&lt;reservations&gt;</code> avec deux attributs (source, generatedAt)."),
         (9, "chaque réservation a un attribut <code>id</code> obligatoire (RES + chiffres)."),
         (15, "<code>prix</code> : une valeur + un attribut <code>devise</code>."),
         (16, "<code>statut</code> : valeur prise dans une liste fermée (définie dans le XSD).")),
    say("Comme au <b>TP1</b>, nous avons modélisé un domaine réel en XML : ici les réservations du parking.",
        "XML est un format <b>structuré et auto-descriptif</b> : chaque donnée est nommée par sa balise, ce qui permet l'échange entre applications.",
        "Les identifiants sont des <b>attributs</b>, les données métier des <b>éléments</b>. C'est aussi le format des messages SOAP."),
    qa(("Bien formé ou valide ?", "Bien formé = syntaxe correcte (une racine, balises fermées et bien imbriquées). Valide = respecte en plus le XSD."),
       ("Attribut ou élément ?", "Attribut pour une métadonnée simple (id, devise) ; élément pour une donnée métier ou une structure."))))

S.append(section("3", "XSD : le contrat des données", True, ["xml/reservation.xsd", "xml/reservations-invalid.xml"],
    code("xml/reservation.xsd", [(10, 16), (27, 39), (42, 46), (75, 79), (106, 113)],
         hl=[12, 13, 14, 28, 32, 38, 44, 76, 77, 108, 109, 110, 111]),
    keys((12, "<code>xs:unique</code> : selector = les réservations, field = <code>@id</code> → pas deux fois le même id."),
         (28, "<code>xs:sequence</code> : les éléments doivent arriver dans cet ordre."),
         (32, "<code>minOccurs=\"0\"</code> : le véhicule est facultatif (les autres sont obligatoires)."),
         (38, "<code>use=\"required\"</code> : l'attribut id est obligatoire."),
         (44, "<code>xs:pattern</code> : RES suivi de 3 à 6 chiffres."),
         (76, "durée = entier positif, <code>maxInclusive 72</code> → de 1 à 72 heures."),
         (108, "<code>xs:enumeration</code> : 4 statuts autorisés seulement.")),
    table(["Règle du XSD", "Erreur réelle trouvée dans reservations-invalid.xml"],
          [["pattern de l'id", "<code>RES01</code> refusé (ligne 13)"],
           ["énumération du statut", "<code>VALIDEE</code> refusé (ligne 20)"],
           ["ordre de la séquence", "<code>placeId</code> avant <code>parkingId</code> (ligne 24)"],
           ["durée positive", "<code>-3</code> refusé (ligne 26)"],
           ["2 décimales max (fractionDigits)", "<code>4.555</code> refusé (ligne 27)"],
           ["xs:unique", "doublon <code>RES103</code> (ligne 39)"]]),
    say("Le XSD est le <b>contrat des données</b> : il dit quels éléments sont obligatoires, leur ordre, leurs types et leurs contraintes.",
        "Nous utilisons des <b>types simples</b> restreints (pattern, énumération, bornes) et des <b>types complexes</b> (séquence + attributs).",
        "Sur notre fichier volontairement invalide, le validateur trouve <b>12 erreurs</b>, avec ligne et colonne."),
    qa(("Type simple ou complexe ?", "Simple = une valeur texte restreinte, sans enfant ni attribut. Complexe = des éléments enfants et/ou des attributs."),
       ("Pourquoi <code>xs:ID</code> et <code>xs:unique</code> ?", "xs:ID impose déjà l'unicité ; xs:unique rend la règle explicite et lisible dans le schéma."))))

S.append(section("4", "Validation JAXP et requêtes XPath (TP1)", True,
    [B + "xml/XmlValidationService.java", B + "xml/XPathReservationService.java"],
    code(B + "xml/XmlValidationService.java", [(33, 38), (64, 66), (73, 83)], hl=[34, 38, 66, 73, 82]),
    keys((34, "<code>SchemaFactory</code> pour le langage W3C XML Schema (comme au TP1)."),
         (38, "compilation du fichier <code>reservation.xsd</code> en objet <code>Schema</code>."),
         (66, "un <code>Validator</code> par validation (il n'est pas thread-safe)."),
         (73, "l'<code>ErrorHandler</code> collecte TOUTES les erreurs au lieu de s'arrêter à la première."),
         (82, "<code>validate</code> lance la validation du document.")),
    code(B + "xml/XPathReservationService.java", [(33, 33), (50, 56), (63, 74), (82, 90)], hl=[33, 55, 68, 73, 84, 89]),
    keys((33, "<code>XPathFactory</code> → objet <code>XPath</code> (API JAXP du TP1)."),
         (55, "recherche par attribut : <code>//reservation[@id='RES001']</code>."),
         (68, "filtre sur un élément enfant : <code>//reservation[statut='CONFIRMEE']</code>."),
         (73, "comparaison numérique : <code>//reservation[duree &gt; 2]</code>."),
         (84, "fonction <code>count()</code>."),
         (89, "fonction <code>sum()</code> sur les prix confirmés.")),
    table(["Expression", "Résultat réel (XmlDemo)"],
          [["<code>//reservation[@id='RES001']</code>", "RES001 · PARK001 · 2 h · 5.00 TND"],
           ["<code>//reservation[statut='CONFIRMEE']</code>", "5 réservations"],
           ["<code>//reservation[duree &gt; 2]</code>", "6 réservations"],
           ["<code>count(//reservation)</code>", "10"],
           ["<code>sum(//reservation[statut='CONFIRMEE']/prix)</code>", "37.88 TND"]]),
    say("Nous avons repris les API du TP1 : <b>SchemaFactory → Schema → Validator</b> pour valider, <b>XPathFactory</b> pour interroger.",
        "XPath évite de parcourir l'arbre à la main : une expression sélectionne directement les nœuds voulus.",
        "<code>//</code> = n'importe où dans le document, <code>[...]</code> = un filtre, <code>@</code> = un attribut."),
    qa(("Risque d'injection XPath ?", "L'identifiant est vérifié par la regex <code>RES[0-9]{3,6}</code> et le statut par une liste avant d'être mis dans l'expression."),
       ("Pourquoi désactiver les DTD externes ?", "Pour bloquer les attaques XXE (lecture de fichiers via une entité externe)."))))

S.append(section("5", "SOAP : le contrat du service (TP2)", True, [B + "soap/ParkingSoapService.java"],
    code(B + "soap/ParkingSoapService.java", [(21, 46)], hl=[21, 22, 29, 30, 32, 35, 38, 39, 40, 43, 46]),
    keys((21, "<code>@WebService</code> : l'interface devient le contrat (portType du WSDL), namespace <code>http://soap.parksmart.com/</code>."),
         (22, "<code>@SOAPBinding(DOCUMENT, LITERAL)</code> : style document/literal (recommandé WS-I)."),
         (29, "<code>@WebMethod</code> : chaque méthode = une opération (3 opérations)."),
         (30, "<code>@WebResult</code> : nom de l'élément XML de la réponse."),
         (32, "<code>@WebParam</code> : nom de l'élément XML du paramètre ; <code>throws ReservationFault</code> → un &lt;fault&gt; dans le WSDL.")),
    table(["Opération", "Entrée", "Sortie"],
          [["<code>validateReservation</code>", "reservationRequest (userId, spotId, startTime, durationHours, vehiclePlate)", "validationResult"],
           ["<code>calculatePrice</code>", "parkingId, durationHours, spotType", "priceQuote"],
           ["<code>generateTicket</code>", "reservationId", "ticket (avec QR Code en base64Binary)"]]),
    say("Comme au TP2 avec <b>CalculatriceWS</b>, nous partons d'une interface annotée : c'est le <b>SEI</b>, la source du WSDL.",
        "<code>@WebService</code>, <code>@WebMethod</code> et <code>@WebParam</code> définissent trois opérations métier : valider une réservation, calculer un prix, générer un ticket.",
        "Nous avons choisi SOAP pour ces opérations parce qu'elles ont besoin d'un <b>contrat strict</b> : chaque champ est typé dans le WSDL/XSD et les erreurs sont déclarées."),
    qa(("Document/literal, c'est quoi ?", "Le corps du message SOAP est un document XML décrit par un schéma XSD (et non un appel RPC encodé)."),)))

S.append(section("6", "SOAP : implémentation et publication", True,
    [B + "soap/ParkingSoapServiceImpl.java", B + "soap/SoapServer.java"],
    code(B + "soap/ParkingSoapServiceImpl.java", [(29, 33), (69, 73), (116, 127)], hl=[29, 30, 72, 117, 120, 121]),
    keys((29, "<code>endpointInterface</code> relie la classe au contrat ; <code>serviceName</code>/<code>portName</code> deviennent &lt;service&gt; et &lt;port&gt;."),
         (72, "aucune règle ici : on délègue à <code>parkingService</code>, le même service que REST."),
         (117, "<code>call(...)</code> exécute l'appel métier…"),
         (120, "…et transforme toute exception métier en <code>ReservationFault</code> (code + message).")),
    code(B + "soap/SoapServer.java", [(27, 33)], hl=[28, 30, 31]),
    keys((28, "<code>Endpoint.create</code> : l'implémentation devient un point d'accès SOAP."),
         (30, "un pool de 8 threads traite plusieurs requêtes en parallèle."),
         (31, "<code>publish</code> : le service écoute sur <code>http://localhost:8081/ws/parking</code> et le WSDL est généré (<code>?wsdl</code>).")),
    say("L'implémentation ne contient <b>aucune règle métier</b> : elle délègue à la couche service et traduit les erreurs en SOAP Fault.",
        "<code>Endpoint.publish</code>, comme dans <code>ServeurJWS</code> au TP2, publie le service et génère automatiquement le WSDL.",
        "On teste avec <b>SoapUI</b> : 10 étapes, 32 assertions, 0 échec (<code>tests/soapui/</code>)."),
    qa(("Qui génère le WSDL ?", "JAX-WS, au moment de la publication, à partir des annotations et des classes JAXB."),)))

S.append(section("7", "SOAP Fault : une erreur métier typée", True, [B + "soap/ReservationFault.java"],
    code(B + "soap/ReservationFault.java", [(11, 29)], hl=[11, 12, 27, 28]),
    keys((11, "<code>@WebFault</code> : l'exception est déclarée dans le WSDL (&lt;fault name=\"ReservationFault\"&gt;)."),
         (27, "<code>getFaultInfo()</code> : JAX-WS sérialise ce détail (code, message) dans &lt;detail&gt;.")),
    snippet("generateTicket(reservationId=82) → SOAP Fault attendu\n"
            "→ SOAP Fault reçu : code = RESERVATION_NOT_CONFIRMED | message = La réservation RES000082 est annulée : aucun ticket ne peut être délivré.",
            "text", "documentation/soap-client-demo-output.txt (sortie réelle)"),
    say("Quand une règle métier échoue, le client ne reçoit pas une erreur vague : il reçoit un <b>&lt;soap:Fault&gt;</b> avec un code précis.",
        "Exemple réel : demander le ticket d'une réservation annulée renvoie <code>RESERVATION_NOT_CONFIRMED</code>.",
        "Côté client, <code>wsimport</code> régénère l'exception : on fait simplement <code>catch (ReservationFault f)</code>."),))

S.append(section("8", "JAXB : de Java à XML", True,
    [B + "soap/types/ReservationRequest.java", "frontend/src/main/wsdl/ParkingService_schema1.xsd"],
    code(B + "soap/types/ReservationRequest.java", [(14, 27)], hl=[15, 19, 22, 23]),
    code("frontend/src/main/wsdl/ParkingService_schema1.xsd", [(23, 31)], hl=[23, 25, 27],
         title="frontend/src/main/wsdl/ParkingService_schema1.xsd  (XSD généré par JAX-WS)"),
    table(["Java (JAXB)", "XSD généré"],
          [["<code>@XmlType(name=\"reservationRequest\")</code>", "<code>complexType name=\"reservationRequest\"</code>"],
           ["<code>propOrder = {...}</code>", "ordre de la <code>xs:sequence</code>"],
           ["<code>@XmlElement(required = true)</code>", "élément obligatoire (pas de minOccurs=\"0\")"],
           ["champ sans annotation (userId)", "<code>minOccurs=\"0\"</code> (facultatif)"],
           ["<code>LocalDateTime</code> + <code>LocalDateTimeAdapter</code>", "<code>xs:dateTime</code>"]]),
    say("<b>JAXB</b> fait la conversion entre objets Java et XML : marshalling (Java → XML) et unmarshalling (XML → Java).",
        "Chaque annotation JAXB se retrouve dans le schéma généré : la classe devient un <code>complexType</code>, la date un <code>xs:dateTime</code>.",
        "JAXB ne connaît pas <code>java.time</code> : notre <code>LocalDateTimeAdapter</code> fait la conversion."),
    qa(("Où d'autre utilisez-vous JAXB ?", "Dans <code>XmlExportService</code> : export de la base en XML, validé par le XSD pendant la génération (<code>m.setSchema(...)</code>)."),)))

S.append(section("9", "WSDL : le contrat publié", True, ["frontend/src/main/wsdl/ParkingService.wsdl", "http://localhost:8081/ws/parking?wsdl"],
    code("frontend/src/main/wsdl/ParkingService.wsdl", [(28, 33), (45, 58), (84, 88)], hl=[28, 29, 45, 46, 55, 84, 86]),
    table(["Partie", "Question à laquelle elle répond", "Vient de"],
          [["<code>types</code>", "quels types de données ?", "classes JAXB"],
           ["<code>message</code>", "quels messages d'entrée/sortie ?", "paramètres et retours"],
           ["<code>portType</code>", "quelles opérations ? (abstrait)", "interface @WebService"],
           ["<code>binding</code>", "quel protocole et quel format ?", "@SOAPBinding : SOAP/HTTP, document/literal"],
           ["<code>service</code> / <code>port</code>", "à quelle adresse ?", "Endpoint.publish"]]),
    say("Le WSDL est le <b>contrat</b> que le client lit : les opérations (portType), le format (binding) et l'adresse (service).",
        "On le consulte à <code>http://localhost:8081/ws/parking?wsdl</code> ; une copie est versionnée pour que le client compile sans serveur."),))

S.append(section("10", "Client SOAP : wsimport et proxy", True,
    ["frontend/pom.xml", F + "service/SoapReservationClient.java"],
    code("frontend/pom.xml", [(86, 106)], hl=[88, 94, 97, 99, 103]),
    code(F + "service/SoapReservationClient.java", [(38, 61)], hl=[41, 42, 43, 44, 56, 59, 60]),
    keys((41, "<code>ParkingService</code> (classe générée) lit le WSDL."),
         (42, "<code>getParkingServicePort()</code> renvoie le <b>proxy</b> (stub), qui implémente l'interface du service."),
         (43, "on peut changer l'adresse du serveur sans régénérer le proxy."),
         (56, "<code>port().calculatePrice(...)</code> : ressemble à un appel local, envoie en réalité une enveloppe SOAP."),
         (59, "le SOAP Fault redevient une exception Java typée.")),
    table(["Applications réparties (RMI/CORBA)", "Équivalent SOAP dans ParkSmart"],
          [["interface distante / IDL", "WSDL + interface ParkingSoapService"],
           ["stub client", "proxy généré par wsimport"],
           ["skeleton serveur", "runtime JAX-WS derrière Endpoint"],
           ["sérialisation", "JAXB (Java ↔ XML)"],
           ["enregistrement (registry)", "Endpoint.publish(adresse)"],
           ["exception distante", "ReservationFault (&lt;soap:Fault&gt;)"]]),
    say("<code>wsimport</code> lit le WSDL à la compilation et génère le proxy, les classes JAXB et l'exception.",
        "Parcours d'un appel : le <b>proxy</b> sérialise les paramètres en XML → HTTP POST vers le port 8081 → le <b>squelette</b> JAX-WS décode l'enveloppe → appel de <code>ParkingSoapServiceImpl</code> → réponse XML ou fault.",
        "C'est le même principe que stub/skeleton en RMI, mais en XML sur HTTP, donc indépendant du langage."),))

S.append(section("11", "REST : ressource et CRUD (TP3)", True, [B + "rest/ParkingResource.java"],
    code(B + "rest/ParkingResource.java", [(33, 46), (81, 102)], hl=[33, 34, 35, 42, 43, 81, 82, 85, 89, 90, 96, 101]),
    keys((33, "<code>@Path(\"parkings\")</code> : l'URI de la ressource → <code>/api/parkings</code>."),
         (34, "<code>@Produces</code>/<code>@Consumes</code> : la représentation est du JSON."),
         (42, "<code>@GET</code> + <code>@QueryParam</code> : lecture filtrée (<code>?city=Sfax&amp;zone=...</code>)."),
         (81, "<code>@POST</code> : création → <b>201 Created</b> + en-tête Location (ligne 85)."),
         (82, "<code>@Secured(Role.ADMIN)</code> : réservé à l'administrateur (sinon 401/403)."),
         (89, "<code>@PUT</code> + <code>@Path(\"{id}\")</code> : modification → 200."),
         (96, "<code>@DELETE</code> → <b>204 No Content</b> (ligne 101).")),
    table(["Méthode", "Action", "Réponse"],
          [["GET", "lire", "200 OK"], ["POST", "créer", "201 Created + Location"],
           ["PUT", "modifier", "200 OK"], ["DELETE", "supprimer / annuler", "204 No Content"]]),
    say("Comme au <b>TP3</b>, nous utilisons Jersey (JAX-RS) et les annotations <code>@Path</code>, <code>@GET</code>, <code>@QueryParam</code>, <code>@Produces</code>.",
        "L'<b>URI désigne la ressource</b>, la <b>méthode HTTP</b> dit l'action : il n'y a jamais de verbe dans l'URI.",
        "Testé avec Postman/newman : 69 requêtes, 117 assertions, 0 échec."),
    qa(("Idempotent ?", "GET, PUT et DELETE donnent le même résultat si on les répète ; POST crée une nouvelle ressource à chaque appel."),
       ("Différence avec le TP3 ?", "Même Jersey, mais sur un serveur Grizzly embarqué au lieu d'un WAR déployé sur Tomcat."))))

S.append(section("12", "REST : réservations et codes d'erreur", True,
    [B + "rest/ReservationResource.java", B + "rest/error/ParkSmartExceptionMapper.java"],
    code(B + "rest/ReservationResource.java", [(66, 90)], hl=[67, 70, 75, 85, 88, 89]),
    keys((67, "POST : création → 201 ; 400 si données invalides ; 409 si la place est déjà réservée."),
         (75, "PUT : modification (le prix est recalculé, les conflits revérifiés)."),
         (85, "DELETE = <b>annulation logique</b> : le statut passe à ANNULEE, la ligne reste dans l'historique.")),
    code(B + "rest/error/ParkSmartExceptionMapper.java", [(14, 27)], hl=[15, 16, 25]),
    table(["Exception métier", "Code HTTP"],
          [["BusinessValidationException", "400 Bad Request"], ["AuthenticationException", "401 Unauthorized"],
           ["AccessDeniedException", "403 Forbidden"], ["ResourceNotFoundException", "404 Not Found"],
           ["ConflictException", "409 Conflict"], ["autre (ThrowableMapper)", "500"]]),
    say("Toutes les erreurs suivent le même format JSON : <code>{\"status\":409,\"code\":\"RESERVATION_CONFLICT\",\"message\":\"…\"}</code>.",
        "Les <b>mêmes exceptions</b> deviennent des codes HTTP en REST et des <code>ReservationFault</code> en SOAP."),
    qa(("401 ou 403 ?", "401 = pas authentifié (pas de jeton ou jeton invalide). 403 = authentifié mais rôle insuffisant."),)))

S.append(section("13", "Base de données et JPA", True,
    ["database/schema.sql", "backend/src/main/resources/META-INF/persistence.xml", B + "model/Reservation.java"],
    table(["Table", "Colonnes clés", "Relation"],
          [["users", "id, email UNIQUE, password_hash, role", "1 utilisateur → N réservations"],
           ["parking", "id, code UNIQUE, city, zone, hourly_rate, daily_rate", "1 parking → N places"],
           ["parking_spot", "id, parking_id FK, code, type, status", "1 place → N réservations"],
           ["reservation", "id, user_id FK, spot_id FK, start_time, end_time, price, status, version", "1 réservation → 0..1 ticket"],
           ["ticket", "id, reservation_id FK UNIQUE, ticket_number, qr_token", ""]]),
    code("backend/src/main/resources/META-INF/persistence.xml", [(8, 16)], hl=[8, 9]),
    code(B + "model/Reservation.java", [(27, 29), (39, 45), (59, 62), (73, 80)], hl=[27, 39, 40, 43, 44, 59, 74, 79]),
    keys((27, "<code>@Entity</code> + <code>@Table</code> : la classe correspond à la table <code>reservation</code>."),
         (39, "<code>@ManyToOne</code> + <code>@JoinColumn(user_id)</code> : N réservations → 1 utilisateur."),
         (43, "N réservations → 1 place (<code>spot_id</code>)."),
         (59, "<code>@Enumerated(STRING)</code> : le statut est stocké en texte."),
         (74, "<code>@Version</code> : verrouillage optimiste."),
         (79, "<code>@OneToOne(mappedBy)</code> : 1 réservation → au plus 1 ticket.")),
    say("La base MySQL a <b>5 tables</b> ; JPA/Hibernate associe chaque table à une entité Java.",
        "Les services n'écrivent pas de SQL à la main pour le CRUD : ils passent par des <b>repositories JPA</b>.",
        "Au démarrage, Hibernate <b>valide</b> que les entités correspondent au schéma (<code>validate</code>)."),
    qa(("RESOURCE_LOCAL ?", "Les transactions sont gérées par l'application elle-même (notre TransactionManager), sans serveur Java EE."),)))

S.append(section("14", "Transactions et double réservation", True,
    [B + "repository/TransactionManager.java", B + "service/ReservationService.java", B + "repository/ParkingSpotRepository.java"],
    code(B + "repository/TransactionManager.java", [(25, 47)], hl=[27, 32, 34, 36, 40]),
    keys((27, "si une transaction est déjà ouverte sur ce thread, on y participe."),
         (32, "un <code>EntityManager</code> par thread (ThreadLocal)."),
         (34, "<code>begin</code> … <code>commit</code> (ligne 36) si tout réussit…"),
         (40, "… sinon <code>rollback</code> : rien n'est enregistré.")),
    code(B + "service/ReservationService.java", [(67, 80)], hl=[71, 72, 78, 79]),
    code(B + "repository/ParkingSpotRepository.java", [(34, 41)], hl=[40]),
    code(B + "repository/ReservationRepository.java", [(52, 58)], hl=[57]),
    keys((72, "la place est lue avec un <b>verrou pessimiste</b> (<code>PESSIMISTIC_WRITE</code> → <code>SELECT … FOR UPDATE</code>)."),
         (78, "on cherche les réservations confirmées qui chevauchent la période…"),
         (79, "… s'il y en a une → <code>ConflictException</code> → HTTP 409 (ou SOAP Fault)."),
         (57, "deux périodes se chevauchent si début1 &lt; fin2 et fin1 &gt; début2.")),
    say("Pour qu'une place ne soit <b>jamais réservée deux fois</b>, la création se fait dans une transaction qui verrouille la place.",
        "Une deuxième réservation simultanée attend la fin de la première, puis voit le chevauchement et reçoit un 409.",
        "Preuve : un test JUnit lance <b>8 réservations simultanées</b> sur la même place : une seule réussit."),
    qa(("Pessimiste ou optimiste ?", "Pessimiste : on bloque la ligne avant de lire. Optimiste (<code>@Version</code>) : on détecte le conflit au moment du commit."),)))

S.append(section("15", "Tarification", False, [B + "service/PricingService.java", B + "model/SpotType.java"],
    code(B + "service/PricingService.java", [(25, 39)], hl=[34, 35, 36, 37, 39]),
    code(B + "model/SpotType.java", [(11, 14)], hl=[13, 14]),
    say("Jours complets au tarif journalier, heures restantes plafonnées au tarif journalier, puis coefficient du type de place.",
        "Exemple réel : 3 h × 2.50 TND = 7.50 TND, place électrique × 1.25 → <b>9.38 TND</b> (calculé par l'opération SOAP <code>calculatePrice</code>)."),))

S.append(section("16", "Sécurité", False, [B + "security/AuthenticationFilter.java", B + "security/PasswordHasher.java"],
    code(B + "security/AuthenticationFilter.java", [(30, 33), (41, 63)], hl=[30, 43, 44, 45, 48, 52, 53, 57]),
    keys((30, "<code>@Secured</code> (NameBinding) : le filtre ne s'applique qu'aux méthodes annotées."),
         (44, "pas d'en-tête <code>Authorization: Bearer …</code> → 401."),
         (48, "jeton inconnu ou expiré → 401."),
         (52, "rôle insuffisant → 403."),
         (57, "l'utilisateur est placé dans le <code>SecurityContext</code> pour les ressources.")),
    say("Les mots de passe sont hachés avec <b>BCrypt</b> ; la connexion renvoie un jeton aléatoire (<code>SecureRandom</code>) gardé en mémoire avec une expiration.",
        "Limites connues : jetons perdus au redémarrage ; le service SOAP n'a pas d'authentification (WS-Security non implémenté)."),))

S.append(section("17", "Assistant Gemini", True, [B + "ai/AssistantService.java", B + "ai/AnswerGuard.java", B + "ai/GeminiClient.java"],
    code(B + "ai/AssistantService.java", [(73, 107)], hl=[74, 79, 91, 97, 98]),
    keys((74, "1. critères extraits par des règles simples (toujours)."),
         (79, "si une clé existe : Gemini extrait aussi les critères (réponse JSON) ; une zone inventée est ignorée."),
         (91, "2. les parkings, places et prix viennent de <b>MySQL</b> (ParkingService)."),
         (97, "3. Gemini rédige l'explication à partir de ces seules données…"),
         (98, "… et <code>AnswerGuard</code> rejette le texte s'il cite un montant absent des données.")),
    code(B + "ai/AnswerGuard.java", [(17, 18), (23, 38)], hl=[17, 33, 34, 35]),
    code(B + "ai/GeminiClient.java", [(24, 24)], hl=[24]),
    say("Gemini aide l'utilisateur à chercher en <b>langage naturel</b> (« près du centre-ville, 3 h, budget limité »).",
        "Mais Gemini ne décide rien : les parkings, les disponibilités, les prix et la validation des réservations restent dans <b>notre backend</b>.",
        "Sans clé, un <b>mode secours</b> à base de règles prend le relais. Gemini est lui-même un service REST externe que nous appelons en JSON."),))

# ------------------------------------------------------------------ questions + démo
QUESTIONS = [
    ("Pourquoi SOAP <b>et</b> REST ?", "REST pour gérer les ressources (lister, créer, modifier, annuler). SOAP pour 3 opérations métier sous contrat strict (WSDL + XSD, faults déclarés). Les deux appellent la même couche métier."),
    ("SOAP est-il plus sécurisé ?", "Pas automatiquement : notre SOAP n'a pas de WS-Security. Le choix vient du besoin de contrat, pas de la sécurité."),
    ("Les parties d'un WSDL ?", "types, message, portType, binding, service/port."),
    ("Rôle de JAXB ?", "Conversion Java ↔ XML pour les messages SOAP et l'export XML."),
    ("Stub et skeleton ?", "Stub = proxy client généré par wsimport. Skeleton = runtime JAX-WS côté serveur."),
    ("Bien formé / valide ?", "Bien formé = syntaxe XML correcte ; valide = conforme au XSD."),
    ("xs:unique ?", "selector = les éléments, field = la valeur qui doit être unique (@id)."),
    ("POST /reservations renvoie quoi ?", "201 + Location ; 400 données invalides ; 409 conflit."),
    ("DELETE supprime la réservation ?", "Non : annulation logique (ANNULEE), 204, historique conservé."),
    ("401 / 403 ?", "401 non authentifié ; 403 authentifié mais rôle insuffisant."),
    ("Double réservation ?", "Transaction + SELECT … FOR UPDATE + vérification des chevauchements ; test 8 threads → 1 succès."),
    ("Et si Gemini invente un prix ?", "AnswerGuard rejette la réponse ; un texte standard est affiché."),
    ("Comment avez-vous testé ?", "49 tests JUnit, Postman/newman 69 requêtes, SoapUI 32 assertions, test d'interface UiTourTest."),
    ("Lien avec les TP ?", "TP1 : XML/XSD/XPath (JAXP). TP2 : SOAP (@WebService, Endpoint.publish, WSDL, SoapUI). TP3 : REST (Jersey, Postman)."),
]

PLAN = [
    ("1", "Architecture", "Architecture_ParkSmart_AI.png", "Le client ne connaît que deux contrats, REST et SOAP ; une seule couche métier accède à MySQL."),
    ("2", "XML", "xml/reservations.xml", "Comme au TP1, nos réservations sont modélisées en XML."),
    ("3", "XSD", "xml/reservation.xsd", "Le XSD est le contrat des données : 12 erreurs détectées sur le fichier invalide."),
    ("4", "XPath", "XPathReservationService.java", "Une expression sélectionne directement les nœuds : 5 confirmées, total 37.88 TND."),
    ("5", "SOAP : contrat", "ParkingSoapService.java", "@WebService, @WebMethod, @WebParam définissent 3 opérations métier."),
    ("6", "SOAP : publication", "SoapServer.java", "Endpoint.publish publie le service et génère le WSDL."),
    ("7", "SOAP Fault", "ReservationFault.java", "Une erreur métier devient un SOAP Fault typé avec un code."),
    ("8", "JAXB", "ReservationRequest.java", "JAXB convertit Java en XML ; la classe devient un type du schéma."),
    ("9", "WSDL", "…/ws/parking?wsdl", "Le WSDL dit quoi (portType), comment (binding) et où (service)."),
    ("10", "Client proxy", "SoapReservationClient.java", "wsimport génère le proxy : appel local en apparence, enveloppe SOAP en réalité."),
    ("11", "REST CRUD", "ParkingResource.java", "L'URI désigne la ressource, la méthode HTTP dit l'action : 201, 200, 204."),
    ("12", "Erreurs REST", "ReservationResource.java", "DELETE = annulation logique ; erreurs 400/401/403/404/409 en JSON."),
    ("13", "Base de données", "Reservation.java", "5 tables, relations 1-N et 1-1 avec JPA."),
    ("14", "Double réservation", "ReservationService.java", "Verrou SELECT … FOR UPDATE : une place n'est jamais réservée deux fois."),
    ("15", "Démo", "application", "Recherche (REST) → prix (SOAP) → réservation (REST) → ticket QR (SOAP)."),
    ("16", "Gemini", "AssistantService.java", "Gemini comprend la phrase ; les données et les règles restent dans notre backend."),
]

CSS = """
@page { size: A4; margin: 13mm 12mm 14mm 12mm; }
* { box-sizing: border-box; }
body { font-family: 'Segoe UI', Arial, sans-serif; color: #14243A; font-size: 10.4pt; line-height: 1.42; margin: 0; }
h1 { font-size: 26pt; margin: 0 0 4px; color: #14243A; }
h2 { font-size: 15pt; margin: 0 0 6px; padding: 8px 12px; background: #14243A; color: #fff; border-radius: 8px;
     display: flex; align-items: center; gap: 10px; break-after: avoid; }
h2 .num { background: #3478F6; border-radius: 6px; padding: 0 8px; font-size: 12pt; }
h3 { font-size: 12pt; margin: 14px 0 6px; color: #14243A; }
.tag { margin-left: auto; font-size: 8pt; padding: 3px 8px; border-radius: 10px; letter-spacing: .5px; }
.tag.must { background: #22A06B; } .tag.opt { background: #6b7a90; }
section { break-before: page; }
.files { font-size: 9pt; color: #4a5a72; margin: 0 0 8px; }
.files code { margin: 2px 6px 2px 0; display: inline-block; white-space: normal; word-break: break-all; }
code { font-family: 'Cascadia Mono', Consolas, monospace; font-size: 8.8pt; background: #E8EDF4; padding: 1px 4px; border-radius: 4px; }
.code { background: #1E1E1E; border-radius: 9px; margin: 8px 0 10px; overflow: hidden; break-inside: avoid; border: 1px solid #0d1520; }
.code-head { background: #111a28; color: #b9c6d8; font-size: 8.4pt; padding: 6px 10px; font-family: 'Segoe UI', sans-serif; }
.dots i { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 4px; background: #ff5f56; }
.dots i:nth-child(2) { background: #ffbd2e; } .dots i:nth-child(3) { background: #27c93f; margin-right: 10px; }
.code-body { padding: 6px 0; font-family: 'Cascadia Mono', Consolas, monospace; font-size: 8.3pt; line-height: 1.45; }
.ln { display: flex; white-space: pre-wrap; word-break: break-all; padding: 0 10px 0 0; border-left: 4px solid transparent; }
.ln .no { color: #6e7681; min-width: 3.2em; text-align: right; padding-right: 12px; user-select: none; flex: none; }
.ln .src { flex: 1; color: #D4D4D4; }
.ln.hl { background: #264F78; border-left-color: #22C7B8; }
.ln.hl .no { color: #ffffff; font-weight: 700; }
.ln.gap .src { color: #6e7681; }
.keys, .say, .qa { border-radius: 8px; padding: 7px 12px; margin: 8px 0; break-inside: avoid; }
.keys { background: #F7F9FC; border: 1px solid #E8EDF4; }
.keys code { background: #22C7B8; color: #fff; }
.say { background: #EAF2FF; border-left: 5px solid #3478F6; }
.qa { background: #FFF6E5; border-left: 5px solid #F0AA3C; }
.box-title { font-weight: 700; font-size: 9.5pt; text-transform: uppercase; letter-spacing: .6px; margin-bottom: 3px; }
.say .box-title { color: #3478F6; } .qa .box-title { color: #b97400; } .keys .box-title { color: #22A06B; }
ul { margin: 2px 0 2px 18px; padding: 0; } li { margin: 2px 0; }
.q { margin: 4px 0; }
table { border-collapse: collapse; width: 100%; margin: 8px 0; font-size: 9.2pt; break-inside: avoid; }
th { background: #14243A; color: #fff; text-align: left; padding: 5px 7px; }
td { border-bottom: 1px solid #E8EDF4; padding: 4px 7px; vertical-align: top; }
tr:nth-child(even) td { background: #F7F9FC; }
img.arch { width: 100%; border-radius: 8px; border: 1px solid #E8EDF4; }
.cover { height: 260mm; display: flex; flex-direction: column; justify-content: center; }
.cover .logo { width: 64px; height: 64px; border-radius: 16px; background: linear-gradient(#3478F6, #22C7B8); color: #fff;
               font: 900 44px 'Segoe UI'; display: flex; align-items: center; justify-content: center; margin-bottom: 16px; }
.cover .sub { font-size: 14pt; color: #22A06B; margin-bottom: 26px; }
.legend span { display: inline-block; margin: 3px 8px 3px 0; padding: 2px 8px; border-radius: 4px; background: #1E1E1E;
               font-family: 'Cascadia Mono', Consolas, monospace; font-size: 8.6pt; }
.plan td:first-child { font-weight: 700; color: #3478F6; width: 22px; }
.plan td:nth-child(3) code { white-space: nowrap; }
.note { font-size: 9pt; color: #4a5a72; }
"""


def page_cover():
    legend = "".join(f'<span style="color:{c}">{t}</span>' for t, c in [
        ("mot-clé : public class return", COL["kw"]), ("@Annotation", COL["ann"]), ("\"chaîne\"", COL["str"]),
        ("// commentaire", COL["com"]), ("123", COL["num"]), ("<balise", COL["tag"]), ("attribut=", COL["attr"]),
        ("méthode()", COL["fn"]), ("Classe", COL["type"])])
    return f"""<div class="cover"><div class="logo">P</div>
<h1>ParkSmart AI — Guide de présentation au professeur</h1>
<div class="sub">Le code réel, coloré comme dans l'IDE, avec ce qu'il faut montrer et dire</div>
<p><b>Équipe :</b> Chedi Dammak · Amine Mefteh · Mohamed Amine Amri — LSI 3, Faculté des Sciences de Sfax, 2026–2027<br>
<b>Matière :</b> Architecture SOA et services web</p>
<h3>Comment lire ce guide</h3>
<ul>
<li>Chaque partie indique <b>le fichier à ouvrir</b>, le <b>code réel</b> (numéros de ligne du dépôt) et les <b>lignes clés surlignées</b> en bleu.</li>
<li>L'encadré bleu <b>« Ce que je dis »</b> donne les phrases à dire ; l'encadré orange <b>« Si le prof demande »</b> prépare les questions.</li>
<li>Badge vert <b>À PRÉSENTER</b> = à montrer ; badge gris <b>SI LE PROF DEMANDE</b> = à garder en réserve.</li>
<li>Seule l'indentation commune est retirée à l'affichage ; « ⋮ » sépare deux extraits du même fichier.</li>
</ul>
<h3>Couleurs du code</h3><div class="legend">{legend}</div>
<p class="note">Lignes surlignées = les lignes à pointer pendant l'explication.</p></div>"""


def page_plan():
    rows = "".join(f"<tr><td>{a}</td><td><b>{b}</b></td><td><code>{c}</code></td><td>{d}</td></tr>" for a, b, c, d in PLAN)
    return f"""<section><h2><span class="num">★</span>L'essentiel à présenter, dans l'ordre<span class="tag must">PLAN</span></h2>
<table class="plan"><thead><tr><th>#</th><th>Partie</th><th>Ouvrir</th><th>Phrase clé</th></tr></thead><tbody>{rows}</tbody></table>
<div class="say"><div class="box-title">Les 5 idées à faire passer</div><ul>
<li><b>Architecture orientée services</b> : le client ne connaît que des contrats ; une seule couche métier.</li>
<li><b>XML / XSD / XPath</b> : les acquis du TP1 réutilisés sur nos vraies données.</li>
<li><b>SOAP</b> : contrat WSDL, JAXB, proxy/squelette et SOAP Fault, comme au TP2.</li>
<li><b>REST</b> : URI + méthodes HTTP + codes de réponse, CRUD complet, comme au TP3.</li>
<li><b>Données fiables</b> : JPA, transactions et verrou contre la double réservation.</li></ul></div>
<div class="qa"><div class="box-title">Phrase d'ouverture</div>
« Nous nous concentrons sur le cœur du cours : XML, les services web SOAP et REST, et la communication avec la base de données. Nous allons vous montrer comment ils sont utilisés dans notre code. »</div>
</section>"""


def page_questions():
    rows = [[q, a] for q, a in QUESTIONS]
    demo = snippet(
        "# MySQL (XAMPP) démarré ; Java 17+ :\n"
        "set JAVA_HOME=%USERPROFILE%\\.jdks\\openjdk-24.0.1\n"
        "mvn -q -pl backend compile exec:java        # REST :8080 + SOAP :8081\n"
        "mvn -q -pl frontend compile javafx:run      # interface JavaFX\n"
        "# WSDL   : http://localhost:8081/ws/parking?wsdl\n"
        "# Santé  : http://localhost:8080/api/health\n"
        "mvn -q -pl frontend exec:java -Dexec.mainClass=com.parksmart.ui.SoapClientDemo -Dexec.args=\"5 82\"\n"
        "mvn -q -pl backend exec:java -Dexec.mainClass=com.parksmart.xml.XmlDemo",
        "bash", "Commandes pour la démonstration")
    return f"""<section><h2><span class="num">?</span>Questions probables — réponses courtes<span class="tag opt">RÉVISION</span></h2>
{table(["Question", "Réponse"], rows)}
<h3>Démonstration</h3>{demo}
<p class="note">Comptes : admin@parksmart.tn / Admin@2026 · conducteur@parksmart.tn / Driver@2026.
Les scripts run-backend.cmd et run-frontend.cmd échouent tels quels (option -am) : utiliser les commandes ci-dessus.</p></section>"""


def build():
    body = page_cover() + page_plan() + "".join(S) + page_questions()
    doc = f'<!doctype html><html lang="fr"><head><meta charset="utf-8"><title>ParkSmart AI — Guide oral</title>' \
          f'<style>{CSS}</style></head><body>{body}</body></html>'
    with open(OUT_HTML, "w", encoding="utf-8") as f:
        f.write(doc)
    print("HTML :", os.path.abspath(OUT_HTML))


if __name__ == "__main__":
    build()
    browser = sys.argv[1] if len(sys.argv) > 1 else None
    if browser:
        url = "file:///" + os.path.abspath(OUT_HTML).replace("\\", "/")
        subprocess.run([browser, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                        f"--print-to-pdf={OUT_PDF}", url], check=True, timeout=120)
        print("PDF  :", OUT_PDF)
