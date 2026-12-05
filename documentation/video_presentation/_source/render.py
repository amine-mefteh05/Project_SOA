# -*- coding: utf-8 -*-
"""
Rendu de la vidéo ParkSmart AI (1920x1080, 30 i/s).
  python render.py <work> plan            -> timeline.json + voix.wav + fichiers .srt
  python render.py <work> scene <id>      -> <work>/scenes/<id>.mp4 (vidéo seule)
  python render.py <work> still <id> <t>  -> image de contrôle
  python render.py <work> final <out.mp4> -> concaténation + voix
  python render.py <work> arch <out.png>  -> schéma d'architecture
"""
import json, math, os, subprocess, sys, wave
import numpy as np
import imageio_ffmpeg
from PIL import Image, ImageDraw
from gfx import *
from narration import SCENES, TEAM, PARTS

FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()
FPS = 30
WORK = sys.argv[1]
SHOTS = os.path.join(ROOT, "documentation", "screenshots")
B = "backend/src/main/java/com/parksmart/"
FR = "frontend/src/main/java/com/parksmart/ui/"

LEAD = {"titre": 1.1, "default": 0.45}
GAP = {"demo": 0.7, "default": 0.27}
TAIL = {"demo": 1.2, "fin": 1.6, "default": 0.5}


def cfg(d, k):
    return d.get(k, d["default"])


# ======================================================================= timeline
def build_plan():
    timings = json.load(open(os.path.join(WORK, "timings.json"), encoding="utf-8"))
    plan, frame = [], 0
    for sc in SCENES:
        t = cfg(LEAD, sc["id"])
        cues = []
        for i, d in enumerate(timings[sc["id"]]):
            cues.append([round(t, 3), round(t + d, 3)])
            t += d + cfg(GAP, sc["id"])
        dur = t - cfg(GAP, sc["id"]) + cfg(TAIL, sc["id"])
        nfr = int(round(dur * FPS))
        plan.append({"id": sc["id"], "start_frame": frame, "frames": nfr, "cues": cues})
        frame += nfr
    json.dump(plan, open(os.path.join(WORK, "timeline.json"), "w"), indent=1)
    # piste voix
    total = frame / FPS
    sr = 48000
    buf = np.zeros(int(total * sr) + sr, dtype=np.float32)
    for p in plan:
        base = p["start_frame"] / FPS
        for i, (a, b) in enumerate(p["cues"]):
            with wave.open(os.path.join(WORK, "audio", f"{p['id']}_{i:02d}.wav")) as w:
                x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768
            s0 = int((base + a) * sr)
            buf[s0:s0 + len(x)] += x
    buf = buf[:int(total * sr)]
    pk = np.abs(buf).max() or 1
    buf = buf / pk * 0.89
    with wave.open(os.path.join(WORK, "voix.wav"), "w") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr)
        w.writeframes((buf * 32767).astype(np.int16).tobytes())
    # sous-titres SRT
    def ts(x):
        ms = int(round(x * 1000))
        return f"{ms // 3600000:02d}:{ms // 60000 % 60:02d}:{ms // 1000 % 60:02d},{ms % 1000:03d}"
    n, srt = 1, []
    for p, sc in zip(plan, SCENES):
        base = p["start_frame"] / FPS
        for (a, b), (sub, _) in zip(p["cues"], sc["sentences"]):
            srt.append(f"{n}\n{ts(base + a)} --> {ts(base + b + 0.15)}\n{sub}\n")
            n += 1
    open(os.path.join(WORK, "sous_titres.srt"), "w", encoding="utf-8").write("\n".join(srt))
    print("durée totale :", round(total, 2), "s")
    return plan


# ======================================================================= animation helpers
def ease(x):
    x = max(0.0, min(1.0, x))
    return 1 - (1 - x) ** 3


def fade(t, t0, d=0.45):
    return ease((t - t0) / d)


def alpha_img(im, a):
    if a >= 0.999:
        return im
    lut = [int(v * a) for v in range(256)]
    out = im.copy()
    out.putalpha(im.getchannel("A").point(lut))
    return out


def put(cv, im, x, y, a=1.0, scale=1.0):
    if a <= 0.004 or im is None:
        return
    if abs(scale - 1) > 0.002:
        im = im.resize((max(1, int(im.width * scale)), max(1, int(im.height * scale))), Image.BILINEAR)
    im = alpha_img(im, a)
    x, y = int(round(x)), int(round(y))
    if x < 0 or y < 0 or x + im.width > W or y + im.height > H:
        cx0, cy0 = max(0, -x), max(0, -y)
        cx1, cy1 = min(im.width, W - x), min(im.height, H - y)
        if cx1 <= cx0 or cy1 <= cy0:
            return
        im = im.crop((cx0, cy0, cx1, cy1))
        x, y = x + cx0, y + cy0
    cv.alpha_composite(im, (x, y))


def appear(cv, im, x, y, t, t0, slide=26, d=0.5, until=None, a_max=1.0):
    a = fade(t, t0, d)
    if until is not None:
        a *= 1 - fade(t, until, 0.35)
    put(cv, im, x, y + (1 - a) * slide, a * a_max)
    return a


def fit(im, maxw, maxh, up=False):
    s = min(maxw / im.width, maxh / im.height)
    if not up:
        s = min(s, 1.0)
    return im.resize((int(im.width * s), int(im.height * s)), Image.LANCZOS), s


