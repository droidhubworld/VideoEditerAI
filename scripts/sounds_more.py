"""Naye sound effects (user, 31 disambar: kuchh anokhe, kuchh chalan wale, kuchh mazedaar). Sab ganit se, bahar ki koi recording nahi.
`make_sounds.py` inhe apni soochi ke BAAD jodta hai, taaki purani file ek bhi bit na badlein. Yahan ka shor (`G`) alag hai."""
import numpy as np

R = 44100
G = np.random.default_rng(1231)
T = lambda s: np.arange(int(s * R)) / R
N = lambda s: G.uniform(-1, 1, int(s * R))


def osc(f, s=None):
    f = np.full(int(s * R), float(f)) if np.isscalar(f) else f
    return np.sin(2 * np.pi * np.cumsum(f) / R)
def saw(f, s=None, top=14):
    f = np.full(int(s * R), float(f)) if np.isscalar(f) else f
    p = 2 * np.pi * np.cumsum(f) / R
    return sum(np.sin(p * k) / k * (f * k < 15000) for k in range(1, top + 1)) * .6
def dec(s, k): return np.exp(-T(s) * k)
def env(s, a=.01, r=.05):
    x = np.ones(int(s * R)); i, j = max(1, int(a * R)), max(1, int(r * R)); x[:i] = np.linspace(0, 1, i); x[-j:] *= np.linspace(1, 0, j); return x
def cut(x, lo=0, hi=20000, soft=.25):
    """`lo`..`hi` Hz rakho; kinare narm (log scale par)."""
    n = len(x) * 2; f = np.maximum(np.fft.rfftfreq(n, 1 / R), 1.0); g = np.ones_like(f)
    if lo > 0: g *= 1 / (1 + np.exp(-(np.log2(f / lo)) / soft))
    if hi < 20000: g *= 1 / (1 + np.exp((np.log2(f / hi)) / soft))
    return np.fft.irfft(np.fft.rfft(x, n) * g, n)[:len(x)]
def form(x, *peaks):
    """Muh jaisi goonj: (Hz, chaudai, kitna)."""
    n = len(x) * 2; f = np.fft.rfftfreq(n, 1 / R); g = sum(a * np.exp(-((f - c) / w) ** 2) for c, w, a in peaks) + .02
    return np.fft.irfft(np.fft.rfft(x, n) * g, n)[:len(x)]
def soft(x, r=.012):
    """Ant achanak na kate ("tak" na sunai de)."""
    j = min(len(x) // 4, int(r * R)); x = x.copy(); x[len(x) - j:] *= np.linspace(1, 0, j); return x
def mix(s, *parts):
    o = np.zeros(int(s * R))
    for at, x in parts:
        x = soft(x)
        i = int(at * R); n = min(len(x), len(o) - i)
        if n > 0: o[i:i + n] += x[:n]
    return o
def room(x, s=.25, wet=.3, k=9):
    """Chhote kamre ki goonj."""
    x = soft(x, .05); h = N(s) * dec(s, k); h[0] = 0; n = len(x) + len(h); w = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(h, n), n)
    w /= max(1e-9, np.abs(w).max()); return np.concatenate([x, np.zeros(len(h))]) / max(1e-9, np.abs(x).max()) + w * wet
def echo(x, gap, times, fall, s): return mix(s, *[(gap * i, x * fall ** i) for i in range(times)])
def ring(f, s, k=5, parts=((1, 1), (2.76, .5), (5.4, .25), (8.9, .12))): return sum(a * osc(f * m, s) * dec(s, k * (1 + .5 * i)) for i, (m, a) in enumerate(parts) if f * m < 18000)
def glide(a, b, s, p=1.0): return a * (b / a) ** ((T(s) / s) ** p)
PENTA = [0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24]
note = lambda base, i: base * 2 ** (PENTA[i % 11] / 12) * (1 if i < 11 else 4)


# ---- JugnuClip ke apne: jugnu, raat, roshni ----
def firefly_glow():
    x = mix(1.7, *[(.09 * i, ring(note(1046, i), 1.0, 6) * (.5 + .05 * i) * (1 + .5 * osc(11 + i, 1.0))) for i in range(8)]); return room(x, .5, .35, 6)
