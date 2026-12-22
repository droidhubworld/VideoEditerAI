#!/bin/bash
# Tools ke wo hisse cloud ke data folder me rakho jo sab platforms ke liye ek jaise hain.
# Use:  cloud/publish-tools.sh /path/to/Tools [cloud-data-dir]
# Keemti scripts (makereel, text2reel, bestclips, autocut, clipmatch) compile karke cloud/compile-tools.sh rakhta hai.
# venv, models, node, bin, cache, node_modules kabhi nahi jaate (wo user ke Mac par setup_tools.py lagata hai).
set -euo pipefail
SRC="${1:?Tools folder ka path do}"
DEST="${2:-cloud-data}/tools"
mkdir -p "$DEST/textanim"
[ -f "$(dirname "$0")/models.json" ] && cp "$(dirname "$0")/models.json" "${2:-cloud-data}/models.json"
for f in captions.py picker.py doctor.py setup_tools.py deadair.py THIRD_PARTY_NOTICES.txt bg_keywords.json; do
  if [ -f "$SRC/$f" ]; then cp "$SRC/$f" "$DEST/$f"; else echo "chhoota: $f"; fi
done
for f in rendercaptions.js card.html cards.html styles.html render.js render2.js rich.js rendercard.js package.json package-lock.json; do
  if [ -f "$SRC/textanim/$f" ]; then cp "$SRC/textanim/$f" "$DEST/textanim/$f"; else echo "chhoota: textanim/$f"; fi
done
mkdir -p "$DEST/stickers"; cp "$SRC"/stickers/*.png "$DEST/stickers/" 2>/dev/null || echo "chhoota: stickers"
echo "Published to $DEST"; find "$DEST" -type f | wc -l | xargs echo "files:"

# ---- Models (bade): Whisper "small" aur (agar chaho) CLIP. `-L` = symlink ki jagah asli file.
# Use: PUBLISH_MODELS=1 cloud/publish-tools.sh /path/to/Tools
if [ "${PUBLISH_MODELS:-}" = "1" ]; then
  M="${2:-cloud-data}/models"; mkdir -p "$M/whisper"
  [ -f "$SRC/models/whisper/small.pt" ] && cp "$SRC/models/whisper/small.pt" "$M/whisper/small.pt" || echo "chhoota: whisper small.pt"
  for d in "$SRC"/models/clip/models--*; do
    [ -d "$d" ] || continue; n="$(basename "$d")"; mkdir -p "$M/clip/$n"
    cp -RL "$d/snapshots" "$M/clip/$n/snapshots"; [ -d "$d/refs" ] && cp -R "$d/refs" "$M/clip/$n/refs"
  done
  echo "Models published to $M"
fi