def text_img(txt, f, color, maxw=None, align="left", lh=1.3):
    lines = wrap(txt, f, maxw) if maxw else [txt]
    asc = f.getbbox("Àg")
    hline = int(f.size * lh)
    w = int(max(text_w(l, f) for l in lines)) + 4
    im = Image.new("RGBA", (w, hline * len(lines) + 6), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for i, l in enumerate(lines):
        x = (w - text_w(l, f)) / 2 if align == "center" else 0
        d.text((x, i * hline - asc[1] + 4), l, font=f, fill=rgba(color) if len(color) == 3 else color)
    return im


class Code:
    """Panneau de code réel avec surlignage animé (version simple + version surlignée)."""

    def __init__(self, rel, ranges, hl, maxw, maxh, size=26, cols=96, header=None):
        hl = set(hl)
        p0, boxes = code_panel(rel, ranges, size=size, max_cols=cols, header=header)
        p1, _ = code_panel(rel, ranges, size=size, max_cols=cols, header=header, hl=hl)
        self.plain, self.s = fit(p0, maxw, maxh)
        self.hl = p1.resize(self.plain.size, Image.LANCZOS)
        self.boxes = {n: (int(a * self.s), int(b * self.s)) for n, (a, b) in boxes.items()}
        self.w, self.h = self.plain.size

    def draw(self, cv, x, y, t, t0, groups=(), until=None, a_max=1.0):
        """groups = [(t_debut, [lignes]), ...] : surlignage progressif."""
        a = fade(t, t0, 0.5)
        if until is not None:
            a *= 1 - fade(t, until, 0.35)
        a *= a_max
        if a <= 0.004:
            return
        dy = (1 - fade(t, t0, 0.5)) * 24
        put(cv, self.plain, x, y + dy, a)
        for tg, lines in groups:
            ga = fade(t, tg, 0.35) * a
            if ga <= 0.01:
                continue
            for n in lines:
                y0, y1 = self.boxes[n]
                band = self.hl.crop((0, y0, self.w, y1))
                put(cv, band, x, y + dy + y0, ga)


# ======================================================================= éléments communs
BG = Image.new("RGBA", (W, H), rgba(OFF))
_d = ImageDraw.Draw(BG)
for gx in range(0, W, 48):
    for gy in range(0, H, 48):
        _d.point((gx, gy), fill=(214, 222, 234, 255))
BG_DARK = Image.new("RGBA", (W, H))
_dd = ImageDraw.Draw(BG_DARK)
for y in range(H):
    _dd.line([(0, y), (W, y)], fill=rgba(mix((26, 46, 74), (12, 22, 37), y / H)))
for gx in range(0, W, 48):
    for gy in range(0, H, 48):
        _dd.point((gx, gy), fill=(52, 76, 108, 255))

SCENE_BY_ID = {s["id"]: s for s in SCENES}
PART_INDEX = {p[0]: i for i, p in enumerate(PARTS)}
_cache = {}


def cached(key, fn):
    if key not in _cache:
        _cache[key] = fn()
    return _cache[key]


def header_img(sc):
    def mk():
        im = Image.new("RGBA", (W, 160), (0, 0, 0, 0))
        pi = PART_INDEX[sc["part"]]
        c = chip(f"{pi + 1:02d}  ·  {PARTS[pi][1].upper()}", fill=BLUE, size=20, padx=16, pady=6)
        im.alpha_composite(c, (80, 34))
        d = ImageDraw.Draw(im)
        d.text((80, 80), sc["title"], font=font("bold", 50), fill=rgba(INK))
        return im
    return cached(("hdr", sc["id"]), mk)


def subtitle_img(sid, i, dark=False):
    def mk():
        sub = SCENE_BY_ID[sid]["sentences"][i][0]
        f = font("semi", 33)
        lines = wrap(sub, f, 1560)
        lh = 46
        w = int(max(text_w(l, f) for l in lines)) + 64
        h = lh * len(lines) + 28
        im = rounded((w, h), 18, fill=(12, 22, 37, 228))
        d = ImageDraw.Draw(im)
        for k, l in enumerate(lines):
            d.text(((w - text_w(l, f)) / 2, 12 + k * lh), l, font=f, fill=(255, 255, 255, 255))
        return im
    return cached(("sub", sid, i), mk)


def draw_progress(cv, plan, gframe, dark=False):
    total = sum(p["frames"] for p in plan)
    part_frames = {}
    for p in plan:
        pk = SCENE_BY_ID[p["id"]]["part"]
        part_frames[pk] = part_frames.get(pk, 0) + p["frames"]
    d = ImageDraw.Draw(cv)
    x0, x1, y = 80, W - 80, 1054
    x = x0
    cur = None
    acc = 0
    for p in plan:
        if acc <= gframe < acc + p["frames"]:
            cur = SCENE_BY_ID[p["id"]]["part"]
        acc += p["frames"]
    acc = 0
    for pk, label in PARTS:
        w_ = (x1 - x0 - 8 * (len(PARTS) - 1)) * part_frames[pk] / total
        base = (60, 84, 116) if dark else GREY
        d.rounded_rectangle([x, y, x + w_, y + 6], 3, fill=rgba(base))
        done = min(1, max(0, (gframe - acc) / part_frames[pk]))
        if done > 0:
            d.rounded_rectangle([x, y, x + max(6, w_ * done), y + 6], 3, fill=rgba(TURQ if pk != cur else BLUE))
        lf = font("semi" if pk == cur else "reg", 17)
        col = (WHITE if dark else INK) if pk == cur else ((150, 170, 196) if dark else (150, 162, 180))
        d.text((x, y - 28), label, font=lf, fill=rgba(col))
        acc += part_frames[pk]
        x += w_ + 8


# ======================================================================= icônes simples
def icon(kind, size=64, color=BLUE):
    ss = 4
    S = size * ss
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c = rgba(color)
    lw = int(S * 0.07)
    if kind == "pin":
        d.ellipse([S * .22, S * .06, S * .78, S * .62], outline=c, width=lw)
        d.polygon([(S * .27, S * .48), (S * .73, S * .48), (S * .5, S * .95)], fill=c)
        d.ellipse([S * .38, S * .22, S * .62, S * .46], fill=c)
    elif kind == "parking":
        d.rounded_rectangle([S * .08, S * .08, S * .92, S * .92], S * .18, outline=c, width=lw)
        d.text((S * .3, S * .1), "P", font=font("black", int(S * .66)), fill=c)
    elif kind == "list":
        for k in range(3):
            y = S * (.22 + k * .26)
            d.ellipse([S * .08, y - S * .06, S * .2, y + S * .06], fill=c)
            d.rounded_rectangle([S * .3, y - S * .04, S * .92, y + S * .04], S * .04, fill=c)
    elif kind == "link":
        d.ellipse([S * .04, S * .34, S * .34, S * .64], outline=c, width=lw)
        d.ellipse([S * .66, S * .34, S * .96, S * .64], outline=c, width=lw)
        d.line([S * .34, S * .49, S * .66, S * .49], fill=c, width=lw)
        d.ellipse([S * .35, S * .04, S * .65, S * .3], outline=c, width=lw)
        d.line([S * .5, S * .3, S * .3, S * .4], fill=c, width=lw)
        d.line([S * .5, S * .3, S * .7, S * .4], fill=c, width=lw)
    elif kind == "lock":
        d.rounded_rectangle([S * .18, S * .44, S * .82, S * .92], S * .08, fill=c)
        d.arc([S * .3, S * .1, S * .7, S * .62], 180, 360, fill=c, width=lw)
        d.line([S * .3, S * .36, S * .3, S * .46], fill=c, width=lw)
        d.line([S * .7, S * .36, S * .7, S * .46], fill=c, width=lw)
    elif kind == "db":
        d.ellipse([S * .12, S * .06, S * .88, S * .3], outline=c, width=lw)
        d.line([S * .12, S * .18, S * .12, S * .82], fill=c, width=lw)
        d.line([S * .88, S * .18, S * .88, S * .82], fill=c, width=lw)
        d.arc([S * .12, S * .7, S * .88, S * .94], 0, 180, fill=c, width=lw)
        d.arc([S * .12, S * .44, S * .88, S * .68], 0, 180, fill=c, width=lw)
    return im.resize((size, size), Image.LANCZOS)


def console(lines, w, title="Console", size=20):
    f = font("mono", size)
    lh = int(size * 1.5)
    rows = []
    maxc = int((w - 60) / f.getlength("M"))
    for txt, col in lines:
        txt = txt.replace("✔", "").replace("✘", "").replace("→", "->").rstrip()
        first = True
        while txt:
            room = maxc if first else maxc - 4
            if len(txt) <= room:
                cut = len(txt)
            else:
                cut = txt.rfind(" ", 0, room)
                cut = room if cut <= 0 else cut
            rows.append((("" if first else "    ") + txt[:cut].strip(), col))
            txt = txt[cut:].strip()
            first = False
    h = 58 + 20 + lh * len(rows) + 16
    im = rounded((w, h), 16, fill=(10, 18, 30, 255))
    d = ImageDraw.Draw(im)
    for i, c in enumerate([(255, 95, 86), (255, 189, 46), (39, 201, 63)]):
        d.ellipse([20 + i * 22, 22, 32 + i * 22, 34], fill=rgba(c))
    d.text((100, 16), title, font=font("semi", 19), fill=(180, 194, 214, 255))
    y = 70
    for txt, col in rows:
        d.text((28, y), txt, font=f, fill=rgba(col))
        y += lh
    return im


def box(w, h, title, sub=None, accent=BLUE, fill=WHITE, tsize=30, ssize=21, mono_sub=False, center=False,
        tcolor=INK, scolor=MUTED, shadow=True, outline=GREY):
    im = rounded((w, h), 20, fill=rgba(fill), outline=rgba(outline), width=2, shadow=shadow)
    m = 30 if shadow else 0
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([m, m, m + w - 1, m + 9], 4, fill=rgba(accent))
    d.rectangle([m, m + 5, m + w - 1, m + 9], fill=rgba(fill))
    d.rounded_rectangle([m, m, m + w - 1, m + 8], 6, fill=rgba(accent))
    ft = font("bold", tsize)
    fs = font("mono" if mono_sub else "reg", ssize)
    tl = wrap(title, ft, w - 40)
    sl = wrap(sub, fs, w - 40) if sub else []
    th = len(tl) * tsize * 1.22 + (8 + len(sl) * ssize * 1.4 if sl else 0)
    y = m + (h - th) / 2 + 4
    for l in tl:
        x = m + (w - text_w(l, ft)) / 2 if center else m + 22
        d.text((x, y), l, font=ft, fill=rgba(tcolor))
        y += tsize * 1.22
    y += 8
    for l in sl:
        x = m + (w - text_w(l, fs)) / 2 if center else m + 22
        d.text((x, y), l, font=fs, fill=rgba(scolor))
        y += ssize * 1.4
    return im


def path_point(pts, u):
    segs = [(a, b, math.dist(a, b)) for a, b in zip(pts, pts[1:])]
    L = sum(s[2] for s in segs)
    d = u * L
    for a, b, l in segs:
        if d <= l:
            k = d / l if l else 0
            return a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k
        d -= l
    return pts[-1]


def run_packets(cv, pts, t, t0, sprite, speed=260, every=1.25, until=None, a_max=1.0):
    if t < t0:
        return
    L = sum(math.dist(a, b) for a, b in zip(pts, pts[1:]))
    period = L / speed
    k = 0
    while True:
        st = t0 + k * every
        if st > t:
            break
        u = (t - st) / period
        if 0 <= u <= 1:
            x, y = path_point(pts, u)
            a = min(1, u * 8, (1 - u) * 8) * a_max
            if until is not None:
                a *= 1 - fade(t, until, 0.3)
            put(cv, sprite, x - sprite.width / 2, y - sprite.height / 2, a)
        k += 1


# ======================================================================= SCÈNES
# Chaque fonction reçoit (cv, t, c) avec c[i] = début de la phrase i (s), et c.end[i]
class Cues(list):
    def __init__(self, cues):
        super().__init__([a for a, b in cues])
        self.end = [b for a, b in cues]

    def at(self, i, frac):
        return self[i] + (self.end[i] - self[i]) * frac


def sc_titre(cv, t, c):
    logo = cached("logo", lambda: _logo(170))
    s = 0.85 + 0.15 * ease((t - 0.15) / 0.7)
    a = fade(t, 0.15, 0.6)
    lg = logo.resize((int(logo.width * s), int(logo.height * s)), Image.LANCZOS)
    put(cv, lg, W / 2 - lg.width / 2, 250 - lg.height / 2, a)
    title = cached("t_title", lambda: text_img("ParkSmart AI", font("black", 116), WHITE))
    appear(cv, title, W / 2 - title.width / 2, 345, t, 0.45)
    sub = cached("t_sub", lambda: text_img("Smart Parking Management System", font("semi", 40), TURQ))
    appear(cv, sub, W / 2 - sub.width / 2, 490, t, 0.75)
    for i, n in enumerate(TEAM):
        im = cached(("t_name", i), lambda n=n: box(500, 100, n, None, accent=TURQ, fill=(30, 52, 82), tsize=33,
                                                   center=True, tcolor=WHITE, outline=(52, 80, 116), shadow=False))
        appear(cv, im, 165 + i * 540, 600, t, c[0] + 0.5 + i * 0.35)
    l1 = cached("t_l1", lambda: text_img("LSI 3  ·  Faculté des Sciences de Sfax  ·  2026 – 2027", font("semi", 27), WHITE))
    l2 = cached("t_l2", lambda: text_img("Architecture SOA et services web  —  Cours : Amel Zayeni  ·  TP : Neder Ben Mohamed",
                                         font("reg", 24), (170, 190, 215)))
    appear(cv, l1, W / 2 - l1.width / 2, 790, t, c[1] - 0.6)
    appear(cv, l2, W / 2 - l2.width / 2, 838, t, c[1] - 0.3)


def _logo(sz):
    ss = 3
    im = Image.new("RGBA", (sz * ss, sz * ss), (0, 0, 0, 0))
    g = Image.new("RGBA", (sz * ss, sz * ss))
    gd = ImageDraw.Draw(g)
    for y in range(sz * ss):
        gd.line([(0, y), (sz * ss, y)], fill=rgba(mix(BLUE, TURQ, y / (sz * ss))))
    mask = Image.new("L", (sz * ss, sz * ss), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, sz * ss - 1, sz * ss - 1], 40 * ss, fill=255)
    im.paste(g, (0, 0), mask)
    d = ImageDraw.Draw(im)
    f = font("black", int(sz * ss * 0.72))
    d.text((sz * ss / 2 - text_w("P", f) / 2, sz * ss * 0.02), "P", font=f, fill=(255, 255, 255, 255))
    return im.resize((sz, sz), Image.LANCZOS)


