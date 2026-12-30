#!/usr/bin/env python3
"""Guide ke overlay ki tasveerein, hamari apni banayi: friend (+ friend-mask), lantern (hara parda), fire (kala background). Dobara: venv/bin/python scripts/guide_art.py"""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter
OUT = os.path.join(os.path.dirname(__file__), "../timeline/src/jvmTest/resources/guide/"); S = 2; N = 800
def new(c): i = Image.new("RGB", (N * S, N * S), c); return i, ImageDraw.Draw(i)
def b(*v): return [x * S for x in v]
def save(i, n, **k): i.resize((N, N), Image.LANCZOS).save(OUT + n, **k)
def person(d, solid=None):
    f = lambda c: solid or c
    d.ellipse(b(262, 150, 538, 470), fill=f("#2a1510")); d.rounded_rectangle(b(262, 300, 538, 560), 60 * S, fill=f("#2a1510"))      # baal
    d.rounded_rectangle(b(130, 520, 670, 900), 150 * S, fill=f("#e0357f")); d.rectangle(b(355, 440, 445, 560), fill=f("#c98558")); d.ellipse(b(335, 500, 465, 600), fill=f("#c98558"))
    d.ellipse(b(295, 205, 505, 475), fill=f("#dc9c6d")); d.pieslice(b(278, 160, 522, 430), 180, 360, fill=f("#2a1510"))
    if solid: return
    d.ellipse(b(294, 262, 506, 330), fill="#dc9c6d")
    for x in (355, 445): d.ellipse(b(x - 10, 325, x + 10, 349), fill="#20120d"); d.arc(b(x - 24, 292, x + 24, 330), 200, 340, fill="#3a1d14", width=7 * S)
    d.chord(b(355, 370, 445, 432), 10, 170, fill="#ffffff"); d.arc(b(350, 362, 450, 434), 10, 170, fill="#a83a3a", width=8 * S); d.ellipse(b(393, 268, 407, 282), fill="#c0203f")
    for x in (300, 500): d.ellipse(b(x - 11, 372, x + 11, 408), fill="#ffc83d")
    for k in range(9): d.ellipse(b(196 + k * 50, 640 + abs(k - 4) * 10, 214 + k * 50, 658 + abs(k - 4) * 10), fill="#ffd66b")
i, d = new("#1f8a8a")
for k in range(8): d.rectangle(b(k * 100, 0, k * 100 + 50, 800), fill="#2a9a97")
d.rounded_rectangle(b(60, 90, 220, 300), 8 * S, fill="#f6e3b4"); d.ellipse(b(95, 135, 185, 225), fill="#ef8a3c"); person(d); save(i, "friend.jpg", quality=92)
m = Image.new("L", (N * S, N * S), 0); person(ImageDraw.Draw(m), 255); m = m.resize((N, N), Image.LANCZOS); o = Image.new("RGBA", (N, N), (255, 255, 255, 0)); o.putalpha(m); o.save(OUT + "friend-mask.png")
i, d = new("#00c040")
d.line(b(400, 0, 400, 150), fill="#6b3a1c", width=8 * S); d.rounded_rectangle(b(330, 140, 470, 180), 12 * S, fill="#7a2e12")
d.polygon(b(330, 180, 470, 180, 610, 370, 470, 560, 330, 560, 190, 370), fill="#f0642a"); d.polygon(b(330, 180, 470, 180, 400, 370), fill="#ffb13b"); d.polygon(b(330, 560, 470, 560, 400, 370), fill="#ffb13b"); d.polygon(b(190, 370, 330, 180, 400, 370), fill="#ff7f3a"); d.polygon(b(610, 370, 470, 560, 400, 370), fill="#d94a1c")
d.ellipse(b(350, 320, 450, 420), fill="#fff0b0"); d.rounded_rectangle(b(330, 555, 470, 590), 10 * S, fill="#7a2e12")
for k in range(7): d.line(b(342 + k * 19, 588, 342 + k * 19 + (k - 3) * 5, 740), fill=["#e0357f", "#ffc83d"][k % 2], width=9 * S)
save(i, "lantern.jpg", quality=95)
random.seed(4); i, d = new("#000000")
for x, y, r, c in [(270, 280, 230, "#ffcf4a"), (560, 430, 200, "#ff5aa0"), (330, 610, 150, "#5ad1ff")]:
    for k in range(34):
        a = k / 34 * math.tau; q = r * random.uniform(.8, 1)
        for s in range(14): t = .25 + s / 14 * .75; w = 2 + 5 * t; X, Y = x + math.cos(a) * q * t, y + math.sin(a) * q * t + 26 * t * t; d.ellipse(b(X - w, Y - w, X + w, Y + w), fill=c)
i = Image.blend(i, Image.eval(i.filter(ImageFilter.GaussianBlur(16)), lambda v: min(255, v * 2)), .35); save(i, "fire.jpg", quality=92)
