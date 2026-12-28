#!/usr/bin/env python3
"""Desktop export (makereel.py) ke rang: jaane-pehchane rang ke khaane alag-alag tarah ki file me rakh kar asli export, phir final.mp4 se naap.
    <Tools>/venv/bin/python scripts/colour_check.py            sab
    <Tools>/venv/bin/python scripts/colour_check.py photo mask sirf ye
Har pankti: ausat antar aur sabse bada antar (0..255). Ausat 3 se upar = gadbad."""
import json, os, shutil, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
import numpy as np
from PIL import Image
TOOLS = os.environ.get("VIDEOMAKER_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools")
D = tempfile.mkdtemp(prefix="colour_")
# 4 x 6 khaane: chamdi, laal, hara, neela, peela, surmai, gehre aur halke
C = np.array([(200, 60, 40), (60, 160, 70), (50, 80, 180), (225, 200, 70), (205, 160, 130), (150, 105, 80), (128, 128, 128), (40, 40, 44), (225, 225, 220), (120, 60, 130), (70, 150, 160), (230, 130, 60),
              (170, 60, 90), (90, 110, 60), (100, 140, 200), (180, 170, 150), (60, 45, 40), (200, 180, 210), (150, 40, 40), (40, 110, 90), (85, 85, 140), (240, 210, 180), (110, 90, 70), (170, 200, 120)], float).reshape(6, 4, 3)
picture = np.repeat(np.repeat(C, 214, 0)[:1280], 180, 1)[:1280].astype(np.uint8)
if picture.shape[0] < 1280: picture = np.vstack([picture, picture[-(1280 - picture.shape[0]):]])
png = f"{D}/a.png"; Image.fromarray(picture).save(png); Image.fromarray(picture).save(f"{D}/a.jpg", quality=97, subsampling=0)
def video(name, matrix, *tag):
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-loop", "1", "-t", "1.2", "-i", png, "-vf", f"scale=out_color_matrix={matrix}:out_range=tv,format=yuv420p,fps=30", "-c:v", "libx264", "-crf", "6", f"{D}/t.mp4"], check=True)
    # tag bitstream se bhi hatao / lagao
    bits = "h264_metadata=colour_primaries=%s:transfer_characteristics=%s:matrix_coefficients=%s" % (tag or ("2", "2", "2"))
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", f"{D}/t.mp4", "-c", "copy", "-bsf:v", bits, f"{D}/{name}"], check=True)
video("untagged.mp4", "bt709"); video("tag709.mp4", "bt709", "1", "1", "1"); video("tag601.mp4", "bt601", "6", "6", "6")

FILTERS = {"neonfire": (1.5, 1.22, .84, 1.06, 1.12, (.02, -.03, .05)), "crimson": (.6, 1.06, .5, .54, 1.18, (0, 0, 0)), "film": (.85, 1.03, 1, .94, .9, (.05, .045, .04))}
def look(name):   # app ka Filters.kt: gain * contrast x saturation, phir jod
    sat, r, g, b, k, up = FILTERS[name]; lum = np.array([.2126, .7152, .0722])
    m = np.diag([r * k, g * k, b * k]) @ ((1 - sat) * np.tile(lum, (3, 1)) + sat * np.eye(3)); mid = (1 - k) * .5
    return m, np.array(up) + mid
def scene(f, **k): return dict(dict(video=f"{D}/{f}", start=0.0, speed=1.0, motion="none", duration=1.0, lines=[], volume=0.0), **k)
def lit(f, name, **k):
    m, a = look(name); return scene(f, filter=name, look=dict(matrix=m.reshape(-1).tolist(), add=a.tolist(), black=0, white=1, contrast=1), **k)
def want(name): m, a = look(name); return np.clip(C / 255 @ m.T + a, 0, 1) * 255

