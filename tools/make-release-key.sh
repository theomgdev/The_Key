#!/usr/bin/env bash
# Creates The Key's release signing key on YOUR computer and uploads it to the
# repository's Actions secrets with the GitHub CLI, so CI can sign and publish releases.
#
# Needs: keytool (comes with any JDK or Android Studio), base64, and `gh` signed in
# with admin rights on the repository. Works in Git Bash on Windows, macOS and Linux.
#
#   bash tools/make-release-key.sh                 # uses theomgdev/The_Key
#   bash tools/make-release-key.sh you/your-fork   # or another repository
#
# The keystore never enters the repository. Back up the folder it prints: if the key
# is lost, people who installed a release cannot update without reinstalling.
set -euo pipefail

REPO="${1:-theomgdev/The_Key}"
DIR="${THEKEY_KEY_DIR:-$HOME/.thekey-signing}"
JKS="$DIR/thekey-release.jks"
ALIAS="thekey"

command -v keytool >/dev/null || { echo "keytool not found. Install a JDK or use the one inside Android Studio (jbr/bin)."; exit 1; }
command -v gh >/dev/null || { echo "GitHub CLI (gh) not found: https://cli.github.com"; exit 1; }

mkdir -p "$DIR"
chmod 700 "$DIR" 2>/dev/null || true

if [ -f "$JKS" ]; then
  echo "A keystore already exists at $JKS; reusing it."
  [ -f "$DIR/password.txt" ] || { echo "…but $DIR/password.txt is missing. Restore it or move the keystore away."; exit 1; }
  PASS="$(cat "$DIR/password.txt")"
else
  PASS="$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 32)"
  keytool -genkeypair -keystore "$JKS" -storetype PKCS12 -alias "$ALIAS" \
    -keyalg RSA -keysize 4096 -validity 36500 \
    -storepass "$PASS" -keypass "$PASS" -dname "CN=The Key, O=The Key" >/dev/null
  printf '%s' "$PASS" > "$DIR/password.txt"
  chmod 600 "$JKS" "$DIR/password.txt" 2>/dev/null || true
  echo "Created $JKS"
fi

b64() { if base64 --help 2>&1 | grep -q -- '-w'; then base64 -w0 "$1"; else base64 -i "$1"; fi; }

b64 "$JKS" | gh secret set THEKEY_KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$PASS" | gh secret set THEKEY_KEYSTORE_PASSWORD --repo "$REPO"
printf '%s' "$ALIAS" | gh secret set THEKEY_KEY_ALIAS --repo "$REPO"
printf '%s' "$PASS" | gh secret set THEKEY_KEY_PASSWORD --repo "$REPO"

echo
echo "Secrets set on $REPO. Certificate fingerprint:"
keytool -list -v -keystore "$JKS" -storepass "$PASS" -alias "$ALIAS" | grep -E "SHA-?256" | head -n 1
echo
echo "Back up this folder somewhere safe and offline: $DIR"
echo "Then start a release: gh workflow run release.yml --repo $REPO"
