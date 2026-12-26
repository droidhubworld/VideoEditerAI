#!/usr/bin/env python3
"""Testing doc banata hai:  python3 docs/testing/build.py [shots folder ...]
source/mobile.txt, source/desktop.txt = points; source/hinglish.txt = Hindi shabd -> Roman; source/page.html = page ka dhaancha.
Tasveeren: timeline/build/shots aur app/shared/build/shots (scripts/check.sh se banti hain); na milein to purani img/ rehti hai."""
import json, re, sys
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent; SRC = HERE / "source"; IMG = HERE / "img"; ROOT = HERE.parents[1]
SHOTS = [Path(a) for a in sys.argv[1:]] or [ROOT / "timeline/build/shots", ROOT / "app/shared/build/shots"]
ROMAN = dict(l.split(" ", 1) for l in (SRC / "hinglish.txt").read_text("utf-8").splitlines() if l)
WORD = re.compile(r"[\u0900-\u0963\u0970-\u097f]+(?:-[\u0900-\u097f]+)*")
missing, used = set(), {}

def roman(hi):
    def one(m):
        w = m.group(0)
        if w not in ROMAN: missing.add(w)
        r = ROMAN.get(w, w)
        before = hi[:m.start()].rstrip()
        return r[:1].upper() + r[1:] if not before or before[-1] in "।." else r
    return WORD.sub(one, hi).replace("।", ".")

def three(en, hi): return [en.strip(), hi.strip(), roman(hi.strip())]
def pair(t): en, hi = t.split("||"); return three(en, hi)

def picture(t):
    """`naam` ya `naam:x,y,w,h` -> [file, W, H, x, y, w, h]"""
    name, _, box = t.partition(":")
    if name not in used:
        out = IMG / f"{name}.webp"; src = next((d / f"{name}.png" for d in SHOTS if (d / f"{name}.png").exists()), None)
        if src: Image.open(src).convert("RGB").save(out, quality=82, method=5)
        elif not out.exists(): sys.exit(f"tasveer nahi mili: {name}")
        used[name] = Image.open(out).size
    W, H = used[name]; x, y, w, h = map(int, box.split(",")) if box else (0, 0, W, H)
    if x < 0 or y < 0 or x + w > W or y + h > H: sys.exit(f"{t}: tasveer {W}x{H} ke bahar")
    return [name, W, H, x, y, w, h]

def load(plat):
    groups = []
    for n, l in enumerate((SRC / f"{plat}.txt").read_text("utf-8").splitlines(), 1):
        if not l.strip(): continue
        kind, rest = l.split(" ", 1)
        if kind == "#":
            head, en, hi = rest.split("|"); _, key, icon, color = head.split()
            groups.append(dict(id=f"{plat}.{key}", icon=icon, color=color, title=three(en, hi), tests=[]))
        elif kind == "##":
            key, en, hi, *more = [p.strip() for p in rest.split(" | ")]
            t = dict(id=f"{plat}.{key}", title=three(en, hi), steps=[], see=[], options=[], soon=[], new="new" in more)
            for m in more:
                if m[:3] == "at=": t["at"] = picture(m[3:])
                if m[:5] == "open=": t["open"] = picture(m[5:])
            groups[-1]["tests"].append(t)
        else:
            t = groups[-1]["tests"][-1]
            if kind == "W": t["where"] = pair(rest)
            elif kind == "S": t["steps"].append(pair(rest))
            elif kind in "PTLRBX": t["see"].append(["V" if rest.startswith("The phone vibrates") else kind, *pair(rest)])
            elif kind == "O": t["options"] = [o.strip() for o in rest.split(",")]
            elif kind == "C": t["soon"] = [o.strip() for o in rest.split(",")]
            else: sys.exit(f"{plat}.txt:{n}: {l}")
    return groups

def screens(plat):
    """source/map-*.txt = screen ka naksha. "# key | EN | HI | tasveer[:hissa] | point,point", "> kaise kholein",
    "x,y,w,h | naam | kism | kaam → kya hoga || काम → क्या होगा". Kism: a hissa, g samooh, i button, s slider, t chalu/band, v sirf dikhta hai."""
    out = []; wrong = []
    for n, l in enumerate((SRC / f"map-{plat}.txt").read_text("utf-8").splitlines(), 1):
        if not l.strip(): continue
        try:
            if l[:2] == "# ":
                key, en, hi, pic, tests = [p.strip() for p in l[2:].split(" | ")]
                out.append(dict(id=f"map.{plat}.{key}", title=three(en, hi), pic=picture(pic), tests=[f"{plat}.{t}" for t in tests.split(",")], items=[]))
            elif l[:2] == "> ": out[-1]["how"] = pair(l[2:])
            else:
                box, name, kind, text = [p.strip() for p in l.split(" | ")]
                (use, does) = zip(*[[p.strip() for p in t.split(" → ", 1)] for t in text.split("||")])
                x, y, w, h = picture(out[-1]["pic"][0] + ":" + box)[3:]
                _, _, _, X, Y, W, H = out[-1]["pic"]
                assert kind in list("agistv") and x >= X and y >= Y and x + w <= X + W and y + h <= Y + H, "dabba hisse ke bahar"
                out[-1]["items"].append(dict(box=[x, y, w, h], name=name, kind=kind, use=three(*use), does=three(*does)))
        except (Exception, SystemExit) as e: wrong.append(f"map-{plat}.txt:{n}: {e}: {l[:60]}")
    if wrong: sys.exit("\n".join(wrong))
    return out

