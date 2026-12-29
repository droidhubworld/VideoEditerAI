#!/usr/bin/env python3
"""Naye transitions (`JoinPro.LIST`), ek-ek: app ke preview shader ke frame (JoinShaderTest, build/shots/join) aur makereel.py ke numba code ka milaan.
Pehle: bash scripts/check.sh JoinShaderTest     Phir: <Tools>/venv/bin/python scripts/joinpro_compare.py [hissa kul]"""
import os, sys
TOOLS = os.environ.get("VIDEOMAKER_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools")
part, parts = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (0, 1)
D = sys.argv[3] if len(sys.argv) > 3 else max((os.path.expanduser(f"~/.cache/videomaker-check{c}/timeline/build/shots/join") for c in ("", "-c")), key=lambda d: os.path.getmtime(d) if os.path.isdir(d) else 0)
sys.path.insert(0, TOOLS); sys.argv = sys.argv[:1]
import numpy as np
from PIL import Image
import makereel as m
img = lambda n: np.ascontiguousarray(np.asarray(Image.open(os.path.join(D, n)).convert("RGB")))
small = lambda v: v[:240, :132].reshape(30, 8, 33, 4, 3).mean((1, 3))
old, new = img("old.png"), img("new.png"); one, two = np.empty_like(old), np.empty_like(old); bad, n = [], 0
key = lambda r: (r[0],) + tuple(r[2])
sets = sorted({key(r) for r in m.JOIN_PRO.values()}); mine = {s for i, s in enumerate(sets) if i % parts == part}
for name, r in m.JOIN_PRO.items():
    if key(r) not in mine: continue
    worst, n = 0, n + 1
    for p in ("0.15", "0.35", "0.5", "0.65", "0.85"):
        m.veil_frame(name, old, new, one, float(p)); out = one
        if m.joint_moves(name): m.joint_frame(name, one, two, float(p)); out = two
        worst = max(worst, abs(small(img(f"{name}-{p}.png").astype(float)) - small(out.astype(float))).mean())
    if worst > 3: bad.append((name, round(worst, 2)))
print(f"{n} transition,", "SAB MILTE HAIN" if not bad else f"ALAG: {bad}"); sys.exit(bool(bad))
