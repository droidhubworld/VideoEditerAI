"""Sound effects ki doosri khep (user, 31 disambar: "jitna ban sakta hai banao, sare type ke"). Sab ganit se. Auzaar `sounds_more.py` ke; shor apna (`G2`) taaki pehli khep na badle."""
import numpy as np
import sounds_more as S
from sounds_more import R, T, osc, saw, dec, env, cut, form, mix, room, echo, ring, glide, note, sweep, soft, d_dhin, d_ta, t_na, t_ge, manjira

G2 = np.random.default_rng(77)
N = lambda s: G2.uniform(-1, 1, int(s * R))
U = G2.uniform
bell1 = lambda f, s=1.2, k=4: ring(f, s, k, ((1, 1), (2, .35), (3, .12)))
hump = lambda s, p=1.0: np.sin(np.pi * T(s) / s) ** p
seq = lambda *p: mix(max(a + len(x) / R for a, x in p) + .02, *p)
def tune(base, notes, gap, voice): return seq(*[(gap * i, voice(base * 2 ** (n / 12))) for i, n in enumerate(notes) if n is not None])
def burst(s, lo, hi, k): return cut(N(s), lo, hi) * dec(s, k)
def flute(f, s): x = osc(f * (1 + .008 * osc(5.2, s) * np.minimum(1, T(s) * 3)) * (1 - .05 * dec(s, 40))); return (x + .22 * osc(f * 2, s) + cut(N(s), f * .8, f * 3) * .16) * env(s, .06, .09)
def reed(f, s): return form(saw(f * (1 + .012 * osc(6, s)) * (1 - .04 * dec(s, 25)), top=24), (900, 260, .7), (1700, 380, 1), (3100, 600, .7)) * env(s, .03, .07)
def pluck(f, s=.9, k=4.5): return sum(osc(f * n, s) * dec(s, k * (1 + .45 * n)) / n for n in range(1, 8) if f * n < 15000)


# ---- mazedaar ----
def spring_jump(): return seq((0, S.boing()[:int(.45 * R)] * .8), (.4, S.slide_up()[:int(.35 * R)]), (.78, S.bonk()))
def wrong_answer(): return seq((0, form(saw(233, .28), (900, 400, 1)) * env(.28, .01, .04)), (.33, form(saw(175 * (1 - .15 * T(.6) / .6)), (800, 400, 1)) * env(.6, .01, .12)))
def burp():
    s = .75; f = 78 * (1 + .5 * hump(s)) * (1 + .12 * cut(N(s), 0, 40) * 8); return form(saw(f, top=40) * (1 + .7 * osc(27, s)), (420, 160, 1), (880, 220, .8), (2200, 400, .15)) * env(s, .04, .16)
def snore():
    i, o = 1.0, .9; a = form(saw(62 * (1 + .2 * T(i)), top=50) * (1 + .9 * osc(24, i)), (350, 150, 1), (1000, 300, .5)) * hump(i, .8) + cut(N(i), 300, 1800) * hump(i) * .25; return seq((0, a), (1.15, (osc(glide(900, 420, o)) * .35 + cut(N(o), 700, 3500) * .5) * hump(o, 1.3) * .6))
def rooster():
    def v(a, b, s): return form(saw(glide(a, b, s) * (1 + .03 * osc(28, s)), top=16), (1100, 300, 1), (2400, 500, .8)) * env(s, .02, .05)
    return seq((0, v(480, 640, .16)), (.2, v(560, 780, .15)), (.38, v(640, 950, .2)), (.6, v(980, 560, .95) * dec(.95, 1)))
def ghost_ooh():
    s = 2.0; f = 330 * (1 + .55 * hump(s) + .02 * osc(5.5, s)); return room(form(saw(f, top=8), (380, 160, 1), (850, 180, .5)) * hump(s, .8), .6, .5, 4)
def evil_laugh_bot(): return room(seq(*[(.2 * i, form(saw(150 * 2 ** (-i / 14) * (1 + .25 * hump(.15)), top=34), (700, 200, 1), (1200, 260, .7)) * env(.15, .02, .05)) for i in range(6)]), .5, .4, 5)
def mouse(): return seq(*[(.13 * i + U(0, .03), osc(glide(U(2600, 3300), U(3400, 4200), .07)) * hump(.07)) for i in range(5)])
def pig():
    a = lambda s: form(saw(115 * (1 + .3 * hump(s)), top=40) * (1 + .9 * osc(38, s)) + N(s) * .3, (500, 180, 1), (1500, 350, .8)) * hump(s, .6); return seq((0, a(.24)), (.34, a(.34)))