def sc_probleme(cv, t, c):
    items = [("pin", "Informations dispersées", "Chaque parking publie ses propres informations."),
             ("parking", "Places libres inconnues", "Impossible de savoir où il reste de la place."),
             ("list", "Réservations non centralisées", "Pas de suivi commun des réservations.")]
    fade_cards = 1 - fade(t, c[2] - 0.2, 0.5)
    for i, (ic, ti, bo) in enumerate(items):
        im = cached(("pb", i), lambda ic=ic, ti=ti, bo=bo: card(540, 250, ti, bo, accent=RED, icon=icon(ic, 58, RED)))
        appear(cv, im, 95 + i * 585, 185, t, c[0] + 0.25 + i * 0.55, a_max=fade_cards)
    im = cached("pb4", lambda: card(1710, 130, "Communication fiable entre le client, les services et la base de données",
                                    None, accent=AMBER, icon=icon("link", 58, AMBER), title_size=31))
    appear(cv, im, 95, 470, t, c[1], a_max=fade_cards)
    # solution
    sol = cached("sol", _solution)
    appear(cv, sol, W / 2 - sol.width / 2, 200, t, c[2] - 0.1)
    steps = ["Rechercher un parking", "Voir les places libres", "Réserver une place", "Ticket + QR Code"]
    for i, s_ in enumerate(steps):
        ch = cached(("step", i), lambda s_=s_: chip(s_, fill=BLUE if i < 3 else GREEN, size=27, padx=24, pady=12))
        x = 160 + i * 420
        appear(cv, ch, x, 390, t, c[2] + 0.6 + i * 0.6, slide=14)
        if i < 3:
            ar = cached(("sar", i), lambda x=x, ch=ch: arrow_layer([(x + ch.width + 8, 422), (x + 410, 422)], BLUE, 5, 16))
            put(cv, ar, 0, 0, fade(t, c[2] + 0.9 + i * 0.6, 0.4))
    lab = cached("focus_lab", lambda: text_img("Au cœur de cette vidéo : les notions du cours", font("semi", 30), MUTED))
    appear(cv, lab, W / 2 - lab.width / 2, 590, t, c[3])
    chips = [("XML · XSD · XPath", NAVY), ("SOAP · WSDL · JAXB", BLUE), ("REST · HTTP · JSON", TURQ),
             ("Base de données · JPA", GREEN)]
    xs, tot = [], 0
    ims = [cached(("fc", i), lambda s_=s_, col=col: chip(s_, fill=col, size=31, padx=28, pady=14))
           for i, (s_, col) in enumerate(chips)]
    tot = sum(i.width for i in ims) + 30 * 3
    x = W / 2 - tot / 2
    for i, im in enumerate(ims):
        appear(cv, im, x, 660, t, c[3] + 0.5 + i * 0.5, slide=18)
        x += im.width + 30


def _solution():
    im = rounded((1640, 290), 28, fill=(255, 255, 255, 255), outline=rgba(GREY), width=2, shadow=True)
    d = ImageDraw.Draw(im)
    lg = _logo(84)
    im.alpha_composite(lg, (70, 62))
    d.text((180, 62), "ParkSmart AI", font=font("black", 54), fill=rgba(INK))
    d.text((182, 128), "Application intelligente de gestion et de réservation de parkings", font=font("reg", 26),
           fill=rgba(MUTED))
    return im


# ---------------------------------------------------------------------- architecture
ARCH = {
    "client": (110, 405, 340, 200), "rest": (655, 225, 400, 180), "soap": (655, 645, 400, 180),
    "metier": (1215, 405, 340, 200), "db": (1640, 395, 200, 220),
}
P_CR = [(450, 470), (548, 470), (548, 315), (650, 315)]
P_CS = [(450, 540), (548, 540), (548, 735), (650, 735)]
P_RM = [(1055, 315), (1135, 315), (1135, 470), (1210, 470)]
P_SM = [(1055, 735), (1135, 735), (1135, 540), (1210, 540)]
P_MD = [(1555, 505), (1635, 505)]
P_NO = [(280, 605), (280, 880), (1740, 880), (1740, 620)]


