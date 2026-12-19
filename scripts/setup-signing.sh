#!/usr/bin/env bash
set -euo pipefail
umask 077
repo=Matchout/scprivacy
backup="${HOME}/.scprivacy/signing.secret"

case "${1:-}" in
  --manual) ;;
  "")
    existing=$(gh secret list --repo "$repo" --json name --jq '.[].name')
    if grep -Fxq SC_SIGNING <<< "$existing"; then
      echo "SC_SIGNING 已配置，保留现有签名。"
      exit 0
    fi
    ;;
  *) echo "用法：bash scripts/setup-signing.sh [--manual]" >&2; exit 2 ;;
esac
if [[ ! -s "$backup" ]]; then
  mkdir -p "$(dirname "$backup")"
  tmp=$(mktemp -d)
  trap 'rm -rf "$tmp"' EXIT
  STORE_PASS=$(openssl rand -hex 32)
  export STORE_PASS
  : "${STORE_PASS:?}"
  keytool -genkeypair -alias scprivacy -keystore "$tmp/key.p12" -storetype PKCS12 \
    -storepass:env STORE_PASS -keyalg RSA -keysize 3072 -validity 10000 -dname CN=SCPrivacy
  # An exclusive create prevents concurrent invocations from overwriting the backup.
  (set -C; { printf '%s:' "$STORE_PASS"; openssl base64 -A -in "$tmp/key.p12"; } > "$backup")
  unset STORE_PASS
fi
echo "签名备份在 $backup，请离线保管，不要分享或提交。"
if [[ "${1:-}" == --manual ]]; then
  echo "打开备份文件，复制完整的一行到 SC_SIGNING。若已配置，请勿覆盖。"
  echo "https://github.com/Matchout/scprivacy/settings/secrets/actions/new"
  exit 0
fi
gh secret set SC_SIGNING --repo "$repo" < "$backup"
echo "配置完成。后续 main 构建会自动签名。"