def tiptoe(): return tune(392, (0, 4, 7, 4, 2, 5, 9, 12), .16, lambda f: pluck(f, .16, 16))
def comedy_end(): return seq((0, d_dhin()[:int(.2 * R)]), (.17, d_dhin()[:int(.2 * R)]), (.36, S.hat()), (.36, ring(3400, 1.1, 4, ((1, 1), (1.34, .8), (1.9, .7), (2.7, .5))) * .5))
def balloon():
    s = 1.3; f = 900 * (1 + .5 * osc(3.1, s) * T(s) / s + .1 * cut(N(s), 0, 25) * 9) * (1 - .3 * T(s) / s); return form(saw(f, top=8), (1500, 700, 1), (3300, 900, .6)) * (1 + .5 * osc(46, s)) * env(s, .02, .1)
def pop_corn(): return seq(*[(max(0, i * .09 + U(-.05, .05)), osc(U(300, 700) * (1 + 2 * dec(.06, 60))) * dec(.06, 60) * U(.4, 1)) for i in range(16)])
def confused(): return seq((0, osc(glide(300, 520, .16)) * hump(.16)), (.22, osc(glide(520, 330, .3)) * hump(.3)), (.6, osc(glide(280, 820, .34, 1.6)) * hump(.34)))
def kazoo(): return tune(392, (0, 4, 7, 12, 7, 12), .15, lambda f: form(saw(f, .2, 20) * (1 + .3 * osc(60, .2)), (1100, 400, 1), (2600, 600, .7)) * env(.2, .01, .04))
def bubble_talk(): return seq(*[(.08 * i, osc(glide(a := U(250, 500), a * U(1.6, 3), .07)) * hump(.07)) for i in range(12)])


# ---- desi aur tyohar ----
def bansuri(): return room(tune(587, (0, 2, 4, 7, 4), .26, lambda f: flute(f, .34)), .5, .35, 5)
def shehnai(): return room(tune(466, (0, 2, 4, 5, 7), .24, lambda f: reed(f, .3)), .4, .25, 6)
def dholak(): return room(seq(*[(.14 * i, (t_ge() * 1.1 if c == "g" else d_ta() * .8)) for i, c in enumerate("gttgtgtg")]), .2, .15, 14)
def nagada(): return room(seq(*[(t, np.tanh(osc(74 * (1 + .9 * dec(.7, 20))) * dec(.7, 5) * 2 + burst(.7, 150, 900, 30) * .5) * a) for t, a in ((0, 1), (.32, .7), (.48, .8), (.64, 1.1))]), .5, .35, 5)
def aarti(): return seq(*[(.23 * i, ring(1175 if i % 2 else 1318, 1.0, 5, ((1, 1), (1.5, .4), (2.4, .4), (3.8, .2)))) for i in range(9)])
def patakha():
    c = lambda a: (burst(.25, 200, 9000, 26) + osc(90 * (1 + 2 * dec(.25, 40))) * dec(.25, 18)) * a; return room(seq(*[(t, c(U(.5, 1))) for t in np.cumsum(U(.045, .11, 17))]), .4, .35, 7)
def rocket():
    s = 1.15; up = (osc(glide(700, 3200, s)) * .5 + cut(N(s), 1500, 8000) * .6) * (T(s) / s) ** .5 * env(s, .05, .05); return room(seq((0, up * .6), (1.35, burst(.9, 60, 3500, 5) * 1.6), *[(1.5 + U(0, .8), burst(.05, 3000, 12000, 70) * U(.2, .6)) for _ in range(26)]), .5, .35, 5)
def anar(): return mix(2.0, (0, cut(N(2.0), 1800, 12000) * env(2.0, .25, .6) * .5), *[(U(.1, 1.85), burst(.03, 3000, 13000, 120) * U(.3, 1)) for _ in range(90)])
def pichkari(): s = .8; return cut(N(s), 900, 7000) * env(s, .03, .25) * (1 + .3 * osc(16, s)) + osc(glide(600, 1500, s)) * env(s, .05, .2) * .12
def holi_dhol(): return seq((0, S.dhol_roll()[:int(1.1 * R)]), (1.05, S.dhol_tasha_end()))
def sitar(): return room(seq(*[(.12 * i, form(saw(f * (1 + .02 * dec(.9, 9) * osc(6, .9)), top=30) * dec(.9, 4), (f * 3, f * 1.5, 1), (3200, 1300, .5))) for i, f in enumerate((261.6, 329.6, 392, 523.3))]), .5, .3, 5)
def ghanti_big(): return room(ring(220, 3.0, 1.1, ((.5, .6), (1, 1), (1.2, .6), (1.5, .4), (2, .6), (2.67, .4), (3, .3), (4.2, .2))), .4, .25, 5)
def chimta(): return seq(*[(.16 * i, S.ghungroo()[:int(.18 * R)] * (1 if i % 2 == 0 else .6)) for i in range(7)])
def lohri_fire(): return mix(2.6, (0, cut(N(2.6), 90, 900) * (1 + 6 * np.abs(cut(N(2.6), 0, 6))) * .5 * env(2.6, .3, .4)), *[(U(0, 2.4), burst(.04, 1200, 9000, 100) * U(.3, 1.2)) for _ in range(45)])