def arch_layers():
    def mk():
        L = {}
        def at(name, im):
            lay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            x, y, w, h = ARCH[name]
            lay.alpha_composite(im, (x - 30, y - 30))
            return lay
        L["client"] = at("client", box(340, 200, "Client JavaFX", "écrans + clients REST / SOAP", accent=NAVY))
        L["rest"] = at("rest", box(400, 180, "API REST · Jersey", ":8080 · HTTP · JSON", accent=BLUE))
        L["soap"] = at("soap", box(400, 180, "Service SOAP · JAX-WS", ":8081 · XML · WSDL", accent=TURQ))
        L["metier"] = at("metier", box(340, 200, "Couche métier", "service/* : règles, prix, conflits", accent=GREEN))
        dbl = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        x, y, w, h = ARCH["db"]
        dbl.alpha_composite(box(200, 220, "MySQL", "5 tables", accent=AMBER, center=True), (x - 30, y - 30))
        dbl.alpha_composite(icon("db", 56, AMBER), (x + 72, y + 30))
        L["db"] = dbl
        L["a_cr"] = arrow_layer(P_CR, BLUE, 6, 22)
        L["a_cs"] = arrow_layer(P_CS, TURQ, 6, 22)
        L["a_rm"] = arrow_layer(P_RM, BLUE, 6, 22)
        L["a_sm"] = arrow_layer(P_SM, TURQ, 6, 22)
        L["a_md"] = arrow_layer(P_MD, AMBER, 6, 22)
        no = arrow_layer(P_NO, RED, 4, 0, dashed=True)
        d = ImageDraw.Draw(no)
        cx, cy = 1010, 880
        no.alpha_composite(dot_sprite(24, WHITE, ring=RED), (cx - 29, cy - 29))
        d.line([cx - 9, cy - 9, cx + 9, cy + 9], fill=rgba(RED), width=5)
        d.line([cx - 9, cy + 9, cx + 9, cy - 9], fill=rgba(RED), width=5)
        d.text((cx + 40, cy - 46), "aucun accès direct du client à la base", font=font("semi", 22), fill=rgba(RED))
        L["no"] = no
        lab = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        L["lab_json"] = _label_layer("HTTP · JSON", (408, 330), BLUE)
        L["lab_xml"] = _label_layer("SOAP · XML", (412, 650), TURQ)
        L["lab_jpa"] = _label_layer("JPA", (1560, 455), AMBER)
        L["glow"] = _glow(ARCH["metier"])
        return L
    return cached("arch", mk)


def _label_layer(txt, pos, col):
    lay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(lay).text(pos, txt, font=font("semi", 22), fill=rgba(col))
    return lay


def _glow(r):
    x, y, w, h = r
    lay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(lay).rounded_rectangle([x - 16, y - 16, x + w + 16, y + h + 16], 30, fill=(34, 199, 184, 90))
    return lay.filter(ImageFilter.GaussianBlur(14))


def sc_archi(cv, t, c, static=False):
    L = arch_layers()
    T = (lambda k: -99) if static else (lambda k: c[k])
    put(cv, L["no"], 0, 0, fade(t, T(0) + 1.4) * (1 - 0.55 * fade(t, T(2), 0.6)))
    if not static and t > T(4) - 0.1:
        put(cv, L["glow"], 0, 0, 0.6 + 0.4 * math.sin((t - T(4)) * 3.2))
    reveal = {"client": (T(0) + 0.2)}
    for k, keys in ((1, ["a_cr", "rest", "lab_json"]), (2, ["a_cs", "soap", "lab_xml"]),
                    (3, ["a_rm", "a_sm", "metier", "a_md", "db", "lab_jpa"])):
        for j, key in enumerate(keys):
            reveal[key] = T(k) + 0.15 * j + (0.6 if k == 3 and key in ("a_md", "db", "lab_jpa") else 0)
    # 1) flèches et libellés, 2) paquets, 3) boîtes par-dessus (les paquets « entrent » dans les boîtes)
    for key in ("a_cr", "a_cs", "a_rm", "a_sm", "a_md", "lab_json", "lab_xml", "lab_jpa"):
        put(cv, L[key], 0, 0, fade(t, reveal[key]))
    if not static:
        pj = cached("pk_json", lambda: packet("{ JSON }", BLUE))
        px = cached("pk_xml", lambda: packet("<XML/>", TURQ))
        run_packets(cv, P_CR, t, c[1] + 0.5, pj, every=1.1, until=c[3] + 0.2)
        run_packets(cv, P_CS, t, c[2] + 0.5, px, every=1.1, until=c[3] + 0.2)
        run_packets(cv, [P_CR[0], P_CR[1], P_CR[2], (650, 315), (1055, 315), (1135, 315), (1135, 470), (1210, 470),
                         (1555, 505), (1635, 505)], t, c[3] + 0.9, pj, speed=420, every=1.6)
        run_packets(cv, [P_CS[0], P_CS[1], P_CS[2], (650, 735), (1055, 735), (1135, 735), (1135, 540), (1210, 540),
                         (1555, 505), (1635, 505)], t, c[3] + 1.7, px, speed=420, every=1.6)
    for key in ("client", "rest", "soap", "metier", "db"):
        a = fade(t, reveal[key])
        put(cv, L[key], 0, (1 - a) * 20, a)
    if not static and t > c[4] - 0.2:
        ch = cached("once", lambda: chip("Une seule implémentation des règles", fill=GREEN, size=24))
        appear(cv, ch, 1385 - ch.width / 2, 650, t, c[4] - 0.1, slide=12)


def export_arch(out):
    cv = BG.copy()
    sc_archi(cv, 10, None, static=True)
    d = ImageDraw.Draw(cv)
    d.text((80, 60), "Architecture de ParkSmart AI", font=font("bold", 50), fill=rgba(INK))
    d.text((80, 125), "Le client ne connaît que deux contrats (REST et SOAP) ; les deux services partagent la même couche métier.",
           font=font("reg", 25), fill=rgba(MUTED))
    ch = chip("Une seule implémentation des règles", fill=GREEN, size=24)
    cv.alpha_composite(ch, (int(1385 - ch.width / 2), 650))
    leg = [("rest/*  ParkingResource, ReservationResource, …", BLUE, 960), ("soap/*  ParkingSoapService (SEI) + Impl", TURQ, 985),
           ("service/*  ReservationService, PricingService, TicketService", GREEN, 1010),
           ("repository/* + model/*  JPA / Hibernate", AMBER, 1035)]
    for txt, col, y in leg:
        d.rounded_rectangle([80, y + 4, 96, y + 20], 4, fill=rgba(col))
        d.text((108, y - 2), txt, font=font("mono", 20), fill=rgba(INK))
    d.text((1200, 960), "Gemini (API externe) est appelé par l'assistant", font=font("reg", 21), fill=rgba(MUTED))
    d.text((1200, 988), "via REST /api/assistant ; les données viennent de MySQL.", font=font("reg", 21), fill=rgba(MUTED))
    cv.convert("RGB").save(out)


# ---------------------------------------------------------------------- XML
def sc_xml(cv, t, c):
    tp = cached("tp1", lambda: card(640, 560, "TP 1 · Modélisation XML et interrogation XPath",
                                    ["1.  Modéliser un domaine réel en XML", "2.  Écrire le schéma XSD",
                                     "3.  Valider : SchemaFactory + Validator", "4.  Interroger : XPathFactory + XPath"],
                                    accent=NAVY, title_size=33, body_size=27))
    appear(cv, tp, 60, 180, t, c[0] + 0.1)
    ch = cached("tp1ch", lambda: chip("réutilisé dans ParkSmart AI  →", fill=TURQ, size=25))
    appear(cv, ch, 122, 640, t, c[0] + 2.6, slide=10)
    code = cached("c_xml", lambda: Code("xml/reservations.xml", [(8, 18)], [9, 11, 12, 14, 15, 16, 17], 1110, 700))
    code.draw(cv, 760, 195, t, c[1] - 0.2,
              [(c.at(1, 0.25), [9]), (c.at(1, 0.45), [11, 12]), (c.at(1, 0.7), [14, 15, 16, 17])])


def sc_xsd(cv, t, c):
    a = cached("c_xsdA", lambda: Code("xml/reservation.xsd", [(42, 46), (75, 79), (106, 111)],
                                      [44, 76, 77, 108, 109, 110, 111], 960, 700))
    a.draw(cv, 70, 190, t, 0.2, [(c.at(0, 0.2), [44]), (c.at(0, 0.5), [76, 77]), (c.at(0, 0.75), [108, 109, 110, 111])])
    b = cached("c_xsdB", lambda: Code("xml/reservation.xsd", [(12, 15)], [12, 13, 14], 800, 300, cols=60))
    b.draw(cv, 1070, 190, t, c[1] - 0.15, [(c[1] + 0.3, [12, 13, 14])])
    lines = cached("xsd_console", _xsd_console)
    appear(cv, lines, 1070, 200 + b.h + 40, t, c[2] - 0.1)


