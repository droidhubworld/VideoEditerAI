#!/usr/bin/env python3
"""Premium effects (`Pro.LIST`), ek-ek: app ke preview shader ke frame (ProShaderTest, build/shots/pro) aur makereel.py ke numba code ka milaan.
Pehle: bash scripts/check.sh ProShaderTest     Phir: <Tools>/venv/bin/python scripts/pro_compare.py [hissa kul] [frames ka folder]
Bahut saare shader bante hain: `0 4`, `1 4` .. se chaar hisson me ek saath chalao."""
import os, sys, time
TOOLS = os.environ.get("VIDEOMAKER_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools")
part, parts = (int(sys.argv[1]), int(sys.argv[2])) if len(sys.argv) > 2 else (0, 1)
D = sys.argv[3] if len(sys.argv) > 3 else max((os.path.expanduser(f"~/.cache/videomaker-check{c}/timeline/build/shots/pro") for c in ("", "-c")), key=lambda d: os.path.getmtime(d) if os.path.isdir(d) else 0)   # jis copy me test sabse baad me chala
sys.path.insert(0, TOOLS); sys.argv = sys.argv[:1]
import numpy as np
from PIL import Image
import makereel as m
img = lambda n: np.ascontiguousarray(np.asarray(Image.open(os.path.join(D, n)).convert("RGB")))
small = lambda v: v[:480, :264].reshape(60, 8, 33, 8, 3).mean((1, 3))
plain = img("plain.png"); out = np.empty_like(plain); bad, n = [], 0
sets = sorted({m.PRO[k][:3] for k in m.PRO}); mine = {s for i, s in enumerate(sets) if i % parts == part}
for name, r in m.PRO.items():
    if r[:3] not in mine: continue
    worst, n = 0, n + 1
    for t in (0.1, 0.45, 0.8, 1.25, 1.7, 2.2):
        m.pro_frame(name, plain, out, t, 2.4 - t, 1.0)
        worst = max(worst, abs(small(img(f"{name}-{t}.png").astype(float)) - small(out.astype(float))).mean())
    if worst > 2.5: bad.append((name, round(worst, 2)))
print(f"{n} effect,", "SAB MILTE HAIN" if not bad else f"ALAG: {bad}"); sys.exit(bool(bad))