# ---- romantic aur jadui ----
def music_box(): return room(tune(1046, (0, 4, 7, 12, 11, 7), .21, lambda f: ring(f, .9, 6, ((1, 1), (3.0, .25), (5.8, .1)))), .5, .3, 5)
def harp(): return room(seq(*[(.055 * i, pluck(note(261.6, i), 1.2, 2.6)) for i in range(11)]), .6, .35, 4)
def harp_down(): return room(seq(*[(.055 * i, pluck(note(261.6, 10 - i), 1.2, 2.6)) for i in range(11)]), .6, .35, 4)
def wind_chimes(): return room(seq(*[(U(0, 1.7), ring(note(1318, G2.integers(0, 8)), 1.1, 4) * U(.3, 1)) for _ in range(15)]), .6, .35, 4)
def love_beat(): return seq((0, S.heartbeat()[:int(.8 * R)]), (.55, bell1(880, 1.0, 4) * .35), (.7, bell1(1109, 1.0, 4) * .35))
def piano_soft(): return room(seq(*[(0 if i < 3 else .55, pluck(f, 2.0, 1.4) * env(2.0, .006, .3)) for i, f in enumerate((261.6, 329.6, 392, 220, 277.2, 329.6))]), .6, .3, 4)
def kiss(): return seq((0, cut(N(.07), 1500, 7000) * hump(.07) * .5), (.075, osc(glide(900, 2300, .05)) * dec(.05, 45)), (.08, burst(.05, 1500, 8000, 90) * .7))
def rose_petal(): return room(seq(*[(.11 * i, osc(note(784, 7 - i), .35) * hump(.35, 1.5)) for i in range(7)]), .6, .4, 4)
def twinkle(): return room(seq(*[(.07 * i, bell1(f, .6, 8)) for i, f in enumerate((2093, 2637, 3136, 4186))]), .5, .35, 6)
def dreamy_pad():
    s = 2.6; return sum(osc(f * (1 + .004 * osc(.9 + i * .3, s))) * a for i, (f, a) in enumerate(((220, 1), (277.2, .8), (329.6, .8), (440, .5), (554.4, .4)))) * hump(s, .9)


# ---- darawni ----
def horror_hit(): s = 2.2; return np.tanh(sum(saw(f, s, 18) for f in (73.4, 77.8, 110, 116.5, 233, 247)) * dec(s, 1.7) * .5 + burst(s, 40, 3000, 9))
def creepy_door():
    s = 1.8; f = 210 * (1 + .7 * T(s) / s + .25 * cut(N(s), 0, 5) * 20); p = np.cumsum(f) / R; return form(np.where((p % 1) < .06, 1.0, 0) - .06, (900, 350, 1), (2100, 500, .8), (3600, 700, .4)) * env(s, .1, .3)
def violin_scare():
    st = lambda: form(saw(1175, .13, 10) + saw(1245, .13, 10) + saw(1318, .13, 10), (2500, 1200, 1), (5000, 1500, .5)) * env(.13, .006, .03); return room(seq(*[(.19 * i, st()) for i in range(7)]), .3, .3, 7)
def dark_drone(): s = 3.0; return np.tanh((saw(41, s, 30) + saw(41.6, s, 30) + saw(61.7, s, 20) * .5) * .6 * (1 + .3 * osc(.7, s)) * env(s, .7, .9))
def whisper_wind(): s = 2.4; return sweep(N(s), lambda u: (700 + 500 * np.sin(u * 9), 1900 + 700 * np.sin(u * 13 + 1)), .22) * hump(s, .7)
def owl(): h = lambda s: (osc(395 * (1 + .05 * hump(s))) + .15 * osc(790, s)) * hump(s, .6); return room(seq((0, h(.22)), (.45, h(.16)), (.65, h(.6))), .6, .4, 4)
def suspense(): return seq(*[(.48 * i, osc(98 if i % 2 else 92.5, .4) * dec(.4, 6) + osc(185, .4) * dec(.4, 9) * .3) for i in range(6)])
def ghost_reverse(): x = room(bell1(311, 1.6, 2.4) + bell1(329, 1.6, 2.4), .5, .5, 4); return x[::-1] * (np.arange(len(x)) / len(x)) ** 1.4