def _xsd_console():
    out = open(os.path.join(ROOT, "documentation", "xml-demo-output.txt"), encoding="utf-8").read().splitlines()
    pick = [l.strip() for l in out if "reservations.xml ->" in l or "reservations-invalid.xml ->" in l]
    errs = [l.strip() for l in out if l.strip().startswith("[ERREUR]")]
    sel = [errs[0], errs[2], errs[5], errs[11]]
    rows = [(pick[0], (90, 210, 140)), (pick[1], (255, 120, 110))] + [(e, (220, 228, 240)) for e in sel]
    return console(rows, 790, "XmlDemo · validation JAXP (sortie réelle)", size=17)


def sc_xpath(cv, t, c):
    code = cached("c_xp", lambda: Code(B + "xml/XPathReservationService.java", [(33, 33), (55, 55), (68, 68), (73, 73), (89, 89)],
                                       [33, 55, 68, 73, 89], 1760, 440, cols=104))
    g = [(c.at(0, 0.3), [33]), (c.at(1, 0.05), [55]), (c.at(1, 0.3), [68]), (c.at(1, 0.48), [73]), (c.at(1, 0.78), [89])]
    code.draw(cv, 80, 185, t, 0.2, g)
    res = [("//reservation[@id='RES001']", "RES001 · PARK001 · 2 h · 5.00 TND"),
           ("//reservation[statut='CONFIRMEE']", "5 réservations confirmées"),
           ("//reservation[duree > 2]", "6 réservations de plus de 2 h"),
           ("sum(…[statut='CONFIRMEE']/prix)", "Total confirmé : 37.88 TND")]
    y0 = 185 + code.h + 30
    for i, (ex, r) in enumerate(res):
        im = cached(("xpr", i), lambda ex=ex, r=r: _xp_card(ex, r))
        appear(cv, im, 50 + i * 450, y0, t, g[i + 1][0] + 0.1)
    note = cached("xp_note", lambda: text_img("Résultats réels de XmlDemo (documentation/xml-demo-output.txt)", font("reg", 20), MUTED))
    appear(cv, note, 80, y0 + 205, t, g[4][0] + 0.4)


def _xp_card(ex, r):
    im = rounded((420, 170), 20, fill=(255, 255, 255, 255), outline=rgba(GREY), width=2, shadow=True)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([30, 30, 37, 170], 3, fill=rgba(TURQ))
    d.text((56, 52), ex, font=font("monob", 19), fill=rgba(BLUE))
    for k, l in enumerate(wrap(r, font("semi", 26), 360)):
        d.text((56, 96 + k * 34), l, font=font("semi", 26), fill=rgba(INK))
    return im


# ---------------------------------------------------------------------- SOAP
STEPS = ["Contrat @WebService", "Implémentation", "Endpoint.publish", "WSDL + XSD", "Proxy wsimport", "Tests SoapUI"]


def soap_timeline(cv, t, t0, active):
    lab = cached("tp2lab", lambda: text_img("TP 2 · CalculatriceWS  →  même cycle de vie :", font("semi", 22), MUTED))
    appear(cv, lab, 80, 168, t, t0)
    x = 80
    for i, s_ in enumerate(STEPS):
        on = active(i)
        im = cached(("st", i, on), lambda s_=s_, on=on, i=i: chip(f"{i + 1}  {s_}", fill=BLUE if on else WHITE,
                                                                   color=WHITE if on else INK, size=21,
                                                                   outline=None if on else GREY))
        appear(cv, im, x, 202, t, t0 + 0.15 * i, slide=8)
        x += im.width + 14


def sc_soap(cv, t, c):
    def active(i):
        if t < c[1]:
            return False
        if t < c[3]:
            return i in (0, 1)
        return i in (2, 3)
    soap_timeline(cv, t, 0.2, active)
    sei = cached("c_sei", lambda: Code(B + "soap/ParkingSoapService.java", [(21, 22), (29, 32), (35, 40), (43, 43)],
                                       [21, 29, 32, 35, 38, 39, 40, 43], 1480, 600, cols=104))
    sei.draw(cv, 80, 270, t, c[1] - 0.3,
             [(c.at(1, 0.25), [21]), (c.at(1, 0.5), [29, 35, 43]), (c.at(1, 0.75), [32, 38, 39, 40])],
             until=c[3] - 0.2)
    for i, op in enumerate(["validateReservation", "calculatePrice", "generateTicket"]):
        ch = cached(("op", i), lambda op=op: chip(op, fill=GREEN, size=21, mono=True, padx=16, pady=9))
        appear(cv, ch, 1590, 330 + i * 76, t, c[2] + 0.5 * i, slide=10, until=c[3] - 0.2)
    srv = cached("c_srv", lambda: Code(B + "soap/SoapServer.java", [(27, 31), (33, 33)], [28, 31], 840, 520, cols=56))
    srv.draw(cv, 80, 290, t, c[3], [(c[3] + 0.5, [28, 31])])
    wsdl = cached("c_wsdl", lambda: Code("frontend/src/main/wsdl/ParkingService.wsdl", [(28, 29), (34, 34), (39, 39), (84, 86)],
                                         [28, 29, 34, 39, 86], 880, 560, cols=58,
                                         header="http://localhost:8081/ws/parking?wsdl"))
    wsdl.draw(cv, 960, 290, t, c.at(3, 0.45), [(c.at(3, 0.6), [28, 29, 34, 39]), (c.at(3, 0.85), [86])])


def sc_soap2(cv, t, c):
    soap_timeline(cv, t, -9, lambda i: (i == 4) if t >= c[1] else (i == 3))
    j = cached("c_jaxb", lambda: Code(B + "soap/types/ReservationRequest.java", [(14, 27)], [15, 22, 23], 940, 600, cols=58))
    x = cached("c_gx", lambda: Code("frontend/src/main/wsdl/ParkingService_schema1.xsd", [(23, 31)], [23, 27], 720, 600, cols=50,
                                    header="XSD généré (ParkingService_schema1.xsd)"))
    u = c[1] - 0.2
    j.draw(cv, 70, 275, t, 0.2, [(c.at(0, 0.3), [15]), (c.at(0, 0.7), [22, 23])], until=u)
    x.draw(cv, 1140, 275, t, c.at(0, 0.25), [(c.at(0, 0.4), [23]), (c.at(0, 0.75), [27])], until=u)
    ar = cached("jaxb_ar", lambda: arrow_layer([(1050, 470), (1128, 470)], TURQ, 6, 20))
    a = fade(t, c.at(0, 0.3)) * (1 - fade(t, u, 0.35))
    put(cv, ar, 0, 0, a)
    lab = cached("jaxb_lab", lambda: chip("JAXB", fill=TURQ, size=22))
    put(cv, lab, 1052, 410, a)
    # proxy / squelette
    nodes = [("Client JavaFX", "SoapReservationClient", NAVY), ("Proxy (stub)", "généré par wsimport", BLUE),
             ("Squelette JAX-WS", "Endpoint :8081", TURQ), ("ParkingSoapServiceImpl", "→ couche métier", GREEN)]
    xs = [80, 520, 1120, 1500]
    for i, (n, s_, col) in enumerate(nodes):
        im = cached(("pn", i), lambda n=n, s_=s_, col=col: box(340, 150, n, s_, accent=col, tsize=27, ssize=20, center=True))
        appear(cv, im, xs[i] - 30, 300, t, c[1] + (0 if i < 2 else 1.2 + 0.4 * (i - 2)) + 0.25 * min(i, 1))
    for i, (p, col, tt) in enumerate([([(420, 375), (515, 375)], NAVY, c[1] + 0.3),
                                      ([(860, 375), (1115, 375)], BLUE, c[2]),
                                      ([(1460, 375), (1495, 375)], TURQ, c[2] + 0.9)]):
        arl = cached(("par", i), lambda p=p, col=col: arrow_layer(p, col, 5, 16))
        put(cv, arl, 0, 0, fade(t, tt))
    net = cached("net", lambda: text_img("HTTP POST · enveloppe SOAP (XML)", font("semi", 21), MUTED))
    put(cv, net, 988 - net.width / 2, 470, fade(t, c[2]))
    env = cached("env", lambda: packet("<soap:Envelope>", BLUE))
    envf = cached("envf", lambda: packet("<soap:Fault>", RED))
    if c[2] < t < c[3] - 0.3:
        run_packets(cv, [(860, 375), (1115, 375)], t, c[2] + 0.4, env, speed=170, every=1.9)
    if t > c[3]:
        run_packets(cv, [(1115, 410), (860, 410)], t, c[3] + 0.2, envf, speed=170, every=1.9)
    call = cached("callchip", lambda: chip("port().calculatePrice(parkingId, durationHours, spotType)", fill=NAVY, size=22,
                                           mono=True))
    appear(cv, call, 80, 520, t, c[1] + 1.6, slide=10)
    cl = cached("c_cli", lambda: Code(FR + "service/SoapReservationClient.java", [(41, 42), (56, 56), (59, 59)], [41, 42, 56, 59],
                                      1060, 290, cols=100))
    cl.draw(cv, 80, 590, t, c[1] + 2.4, [(c[1] + 2.8, [41, 42]), (c[2], [56]), (c[3] + 0.2, [59])])
    fl = cached("faultcon", _fault_console)
    appear(cv, fl, 1180, 590, t, c[3] + 0.2)


