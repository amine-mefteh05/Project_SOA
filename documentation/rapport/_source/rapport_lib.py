# -*- coding: utf-8 -*-
"""
Compte rendu ParkSmart AI : une source HTML compatible Word et Chrome.
  python build_rapport.py                  -> rapport.html + ../Annexes_Code.md
  python build_rapport.py <chrome.exe>     -> + ../Compte_Rendu_ParkSmart_AI.pdf
Le .docx est produit ensuite par Word (to_docx.ps1) à partir du même HTML.
Tout le code affiché est lu dans les fichiers du dépôt (numéros de ligne réels).
"""
import html, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "documentation", "oral", "_source"))
from build_oral import tokenized, color  # même coloration que le guide oral

OUT_HTML = os.path.join(HERE, "rapport.html")
OUT_PDF = os.path.join(HERE, "..", "Compte_Rendu_ParkSmart_AI.pdf")
OUT_ANNEX = os.path.join(HERE, "..", "Annexes_Code.md")
B = "backend/src/main/java/com/parksmart/"
F = "frontend/src/main/java/com/parksmart/ui/"
MAXC = 96
ANNEX = []
FIG = [0]

# ----------------------------------------------------------------------------- blocs
def code(path, ranges, hl=(), note=None):
    toks = tokenized(path)
    hl = set(hl)
    nums = [n for a, b in ranges for n in range(a, b + 1)]
    for n in hl:
        assert n in nums, (path, n)
    raws = ["".join(v for _, v in toks[n - 1]) for n in nums]
    ind = min((len(r) - len(r.lstrip(" ")) for r in raws if r.strip()), default=0)
    w = len(str(max(nums)))
    out = [f'<p class="ch">{html.escape(path)}</p>']
    plain = []
    for k, (a, b) in enumerate(ranges):
        if k:
            out.append('<p class="cl"><span style="color:#6e7681">' + "&nbsp;" * (w + 2) + "⋮</span></p>")
            plain.append("    ⋮")
        for n in range(a, b + 1):
            spans, skip, col = [], ind, 0
            line_plain = ""
            for tt, val in toks[n - 1]:
                if skip:
                    s = min(skip, len(val) - len(val.lstrip(" ")))
                    val, skip = val[s:], skip - s
                    if not val:
                        continue
                    skip = 0
                if col + len(val) > MAXC:
                    val = val[:max(0, MAXC - col - 1)] + "…"
                c, it = color(tt)
                t = html.escape(val).replace(" ", "&nbsp;")
                spans.append(f'<span style="color:{c}' + (';font-style:italic' if it else '') + f'">{t}</span>')
                line_plain += val
                col += len(val)
                if col >= MAXC:
                    break
            bg = ' style="background:#264F78"' if n in hl else ""
            no = f'<span style="color:{"#ffffff" if n in hl else "#6e7681"}">{str(n).rjust(w).replace(" ", "&nbsp;")}&nbsp;&nbsp;</span>'
            out.append(f'<p class="cl"{bg}>{no}{"".join(spans) or "&nbsp;"}</p>')
            plain.append(f"{str(n).rjust(w)}  {line_plain}")
    ANNEX.append((path, ranges, "\n".join(plain), note))
    return '<table class="code" width="100%" cellspacing="0" cellpadding="0"><tr><td>' + "".join(out) + "</td></tr></table>"


def console(title, lines):
    rows = "".join(f'<p class="cl"><span style="color:{c}">{html.escape(t).replace("  ", "&nbsp; ")}</span></p>' for t, c in lines)
    return f'<table class="code" width="100%" cellspacing="0" cellpadding="0"><tr><td><p class="ch">{title}</p>{rows}</td></tr></table>'


def h1(t):
    return f'<h1>{t}</h1>'


def h2(t):
    return f'<h2>{t}</h2>'


def h3(t):
    return f'<h3>{t}</h3>'


def p(*ts):
    return "".join(f"<p>{t}</p>" for t in ts)


def ul(*items):
    return "<ul>" + "".join(f"<li>{i}</li>" for i in items) + "</ul>"


def ol(*items):
    return "<ol>" + "".join(f"<li>{i}</li>" for i in items) + "</ol>"


def table(head, rows, widths=None):
    cw = "" if not widths else "".join(f'<col width="{w}%">' for w in widths)
    h = "".join(f"<th>{c}</th>" for c in head)
    r = "".join("<tr>" + "".join(f"<td>{c}</td>" for c in row) + "</tr>" for row in rows)
    return f'<table class="t" width="100%" cellspacing="0">{cw}<thead><tr>{h}</tr></thead><tbody>{r}</tbody></table>'


def fiche(name, quoi, pourquoi, ou, comment, relation, resultat, cours):
    rows = [("Qu'est-ce que c'est ?", quoi), ("Pourquoi ?", pourquoi), ("Où ?", ou), ("Comment ?", comment),
            ("Relié à", relation), ("Résultat", resultat), ("Cours / TP", cours)]
    r = "".join(f'<tr><td class="fk">{k}</td><td>{v}</td></tr>' for k, v in rows)
    return f'<table class="fiche" width="100%" cellspacing="0"><tr><td class="fh" colspan="2">Fiche — {name}</td></tr>{r}</table>'


