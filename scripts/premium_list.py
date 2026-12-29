#!/usr/bin/env python3
"""docs/premium-effects.md banata hai: recordings me dikhe har effect ki gini hui soochi (scripts/premium_catalog.json) + hamara haal (`Pro.kt` ke aakhri khaane ka number, jaise T12).
    python3 scripts/premium_list.py
Naye effect banao to `Pro.kt` me sahi number likho aur ise chalao; gintiyan khud badalti hain."""
import json, os, re, collections
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
cat = json.load(open(os.path.join(ROOT, "scripts/premium_catalog.json"), encoding="utf-8"))
text = open(os.path.join(ROOT, "timeline/src/commonMain/kotlin/org/droidhubworld/timeline/model/Pro.kt"), encoding="utf-8").read()
made, names = {}, []
for line in text[text.index('RECIPES = """') + 13:].split('"""')[0].split("\n"):
    if line.strip() and line[0] != "#":
        c = [v.strip() for v in line.split("|")]; names.append((c[0], c[1]))
        for ref in filter(None, (c[5] if len(c) > 5 else "").split(",")): made[ref] = c[0]
# jo pehle se app me hain ya jinke liye insaan ka mask chahiye
OTHER = cat["other"]
norm = lambda s: re.sub("[^a-z0-9]", "", s.lower())
# ek hi naam kai samooh me: ek jagah bana to doosri jagah bhi bana (sirf poore naam par; "..." wale alag ho sakte hain)
full = {norm(e): made[f"{g['key']}{n}"] for g in cat["groups"] for n, e in g["items"] if f"{g['key']}{n}" in made and not e.endswith("..")}
rows, done, total = [], 0, 0
body = []
for g in cat["groups"]:
    ok, lines = 0, []
    for n, e in g["items"]:
        ref = f"{g['key']}{n}"; mine = made.get(ref) or full.get(norm(e)) if not e.endswith("..") else made.get(ref)
        state = f"✅ {mine}" if mine else OTHER.get(ref, "☐"); ok += state.startswith("✅")
        lines.append(f"| {ref} | {e.replace('|', '/')} | {state} |")
    done += ok; total += len(g["items"]); rows.append(f"| {g['name']} | {len(g['items'])} | {ok} | {len(g['items']) - ok} |")
    body.append(f"## {g['name']} ({ok} / {len(g['items'])})\n\n| नंबर | Video में नाम | हमारे app में |\n|---|---|---|\n" + "\n".join(lines) + "\n")
B = collections.defaultdict(collections.Counter)
for g in cat["groups"]:
    for _, e in g["items"]: B[norm(e)][g["name"]] += 1
unique = sum(max(c.values()) for c in B.values())
head = f"""# Premium effects: गिनी हुई सूची

28 और 29 दिसंबर 2026 की छह screen recording से। **यह file script से बनती है** (`python3 scripts/premium_list.py`), हाथ से न बदलें।

| | गिनती |
|---|---|
| हमारे app में बने Premium effects | **{len(names)}** |
| Recordings की सूची में कुल जगह ({len(cat['groups'])} समूह) | {total} |
| दोहराए नाम हटाकर, अंदाज़न अलग effects | क़रीब {round(unique, -1)} |
| सूची में बन चुके | {done} |
| सूची में बाक़ी | {total - done} |

- नाम recording से पढ़े गए हैं; लंबे नाम video में ही "..." से कटे हैं, इसलिए कहीं-कहीं अक्षर ग़लत हो सकते हैं।
- एक ही effect कई समूहों में दिखता है। पूरा नाम एक जैसा हो तो एक बार बनाना काफ़ी है।
- हमारे नाम, रंग और सूत्र अपने हैं; किसी app की media या file इस्तेमाल नहीं हुई।

| समूह | कुल | बने | बाक़ी |
|---|---|---|---|
""" + "\n".join(rows) + "\n\n"
open(os.path.join(ROOT, "docs/premium-effects.md"), "w", encoding="utf-8").write(head + "\n".join(body))
print(f"bane {len(names)}, soochi {total}, alag ~{unique}, soochi me bane {done}")