IMG.mkdir(exist_ok=True)
data = {p: load(p) for p in ("mobile", "desktop")}
ids = [t["id"] for gs in data.values() for g in gs for t in g["tests"]]
assert len(ids) == len(set(ids)), "do point ki id ek hai"
maps = {p: screens(p) for p in ("mobile", "desktop")}
lost = {t for ms in maps.values() for m in ms for t in m["tests"]} - set(ids)
if lost: sys.exit("naksha me aise point nahi: " + " ".join(sorted(lost)))
if missing: sys.exit("hinglish.txt me nahi: " + " ".join(sorted(missing)))
for f in IMG.glob("*.webp"):
    if f.stem not in used: f.unlink()
(HERE / "index.html").write_text((SRC / "page.html").read_text("utf-8").replace("/*DATA*/", json.dumps(data, ensure_ascii=False, separators=(",", ":"))).replace("/*MAPS*/", json.dumps(maps, ensure_ascii=False, separators=(",", ":"))), "utf-8")
print({p: f"{len(gs)} group, {sum(len(g['tests']) for g in gs)} point" for p, gs in data.items()}, len(used), "tasveer", {p: f"{len(m)} screen, {sum(len(s['items']) for s in m)} cheez" for p, m in maps.items()})


from io import BytesIO
import shutil, subprocess
from docx import Document
from docx.shared import Inches
from docx.oxml.ns import qn
from PIL import ImageDraw, ImageFont

FONT_NAME = "Noto Sans Devanagari"  # Mac Word/Pages ke liye "Kohinoor Devanagari" bhi rakh sakte hain
PARTS = 3  # 3 files banengi (~50 page each jab total ~147 page ho)

KIND_HI = {
    "a": "हिस्सा",
    "g": "समूह",
    "i": "Button",
    "s": "Slider",
    "t": "चालू / बंद",
    "v": "सिर्फ़ दिखता है",
}

def set_font(obj, name=FONT_NAME):
    obj.font.name = name
    rfonts = obj._element.get_or_add_rPr().get_or_add_rFonts()
    for attr in ("w:ascii", "w:hAnsi", "w:cs", "w:eastAsia"):
        rfonts.set(qn(attr), name)

def pic_height_in(pic, max_w=5.5, max_h=5.2):
    _, _, _, _, _, w, h = pic
    return h * min(max_w / w, max_h / h)

