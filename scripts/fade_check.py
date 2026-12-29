#!/usr/bin/env python3
"""Desktop export: "fade" animation app ki chaal se (halkapan = 1 - (1-t/L)^2), main clip aur overlay dono par, In aur Out. ~10 s."""
import os, sys, json, shutil, subprocess, tempfile
from PIL import Image; import numpy as np
T = os.environ.get("VIDEOMAKER_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools"); d = tempfile.mkdtemp()
for n, c in (("w", 200), ("b", 0)): Image.new("RGB", (1080, 1920), (c, c, c)).save(f"{d}/{n}.png")
S = lambda f, **k: dict(dict(video=f"{d}/{f}.png", start=0, speed=1, motion="none", duration=2.0, lines=[], volume=0), **k)
json.dump(dict(format="9:16", scenes=[S("w", animIn="fade", animOut="fade", animSeconds=.8), S("b")], overlays=[dict(image=f"{d}/w.png", start=2.0, duration=2.0, x=.5, y=.5, width=.5, volume=0, animIn="fade", animOut="fade", animSeconds=.8)]), open(d + "/reel.json", "w"))
r = subprocess.run([sys.executable, T + "/makereel.py", d], capture_output=True, text=True); bad = r.returncode; print(r.stderr[-300:])
raw = subprocess.run(["ffmpeg", "-v", "error", "-i", d + "/final.mp4", "-vf", "crop=100:100,scale=1:1", "-f", "rawvideo", "-pix_fmt", "gray", "-"], capture_output=True).stdout
for name, at in (("main", 0), ("overlay", 60)):
    for n in (3, 6, 12, 18, 30, 42, 48, 54, 57):
        t = n / 30; off = max(0, 1 - t / .8) ** 2 if t < 1 else max(0, (t - 1.2) / .8) ** 2; want, got = 200 * (1 - off), raw[at + n]
        if abs(want - got) > 5: bad = 1; print(f"{name} frame {n}: {got}, chahiye {want:.0f}")
print("SAB THEEK" if not bad else "GADBAD"); shutil.rmtree(d); sys.exit(bad)
