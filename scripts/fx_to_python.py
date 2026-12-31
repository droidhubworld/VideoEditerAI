#!/usr/bin/env python3
"""App ke naye effects, dhundhle transition (FxExtra.kt) aur khulne wali animation (AnimExtra.kt) ka sutra -> makereel.py ka numba code. Inhe badlo to ise chalao:
    python3 scripts/fx_to_python.py            likho
    python3 scripts/fx_to_python.py --check    sirf dekho ki makereel.py taaza hai (alag ho to exit 1)
"""
import os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BASE = os.path.join(ROOT, "timeline/src/commonMain/kotlin/org/droidhubworld/timeline")
SHADER, EFFECTS = os.path.join(BASE, "preview/FxExtra.kt"), os.path.join(BASE, "model/Effects.kt")
ANIMS, SHADER2, JOINS = os.path.join(BASE, "model/ShaderAnim.kt"), os.path.join(BASE, "preview/AnimExtra.kt"), os.path.join(BASE, "model/Transitions.kt")
TARGET = os.environ.get("MAKEREEL", "/Volumes/MyExternalDrive/VideoEditor/Tools/makereel.py")
START, END = "# >>> fx_to_python.py se bana: haath se mat badlo", "# <<< fx_to_python.py"


def expr(e):
    e = re.sub(r"vec2\(", "V2(", e)
    e = re.sub(r"length\(V2\(", "hyp((", e)          # length(vec2(a, b)) -> hyp((a, b))
    e = e.replace("&&", " and ").replace("||", " or ")
    e = re.sub(r"\b([RGB])\(", r"\1(I, ", e)
    e = re.sub(r"\bfloat\(i\)", "float(i)", e)
    return re.sub(r"\batan\(", "atan2(", e)


def python(text):
    return lines(text[text.index("//BODY") + 6:text.index("//END")])


def lines(body):
    out, depth = [], 1
    for raw in body.split("\n"):
        line = raw.strip()
        if not line or line.startswith("//"):
            continue
        if line.startswith("}"):
            depth -= 1
            line = line[1:].strip()
            if not line:
                continue
        pad = "    " * depth
        m = re.fullmatch(r"(else )?if \((.*)\) \{", line)
        if m:
            out.append(f"{pad}{'elif' if m[1] else 'if'} {expr(m[2])}:"); depth += 1; continue
        if line == "else {":
            out.append(f"{pad}else:"); depth += 1; continue
        m = re.fullmatch(r"for \(int i = 0; i < (\d+); i\+\+\) \{", line)
        if m:
            out.append(f"{pad}for i in range({m[1]}):"); depth += 1; continue
        m = re.fullmatch(r"(?:float )?(\w+) (\+?=) (.*);", line)
        if not m:
            raise SystemExit(f"samajh nahi aaya: {line}")
        out.append(f"{pad}{m[1]} {m[2]} {expr(m[3])}")
    if depth != 1:
        raise SystemExit("brace barabar nahi")
    return "\n".join(out)


def raw(path, name):
    return re.search(rf'const val {name} = """(.*?)"""', open(path, encoding="utf-8").read(), re.S)[1]


