# -*- coding: utf-8 -*-
"""
Convertisseur minimal HTML -> DOCX (WordprocessingML écrit à la main, sans dépendance).
Il ne gère que le sous-ensemble produit par build_rapport.py : titres, paragraphes, listes,
tableaux (code, t, fiche, pair), spans colorés, <code>, <b>, <i>, images, sauts de page.
  python html2docx.py rapport.html ../Compte_Rendu_ParkSmart_AI.docx
"""
import os, re, sys, zipfile
from html.parser import HTMLParser
from xml.sax.saxutils import escape
from PIL import Image

VOID = {"img", "br", "col", "meta", "hr", "input", "link"}
PAGE_W, MARGIN = 11906, 1000          # A4 en dxa, marges 1000 dxa (≈ 17,6 mm)
CONTENT = PAGE_W - 2 * MARGIN         # 9906 dxa
PX_DXA = 15                           # 1 px (96 dpi) = 15 dxa
EMU_PX = 9525


# ------------------------------------------------------------------ arbre HTML
class Node:
    def __init__(self, tag, attrs=None, parent=None):
        self.tag, self.attrs, self.parent, self.children = tag, dict(attrs or {}), parent, []

    def cls(self):
        return self.attrs.get("class", "") or ""

    def style(self):
        out = {}
        for part in (self.attrs.get("style") or "").split(";"):
            if ":" in part:
                k, v = part.split(":", 1)
                out[k.strip().lower()] = v.strip()
        return out