# ---- action aur sci-fi ----
def explosion(): s = 2.4; return np.tanh((cut(N(s), 25, 500) * dec(s, 1.9) * 5 + burst(s, 300, 6000, 7) + osc(48 * (1 + dec(s, 9))) * dec(s, 3)) * 1.6)
def laser(): return osc(glide(3800, 280, .32, .6)) * dec(.32, 7) + saw(glide(1900, 140, .32, .6), top=6) * dec(.32, 9) * .5
def laser_burst(): return seq(*[(.11 * i, laser()[:int(.2 * R)]) for i in range(5)])
def sword(): return seq((0, S.sweep(N(.22), lambda u: (2500 + 4500 * u,), .3) * hump(.22) * .8), (.17, ring(2870, 1.2, 4, ((1, 1), (1.47, .8), (2.09, .6), (2.56, .5), (3.4, .4)))))
def slap(): return room(burst(.12, 700, 7000, 55) + osc(240 * (1 + dec(.12, 60))) * dec(.12, 45) * .6, .1, .2, 25)
def body_hit(): return np.tanh((osc(95 * (1 + 1.6 * dec(.3, 45))) * dec(.3, 15) + burst(.3, 200, 2500, 40)) * 2)
def triple_punch(): return seq((0, body_hit()), (.2, body_hit() * .9), (.42, S.kick()), (.42, burst(.4, 80, 4000, 12) * 1.3))
def power_up(): s = 1.3; return (saw(glide(110, 1320, s, 1.4), top=8) * .5 + osc(glide(220, 2640, s, 1.4)) * .4) * (T(s) / s) ** .6 * (1 + .5 * osc(glide(7, 34, s))) * env(s, .03, .06)
def power_down(): s = 1.2; return (saw(glide(900, 60, s, .8), top=10) * .6) * (1 + .4 * osc(glide(26, 4, s))) * env(s, .01, .25)
def shield(): s = 1.0; return room(sum(osc(f * (1 + .02 * osc(9, s))) for f in (440, 660, 990)) * dec(s, 3.2) * (1 + .7 * osc(42, s)) + burst(s, 1500, 9000, 9) * .5, .3, .3)
def teleport(): s = 1.0; return mix(1.1, (0, osc(glide(300, 4200, s, 2)) * osc(33, s) * (T(s) / s)), (.93, burst(.16, 800, 9000, 28)))
def ufo(): s = 2.0; return osc(620 * 2 ** (.45 * osc(5.2, s))) * hump(s, .5) + osc(930 * 2 ** (.45 * osc(5.2, s))) * hump(s, .5) * .3
def robot_on(): return seq((0, osc(440, .09) * env(.09)), (.12, osc(660, .09) * env(.09)), (.24, osc(990, .09) * env(.09)), (.38, saw(glide(80, 240, .55), top=20) * env(.55, .05, .15) * .5))
def slow_mo(): s = 1.8; return np.tanh((cut(N(s), 30, 400) * 3 + osc(glide(130, 38, s)) * 1.3) * hump(s, .8))
def glass(): return seq((0, burst(.12, 2500, 14000, 38)), *[(U(0, .55), ring(U(2500, 7500), .3, 18, ((1, 1), (1.7, .5))) * U(.2, .8)) for _ in range(34)])
def alarm(): return seq(*[(.3 * i, form(saw(880 if i % 2 else 660, .29, 14), (1500, 800, 1), (3000, 900, .6)) * env(.29, .005, .01)) for i in range(6)])
def siren(): s = 2.6; return form(saw(720 * 2 ** (.42 * np.sin(2 * np.pi * T(s) * .75 - 1.57)), top=12), (1200, 700, 1), (2600, 900, .6)) * env(s, .08, .3)


# ---- jaanwar ----
def bird(): return seq(*[(.16 * i + U(0, .05), osc(glide(a := U(2800, 4200), a * U(.7, 1.5), .08)) * hump(.08) * U(.5, 1)) for i in range(9)])
def koyal():
    c = lambda b: seq((0, osc(glide(b, b * 1.12, .13)) * hump(.13, .6)), (.17, osc(glide(b * 1.25, b * 1.62, .34, .6)) * hump(.34, .5))); return room(seq((0, c(880)), (.72, c(940)), (1.44, c(1010))), .5, .3, 5)
def cat():
    s = .8; f = 520 * (1 + .45 * hump(s, .8)) * (1 + .01 * osc(6, s)); u = T(s) / s; return (form(saw(f, top=18), (900, 260, 1), (2300, 500, .6)) * (1 - u) + form(saw(f, top=18), (600, 200, 1), (1200, 300, .5)) * u) * env(s, .07, .2)
def dog(): b = lambda: form(saw(290 * (1 - .4 * T(.16) / .16), top=26) + N(.16) * .7, (650, 220, 1), (1500, 380, .8)) * env(.16, .008, .07); return room(seq((0, b()), (.28, b())), .2, .2, 12)
def frog(): c = lambda: form(saw(105, .3, 40) * (1 + .95 * np.sign(osc(33, .3))), (600, 200, 1), (1700, 350, .8)) * hump(.3, .5); return seq((0, c()), (.42, c()))
def cow(): s = 1.7; return form(saw(125 * (1 + .25 * hump(s, .7) - .1 * T(s) / s) * (1 + .01 * osc(5, s)), top=40), (330, 140, 1), (850, 220, .7), (2200, 400, .15)) * env(s, .15, .4)
def bee(): s = 1.6; return form(saw(205 * (1 + .06 * osc(1.4, s) + .02 * osc(9, s)), top=30), (420, 260, 1), (1300, 500, .6), (2700, 700, .3)) * hump(s, .5)
def horse(): return seq(*[(t, (osc(f * (1 + .5 * dec(.07, 60)), ) * dec(.07, 48) + burst(.07, 700, 4000, 90) * .4) * a) for k in range(4) for t, f, a in ((.42 * k, 620, 1), (.42 * k + .11, 540, .7), (.42 * k + .21, 700, .85))])
def snake(): s = 1.4; return cut(N(s), 4500, 14000) * hump(s, .7) * (1 + .25 * osc(21, s))