def pro():
    """Premium effects (FxPro.kt ke hisse + Pro.kt ki soochi) -> makereel.py ka code."""
    path = os.path.join(BASE, "preview/FxPro.kt")
    part = lambda name: {b.split("\n", 1)[0].strip(): lines(b.split("\n", 1)[1]) if "\n" in b.strip() else "" for b in raw(path, name).split("\n== ")[1:]}
    rows = []
    for line in raw(os.path.join(BASE, "model/Pro.kt"), "RECIPES").strip().split("\n"):
        if not line.strip() or line.startswith("#"):
            continue
        c = [v.strip() for v in line.split("|")]; names, values = [], []
        for v in c[2:5]:
            v = v.split() or ["none"]; names.append(v[0]); values += [float(n) for n in v[1:]] + [0.0] * (5 - len(v))
        rows.append(f'    "p_{"".join(ch if ch.isalnum() else "_" for ch in c[0].lower())}": ({", ".join(map(repr, names))}, {values!r}),')
    text = "\n".join(f"_PRO_{n[4:]} = {{\n" + "".join(f"    {k!r}: {v!r},\n" for k, v in part(n).items()) + "}" for n in ("PRO_MOVES", "PRO_LOOKS", "PRO_OVERS"))
    # naye transitions: parda + chaal (FxJoin.kt, JoinPro.kt)
    jp = os.path.join(BASE, "preview/FxJoin.kt")
    more = lambda name: {b.split("\n", 1)[0].strip(): lines(b.split("\n", 1)[1]) for b in raw(jp, name).split("\n== ")[1:]}
    joins = []
    for line in raw(os.path.join(BASE, "model/JoinPro.kt"), "RECIPES").strip().split("\n"):
        if not line.strip() or line.startswith("#"):
            continue
        c = [v.strip() for v in line.split("|")]; num = lambda v: [float(n) for n in v]; pad = lambda v: v + [0.0] * (4 - len(v))
        f, mv, lk, ov = (c[i].split() or ["none"] for i in (2, 5, 6, 7))
        joins.append(f'    "j_{"".join(ch if ch.isalnum() else "_" for ch in c[0].lower())}": ({f[0]!r}, {pad(num(f[1:])) + pad(num(c[3].split())) + pad(num(c[4].split()))!r}, {(mv[0], lk[0], ov[0])!r}, {pad(num(mv[1:])) + pad(num(lk[1:])) + pad(num(ov[1:]))!r}),')
    table = lambda n, d: f"{n} = {{\n" + "".join(f"    {k!r}: {v!r},\n" for k, v in d.items()) + "}\n"
    tail = "JOIN_PRO = {   # app ka `JoinPro.LIST`: aakar, uske maan, (harkat, roop, parat), unke maan\n" + "\n".join(joins) + "\n}\n" + table("_JOIN_FIELDS", more("JOIN_FIELDS")) + "_JOIN_EDGE = " + repr(lines(raw(jp, "JOIN_EDGE"))) + "\n" \
        + f"_PRO_MOVES.update({more('JOIN_MOVES')!r})\n_PRO_LOOKS.update({more('JOIN_LOOKS')!r})\n_JOIN_TOOLS = {JOIN_TOOLS!r}\n" + JOIN_ENGINE
    return "PRO = {   # app ka `Pro.LIST`\n" + "\n".join(rows) + "\n}\n" + text + f"\n_PRO_BACK = {lines(raw(path, 'PRO_BACK'))!r}\n_PRO_TOOLS = {(TOOLS + PRO_TOOLS)!r}\n" + PRO_ENGINE + tail


def anims():
    """Khulne wali nayi animations (FxAnim.kt): {"a_naam": sutra}, `AnimPro.RECIPES` ke kram me."""
    parts = {b.split("\n", 1)[0].strip(): lines(b.split("\n", 1)[1]) for b in raw(os.path.join(BASE, "preview/FxAnim.kt"), "ANIM_PRO").split("\n== ")[1:]}
    return {"a_" + n: parts[n] for n in (l.split("|")[0].strip() for l in raw(os.path.join(BASE, "model/AnimPro.kt"), "RECIPES").strip().split("\n"))}


def ids(path, name):
    return re.findall(r'"(\w+)"', re.search(rf"val {name} = listOf\((.*?)\)\n", open(path, encoding="utf-8").read(), re.S)[1])


