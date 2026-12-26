#!/bin/bash
# Project ki ALAG copy me banata aur jaanchta hai, isliye app chalta ho tab bhi surakshit hai.
#   bash scripts/check.sh                                  sab: timeline, shared, server, desktop, Android
#   bash scripts/check.sh CardLibraryTest LibraryLookTest  sirf ye test (timeline module), jaldi
# Tasveeren: timeline/build/shots/ aur app/shared/build/shots/   Poora log: <copy>/check.log
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
COPY="${VIDEOMAKER_COPY:-$HOME/.cache/videomaker-check}"
mkdir -p "$COPY"
rsync -a --delete --exclude build/ --exclude .gradle/ --exclude .git/ --exclude cloud-data/ --exclude debug-logs/ --exclude '.env' --exclude node_modules/ --exclude check.log "$ROOT/" "$COPY/"
find "$COPY" -path '*test-results*' -name '*.xml' -delete
cd "$COPY" || exit 1
if [ $# -gt 0 ]; then
  T=(); for t in "$@"; do T+=(--tests "*$t"); done
  ./gradlew :timeline:jvmTest "${T[@]}" --rerun --console=plain -i > check.log 2>&1
else
  # --parallel nahi: sab ek saath chalne par screen wale test (samay par tike) bojh me fail hote the
  ./gradlew :timeline:jvmTest :app:shared:jvmTest :core:jvmTest :server:test :cloud:test :app:desktopApp:test :app:androidApp:assembleDebug :app:androidApp:testDebugUnitTest :app:reelbox:assembleDebug :app:reelbox:testDebugUnitTest --continue --console=plain -i > check.log 2>&1
fi
CODE=$?
grep -E "^ *RESULT FAIL|^e:|^BUILD|What went wrong|FAILED$|AssertionError" check.log | sed "s#file://$COPY/##" | head -40
find . -path '*test-results*' -name '*.xml' -print0 | xargs -0 grep -h '<testsuite ' | sed -E 's/.*tests="([0-9]+)" skipped="([0-9]+)" failures="([0-9]+)" errors="([0-9]+)".*/\1 \2 \3 \4/' | awk '{t+=$1;s+=$2;f+=$3;e+=$4} END{print "tests",t+0,"skipped",s+0,"failed",f+0,"errors",e+0}'
# Android ka verifier: phone juda ho to (install nahi hota). Computer ke tests VerifyError nahi pakadte.
APK=app/androidApp/build/outputs/apk/debug/androidApp-debug.apk
if [ $# -eq 0 ] && [ -f "$APK" ]; then bash "$ROOT/scripts/verify_apk.sh" "$APK" || CODE=1; fi
for m in timeline app/shared; do [ -d "$m/build/shots" ] && mkdir -p "$ROOT/$m/build/shots" && rsync -a "$m/build/shots/" "$ROOT/$m/build/shots/"; done
exit $CODE
