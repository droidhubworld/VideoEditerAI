#!/bin/bash
# User ke video / photo se guide ki screens ki tasveerein -> tutorials/guide-media (git me nahi). Asli files sirf padhi jati hain.
#   bash scripts/guide_media.sh [folder]     phir: bash scripts/guide_shots.sh
# Chunav: mandir, ped, patthar aur do badon ki portrait. Bachche, gaadi ka number aur anjaan chehre jaanbujhkar nahi.
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; IN="${1:-/Volumes/MyExternalDrive/VideoEditerDesktop/ImageVideo}"; OUT="$ROOT/tutorials/guide-media"; TOOLS="${VIDEOMAKER_TOOLS:-/Volumes/MyExternalDrive/VideoEditor/Tools}"; mkdir -p "$OUT/dog"
FULL="scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920"
at() { ffmpeg -v error -y -ss "$2" -i "$IN/$1.mp4" -frames:v 1 -vf "$FULL" -q:v 2 "$OUT/$3.jpg" < /dev/null; }
at VID20261124114050 15.5 temple; at VID20261124113314 24 dark; at VID20261124113920 5.6 trees; at VID20261124114342 8 stones
ffmpeg -v error -y -ss 19.4 -t 2 -i "$IN/VID20261124114050.mp4" -vf "scale=540:960,fps=20" -q:v 3 "$OUT/dog/%03d.jpg" < /dev/null
ffmpeg -v error -y -i "$IN/IMG-20260417-WA0001.jpg" -vf "$FULL" -q:v 2 "$OUT/portrait.jpg"
ffmpeg -v error -y -i "$IN/ChatGPT Image Sep 20, 2026, 09_12_03 PM.png" -vf "crop=814:1448:236:0,scale=1080:1920" -q:v 2 "$OUT/night.jpg"
# mandir ke upar lagne wali photo: usi mandir ki (user, 30 disambar)
ffmpeg -v error -y -i "$IN/IMG20261223120849.jpg" -vf "crop=1800:3200:0:800,scale=1080:1920" -q:v 2 "$OUT/visit.jpg"
# background app ke apne tool (MODNet) se hatta hai
PY="$TOOLS/venv/bin/python"; "$PY" -c "import onnxruntime" 2>/dev/null || PY=python3   # jisme onnxruntime ho
(cd "$TOOLS" && "$PY" - "$OUT" <<'P'
import os, shutil, sys, cutout
from PIL import Image
f = os.path.join(sys.argv[1], "night.jpg"); cutout.make(f, 0, 0); m = os.path.join(cutout.folder(f), "00000.png"); i = Image.open(m); a = i.getchannel("A") if "A" in i.getbands() else i.convert("L")
o = Image.new("RGBA", a.size, (255, 255, 255, 0)); o.putalpha(a); o.save(os.path.join(sys.argv[1], "night-mask.png")); shutil.rmtree(os.path.join(sys.argv[1], ".cutout8"))
P
)
ls "$OUT" "$OUT/dog" | wc -l