# `JOIN_TOOLS` (FxJoin.kt) ki nakal
JOIN_TOOLS = '''
    sign1 = J(lambda v: -1.0 if v < 0 else 1.0)

    @J
    def ngon(u, v, n, o):
        a = atan2(v, u) + o; s = 6.2832 / n
        return hyp((u, v)) * cos(a - s * floor(a / s + 0.5))

    @J
    def starr(u, v, n, deep):
        a = (atan2(v, u) + 1.5708) / 6.2832 * n; h = abs(fract(a + 0.5) - 0.5) * 6.2832 / n; f = 3.14159 / n
        return hyp((u, v)) * (cos(h) * deep * sin(f) + sin(h) * (1.0 - deep * cos(f))) / (deep * sin(f))

    @J
    def heartr(u, v):
        q = hyp((u, v)) + 0.0001; k = -v / q * (abs(u) / q + 0.0001) ** 0.6667; r = sqrt(1.0 + k)
        for _ in range(3):
            r = sqrt(max(0.2, 1.0 + k * r ** 1.6667))
        return q / r

    @J
    def gauge(u, v, k):
        if k < 0.5: return hyp((u, v))
        if k < 1.5: return abs(u) + abs(v)
        if k < 2.5: return max(abs(u), abs(v))
        if k < 3.5: return heartr(u, v)
        if k < 4.5: return starr(u, v, 5.0, 0.45)
        if k < 5.5: return ngon(u, v, 6.0, 0.0)
        if k < 6.5: return ngon(u, v, 3.0, 1.5708)
        if k < 7.5: return min(max(abs(u), abs(v) * 3.0), max(abs(v), abs(u) * 3.0))
        if k < 8.5: return hyp((u, v)) / (0.78 + 0.22 * cos(atan2(v, u) * 5.0))
        if k < 9.5: return ngon(u, v, 5.0, 1.5708)
        if k < 10.5: return starr(u, v, 12.0, 0.75)
        if k < 11.5: return starr(u, v, 4.0, 0.2)
        if k < 12.5: return ngon(u, v, 8.0, 0.3927)
        return hyp((u, v * 1.9))

    @J
    def wide(k):
        for top, w in ((0.5, 1.0), (1.5, 1.42), (2.5, 1.0), (3.5, 1.6), (4.5, 2.3), (6.5, 1.0), (7.5, 2.2), (8.5, 1.9), (9.5, 1.0), (10.5, 1.4), (11.5, 5.2), (12.5, 1.0)):
            if k < top: return w
        return 1.9

    inkc = J(lambda h, o, k: 0.0 if h < -1.5 else (1.0 if h < -0.5 else mix(1.0, hu(h, o), k)))
'''
JOIN_ENGINE = '''

def veil_engine(field):
    return one_by_one("veil:" + field, lambda: _veil_engine(field))


def _veil_engine(field):
    # naye transition ka parda, app ke `joinCore` jaisa: jaati tasveer `I` aati `N` ke upar -> `O`
    code = "def make():\\n" + _PRO_TOOLS + _JOIN_TOOLS + """
    @numba.njit(fastmath=True)
    def field(x, y, asp, p, a1, a2, a3, a4):
        cx = (x - 0.5) * asp; cy = y - 0.5; q = hyp((cx, cy)); d = 0.0
""" + _deeper(_JOIN_FIELDS[field]) + """
        return d

    @numba.njit(fastmath=True)
    def veil(I, x, y, p, asp, a1, a2, a3, a4, b1, b2, b3, b4, c1, c2, c3, c4):
""" + _deeper(_JOIN_EDGE) + """
        return min(cl(r), al), min(cl(g), al), min(cl(b), al), al

    @numba.njit(parallel=True, fastmath=True)
    def frame(I, N, O, p, v):
        H, W = I.shape[0], I.shape[1]
        for j in numba.prange(H):
            for i in range(W):
                r, g, b, a = veil(I, (i + 0.5) / W, (j + 0.5) / H, p, W / H, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11])
                O[j, i, 0] = int(r * 255 + N[j, i, 0] * (1 - a) + 0.5); O[j, i, 1] = int(g * 255 + N[j, i, 1] * (1 - a) + 0.5); O[j, i, 2] = int(b * 255 + N[j, i, 2] * (1 - a) + 0.5)
    return frame
"""
    space = {}
    exec(compile(code, "transition", "exec"), space)
    return space["make"]()


def veil_frame(name, old, new, out, p):
    """Naye transition ka parda: `p` = 0..1 kitna guzra."""
    import numpy as np
    field, v = JOIN_PRO[name][:2]
    if p <= 0 or p >= 1:
        out[:] = old if p <= 0 else new
    elif field == "cut":
        a = max(0.0, min(1.0, (0.5 - p) / max(v[4], 0.0015) + 0.5)); out[:] = (old * a + new * (1 - a) + 0.5).astype(np.uint8)
    else:
        veil_engine(field)(old, new, out, float(p), np.array(v, np.float64))


def joint_moves(name):
    return JOIN_PRO[name][2] != ("none", "none", "none")


def joint_frame(name, now, out, p):
    """Poori tasveer ki chaal (`JoinPro.fx`)."""
    import numpy as np
    x = max(0.0, min(1.0, 1 - abs(2 * p - 1))); parts = JOIN_PRO[name][2]
    one_by_one("pro:" + "/".join(parts), lambda: _pro_engine(*parts))(now, out, float(p), 99.0, float(x * x * (3 - 2 * x)), np.array(JOIN_PRO[name][3], np.float64))
'''

