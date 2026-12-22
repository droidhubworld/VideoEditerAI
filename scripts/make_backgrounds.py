#!/usr/bin/env python3
"""Background ke apne texture (kisi aur ki tasveer nahi). App ke resources aur Tools dono me likhta hai.
   python3 scripts/make_backgrounds.py [Tools folder]"""
import math, os, random, sys
from PIL import Image, ImageDraw, ImageFilter

N = 1600


def studio():
    small = Image.new("RGB", (200, 200))
    small.putdata([tuple(int(a + (b - a) * min(1, math.hypot(x - 100, y - 80) / 140)) for a, b in zip((62, 62, 66), (12, 12, 14))) for y in range(200) for x in range(200)])
    return small.resize((N, N), Image.BICUBIC)


def bokeh():
    random.seed(7)
    img = Image.new("RGB", (N, N), (24, 18, 28))
    for _ in range(150):
        layer = Image.new("RGBA", (N, N))
        r, x, y = random.randint(30, 110), random.randint(0, N), random.randint(0, N)
        color = random.choice([(255, 196, 90), (255, 140, 60), (90, 170, 255), (240, 90, 120), (255, 232, 170)])
        ImageDraw.Draw(layer).ellipse((x - r, y - r, x + r, y + r), fill=color + (random.randint(35, 110),))
        img.paste(layer, (0, 0), layer)
    return img.filter(ImageFilter.GaussianBlur(9))


def grain(img, seed, amount):
    random.seed(seed)
    noise = Image.new("L", (N // 2, N // 2))
    noise.putdata([128 + random.randint(-amount, amount) for _ in range((N // 2) ** 2)])
    noise = noise.resize((N, N), Image.BILINEAR)
    return Image.blend(img, Image.merge("RGB", (noise,) * 3), 0.07)


def paper():
    return grain(Image.new("RGB", (N, N), (246, 241, 228)), 3, 110)


def wave():
    img = Image.new("RGB", (N, N), (238, 240, 244))
    for k in range(14):
        layer = Image.new("RGBA", (N, N))
        base = N * (k + 0.5) / 14
        line = [(x, base + 90 * math.sin(x / 260 + k * 0.55) + 30 * math.sin(x / 90 + k)) for x in range(0, N + 20, 20)]
        ImageDraw.Draw(layer).polygon(line + [(N, base + 160), (0, base + 160)], fill=(150, 160, 178, 26))
        img.paste(layer, (0, 0), layer)
    return img


def wood():
    random.seed(11)
    img = Image.new("RGB", (N, N))
    d = ImageDraw.Draw(img)
    for i in range(8):
        x0, tone = i * N // 8, random.uniform(0.85, 1.12)
        d.rectangle((x0, 0, x0 + N // 8, N), fill=tuple(int(c * tone) for c in (132, 84, 48)))
        for _ in range(34):
            x, shade, phase = x0 + random.uniform(4, N / 8 - 4), random.uniform(0.7, 0.95), random.uniform(0, 6)
            d.line([(x + 4 * math.sin(y / 130 + phase), y) for y in range(0, N + 40, 40)], fill=tuple(int(c * shade * tone) for c in (132, 84, 48)), width=random.randint(1, 4))
        d.line([(x0, 0), (x0, N)], fill=(62, 38, 22), width=5)
    return grain(img, 5, 90)


def grid():
    img = Image.new("RGB", (N, N), (244, 245, 247))
    d = ImageDraw.Draw(img)
    for v in range(0, N, 50):
        d.line([(v, 0), (v, N)], fill=(214, 218, 224), width=2)
        d.line([(0, v), (N, v)], fill=(214, 218, 224), width=2)
    return img


here = os.path.dirname(os.path.abspath(__file__))
outs = [os.path.join(here, "..", "timeline/src/commonMain/composeResources/files/backgrounds")]
if len(sys.argv) > 1:
    outs.append(os.path.join(sys.argv[1], "backgrounds"))
for name, make in [("studio", studio), ("bokeh", bokeh), ("paper", paper), ("wave", wave), ("wood", wood), ("grid", grid)]:
    img = make()
    for out in outs:
        os.makedirs(out, exist_ok=True)
        img.save(os.path.join(out, name + ".jpg"), quality=86)
print("ok")
