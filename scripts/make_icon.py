#!/usr/bin/env python3
"""JugnuClip ka icon (apni banayi kala). `python3 make_icon.py preview <folder>` ya `apply <project>`; variant A/B/C."""
import math, os, subprocess, sys, shutil
from PIL import Image, ImageDraw, ImageFilter

S = 2048   # bada banakar chhota karte hain: kinare chikne
NIGHT_TOP, NIGHT_BOTTOM = (42, 27, 94), (10, 9, 34)
AMBER, GOLD, CREAM = (255, 176, 32), (255, 214, 64), (255, 247, 204)


def night():
    g = Image.new("RGB", (1, 256))
    for y in range(256):
        t = y / 255
        g.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip(NIGHT_TOP, NIGHT_BOTTOM)))
    return g.resize((S, S)).convert("RGBA")


def layer():
    return Image.new("RGBA", (S, S), (0, 0, 0, 0))


def glow(img, cx, cy, r, color, alpha):
    l = layer()
    ImageDraw.Draw(l).ellipse((cx - r, cy - r, cx + r, cy + r), fill=color + (alpha,))
    img.alpha_composite(l.filter(ImageFilter.GaussianBlur(r * 0.45)))


def triangle(d, cx, cy, r, fill):
    """Gol konon wala play nishan."""
    pts = [(cx + r * math.cos(a), cy + r * math.sin(a)) for a in (0, 2 * math.pi / 3, 4 * math.pi / 3)]
    d.polygon(pts, fill=fill)
    w = int(r * 0.34)
    d.line(pts + pts[:2], fill=fill, width=w, joint="curve")
    for x, y in pts:
        d.ellipse((x - w / 2, y - w / 2, x + w / 2, y + w / 2), fill=fill)


def wing(img, cx, cy, w, h, angle, alpha):
    l = layer()
    ImageDraw.Draw(l).ellipse((cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), fill=(196, 214, 255, alpha), outline=(235, 240, 255, 230), width=14)
    img.alpha_composite(l.rotate(angle, center=(cx, cy), resample=Image.BICUBIC))


def orb(img, cx, cy, r):
    glow(img, cx, cy, r * 1.75, AMBER, 150)
    glow(img, cx, cy, r * 1.25, GOLD, 210)
    # beech se kinare: cream -> amber
    l = layer(); d = ImageDraw.Draw(l)
    for i in range(60, 0, -1):
        t = i / 60
        c = tuple(round(a + (b - a) * t ** 1.6) for a, b in zip(CREAM, AMBER))
        rr = r * t
        d.ellipse((cx - rr, cy - rr - (1 - t) * r * 0.18, cx + rr, cy + rr - (1 - t) * r * 0.18), fill=c + (255,))
    img.alpha_composite(l)


def art_a(img):
    """Jugnu: chamakti dum me play, do pankh, sir aur muchhein."""
    c = S / 2
    wing(img, c - 390, 690, 620, 330, -38, 150)
    wing(img, c + 390, 690, 620, 330, 38, 150)
    orb(img, c, 1180, 400)
    d = ImageDraw.Draw(img)
    d.ellipse((c - 165, 560, c + 165, 860), fill=(255, 244, 214, 255))
    for side in (-1, 1):
        d.line([(c + side * 70, 590), (c + side * 150, 450), (c + side * 270, 400)], fill=(255, 244, 214, 255), width=38, joint="curve")
        d.ellipse((c + side * 270 - 40, 360, c + side * 270 + 40, 440), fill=GOLD + (255,))
        d.ellipse((c + side * 68 - 30, 675, c + side * 68 + 30, 735), fill=(36, 24, 80, 255))
    triangle(d, c + 35, 1175, 190, (36, 24, 80, 255))


def art_b(img):
    """Sirf chamakta play, peeche udne ki lakeer."""
    d = ImageDraw.Draw(img)
    for i in range(14):   # jugnu ki raah
        t = i / 13
        x = 360 + 640 * t; y = 1560 - 330 * math.sin(t * 2.3)
        r = 12 + 40 * t
        glow(img, x, y, r * 2.2, GOLD, int(60 + 120 * t))
        d.ellipse((x - r, y - r, x + r, y + r), fill=GOLD + (int(80 + 175 * t),))
    orb(img, 1180, 900, 470)
    triangle(ImageDraw.Draw(img), 1225, 900, 220, (36, 24, 80, 255))


def art_c(img):
    """Film ki patti aur uske upar jugnu."""
    l = layer(); d = ImageDraw.Draw(l)
    d.rounded_rectangle((470, 800, 1578, 1560), radius=110, fill=(246, 242, 255, 255))
    for i in range(5):
        x = 560 + i * 210
        for y in (855, 1420):
            d.rounded_rectangle((x, y, x + 90, y + 85), radius=22, fill=(36, 24, 80, 255))
    img.alpha_composite(l)
    triangle(ImageDraw.Draw(img), 1055, 1180, 175, (36, 24, 80, 255))
    wing(img, 1210, 450, 330, 170, -30, 170); wing(img, 1530, 500, 330, 170, 40, 170)
    orb(img, 1370, 620, 150)