def crop_png(pic, items=None):
    name, W, H, X, Y, w, h = pic
    im = Image.open(IMG / f"{name}.webp").convert("RGB").crop((X, Y, X + w, Y + h))
    if items:
        draw = ImageDraw.Draw(im)
        try:
            font = ImageFont.truetype("DejaVuSans-Bold.ttf", max(14, min(w, h) // 28))
        except OSError:
            font = ImageFont.load_default()
        for i, it in enumerate(items, 1):
            bx, by, bw, bh = it["box"]
            x0, y0 = max(0, bx - X), max(0, by - Y)
            x1, y1 = min(w - 1, bx - X + bw), min(h - 1, by - Y + bh)
            draw.rectangle([x0, y0, x1, y1], outline="#E11D48", width=3)
            label = str(i)
            tb = draw.textbbox((0, 0), label, font=font)
            tw, th = tb[2] - tb[0], tb[3] - tb[1]
            s = max(tw, th) + 8
            draw.rectangle([x0, y0, min(w - 1, x0 + s), min(h - 1, y0 + s)], fill="#E11D48")
            draw.text((x0 + (s - tw) // 2 - tb[0], y0 + (s - th) // 2 - tb[1]), label, fill="white", font=font)
    buf = BytesIO()
    im.save(buf, format="PNG")
    buf.seek(0)
    return buf, w, h

def add_pic(doc, pic, items=None, max_w=5.5, max_h=5.2):
    buf, w, h = crop_png(pic, items)
    scale = min(max_w / w, max_h / h)
    doc.add_picture(buf, width=Inches(w * scale))

def collect_units(plat):
    """Har screen map aur test point ko (kind, payload, andazan height inches mein) banata hai."""
    units = []
    for n, s in enumerate(maps[plat], 1):
        weight = 1.2 + pic_height_in(s["pic"], 5.5, 5.2) + 0.35 + len(s["items"]) * 0.48
        units.append(("map", (n, s), weight))
    for g in data[plat]:
        for gi, t in enumerate(g["tests"]):
            weight = (0.6 if gi == 0 else 0.0) + 0.7
            if "at" in t:
                weight += pic_height_in(t["at"], 4.0, 3.8) + 0.35
            if "open" in t:
                weight += pic_height_in(t["open"], 4.0, 3.8) + 0.35
            weight += (len(t["steps"]) + len(t["see"])) * 0.32
            weight += (0.35 if t["options"] else 0.0) + (0.35 if t["soon"] else 0.0) + 0.25
            units.append(("test", (g["title"], t), weight))
    return units

def split_balanced(units, parts=PARTS):
    if parts <= 1 or len(units) <= parts:
        return [[u] for u in units] if parts > 1 else [units]
    total = sum(w for _, _, w in units)
    chunks, cur, cur_w, used_w = [], [], 0.0, 0.0
    for idx, item in enumerate(units):
        rem_items = len(units) - idx
        rem_parts = parts - len(chunks)
        target = (total - used_w) / rem_parts
        if cur and rem_parts > 1 and (cur_w + item[2] / 2 > target or rem_items == rem_parts):
            chunks.append(cur)
            used_w += cur_w
            cur, cur_w = [], 0.0
        cur.append(item)
        cur_w += item[2]
    if cur:
        chunks.append(cur)
    return chunks

def write_doc(plat, lang=1, parts=PARTS):  # 0 = English, 1 = Hindi, 2 = Hinglish
    for old in HERE.glob(f"testing-{plat}-part*.docx"):
        old.unlink()

    units = collect_units(plat)
    total_w = sum(w for _, _, w in units) or 1.0
    chunks = split_balanced(units, parts)

    for pi, chunk in enumerate(chunks, 1):
        doc = Document()
        for st_name in ("Normal", "Title", "Heading 1", "Heading 2", "Heading 3"):
            set_font(doc.styles[st_name])

        suffix = f" (Part {pi}/{len(chunks)})" if len(chunks) > 1 else ""
        doc.add_heading(f"JugnuClip Testing Guide ({plat.title()}){suffix}", level=0)

        has_map = False
        started_tests = False
        last_group = None

        for kind, payload, _ in chunk:
            if kind == "map":
                n, s = payload
                has_map = True
                doc.add_heading(f"{n}. {s['title'][lang]}", level=1)
                if "how" in s:
                    doc.add_paragraph(s["how"][lang])
                add_pic(doc, s["pic"], s["items"])

                tbl = doc.add_table(rows=1, cols=4)
                tbl.style = "Table Grid"
                for i, htxt in enumerate(("#", "नाम", "किस्म", "काम → कैसे चलेगा")):
                    run = tbl.rows[0].cells[i].paragraphs[0].add_run(htxt)
                    run.bold = True
                    set_font(run)
                for idx, it in enumerate(s["items"], 1):
                    row = tbl.add_row().cells
                    vals = (str(idx), it["name"], KIND_HI[it["kind"]], f"{it['use'][lang]} → {it['does'][lang]}")
                    for ci, val in enumerate(vals):
                        run = row[ci].paragraphs[0].add_run(val)
                        set_font(run)
            else:
                g_titles, t = payload
                if not started_tests:
                    if has_map:
                        doc.add_page_break()
                    doc.add_heading("Test Points", level=1)
                    started_tests = True
                g_name = g_titles[lang]
                if g_name != last_group:
                    doc.add_heading(g_name, level=2)
                    last_group = g_name

                doc.add_heading(t["title"][lang], level=3)
                if "where" in t:
                    doc.add_paragraph(f"कहाँ: {t['where'][lang]}")
                for key, lbl in (("at", "पहले:"), ("open", "खुलने पर:")):
                    if key in t:
                        doc.add_paragraph(lbl)
                        add_pic(doc, t[key], max_w=4.0, max_h=3.8)
                for idx, st in enumerate(t["steps"], 1):
                    doc.add_paragraph(f"{idx}. {st[lang]}")
                for se in t["see"]:
                    doc.add_paragraph(f"✓ {se[lang + 1]}")
                if t["options"]:
                    doc.add_paragraph("Options: " + ", ".join(t["options"]))
                if t["soon"]:
                    doc.add_paragraph("जल्द आ रहा है: " + ", ".join(t["soon"]))

        part_w = sum(w for _, _, w in chunk)
        pct = round(part_w * 100 / total_w)
        out_docx = HERE / f"testing-{plat}-part{pi}.docx"
        doc.save(out_docx)
        print(f"saved: {out_docx.name} ({len(chunk)} item, ~{pct}%)")

        if shutil.which("soffice"):
            subprocess.run(
                ["soffice", "--headless", "--convert-to", "doc", str(out_docx), "--outdir", str(HERE)],
                check=True,
            )

for p in ("mobile", "desktop"):
    write_doc(p, lang=1, parts=PARTS)