def _fault_console():
    out = open(os.path.join(ROOT, "documentation", "soap-client-demo-output.txt"), encoding="utf-8").read().splitlines()
    i = [k for k, l in enumerate(out) if "generateTicket(reservationId=82)" in l][0]
    fault = out[i + 1].strip().replace("→ ", "")
    parts = [p.strip() for p in fault.split("|")]
    rows = [("generateTicket(reservationId=82)", (150, 180, 220)), (parts[0], (255, 120, 110))]
    msg = parts[1]
    rows.append((msg, (220, 228, 240)))
    rows.append(("SoapUI : 10 étapes · 32 assertions · 0 échec", (90, 210, 140)))
    return console(rows, 660, "SoapClientDemo (sortie réelle)", size=17)


# ---------------------------------------------------------------------- REST
def sc_rest(cv, t, c):
    tp = cached("tp3", lambda: chip("TP 3 · Calculatrice REST : Jersey (JAX-RS) · @Path · @GET · @QueryParam · @Produces · Postman",
                                    fill=WHITE, color=INK, size=22, outline=GREY))
    appear(cv, tp, 80, 172, t, 0.2, until=c[2] - 0.3)
    a = cached("c_ra", lambda: Code(B + "rest/ParkingResource.java", [(33, 35), (42, 45)], [33, 34, 35, 42, 43], 1160, 600, cols=72))
    a.draw(cv, 80, 250, t, 0.4, [(c.at(0, 0.6), [33]), (c.at(1, 0.1), [34, 35]), (c.at(1, 0.6), [42, 43])], until=c[2] - 0.3)
    for i, u in enumerate(["/api/parkings", "/api/spots", "/api/reservations", "/api/users"]):
        ch = cached(("uri", i), lambda u=u: chip(u, fill=NAVY, size=25, mono=True, padx=20, pady=10))
        appear(cv, ch, 1320, 260 + i * 78, t, c[1] + 0.4 + 0.45 * i, slide=10, until=c[2] - 0.3)
    b = cached("c_rb", lambda: Code(B + "rest/ParkingResource.java", [(81, 83), (85, 85), (89, 92), (96, 99), (101, 101)],
                                    [81, 85, 89, 92, 96, 101], 1180, 700, cols=92))
    b.draw(cv, 70, 180, t, c[2] - 0.2,
           [(c.at(2, 0.3), [81, 85]), (c.at(2, 0.62), [89, 92]), (c.at(2, 0.82), [96, 101])])
    verbs = [("GET", "200 OK", GREEN, 0.12), ("POST", "201 Created + Location", BLUE, 0.3),
             ("PUT", "200 OK", AMBER, 0.62), ("DELETE", "204 No Content", RED, 0.82)]
    for i, (v, r, col, fr) in enumerate(verbs):
        im = cached(("verb", i), lambda v=v, r=r, col=col: _verb_row(v, r, col))
        appear(cv, im, 1290, 190 + i * 92, t, c.at(2, fr), slide=10)
    codes = [("400", "données invalides"), ("401", "non authentifié"), ("403", "accès refusé"),
             ("404", "introuvable"), ("409", "conflit")]
    for i, (k, lbl) in enumerate(codes):
        im = cached(("code", i), lambda k=k, lbl=lbl: _code_chip(k, lbl))
        appear(cv, im, 1290 + (i % 2) * 280, 570 + (i // 2) * 70, t, c[3] + 0.35 * i, slide=8)
    pm = cached("pm", lambda: chip("Postman / newman : 69 requêtes · 117 assertions · 0 échec", fill=GREEN, size=19))
    appear(cv, pm, 1290, 800, t, c.at(3, 0.8), slide=8)


def _verb_row(v, r, col):
    im = rounded((540, 74), 16, fill=(255, 255, 255, 255), outline=rgba(GREY), width=2)
    d = ImageDraw.Draw(im)
    vc = chip(v, fill=col, size=22, mono=True, padx=14, pady=6)
    im.alpha_composite(vc, (14, (74 - vc.height) // 2))
    d.text((150, 20), r, font=font("semi", 26), fill=rgba(INK))
    return im


def _code_chip(k, lbl):
    im = rounded((265, 56), 14, fill=(255, 255, 255, 255), outline=rgba(GREY), width=2)
    d = ImageDraw.Draw(im)
    d.text((16, 10), k, font=font("monob", 27), fill=rgba(RED if k == "409" else AMBER if k in ("401", "403") else BLUE))
    d.text((82, 14), lbl, font=font("reg", 22), fill=rgba(INK))
    return im


def sc_pourquoi(cv, t, c):
    r = cached("why_r", lambda: _why_card("REST · gestion des ressources", BLUE,
                                          ["GET  /api/parkings/search", "POST /api/reservations", "PUT  /api/parkings/{id}",
                                           "DELETE /api/reservations/{id}"], "URI + méthodes HTTP + JSON"))
    s = cached("why_s", lambda: _why_card("SOAP · opérations métier sous contrat", TURQ,
                                          ["calculatePrice", "validateReservation", "generateTicket"],
                                          "Champs typés par le WSDL / XSD · ReservationFault déclaré"))
    appear(cv, r, 50, 165, t, c[0] + 0.3)
    appear(cv, s, 958, 165, t, c[1])
    lab = cached("why_lab", lambda: text_img("Écran « Détails du parking » (ParkingDetailsController) :", font("semi", 23), MUTED))
    appear(cv, lab, 80, 612, t, c[2])
    flow = [("Prix", "SOAP calculatePrice", TURQ), ("Vérification", "SOAP validateReservation", TURQ),
            ("Réservation", "REST POST /reservations", BLUE), ("Ticket", "SOAP generateTicket", TURQ)]
    x = 80
    for i, (a_, b_, col) in enumerate(flow):
        im = cached(("fl", i), lambda a_=a_, b_=b_, col=col: _flow_chip(a_, b_, col))
        appear(cv, im, x, 652, t, c[2] + 0.4 + 0.55 * i, slide=10)
        x += im.width + 18
    sh = cached("shared", lambda: chip("Couche métier partagée :  ReservationService · ParkingService · TicketService",
                                       fill=GREEN, size=27, padx=30, pady=14))
    appear(cv, sh, W / 2 - sh.width / 2, 784, t, c[3] - 0.25, slide=12)


def _why_card(title, col, items, foot):
    im = rounded((880, 400), 24, fill=(255, 255, 255, 255), outline=rgba(GREY), width=2, shadow=True)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([30, 30, 910, 44], 6, fill=rgba(col))
    d.rectangle([30, 38, 910, 44], fill=(255, 255, 255, 255))
    d.text((64, 66), title, font=font("bold", 34), fill=rgba(INK))
    y = 128
    for it in items:
        d.text((70, y), it, font=font("mono", 25), fill=rgba(col if col != TURQ else (20, 150, 140)))
        y += 46
    d.text((64, 375), foot, font=font("reg", 22), fill=rgba(MUTED))
    return im


def _flow_chip(a_, b_, col):
    fa, fb = font("semi", 22), font("mono", 20)
    w = int(max(text_w(a_, fa), text_w(b_, fb))) + 40
    im = rounded((w, 92), 16, fill=(255, 255, 255, 255), outline=rgba(col), width=3)
    d = ImageDraw.Draw(im)
    d.text((20, 12), a_, font=fa, fill=rgba(INK))
    d.text((20, 50), b_, font=fb, fill=rgba(col if col != TURQ else (20, 150, 140)))
    return im


# ---------------------------------------------------------------------- BASE DE DONNÉES
TABLES = {
    "users": ((80, 190), ["id  PK", "full_name", "email  UNIQUE", "role", "active"]),
    "reservation": ((560, 190), ["id  PK", "user_id  FK", "spot_id  FK", "start_time · end_time", "price · status",
                                 "version"]),
    "ticket": ((1040, 190), ["id  PK", "reservation_id  FK UNIQUE", "ticket_number", "qr_token"]),
    "parking": ((80, 570), ["id  PK", "code  UNIQUE", "name · city · zone", "hourly_rate · daily_rate"]),
    "parking_spot": ((560, 570), ["id  PK", "parking_id  FK", "code · type", "status"]),
}


def _table(name, cols):
    w = 400
    h = 66 + 36 * len(cols) + 14
    im = rounded((w, h), 16, fill=(255, 255, 255, 255), outline=rgba(GREY), width=2, shadow=True)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([30, 30, 30 + w - 1, 30 + 58], 16, fill=rgba(NAVY))
    d.rectangle([30, 70, 30 + w - 1, 30 + 58], fill=rgba(NAVY))
    d.text((52, 40), name, font=font("monob", 26), fill=(255, 255, 255, 255))
    for i, col in enumerate(cols):
        c_ = BLUE if "PK" in col else (20, 150, 140) if "FK" in col else INK
        d.text((52, 102 + 36 * i), col, font=font("mono", 21), fill=rgba(c_))
    return im


def sc_bd(cv, t, c):
    dim = 1 - fade(t, c[2] - 0.2, 0.5)
    rel = [("users", "reservation", [(480, 290), (560, 290)], "1", "N"),
           ("reservation", "ticket", [(960, 290), (1040, 290)], "1", "0..1"),
           ("parking", "parking_spot", [(480, 670), (560, 670)], "1", "N"),
           ("parking_spot", "reservation", [(760, 570), (760, 482)], "1", "N")]
    for i, (a, b, pts, ca, cb) in enumerate(rel):
        lay = cached(("rel", i), lambda pts=pts, ca=ca, cb=cb: _rel_layer(pts, ca, cb))
        put(cv, lay, 0, 0, fade(t, c[1] + 0.2 + 0.7 * i) * dim)
    for i, (n, ((x, y), cols)) in enumerate(TABLES.items()):
        im = cached(("tb", n), lambda n=n, cols=cols: _table(n, cols))
        appear(cv, im, x - 30, y - 30, t, c[0] + 0.3 + 0.45 * i, a_max=dim)
    leg = cached("bd_leg", lambda: card(380, 300, "JPA / Hibernate", ["@Entity par table", "@ManyToOne / @OneToMany",
                                                                     "@OneToOne (ticket)", "schéma validé au démarrage"],
                                        accent=GREEN, title_size=29, body_size=23))
    appear(cv, leg, 1480, 165, t, c[1] + 0.5, a_max=dim)
    code = cached("c_lock", lambda: Code(B + "service/ReservationService.java", [(67, 67), (71, 73), (78, 80)],
                                         [71, 72, 73, 78, 79], 1150, 520, cols=72))
    code.draw(cv, 80, 250, t, c[2], [(c.at(2, 0.3), [71, 72, 73]), (c.at(2, 0.72), [78, 79])])
    lk = cached("lockcard", lambda: card(560, 340, "Verrou pessimiste", ["ParkingSpotRepository.findByIdForUpdate",
                                                                          "LockModeType.PESSIMISTIC_WRITE",
                                                                          "→ SELECT … FOR UPDATE",
                                                                          "Test JUnit : 8 réservations simultanées, une seule acceptée"],
                                         accent=AMBER, icon=icon("lock", 54, AMBER), title_size=31, body_size=24))
    appear(cv, lk, 1270, 230, t, c.at(2, 0.25))


def _rel_layer(pts, ca, cb):
    lay = arrow_layer(pts, MUTED, 4, 0)
    d = ImageDraw.Draw(lay)
    f = font("bold", 22)
    (x0, y0), (x1, y1) = pts
    if y0 == y1:
        d.text((x0 + 6, y0 - 32), ca, font=f, fill=rgba(BLUE))
        d.text((x1 - text_w(cb, f) - 6, y0 - 32), cb, font=f, fill=rgba(BLUE))
    else:
        d.text((x0 + 12, y0 - 34), ca, font=f, fill=rgba(BLUE))
        d.text((x0 + 12, y1 + 6), cb, font=f, fill=rgba(BLUE))
    return lay


# ---------------------------------------------------------------------- DÉMO
def shot(name):
    return cached(("shot", name), lambda: Image.open(os.path.join(SHOTS, name)).convert("RGBA"))


def framed(cv, im, x, y, w, t, t0, zoom=None, until=None):
    """Capture d'écran réelle dans un cadre, avec léger zoom (zoom = (cx, cy, z) en fraction)."""
    a = fade(t, t0, 0.45)
    if until is not None:
        a *= 1 - fade(t, until, 0.35)
    if a <= 0.01:
        return
    h = int(w * im.height / im.width)
    if zoom:
        cx, cy, z = zoom
        k = 1 + (z - 1) * ease((t - t0) / 3.2)
        cw, ch = im.width / k, im.height / k
        x0 = min(max(0, cx * im.width - cw / 2), im.width - cw)
        y0 = min(max(0, cy * im.height - ch / 2), im.height - ch)
        src = im.crop((int(x0), int(y0), int(x0 + cw), int(y0 + ch)))
    else:
        src = im
    fr = cached(("frame", w, h), lambda: rounded((w + 16, h + 16), 18, fill=(255, 255, 255, 255), outline=rgba(GREY),
                                                  width=2, shadow=True))
    put(cv, fr, x - 38, y - 38, a)
    put(cv, src.resize((w, h), Image.BILINEAR), x, y, a)


def sc_demo(cv, t, c):
    note = cached("demo_note", lambda: text_img("Captures réelles de l'application (parcours UiTourTest : backend + MySQL démarrés)",
                                                font("reg", 20), MUTED))
    put(cv, note, 80, 150, fade(t, 0.2))
    X, Y, Wd = 80, 190, 1180
    seq = [("04-recherche-parkings.png", c[0] - 0.2, c[1] - 0.25, (0.5, 0.45, 1.06)),
           ("05-details-parking-prix-soap.png", c[1] - 0.25, c.at(2, 0.55), (0.86, 0.75, 1.55)),
           ("07-ticket-qr-code.png", c.at(2, 0.55), c[3] - 0.25, (0.55, 0.4, 1.12)),
           ("08-historique-reservations.png", c[3] - 0.25, c.at(3, 1.0) + 0.5, (0.5, 0.4, 1.05)),
           ("10-annulation-effectuee.png", c.at(3, 1.0) + 0.5, 1e9, (0.6, 0.6, 1.05))]
    for name, t0, t1, z in seq:
        framed(cv, shot(name), X, Y, Wd, t, t0, zoom=z, until=t1)
    # dialogue de confirmation (06) par-dessus la capture 05
    if c[2] - 0.1 < t < c.at(2, 0.6):
        dlg = shot("06-confirmation-reservation.png")
        a = fade(t, c[2] - 0.1, 0.3) * (1 - fade(t, c.at(2, 0.5), 0.25))
        sh = cached("dlgbg", lambda: Image.new("RGBA", (Wd, int(Wd * 863 / 1426)), (12, 22, 37, 120)))
        put(cv, sh, X, Y, a)
        dl = cached("dlg", lambda: rounded((dlg.width * 2, dlg.height * 2), 18, fill=(255, 255, 255, 255), shadow=True))
        put(cv, dl, X + Wd / 2 - dlg.width - 30, Y + 180 - 30, a)
        put(cv, dlg.resize((dlg.width * 2, dlg.height * 2), Image.LANCZOS), X + Wd / 2 - dlg.width, Y + 180, a)
    # journal des appels
    log = [(c[0] + 0.3, "REST", "GET /parkings/search"),
           (c[1] + 0.1, "REST", "GET /parkings/{id}/spots"),
           (c.at(1, 0.55), "SOAP", "calculatePrice"),
           (c[2] + 0.1, "SOAP", "validateReservation"),
           (c.at(2, 0.4), "REST", "POST /reservations"),
           (c.at(2, 0.65), "SOAP", "generateTicket"),
           (c[3] + 0.1, "REST", "GET /reservations/me"),
           (c.at(3, 1.0) + 0.5, "REST", "DELETE /reservations/{id}")]
    hd = cached("loghd", lambda: text_img("Services appelés", font("bold", 30), INK))
    put(cv, hd, 1330, 190, fade(t, 0.3))
    for i, (tt, kind, txt) in enumerate(log):
        im = cached(("log", i), lambda kind=kind, txt=txt: _log_row(kind, txt))
        a = fade(t, tt, 0.35)
        active = 1 if (i + 1 == len(log) or t < log[i + 1][0]) else 0
        put(cv, im, 1330 + (1 - a) * 30, 250 + i * 82, a * (1 if active else 0.55))


def _log_row(kind, txt):
    col = BLUE if kind == "REST" else TURQ
    im = rounded((520, 68), 14, fill=(255, 255, 255, 255), outline=rgba(col), width=2)
    d = ImageDraw.Draw(im)
    ch = chip(kind, fill=col, size=19, padx=12, pady=4)
    im.alpha_composite(ch, (12, (68 - ch.height) // 2))
    d.text((104, 18), txt, font=font("mono", 22), fill=rgba(INK))
    return im


# ---------------------------------------------------------------------- IA
def sc_ia(cv, t, c):
    framed(cv, shot("11-assistant-intelligent.png"), 80, 180, 1000, t, c[0] - 0.2, zoom=(0.55, 0.45, 1.25))
    steps = [("Demande en langage naturel", "« près du centre-ville, 3 h, budget limité »", NAVY, c[0] + 1.5),
             ("Gemini : extraction des critères", "zone, durée, budget (réponse JSON)", BLUE, c[1] + 0.1),
             ("Backend : ParkingService + MySQL", "parkings, places libres, prix réels", GREEN, c.at(1, 0.55)),
             ("Gemini : rédaction de l'explication", "à partir de ces seules données", BLUE, c.at(1, 0.8)),
             ("AnswerGuard", "un prix absent des données → réponse rejetée", AMBER, c[2] + 0.1)]
    for i, (a_, b_, col, tt) in enumerate(steps):
        im = cached(("ia", i), lambda a_=a_, b_=b_, col=col: box(700, 104, a_, b_, accent=col, tsize=25, ssize=20,
                                                                 shadow=False))
        appear(cv, im, 1150, 170 + i * 122, t, tt, slide=12)
        if i:
            ar = cached(("iaar", i), lambda i=i: arrow_layer([(1500, 170 + i * 122 - 16), (1500, 170 + i * 122 + 2)], MUTED, 4, 12))
            put(cv, ar, 0, 0, fade(t, tt))
    fb = cached("iafb", lambda: chip("Sans clé GEMINI_API_KEY : RuleBasedCriteriaExtractor (mode secours)", fill=WHITE,
                                     color=INK, size=21, outline=GREY))
    appear(cv, fb, 1150, 800, t, c.at(2, 0.55), slide=10)


# ---------------------------------------------------------------------- FIN
def sc_fin(cv, t, c):
    pillars = [("Données", "XML · XSD · XPath · JAXB", TURQ), ("Communication", "SOAP + WSDL  ·  REST + HTTP / JSON", BLUE),
               ("Persistance", "JPA · MySQL · une seule couche métier", GREEN)]
    for i, (a_, b_, col) in enumerate(pillars):
        im = cached(("pil", i), lambda a_=a_, b_=b_, col=col: box(540, 200, a_, b_, accent=col, fill=(30, 52, 82), tsize=40,
                                                                  ssize=24, center=True, tcolor=WHITE,
                                                                  scolor=(190, 210, 232), outline=(52, 80, 116), shadow=False))
        appear(cv, im, 135 + i * 570, 250, t, c[0] + 0.4 + 0.9 * i)
    th = cached("merci", lambda: text_img("Merci pour votre attention", font("black", 76), WHITE))
    appear(cv, th, W / 2 - th.width / 2, 560, t, c[1] - 0.15)
    nm = cached("merci2", lambda: text_img("Chedi Dammak  ·  Amine Mefteh  ·  Mohamed Amine Amri", font("semi", 32), TURQ))
    appear(cv, nm, W / 2 - nm.width / 2, 680, t, c[1] + 0.2)
    l3 = cached("merci3", lambda: text_img("ParkSmart AI  ·  LSI 3  ·  Architecture SOA et services web  ·  2026 – 2027",
                                           font("reg", 24), (170, 190, 215)))
    appear(cv, l3, W / 2 - l3.width / 2, 740, t, c[1] + 0.5)


DRAW = {"titre": sc_titre, "probleme": sc_probleme, "archi": sc_archi, "xml": sc_xml, "xsd": sc_xsd, "xpath": sc_xpath,
        "soap": sc_soap, "soap2": sc_soap2, "rest": sc_rest, "pourquoi": sc_pourquoi, "bd": sc_bd, "demo": sc_demo,
        "ia": sc_ia, "fin": sc_fin}
DARK = {"titre", "fin"}


def frame(plan, p, k):
    sc = SCENE_BY_ID[p["id"]]
    t = k / FPS
    c = Cues(p["cues"])
    dark = p["id"] in DARK
    cv = (BG_DARK if dark else BG).copy()
    DRAW[p["id"]](cv, t, c)
    if not dark:
        put(cv, header_img(sc), 0, 0, fade(t, 0, 0.35))
    for i, (a, b) in enumerate(p["cues"]):
        if a - 0.12 <= t <= b + 0.2:
            im = subtitle_img(p["id"], i)
            al = min(fade(t, a - 0.12, 0.15), 1 - fade(t, b + 0.05, 0.15))
            put(cv, im, W / 2 - im.width / 2, 1012 - im.height, al)
    draw_progress(cv, plan, p["start_frame"] + k, dark)
    out = cv.convert("RGB")
    # fondu d'entrée / de sortie de scène
    edge = min(k, p["frames"] - 1 - k) / FPS
    if edge < 0.22:
        bgc = (12, 22, 37) if dark else OFF
        out = Image.blend(Image.new("RGB", (W, H), bgc), out, 0.25 + 0.75 * edge / 0.22)
    return out


def render_scene(plan, sid):
    p = [x for x in plan if x["id"] == sid][0]
    os.makedirs(os.path.join(WORK, "scenes"), exist_ok=True)
    out = os.path.join(WORK, "scenes", f"{sid}.mp4")
    cmd = [FFMPEG, "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS),
           "-i", "-", "-c:v", "libx264", "-preset", "medium", "-crf", "18", "-pix_fmt", "yuv420p", "-r", str(FPS), out]
    pr = subprocess.Popen(cmd, stdin=subprocess.PIPE)
    for k in range(p["frames"]):
        pr.stdin.write(frame(plan, p, k).tobytes())
    pr.stdin.close()
    pr.wait()
    print("scène", sid, p["frames"], "images")


def final(plan, out):
    lst = os.path.join(WORK, "scenes", "list.txt")
    with open(lst, "w") as f:
        for p in plan:
            f.write(f"file '{os.path.join(WORK, 'scenes', p['id'] + '.mp4').replace(os.sep, '/')}'\n")
    subprocess.run([FFMPEG, "-y", "-loglevel", "error", "-f", "concat", "-safe", "0", "-i", lst,
                    "-i", os.path.join(WORK, "voix.wav"), "-map", "0:v", "-map", "1:a", "-c:v", "copy",
                    "-c:a", "aac", "-b:a", "192k", "-ar", "48000", "-shortest", "-movflags", "+faststart", out], check=True)
    print("vidéo :", out)


if __name__ == "__main__":
    cmd = sys.argv[2]
    if cmd == "plan":
        build_plan()
        sys.exit()
    plan = json.load(open(os.path.join(WORK, "timeline.json")))
    if cmd == "scene":
        for sid in sys.argv[3].split(","):
            render_scene(plan, sid)
    elif cmd == "still":
        p = [x for x in plan if x["id"] == sys.argv[3]][0]
        k = int(float(sys.argv[4]) * FPS)
        frame(plan, p, min(k, p["frames"] - 1)).save(os.path.join(WORK, f"still_{sys.argv[3]}_{sys.argv[4]}.png"))
    elif cmd == "final":
        final(plan, sys.argv[3])
    elif cmd == "arch":
        export_arch(sys.argv[3])
