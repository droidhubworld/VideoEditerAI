#!/usr/bin/env python3
"""Editor ke apne animated sticker / GIF / emoji banata hai (sab yahin draw hote hain, bahar ki koi art nahi).

Har ek = 4x4 sprite sheet (16 frame, 256 px, 12 fps) PNG. Do jagah likhta hai:
  timeline/src/commonMain/composeResources/files/stickers/  (preview aur phone export)
  <Tools>/stickers/                                          (desktop makereel.py)
Chalao:  python3 scripts/make_stickers.py [Tools folder]
"""
import math, os, random, sys
from PIL import Image, ImageDraw, ImageFont

N, CELL, S = 16, 256, 2          # frames, frame px, supersample
W = CELL * S
FONT = next(p for p in ("/System/Library/Fonts/Supplemental/Arial Rounded Bold.ttf",
                        "/System/Library/Fonts/Supplemental/Arial Bold.ttf") if os.path.exists(p))
RED, WHITE, YELLOW, DARK, BLUE, PINK = (229, 45, 39), (255, 255, 255), (255, 204, 51), (60, 38, 20), (74, 144, 255), (255, 92, 138)

def font(px): return ImageFont.truetype(FONT, int(px * S))
def pts(seq): return [(x * S, y * S) for x, y in seq]
def box(x0, y0, x1, y1): return [x0 * S, y0 * S, x1 * S, y1 * S]
def wave(p, k=1): return math.sin(2 * math.pi * p * k)

def text(d, x, y, s, px, fill, stroke=0, edge=DARK):
    d.text((x * S, y * S), s, font=font(px), fill=fill, anchor="mm", stroke_width=int(stroke * S), stroke_fill=edge)

def circle(d, x, y, r, **kw): d.ellipse(box(x - r, y - r, x + r, y + r), **kw)

def heart(d, x, y, r, fill):
    circle(d, x - r * .5, y - r * .25, r * .56, fill=fill)
    circle(d, x + r * .5, y - r * .25, r * .56, fill=fill)
    d.polygon(pts([(x - r * 1.03, y - r * .1), (x + r * 1.03, y - r * .1), (x, y + r)]), fill=fill)

def star(d, x, y, r, fill, spikes=4, inner=.28, turn=0.0):
    d.polygon(pts([(x + math.sin(turn + i * math.pi / spikes) * (r if i % 2 == 0 else r * inner),
                    y - math.cos(turn + i * math.pi / spikes) * (r if i % 2 == 0 else r * inner)) for i in range(spikes * 2)]), fill=fill)

def pointer(d, x, y):
    """Ungli wala haath."""
    d.rounded_rectangle(box(x - 9, y, x + 9, y + 46), 9 * S, fill=WHITE, outline=DARK, width=3 * S)
    d.rounded_rectangle(box(x - 24, y + 28, x + 30, y + 74), 18 * S, fill=WHITE, outline=DARK, width=3 * S)
    d.rectangle(box(x - 6, y + 26, x + 6, y + 40), fill=WHITE)

# ---- stickers ----
def subscribe(d, p):
    press = max(0, wave(p)) * 5
    d.rounded_rectangle(box(20, 84, 236, 146), 16 * S, fill=(120, 20, 18))
    d.rounded_rectangle(box(20, 76 + press, 236, 138 + press), 16 * S, fill=RED)
    text(d, 128, 108 + press, "SUBSCRIBE", 29, WHITE)
    pointer(d, 184, 134 - press * 2)

def like(d, p):
    k = 1 + .08 * wave(p)
    def q(x, y): return (128 + (x - 128) * k, 128 + (y - 128) * k)
    circle(d, 128, 128, 104 * k, fill=BLUE, outline=WHITE, width=8 * S)
    d.rounded_rectangle([v * S for v in (*q(62, 118), *q(92, 186))], 6 * S, fill=WHITE)
    d.polygon(pts([q(*v) for v in ((100, 122), (124, 96), (130, 64), (148, 62), (156, 82), (148, 112), (188, 112), (198, 128),
                                   (188, 142), (192, 156), (180, 168), (178, 180), (164, 188), (100, 182))]), fill=WHITE)
    for i, (x, y) in enumerate(((44, 52), (212, 58), (214, 196))):
        star(d, x, y, 10 + 12 * max(0, wave(p + i / 3)), YELLOW)

def share(d, p):
    x = 10 * wave(p)
    d.rounded_rectangle(box(22, 92, 234, 164), 36 * S, fill=(124, 77, 255), outline=WHITE, width=6 * S)
    text(d, 108, 128, "SHARE", 36, WHITE)
    d.polygon(pts([(176 + x, 116), (196 + x, 116), (196 + x, 104), (222 + x, 128), (196 + x, 152), (196 + x, 140), (176 + x, 140)]), fill=WHITE)

