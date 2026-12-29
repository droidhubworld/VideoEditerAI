#!/bin/bash
# Poori jaanch teen alag copy me ek saath (check.sh ki tarah, project ko chhuta nahi). ~5 minute.
#   bash scripts/check_all.sh     A: timeline ke phone wale test   B: baaki module + Android app   C: timeline ke baaki test
# Android app: ~/.cache/videomaker-check-b/app/androidApp/build/outputs/apk/debug/androidApp-debug.apk
#   bash scripts/check_all.sh calm   memory ya disk (15 GB se kam) tang ho to: ~9 minute
# check.sh ke saath mat chalao: A wali copy dono ki ek hai.
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; BASE="$HOME/.cache/videomaker-check"
lane() {   # naam, copy, gradle ke shabd...
  local name=$1 copy=$2 t0=$SECONDS; shift 2
  mkdir -p "$copy"
  rsync -a --delete --exclude build/ --exclude .gradle/ --exclude .git/ --exclude cloud-data/ --exclude debug-logs/ --exclude '.env' --exclude node_modules/ --exclude check.log "$ROOT/" "$copy/"
  find "$copy" -path '*test-results*' -name '*.xml' -delete
  (cd "$copy" && ./gradlew "$@" --continue --console=plain -i > check.log 2>&1); local code=$?
  local sum; sum=$(find "$copy" -path '*test-results*' -name '*.xml' -print0 | xargs -0 grep -h '<testsuite ' | sed -E 's/.*tests="([0-9]+)" skipped="([0-9]+)" failures="([0-9]+)" errors="([0-9]+)".*/\1 \2 \3 \4/' | awk '{t+=$1;s+=$2;f+=$3;e+=$4} END{print "tests",t+0,"skipped",s+0,"failed",f+0,"errors",e+0}')
  echo "$name exit $code $((SECONDS - t0))s  $sum"
  grep -hE "\] FAILED|^ *RESULT FAIL|^e:|What went wrong" "$copy/check.log" | sort -u | cut -c1-220 | head -30
  return $code
}
OFF=$(mktemp -d)/off.gradle   # C: phone wale test chhodo (A me chalte hain)
echo 'allprojects { tasks.withType(Test).configureEach { if (path == ":timeline:jvmTest") filter { excludeTestsMatching "*.phone.*" } } }' > "$OFF"
lane B "$BASE-b" :app:shared:jvmTest :core:jvmTest :server:test :cloud:test :app:desktopApp:test :app:androidApp:assembleDebug :app:androidApp:testDebugUnitTest & b=$!
[ "$1" = calm ] && wait $b   # computer ki memory / disk kam ho: pehle app, phir baaki do
lane A "$BASE" :timeline:jvmTest --tests '*.phone.*' --rerun & a=$!
lane C "$BASE-c" -I "$OFF" :timeline:jvmTest --rerun & c=$!
bad=0; for p in $a $b $c; do wait $p || bad=1; done
for d in "$BASE" "$BASE-c"; do [ -d "$d/timeline/build/shots" ] && rsync -a "$d/timeline/build/shots/" "$ROOT/timeline/build/shots/"; done
[ $bad = 0 ] && echo "SAB THEEK" || echo "GADBAD"; exit $bad