# ---- gaadi aur shehar ----
def train_horn(): h = lambda s: form(sum(saw(f, s, 14) for f in (311, 370, 466, 554)), (800, 500, 1), (1800, 700, .6)) * env(s, .05, .12); return room(seq((0, h(.55)), (.75, h(1.1))), .6, .35, 4)
def steam_whistle(): s = 1.6; return (osc(740, s) + osc(932, s) * .8 + osc(1108, s) * .6 + cut(N(s), 1800, 9000) * .9) * env(s, .07, .3)
def train_run(): k = lambda a: np.tanh(burst(.12, 100, 1600, 34) * 1.6 + osc(82, .12) * dec(.12, 30)) * a; return mix(2.3, *[(t, k(a)) for b in range(4) for t, a in ((.56 * b, 1), (.56 * b + .13, .75))], (0, cut(N(2.3), 60, 500) * .3 * env(2.3, .1, .3)))
def car_start(): r = lambda: cut(N(.09), 200, 2500) * hump(.09); s = 1.1; f = 48 * (1 + .9 * dec(s, 4) + .1); return seq(*[(.11 * i, r() * .8 + osc(95, .09) * hump(.09) * .4) for i in range(5)], (.58, np.tanh(form(saw(f, top=60), (180, 160, 1), (600, 350, .6), (1500, 500, .2)) * 2.5) * env(s, .03, .3)))
def bike_pass(): s = 2.0; u = T(s) - 1.0; near = 1 / (1 + (u / .22) ** 2); f = 128 * (1.13 - .26 / (1 + np.exp(-u * 11))); return np.tanh(form(saw(f, top=60), (300, 250, 1), (900, 450, .7), (2400, 700, .3)) * near * 3)
def brakes(): s = 1.0; return (osc(1750 * (1 - .12 * T(s) / s) * (1 + .012 * cut(N(s), 0, 60) * 9)) + osc(2380 * (1 - .12 * T(s) / s)) * .6 + cut(N(s), 1200, 6000) * .5) * env(s, .03, .15)
def car_horn(): h = lambda s: form(saw(415, s, 18) + saw(523, s, 16), (1000, 450, 1), (2400, 700, .7)) * env(s, .01, .03); return seq((0, h(.18)), (.28, h(.45)))
def reverse_beep(): return seq(*[(.5 * i, np.sign(osc(1040, .27)) * .3 * env(.27, .004, .01) + osc(1040, .27) * env(.27, .004, .01) * .6) for i in range(4)])
def phone_ring(): r = lambda: (osc(1320, .42) + osc(1056, .42) * .9) * (.5 + .5 * np.sign(osc(21, .42))) * env(.42, .005, .03); return seq((0, r()), (.55, r()), (1.6, r()), (2.15, r()))
def door_bell(): return room(seq((0, bell1(659, 1.0, 3.2)), (.42, bell1(523, 1.4, 2.6))), .3, .2)
def knock(): return room(seq(*[(.17 * i, osc(185 * (1 + .8 * dec(.1, 70))) * dec(.1, 40) + burst(.1, 400, 3000, 90) * .6) for i in range(3)]), .2, .25, 14)
def aeroplane(): s = 3.0; u = T(s) / s; return (cut(N(s), 90, 1100) + osc(glide(760, 480, s)) * .12) * hump(s, 1.4)
def water_pour(): return mix(1.9, (0, cut(N(1.9), 500, 4500) * .25 * env(1.9, .1, .2)), *[(U(0, 1.8), osc(glide(a := U(450, 900) * (1 + .5 * i / 70), a * 1.7, .045)) * hump(.045) * U(.3, 1)) for i in range(70)])


