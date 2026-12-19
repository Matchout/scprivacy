#!/usr/bin/env bash
set -euo pipefail
umask 077
: "${SC_SIGNING:?请先运行 bash scripts/setup-signing.sh}"
[[ "$SC_SIGNING" =~ ^[0-9a-f]{64}:[A-Za-z0-9+/]+=*$ ]] || { echo "签名配置格式错误" >&2; exit 1; }
export STORE_PASS="${SC_SIGNING%%:*}"
ks=$(mktemp "${RUNNER_TEMP:-/tmp}/scprivacy.XXXXXX")
trap 'rm -f "$ks"' EXIT
printf '%s' "${SC_SIGNING#*:}" | base64 --decode > "$ks"
unset SC_SIGNING
signer="$ANDROID_HOME/build-tools/35.0.0/apksigner"
"$signer" sign --ks "$ks" --ks-type PKCS12 --ks-key-alias scprivacy \
  --ks-pass env:STORE_PASS --key-pass env:STORE_PASS --out "$2" "$1"
unset STORE_PASS
"$signer" verify --verbose --print-certs "$2"
