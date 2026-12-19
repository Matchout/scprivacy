#!/usr/bin/env bash
set -euo pipefail
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export RUNNER_TEMP="$tmp"
unset SC_CERT_SHA256
# Public fixture only. Prevent silent changes to the full DER certificate across releases.
expected=12e21b77512c32df87daf3be0b41fed7b6b348a4c02b1650ade55739907794e9
SC_SIGNING='0123456789abcdef0123456789abcdef' python scripts/signing_identity.py "$tmp"
echo "$expected  $tmp/cert.der" | sha256sum --check
if SC_SIGNING=short python scripts/signing_identity.py "$tmp" 2>/dev/null; then exit 1; fi
export SC_SIGNING
SC_SIGNING=$(openssl rand -hex 16)
python scripts/signing_identity.py "$tmp"
export SC_CERT_SHA256
SC_CERT_SHA256=$(sha256sum "$tmp/cert.der" | cut -d' ' -f1)
if SC_SIGNING=$(openssl rand -hex 16) python scripts/signing_identity.py "$tmp" 2>/dev/null; then exit 1; fi
rm "$tmp/key.pk8" "$tmp/cert.der"
apk=app/build/outputs/apk/release/app-release-unsigned.apk
for n in first second; do
  bash scripts/sign.sh "$apk" "$tmp/$n.apk" > "$tmp/$n.log"
  grep -Fx "Signer #1 certificate SHA-256 digest: $SC_CERT_SHA256" "$tmp/$n.log"
done
test -z "$(find "$tmp" -name key.pk8 -print -quit)"
echo "Both APKs verified with identical signing certificates."