def firefly_blink():
    a = osc(glide(1900, 2900, .16, .5)) * dec(.16, 24); b = osc(glide(2500, 3900, .2, .5)) * dec(.2, 20); return room(mix(.5, (0, a), (.17, b * .9)), .3, .3)
def swarm():
    p = [(G.uniform(0, 1.7), osc(glide(f := G.uniform(1800, 5200), f * G.uniform(1.1, 1.5), .09)) * dec(.09, 38) * G.uniform(.2, 1)) for _ in range(60)]; return room(mix(2.0, *p) * np.minimum(1, T(2.0) * 3), .4, .4, 7)
def lantern():
    strike = cut(N(.35), 2500, 9000) * dec(.35, 12) * (1 + osc(70, .35)) * .5; ch = sum(osc(f, 1.8) for f in (220, 277.2, 329.6, 440, 659.3)) * np.minimum(1, T(1.8) * 1.6) * dec(1.8, 1.1) * env(1.8, .01, .9) * .3
    return room(mix(2.1, (0, strike), (.18, ch)), .4, .25, 6)
def moon_drop():
    d = lambda f: osc(f * (1 + .9 * np.exp(-T(.22) * 60))) * dec(.22, 20); return echo(mix(.75, *[(.17 * i, d(note(523, k)) * (1 - .12 * i)) for i, k in enumerate((8, 6, 5, 3))]), .29, 4, .42, 1.8)
def magic_dust(): return room(mix(1.5, *[(.045 * i + G.uniform(0, .012), ring(note(1568, 10 - i % 11) * (.5 if i > 10 else 1), .5, 11) * (1 - i * .03)) for i in range(20)]), .5, .4, 6)
def time_bend():
    s = 1.3; f = 700 * 2 ** (-2.6 * np.sin(np.pi * T(s) / s) ** 2); x = saw(f, top=6) * osc(f * .503) + cut(N(s), 200, 4000) * .35; return x * np.sin(np.pi * T(s) / s) ** .7
def sweep(x, centre, wide):
    """Chalti goonj: `centre` (0..1 -> Hz ki soochi), `wide` octave me."""
    n, h = 1024, 256; w = np.hanning(n); y = np.pad(x, (n, n)); o = np.zeros(len(y)); f = np.maximum(np.fft.rfftfreq(n, 1 / R), 20)
    for k in range(0, len(y) - n, h):
        g = sum(np.exp(-(np.log2(f / c) / wide) ** 2) for c in centre(min(1, max(0, (k - n / 2) / len(x))))); o[k:k + n] += np.fft.irfft(np.fft.rfft(y[k:k + n] * w) * g, n) * w
    return o[n:n + len(x)]
def rubber_whoosh():
    s = .75; up = lambda u: np.sin(np.pi * u); x = N(s) * .8 + saw(95 * (1 + .5 * np.sin(np.pi * T(s) / s)), top=40) * .9
    return sweep(x, lambda u: (320 + 900 * up(u), 800 + 2300 * up(u)), .16) * np.sin(np.pi * T(s) / s) ** 1.2
def night_bloom():
    s = 1.3; a = mix(s, *[(0, ring(f, s, 3.2)) for f in (392, 587.3, 784)])[::-1] * (T(s) / s); return room(mix(2.0, (0, a), (s - .01, ring(1174.7, .6, 7))), .5, .35, 5)
def star_zip():
    s = .42; return room((osc(glide(5200, 620, s, .7)) + .5 * osc(glide(7800, 930, s, .7))) * dec(s, 7) * (1 + .6 * osc(38, s)), .3, .35)
def dream_portal():
    s = 1.8; x = sum(osc(f * (1 + .012 * osc(5.5 + i, s)) * (1 + .25 * T(s) / s)) for i, f in enumerate((330, 415, 494, 622))) * np.sin(np.pi * T(s) / s) ** 1.2; return x * (1 + .45 * osc(8, s)) + cut(N(s), 3000, 12000) * .12 * np.sin(np.pi * T(s) / s) ** 2


# ---- Mazedaar ----
def boing():
    s = .95; return (osc(150 * (1 + .55 * np.exp(-T(s) * 3) * osc(glide(24, 11, s)))) + .5 * osc(302 * (1 + .5 * np.exp(-T(s) * 3) * osc(glide(24, 11, s))))) * dec(s, 3.6)