# ---- khel aur app ----
def whistle_ref(): s = .65; return (osc(2750 * (1 + .035 * osc(36, s))) + osc(3010 * (1 + .035 * osc(36, s))) * .7 + cut(N(s), 2200, 7000) * .35) * env(s, .015, .05)
def cricket_bat(): return room(osc(980 * (1 + .25 * dec(.12, 90))) * dec(.12, 46) + burst(.12, 900, 6500, 75) * .9 + osc(310, .12) * dec(.12, 40) * .5, .25, .25, 11)
def ball_bounce(): return seq(*[(.42 * (1 - .76 ** i) / .24, osc(170 * (1 + .9 * dec(.13, 40))) * dec(.13, 26) * .82 ** i) for i in range(9)])
def game_over(): return tune(392, (0, -1, -2, -3, -8), .22, lambda f: np.sign(osc(f, .21)) * .35 * dec(.21, 4))
def jump(): return np.sign(osc(glide(210, 780, .2, .8))) * .35 * env(.2, .004, .05)
def bonus(): return tune(784, (0, 4, 7, 12, 7, 12, 16, 19), .06, lambda f: np.sign(osc(f, .08)) * .35 * dec(.08, 8))
def tick_fast(): return seq(*[(.16 * i, osc(1500 if i % 2 else 1900, .03) * dec(.03, 130)) for i in range(16)])
def win_fanfare(): b = lambda f, s: form(saw(f, s, 16) + saw(f * 1.26, s, 14) * .7 + saw(f * 1.5, s, 12) * .7, (1000, 600, 1), (2300, 900, .6)) * env(s, .015, .06); return room(seq((0, b(392, .13)), (.16, b(392, .13)), (.32, b(392, .13)), (.48, b(523, .75))), .4, .25, 6)
def swipe(): return cut(N(.2), 1200, 8000) * hump(.2, 1.5)
def tap_wood(): return osc(760 * (1 + .3 * dec(.07, 90))) * dec(.07, 60)
def switch(): return seq((0, burst(.025, 1500, 8000, 180)), (.05, burst(.03, 900, 6000, 150) * .8))
def page_turn(): s = .42; return cut(N(s), 1500, 10000) * hump(s, 1.2) * (1 + .7 * cut(N(s), 0, 45) * 9)
def pencil(): return seq(*[(.13 * i, cut(N(.11), 2200, 9000) * hump(.11) * U(.6, 1)) for i in range(7)])
def zip_up(): s = .55; return cut(N(s), 1200, 9000) * (.5 + .5 * np.sign(osc(glide(55, 130, s)))) * env(s, .02, .05)
def scan(): return seq((0, osc(2100, .09) * env(.09, .003, .01)))
def error_soft(): return seq((0, bell1(440, .3, 9)), (.16, bell1(349, .5, 7)))
def mic_drop(): return room(seq((0, body_hit() * .9), (.24, body_hit() * .45), (.36, body_hit() * .25), (.05, osc(1900, .5) * hump(.5) * .12)), .3, .3, 9)


