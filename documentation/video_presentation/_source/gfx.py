# -*- coding: utf-8 -*-
"""Boîte à outils graphique : palette, polices, panneaux de code réels, diagrammes."""
import os
from functools import lru_cache
from PIL import Image, ImageDraw, ImageFont, ImageFilter
from pygments import lex
from pygments.lexers import JavaLexer, XmlLexer, TextLexer
from pygments.token import Token

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
W, H = 1920, 1080

NAVY = (20, 36, 58)
BLUE = (52, 120, 246)
TURQ = (34, 199, 184)
OFF = (247, 249, 252)
GREY = (232, 237, 244)
GREEN = (34, 160, 107)
RED = (220, 76, 70)
AMBER = (240, 170, 60)
INK = (20, 36, 58)
MUTED = (96, 112, 136)
WHITE = (255, 255, 255)
CODE_BG = (16, 29, 47)

FONTS = "C:/Windows/Fonts/"


@lru_cache(maxsize=None)
def font(kind, size):
    files = {"reg": "segoeui.ttf", "semi": "seguisb.ttf", "bold": "segoeuib.ttf", "black": "seguibl.ttf",
             "light": "segoeuil.ttf", "mono": "CascadiaMono.ttf", "monob": "consolab.ttf", "sym": "seguisym.ttf"}
    return ImageFont.truetype(FONTS + files[kind], size)


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


def mix(c1, c2, t):
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3))