def slide_up():
    s = .7; return (osc(glide(480, 1700, s, .9) * (1 + .012 * osc(7, s))) + cut(N(s), 1500, 6000) * .05) * env(s, .03, .06)
def slide_down():
    s = .85; return (osc(glide(1700, 330, s, 1.15) * (1 + .014 * osc(7, s))) + cut(N(s), 1200, 5000) * .05) * env(s, .03, .1)
def cartoon_run():
    at, gap, p = 0.0, .13, []
    for i in range(17): p.append((at, osc((330 if i % 2 else 430) * (1 + .7 * np.exp(-T(.08) * 70))) * dec(.08, 42))); at += gap; gap = max(.045, gap * .88)
    return mix(at + .1, *p, (at - .02, osc(glide(500, 1500, .1)) * dec(.1, 18)))
def squeaky():
    a = lambda f, s: saw(f * (1 + .22 * np.sin(np.pi * T(s) / s)) * (1 + .02 * osc(42, s)), top=5) * np.sin(np.pi * T(s) / s) ** .5; return mix(.5, (0, a(1500, .17)), (.22, a(1250, .22) * .9))
def sad_trombone():
    def w(f, s, bend=0): x = saw(f * (1 - bend * T(s) / s) * (1 + .018 * osc(5.6, s) * np.minimum(1, T(s) * 3)), top=12) * env(s, .04, .08); return form(x, (520, 260, 1), (1150, 340, .6), (2300, 500, .18))
    return mix(2.5, (0, w(311, .4)), (.42, w(293.7, .4)), (.84, w(277.2, .4)), (1.26, w(261.6, 1.15, .13)))
def quack():
    def q(f, s): return form(saw(f * (1 - .22 * T(s) / s) * (1 + .05 * osc(31, s)), top=26), (820, 170, .9), (1650, 260, 1), (2900, 400, .5)) * np.sin(np.pi * T(s) / s) ** .45
    return mix(.6, (0, q(265, .2)), (.27, q(240, .25)))
def robot_giggle(): return mix(1.1, *[(.12 * i, form(saw(420 * 2 ** (-(i % 4) / 9) * (1.12 if i > 3 else 1) * (1 + .1 * np.sin(np.pi * T(.09) / .09)), top=20), (750, 200, 1), (1900, 350, .7)) * env(.09, .008, .03)) for i in range(8)])
def whoopee():
    s = .85; f = 92 * (1 - .35 * T(s) / s) * (1 + .16 * osc(17, s) + .1 * cut(N(s), 0, 30) * 8); x = np.sign(np.sin(2 * np.pi * np.cumsum(f) / R) - .35) * (1 + .5 * N(s)); return cut(x, 70, 1500) * env(s, .01, .16) * (1 - .4 * T(s) / s)
def gulp(): return mix(.4, (0, osc(glide(520, 170, .12)) * np.sin(np.pi * T(.12) / .12)), (.13, osc(glide(150, 780, .17, 1.6)) * np.sin(np.pi * T(.17) / .17) ** .8))
def bonk(): return room(osc(330 * (1 + .3 * np.exp(-T(.25) * 50))) * dec(.25, 22) + .6 * osc(842, .25) * dec(.25, 34) + cut(N(.25), 800, 4000) * dec(.25, 120) * .5, .15, .2, 20)
def alien_talk(): return mix(1.25, *[(.115 * i, form(saw(glide(a := G.uniform(180, 520), a * G.uniform(.6, 1.9), .1), top=22) * (1 + .7 * osc(90, .1)), (G.uniform(400, 900), 180, 1), (G.uniform(1200, 2600), 300, .8)) * env(.1, .01, .03)) for i in range(10)])
def machhar():
    s = 2.0; near = np.exp(-((T(s) - 1.05) / .42) ** 2); f = 620 * (1.07 - .12 / (1 + np.exp(-(T(s) - 1.05) * 9))) * (1 + .018 * cut(N(s), 0, 12) * 12); return form(saw(f, top=16), (700, 420, 1), (2100, 700, .7), (4200, 900, .3)) * (near + .03)
