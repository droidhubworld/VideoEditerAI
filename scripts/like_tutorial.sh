#!/bin/bash
# Editing ka tutorial (ya koi reel) + apni photo / video -> wahi roop apni cheezon par, hamare app ke options se. Sab isi Mac par.
#   bash scripts/like_tutorial.sh tutorial.mp4 meri.jpg aur.mp4             pehle insaan wali cheez do
#   bash scripts/like_tutorial.sh tutorial.mp4 meri.mp4@12.5                video ka hissa khud batao (12.5 second se)
#   WORDS="MERA GAON" bash scripts/like_tutorial.sh tutorial.mp4 meri.mp4   tutorial ke shabd ki jagah apna
#   bash scripts/like_tutorial.sh list kaam.tsv                             kai ek saath: har pankti me naam, tutorial, cheezein (Tab se alag)
# Nateeja: tutorials/like/<naam>/ me final.mp4, compare.mp4 (baayen tutorial, daayen hamara), report.json, project/ (editor me khul sakta hai)
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; OUT="${LIKE_OUT:-$ROOT/tutorials/like}"; TOOLS="${VIDEOMAKER_TOOLS:-/Volumes/MyExternalDrive/VideoEditor/Tools}"; WORK="$(mktemp -d)"; trap 'rm -rf "$WORK"' EXIT
CUTTER="$TOOLS/venv/bin/python"; for x in "$TOOLS/venv/bin/python" python3 /usr/local/bin/python3; do "$x" -c "import onnxruntime, numpy, PIL" 2>/dev/null && { CUTTER="$x"; break; }; done
[ -n "$2" ] || { sed -n '2,7p' "$0"; exit 1; }
CACHE="$HOME/.cache/videomaker-like"; READER="$CACHE/read"; mkdir -p "$CACHE"; [ "$READER" -nt "$ROOT/scripts/read_screens.swift" ] || swiftc -O "$ROOT/scripts/read_screens.swift" -o "$READER"
prepare() { # naam, tutorial, cheezein...
  local n="$1" d="$WORK/$1" ref="$2" m f from w h s c k=0 cut; shift 2; rm -rf "${OUT:?}/$n"; [ -f "$ref" ] || { echo "File nahi mili: $ref"; exit 1; }; mkdir -p "$d/f" "$d/media"; echo "$ref" > "$d/ref.txt"
  # ek baar padha tutorial yaad rahta hai (file ke naam nahi, uski cheezon se)
  local key="$CACHE/$( (wc -c < "$ref"; head -c 2000000 "$ref"; tail -c 2000000 "$ref") | shasum | cut -c1-16)"
  if [ ! -f "$key/words.tsv" ]; then mkdir -p "$key"
    ffmpeg -v error -y -t 180 -i "$ref" -vf "fps=12,scale=48:84:flags=area" -f rawvideo -pix_fmt rgb24 "$key/ref.rgb" < /dev/null
    ffmpeg -v error -y -t 180 -i "$ref" -vf "fps=1,scale=720:-2" -q:v 3 "$d/f/%04d.jpg" < /dev/null; "$READER" "$d"/f/*.jpg > "$key/words.part" && mv "$key/words.part" "$key/words.tsv"; fi
  cp "$key/ref.rgb" "$key/words.tsv" "$d/"
  for m in "$@"; do f="${m%@*}"; from=-1; [ "$f" = "$m" ] || from="${m##*@}"; [ -f "$f" ] || { f="$m"; from=-1; }; [ -f "$f" ] || { echo "File nahi mili: $m"; exit 1; }
    # asli file sirf padhi jati hai: kaam apni chhoti copy par (background ke mask copy ke paas bante hain)
    k=$((k+1)); mkdir -p "$OUT/$n/project/media"
    case "$(echo "${f##*.}" | tr A-Z a-z)" in
      jpg|jpeg|png|webp|heic) c="$OUT/$n/project/media/$k.jpg"; ffmpeg -v error -y -i "$f" -frames:v 1 -vf "scale='min(1440,iw)':-2" -q:v 2 "$c" < /dev/null;;
      *) c="$OUT/$n/project/media/$k.mp4"; cut=(); [ "$from" = -1 ] || { cut=(-ss "$from" -t 15); from=0; }
         ffmpeg -v error -y ${cut[@]+"${cut[@]}"} -i "$f" -vf "scale='min(1080,iw)':-2,fps=30" -c:v h264_videotoolbox -b:v 10M -pix_fmt yuv420p -c:a aac "$c" < /dev/null;; esac; f="$c"
    # ghumav lagakar dikhne wala naap
    IFS=x read -r w h < <(ffmpeg -v quiet -i "$f" -frames:v 1 -f image2pipe -c:v png - < /dev/null | python3 -c 'import sys; b=sys.stdin.buffer.read(24); print("%dx%d" % (int.from_bytes(b[16:20],"big"), int.from_bytes(b[20:24],"big")))')
    case "$(echo "${f##*.}" | tr A-Z a-z)" in jpg|jpeg|png|webp|heic) s=0;; *) s=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$f");; esac
    ffmpeg -v error -y -i "$f" -vf "fps=2,scale=48:84:flags=area" -f rawvideo -pix_fmt rgb24 "$d/media/$(basename "$f").rgb" < /dev/null
    printf '%s\t%s\t%s\t%s\t%s\t%s\n' "$f" "$w" "$h" "$s" "$from" "$d/media/$(basename "$f").rgb" >> "$d/media.tsv"; done
}
echo "1/3  Dekh aur padh raha hu ..."
if [ "$1" = list ]; then while IFS=$'\t' read -r -a a || [ -n "${a[0]}" ]; do [ -n "${a[2]}" ] && { echo "     ${a[0]}"; prepare "${a[@]}" & while [ "$(jobs -rp | wc -l)" -ge 3 ]; do sleep .3; done; }; done < "$2"; wait
else REF="$1"; shift; prepare "$(basename "${REF%.*}" | tr -c 'A-Za-z0-9\n' '-' | cut -c1-40)" "$REF" "$@"; fi
echo "2/3  Kadam pehchan kar timeline bana raha hu ..."
COPY="${VIDEOMAKER_COPY:-$HOME/.cache/videomaker-check-c}"; rsync -a --exclude build/ --exclude .gradle/ --exclude '.env*' --exclude local.properties --exclude tutorials/ --exclude cloud-data/ --exclude debug-logs/ --exclude node_modules/ --exclude .git/ "$ROOT/" "$COPY/"
(cd "$COPY" && LIKE_DIR="$WORK" LIKE_WORDS="$WORDS" ./gradlew :app:shared:jvmTest --tests '*LikeFileTest' --rerun --console=plain > "$WORK/log.txt" 2>&1) || { grep -E "^e:|Exception|Error" "$WORK/log.txt" | head -5; exit 1; }
echo "3/3  Video bana raha hu ..."
export_one() { local d="$1" n o a len; n="$(basename "$d")"; o="$OUT/$n"; mkdir -p "$o/project"; cp "$d/report.json" "$o/"
  [ -f "$d/project/reel.json" ] || { echo "     $n: roop nahi pehchana, report.json dekho"; return 0; }
  cp "$d/project/reel.json" "$o/project/"
  # background pehle hi kaato: Tools ke purane setup me iska purza (onnxruntime) nahi hota, doosre Python me ho sakta hai
  if grep -q '"chroma": *"cut' "$o/project/reel.json"; then (cd "$TOOLS" && "$CUTTER" - "$o/project/reel.json" <<'P'
import json, sys, cutout
r = json.load(open(sys.argv[1])); jobs = [(x.get("image") or x.get("video"), float(x.get("from") or x.get("start") or 0) if "video" in x else float(x.get("from") or 0), float(x["duration"]) * float(x.get("speed") or 1)) for x in r.get("overlays", []) + r["scenes"] if str(x.get("chroma") or "").startswith("cut")]
for path, start, seconds in jobs: cutout.make(path, start, seconds + .5)
P
  ) >> "$o/log.txt" 2>&1 || true; fi
  (cd "$TOOLS" && venv/bin/python makereel.py "$o/project/reel.json" --out "$o/work") >> "$o/log.txt" 2>&1 || { echo "     $n: export nahi hua, $o/log.txt dekho"; tail -3 "$o/log.txt"; return 0; }
  # background hatana chupchaap chhoot na jaye
  if grep -q '"chroma": *"cut' "$o/project/reel.json" && ! ls "$o"/project/media/.cutout8/*/*.png > /dev/null 2>&1; then echo "     $n: DHYAN, background nahi hata"; fi
  mv "$o/work/final.mp4" "$o/final.mp4"
  read -r a len < <(python3 -c 'import json,sys; r=json.load(open(sys.argv[1])); m=r["made"]; print(m[0] if m else 0, max(r["seconds"], 1))' "$o/report.json")
  ffmpeg -v error -y -ss "$a" -t "$len" -i "$(cat "$d/ref.txt")" -i "$o/final.mp4" -filter_complex "[0:v]fps=30,scale=540:960:force_original_aspect_ratio=decrease,pad=540:960:(ow-iw)/2:(oh-ih)/2[a];[1:v]fps=30,scale=540:960:force_original_aspect_ratio=decrease,pad=540:960:(ow-iw)/2:(oh-ih)/2[b];[a][b]hstack" -an -c:v libx264 -pix_fmt yuv420p "$o/compare.mp4" < /dev/null
  python3 - "$o/report.json" "$n" <<'P'
import json,sys
r=json.load(open(sys.argv[1])); print("     %s: %s, %.1f s, %d kadam, nahi mile: %s" % (sys.argv[2], r["kind"] or "kataav ke hisaab se", r["seconds"], len(r["steps"]), ", ".join(s["theirs"] for s in r["steps"] if s["have"]=="NO") or "koi nahi"))
P
}
for d in "$WORK"/*/; do export_one "$d" & while [ "$(jobs -rp | wc -l)" -ge 2 ]; do sleep .3; done; done; wait
echo "Yahan: $OUT"
