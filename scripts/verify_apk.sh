#!/bin/bash
# Phone ke ART verifier se APK jaancho (install / band kuchh nahi hota). Computer ke tests ye galti nahi pakad sakte:
# bahut bade function par D8 galat code bana sakta hai aur app phone par VerifyError se girta hai.
# usage: scripts/verify_apk.sh app.apk   (ek phone adb se juda ho)
APK="$1"
A="$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")"
[ -f "$APK" ] || { echo "verify_apk: APK nahi mili: $APK"; exit 2; }
# ek se zyada device jude hon to asli phone chuno (warna adb kisi ko nahi chunta aur jaanch chupchaap chhoot jaati thi)
if [ -z "$ANDROID_SERIAL" ]; then P="$("$A" devices | awk '$2=="device" && $1 !~ /^emulator-/ {print $1; exit}')"; [ -n "$P" ] && export ANDROID_SERIAL="$P"; fi
"$A" get-state >/dev/null 2>&1 || { echo "verify_apk: phone juda nahi, jaanch chhodi"; exit 0; }
D=/data/local/tmp/jcverify
"$A" shell "mkdir -p $D; rm -f $D/a.*" && "$A" push "$APK" $D/a.apk >/dev/null || exit 2
ABI="$("$A" shell getprop ro.product.cpu.abi | tr -d '\r')"
case "$ABI" in arm64*) ISA=arm64 ;; armeabi*) ISA=arm ;; *) ISA="$ABI" ;; esac
# is jaanch ke apne log (dex2oat ka pid) hi dekho
OUT="$("$A" shell "/apex/com.android.art/bin/dex2oat --dex-file=$D/a.apk --oat-file=$D/a.odex --instruction-set=$ISA --compiler-filter=verify >/dev/null 2>&1 & P=\$!; wait \$P; R=\$?; echo exit=\$R; logcat -d --pid=\$P" | tr -d '\r')"
"$A" shell "rm -rf $D"
grep -q '^exit=0' <<<"$OUT" || { echo "verify_apk: dex2oat nahi chala"; head -3 <<<"$OUT"; exit 2; }
BAD="$(grep -E 'Verification error|Verifier rejected|hard failure' <<<"$OUT" | cut -c1-220)"
[ -z "$BAD" ] && { echo "verify_apk: theek"; exit 0; }
echo "verify_apk: FAIL — is APK ka code phone par nahi chalega:"; echo "$BAD"; exit 1