def cooker():
    s = 1.9; e = np.minimum(1, T(s) * 5) * np.minimum(1, (s - T(s)) * 3.2); w = osc(2350 * (1 + .012 * osc(13, s)) * (.86 + .14 * np.minimum(1, T(s) * 7))); return (w * .55 + .25 * osc(4710, s) + cut(N(s), 2600, 11000) * .75) * e * (1 + .2 * osc(23, s))
def auto_horn():
    h = lambda s: form(saw(392, s, 18) + saw(494, s, 14) * .6, (850, 300, 1), (1700, 500, .7), (3000, 700, .3)) * env(s, .012, .04); return mix(.95, (0, h(.17)), (.24, h(.6)))
def truck_horn():
    h = lambda f, s: form(saw(f, s, 16) + saw(f * 1.25, s, 12) * .7 + saw(f * 1.5, s, 10) * .5, (700, 300, 1), (1500, 500, .6)) * env(s, .015, .03); p, at = [], 0.0
    for f, s in ((330, .13), (392, .13), (440, .13), (392, .13), (494, .2), (440, .13), (392, .42)): p.append((at, h(f, s))); at += s + .02
    return mix(at + .05, *p)
def cycle_bell(): return mix(1.3, *[(b + .055 * i, ring(2210 if i % 2 else 2330, .5, 9, ((1, 1), (1.51, .5), (2.64, .4))) * .7) for b in (0, .45) for i in range(6)])
def chai_sip():
    s = .85; e = np.minimum(1, T(s) * 2.2) * np.minimum(1, (s - T(s)) * 14); x = sum(cut(N(s), c, c * 2.1) * a for c, a in ((900, .7), (2200, 1), (4800, .5))); b = mix(s, *[(G.uniform(.1, .75), osc(glide(700, 1600, .03)) * dec(.03, 70)) for _ in range(22)]); a = osc(glide(260, 190, .5)) * np.sin(np.pi * T(.5) / .5)
    return mix(1.5, (0, (x * .8 + b) * e * (1 + .35 * osc(29, s))), (.98, form(saw(glide(230, 165, .48), top=18), (650, 200, 1), (1100, 250, .6)) * env(.48, .06, .2) * .55))


# ---- Desi ----
def temple_bell(): return ring(523, 2.8, 1.5, ((.5, .5), (1, 1), (1.19, .55), (1.5, .4), (2.0, .6), (2.74, .35), (4.1, .2))) * (1 + .18 * osc(3.1, 2.8)) + mix(2.8, (0, cut(N(.03), 2000, 9000) * dec(.03, 120)))
def shankh():
    s = 2.4; f = 392 * (.9 + .1 * np.minimum(1, T(s) * 4)) * (1 + .006 * osc(5, s)); x = sum(a * osc(f * k) for k, a in ((1, 1), (2, .55), (3, .3), (4, .12), (5, .06))); return room((x + cut(N(s), 300, 2500) * .09) * np.minimum(1, T(s) * 3.2) * np.minimum(1, (s - T(s)) * 2.4), .5, .3, 5)
def t_na(f=370): return (osc(f, .4) * .7 + osc(f * 2.01, .4) + .5 * osc(f * 3.02, .4)) * dec(.4, 13) + mix(.4, (0, cut(N(.02), 1500, 8000) * dec(.02, 200)))
def t_ge(): return osc(88 * (1 + .55 * np.minimum(1, T(.6) * 6) * dec(.6, 2))) * dec(.6, 6) + mix(.6, (0, cut(N(.02), 200, 2000) * dec(.02, 160) * .6))
def t_tak(): return cut(N(.07), 900, 5000) * dec(.07, 75) + osc(520, .07) * dec(.07, 60) * .5
def tabla_na(): return room(t_na(), .15, .12, 16)
def tabla_ge(): return room(t_ge(), .15, .12, 16)
def tabla_roll():
    p, at = [], 0.0
    for c in "nttgnttgnnG": p.append((at, {"n": t_na, "t": t_tak, "g": t_ge, "G": lambda: t_ge() + t_na()[:int(.4 * R)].sum() * 0}[c]() * (1 if c in "gG" else .8))); at += .105
    return room(mix(at + .55, *p, (at - .105, t_na())), .15, .12, 16)
