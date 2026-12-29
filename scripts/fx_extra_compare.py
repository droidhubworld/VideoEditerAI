#!/usr/bin/env python3
"""`Effects.EXTRA`: app ke preview shader ke frame (FxShaderTest, build/shots/fxcmp) aur makereel.py ke numba code ka milaan.
Pehle: bash scripts/check.sh FxShaderTest     Phir: <Tools>/venv/bin/python scripts/fx_extra_compare.py [frames ka folder]"""
import os, sys
TOOLS = os.environ.get("VIDEOMAKER_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools")
PART = [int(v) for v in sys.argv[2].split("/")] if len(sys.argv) > 2 else [0, 1]   # "1/3" = teen me se doosra hissa (saath-saath chalane ko)
D = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "../timeline/build/shots/fxcmp")
sys.path.insert(0, TOOLS); sys.argv = sys.argv[:1]
import numpy as np
from PIL import Image
import makereel as m
img = lambda n: np.asarray(Image.open(os.path.join(D, n)).convert("RGB"))
plain, engine, bad = img("plain.png"), m.extra_engine(), []
out = np.empty_like(plain); plain = np.ascontiguousarray(plain)
for k, name in enumerate(m.EXTRA):
    if k % PART[1] != PART[0]: continue
    worst = 0
    for ms, mix in ((33, "1.0"), (300, "1.0"), (700, "1.0"), (1100, "0.5")):
        engine(plain, out, 120.0 + k, ms / 1000, float(mix))
        app = img(f"{name}-{ms}-{mix}.png")[:480, :270]
        small = lambda v: v[:480, :264].reshape(60, 8, 33, 8, 3).mean((1, 3))
        worst = max(worst, abs(small(app.astype(float)) - small(out.astype(float))).mean())
    if worst > 2: bad.append((name, round(worst, 2)))
    print(f"{name:14} {worst:.2f}")
def more(folder, names, engine, first, times, args, picture=None):
    """Animation aur transition ke frame bhi (`openingEndsAtThePlainPicture`, `blurJoins`)."""
    root = os.path.join(D, "..", folder)
    for k, name in enumerate(names if os.path.isdir(root) else []):
        if k % PART[1] != PART[0]: continue
        worst = 0
        for p in times:
            feed = plain if picture is None else picture; got = np.empty_like(feed); engine(feed, got, first + k, *args(p))
            if picture is not None: got = got[:, :, :3]   # kaale par = guna wala rang hi
            app = np.asarray(Image.open(os.path.join(root, f"{name}-{p}.png")).convert("RGB")).astype(float)
            small = lambda v: v[:480, :264].reshape(60, 8, 33, 8, 3).mean((1, 3))
            worst = max(worst, abs(small(app) - small(got.astype(float))).mean())
        if worst > 2: bad.append((name, round(worst, 2)))
        print(f"{name:14} {worst:.2f}")
full = np.dstack([plain, np.full(plain.shape[:2], 255, np.uint8)]).copy(); more("opening", m.OPENING, (lambda i, o_, k_, *a: m.anim_run(m.OPENING[int(k_)], i, o_, *a)), 0, (0.25, 0.5, 0.75), lambda p: (p * 1.2, p), full)
# paardarshi tasveer (gol kati hui): rang aur kinara dono
yy, xx = np.mgrid[0:plain.shape[0], 0:plain.shape[1]]; hole = np.clip((110 - np.hypot(xx + .5 - 135, yy + .5 - 240)) + .5, 0, 1)
cut = np.dstack([(plain * hole[..., None] + .5).astype(np.uint8), (hole * 255 + .5).astype(np.uint8)]).copy(); more("openingcut", m.OPENING, (lambda i, o_, k_, *a: m.anim_run(m.OPENING[int(k_)], i, o_, *a)), 0, (0.5,), lambda p: (p * 1.2, p), cut)
more("joinfx", m.JOIN_FX, engine, 160.0, (0.2, 0.5, 0.8), lambda p: (p, 1.0))
print("SAB MILTE HAIN" if not bad else f"ALAG: {bad}"); sys.exit(bool(bad))
