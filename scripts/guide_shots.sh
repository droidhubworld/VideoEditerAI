#!/bin/bash
# App guide (website, sirf maalik) ki screens aur samagri dobara banao.
#   bash scripts/guide_shots.sh            saari screens (6 minute) + samagri
#   bash scripts/guide_shots.sh GuideText  sirf ek hissa (GuideShots = Adjust, GuideLayers, GuideText, GuideEffects, GuideMotion, GuideKeys, GuideSound, GuideTimeline, GuideMore)
#   bash scripts/guide_shots.sh samagri    sirf likhai aur pehle se bani screens
# Likhai: scripts/guide_content.py. Nateeja: cloud/src/main/resources/guide/ (server ke jar me, khule web me nahi).
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; SHOTS="$ROOT/timeline/build/shots/guide"; OUT="$ROOT/cloud/src/main/resources/guide"
# User ki tasveerein ho to wahi lagti hain (pehle: bash scripts/guide_media.sh), warna hamari banayi hui
[ -d "$ROOT/tutorials/guide-media" ] && export GUIDE_MEDIA="${GUIDE_MEDIA:-$ROOT/tutorials/guide-media}"
[ "$1" = samagri ] || GUIDE=1 VIDEOMAKER_COPY="${VIDEOMAKER_COPY:-$HOME/.cache/videomaker-check}" bash "$ROOT/scripts/check.sh" ${1:-GuideShots GuideLayers GuideText GuideEffects GuideMotion GuideKeys GuideSound GuideTimeline GuideMore}
mkdir -p "$OUT/shots"
"${VIDEOMAKER_TOOLS:-/Volumes/MyExternalDrive/VideoEditor/Tools}/venv/bin/python" - "$SHOTS" "$OUT/shots" <<'P'
import glob, os, sys
from PIL import Image
for f in glob.glob(sys.argv[1] + "/*.png"): Image.open(f).convert("RGB").save(os.path.join(sys.argv[2], os.path.basename(f)[:-4] + ".webp"), quality=84, method=6)
P
python3 "$ROOT/scripts/guide_content.py" "$OUT/guide.json" "$SHOTS"/marks-*.json
python3 "$ROOT/scripts/editor_tests.py"
du -sh "$OUT"