def fig(src, title, legend, width=640):
    FIG[0] += 1
    return f'<p class="img"><img src="{src}" width="{width}"></p>' \
           f'<p class="cap"><b>Figure {FIG[0]} — {title}.</b> {legend}</p>'


def figs2(a, b, w=310):
    """Deux captures côte à côte (a, b = (src, titre, légende))."""
    cells = []
    for src, title, legend in (a, b):
        FIG[0] += 1
        cells.append(f'<td width="50%" valign="top"><p class="img"><img src="{src}" width="{w}"></p>'
                     f'<p class="cap"><b>Figure {FIG[0]} — {title}.</b> {legend}</p></td>')
    return f'<table class="pair" width="100%" cellspacing="0"><tr>{"".join(cells)}</tr></table>'


def br():
    return '<div style="page-break-before:always;break-before:page"></div>'


C = lambda t: f"<code>{t}</code>"
SHOT = "../../screenshots/"

CSS = """
@page { size: A4; margin: 18mm 17mm 18mm 17mm; }
body { font-family: Calibri, 'Segoe UI', Arial, sans-serif; font-size: 11pt; color: #14243A; line-height: 1.35; }
h1 { font-family: 'Segoe UI', Calibri, sans-serif; font-size: 18pt; color: #14243A; border-bottom: 2px solid #3478F6;
     padding-bottom: 3px; margin: 0 0 10px; page-break-after: avoid; }
h2 { font-family: 'Segoe UI', Calibri, sans-serif; font-size: 13pt; color: #3478F6; margin: 14px 0 6px; page-break-after: avoid; }
h3 { font-size: 11.5pt; margin: 10px 0 4px; }
p { margin: 0 0 7px; }
ul, ol { margin: 0 0 8px 0; padding-left: 22px; } li { margin: 0 0 3px; }
code { font-family: Consolas, 'Cascadia Mono', monospace; font-size: 9.5pt; color: #8a3b12; }
table.code { border-collapse: collapse; margin: 6px 0 10px; page-break-inside: avoid; }
table.code td { background: #1E1E1E; padding: 5px 8px 6px 8px; border: 1px solid #0d1520; }
p.ch { font-family: 'Segoe UI', Calibri, sans-serif; font-size: 8.5pt; color: #9fb1c8; margin: 0 0 4px; }
p.cl { font-family: Consolas, 'Cascadia Mono', monospace; font-size: 8.4pt; line-height: 1.3; margin: 0; color: #D4D4D4; white-space: nowrap; }
table.t { border-collapse: collapse; margin: 6px 0 10px; font-size: 9.6pt; page-break-inside: avoid; }
table.t th { background: #14243A; color: #ffffff; text-align: left; padding: 4px 6px; border: 1px solid #14243A; }
table.t td { padding: 3px 6px; border: 1px solid #E8EDF4; vertical-align: top; }
table.t code { font-size: 8.6pt; }
table.fiche { border-collapse: collapse; margin: 6px 0 8px; font-size: 9.8pt; page-break-inside: avoid; }
table.fiche td { border: 1px solid #cfe0fb; padding: 3px 7px; vertical-align: top; }
td.fh { background: #3478F6; color: #ffffff; font-weight: bold; }
td.fk { background: #EAF2FF; font-weight: bold; width: 22%; color: #14243A; }
table.pair { border-collapse: collapse; } table.pair td { padding: 0 6px; }
p.img { text-align: center; margin: 6px 0 2px; }
p.cap { font-size: 9pt; color: #4a5a72; text-align: center; margin: 0 0 10px; }
.cover { text-align: center; padding-top: 70px; }
p.c1 { font-size: 11pt; color: #4a5a72; margin: 0 0 4px; }
p.ct { font-family: 'Segoe UI', Calibri, sans-serif; font-size: 38pt; font-weight: bold; color: #14243A; margin: 120px 0 4px; }
p.cs { font-size: 17pt; color: #22A06B; margin: 0 0 10px; }
p.cd { font-size: 13pt; color: #3478F6; margin: 0 0 20px; }
"""


def write_annex():
    L = ["# ParkSmart AI — Annexes : extraits de code", "",
         "Extraits RÉELS utilisés dans le compte rendu (numéros de ligne du dépôt). « ⋮ » sépare deux passages d'un même fichier.", ""]
    seen = set()
    for path, ranges, text, note in ANNEX:
        key = (path, tuple(ranges))
        if key in seen:
            continue
        seen.add(key)
        lang = "java" if path.endswith(".java") else "xml"
        rng = ", ".join(f"{a}–{b}" if a != b else str(a) for a, b in ranges)
        L += [f"## `{path}` (lignes {rng})", ""]
        if note:
            L += [note, ""]
        L += [f"```{lang}", text, "```", ""]
    open(OUT_ANNEX, "w", encoding="utf-8").write("\n".join(L))


def build():
    body = "".join(D)
    doc = ('<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><title>Compte rendu ParkSmart AI</title>'
           f'<style>{CSS}</style></head><body>{body}</body></html>')
    open(OUT_HTML, "w", encoding="utf-8").write(doc)
    write_annex()
    print("HTML + annexes :", OUT_HTML, "| figures :", FIG[0])


