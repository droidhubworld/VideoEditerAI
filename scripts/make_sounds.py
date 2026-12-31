#!/usr/bin/env python3
"""App ke apne sound effects banata hai (sab ganit se bante hain, bahar ki koi recording nahi).

Likhta hai: assets/sounds/<naam>.wav (mono, 44.1 kHz, 16 bit) aur index.txt (file|khana|second).
Chalao:  python3 scripts/make_sounds.py      (numpy chahiye)
"""
import os, subprocess, tempfile, wave
import numpy as np

RATE = 44100
TMP = tempfile.gettempdir()
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../assets/sounds")
rng = np.random.default_rng(7)


def t(sec): return np.arange(int(sec * RATE)) / RATE
def noise(sec): return rng.uniform(-1, 1, int(sec * RATE))
def sine(freq): return np.sin(2 * np.pi * np.cumsum(freq) / RATE)      # freq: har sample ka Hz
def decay(sec, k): return np.exp(-t(sec) * k)


def bump(sec, peak=.5, sharp=2.0):
    """0 -> 1 -> 0, `peak` par sabse tez."""
    x = t(sec) / sec
    return np.where(x < peak, x / peak, (1 - x) / (1 - peak)).clip(0, 1) ** sharp


def band(x, low, high):
    """`low`..`high` Hz ke beech (har sample ka apna ho sakta hai): do ek-kadam filter."""
    low = np.broadcast_to(low, x.shape); high = np.broadcast_to(high, x.shape)
    a = 1 - np.exp(-2 * np.pi * high / RATE); b = 1 - np.exp(-2 * np.pi * low / RATE)
    out = np.empty_like(x); p = q = r = 0.0
    for i, v in enumerate(x):
        p += a[i] * (v - p); q += a[i] * (p - q); r += b[i] * (q - r)
        out[i] = q - r
    return out


def put(sec, *parts):
    """(kab, tukda) jodkar ek."""
    out = np.zeros(int(sec * RATE))
    for at, part in parts:
        i = int(at * RATE); n = min(len(part), len(out) - i)
        out[i:i + n] += part[:n]
    return out


def whoosh(sec, low, high, peak=.5):
    e = bump(sec, peak, 1.6)
    mid = low + (high - low) * e
    return band(noise(sec), mid * .5, mid * 1.6) * e


def click(freq, sec=.05): return sine(np.full(int(sec * RATE), freq)) * decay(sec, 140) + band(noise(sec), 1500, 9000) * decay(sec, 320) * .8


def glitch():
    parts = []
    at = 0.0
    while at < .46:
        n = rng.uniform(.015, .05); f = rng.choice([220, 440, 880, 1760, 3300])
        x = np.sign(sine(np.full(int(n * RATE), float(f)))) * .5 if rng.random() < .6 else noise(n) * .7
        parts.append((at, x)); at += n + (rng.uniform(0, .03) if rng.random() < .4 else 0)
    return put(.5, *parts)


def bell(sec, base): return sum(sine(np.full(int(sec * RATE), base * k)) * decay(sec, 3 + 2.2 * i) / (i + 1) for i, k in enumerate((1, 2.0, 3.01, 4.2)))


SOUNDS = [
    ("Fast Whoosh", "whoosh", whoosh(.45, 500, 5000, .55)),
    ("Soft Whoosh", "whoosh", whoosh(.9, 250, 1800, .5)),
    ("Double Whoosh", "whoosh", put(.85, (0, whoosh(.4, 500, 4500)), (.38, whoosh(.45, 600, 6000)))),
    ("Soft Click", "click", click(1900)),
    ("Key Tap", "click", put(.1, (0, click(900, .04)), (.055, click(1500, .03) * .5))),
    ("Camera Shutter", "click", put(.26, (0, band(noise(.05), 1200, 8000) * decay(.05, 90)), (.03, click(700, .05) * .6), (.15, band(noise(.08), 900, 6000) * decay(.08, 60)))),
    ("Rising Sweep", "transition", (sine(180 * 2 ** (t(2.0) / 2.0 * 3.2)) * .45 + band(noise(2.0), 400 + 2500 * t(2.0), 900 + 5000 * t(2.0))) * (t(2.0) / 2.0) ** 2),
    ("Reverse Swell", "transition", (band(noise(1.3), 200, 3500) + sine(np.full(int(1.3 * RATE), 220.0)) * .3)[:int(1.3 * RATE)] * (t(1.3) / 1.3) ** 3.5),
    ("Glitch Cut", "transition", glitch()),
    ("Pop", "pop", sine(420 + 900 * np.exp(-t(.12) * 45)) * decay(.12, 38)),
    ("Bubble", "pop", put(.28, (0, sine(320 + 2600 * t(.12)) * bump(.12, .3, 1)), (.13, sine(520 + 3800 * t(.12)) * bump(.12, .3, 1) * .8))),
    ("Ding", "pop", bell(1.3, 1320)),
    ("Cinematic Boom", "impact", np.tanh((sine(34 + 60 * np.exp(-t(2.4) * 7)) * decay(2.4, 1.9) + band(noise(2.4), 40, 900) * decay(2.4, 6) * .8) * 1.8)),
    ("Punch Hit", "impact", np.tanh((sine(55 + 190 * np.exp(-t(.4) * 28)) * decay(.4, 11) + band(noise(.4), 700, 5000) * decay(.4, 45)) * 1.8)),
    ("Deep Drop", "impact", sine(170 * np.exp(-t(1.5) * 1.5) + 28) * decay(1.5, 1.6)),
]


NEW = {"jugnu", "funny", "desi", "beat", "alert", "nature", "love", "scary", "action", "animal", "city"}


def main():
    os.makedirs(OUT, exist_ok=True)
    index = []
    from sounds_more import MORE
    from sounds_more2 import MORE2   # purane ke baad: unka shor (rng) na khisake
    for name, kind, x in SOUNDS + [(n, k, f()) for n, k, f in MORE + MORE2]:
        x = np.asarray(x, dtype=float); x = x - x.mean() if kind in NEW else x
        edge = min(len(x) // 50, int(.004 * RATE))                   # shuru / ant par "tick" nahi; click ki chot bachi rahe
        x[:edge] *= np.linspace(0, 1, edge); x[-edge * 4:] *= np.linspace(1, 0, edge * 4)
        x = x / np.abs(x).max() * (.45 if name == "Glitch Cut" else .8)   # sab barabar oonche, kinare par jagah
        fresh = kind in NEW
        if fresh:
            # lagatar bajne wali (horn, seeti) chhoti chot walon se zyada tez na lagein: sabse tez .3 s ka star ek had tak
            n = min(len(x), int(.3 * RATE)); loud = np.sqrt(np.convolve(x ** 2, np.ones(n) / n, "valid").max()); x = x * min(1, .2 / loud)
        path = os.path.join(TMP if fresh else OUT, name + ".wav")
        with wave.open(path, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
            w.writeframes((x * 32767).astype("<i2").tobytes())
        ext = "wav"
        if fresh:
            # 200 se zyada awaazein: AAC me, warna app 15 MB badi ho jati. Pehli 15 purane projects ke liye .wav hi
            ext = "m4a"; subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", path, "-c:a", "aac", "-b:a", "112k", "-map_metadata", "-1", "-movflags", "+faststart", os.path.join(OUT, name + ".m4a")], check=True); os.remove(path)
        index.append(f"{name}.{ext}|{kind}|{len(x) / RATE:.2f}")
        print(index[-1])
    with open(os.path.join(OUT, "index.txt"), "w") as f: f.write("\n".join(index) + "\n")


if __name__ == "__main__": main()