def bell(d, p):
    a = .32 * wave(p, 2) * max(0, 1 - p * 1.1)
    def q(x, y):
        dx, dy = x - 128, y - 48
        return (128 + dx * math.cos(a) - dy * math.sin(a), 48 + dx * math.sin(a) + dy * math.cos(a))
    circle(d, *q(128, 196), 20, fill=(240, 160, 20))
    d.polygon(pts([q(*v) for v in ((110, 62), (128, 50), (146, 62), (174, 82), (182, 140), (204, 176), (52, 176), (74, 140), (82, 82))]), fill=YELLOW, outline=DARK, width=4 * S)
    circle(d, *q(128, 48), 12, fill=YELLOW, outline=DARK, width=4 * S)
    if p < .7:
        for r in (96, 114):
            d.arc(box(128 - r, 110 - r, 128 + r, 110 + r), 150, 205, fill=WHITE, width=6 * S)
            d.arc(box(128 - r, 110 - r, 128 + r, 110 + r), -25, 30, fill=WHITE, width=6 * S)

def sparkles(d, p):
    for i, (x, y, r, c) in enumerate(((128, 118, 66, YELLOW), (58, 64, 34, WHITE), (202, 70, 28, PINK), (62, 196, 30, PINK), (196, 190, 40, WHITE))):
        k = .55 + .45 * wave(p + i * .23)
        star(d, x, y, r * k, c)

# ---- GIF jaise poore card ----
def card(d, top, bottom):
    for i in range(CELL):
        t = i / CELL
        d.rectangle(box(0, i, CELL, i + 1), fill=tuple(int(a + (b - a) * t) for a, b in zip(top, bottom)))

def rays(d, p, x, y, c):
    for i in range(12):
        a = 2 * math.pi * (i + p) / 12
        d.polygon(pts([(x, y), (x + 300 * math.cos(a), y + 300 * math.sin(a)), (x + 300 * math.cos(a + .2), y + 300 * math.sin(a + .2))]), fill=c)

def namaste(d, p):
    card(d, (255, 140, 60), (255, 205, 120))
    rays(d, p, 128, 196, (255, 220, 150))
    circle(d, 128, 196, 62 + 3 * wave(p), fill=(255, 240, 190))
    d.polygon(pts([(0, 210), (70, 176), (150, 214), (212, 188), (256, 206), (256, 256), (0, 256)]), fill=(150, 70, 50))
    text(d, 128, 72 + 4 * wave(p), "NAMASTE!", 38, WHITE, 4)

def wow(d, p):
    card(d, (120, 40, 200), (60, 20, 130))
    rays(d, p, 128, 128, (150, 70, 225))
    star(d, 128, 128, 112 + 8 * wave(p, 2), YELLOW, 12, .72, p * math.pi / 6)
    text(d, 128, 128, "WOW!", 58 + 6 * wave(p, 2), RED, 5, WHITE)

def thanks(d, p):
    card(d, (255, 220, 232), (255, 160, 190))
    for i, x in enumerate((34, 82, 128, 180, 226, 56, 204)):
        t = (p + i * .29) % 1
        heart(d, x + 8 * wave(t), 276 - 300 * t, 12 + (i % 3) * 5, (235, 60, 110))
    text(d, 128, 106, "THANK", 46, WHITE, 5)
    text(d, 128, 156, "YOU", 46, WHITE, 5)

def confetti(d, p):
    card(d, (20, 40, 90), (50, 20, 90))
    colors = (RED, YELLOW, BLUE, PINK, (60, 220, 140), WHITE)
    for i in range(42):
        rnd = random.Random(i)   # har frame me wahi jagah
        x, t = rnd.uniform(0, 256), (p + rnd.random()) % 1
        y, a = -12 + 280 * t, t * 9 + i
        d.line(pts([(x + 9 * math.cos(a), y + 9 * math.sin(a)), (x - 9 * math.cos(a), y - 9 * math.sin(a))]), fill=colors[i % 6], width=7 * S)
    text(d, 128, 108, "CONGRATS", 34, YELLOW, 4)
    text(d, 128, 150 + 3 * wave(p, 2), "- well done -", 19, WHITE, 2)

def morning(d, p):
    card(d, (120, 200, 255), (200, 235, 255))
    for i in range(10):
        a = 2 * math.pi * (i + p) / 10
        d.line(pts([(128 + 52 * math.cos(a), 96 + 52 * math.sin(a)), (128 + 76 * math.cos(a), 96 + 76 * math.sin(a))]), fill=YELLOW, width=9 * S)
    circle(d, 128, 96, 42, fill=YELLOW)
    for x, y in ((48 + 12 * wave(p), 140), (212 - 12 * wave(p), 58)):
        for dx, r in ((-22, 18), (0, 26), (24, 17)):
            circle(d, x + dx, y, r, fill=WHITE)
    text(d, 128, 194, "GOOD", 36, (30, 80, 150), 3, WHITE)
    text(d, 128, 232, "MORNING", 36, (30, 80, 150), 3, WHITE)

