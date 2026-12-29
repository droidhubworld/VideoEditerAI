#!/usr/bin/env python3
"""Transitions: app ke frame (JoinFramesTest, build/shots/joinframes) aur desktop export ke xfade ka milaan (~1 minute).
Pehle: bash scripts/check.sh JoinFramesTest     Phir: <Tools>/venv/bin/python scripts/join_compare.py [--picture out.png]
Har naam ke saamne sabse bura pal (0..255); 6 se upar = alag dikhta hai."""
import os, sys, subprocess, threading
from concurrent.futures import ThreadPoolExecutor
TOOLS = os.environ.get("VIDEOMAKER_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools")
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../timeline/build/shots/joinframes"); PIC = sys.argv[sys.argv.index("--picture") + 1] if "--picture" in sys.argv else None
sys.path.insert(0, TOOLS); sys.dont_write_bytecode = True; sys.argv = sys.argv[:1]
import numpy as np
from PIL import Image, ImageDraw
import makereel as m
m.poser()   # ek baar ban jaye, phir dhaage
P = (.2, .4, .6, .8); W, H = 270, 480
OLD, NEW = (np.ascontiguousarray(np.asarray(Image.open(f"{D}/{n}.png").convert("RGB"))) for n in ("old", "new"))
names = sorted({f.rsplit("-", 1)[0] for f in os.listdir(D) if "-" in f})
app = lambda n, p: np.asarray(Image.open(f"{D}/{n}-{p}.png").convert("RGB")).astype(float)
LOCK = threading.Lock()   # numba ek saath kai dhaagon se nahi
def desk(name, ease=""):
    if name in m.JOIN_PRO:   # naye transitions: export me bhi yahi rasta (sirf parda; poori tasveer ki chaal `joinpro_compare.py` me)
        got = np.empty((4, H, W, 3), np.uint8)
        for k, p in enumerate(P):
            with LOCK: m.veil_frame(name, OLD, NEW, got[k], m.EASE_AT[ease](p) if ease else p)
        return name, got.astype(float)
    kind = m.xfade_of({"transition": name, "ease": ease})
    if not kind: return name, None
    if isinstance(m.EASED.get(name), m.Posed):   # export me numba wala rasta
        got = np.empty((4, H, W, 3), np.uint8)
        for k, p in enumerate(P):
            *v, white = m.pose_at(name, p, ease)
            with LOCK: m.poser()(OLD, NEW, got[k], *v[:4], max(0., min(1., v[4])), 255. if white else 0.)
        return name, got.astype(float)
    cmd = ["ffmpeg", "-v", "error", "-loop", "1", "-framerate", "30", "-t", "1.2", "-i", f"{D}/old.png", "-loop", "1", "-framerate", "30", "-t", "1.2", "-i", f"{D}/new.png",
           "-filter_complex", f"[0:v]format=yuv420p,setsar=1[a];[1:v]format=yuv420p,setsar=1[b];[a][b]xfade=transition={kind}:duration=1:offset=0,select='eq(n,6)+eq(n,12)+eq(n,18)+eq(n,24)',format=rgb24[v]",
           "-map", "[v]", "-fps_mode", "passthrough", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"]
    r = subprocess.run(m.true_colours(cmd), capture_output=True)
    if len(r.stdout) != 4 * W * H * 3: return name, r.stderr.decode()[-200:]
    return name, np.frombuffer(r.stdout, np.uint8).reshape(4, H, W, 3).astype(float)
small = lambda v: v.reshape(H // 6, 6, W // 6, 6, 3).mean((1, 3))
bad, rows = [], []
with ThreadPoolExecutor(6) as ex:
    for name, got in ex.map(desk, names):
        if not isinstance(got, np.ndarray): bad.append((name, 999)); print(f"{name:14} NAHI BANA {got}"); continue
        d = [abs(small(app(name, p)) - small(got[k])).mean() for k, p in enumerate(P)]; rows.append((max(d), name, got))
        if name not in m.JOIN_FX and max(d) > 6: bad.append((name, round(max(d), 1)))
with ThreadPoolExecutor(6) as ex:   # chaal (ease) lagi hui
    for ease, k in (("cubeinout", 1), ("cubein", 2)):
        for name, got in ex.map(lambda n: desk(n, ease), names):
            d = abs(small(app(name, f"{P[k]}{ease}")) - small(got[k])).mean() if isinstance(got, np.ndarray) else 999
            if d > 6: bad.append((f"{name} + {ease}", round(d, 1)))
for d, name, _ in sorted(rows, key=lambda r: -r[0]): print(f"{name:14} {d:5.1f}{'   (rang / dhundh alag se)' if name in m.JOIN_FX else ''}")
print("SAB MILTE HAIN" if not bad else f"ALAG {len(bad)}: {sorted(bad, key=lambda b: -b[1])}")
if PIC:
    show = sorted(rows, key=lambda r: -r[0])[:14]; o = Image.new("RGB", (8 * 92 * 2 + 20, 7 * 176), "white")
    for i, (d, name, got) in enumerate(show):
        for k, p in enumerate(P):
            for r, a in enumerate((app(name, p), got[k])): o.paste(Image.fromarray(a.astype(np.uint8)).resize((90, 160)), ((i % 2) * (8 * 92 + 20) + (k * 2 + r) * 92, i // 2 * 176 + 14))
        ImageDraw.Draw(o).text(((i % 2) * (8 * 92 + 20) + 2, i // 2 * 176 + 1), f"{name} {d:.1f}  (app, desktop) x 4 pal", fill="red")
    o.save(PIC)
sys.exit(1 if bad else 0)
