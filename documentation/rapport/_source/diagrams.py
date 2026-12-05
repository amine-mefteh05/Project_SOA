# -*- coding: utf-8 -*-
"""Rend les diagrammes Mermaid en PNG (Chrome headless) : ../figures/<nom>.png"""
import os, subprocess, sys
from PIL import Image, ImageChops

HERE = os.path.dirname(os.path.abspath(__file__))
FIG = os.path.join(HERE, "..", "figures")
CHROME = sys.argv[1]

D = {
"sequence_reservation": ("1150", """sequenceDiagram
autonumber
participant UI as JavaFX
participant WS as Service SOAP<br/>(via proxy)
participant R as REST<br/>ReservationResource
participant RS as ReservationService
participant DB as MySQL
UI->>R: GET /parkings/{id}/spots
R-->>UI: places + disponibilité
UI->>WS: calculatePrice
WS-->>UI: priceQuote (XML)
UI->>WS: validateReservation
WS->>RS: validate (sans enregistrer)
WS-->>UI: validationResult
UI->>R: POST /reservations (JSON)
R->>RS: create(principal, request)
RS->>DB: SELECT place FOR UPDATE
RS->>DB: chevauchements ?
alt place déjà prise
RS-->>R: ConflictException
    R-->>UI: 409 RESERVATION_CONFLICT
else place libre
RS->>DB: INSERT reservation + ticket, COMMIT
R-->>UI: 201 Created + Location
end
UI->>WS: generateTicket
WS-->>UI: ticket + QR Code
"""),
"partage_metier": ("1300", """flowchart LR
UI["JavaFX<br/>écrans + clients"]
subgraph WS["Services web"]
RQ["REST · TariffResource.quote<br/>GET /api/tariffs/quote"]
RC["REST · ReservationResource.create<br/>POST /api/reservations"]
SQ["SOAP · calculatePrice"]
SV["SOAP · validateReservation"]
end
subgraph MET["Couche métier (instances uniques créées par ApplicationContext)"]
PS["ParkingService.quote"]
RS["ReservationService<br/>create / validate"]
PR["PricingService.calculate<br/>règle de prix unique"]
end
DAO["Repositories<br/>JPA / Hibernate"]
DB[("MySQL")]
UI -->|JSON| RQ
UI -->|JSON| RC
UI -->|XML| SQ
UI -->|XML| SV
RQ --> PS
SQ --> PS
RC --> RS
SV --> RS
PS --> PR
RS --> PR
PS --> DAO
RS --> DAO
DAO --> DB
style PR fill:#e7f6ef,stroke:#22A06B,stroke-width:2px
"""),
"cas_utilisation": ("1300", """flowchart LR
D(("Conducteur"))
A(("Administrateur"))
G(["Gemini<br/>(système externe)"])
subgraph ParkSmart AI
UC1([Se connecter / s'inscrire])
UC2([Rechercher un parking disponible])
UC3([Consulter places et tarifs])
UC4([Calculer le prix — SOAP])
UC5([Réserver une place])
UC6([Obtenir le ticket QR Code — SOAP])
UC7([Consulter l'historique / annuler])
UC9([Interroger l'assistant])
UC10([Gérer parkings, places, tarifs, utilisateurs])
UC12([Gérer les réservations])
UC15([Consulter les statistiques])
UC16([Valider / interroger / exporter le XML])
end
D --- UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7 & UC9
A --- UC1 & UC10 & UC12 & UC15 & UC16
UC5 -.->|include| UC4
UC5 -.->|include| UC6
UC9 -.- G
"""),
}

TPL = """<!doctype html><html><head><meta charset="utf-8"><style>body{{margin:0;background:#fff;font-family:'Segoe UI',Arial}}
#d{{width:{w}px;padding:20px}}</style></head><body><div id="d"><pre class="mermaid">{src}</pre></div>
<script src="https://cdn.jsdelivr.net/npm/mermaid@10.9.1/dist/mermaid.min.js"></script>
<script>mermaid.initialize({{startOnLoad:true, theme:'neutral', fontFamily:'Segoe UI', sequence:{{useMaxWidth:false}}, flowchart:{{useMaxWidth:false}}}});</script>
</body></html>"""

os.makedirs(FIG, exist_ok=True)
for name, (w, src) in D.items():
    page = os.path.join(HERE, f"_dia_{name}.html")
    open(page, "w", encoding="utf-8").write(TPL.format(w=w, src=src))
    png = os.path.join(FIG, name + ".png")
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--window-size={int(w) + 60},2400",
                    "--virtual-time-budget=15000", "--force-device-scale-factor=2", f"--screenshot={png}",
                    "file:///" + page.replace("\\", "/")], check=True, timeout=120, capture_output=True)
    im = Image.open(png).convert("RGB")
    bg = Image.new("RGB", im.size, (255, 255, 255))
    box = ImageChops.difference(im, bg).getbbox()
    if box:
        im = im.crop((max(0, box[0] - 20), max(0, box[1] - 20), min(im.width, box[2] + 20), min(im.height, box[3] + 20)))
    im.save(png)
    os.remove(page)
    print(name, im.size)