# dono engine ke saanjhe sutra (shader ke chhote function)
TOOLS = '''    import numba
    from math import sin, cos, exp, floor, sqrt, atan2
    J = numba.njit(inline="always", fastmath=True)
    step = J(lambda e, v: 1.0 if v >= e else 0.0)
    fract = J(lambda v: v - floor(v))
    mod = J(lambda v, n: v - n * floor(v / n))
    clamp = J(lambda v, a, b: a if v < a else (b if v > b else v))
    mix = J(lambda a, b, k: a + (b - a) * k)
    cl = J(lambda v: 0.0 if v < 0 else (1.0 if v > 1 else v))
    sq = J(lambda v: v * v)
    pk = J(lambda c, a, b: a if c > 0.5 else b)
    hyp = J(lambda v: sqrt(v[0] * v[0] + v[1] * v[1]))
    h1 = J(lambda a, b: fract(a * 0.618034 + b * 0.754878 + 0.13))
    h2 = J(lambda a, b: fract(a * 0.569840 + b * 0.381966 + 0.57))
    h3 = J(lambda a, b: fract(sin(a * 12.9898 + b * 78.233) * 43758.5453))
    sm = J(lambda v: cl(v) * cl(v) * (3.0 - 2.0 * cl(v)))
    beat = J(lambda t, n, fast: sq(1.0 - min(1.0, fract(t * n) * fast)))
    edge = J(lambda r, a, w: cl((r - a) / w))
    near1 = J(lambda d, w: cl(1.0 - abs(d) / w))
    box = J(lambda px, py, hw, hh, rad: cl((rad - hyp((max(abs(px) - hw + rad, 0.0), max(abs(py) - hh + rad, 0.0)))) / 0.004 + 0.5))
    dot1 = J(lambda px, py, rad, soft: cl((rad - hyp((px, py))) / soft))

    no = J(lambda n, k: 1.0 if abs(n - k) >= 0.5 else 0.0)

    @J
    def seg(px, py, ax, ay, bx, by, w):
        u = bx - ax; v = by - ay; s = cl(((px - ax) * u + (py - ay) * v) / (u * u + v * v))
        return cl((w - hyp((px - ax - u * s, py - ay - v * s))) / (w * 0.7) + 0.5)

    @J
    def dig(px, py, n, w):
        a = seg(px, py, 0.0, 0.0, 0.5, 0.0, w) * no(n, 1.0) * no(n, 4.0)
        a = max(a, seg(px, py, 0.5, 0.0, 0.5, 0.5, w) * no(n, 5.0) * no(n, 6.0))
        a = max(a, seg(px, py, 0.5, 0.5, 0.5, 1.0, w) * no(n, 2.0))
        a = max(a, seg(px, py, 0.0, 1.0, 0.5, 1.0, w) * no(n, 1.0) * no(n, 4.0) * no(n, 7.0))
        a = max(a, seg(px, py, 0.0, 0.5, 0.0, 1.0, w) * step(0.5, 1.0 - mod(n, 2.0)) * no(n, 4.0))
        a = max(a, seg(px, py, 0.0, 0.0, 0.0, 0.5, w) * no(n, 1.0) * no(n, 2.0) * no(n, 3.0) * no(n, 7.0))
        return max(a, seg(px, py, 0.0, 0.5, 0.5, 0.5, w) * no(n, 0.0) * no(n, 1.0) * no(n, 7.0))

    @J
    def heart(px, py, size):
        u = px / size; v = 0.25 - py / size; a = u * u + v * v - 1.0
        return cl(0.5 - (a * a * a - u * u * v * v * v) * 16.0)

    @J
    def spark(px, py, size):
        a = abs(px) / size; d = abs(py) / size
        return cl(1.0 - a) * cl(1.0 - d) * cl(0.05 / (a * d * 8.0 + 0.05))

    @J
    def pick(I, x, y, c):   # shader ki tarah do-do bindu ke beech narm
        H, W = I.shape[0], I.shape[1]
        fx = min(max(x * W - 0.5, 0.0), W - 1.0); fy = min(max(y * H - 0.5, 0.0), H - 1.0)
        a = int(fx); d = int(fy); a2 = min(a + 1, W - 1); d2 = min(d + 1, H - 1); u = fx - a; v = fy - d
        return ((I[d, a, c] * (1 - u) + I[d, a2, c] * u) * (1 - v) + (I[d2, a, c] * (1 - u) + I[d2, a2, c] * u) * v) / 255.0
    R = J(lambda I, x, y: pick(I, x, y, 0))
    G = J(lambda I, x, y: pick(I, x, y, 1))
    B = J(lambda I, x, y: pick(I, x, y, 2))

    cloud = J(lambda a, b: cl(0.5 + 0.2 * sin(a * 5.3 + 1.9 * sin(b * 4.1 + 1.0)) + 0.2 * sin(b * 6.7 + 1.7 * sin(a * 4.9 + 2.0)) + 0.1 * sin((a + b) * 13.0 + 2.0 * sin(a * 9.0))))
    inside = J(lambda ux, uy: 1.0 if 0.0 <= ux <= 1.0 and 0.0 <= uy <= 1.0 else 0.0)
'''

