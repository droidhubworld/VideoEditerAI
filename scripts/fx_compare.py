#!/usr/bin/env python3
"""Naye effects: app ke preview (FxShaderTest ke frame) aur desktop export (makereel.py) ka milaan.
Pehle: bash scripts/check.sh FxShaderTest       Phir: python3 scripts/fx_compare.py [id ...]
Pillow aur numpy chahiye. Daane pixel-pixel nahi milte (ganit ki baareeki alag), isliye 8x8 ausat aur failaav (std) dono dekhte hain."""
import os, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
import numpy as np
from PIL import Image, ImageDraw
TOOLS = os.environ.get("VIDEOMAKER_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools")
sys.path.insert(0, TOOLS); sys.argv, ids = sys.argv[:1], sys.argv[1:]
import makereel as m
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../timeline/build/shots/fxcmp")
if ids == ["joins"]:   # naye transition (`Transitions.MORE`): purana neela, naya narangi
    def join(i):
        gaps = []
        for p in (.2, .45, .6, .8):
            n = 1000   # P = 1 - n/ginti: theek is pal ka frame
            raw = subprocess.run(["ffmpeg", "-v", "error", "-f", "lavfi", "-i", "color=c=0x3050B0:s=270x480:r=100:d=1.2,format=yuv444p", "-f", "lavfi", "-i", "color=c=0xE08030:s=270x480:r=100:d=1.2,format=yuv444p",
                "-filter_complex", f"[0:v][1:v]xfade=transition={m.XFADE[i]}:duration=1:offset=0,trim=start_frame={round(p * 100)}:end_frame={round(p * 100) + 1},setpts=0", "-frames:v", "1", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], capture_output=True)
            x = np.frombuffer(raw.stdout, np.uint8)
            if x.size != 270 * 480 * 3: return i, [999], raw.stderr[-300:]
            gaps.append(abs(x.reshape(480, 270, 3).astype(int) - np.array(Image.open(f"{D}/../joins/{i}-{p}.png").convert("RGB"))).mean())
        return i, gaps, b""
    for i, gaps, err in ThreadPoolExecutor(6).map(join, m.JOINS):
        print(f"{i:14}", *(f"{g:5.1f}" for g in gaps), "  <-- dekho" if max(gaps) > 5 else "", err.decode())
    sys.exit()
if ids == ["stroke"]:   # kati cheez ki lakeer (`CutStroke`): poora ffmpeg wala raasta, hare peechhe par
    S = D + "/../stroke"; box = tempfile.mkdtemp(); Image.open(S + "/mask.png").save(box + "/00000.png")
    def line(job):
        kind, size = job; st = (kind, "2d8cff", size, 90); out, _, (w, h) = m.stroke_masks((box, 0, (216, 384)), 0, st)
        raw = subprocess.run(["ffmpeg", "-v", "error", "-f", "lavfi", "-i", f"color=c=0x8A4B2D:s={w}x{h}:r=30:d=0.1", "-i", out + "/00000.png", "-f", "lavfi", "-i", f"color=c=0x00FF00:s={w}x{h}:r=30:d=0.1", "-filter_complex",
            f"[0:v]format=gbrp,split[a][b];[b]{m.ink_filter(st)}[i];[1:v]split[n1][n2];[n1]format=rgba,extractplanes=r,format=gbrp[f];[i][a][f]maskedmerge[s];[n2]alphaextract,format=gray[t];[s][t]alphamerge[c];[2:v]format=gbrp[g];[g][c]overlay=format=gbrp,format=rgb24",
            "-frames:v", "1", "-f", "rawvideo", "-"], capture_output=True)
        x = np.frombuffer(raw.stdout, np.uint8)
        if x.size != w * h * 3: return job, 999, raw.stderr[-300:]
        g = Image.new("RGBA", (w, h), (0, 255, 0, 255)); g.alpha_composite(Image.open(f"{S}/{kind}-{size}.png").convert("RGBA")); a = np.array(g.convert("RGB")).astype(int); x = x.reshape(h, w, 3)
        Image.fromarray(np.hstack([a.astype(np.uint8), x])).save(f"{S}/vs-{kind}-{size}.png"); return job, abs(a - x).mean(), b""
    for (kind, size), g, err in ThreadPoolExecutor(4).map(line, [(k, z) for k in ("straight", "solid", "offset", "dotted") for z in (20, 70)]): print(f"{kind:9}{size:4} {g:5.2f}", "  <-- dekho" if g > 2 else "", err.decode())
    sys.exit()