def d_dhin(): return np.tanh((osc(68 * (1 + 1.1 * np.exp(-T(.5) * 26))) * dec(.5, 8) + cut(N(.5), 200, 1200) * dec(.5, 40) * .5) * 2)
def d_ta(): return cut(N(.14), 1100, 7000) * dec(.14, 42) + osc(410, .14) * dec(.14, 36) * .7
def dhol_hit(): return room(mix(.55, (0, d_dhin()), (.004, d_ta() * .6)), .2, .18, 14)
def dhol_roll():
    st = .118; pat = "D.ttD.t.DttDD.t.D"; return room(mix(st * len(pat) + .5, *[(st * i, d_dhin() if c == "D" else d_ta() * .8) for i, c in enumerate(pat) if c != "."]), .2, .18, 14)
def manjira(): return ring(2960, 1.3, 3.2, ((1, 1), (1.013, .8), (2.31, .5), (3.7, .3))) + mix(1.3, (0, cut(N(.02), 4000, 14000) * dec(.02, 180) * .6))
def ghungroo(): return mix(1.1, *[(b + G.uniform(0, .07), ring(G.uniform(3300, 5200), .22, 22, ((1, 1), (1.61, .5), (2.4, .3))) * G.uniform(.25, 1)) for b in (0, .22, .44, .55, .66) for _ in range(13)])
def damru():
    p, at = [], 0.0
    for i in range(15): p.append((at, (osc((430 if i % 2 else 505) * (1 + .4 * np.exp(-T(.09) * 60))) * dec(.09, 34) + cut(N(.09), 1000, 6000) * dec(.09, 110) * .5) * (.7 + .3 * (i % 2)))); at += .078 + .012 * (i % 2)
    return room(mix(at + .15, *p), .12, .12, 20)
def dhol_tasha_end(): return room(mix(1.1, (0, d_dhin()), (.12, d_ta()), (.18, d_ta()), (.24, d_dhin()), (.42, d_dhin() * 1.2), (.42, manjira()[:int(.6 * R)] * .5)), .3, .22, 10)


# ---- Beat aur chalan ----
def kick(): return np.tanh(osc(46 + 170 * np.exp(-T(.4) * 34)) * dec(.4, 8) * 2.2)
def snare(): return cut(N(.24), 1000, 9000) * dec(.24, 22) + osc(195 * (1 + .4 * np.exp(-T(.24) * 50))) * dec(.24, 24) * .8
def clap(): return mix(.32, *[(a, cut(N(.2), 900, 5500) * dec(.2, 110 if i < 3 else 20) * (.7 if i < 3 else 1)) for i, a in enumerate((0, .011, .023, .034))])
def hat(): return cut(N(.09), 7000, 16000) * dec(.09, 52)
def bass_drop(): return np.tanh(osc(glide(150, 33, 1.7, .45)) * dec(1.7, 1.3) * 2.4)
def riser():
    s = 2.4; u = T(s) / s; return (saw(glide(110, 880, s, 1.3), top=8) * .4 + cut(N(s), 1500, 12000) * .7 * u) * u ** 1.8 * (1 + .6 * osc(4 * 2 ** (3 * u)))
def scratch():
    def w(a, b, s): f = glide(a, b, s); return (saw(f, top=10) * .6 + cut(N(s), 600, 5000) * .8) * np.sin(np.pi * T(s) / s) ** .6
    return mix(.62, (0, w(180, 900, .13)), (.13, w(1000, 220, .15)), (.31, w(200, 1300, .1)), (.41, w(1400, 160, .19)))
def tape_stop():
    s = 1.1; f = (1 - T(s) / s) ** 1.6; return sum(saw(b * f + 1, top=7) for b in (220, 277, 330)) * .4 * env(s, .005, .08)
def tape_rewind():
    s = 1.1; u = T(s) / s; f = 900 + 1700 * np.sin(np.pi * u) + 260 * osc(19, s); return (saw(f, top=5) * osc(31, s) + cut(N(s), 2000, 8000) * .35) * env(s, .05, .08)
def heartbeat():
    b = lambda a: osc(52 * (1 + .7 * np.exp(-T(.22) * 30))) * dec(.22, 17) * a; return cut(mix(1.7, (0, b(1)), (.2, b(.7)), (.88, b(1)), (1.08, b(.7))), 25, 260)
