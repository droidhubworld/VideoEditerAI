"""Emulator ko haath jaisa chalana: naam se dabana, khinchna, tasveer. Sirf emulator-* par chalta hai, kabhi asli phone par nahi."""
import subprocess, re, time, sys, os, html
ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"); S = os.environ.get("EMU", "emulator-5554"); assert S.startswith("emulator-")
OUT = os.path.expanduser("~/.cache/videomaker-emulator"); os.makedirs(OUT, exist_ok=True)
def sh(*a, raw=False, t=40):
    r = subprocess.run([ADB, "-s", S, *a], capture_output=True, timeout=t); return r.stdout if raw else r.stdout.decode(errors="replace")
def nodes():
    for _ in range(4):
        x = sh("exec-out", "uiautomator", "dump", "/dev/tty")
        if "<hierarchy" in x: break
        time.sleep(.6)
    out = []
    for m in re.finditer(r"<node [^>]*>", x):
        g = lambda k: html.unescape((re.search(rf' {k}="([^"]*)"', m[0]) or [0, ""])[1])
        b = list(map(int, re.findall(r"-?\d+", g("bounds"))))
        if len(b) == 4: out.append(dict(text=(g("text") or g("content-desc")).replace("\n", " "), b=b, x=(b[0] + b[2]) // 2, y=(b[1] + b[3]) // 2, cls=g("class")))
    return out
def texts(): return [(n["text"], n["x"], n["y"]) for n in nodes() if n["text"].strip()]
def find(t, last=False, part=False):
    l = [n for n in nodes() if (t in n["text"] if part else n["text"] == t)]; return (l[-1] if last else l[0]) if l else None
def click(x, y, w=.7): sh("shell", "input", "tap", str(int(x)), str(int(y))); time.sleep(w)
def tap(t, last=False, part=False, w=.8, dy=0):
    n = find(t, last, part)
    if not n: raise SystemExit(f"'{t}' nahi mila; dikhta hai: {[a for a, *_ in texts()][:60]}")
    click(n["x"], n["y"] + dy, w); return n
def drag(x, y, x2, y2, ms=400, w=.6): sh("shell", "input", "swipe", *map(str, map(int, (x, y, x2, y2, ms)))); time.sleep(w)
def shot(n):
    p = f"{OUT}/{n}.png"; open(p, "wb").write(sh("exec-out", "screencap", "-p", raw=True)); return p
def main():
    """Mukhya patti: kuchh chuna ho to baayen wale ⌄ se chhodo."""
    for _ in range(3):
        if any(n["text"] == "Voiceover" and n["y"] > 2150 for n in nodes()): return
        click(78, 2250, .7)
def tool(t):
    """Neeche ki patti ka tool: na dikhe to patti khiskao; ant aa jaye to ruk jao."""
    was = None
    for way in (1, -1):
        was = None
        for k in range(12):
            here = [n for n in nodes() if n["y"] > 2150 and n["text"]]
            n = [n for n in here if n["text"] == t and 60 < n["x"] < 1040]
            if n: click(n[-1]["x"], n[-1]["y"], .9); return True
            key = [(n["text"], n["x"]) for n in here]
            if key == was: break
            was = key; drag(900, 2230, 900 - 560 * way, 2230, 350, .4) if way > 0 else drag(300, 2230, 860, 2230, 350, .4)
    raise SystemExit(f"tool '{t}' nahi: {[n['text'] for n in here]}")
def close():
    n = find("Done", last=True)
    if n: click(n["x"], n["y"], .7)
def crash(): return sh("logcat", "-d", "-b", "crash")[-1500:]
def sheet(names, out, h=900, c=6):
    from PIL import Image, ImageDraw
    im = [Image.open(f"{OUT}/{n}.png").convert("RGB") for n in names]; w = int(im[0].width * h / im[0].height); c = min(c, len(im))
    o = Image.new("RGB", (c * (w + 4), ((len(im) + c - 1) // c) * (h + 4)), "white")
    for k, i in enumerate(im): o.paste(i.resize((w, h)), (k % c * (w + 4), k // c * (h + 4))); ImageDraw.Draw(o).text((k % c * (w + 4) + 6, k // c * (h + 4) + 4), names[k], fill="red")
    o.save(f"{OUT}/{out}.png"); return f"{OUT}/{out}.png"
