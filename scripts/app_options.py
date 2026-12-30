#!/usr/bin/env python3
"""docs/app-options-names.md banata hai: app ke har effect, animation, transition, filter ka naam, app se hi (haath se mat likho).
    bash scripts/check.sh CountTest && python3 scripts/app_options.py
    python3 scripts/app_options.py glitter      naam khojo"""
import collections, os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
rows = [l.rstrip("\n").split("\t") for l in open(os.path.join(ROOT, "timeline/build/shots/naam.txt"), encoding="utf-8")]
if len(sys.argv) > 1:
    q = " ".join(sys.argv[1:]).lower(); [print(f"{g}: {n}") for g, i, n in rows if q in n.lower() or q in i.lower()]; sys.exit()
sets = collections.OrderedDict()
for g, i, n in rows: sets.setdefault(g, []).append(" ".join(n.split()))
out = ["# App के सारे नाम", "", "App से अपने आप बनी सूची (`scripts/app_options.py`), हाथ से मत बदलो। Options और मिलान: [app-options.md](app-options.md)।", "", "| सूची | कुल |", "|---|---|"]
out += [f"| {g} | {len(v)} |" for g, v in sets.items()]
for g, v in sets.items(): out += ["", f"## {g} ({len(v)})", "", " · ".join(sorted(v, key=str.lower))]
open(os.path.join(ROOT, "docs/app-options-names.md"), "w", encoding="utf-8").write("\n".join(out) + "\n"); print(len(rows), "naam")