def wobble():
    s = 1.3; x = saw(55, s, 40); l = .5 - .5 * np.cos(2 * np.pi * np.cumsum(glide(3, 9, s)) / R); return np.tanh((cut(x, 30, 180) * 1.2 + cut(x, 180, 2600) * l * 1.6) * 1.5) * env(s, .01, .1)
def stutter():
    x = (saw(330, .07, 10) + saw(495, .07, 8)) * dec(.07, 14); return mix(.85, *[(a, x * (.6 + .05 * i)) for i, a in enumerate((0, .1, .2, .3, .36, .42, .48, .52, .56, .6, .63, .66, .69))])
def braam():
    s = 2.2; x = sum(saw(f * (1 + .003 * osc(4 + i, s)), top=20) for i, f in enumerate((55, 82.4, 110, 110.6))); return np.tanh(cut(x, 40, 1700) * np.minimum(1, T(s) * 22) * dec(s, 1.5) * 1.5)


# ---- App aur text ----
def notify(): return room(mix(.7, (0, ring(1318, .5, 9, ((1, 1), (2, .3)))), (.12, ring(1760, .55, 8, ((1, 1), (2, .3))))), .2, .2)
def sent():
    return osc(glide(620, 1850, .19, .8)) * np.sin(np.pi * T(.19) / .19) + cut(N(.19), 1500, 7000) * np.sin(np.pi * T(.19) / .19) ** 2 * .3
def success(): return room(mix(1.0, *[(.09 * i, ring(f, .7, 6, ((1, 1), (2, .4), (3, .15)))) for i, f in enumerate((659, 831, 988, 1319))]), .3, .25)
def buzzer(): return mix(.75, (0, (saw(116, .22) + saw(123, .22)) * env(.22, .005, .02)), (.28, (saw(116, .42) + saw(123, .42)) * env(.42, .005, .05)))
def level_up(): return mix(.95, *[(.075 * i, np.sign(osc(f, .09 if i < 6 else .4)) * .4 * dec(.09 if i < 6 else .4, 5)) for i, f in enumerate((523, 659, 784, 1047, 1319, 1568, 2093))])
def coin(): return mix(.6, (0, np.sign(osc(988, .075)) * .4), (.075, np.sign(osc(1319, .5)) * .4 * dec(.5, 6)))
def countdown(): return mix(3.6, *[(i, osc(880, .14) * env(.14, .004, .03)) for i in range(3)], (3, osc(1760, .5) * env(.5, .004, .12)))
def typewriter():
    k = lambda: cut(N(.04), 1600, 9000) * dec(.04, 130) + osc(G.uniform(700, 1000), .04) * dec(.04, 150) * .5; p, at = [], 0.0
    for _ in range(11): p.append((at, k() * G.uniform(.6, 1))); at += G.uniform(.085, .15)
    return mix(at + .75, *p, (at + .04, ring(2637, .7, 6, ((1, 1), (2.7, .3))) * .55))
def cash(): return mix(1.05, (0, cut(N(.09), 900, 6000) * dec(.09, 40)), (.08, cut(N(.12), 400, 3500) * dec(.12, 30)), (.19, ring(2093, .8, 5) * .8), (.21, ring(2637, .8, 5) * .7), *[(.3 + .05 * i, ring(G.uniform(3500, 5500), .15, 25) * .35) for i in range(7)])


# ---- Kudrat ----
def rain():
    s = 3.2; x = cut(N(s), 900, 9000) * .5; d = mix(s, *[(G.uniform(0, 3.1), osc(glide(f := G.uniform(1400, 4200), f * .6, .02)) * dec(.02, 160) * G.uniform(.2, 1)) for _ in range(420)]); return (x + d * .8) * env(s, .3, .5)
def wind():
    s = 3.0; g = 1 + cut(N(s), 0, 1.2) * 60; n = N(s); g = np.clip(g, .25, 2); return (cut(n, 150, 700) * g + cut(n, 700, 1500) * g ** 2 * .5) * env(s, .5, .7)
def sea():
    s = 3.4; e = np.interp(T(s), [0, 1.2, 1.5, 3.4], [.1, 1, .85, .05]) ** 1.4; n = N(s); return cut(n, 80, 900) * e + cut(n, 900, 9000) * np.interp(T(s), [0, 1.1, 1.6, 3.4], [0, .5, 1, .1]) ** 1.5 * .7
