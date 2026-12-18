#!/usr/bin/env python3
"""
JugnuClip editor-log (debug build ka REC) ka vishleshan.

  python3 scripts/analyze_editor_log.py --pull            # phone se nayi log + aawaz nikaal kar jaanche (adb)
  python3 scripts/analyze_editor_log.py debug-logs/editor-log-20261218-210737.txt
  python3 scripts/analyze_editor_log.py LOG.txt --note "last clip trim karte hi preview atak gaya"
  python3 scripts/analyze_editor_log.py LOG.txt --no-audio --lang hi --window 5

Kya karta hai
  1. log padhta hai: kya kiya (tap, play, scrub, trim, split...), timeline pehle / baad me.
  2. apni jaanch: log ki WARN, kho gaya update (ek badlav ne doosre ko mita diya), kuchh range se bahar, edit ke baad playhead ka kood.
  3. aawaz (.m4a, log ke saath bani) ko Whisper se likhta hai (Tools ke venv se, offline) aur jo bola gaya use
     us samay ki ghatnaon se milata hai; "problem / galat / atak / nahi ..." jaise shabd dikhen to use REPORTED ISSUE batata hai.
  4. report `<log>.report.md` me bhi rakhta hai.
Sirf Python standard library chahiye (aawaz ke liye Tools ka venv + ffmpeg).
"""
import argparse, glob, json, os, re, subprocess, sys, textwrap

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TOOLS = os.environ.get("JUGNU_TOOLS", "/Volumes/MyExternalDrive/VideoEditor/Tools")
ADB = os.environ.get("ADB", os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"))
PHONE_DIR = "/sdcard/Android/data/com.jugnuclip.app/files/editor-logs"
LOCAL_DIR = os.path.join(ROOT, "debug-logs")

ISSUE_WORDS = [
    # English / Hinglish (roman)
    "issue", "problem", "bug", "wrong", "galat", "nahi", "nahin", "atak", "atka", "lag", "hang", "crash", "freeze", "stuck", "kharab",
    "ulta", "gayab", "jump", "kood", "flicker", "glitch", "slow", "hona chahiye", "should", "expected", "error", "not working", "kaam nahi",
    # Devanagari
    "गलत", "नहीं", "समस्या", "दिक्कत", "अटक", "अटका", "लैग", "हैंग", "क्रैश", "खराब", "उल्टा", "गायब", "कूद", "बग", "इश्यू", "प्रॉब्लम", "होना चाहिए", "चाहिए था", "काम नहीं",
]

EV = re.compile(r"^([+-]\d+(?:\.\d+)?)s\s+([A-Z]+)\s*(.*)$")


# ---------- phone se ----------
def pull():
    os.makedirs(LOCAL_DIR, exist_ok=True)
    out = subprocess.run([ADB, "shell", f"ls {PHONE_DIR}"], capture_output=True, text=True)
    if out.returncode != 0 or "No such" in out.stdout + out.stderr:
        sys.exit("Phone se log nahi mili (adb jura hai? debug build me REC dabaya?):\n" + (out.stdout + out.stderr).strip())
    names = [n.strip() for n in out.stdout.split() if n.strip().startswith("editor-log-")]
    if not names:
        sys.exit("Phone par koi editor-log nahi hai.")
    for n in names:
        subprocess.run([ADB, "pull", f"{PHONE_DIR}/{n}", LOCAL_DIR], capture_output=True)
    logs = sorted(glob.glob(os.path.join(LOCAL_DIR, "editor-log-*.txt")))
    print(f"Phone se {len(names)} file utari -> {LOCAL_DIR}")
    return logs[-1]


# ---------- log padhna ----------
def parse(path):
    lines = open(path, encoding="utf-8").read().split("\n")
    d = {"path": path, "device": "", "audio": None, "before": [], "events": [], "start": [], "end": [], "summary": []}
    sec = 0
    for ln in lines:
        m = re.match(r"^=== (\d)\.", ln)
        if m:
            sec = int(m.group(1)); continue
        if ln.startswith("Device:"): d["device"] = ln[7:].strip()
        if ln.startswith("Audio:"):
            a = ln[6:].strip(); d["audio"] = None if a == "none" else a
        if sec in (1, 3):
            m = EV.match(ln)
            if m:
                e = {"t": float(m.group(1)), "kind": m.group(2), "text": m.group(3), "detail": []}
                d["before" if sec == 1 else "events"].append(e)
            elif ln.startswith("        ") and (d["events"] if sec == 3 else d["before"]):
                (d["events"] if sec == 3 else d["before"])[-1]["detail"].append(ln.strip())
        elif sec == 2: d["start"].append(ln)
        elif sec == 4: d["end"].append(ln)
        elif sec == 5: d["summary"].append(ln)
    return d


def clips_of(lines):
    out = []
    for ln in lines:
        m = re.match(r"^clip\[(\d+)\]: source=([^,]*), start=([\d.]+), duration=([\d.]+), speed=([\d.]+)", ln)
        if m: out.append({"i": int(m.group(1)), "src": m.group(2), "start": float(m.group(3)), "dur": float(m.group(4)), "speed": float(m.group(5))})
    return out


def total_of(lines):
    for ln in lines:
        m = re.match(r"^total length ([\d.]+)s", ln)
        if m: return float(m.group(1))


# ---------- samajh: diff ko saral bhasha me ----------
def human(detail):
    out = []
    for ln in detail:
        m = re.match(r"^clip\[(\d+)\]: (.*)$", ln)
        if m:
            i, body = int(m.group(1)), m.group(2)
            ch = dict((k, (a, b)) for k, a, b in re.findall(r"(\w+) ([\d.\-]+|\S+) → ([\d.\-]+|\S+)", body))
            if "start" in ch and "duration" in ch and _eq(_f(ch["start"][1]) - _f(ch["start"][0]), _f(ch["duration"][0]) - _f(ch["duration"][1])):
                out.append(f"clip #{i}: START trimmed by {_f(ch['start'][1]) - _f(ch['start'][0]):.1f}s (starts at source {ch['start'][1]}s, now {ch['duration'][1]}s long)"); continue
            if "duration" in ch and "start" not in ch:
                a, b = _f(ch["duration"][0]), _f(ch["duration"][1])
                out.append(f"clip #{i}: {'END trimmed' if b < a else 'END extended'} by {abs(a - b):.1f}s ({a}s → {b}s)"); continue
            out.append(f"clip #{i}: {body}"); continue
        out.append(ln)
    return out


def _f(x):
    try: return float(x)
    except Exception: return 0.0


def _eq(a, b): return abs(a - b) < 0.06


# ---------- apni jaanch ----------
def checks(d):
    found = []
    ev = d["events"]
    # 1) log ki apni WARN
    for e in ev:
        if e["kind"] == "WARN": found.append((e["t"], "log WARN", e["text"]))
    # 2) kho gaya update: har EDIT ka "total length a → b" me a, pichhle EDIT ke b se milna chahiye
    last = total_of(d["start"])
    for e in ev:
        if e["kind"] not in ("EDIT", "UNDO", "REDO"): continue
        tot = next((re.match(r"total length ([\d.]+)s → ([\d.]+)s", x) for x in e["detail"] if x.startswith("total length")), None)
        if tot:
            a, b = float(tot.group(1)), float(tot.group(2))
            if last is not None and abs(a - last) > 0.06:
                found.append((e["t"], "LOST UPDATE?", f"this {e['kind']} says the timeline was {a}s long before it, but the previous change left it at {last}s — one change may have overwritten another (or the 'before' was stale)"))
            last = b
    end_total = total_of(d["end"])
    if last is not None and end_total is not None and abs(last - end_total) > 0.06:
        found.append((ev[-1]["t"] if ev else 0, "END MISMATCH", f"after the last change the length should be {last}s but the final timeline is {end_total}s"))
    # 3) seek range se bahar
    for e in ev:
        m = re.search(r"playhead (?:[\d.\-]+s → )?(-?[\d.]+)s", e["text"])
        if e["kind"] in ("SEEK", "SCRUB") and m and float(m.group(1)) < -0.001:
            found.append((e["t"], "NEGATIVE SEEK", f"playhead was asked to go to {m.group(1)}s (below 0)"))
    # 4) edit ke turant baad playhead ka kood
    for i, e in enumerate(ev):
        if e["kind"] == "EDIT":
            m0 = re.match(r"at ([\d.]+)s", e["text"])
            for k, n in enumerate(ev[i + 1:i + 3]):
                nxt = ev[i + 2 + k] if i + 2 + k < len(ev) else None
                scrubbing = n["kind"] == "SCRUB" or (nxt is not None and nxt["kind"] in ("SEEK", "SCRUB") and nxt["t"] - n["t"] < 0.3)   # ungli se kheench raha hai
                if n["kind"] in ("SEEK", "SCRUB") and not scrubbing and n["t"] - e["t"] < 1.0 and m0:
                    m = re.search(r"→ ?(-?[\d.]+)s", n["text"]) or re.search(r"playhead → (-?[\d.]+)s", n["text"])
                    if m and abs(float(m.group(1)) - float(m0.group(1))) > 0.5:
                        found.append((n["t"], "PLAYHEAD JUMP", f"right after the edit at {m0.group(1)}s the playhead moved to {m.group(1)}s (expected? it moved by itself, no finger drag in between)"))
                    break
    # 5) clip ka jod: kul lambai = clips ka jod
    for name, lines in (("start", d["start"]), ("end", d["end"])):
        cs, tot = clips_of(lines), total_of(lines)
        if cs and tot is not None and abs(sum(c["dur"] for c in cs) - tot) > 0.15:
            found.append((0, "SUM MISMATCH", f"{name}: clips add up to {sum(c['dur'] for c in cs):.1f}s but total says {tot}s"))
    return sorted(found)


# ---------- aawaz ----------
def transcribe(audio, lang, cache):
    if os.path.exists(cache): return json.load(open(cache, encoding="utf-8"))
    py = os.path.join(TOOLS, "venv", "bin", "python")
    models = os.path.join(TOOLS, "models", "whisper")
    if not (os.path.exists(py) and os.path.isdir(models)):
        print(f"  (aawaz nahi likhi: Tools ka venv / whisper model nahi mila: {TOOLS})"); return None
    code = ("import sys,json,whisper;m=whisper.load_model('small',download_root=sys.argv[1]);"
            "kw={'verbose':None,'fp16':False,'word_timestamps':True,'condition_on_previous_text':False};kw.update({'language':sys.argv[3]} if sys.argv[3]!='auto' else {});"
            "r=m.transcribe(sys.argv[2],**kw);print(json.dumps({'language':r.get('language'),'segments':[{'start':s['start'],'end':s['end'],'text':s['text'].strip(),'words':[{'start':w['start'],'end':w['end'],'word':w['word']} for w in s.get('words',[])]} for s in r['segments']]},ensure_ascii=False))")
    env = dict(os.environ, PATH=os.pathsep.join([os.path.join(TOOLS, "bin"), os.path.join(TOOLS, "ffmpeg"), "/opt/homebrew/bin", os.environ.get("PATH", "")]))
    print("  aawaz likh raha hoon (Whisper, offline)…")
    p = subprocess.run([py, "-c", code, models, audio, lang or "auto"], capture_output=True, text=True, env=env)
    if p.returncode != 0:
        print("  (Whisper chala nahi)", p.stderr.strip().splitlines()[-1:] or ""); return None
    res = json.loads(p.stdout.strip().splitlines()[-1])
    res["segments"] = regroup(res["segments"])
    json.dump(res, open(cache, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return res


def regroup(segments, gap=1.2):
    """Lambi chuppi ke baad ke shabd alag tukda: samay sahi dikhe (Whisper chuppi ko bhi segment me jod deta hai)."""
    words = [w for s in segments for w in s.get("words", [])]
    if not words: return segments
    out, cur = [], [words[0]]
    for w in words[1:]:
        if w["start"] - cur[-1]["end"] > gap: out.append(cur); cur = []
        cur.append(w)
    out.append(cur)
    return [{"start": g[0]["start"], "end": g[-1]["end"], "text": "".join(w["word"] for w in g).strip()} for g in out]


def issue_like(text):
    t = text.lower()
    return [w for w in ISSUE_WORDS if w in t]


# ---------- report ----------
def report(d, args):
    out = []
    P = out.append
    ev = d["events"]
    dur = max([e["t"] for e in ev], default=0)
    P(f"# Editor log report\n\n- file: `{os.path.basename(d['path'])}`\n- {d['device']}\n- recording length: {dur:.0f}s, events: {len(ev)}\n")
    cs0, cs1 = clips_of(d["start"]), clips_of(d["end"])
    P("## 1. Timeline: when REC was pressed → when it stopped\n")
    P(f"- length {total_of(d['start'])}s → {total_of(d['end'])}s, clips {len(cs0)} → {len(cs1)}")
    for i in range(max(len(cs0), len(cs1))):
        a = cs0[i] if i < len(cs0) else None; b = cs1[i] if i < len(cs1) else None
        f = lambda c: f"{c['src']} from {c['start']}s, {c['dur']}s, speed {c['speed']}" if c else "—"
        P(f"  - clip #{i}: {f(a)}" + ("" if a == b else f"  →  {f(b)}"))
    P("\n## 2. What you did (in order)\n")
    for e in d["before"]: P(f"- `{e['t']:+.1f}s` (before REC) {e['kind']} {e['text']}")
    for e in ev:
        if e["kind"] in ("REC",): continue
        line = f"- `{e['t']:+.1f}s` **{e['kind']}** {e['text'].splitlines()[0] if e['text'] else ''}"
        P(line)
        for h in human(e["detail"]): P(f"    - {h}")
    ck = checks(d)
    P("\n## 3. Problems found automatically\n")
    if not ck: P("- none (no rule broken, no lost update, no odd playhead jump)")
    for t, kind, msg in ck: P(f"- `{t:+.1f}s` **{kind}**: {msg}")
    d["checks"] = ck

    # aawaz
    audio = None
    if d["audio"] and not args.no_audio:
        cand = os.path.join(os.path.dirname(d["path"]), d["audio"])
        if os.path.exists(cand): audio = cand
        else: P(f"\n(audio `{d['audio']}` is not next to the log; pull it with --pull)")
    notes = []
    if args.note: notes.append({"start": 0, "end": dur, "text": args.note, "manual": True})
    if audio:
        tr = transcribe(audio, args.lang, audio + ".transcript.json")
        if tr:
            P(f"\n## 4. What you said (Whisper, language {tr.get('language')})\n")
            for s in tr["segments"]:
                s["start"] += args.offset; s["end"] += args.offset
                bad = issue_like(s["text"])
                P(f"- `{s['start']:+.1f}s … {s['end']:+.1f}s` “{s['text']}”" + (f"   ⚠ issue words: {', '.join(bad)}" if bad else ""))
                if bad: notes.append(s)
    if notes or audio:
        P("\n## 5. Reported issue ↔ what the log shows at that time\n")
        if not notes: P("- nothing you said looked like an issue report (no words like problem / galat / atak / nahi…). Read section 4 yourself.")
        for n in notes:
            w = args.window
            P(f"### “{n['text']}”  (at {n['start']:+.1f}s)" + ("  [from --note]" if n.get("manual") else ""))
            near = [e for e in ev if n["start"] - w <= e["t"] <= n["end"] + w and e["kind"] != "REC"] if not n.get("manual") else ev
            for e in near: P(f"- `{e['t']:+.1f}s` {e['kind']} {e['text'].splitlines()[0]}" + "".join(f"\n    - {h}" for h in human(e["detail"])))
            if not near: P("- no events near this moment (the issue may be in playback / preview, which the log does not see)")
            rel = [c for c in ck if n.get("manual") or n["start"] - w <= c[0] <= n["end"] + w]
            for t, kind, msg in rel: P(f"- ⚠ automatic check at `{t:+.1f}s`: **{kind}** — {msg}")
            if not rel: P("- no automatic check fired here: the data in the log looks consistent, so the problem is probably visual / playback (not a wrong timeline value)")
    return "\n".join(out)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("log", nargs="?", help="editor-log-*.txt (na do to sabse nayi debug-logs/ me se)")
    ap.add_argument("--pull", action="store_true", help="pehle phone se adb pull")
    ap.add_argument("--no-audio", action="store_true", help="aawaz na likho")
    ap.add_argument("--lang", default="hi", help="Whisper bhasha (hi, en, auto). default hi")
    ap.add_argument("--note", help="issue apne shabdon me likho (aawaz na ho tab)")
    ap.add_argument("--window", type=float, default=4.0, help="bole gaye shabd ke aas-paas kitne second ki ghatnayen dikhani hain")
    ap.add_argument("--offset", type=float, default=0.0, help="aawaz aur log ke samay ka antar (second)")
    args = ap.parse_args()
    path = args.log or (pull() if args.pull else None)
    if args.pull and args.log: pull()
    if not path:
        logs = sorted(glob.glob(os.path.join(LOCAL_DIR, "editor-log-*.txt")))
        if not logs: sys.exit("Koi log nahi. --pull se phone se lao, ya path do.")
        path = logs[-1]
    d = parse(path)
    text = report(d, args)
    rp = re.sub(r"\.txt$", "", path) + ".report.md"
    open(rp, "w", encoding="utf-8").write(text)
    print(text)
    print(f"\n[report saved: {rp}]")


if __name__ == "__main__":
    main()
