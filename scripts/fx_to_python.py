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
    body = text[text.index("//BODY") + 6:text.index("//END")]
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


def ids(path, name):
    return re.findall(r'"(\w+)"', re.search(rf"val {name} = listOf\((.*?)\)\n", open(path, encoding="utf-8").read(), re.S)[1])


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


def block():
    deep = lambda path: "\n".join("    " + v for v in python(open(path, encoding="utf-8").read()).split("\n"))
    start = "        r = R(I, x, y); g = G(I, x, y); b = B(I, x, y); br = r; bg = g; bb = b\n        cx = (x - 0.5) * asp; cy = y - 0.5; q = hyp((cx, cy)); l = 0.299 * r + 0.587 * g + 0.114 * b"
    return f'''{START}
EXTRA = {ids(EFFECTS, "EXTRA")!r}   # app ka `Effects.EXTRA` (uKind 120..)
JOIN_FX = {ids(JOINS, "BLUR")!r}   # app ka `Transitions.BLUR` (uKind 160..)
OPENING = {ids(ANIMS, "MORE") + ids(ANIMS, "UNFOLD") + ids(ANIMS, "LIGHT")!r}   # app ka `ShaderAnim.kind` (uKind 200..)
_ENGINES, _ENGINE_LOCK = {{}}, threading.RLock()


def one_by_one(name, make):
    """Scene alag-alag dhaagon me bante hain, par numba do dhaagon se ek saath chale to poora kaam gir jata hai: banana aur chalana ek samay me ek."""
    with _ENGINE_LOCK:
        if name not in _ENGINES:
            run_ = make()

            def safe(*a):
                with _ENGINE_LOCK:
                    run_(*a)
            _ENGINES[name] = safe
        return _ENGINES[name]


def extra_engine():
    return one_by_one("fx", _extra_engine)


def anim_engine():
    return one_by_one("anim", _anim_engine)


def _extra_engine():
    """Naye effects aur dhundhle transition ka hisaab (app ke FxExtra.kt ka hi sutra), numba se: poore frame par ek saath. Pehli baar banne me kuchh second."""
{TOOLS}
    @numba.njit(fastmath=True)
    def one(I, x, y, k, t, asp, m):
{start}; own = 0.0
{deep(SHADER)}
        mm = pk(own, 1.0, m)
        return cl(mix(br, r, mm)), cl(mix(bg, g, mm)), cl(mix(bb, b, mm))

    @numba.njit(parallel=True, fastmath=True)
    def frame(I, O, k, t, m):
        H, W = I.shape[0], I.shape[1]
        for j in numba.prange(H):
            for i in range(W):
                r, g, b = one(I, (i + 0.5) / W, (j + 0.5) / H, k, t, W / H, m)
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
{END}'''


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