MASK = dict(points=[[-1, -1], [1, -1], [1, 1], [-1, 1]], x=.5, y=.5, w=.95, h=.95, turn=0, feather=0.0, reverse=False, strength=1.0, opacity=1.0, alpha=1.0, expand=0.0)   # app ka `shapeFields`: chaukor
FULL = {"kinds": [(r, c) for r in range(6) for c in range(4)]}["kinds"]
def tests():
    for f in ("a.png", "a.jpg", "untagged.mp4", "tag709.mp4", "tag601.mp4"):
        yield f"photo saada {f}" if f[1] == "." else f"video saada {f}", dict(scenes=[scene(f)]), C, FULL, None
        for n in FILTERS: yield (f"photo {n} {f}" if f[1] == "." else f"video {n} {f}"), dict(scenes=[lit(f, n)]), want(n), FULL, None
    for f in ("a.jpg", "untagged.mp4", "tag601.mp4"):
        # overlay poore frame par: neeche kaala, upar wahi tasveer
        yield f"overlay saada {f}", dict(scenes=[scene("a.png")], overlays=[dict(image=f"{D}/{f}", start=0.0, duration=1.0, x=.5, y=.5, width=1.0, volume=0.0, total=1.2)]), C, FULL, None
        m, a = look("neonfire"); L = dict(matrix=m.reshape(-1).tolist(), add=a.tolist(), black=0, white=1, contrast=1)
        yield f"overlay neonfire {f}", dict(scenes=[scene("a.png")], overlays=[dict(image=f"{D}/{f}", start=0.0, duration=1.0, x=.5, y=.5, width=1.0, volume=0.0, total=1.2, filter="neonfire", look=L)]), want("neonfire"), FULL, None
        # background: clip aadhi, kinare par rang
        yield f"canvas rang {f}", dict(canvas="#C83C28", scenes=[scene(f, zoom=.5)]), np.array([[[200., 60., 40.]]]), None, [(.1, .1), (.9, .9)]
        yield f"canvas tasveer {f}", dict(canvas=f"img:{D}/red.png", scenes=[scene(f, zoom=.5)]), np.array([[[200., 60., 40.]]]), None, [(.1, .1), (.9, .9)]
        yield f"naya effect {f}", dict(scenes=[scene(f)], fx=[dict(id="slashreveal", start=0.0, duration=1.0, strength=0.0, all=False)]), C, FULL, None
        yield f"animation ke baad {f}", dict(scenes=[scene(f, animIn="fold", animSeconds=.3)]), C, FULL, None
        # mask: beech ka gola clip, bahar kaala (beech ke khaane hi naapo)
        yield f"mask {f}", dict(scenes=[scene(f, maskShape=MASK)]), C, [(2, 1), (2, 2), (3, 1), (3, 2)], None
        yield f"mask neonfire {f}", dict(scenes=[lit(f, "neonfire", maskShape=MASK)]), want("neonfire"), [(2, 1), (2, 2), (3, 1), (3, 2)], None
        # animation / keyframe ke saath khiski clip (`moved_fit`) aur Curves: dono ka rasta alag hai
        yield f"khiski aur chalti {f}", dict(canvas="#C83C28", scenes=[lit(f, "neonfire", zoom=.999, animIn="fade", animSeconds=.2)]), want("neonfire"), FULL, None
        line = [i / 16 for i in range(17)]
        yield f"curves seedhe {f}", dict(scenes=[scene(f, gradeCurves=[line, line, line])]), C, FULL, None
        # transition ke theek baad ka hissa aur ghulte waqt (dono clip ek jaisi, isliye rang wahi rahna chahiye)
        yield f"transition {f}", dict(scenes=[scene(f), scene("a.png", transition="dissolve", transitionSeconds=1.0)]), C, FULL, "1.0"
    yield "text ka safed aur laal", dict(scenes=[scene("black.png")], words=[dict(text="\u2588\u2588\u2588", color="#C83C28", anim="none", size=300, look="p=0.5:0.5", start=0.0, duration=1.0, lane=0)]), np.array([[[200., 60., 40.]]]), None, "BIG"
Image.new("RGB", (720, 1280), (200, 60, 40)).save(f"{D}/red.png"); Image.new("RGB", (720, 1280)).save(f"{D}/black.png")

def run(k, item):
    name, reel, target, cells, extra = item; d = f"{D}/{k}"; os.makedirs(d)
    json.dump(dict(dict(format="9:16", raw=None, music=None), **reel), open(f"{d}/reel.json", "w"))
    p = subprocess.run([sys.executable, f"{TOOLS}/makereel.py", "reel.json"], cwd=d, capture_output=True, text=True)
    if not os.path.exists(f"{d}/final.mp4"): return name, None, (p.stdout + p.stderr)[-300:]
    at = extra if extra == "1.0" else "0.5"
    space = subprocess.run(["ffprobe", "-v", "error", "-select_streams", "v", "-show_entries", "stream=color_space", "-of", "csv=p=0", f"{d}/final.mp4"], capture_output=True, text=True).stdout.strip()
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", at, "-i", f"{d}/final.mp4", "-frames:v", "1", "-vf", "scale=in_color_matrix=bt709:in_range=tv:flags=accurate_rnd+full_chroma_int,format=rgb24", "-f", "rawvideo", "-"], capture_output=True).stdout
    v = np.frombuffer(raw, np.uint8).reshape(1920, 1080, 3).astype(float); box = lambda y, x: v[int(y) - 12:int(y) + 12, int(x) - 12:int(x) + 12].reshape(-1, 3).mean(0)
    if cells: got = np.array([box((r * 214 + 107) * 1.5, (c * 180 + 90) * 1.5) for r, c in cells if r < 5]); exp = np.array([target[r, c] for r, c in cells if r < 5])
    elif extra == "BIG": got = np.array([box(960, 540)]); exp = target[0]
    else: got = np.array([box(y * 1920, x * 1080) for y, x in extra]); exp = np.repeat(target[0], len(extra), 0)
    e = abs(got - exp); return name, (e.mean(), e.max()), space

if __name__ == "__main__":
    items = [t for t in tests() if len(sys.argv) < 2 or any(a in t[0] for a in sys.argv[1:])]; bad = 0
    with ThreadPoolExecutor(4) as pool:
        for name, e, note in pool.map(lambda x: run(*x), enumerate(items)):
            wrong = e is None or e[0] > 3; bad += wrong
            print(f"{'GALAT' if wrong else 'theek'}  {name:34} " + (f"ausat {e[0]:5.1f}  sabse bada {e[1]:5.1f}  [{note}]" if e else note))
    shutil.rmtree(D, ignore_errors=True); print("SAB THEEK" if not bad else f"{bad} GALAT"); sys.exit(bool(bad))