def thunder():
    s = 3.2; cr = cut(N(.4), 500, 7000) * dec(.4, 13); r = cut(N(s), 25, 210) * dec(s, 1.1) * (1 + np.clip(cut(N(s), 0, 7) * 25, -.8, 1.5)); return np.tanh(mix(s, (0, cr * .8), (.1, r[:int(3.1 * R)] * 3)) * 1.3)
def crickets():
    c = lambda f: mix(.2, *[(.03 * i, osc(f, .02) * np.sin(np.pi * T(.02) / .02)) for i in range(5)]); return mix(3.0, *[(.42 * i, c(4350)) for i in range(7)], *[(.21 + .53 * i, c(4900) * .45) for i in range(5)], *[(.1 + .61 * i, c(3900) * .3) for i in range(5)]) + cut(N(3.0), 3000, 8000) * .012
def clock():
    k = lambda f: osc(f, .05) * dec(.05, 95) + cut(N(.05), 2500, 9000) * dec(.05, 190) * .7; return mix(2.6, *[(.5 * i, k(1900 if i % 2 else 2450)) for i in range(5)])


MORE = [
    # anokhe
    ("Firefly Glow", "jugnu", firefly_glow), ("Firefly Blink", "jugnu", firefly_blink), ("Firefly Swarm", "jugnu", swarm), ("Lantern Light", "jugnu", lantern), ("Moon Drop", "jugnu", moon_drop), ("Magic Dust", "jugnu", magic_dust),
    ("Time Bend", "jugnu", time_bend), ("Rubber Whoosh", "jugnu", rubber_whoosh), ("Night Bloom", "jugnu", night_bloom), ("Star Zip", "jugnu", star_zip), ("Dream Portal", "jugnu", dream_portal),
    # mazedaar
    ("Boing", "funny", boing), ("Slide Whistle Up", "funny", slide_up), ("Slide Whistle Down", "funny", slide_down), ("Cartoon Run", "funny", cartoon_run), ("Squeaky Toy", "funny", squeaky), ("Sad Trombone", "funny", sad_trombone), ("Duck Quack", "funny", quack),
    ("Robot Giggle", "funny", robot_giggle), ("Whoopee", "funny", whoopee), ("Gulp", "funny", gulp), ("Bonk", "funny", bonk), ("Alien Talk", "funny", alien_talk), ("Machhar", "funny", machhar), ("Cooker Seeti", "funny", cooker), ("Auto Horn", "funny", auto_horn),
    ("Truck Horn", "funny", truck_horn), ("Cycle Bell", "funny", cycle_bell), ("Chai Sip", "funny", chai_sip),
    # desi
    ("Temple Bell", "desi", temple_bell), ("Shankh", "desi", shankh), ("Tabla Na", "desi", tabla_na), ("Tabla Ge", "desi", tabla_ge), ("Tabla Roll", "desi", tabla_roll), ("Dhol Hit", "desi", dhol_hit), ("Dhol Roll", "desi", dhol_roll), ("Dhol Finish", "desi", dhol_tasha_end),
    ("Manjira", "desi", manjira), ("Ghungroo", "desi", ghungroo), ("Damru", "desi", damru),
    # chalan
    ("Kick", "beat", kick), ("Snare", "beat", snare), ("Clap", "beat", clap), ("Hi Hat", "beat", hat), ("Bass Drop", "beat", bass_drop), ("Bass Wobble", "beat", wobble), ("Riser", "beat", riser), ("Record Scratch", "beat", scratch), ("Tape Stop", "beat", tape_stop),
    ("Tape Rewind", "beat", tape_rewind), ("Heartbeat", "beat", heartbeat), ("Stutter", "beat", stutter), ("Trailer Braam", "beat", braam),
    ("Notification", "alert", notify), ("Message Sent", "alert", sent), ("Success", "alert", success), ("Wrong Buzzer", "alert", buzzer), ("Level Up", "alert", level_up), ("Coin", "alert", coin), ("Countdown", "alert", countdown), ("Typewriter", "alert", typewriter), ("Cash Register", "alert", cash),
    ("Rain", "nature", rain), ("Wind", "nature", wind), ("Sea Wave", "nature", sea), ("Thunder", "nature", thunder), ("Crickets", "nature", crickets), ("Clock Tick", "nature", clock),
]