# ---- emoji ----
def face(d, p, bob=4):
    y = 128 + bob * wave(p)
    circle(d, 128, y, 108, fill=(230, 160, 20))
    circle(d, 126, y - 3, 103, fill=YELLOW)
    return y

def smile(d, p):
    y = face(d, p)
    for x in (92, 164):
        if .55 < p < .7: d.line(pts([(x - 14, y - 24), (x + 14, y - 24)]), fill=DARK, width=7 * S)
        else: d.ellipse(box(x - 11, y - 44, x + 11, y - 8), fill=DARK)
    d.arc(box(68, y - 36, 188, y + 64), 25, 155, fill=DARK, width=10 * S)

def laugh(d, p):
    y = face(d, p * 2, 7)
    for x in (90, 166):
        d.line(pts([(x - 18, y - 16), (x, y - 38), (x + 18, y - 16)]), fill=DARK, width=9 * S)
    d.chord(box(62, y - 46, 194, y + 76), 0, 180, fill=DARK)
    d.chord(box(92, y + 36, 164, y + 74), 0, 360, fill=PINK)
    d.rectangle(box(72, y + 15, 184, y + 27), fill=WHITE)
    k = 1 + .18 * wave(p, 2)
    for x, lean in ((40, -1), (216, 1)):
        circle(d, x, y + 8, 17 * k, fill=BLUE)
        d.polygon(pts([(x - 13 * k, y - 2), (x + 13 * k, y - 2), (x - lean * 16, y - 30 * k)]), fill=BLUE)

def love(d, p):
    y = face(d, p)
    r = 25 * (1 + .16 * max(0, wave(p, 2)))
    for x in (88, 168): heart(d, x, y - 24, r, (225, 30, 60))
    d.chord(box(72, y - 26, 184, y + 70), 20, 160, fill=DARK)

def cool(d, p):
    y = face(d, p)
    d.line(pts([(32, y - 34), (224, y - 34)]), fill=DARK, width=9 * S)
    for x0 in (50, 140):
        d.rounded_rectangle(box(x0, y - 40, x0 + 68, y + 6), 20 * S, fill=(25, 25, 30))
        gx = x0 - 24 + 110 * p
        a, b = max(x0 + 6, gx), min(x0 + 62, gx + 12)
        if b > a: d.polygon(pts([(a, y - 4), (b, y - 4), (min(x0 + 62, b + 14), y - 32), (min(x0 + 62, a + 14), y - 32)]), fill=(190, 210, 235))
    d.arc(box(84, y - 2, 180, y + 66), 30, 130, fill=DARK, width=9 * S)

def cry(d, p):
    y = face(d, p, 2)
    for x, lean in ((90, -1), (166, 1)):
        d.ellipse(box(x - 12, y - 30, x + 12, y + 2), fill=DARK)
        circle(d, x + 4, y - 22, 5, fill=WHITE)
        d.line(pts([(x - 20 * lean, y - 58), (x + 20 * lean, y - 44)]), fill=DARK, width=7 * S)
    d.arc(box(90, y + 36, 166, y + 92), 205, 335, fill=DARK, width=9 * S)
    for x, off in ((86, 0), (170, .5)):
        t = (p + off) % 1
        ty, r = y + 8 + 80 * t, 8 + 6 * t
        circle(d, x, ty + r, r, fill=BLUE)
        d.polygon(pts([(x - r * .85, ty + r * .6), (x + r * .85, ty + r * .6), (x, ty - r)]), fill=BLUE)

ALL = [subscribe, like, share, bell, sparkles, namaste, wow, thanks, confetti, morning, smile, laugh, love, cool, cry]

def sheet(draw):
    out = Image.new("RGBA", (CELL * 4, CELL * 4), (0, 0, 0, 0))
    for i in range(N):
        im = Image.new("RGBA", (W, W), (0, 0, 0, 0))
        draw(ImageDraw.Draw(im), i / N)
        out.paste(im.resize((CELL, CELL), Image.LANCZOS), ((i % 4) * CELL, (i // 4) * CELL))
    return out

if __name__ == "__main__":
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    tools = sys.argv[1] if len(sys.argv) > 1 else "/Volumes/MyExternalDrive/VideoEditor/Tools"
    dirs = [os.path.join(root, "timeline/src/commonMain/composeResources/files/stickers"), os.path.join(tools, "stickers")]
    for f in dirs: os.makedirs(f, exist_ok=True)
    for draw in ALL:
        im = sheet(draw)
        for f in dirs: im.save(os.path.join(f, draw.__name__ + ".png"), optimize=True)
    print(len(ALL), "sheets ->", *dirs)