class Builder(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.root = Node("root")
        self.cur = self.root

    def handle_starttag(self, tag, attrs):
        n = Node(tag, attrs, self.cur)
        self.cur.children.append(n)
        if tag not in VOID:
            self.cur = n

    def handle_startendtag(self, tag, attrs):
        self.cur.children.append(Node(tag, attrs, self.cur))

    def handle_endtag(self, tag):
        n = self.cur
        while n is not None and n.tag != tag:
            n = n.parent
        if n is not None and n.parent is not None:
            self.cur = n.parent

    def handle_data(self, data):
        if data:
            self.cur.children.append(data)


# ------------------------------------------------------------------ écriture DOCX
class Docx:
    def __init__(self, base_dir):
        self.base = base_dir
        self.media = []          # (nom, octets)
        self.rels = []           # (id, type, cible)
        self.nums = []           # instances de numérotation : (num_id, abstract)
        self.img_id = 0

    # -------------------------------------------------- runs
    def run(self, text, rp):
        if not text:
            return ""
        props = []
        if rp.get("mono"):
            props.append('<w:rFonts w:ascii="Consolas" w:hAnsi="Consolas" w:cs="Consolas"/>')
        elif rp.get("font"):
            f = rp["font"]
            props.append(f'<w:rFonts w:ascii="{f}" w:hAnsi="{f}" w:cs="{f}"/>')
        if rp.get("b"):
            props.append("<w:b/>")
        if rp.get("i"):
            props.append("<w:i/>")
        if rp.get("color"):
            props.append(f'<w:color w:val="{rp["color"]}"/>')
        if rp.get("size"):
            props.append(f'<w:sz w:val="{rp["size"]}"/><w:szCs w:val="{rp["size"]}"/>')
        rpr = f"<w:rPr>{''.join(props)}</w:rPr>" if props else ""
        return f'<w:r>{rpr}<w:t xml:space="preserve">{escape(text)}</w:t></w:r>'

    def image(self, src, width_px):
        path = os.path.normpath(os.path.join(self.base, src))
        with Image.open(path) as im:
            w, h = im.size
        data = open(path, "rb").read()
        self.img_id += 1
        name = f"image{self.img_id}.png"
        rid = f"rIdImg{self.img_id}"
        self.media.append((name, data))
        self.rels.append((rid, "http://schemas.openxmlformats.org/officeDocument/2006/relationships/image", f"media/{name}"))
        cx = int(width_px * EMU_PX)
        cy = int(cx * h / w)
        i = self.img_id
        return (f'<w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0"><wp:extent cx="{cx}" cy="{cy}"/>'
                f'<wp:docPr id="{i}" name="Image {i}"/><wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect="1"/></wp:cNvGraphicFramePr>'
                f'<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic>'
                f'<pic:nvPicPr><pic:cNvPr id="{i}" name="{name}"/><pic:cNvPicPr/></pic:nvPicPr>'
                f'<pic:blipFill><a:blip r:embed="{rid}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>'
                f'<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="{cx}" cy="{cy}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>'
                f'</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r>')

    def inline(self, node, rp, max_img_px):
        """Concatène les runs des enfants inline d'un nœud."""
        out = []
        for c in node.children:
            if isinstance(c, str):
                t = re.sub(r"[ \t\r\n]+", " ", c)
                out.append(self.run(t, rp))
                continue
            r = dict(rp)
            st = c.style()
            if c.tag in ("b", "strong", "th"):
                r["b"] = True
            if c.tag in ("i", "em"):
                r["i"] = True
            if c.tag == "code":
                r.update(mono=True, color=rp.get("code_color", "8A3B12"), size=rp.get("code_size", 19))
            if "color" in st:
                r["color"] = st["color"].lstrip("#").upper()
            if st.get("font-style") == "italic":
                r["i"] = True
            if c.tag == "img":
                w = min(int(c.attrs.get("width", 600)), max_img_px)
                out.append(self.image(c.attrs["src"], w))
                continue
            if c.tag == "br":
                out.append("<w:r><w:br/></w:r>")
                continue
            out.append(self.inline(c, r, max_img_px))
        return "".join(out)

    # -------------------------------------------------- paragraphes
    def para(self, runs, style=None, align=None, shade=None, space_after=None, space_before=None, line=None,
             keep_next=False, num=None, page_break=False, indent=None, border=None):
        pp = []
        if style:
            pp.append(f'<w:pStyle w:val="{style}"/>')
        if keep_next:
            pp.append("<w:keepNext/>")
        if page_break:
            pp.append("<w:pageBreakBefore/>")
        if num:
            pp.append(f'<w:numPr><w:ilvl w:val="0"/><w:numId w:val="{num}"/></w:numPr>')
        if border:
            pp.append(f'<w:pBdr><w:bottom w:val="single" w:sz="{border[1]}" w:space="1" w:color="{border[0]}"/></w:pBdr>')
        if shade:
            pp.append(f'<w:shd w:val="clear" w:color="auto" w:fill="{shade}"/>')
        if space_after is not None or space_before is not None or line is not None:
            a = f' w:after="{space_after}"' if space_after is not None else ""
            b = f' w:before="{space_before}"' if space_before is not None else ""
            l = f' w:line="{line}" w:lineRule="auto"' if line is not None else ""
            pp.append(f"<w:spacing{b}{a}{l}/>")
        if indent:
            pp.append(f'<w:ind w:left="{indent}"/>')
        if align:
            pp.append(f'<w:jc w:val="{align}"/>')
        ppr = f"<w:pPr>{''.join(pp)}</w:pPr>" if pp else ""
        return f"<w:p>{ppr}{runs}</w:p>"

    def new_num(self, abstract):
        num_id = len(self.nums) + 1
        self.nums.append((num_id, abstract))
        return num_id

    # -------------------------------------------------- blocs
    def blocks(self, node, ctx):
        out = []
        for c in node.children:
            if isinstance(c, str):
                if c.strip():
                    out.append(self.para(self.run(c.strip(), ctx["rp"])))
                continue
            out.append(self.block(c, ctx))
        return "".join(out)

    def block(self, n, ctx):
        rp = ctx["rp"]
        cls = n.cls()
        st = n.style()
        if n.tag == "div":
            if "page-break-before" in (n.attrs.get("style") or ""):
                return self.para("", page_break=True, space_after=0)
            if cls == "cover":
                return self.blocks(n, dict(ctx, center=True))
            return self.blocks(n, ctx)
        if n.tag in ("h1", "h2", "h3"):
            return self.para(self.inline(n, rp, ctx["img"]), style={"h1": "Heading1", "h2": "Heading2", "h3": "Heading3"}[n.tag])
        if n.tag in ("ul", "ol"):
            num = self.new_num(0 if n.tag == "ul" else 1)
            return "".join(self.para(self.inline(li, rp, ctx["img"]), num=num, space_after=60)
                           for li in n.children if not isinstance(li, str) and li.tag == "li")
        if n.tag == "table":
            return self.table(n, ctx)
        if n.tag == "p":
            classes = set(cls.split())
            align = "center" if (ctx.get("center") or classes & {"img", "cap"}) else None
            ta = st.get("text-align")
            if ta in ("left", "right", "center"):
                align = {"left": "left", "right": "right", "center": "center"}[ta]
            r = dict(rp)
            kw = {}
            COVER = {"cv-inst": (dict(size=25, color="14243A"), dict(space_after=10), "left"),
                     "cv-inst2": (dict(size=21, color="4A5A72"), dict(space_after=0, space_before=30), "left"),
                     "cv-right": (dict(size=21, color="4A5A72"), dict(space_after=10), "right"),
                     "cv-lbl": (dict(size=26, b=True, color="3478F6"), dict(space_before=1500, space_after=60), None),
                     "cv-mod": (dict(size=24, color="4A5A72"), dict(space_after=500), None),
                     "cv-logo": ({}, dict(space_after=360, keep_next=True), None),
                     "cv-title": (dict(size=80, b=True, color="FFFFFF", font="Segoe UI"), dict(space_before=200, space_after=0), None),
                     "cv-sub": (dict(size=32, color="22C7B8"), dict(space_after=200), None),
                     "cv-desc": (dict(size=22, i=True, color="4A5A72"), dict(space_before=360, space_after=0), None),
                     "cv-name": (dict(size=24, b=True, color="14243A"), dict(space_after=20, space_before=40), None),
                     "cv-role": (dict(size=20, color="4A5A72"), dict(space_after=120), None),
                     "cv-date": (dict(size=24, color="14243A"), dict(space_before=700, space_after=0), None)}
            hit = [c for c in classes if c in COVER]
            if hit:
                rr, kk, al = COVER[hit[0]]
                r.update(rr); kw.update(kk)
                if al:
                    align = al
                return self.para(self.inline(n, r, ctx["img"]) or "", align=align, **kw)
            if "cv-rule" in classes:
                return self.para("", border=("3478F6", 24), space_before=160, space_after=0)
            if cls == "cl":
                r.update(mono=True, size=16, color="D4D4D4")
                kw = dict(space_after=0, line=228)
                if "background" in st:
                    kw["shade"] = st["background"].lstrip("#").upper()
            elif cls == "ch":
                r.update(size=17, color="9FB1C8", font="Segoe UI")
                kw = dict(space_after=60)
            elif cls == "cap":
                r.update(size=18, color="4A5A72")
                kw = dict(space_after=200)
            elif "img" in classes:
                kw = dict(space_after=40, keep_next=True)
            elif cls == "c1":
                r.update(size=22, color="4A5A72")
            elif cls == "ct":
                r.update(size=76, b=True, color="14243A", font="Segoe UI")
                kw = dict(space_before=2400)
            elif cls == "cs":
                r.update(size=34, color="22A06B")
            elif cls == "cd":
                r.update(size=26, color="3478F6")
                kw = dict(space_after=400)
            return self.para(self.inline(n, r, ctx["img"]) or "", align=align, **kw)
        # inline isolé
        return self.para(self.inline(n, rp, ctx["img"]))

    # -------------------------------------------------- tableaux
    def table(self, t, ctx):
        cls = t.cls()
        rows = [r for r in self.iter_rows(t)]
        cols = [c for c in self.walk(t) if not isinstance(c, str) and c.tag == "col"]
        ncols = max(sum(int(c.attrs.get("colspan", 1)) for c in r) for r in rows)
        total = CONTENT
        if t.attrs.get("width", "").endswith("%") and cls not in ("code",):
            total = int(CONTENT * int(t.attrs["width"][:-1]) / 100)
        if cols:
            widths = [int(total * float(c.attrs["width"].rstrip("%")) / 100) for c in cols]
        elif cls == "fiche":
            widths = [int(total * .22), total - int(total * .22)]
        else:
            widths = [total // ncols] * ncols
        widths[-1] = total - sum(widths[:-1])
        if cls == "code":
            borders = '<w:tblBorders><w:top w:val="single" w:sz="4" w:color="0D1520"/><w:left w:val="single" w:sz="4" w:color="0D1520"/>' \
                      '<w:bottom w:val="single" w:sz="4" w:color="0D1520"/><w:right w:val="single" w:sz="4" w:color="0D1520"/></w:tblBorders>'
        elif cls in ("pair", "cvhead", "cvband"):
            borders = '<w:tblBorders><w:top w:val="nil"/><w:left w:val="nil"/><w:bottom w:val="nil"/><w:right w:val="nil"/>' \
                      '<w:insideH w:val="nil"/><w:insideV w:val="nil"/></w:tblBorders>'
        else:
            c = "CFE0FB" if cls == "fiche" else "D5DCE6"
            borders = (f'<w:tblBorders><w:top w:val="single" w:sz="4" w:color="{c}"/><w:left w:val="single" w:sz="4" w:color="{c}"/>'
                       f'<w:bottom w:val="single" w:sz="4" w:color="{c}"/><w:right w:val="single" w:sz="4" w:color="{c}"/>'
                       f'<w:insideH w:val="single" w:sz="4" w:color="{c}"/><w:insideV w:val="single" w:sz="4" w:color="{c}"/></w:tblBorders>')
        jc = '<w:jc w:val="center"/>' if t.attrs.get("align") == "center" else ""
        mar = '<w:tblCellMar><w:top w:w="40" w:type="dxa"/><w:left w:w="110" w:type="dxa"/><w:bottom w:w="40" w:type="dxa"/><w:right w:w="110" w:type="dxa"/></w:tblCellMar>'
        if cls == "cvband":
            mar = '<w:tblCellMar><w:top w:w="200" w:type="dxa"/><w:left w:w="200" w:type="dxa"/><w:bottom w:w="200" w:type="dxa"/><w:right w:w="200" w:type="dxa"/></w:tblCellMar>'
        if cls == "code":
            mar = '<w:tblCellMar><w:top w:w="90" w:type="dxa"/><w:left w:w="150" w:type="dxa"/><w:bottom w:w="90" w:type="dxa"/><w:right w:w="150" w:type="dxa"/></w:tblCellMar>'
        grid = "".join(f'<w:gridCol w:w="{w}"/>' for w in widths)
        xml = [f'<w:tbl><w:tblPr><w:tblW w:w="{total}" w:type="dxa"/>{jc}{borders}<w:tblLayout w:type="fixed"/>{mar}</w:tblPr>'
               f'<w:tblGrid>{grid}</w:tblGrid>']
        for ri, r in enumerate(rows):
            header = any(c.tag == "th" for c in r)
            trpr = "<w:trPr><w:cantSplit/>" + ("<w:tblHeader/>" if header else "") + "</w:trPr>"
            xml.append(f"<w:tr>{trpr}")
            ci = 0
            for c in r:
                span = int(c.attrs.get("colspan", 1))
                w = sum(widths[ci:ci + span])
                ci += span
                ccls = c.cls()
                shade, rp = None, dict(ctx["rp"], size=19)
                if cls == "code":
                    shade, rp = "1E1E1E", dict(ctx["rp"])
                elif c.tag == "th":
                    shade, rp = "14243A", dict(rp, b=True, color="FFFFFF")
                elif ccls == "fh":
                    shade, rp = "3478F6", dict(rp, b=True, color="FFFFFF")
                elif ccls == "fk":
                    shade, rp = "EAF2FF", dict(rp, b=True, color="14243A")
                if cls == "t" or cls == "fiche":
                    rp["code_size"] = 17
                if "background" in c.style():
                    shade = c.style()["background"].lstrip("#").upper()
                valign = '<w:vAlign w:val="center"/>' if c.attrs.get("valign") == "middle" else ""
                tcpr = f'<w:tcW w:w="{w}" w:type="dxa"/>' + (f'<w:gridSpan w:val="{span}"/>' if span > 1 else "") + \
                       (f'<w:shd w:val="clear" w:color="auto" w:fill="{shade}"/>' if shade else "") + valign
                inner_ctx = dict(ctx, rp=rp, img=int((w - 220) / PX_DXA))
                has_block = any(not isinstance(x, str) and x.tag in ("p", "table", "ul", "ol", "div") for x in c.children)
                if has_block:
                    content = self.blocks(c, inner_ctx)
                else:
                    align = "center" if (c.style().get("text-align") == "center") else None
                    content = self.para(self.inline(c, rp, inner_ctx["img"]), space_after=0, align=align)
                if not content.endswith("</w:p>"):
                    content += "<w:p/>"
                xml.append(f"<w:tc><w:tcPr>{tcpr}</w:tcPr>{content}</w:tc>")
            xml.append("</w:tr>")
        xml.append("</w:tbl>")
        xml.append(self.para("", space_after=80))  # espace après le tableau
        return "".join(xml)

    def walk(self, n):
        for c in n.children:
            yield c
            if not isinstance(c, str):
                yield from self.walk(c)

    def iter_rows(self, t):
        for c in t.children:
            if isinstance(c, str):
                continue
            if c.tag == "tr":
                yield [x for x in c.children if not isinstance(x, str) and x.tag in ("td", "th")]
            elif c.tag in ("thead", "tbody", "tfoot"):
                yield from self.iter_rows(c)

    # -------------------------------------------------- paquet
    def save(self, body_xml, out):
        NS = ('xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" '
              'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" '
              'xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" '
              'xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" '
              'xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"')
        sect = (f'<w:sectPr><w:pgSz w:w="{PAGE_W}" w:h="16838"/><w:pgMar w:top="1020" w:right="{MARGIN}" w:bottom="1020" '
                f'w:left="{MARGIN}" w:header="600" w:footer="600" w:gutter="0"/></w:sectPr>')
        document = f'<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document {NS}><w:body>{body_xml}{sect}</w:body></w:document>'
        styles = STYLES
        abstract = ('<w:abstractNum w:abstractNumId="0"><w:multiLevelType w:val="singleLevel"/><w:lvl w:ilvl="0"><w:start w:val="1"/>'
                    '<w:numFmt w:val="bullet"/><w:lvlText w:val="•"/><w:lvlJc w:val="left"/><w:pPr><w:ind w:left="400" w:hanging="260"/></w:pPr>'
                    '<w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/></w:rPr></w:lvl></w:abstractNum>'
                    '<w:abstractNum w:abstractNumId="1"><w:multiLevelType w:val="singleLevel"/><w:lvl w:ilvl="0"><w:start w:val="1"/>'
                    '<w:numFmt w:val="decimal"/><w:lvlText w:val="%1."/><w:lvlJc w:val="left"/><w:pPr><w:ind w:left="400" w:hanging="300"/></w:pPr></w:lvl></w:abstractNum>')
        nums = "".join(f'<w:num w:numId="{i}"><w:abstractNumId w:val="{a}"/>'
                       f'<w:lvlOverride w:ilvl="0"><w:startOverride w:val="1"/></w:lvlOverride></w:num>' for i, a in self.nums)
        numbering = f'<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">{abstract}{nums}</w:numbering>'
        rels = [("rIdStyles", "http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles", "styles.xml"),
                ("rIdNum", "http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering", "numbering.xml")] + self.rels
        doc_rels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' + \
                   "".join(f'<Relationship Id="{i}" Type="{t}" Target="{g}"/>' for i, t, g in rels) + "</Relationships>"
        ctypes = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
                  '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
                  '<Default Extension="xml" ContentType="application/xml"/><Default Extension="png" ContentType="image/png"/>'
                  '<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>'
                  '<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>'
                  '<Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>'
                  '<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/></Types>')
        root_rels = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
                     '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>'
                     '<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/></Relationships>')
        core = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?><cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" '
                'xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">'
                '<dc:title>Compte rendu ParkSmart AI</dc:title><dc:creator>Amine Mefteh, Chedi Dammak, Mohamed Amine Amri</dc:creator>'
                '<dc:language>fr-FR</dc:language></cp:coreProperties>')
        with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
            z.writestr("[Content_Types].xml", ctypes)
            z.writestr("_rels/.rels", root_rels)
            z.writestr("docProps/core.xml", core)
            z.writestr("word/document.xml", document)
            z.writestr("word/styles.xml", styles)
            z.writestr("word/numbering.xml", numbering)
            z.writestr("word/_rels/document.xml.rels", doc_rels)
            for name, data in self.media:
                z.writestr(f"word/media/{name}", data)


