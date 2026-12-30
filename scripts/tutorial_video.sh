#!/bin/bash
# Kachche video / photo se app ka tutorial video. Sab isi Mac par, kuchh bahar nahi jata. Screen recording ki zaroorat nahi.
#   bash scripts/tutorial_video.sh ~/Desktop/shaam.mp4 brightness        ek option, teeno bhasha
#   bash scripts/tutorial_video.sh ~/Desktop/shaam.mp4 shadows,smart hi  kai option, sirf Hindi (hi | hl | en)
#   bash scripts/tutorial_video.sh page                                  website par daale hue saare kachche video / photo
#   bash scripts/tutorial_video.sh list                                  options ke naam
# Nateeja: tutorials/<option>-<bhasha>.mp4, aur isi Mac ke guide page par apne aap.
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; GUIDE="$ROOT/cloud/src/main/resources/guide/guide.json"; MEDIA="${CLOUD_DATA:-$ROOT/cloud-data}/guide-media"; OUT="$ROOT/tutorials"
names() { python3 - "$GUIDE" "$1" <<'P'
import json, sys
g = json.load(open(sys.argv[1], encoding="utf-8"))
if sys.argv[2] == "list": print(", ".join(i["id"] for s in g["sections"] if s["id"] == "adjust" for i in s["items"]))
else: [print(w["id"], ",".join(w["covers"])) for w in g["wanted"]]
P
}
make() { # kachchi file, options, bhashayein
  [ -f "$1" ] || { echo "File nahi mili: $1"; exit 1; }
  for o in ${2//,/ }; do case ", $(names list)," in *", $o,"*) ;; *) echo "Is option ka tutorial abhi nahi banta: $o (abhi sirf Adjust ke)"; exit 1;; esac; done
  FRAMES="$(mktemp -d)"; case "$(echo "${1##*.}" | tr A-Z a-z)" in jpg|jpeg|png|webp|heic) MORE=(-frames:v 1);; *) MORE=(-t 2 -r 30);; esac
  ffmpeg -v error -y -i "$1" "${MORE[@]}" -vf "scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920" -q:v 3 "$FRAMES/%04d.jpg"
  export TUTORIAL="$2" TUT_RAW="$FRAMES" TUT_GUIDE="$FRAMES/guide.tsv" TUT_OUT="$OUT"
  for TUT_LANG in $3; do export TUT_LANG; for o in ${2//,/ }; do rm -f "$OUT/$o-$TUT_LANG.mp4"; done
    python3 -c 'import json,sys; [print(i["id"], i["name"], i["about"][sys.argv[2]], *[x["text"][sys.argv[2]] for x in i["steps"]], sep="\t") for s in json.load(open(sys.argv[1], encoding="utf-8"))["sections"] for i in s["items"]]' "$GUIDE" "$TUT_LANG" > "$FRAMES/guide.tsv"
    bash "$ROOT/scripts/check.sh" GuideVideo > "$FRAMES/log.txt" 2>&1 || { tail -5 "$FRAMES/log.txt"; echo "Nahi bana: $2 ($TUT_LANG)"; rm -rf "$FRAMES"; exit 1; }
    mkdir -p "$MEDIA"; for o in ${2//,/ }; do cp "$OUT/$o-$TUT_LANG.mp4" "$MEDIA/$o-$TUT_LANG.mp4"; echo "bana: tutorials/$o-$TUT_LANG.mp4"; done; done
  rm -rf "$FRAMES"
}
LANGS="${3:-hi hl en}"
case "$1" in
  list) names list;;
  page) names page | while read -r id covers; do f="$(ls "$MEDIA/$id".* 2>/dev/null | head -1)"; if [ -n "$f" ]; then echo "== $id"; make "$f" "$covers" "${2:-hi hl en}" < /dev/null; else echo "abhi nahi: $id"; fi; done;;
  "") sed -n '2,7p' "$0";;
  *) [ -n "$2" ] || { sed -n '2,7p' "$0"; exit 1; }; make "$1" "$2" "$LANGS";;
esac