def art_05(img):
    """Chuna hua logo (docs/logo/jugnu-05.png): kainchi + film wale pankh."""
    mark = Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", "logo", "jugnu-05.png")).convert("RGBA")
    k = S * 0.76 / max(mark.size)
    mark = mark.resize((round(mark.width * k), round(mark.height * k)), Image.LANCZOS)
    img.alpha_composite(mark, ((S - mark.width) // 2, (S - mark.height) // 2))


ART = {"A": art_a, "B": art_b, "C": art_c, "05": art_05}
LIGHT = {"05"}   # ye logo safed par bana hai


def backdrop(v):
    return Image.new("RGBA", (S, S), (255, 255, 255, 255)) if v in LIGHT else night()


def full(v):
    img = backdrop(v); ART[v](img); return img


def rounded(img, radius=0.22, inset=0.0):
    n = img.width
    pad = int(n * inset)
    small = img.resize((n - 2 * pad, n - 2 * pad), Image.LANCZOS)
    m = Image.new("L", small.size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, small.width - 1, small.height - 1), radius=int(small.width * radius), fill=255)
    out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    out.paste(small, (pad, pad), m)
    return out


def apply(root, v):
    def save(img, size, path):
        p = os.path.join(root, path); os.makedirs(os.path.dirname(p), exist_ok=True)
        img.resize((size, size), Image.LANCZOS).save(p)
    res = "app/androidApp/src/main/res"
    square = full(v)
    # adaptive icon: 108dp me se sirf beech ka ~66dp pakka dikhta hai, isliye kala chhoti
    art = layer(); ART[v](art)
    fg = layer(); n = int(S * 0.74); fg.paste(art.resize((n, n), Image.LANCZOS), ((S - n) // 2, (S - n) // 2))
    for name, k in (("mdpi", 1), ("hdpi", 1.5), ("xhdpi", 2), ("xxhdpi", 3), ("xxxhdpi", 4)):
        save(rounded(square), int(48 * k), f"{res}/mipmap-{name}/ic_launcher.png")
        save(rounded(square, radius=0.5), int(48 * k), f"{res}/mipmap-{name}/ic_launcher_round.png")
        save(fg, int(108 * k), f"{res}/mipmap-{name}/ic_launcher_foreground.png")
        save(backdrop(v), int(108 * k), f"{res}/mipmap-{name}/ic_launcher_background.png")
    for f in ("ic_launcher.xml", "ic_launcher_round.xml"):
        open(os.path.join(root, res, "mipmap-anydpi-v26", f), "w").write(
            '<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@mipmap/ic_launcher_background" />\n    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n</adaptive-icon>\n')
    for f in ("drawable-v24/ic_launcher_foreground.xml", "drawable/ic_launcher_background.xml"):
        p = os.path.join(root, res, f)
        if os.path.exists(p): os.remove(p)
    save(square, 1024, "app/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png")   # iOS khud gol karta hai
    # desktop: macOS icon ke chaaron or thodi khali jagah
    mac = rounded(square, radius=0.225, inset=0.095)
    save(mac, 512, "app/desktopApp/src/main/resources/icon.png")
    iconset = os.path.join(root, "app/desktopApp/build_iconset.iconset"); os.makedirs(iconset, exist_ok=True)
    for s in (16, 32, 128, 256, 512):
        mac.resize((s, s), Image.LANCZOS).save(f"{iconset}/icon_{s}x{s}.png")
        mac.resize((s * 2, s * 2), Image.LANCZOS).save(f"{iconset}/icon_{s}x{s}@2x.png")
    os.makedirs(os.path.join(root, "app/desktopApp/icons"), exist_ok=True)
    subprocess.run(["iconutil", "-c", "icns", iconset, "-o", os.path.join(root, "app/desktopApp/icons/JugnuClip.icns")], check=True)
    shutil.rmtree(iconset)
    for web in ("app/webApp/src/webMain/resources", "cloud/web-app/public"):
        save(rounded(square), 192, f"{web}/favicon.png")


if __name__ == "__main__":
    mode, where = sys.argv[1], sys.argv[2]
    if mode == "preview":
        sheet = Image.new("RGBA", (1800, 640), (240, 240, 244, 255))
        for i, v in enumerate("ABC"):
            im = full(v)
            sheet.alpha_composite(rounded(im).resize((520, 520), Image.LANCZOS), (40 + i * 600, 40))
            sheet.alpha_composite(rounded(im, radius=0.5).resize((48, 48), Image.LANCZOS), (275 + i * 600, 575))
        sheet.save(os.path.join(where, "icons.png"))
    else:
        apply(where, sys.argv[3] if len(sys.argv) > 3 else "05")