if ids == ["color"]:   # naye filter, Clarity, Brilliance, HSL. `look` = app jo reel.json me likhta hai (PhoneColorTest `color/looks.json`)
    import json
    C = D + "/../color"; looks = json.load(open(C + "/looks.json")); work = tempfile.mkdtemp()
    def shade(n):
        sc = {"look": looks[n], "_size": (270, 480)}; lut = m.hsl_filter(sc, work)
        f = (m.look_filter(sc, part="tone") + lut + m.look_filter(sc, part="end")) if lut else m.look_filter(sc)
        raw = subprocess.run(["ffmpeg", "-v", "error", "-i", D + "/plain.png", "-vf", f + "format=rgb24", "-frames:v", "1", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], capture_output=True)
        x = np.frombuffer(raw.stdout, np.uint8)
        if x.size != 270 * 480 * 3: return n, 999, raw.stderr[-300:]
        return n, abs(x.reshape(480, 270, 3).astype(int) - np.array(Image.open(f"{C}/{n}.png").convert("RGB"))).mean(), b""
    for n, g, err in ThreadPoolExecutor(6).map(shade, looks): print(f"{n:12}{g:6.1f}", "  <-- dekho" if g > 4 else "", err.decode())
    sys.exit()
if ids == ["opening"]:   # ab `scripts/fx_extra_compare.py` me
    sys.exit("opening: scripts/fx_extra_compare.py chalao")
ids = ids or m.FX[19:]
SHOTS = [(33, 1.0), (300, 1.0), (700, 1.0), (1100, .5)]
tmp = tempfile.mkdtemp()

def one(job):
    i, ms, k = job
    out = f"{tmp}/{i}-{ms}.png"
    # ek hi frame, theek usi pal ka, export wale asli naap (1080x1920) par; phir test wale naap me
    vf = f"scale=1080:1920:flags=neighbor,format=yuv420p,settb=1/90000,setpts={ms / 1000:.4f}/TB,{m.effect_filter(i, 0.0, k, ms / 1000)}format=rgb24"
    r = subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", f"{D}/plain.png", "-filter_complex", vf, "-frames:v", "1", out], capture_output=True, text=True)
    if r.returncode or not os.path.exists(out): return i, ms, None, r.stderr[-400:]
    a, b = (np.asarray(Image.open(p).convert("RGB").resize((270, 480), Image.BOX), dtype=float) for p in (f"{D}/{i}-{ms}-{k}.png", out))
    cell = lambda x: x[:480, :264].reshape(60, 8, 33, 8, 3).mean((1, 3))
    return i, ms, (abs(cell(a) - cell(b)).mean(), abs(a.mean() - b.mean()), a.std() - b.std()), ""

with ThreadPoolExecutor(6) as e: rows = list(e.map(one, [(i, *s) for i in ids for s in SHOTS]))
bad = 0
for i in ids:
    mine = [r for r in rows if r[0] == i]
    if any(r[2] is None for r in mine): bad += 1; print(f"{i:13} FAIL {next(r[3] for r in mine if r[2] is None)}"); continue
    worst = max(r[2][0] for r in mine); bad += worst > 6
    print(f"{i:13} farq(8x8) {' '.join(f'{r[2][0]:5.1f}' for r in mine)}   ujala {max(r[2][1] for r in mine):4.1f}   failaav {max((r[2][2] for r in mine), key=abs):+5.1f}{'   <-- dekho' if worst > 6 else ''}")
w = Image.new("RGB", (len(ids) * 139 + 4, 2 * 494), "white")
for x, i in enumerate(ids):
    for y, p in enumerate((f"{D}/{i}-700-1.0.png", f"{tmp}/{i}-700.png")):
        if os.path.exists(p): w.paste(Image.open(p).convert("RGB").resize((135, 240)).resize((135, 240)), (x * 139 + 4, y * 250 + 14)); ImageDraw.Draw(w).text((x * 139 + 6, y * 250 + 2), i, fill="black")
w.crop((0, 0, w.width, 510)).save(f"{D}/_compare.png"); print("tasveer:", os.path.normpath(f"{D}/_compare.png")); sys.exit(bool(bad))