def hstyle(sid, name, size, color, before, after, lvl, border=False):
    bd = '<w:pBdr><w:bottom w:val="single" w:sz="12" w:space="2" w:color="3478F6"/></w:pBdr>' if border else ""
    return (f'<w:style w:type="paragraph" w:styleId="{sid}"><w:name w:val="{name}"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/>'
            f'<w:qFormat/><w:pPr><w:keepNext/><w:keepLines/>{bd}<w:spacing w:before="{before}" w:after="{after}"/><w:outlineLvl w:val="{lvl}"/></w:pPr>'
            f'<w:rPr><w:rFonts w:ascii="Segoe UI" w:hAnsi="Segoe UI" w:cs="Segoe UI"/><w:b/><w:color w:val="{color}"/>'
            f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/></w:rPr></w:style>')


STYLES = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
          '<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:eastAsia="Calibri" w:cs="Calibri"/>'
          '<w:sz w:val="22"/><w:szCs w:val="22"/><w:color w:val="14243A"/><w:lang w:val="fr-FR"/></w:rPr></w:rPrDefault>'
          '<w:pPrDefault><w:pPr><w:spacing w:after="120" w:line="264" w:lineRule="auto"/></w:pPr></w:pPrDefault></w:docDefaults>'
          '<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/><w:qFormat/></w:style>'
          + hstyle("Heading1", "heading 1", 36, "14243A", 240, 160, 0, border=True)
          + hstyle("Heading2", "heading 2", 26, "3478F6", 240, 100, 1)
          + hstyle("Heading3", "heading 3", 23, "14243A", 160, 80, 2)
          + '<w:style w:type="table" w:default="1" w:styleId="TableNormal"><w:name w:val="Normal Table"/><w:tblPr><w:tblInd w:w="0" w:type="dxa"/>'
          '<w:tblCellMar><w:top w:w="0" w:type="dxa"/><w:left w:w="108" w:type="dxa"/><w:bottom w:w="0" w:type="dxa"/><w:right w:w="108" w:type="dxa"/></w:tblCellMar></w:tblPr></w:style>'
          '</w:styles>')


def convert(html_path, out_path):
    b = Builder()
    b.feed(open(html_path, encoding="utf-8").read())
    body = next(c for c in b.walk_all() if not isinstance(c, str) and c.tag == "body") if hasattr(b, "walk_all") else None
    # recherche du <body>
    stack = [b.root]
    while stack:
        n = stack.pop()
        if not isinstance(n, str) and n.tag == "body":
            body = n
            break
        if not isinstance(n, str):
            stack.extend(reversed(n.children))
    d = Docx(os.path.dirname(os.path.abspath(html_path)))
    xml = d.blocks(body, {"rp": {}, "img": int((CONTENT - 100) / PX_DXA)})
    d.save(xml, out_path)
    return len(d.media)


if __name__ == "__main__":
    n = convert(sys.argv[1], sys.argv[2])
    print("DOCX :", os.path.abspath(sys.argv[2]), "| images :", n)
