#!/usr/bin/env bash
set -euo pipefail
umask 077
: "${SC_SIGNING:?Missing SC_SIGNING}"
tmp=$(mktemp -d "${RUNNER_TEMP:-/tmp}/scprivacy.XXXXXXXX")
trap 'rm -rf "$tmp"' EXIT
python scripts/signing_identity.py "$tmp"
unset SC_SIGNING
signer="$ANDROID_HOME/build-tools/35.0.0/apksigner"
"$signer" sign --key "$tmp/key.pk8" --cert "$tmp/cert.der" --out "$2" "$1"
"$signer" verify --verbose --print-certs "$2"
