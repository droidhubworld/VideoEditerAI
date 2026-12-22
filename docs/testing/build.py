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