# ------------------------------------------------------------------ primitives (sur-échantillonnées)
def rounded(size, radius, fill, outline=None, width=0, shadow=False, ss=2):
    """Rectangle arrondi antialiasé (RGBA) ; ombre douce optionnelle (marge 30 px)."""
    w, h = size
    m = 30 if shadow else 0
    big = Image.new("RGBA", ((w + 2 * m) * ss, (h + 2 * m) * ss), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    if shadow:
        sh = Image.new("RGBA", big.size, (0, 0, 0, 0))
        ImageDraw.Draw(sh).rounded_rectangle([m * ss, (m + 8) * ss, (m + w) * ss, (m + h + 8) * ss],
                                             radius * ss, fill=(20, 36, 58, 46))
        big = sh.filter(ImageFilter.GaussianBlur(14 * ss))
        d = ImageDraw.Draw(big)
    d.rounded_rectangle([m * ss, m * ss, (m + w) * ss - 1, (m + h) * ss - 1], radius * ss,
                        fill=fill, outline=outline, width=width * ss)
    return big.resize((w + 2 * m, h + 2 * m), Image.LANCZOS)


def text_size(txt, f):
    b = f.getbbox(txt)
    return b[2] - b[0], b[3] - b[1]


def text_w(txt, f):
    return f.getlength(txt)


def wrap(txt, f, maxw):
    words, lines, cur = txt.split(), [], ""
    for w_ in words:
        t = (cur + " " + w_).strip()
        if text_w(t, f) <= maxw:
            cur = t
        else:
            if cur:
                lines.append(cur)
            cur = w_
    if cur:
        lines.append(cur)
    return lines


def card(w, h, title=None, body=None, accent=BLUE, fill=WHITE, title_size=30, body_size=24,
         radius=22, icon=None, body_color=MUTED, title_color=INK, shadow=True, outline=GREY):
    """Carte blanche avec barre d'accent, titre et texte (liste de lignes ou texte libre)."""
    im = rounded((w, h), radius, fill=rgba(fill), outline=rgba(outline), width=2, shadow=shadow)
    m = 30 if shadow else 0
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([m, m + 18, m + 7, m + h - 18], 4, fill=rgba(accent))
    x, y = m + 32, m + 22
    if icon:
        im.alpha_composite(icon, (x, y))
        x2 = x + icon.width + 18
    else:
        x2 = x
    if title:
        ft = font("semi", title_size)
        for ln in wrap(title, ft, w - (x2 - m) - 30):
            d.text((x2, y), ln, font=ft, fill=rgba(title_color))
            y += int(title_size * 1.25)
        y += 8
    if body:
        fb = font("reg", body_size)
        items = body if isinstance(body, list) else [body]
        for it in items:
            for ln in wrap(it, fb, w - (x - m) - 30):
                d.text((x, y), ln, font=fb, fill=rgba(body_color))
                y += int(body_size * 1.38)
            y += 4
    return im


def chip(txt, fill=BLUE, color=WHITE, size=24, kind="semi", padx=18, pady=8, outline=None, mono=False):
    f = font("monob" if mono else kind, size)
    tw = int(text_w(txt, f))
    h = int(size * 1.35) + 2 * pady
    im = rounded((tw + 2 * padx, h), h // 2, fill=rgba(fill), outline=rgba(outline) if outline else None,
                 width=2 if outline else 0)
    d = ImageDraw.Draw(im)
    asc = f.getbbox("Ag")
    ty = (h - (asc[3] - asc[1])) // 2 - asc[1]
    d.text((padx, ty), txt, font=f, fill=rgba(color))
    return im


def arrow_layer(points, color=BLUE, width=6, head=22, dashed=False, ss=3, size=(W, H)):
    """Flèche (polyligne) antialiasée sur un calque plein écran."""
    big = Image.new("RGBA", (size[0] // 1, size[1] // 1), (0, 0, 0, 0))
    x0 = min(p[0] for p in points) - 40
    y0 = min(p[1] for p in points) - 40
    x1 = max(p[0] for p in points) + 40
    y1 = max(p[1] for p in points) + 40
    sub = Image.new("RGBA", ((x1 - x0) * ss, (y1 - y0) * ss), (0, 0, 0, 0))
    d = ImageDraw.Draw(sub)
    pts = [((p[0] - x0) * ss, (p[1] - y0) * ss) for p in points]
    if dashed:
        for a, b in zip(pts, pts[1:]):
            L = ((b[0] - a[0]) ** 2 + (b[1] - a[1]) ** 2) ** 0.5
            n = int(L / (26 * ss))
            for i in range(0, n, 2):
                p = (a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n)
                q = (a[0] + (b[0] - a[0]) * (i + 1) / n, a[1] + (b[1] - a[1]) * (i + 1) / n)
                d.line([p, q], fill=rgba(color), width=width * ss)
    else:
        d.line(pts, fill=rgba(color), width=width * ss, joint="curve")
    if head:
        (ax, ay), (bx, by) = pts[-2], pts[-1]
        L = ((bx - ax) ** 2 + (by - ay) ** 2) ** 0.5 or 1
        ux, uy = (bx - ax) / L, (by - ay) / L
        hs = head * ss
        tip = (bx, by)
        left = (bx - ux * hs - uy * hs * 0.6, by - uy * hs + ux * hs * 0.6)
        right = (bx - ux * hs + uy * hs * 0.6, by - uy * hs - ux * hs * 0.6)
        d.polygon([tip, left, right], fill=rgba(color))
    sub = sub.resize((x1 - x0, y1 - y0), Image.LANCZOS)
    big.alpha_composite(sub, (x0, y0))
    return big


def dot_sprite(r, color, ring=None):
    ss = 4
    im = Image.new("RGBA", (2 * r * ss + 8, 2 * r * ss + 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([4, 4, 4 + 2 * r * ss, 4 + 2 * r * ss], fill=rgba(color),
              outline=rgba(ring) if ring else None, width=3 * ss if ring else 0)
    return im.resize((im.width // ss, im.height // ss), Image.LANCZOS)


def packet(label, color, mono=True):
    """Petit paquet animé (JSON / XML) : pastille arrondie avec un libellé."""
    return chip(label, fill=color, color=WHITE, size=20, mono=mono, padx=12, pady=4)


# ------------------------------------------------------------------ code réel
STYLE = {
    "kw": (127, 178, 255), "type": (127, 178, 255), "ann": (34, 199, 184), "str": (242, 196, 109),
    "com": (125, 140, 163), "num": (245, 158, 122), "tag": (127, 178, 255), "attr": (34, 199, 184),
    "fn": (236, 239, 244), "txt": (232, 237, 244), "punct": (176, 190, 210),
}


def tok_color(tt):
    if tt in Token.Comment or tt in Token.Comment.Multiline:
        return STYLE["com"]
    if tt in Token.Name.Decorator:
        return STYLE["ann"]
    if tt in Token.Keyword:
        return STYLE["kw"]
    if tt in Token.Literal.String:
        return STYLE["str"]
    if tt in Token.Literal.Number:
        return STYLE["num"]
    if tt in Token.Name.Tag:
        return STYLE["tag"]
    if tt in Token.Name.Attribute:
        return STYLE["attr"]
    if tt in Token.Name.Function:
        return (255, 255, 255)
    if tt in Token.Punctuation or tt in Token.Operator:
        return STYLE["punct"]
    return STYLE["txt"]


def read_lines(rel):
    with open(os.path.join(ROOT, rel), encoding="utf-8") as f:
        return f.read().expandtabs(4)


def tokenized_lines(rel, plain_text=None):
    txt = plain_text if plain_text is not None else read_lines(rel)
    ext = os.path.splitext(rel)[1].lower()
    lexer = JavaLexer() if ext == ".java" else XmlLexer() if ext in (".xml", ".xsd", ".wsdl") else TextLexer()
    lines, cur = [], []
    for tt, val in lex(txt, lexer):
        parts = val.split("\n")
        for i, p in enumerate(parts):
            if p:
                cur.append((tt, p))
            if i < len(parts) - 1:
                lines.append(cur)
                cur = []
    if cur:
        lines.append(cur)
    return lines  # index 0 = ligne 1


HL_BG = mix(CODE_BG, BLUE, 0.30)


def code_panel(rel, ranges, size=26, max_cols=96, header=None, plain_text=None, dedent=True, hl=(),
               hl_color=None):
    """Panneau de code (RGBA) à partir du VRAI fichier, avec numéros de ligne réels.
    Retourne (image, boxes) avec boxes[n] = (y0, y1) de la ligne n dans l'image."""
    toks = tokenized_lines(rel, plain_text)
    f = font("mono", size)
    cw = f.getlength("M")
    lh = int(size * 1.48)
    sel = []
    for a, b in ranges:
        if sel:
            sel.append(None)
        sel.extend(range(a, b + 1))
    # indentation commune retirée pour gagner de la place (aucune modification du contenu)
    ind = 0
    if dedent:
        raws = ["".join(v for _, v in toks[n - 1]) for n in sel if n and n - 1 < len(toks)]
        nonempty = [r for r in raws if r.strip()]
        ind = min((len(r) - len(r.lstrip(" ")) for r in nonempty), default=0)
    gut = int(cw * (len(str(max(n for n in sel if n))) + 2))
    ncols = 0
    for n in sel:
        if n:
            ncols = max(ncols, len("".join(v for _, v in toks[n - 1])) - ind)
    ncols = min(ncols, max_cols)
    pad = 26
    head_h = 58
    w = int(gut + ncols * cw + 2 * pad + 10)
    w = max(w, 560)
    h = head_h + pad + lh * len(sel) + pad - 6
    im = rounded((w, h), 18, fill=rgba(CODE_BG), outline=(255, 255, 255, 28), width=1)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([0, 0, w - 1, head_h], 18, fill=(11, 21, 35, 255))
    d.rectangle([0, head_h - 18, w - 1, head_h], fill=(11, 21, 35, 255))
    for i, c in enumerate([(255, 95, 86), (255, 189, 46), (39, 201, 63)]):
        d.ellipse([22 + i * 24, 22, 36 + i * 24, 36], fill=rgba(c))
    hf = font("semi", 21)
    d.text((110, 16), header or rel.replace("\\", "/"), font=hf, fill=(200, 212, 230, 255))
    boxes = {}
    y = head_h + pad - 4
    for n in sel:
        if n is None:
            d.text((pad + gut, y), "⋮", font=font("sym", size), fill=rgba(STYLE["com"]))
            y += lh
            continue
        boxes[n] = (y - 4, y + lh - 4)
        if n in hl:
            d.rectangle([4, y - 4, w - 5, y + lh - 5], fill=rgba(hl_color or HL_BG))
            d.rectangle([4, y - 4, 9, y + lh - 5], fill=rgba(TURQ))
        d.text((pad, y), str(n).rjust(len(str(max(x for x in sel if x)))), font=f, fill=(92, 110, 138, 255))
        x = pad + gut
        col = 0
        skip = ind
        for tt, val in toks[n - 1]:
            if skip:
                k = min(skip, len(val) - len(val.lstrip(" ")))
                val = val[k:]
                skip -= k
                if not val:
                    continue
                skip = 0
            if col + len(val) > ncols:
                val = val[:max(0, ncols - col - 1)] + "…"
            d.text((x, y), val, font=f, fill=rgba(tok_color(tt)))
            x += f.getlength(val)
            col += len(val)
            if col >= ncols:
                break
        y += lh
    return im, boxes


def annotated_capture(spec, out_path):
    """Capture livrable : titre + code réel surligné + pastilles numérotées + légende."""
    panel, boxes = code_panel(spec["file"], spec["ranges"], size=24, max_cols=spec.get("cols", 100),
                              hl=set(sum(([n] if isinstance(n, int) else list(range(n[0], n[1] + 1))
                                          for n, _ in spec["notes"]), [])),
                              plain_text=spec.get("plain"))
    notes = spec["notes"]
    fb = font("reg", 23)
    pw = max(panel.width + 130, 1200)
    note_lines = []
    for i, (_, txt) in enumerate(notes):
        note_lines.append(wrap(txt, fb, pw - 160))
    nh = sum(len(l) * 33 + 14 for l in note_lines) + 40
    hh = 120
    im = Image.new("RGBA", (pw, hh + panel.height + nh + 40), rgba(OFF))
    d = ImageDraw.Draw(im)
    d.text((40, 26), spec["title"], font=font("bold", 36), fill=rgba(INK))
    d.text((40, 76), spec["subtitle"], font=font("reg", 22), fill=rgba(MUTED))
    px = 40
    im.alpha_composite(panel, (px, hh))
    for i, (n, _) in enumerate(notes):
        first = n if isinstance(n, int) else n[0]
        y0, y1 = boxes[first]
        cx, cy = px + panel.width + 32, hh + (y0 + y1) // 2
        b = dot_sprite(16, AMBER)
        im.alpha_composite(b, (cx - b.width // 2, cy - b.height // 2))
        nf = font("bold", 20)
        d.text((cx - text_w(str(i + 1), nf) / 2, cy - 14), str(i + 1), font=nf, fill=rgba(NAVY))
    y = hh + panel.height + 30
    for i, lines in enumerate(note_lines):
        b = dot_sprite(16, AMBER)
        im.alpha_composite(b, (40, y))
        nf = font("bold", 20)
        d.text((40 + b.width / 2 - text_w(str(i + 1), nf) / 2, y + 3), str(i + 1), font=nf, fill=rgba(NAVY))
        for ln in lines:
            d.text((90, y), ln, font=fb, fill=rgba(INK))
            y += 33
        y += 14
    im.convert("RGB").save(out_path, optimize=True)
    return im
