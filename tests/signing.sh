#!/usr/bin/env bash
# Exercise real key generation and APK signing without contacting GitHub.
set -euo pipefail
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export HOME="$tmp" PATH="$tmp:$PATH" RUNNER_TEMP="$tmp"
cat > "$tmp/gh" <<'MOCK'
#!/usr/bin/env bash
case "$1 $2" in
  "secret list") if [[ -s "$HOME/secret" ]]; then echo SC_SIGNING; fi ;;
  "secret set") [[ ! -e "$HOME/secret" ]] && cat > "$HOME/secret" ;;
  *) exit 1 ;;
esac
MOCK
chmod +x "$tmp/gh"
bash scripts/setup-signing.sh --manual > "$tmp/manual.log"
test ! -e "$tmp/secret"
cp "$HOME/.scprivacy/signing.secret" "$tmp/manual"
bash scripts/setup-signing.sh --manual
cmp "$tmp/manual" "$HOME/.scprivacy/signing.secret"
bash scripts/setup-signing.sh
cmp "$tmp/manual" "$tmp/secret"
cp "$tmp/secret" "$tmp/original"
bash scripts/setup-signing.sh
rm "$tmp/secret"
bash scripts/setup-signing.sh
cmp "$tmp/original" "$tmp/secret"
apk=app/build/outputs/apk/release/app-release-unsigned.apk
if SC_SIGNING=invalid bash scripts/sign.sh "$apk" "$tmp/invalid.apk"; then exit 1; fi
for n in original secret; do
  SC_SIGNING=$(cat "$tmp/$n") bash scripts/sign.sh "$apk" "$tmp/$n.apk" > "$tmp/$n.log"
  grep 'Signer #1 certificate SHA-256 digest:' "$tmp/$n.log" > "$tmp/$n.cert"
done
cmp "$tmp/original.cert" "$tmp/secret.cert"
echo "Signatures verified with identical certificate after restore."