# ---- chalan: whoosh, transition, impact, beat ----
def whip(): return seq((0, S.sweep(N(.2), lambda u: (900 + 6500 * u * u,), .35) * (T(.2) / .2) ** 1.5), (.195, burst(.09, 1800, 12000, 60) * 1.4))
def deep_whoosh(): s = 1.2; return S.sweep(N(s), lambda u: (140 + 700 * np.sin(np.pi * u),), .5) * hump(s, 1.4)
def fly_by(): s = 1.1; u = T(s) - .55; return (cut(N(s), 300, 3500) + saw(310 * (1.25 - .5 / (1 + np.exp(-u * 16))), top=8) * .35) / (1 + (u / .13) ** 2)
def spin_whoosh(): s = 1.2; return cut(N(s), 500, 5000) * (.5 - .5 * np.cos(2 * np.pi * np.cumsum(glide(4, 13, s)) / R)) ** 1.6 * hump(s, .5)
def suck_in(): s = .8; return S.sweep(N(s), lambda u: (500 + 5200 * u ** 2,), .4) * (T(s) / s) ** 2.6
def zoom_in_s(): s = .55; return osc(glide(180, 1400, s, 1.4)) * (T(s) / s) ** .8 * env(s, .01, .03) * .7 + cut(N(s), 900, 7000) * (T(s) / s) ** 2 * .7
def zoom_out_s(): return zoom_in_s()[::-1].copy()
def static(): s = .7; return cut(N(s), 800, 12000) * (.35 + .65 * (np.repeat(U(0, 1, 40), int(s * R) // 40 + 1)[:int(s * R)] > .35))
def tv_off(): return seq((0, burst(.05, 1500, 9000, 80)), (.02, osc(glide(5200, 120, .4, .5)) * dec(.4, 7)))
def rise_short(): return S.riser()[int(1.2 * R):]
def sub_hit(): return np.tanh(osc(58 * (1 + 1.4 * dec(1.3, 16))) * dec(1.3, 2.4) * 2.2)
def metal_hit(): return room(ring(187, 1.8, 2.6, ((1, 1), (1.62, .9), (2.41, .8), (3.17, .7), (4.43, .5), (6.1, .4))) + burst(1.8, 500, 7000, 28), .4, .3, 6)
def epic_drum(): return room(seq(*[(t, np.tanh(osc(62 * (1 + 1.2 * dec(.9, 22))) * dec(.9, 4.5) * 2.2 + burst(.9, 100, 1200, 22) * .6) * a) for t, a in ((0, 1), (.26, .6), (.39, .7), (.52, 1.15))]), .6, .35, 5)
def lofi_loop(): return mix(2.8, *[(.35 * i, S.kick() * .9) for i in (0, 3, 4)], *[(.35 * i, S.snare()[:] * .6) for i in (2, 6)], *[(.35 * i, S.hat() * .35) for i in range(8)], *[(.7 * i, pluck(f, .7, 4) * .28) for i, f in enumerate((220, 262, 330, 294))])
def trap_roll(): return seq(*[(t, S.hat() * a) for t, a in zip(np.cumsum([0] + [.12] * 4 + [.06] * 6 + [.03] * 10), np.linspace(.5, 1, 21))])
def disco(): return mix(1.9, *[(.47 * i, S.kick()) for i in range(4)], *[(.235 + .47 * i, S.hat() * .5) for i in range(4)], *[(.47 * i + .47, S.clap() * .5) for i in (0, 2)])
def vinyl(): s = 2.2; return mix(s, (0, cut(N(s), 1000, 9000) * .05), *[(U(0, 2.15), burst(.006, 1500, 9000, 600) * U(.2, 1)) for _ in range(55)])
def orchestra_hit(): s = 1.0; return room(sum(saw(f, s, 16) for f in (130.8, 196, 261.6, 311.1, 392, 523.3)) * dec(s, 5) * .4 + burst(s, 200, 6000, 24), .4, .35, 6)


# ---- kudrat ----
def heavy_rain(): s = 3.0; return cut(N(s), 400, 10000) * env(s, .25, .5) + cut(N(s), 80, 400) * env(s, .25, .5) * .6
def drip(): d = lambda f: osc(f * (1 + .8 * T(.09) / .09)) * dec(.09, 38); return room(seq((0, d(900)), (.7, d(1150)), (1.25, d(820)), (2.0, d(1020))), .7, .5, 4)
def stream(): return mix(3.0, (0, cut(N(3.0), 400, 3000) * .22 * env(3.0, .3, .5)), *[(U(0, 2.9), osc(glide(a := U(500, 1600), a * U(1.2, 1.9), .05)) * hump(.05) * U(.2, .8)) for _ in range(150)])
def leaves(): s = 1.6; return cut(N(s), 2500, 12000) * hump(s, .6) * np.clip(.4 + cut(N(s), 0, 14) * 16, .05, 2)
def earthquake(): s = 2.8; return np.tanh(cut(N(s), 18, 130) * (1 + .6 * osc(7, s)) * 7 * env(s, .5, .8))
def blizzard(): s = 3.0; return S.sweep(N(s), lambda u: (600 + 350 * np.sin(u * 11), 1500 + 600 * np.sin(u * 7 + 2)), .3) * env(s, .5, .7)
def morning(): return mix(3.2, (0, S.crickets()[:int(3.0 * R)] * .12), *[(t, bird()[:int(.7 * R)] * a) for t, a in ((.2, .8), (1.3, .5), (2.2, .9))], (.9, koyal()[:int(.9 * R)] * .5))
def night(): return mix(3.2, (0, S.crickets() * .6), (1.0, owl()[:int(1.7 * R)] * .7), (0, cut(N(3.2), 100, 600) * .05))


# ---- jugnu khaas ----
def lamp_on(): return room(seq((0, switch() * .6), (.06, osc(glide(330, 990, .5, .5)) * dec(.5, 5)), (.12, bell1(1976, .9, 5) * .5)), .5, .35, 5)
def glow_fade(): return room(seq(*[(.13 * i, bell1(f, .9, 5) * (1 - .12 * i)) for i, f in enumerate((1568, 1319, 1175, 988, 784))]), .7, .45, 4)
def wing_flutter(): s = 1.1; return cut(N(s), 500, 5000) * np.abs(osc(glide(17, 29, s))) ** 3 * hump(s, .6)
def star_fall(): return room(seq((0, osc(glide(4300, 900, .75, 1.2)) * hump(.75, .6) * .5), *[(.05 * i, bell1(note(2093, 10 - i), .4, 11) * .4) for i in range(11)]), .7, .45, 4)
def night_portal(): s = 1.7; return room(S.sweep(N(s) * .7 + saw(110, s, 40) * .5, lambda u: (300 + 1500 * u, 900 + 2600 * u), .18) * hump(s, .8), .5, .4, 5)
def moon_rise(): s = 2.4; return room(sum(osc(glide(f, f * 1.5, s, 1.6)) * a for f, a in ((196, 1), (294, .6), (392, .5))) * hump(s, 1.2) + bell1(1175, 2.4, 2) * (T(s) / s) ** 2 * 2, .6, .35, 4)
def pixie(): return room(seq(*[(.05 * i, osc(glide(a := U(1500, 3600), a * U(1.2, 1.8), .06)) * hump(.06) * U(.5, 1)) for i in range(16)]), .4, .35, 7)
def crystal(): return room(ring(1244, 2.0, 2.2, ((1, 1), (1.5, .6), (2.02, .5), (2.99, .4), (4.1, .2))) * (1 + .25 * osc(4.2, 2.0)), .6, .35, 4)
def tiny_hero(): return tune(587, (0, 5, 9, 12, None, 9, 12), .11, lambda f: (osc(f, .22) + .4 * osc(f * 2, .22) + .2 * osc(f * 3, .22)) * dec(.22, 8))
def magic_reveal(): return seq((0, suck_in() * .7), (.78, S.magic_dust()[:int(1.5 * R)]), (.78, burst(.5, 1500, 12000, 9) * .5))


g = lambda kind, *items: [(n, kind, f) for n, f in items]
MORE2 = (g("jugnu", ("Lamp On", lamp_on), ("Glow Fade", glow_fade), ("Wing Flutter", wing_flutter), ("Star Fall", star_fall), ("Night Portal", night_portal), ("Moon Rise", moon_rise), ("Pixie Talk", pixie), ("Crystal", crystal), ("Tiny Hero", tiny_hero), ("Magic Reveal", magic_reveal))
 + g("funny", ("Spring Jump", spring_jump), ("Wrong Answer", wrong_answer), ("Dakaar", burp), ("Kharrate", snore), ("Murga", rooster), ("Ghost Ooh", ghost_ooh), ("Robot Villain", evil_laugh_bot), ("Mouse Squeak", mouse), ("Pig Oink", pig), ("Tiptoe", tiptoe), ("Ba Dum Tss", comedy_end), ("Balloon Squeak", balloon), ("Popcorn", pop_corn), ("Confused Hmm", confused), ("Kazoo", kazoo), ("Bubble Talk", bubble_talk))
 + g("desi", ("Bansuri", bansuri), ("Shehnai", shehnai), ("Dholak", dholak), ("Nagada", nagada), ("Aarti Ghanti", aarti), ("Patakhe", patakha), ("Rocket", rocket), ("Anar", anar), ("Pichkari", pichkari), ("Holi Dhol", holi_dhol), ("Sitar", sitar), ("Big Ghanta", ghanti_big), ("Chimta", chimta), ("Alaav", lohri_fire))
 + g("love", ("Music Box", music_box), ("Harp Up", harp), ("Harp Down", harp_down), ("Wind Chimes", wind_chimes), ("Love Beat", love_beat), ("Soft Piano", piano_soft), ("Kiss", kiss), ("Petals", rose_petal), ("Twinkle", twinkle), ("Dreamy Pad", dreamy_pad))
 + g("scary", ("Horror Hit", horror_hit), ("Creaky Door", creepy_door), ("Scare Strings", violin_scare), ("Dark Drone", dark_drone), ("Whisper Wind", whisper_wind), ("Owl", owl), ("Suspense", suspense), ("Ghost Reverse", ghost_reverse))
 + g("action", ("Explosion", explosion), ("Laser", laser), ("Laser Burst", laser_burst), ("Sword", sword), ("Slap", slap), ("Body Hit", body_hit), ("Triple Punch", triple_punch), ("Power Up", power_up), ("Power Down", power_down), ("Shield", shield), ("Teleport", teleport), ("UFO", ufo), ("Robot Start", robot_on), ("Slow Motion", slow_mo), ("Glass Break", glass), ("Alarm", alarm), ("Siren", siren))
 + g("animal", ("Chidiya", bird), ("Koyal", koyal), ("Cat Meow", cat), ("Dog Bark", dog), ("Frog", frog), ("Cow Moo", cow), ("Bee", bee), ("Horse Run", horse), ("Snake Hiss", snake))
 + g("city", ("Train Horn", train_horn), ("Steam Whistle", steam_whistle), ("Train Run", train_run), ("Car Start", car_start), ("Bike Pass", bike_pass), ("Brakes", brakes), ("Car Horn", car_horn), ("Reverse Beep", reverse_beep), ("Phone Ring", phone_ring), ("Door Bell", door_bell), ("Knock", knock), ("Aeroplane", aeroplane), ("Water Pour", water_pour))
 + g("alert", ("Referee Whistle", whistle_ref), ("Cricket Bat", cricket_bat), ("Ball Bounce", ball_bounce), ("Game Over", game_over), ("Game Jump", jump), ("Bonus", bonus), ("Fast Timer", tick_fast), ("Winner", win_fanfare), ("Swipe", swipe), ("Wood Tap", tap_wood), ("Switch", switch), ("Page Turn", page_turn), ("Pencil", pencil), ("Zip", zip_up), ("Scan Beep", scan), ("Soft Error", error_soft), ("Mic Drop", mic_drop))
 + g("beat", ("Whip", whip), ("Deep Whoosh", deep_whoosh), ("Fly By", fly_by), ("Spin Whoosh", spin_whoosh), ("Suck In", suck_in), ("Zoom In", zoom_in_s), ("Zoom Out", zoom_out_s), ("TV Static", static), ("TV Off", tv_off), ("Short Riser", rise_short), ("Sub Hit", sub_hit), ("Metal Hit", metal_hit), ("Epic Drums", epic_drum), ("Lofi Loop", lofi_loop), ("Trap Roll", trap_roll), ("Disco Beat", disco), ("Vinyl Crackle", vinyl), ("Orchestra Hit", orchestra_hit))
 + g("nature", ("Heavy Rain", heavy_rain), ("Water Drip", drip), ("Stream", stream), ("Dry Leaves", leaves), ("Earthquake", earthquake), ("Blizzard", blizzard), ("Morning Birds", morning), ("Night Jungle", night)))