PRO_TOOLS = '''
    @J
    def n1(a, b):
        u = fract(a * 0.1031); v = fract(b * 0.1030); w = fract(a * 0.0973)
        d = u * (v + 3.33) + v * (w + 3.33) + w * (u + 3.33)
        return fract((u + v + 2.0 * d) * (w + d))

    @J
    def vn(a, b):
        i = floor(a); j = floor(b); u = sm(a - i); v = sm(b - j)
        return mix(mix(n1(i, j), n1(i + 1.0, j), u), mix(n1(i, j + 1.0), n1(i + 1.0, j + 1.0), u), v)
    fb = J(lambda a, b: 0.55 * vn(a, b) + 0.3 * vn(a * 2.1 + 7.0, b * 2.1 + 3.0) + 0.15 * vn(a * 4.3 + 1.0, b * 4.3 + 9.0))
    mir = J(lambda u: 1.0 - abs(mod(u, 2.0) - 1.0))
    hu = J(lambda h, o: 1.0 if h < 0.0 else cl(abs(fract(h + o) * 6.0 - 3.0) - 1.0))
    inn = J(lambda a, b: cl(min(min(a, 1.0 - a), min(b, 1.0 - b)) * 400.0 + 1.0))
'''
PRO_ENGINE = '''

def pro_engine(name, clear=False):
    return one_by_one("pro:" + "/".join(PRO[name][:3]) + (":clear" if clear else ""), lambda: _pro_engine(*PRO[name][:3], clear))


def _pro_engine(move, look, over, clear=False):
    """Premium effect ke ek jod (harkat + roop + parat) ka hisaab, app ke `proCore` ke kram me. Pehli baar banne me kuchh second.
    `clear` = overlay: chaar rang (paardarshita me guna kiye hue), khaali jagah kaali nahi paardarshi."""
    go = _PRO_MOVES[move]
    code = "def make():\\n" + _PRO_TOOLS + (_JOIN_TOOLS if "inkc(" in _PRO_LOOKS[look] else "") + "\\n    A = J(lambda I, x, y: pick(I, x, y, 3))\\n    CLEAR = " + ("1.0" if clear else "0.0") + """
    @numba.njit(fastmath=True)
    def one(I, x, y, t, left, asp, m, a1, a2, a3, a4, b1, b2, b3, b4, c1, c2, c3, c4):
        cx = (x - 0.5) * asp; cy = y - 0.5; q = hyp((cx, cy)); px = cx; py = cy; vis = 1.0; wht = 0.0; bk = 0.0; clear = CLEAR
""" + _deeper(go) + """
        ux = 0.5 + px / asp; uy = 0.5 + py
        r = R(I, ux, uy); g = G(I, ux, uy); b = B(I, ux, uy); br = r; bg = g; bb = b; l = 0.299 * r + 0.587 * g + 0.114 * b
""" + _deeper(_PRO_LOOKS[look]) + """
        r = mix(br, r, m); g = mix(bg, g, m); b = mix(bb, b, m)
""" + (_deeper(_PRO_BACK) if "bk = 1.0" in go else "        r = r * vis; g = g * vis; b = b * vis") + """
ALPHA        r = cl(r + wht); g = cl(g + wht); b = cl(b + wht); br = r; bg = g; bb = b
""" + _deeper(_PRO_OVERS[over]) + """
        return clamp(mix(br, r, m), 0.0, al), clamp(mix(bg, g, m), 0.0, al), clamp(mix(bb, b, m), 0.0, al), al

    @numba.njit(parallel=True, fastmath=True)
    def frame(I, O, t, left, m, v):
        H, W = I.shape[0], I.shape[1]
        for j in numba.prange(H):
            for i in range(W):
                r, g, b, a = one(I, (i + 0.5) / W, (j + 0.5) / H, t, left, W / H, m, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11])
                O[j, i, 0] = int(r * 255 + 0.5); O[j, i, 1] = int(g * 255 + 0.5); O[j, i, 2] = int(b * 255 + 0.5)
LAST    return frame
"""
    code = code.replace("ALPHA", "        al = cl(A(I, ux, uy) * vis + abs(wht) * (1.0 - vis))\\n" if clear else "        al = 1.0\\n").replace("LAST", "                O[j, i, 3] = int(a * 255 + 0.5)\\n" if clear else "")
    space = {}
    exec(compile(code, "premium effect", "exec"), space)
    return space["make"]()


def _deeper(code):
    return "\\n".join("    " + v for v in code.split("\\n"))


def pro_frame(name, now, out, t, left, k, clear=False):
    import numpy as np
    pro_engine(name, clear)(now, out, float(t), float(left), float(k), np.array(PRO[name][3], np.float64))
'''


