#!/bin/bash
# Keemti Python scripts ko native code (Nuitka .so) me compile karke platform ke folder me rakho.
# Use:  NUITKA_PY=/path/to/python3.11-with-nuitka  cloud/compile-tools.sh /path/to/Tools [cloud-data-dir]
# Output: <cloud-data>/tools-<arch>/   (arch = arm64 ya x86_64; Intel ke liye Intel Mac par chalao)
# NUITKA_PY wahi Python 3.11 ho jo user ke Mac par venv banata hai (.so Python version se bandhi hoti hai).
set -euo pipefail
SRC="${1:?Tools folder ka path do}"
DATA="${2:-cloud-data}"
PY="${NUITKA_PY:?NUITKA_PY set karo (Python 3.11 jisme nuitka installed ho)}"
case "$("$PY" -c 'import platform;print(platform.machine())')" in arm64|aarch64) ARCH=arm64;; *) ARCH=x86_64;; esac
"$PY" -c 'import sys;assert sys.version_info[:2]==(3,11), "Python 3.11 chahiye"'
OUT="$DATA/tools-$ARCH"; WORK="$(mktemp -d)"; trap 'rm -rf "$WORK"' EXIT
rm -rf "$OUT"; mkdir -p "$OUT" "$WORK/src" "$WORK/out"
cp "$SRC/clipmatch.py" "$WORK/src/clipmatch.py"
for m in makereel text2reel bestclips autocut; do cp "$SRC/$m.py" "$WORK/src/_vm_$m.py"; done
export CC="${CC:-clang}"
(cd "$WORK/src" && ls *.py | xargs -P 5 -I{} "$PY" -m nuitka --module {} --nofollow-imports --remove-output \
   --output-dir="$WORK/out" >"$WORK/build.log" 2>&1) || { tail -20 "$WORK/build.log"; exit 1; }
cp "$WORK"/out/*.so "$OUT/"
for m in makereel text2reel bestclips autocut; do
  printf 'import os, sys\nsys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))\nfrom _vm_%s import *  # noqa\nfrom _vm_%s import main\nif __name__ == "__main__":  # import par main() na chale\n    main()\n' "$m" "$m" > "$OUT/$m.py"
done
echo "Compiled -> $OUT"; ls "$OUT"
