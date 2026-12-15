#!/bin/bash
# Manifest par hastakshar ki Ed25519 jodi banao.
#   Nijee kunji  -> cloud/.env me CLOUD_SIGNING_KEY=...   (kabhi share/commit mat karo)
#   Saarvajanik  -> server/src/main/resources/trusted_pubkey.txt  (ऐप me jaati hai; ye sirf pehchaanne ke liye hai)
# Use: cloud/gen-signing-key.sh        (pehle se kunji ho to mana kar deta hai)
set -euo pipefail
cd "$(dirname "$0")"
ENVF=.env; PUB=../server/src/main/resources/trusted_pubkey.txt
[ -f "$ENVF" ] && grep -q '^CLOUD_SIGNING_KEY=' "$ENVF" && { echo "CLOUD_SIGNING_KEY pehle se hai. Badalna ho to use .env se hatao (sabhi purane ऐप band ho jayenge)."; exit 1; }
T="$(mktemp -d)"; trap 'rm -rf "$T"' EXIT
openssl genpkey -algorithm ed25519 -out "$T/k.pem" 2>/dev/null
PRIV="$(openssl pkcs8 -topk8 -nocrypt -in "$T/k.pem" -outform DER | base64 | tr -d '\n')"
mkdir -p "$(dirname "$PUB")"
openssl pkey -in "$T/k.pem" -pubout -outform DER | base64 | tr -d '\n' > "$PUB"; echo >> "$PUB"
umask 077; touch "$ENVF"; printf '\nCLOUD_SIGNING_KEY=%s\n' "$PRIV" >> "$ENVF"; chmod 600 "$ENVF"
echo "Banaya. Saarvajanik kunji: $PUB  (nijee kunji $ENVF me gayi, screen par nahi dikhayi)"
