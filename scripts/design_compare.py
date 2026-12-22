#!/usr/bin/env python3
"""Design ki image aur hamare editor ki tasveer aas-paas ek PNG me.

  ./gradlew :timeline:jvmTest                          # pehle tasveeren banao -> timeline/build/shots/
  python3 scripts/design_compare.py D19=p3-text0 D11=p3-record0
  python3 scripts/design_compare.py D19=p3-text0 --left # sirf baayan panel, bada

D-number -> file ka naam docs/desktop-ui-phases.md ki aakhri table se aata hai.
Nateeja: timeline/build/shots/compare.png   (Pillow chahiye)
"""
import re, sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / "timeline/build/shots"
DOC = (ROOT / "docs/desktop-ui-phases.md").read_text()
IMAGES = Path(re.search(r"^IMAGE_FOLDER: `([^`]+)`", DOC, re.M).group(1))
WINDOW = (0.042, 0.075, 0.958, 0.925)   # design image me app ki khidki (baaki khali kinara)

def design(number):
    name = re.search(rf"^\| {number} \|.*`([^`\n]+)`", DOC, re.M)
    if not name: sys.exit(f"{number} doc ki table me nahi hai")
    im = Image.open(IMAGES / name.group(1)).convert("RGB")
    return im.crop([int(v * im.size[i % 2]) for i, v in enumerate(WINDOW)])

pairs = [a.split("=") for a in sys.argv[1:] if "=" in a]
if not pairs: sys.exit(__doc__)
rows = []
for number, shot in pairs:
    both = [design(number), Image.open(SHOTS / f"{shot}.png").convert("RGB")]
    if "--left" in sys.argv: both = [im.crop((0, int(im.height * .09), int(im.width * .31), int(im.height * .64))) for im in both]
    rows.append([im.resize((900, round(im.height * 900 / im.width))) for im in both])
out = Image.new("RGB", (1820, sum(max(a.height, b.height) + 20 for a, b in rows)), (90, 90, 90))
y = 0
for a, b in rows:
    out.paste(a, (0, y)); out.paste(b, (920, y)); y += max(a.height, b.height) + 20
out.save(SHOTS / "compare.png"); print(SHOTS / "compare.png")