def block():
    deep = lambda path: "\n".join("    " + v for v in python(open(path, encoding="utf-8").read()).split("\n"))
    start = "        r = R(I, x, y); g = G(I, x, y); b = B(I, x, y); br = r; bg = g; bb = b\n        cx = (x - 0.5) * asp; cy = y - 0.5; q = hyp((cx, cy)); l = 0.299 * r + 0.587 * g + 0.114 * b"
    return f'''{START}
EXTRA = {ids(EFFECTS, "EXTRA")!r}   # app ka `Effects.EXTRA` (uKind 120..)
JOIN_FX = {ids(JOINS, "BLUR")!r}   # app ka `Transitions.BLUR` (uKind 160..)
OPENING = {ids(ANIMS, "MORE") + ids(ANIMS, "UNFOLD") + ids(ANIMS, "LIGHT") + list(anims())!r}   # app ka `ShaderAnim.kind` (uKind 200..)
_ENGINES, _ENGINE_LOCK = {{}}, threading.RLock()


def one_by_one(name, make):
    """Scene alag-alag dhaagon me bante hain, par numba do dhaagon se ek saath chale to poora kaam gir jata hai: banana aur chalana ek samay me ek."""
    with _ENGINE_LOCK:
        if name not in _ENGINES:
            run_ = make()

            def safe(*a):
                if name == "fx" and len(a) == 5:   # effect ke apne slider: na diye hon to jaisa bana hai
                    a += (0.0, 0.0, 0.0)
                with _ENGINE_LOCK:
                    run_(*a)
            _ENGINES[name] = safe
        return _ENGINES[name]


def extra_engine():
    return one_by_one("fx", _extra_engine)


def anim_engine():
    return one_by_one("anim", _anim_engine)


def anim_run(name, I, O, t, p):
    """Khulne wali animation `name` ka ek pal: purani ek saanjhe code se, `ANIM_PRO` wali apne alag se (sirf jo lagi ho wahi banti hai)."""
    if name in ANIM_PRO:
        one_by_one("anim:" + name, lambda: _anim_pro(name))(I, O, float(t), float(p))
    else:
        anim_engine()(I, O, 200.0 + OPENING.index(name), t, p)


def _anim_pro(name):
    code = "def make():\\n" + _PRO_TOOLS + _JOIN_TOOLS + """
    A = J(lambda I, x, y: pick(I, x, y, 3))

    @numba.njit(fastmath=True)
    def one(I, x, y, t, asp, p):
        r = R(I, x, y); g = G(I, x, y); b = B(I, x, y); br = r; bg = g; bb = b; cx = (x - 0.5) * asp; cy = y - 0.5; q = hyp((cx, cy)); l = 0.299 * r + 0.587 * g + 0.114 * b
        o = 1.0 - p; e = o * o; n = floor(t * 24.0 + 0.001); c = 1.0; ax = x; ay = y
""" + _deeper(ANIM_PRO[name]) + """
        done = step(0.9995, p); al = A(I, pk(done, x, ax), pk(done, y, ay)); c = cl(mix(c, 1.0, done))
        return clamp(mix(r, br, done), 0.0, al) * c, clamp(mix(g, bg, done), 0.0, al) * c, clamp(mix(b, bb, done), 0.0, al) * c, al * c

    @numba.njit(parallel=True, fastmath=True)
    def frame(I, O, t, p):
        H, W = I.shape[0], I.shape[1]
        for j in numba.prange(H):
            for i in range(W):
                r, g, b, a = one(I, (i + 0.5) / W, (j + 0.5) / H, t, W / H, p)
                O[j, i, 0] = int(r * 255 + 0.5); O[j, i, 1] = int(g * 255 + 0.5); O[j, i, 2] = int(b * 255 + 0.5); O[j, i, 3] = int(a * 255 + 0.5)
    return frame
"""
    space = {{}}
    exec(compile(code, "khulne wali animation", "exec"), space)
    return space["make"]()


def _extra_engine():
    """Naye effects aur dhundhle transition ka hisaab (app ke FxExtra.kt ka hi sutra), numba se: poore frame par ek saath. Pehli baar banne me kuchh second."""
{TOOLS}
    @numba.njit(fastmath=True)
    def one(I, x, y, k, t, asp, m, gl1, tu1, si1):
{start}; own = 0.0
{deep(SHADER)}
        mm = pk(own, 1.0, m)
        return cl(mix(br, r, mm)), cl(mix(bg, g, mm)), cl(mix(bb, b, mm))

    @numba.njit(parallel=True, fastmath=True)
    def frame(I, O, k, t, m, gl1, tu1, si1):
        H, W = I.shape[0], I.shape[1]
        for j in numba.prange(H):
            for i in range(W):
                r, g, b = one(I, (i + 0.5) / W, (j + 0.5) / H, k, t, W / H, m, gl1, tu1, si1)
                O[j, i, 0] = int(r * 255 + 0.5); O[j, i, 1] = int(g * 255 + 0.5); O[j, i, 2] = int(b * 255 + 0.5)
    return frame


def _anim_engine():
    """Shader wali khulne wali animation (AnimExtra.kt): `I`, `O` = R, G, B, paardarshita (rang pehle se paardarshita me guna, shader jaisa); `p` = kitna khula."""
{TOOLS}
    A = J(lambda I, x, y: pick(I, x, y, 3))

    @numba.njit(fastmath=True)
    def one(I, x, y, k, t, asp, p):
{start}
        o = 1.0 - p; e = o * o; n = floor(t * 24.0 + 0.001); c = 1.0; ax = x; ay = y
{deep(SHADER2)}
        done = step(0.9995, p); al = A(I, pk(done, x, ax), pk(done, y, ay)); c = cl(mix(c, 1.0, done))
        return clamp(mix(r, br, done), 0.0, al) * c, clamp(mix(g, bg, done), 0.0, al) * c, clamp(mix(b, bb, done), 0.0, al) * c, al * c

    @numba.njit(parallel=True, fastmath=True)
    def frame(I, O, k, t, p):
        H, W = I.shape[0], I.shape[1]
        for j in numba.prange(H):
            for i in range(W):
                r, g, b, a = one(I, (i + 0.5) / W, (j + 0.5) / H, k, t, W / H, p)
                O[j, i, 0] = int(r * 255 + 0.5); O[j, i, 1] = int(g * 255 + 0.5); O[j, i, 2] = int(b * 255 + 0.5); O[j, i, 3] = int(a * 255 + 0.5)
    return frame


ANIM_PRO = {anims()!r}   # app ke `AnimPro` ka sutra
{pro()}{END}'''


def main():
    s = open(TARGET, encoding="utf-8").read(); new = block()
    if START not in s:
        raise SystemExit("makereel.py me jagah nahi mili (START nishaan)")
    i, j = s.index(START), s.index(END) + len(END)
    if "--check" in sys.argv:
        sys.exit(0 if s[i:j] == new else print("makereel.py purana hai: python3 scripts/fx_to_python.py") or 1)
    tmp = TARGET + ".tmp"; open(tmp, "w", encoding="utf-8").write(s[:i] + new + s[j:]); compile(s[:i] + new + s[j:], TARGET, "exec"); os.replace(tmp, TARGET); print("likha:", len(new))


if __name__ == "__main__":
    main()
