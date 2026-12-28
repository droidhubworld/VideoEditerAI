#!/bin/bash
# Sirf Android app banao (alag copy me) aur emulator par daalo. Asli phone par nahi: uske liye pehle user se poochho.
#   bash scripts/android_app.sh [emulator-5554]
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; COPY="$HOME/.cache/videomaker-check-b"; DEV="${1:-emulator-5554}"
case "$DEV" in emulator-*) ;; *) echo "sirf emulator"; exit 1;; esac
rsync -a --delete --exclude build/ --exclude .gradle/ --exclude .git/ --exclude cloud-data/ --exclude debug-logs/ --exclude '.env' --exclude node_modules/ --exclude check.log "$ROOT/" "$COPY/"
cd "$COPY" && ./gradlew :app:androidApp:assembleDebug "${@:2}" --console=plain > check.log 2>&1 || { grep -E "^e:|FAILED|What went" check.log | head -20; exit 1; }
~/Library/Android/sdk/platform-tools/adb -s "$DEV" install -r app/androidApp/build/outputs/apk/debug/androidApp-debug.apk | tail -1
~/Library/Android/sdk/platform-tools/adb -s "$DEV" shell am start -n com.jugnuclip.app/.MainActivity > /dev/null
