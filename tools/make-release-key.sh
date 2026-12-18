#!/usr/bin/env bash
# Creates The Key's release signing key on YOUR computer and uploads it to the
# repository's Actions secrets with the GitHub CLI, so CI can sign and publish releases.
#
# Needs: a JDK (for keytool; the one inside Android Studio works too) and `gh` signed in
# with admin rights on the repository. Works in Git Bash on Windows, macOS and Linux.
#
#   bash tools/make-release-key.sh                 # uses theomgdev/The_Key
#   bash tools/make-release-key.sh you/your-fork   # or another repository
#
# Safe to run again: an existing key in the key folder is always reused, never replaced.
# The keystore never enters the repository. Back up the folder it prints: if the key
# is lost, people who installed a release cannot update without reinstalling.
set -Eeuo pipefail

fail() { printf '\nERROR: %s\n' "$*" >&2; exit 1; }
trap 'rc=$?; printf "\nERROR: \"%s\" failed (exit %s, line %s). Nothing was overwritten.\n" "$BASH_COMMAND" "$rc" "$LINENO" >&2' ERR

REPO="${1:-theomgdev/The_Key}"
DIR="${THEKEY_KEY_DIR:-$HOME/.thekey-signing}"
JKS="$DIR/thekey-release.jks"
PASS_FILE="$DIR/password.txt"
ALIAS="thekey"

# --- keytool: PATH, then JAVA_HOME, then the usual JDK and Android Studio folders ---------
find_keytool() {
  local c
  if c="$(command -v keytool 2>/dev/null)" && [ -n "$c" ]; then printf '%s' "$c"; return 0; fi
  local candidates=()
  if [ -n "${JAVA_HOME:-}" ]; then candidates+=("$JAVA_HOME/bin/keytool" "$JAVA_HOME/bin/keytool.exe"); fi
  if [ -x /usr/libexec/java_home ] && c="$(/usr/libexec/java_home 2>/dev/null)"; then candidates+=("$c/bin/keytool"); fi
  local pattern
  for pattern in \
    "/c/Program Files/Java/"*"/bin/keytool.exe" \
    "/c/Program Files/Eclipse Adoptium/"*"/bin/keytool.exe" \
    "/c/Program Files/Microsoft/"*"/bin/keytool.exe" \
    "/c/Program Files/Zulu/"*"/bin/keytool.exe" \
    "/c/Program Files/Amazon Corretto/"*"/bin/keytool.exe" \
    "/c/Program Files/Android/Android Studio/jbr/bin/keytool.exe" \
    "/c/Program Files/Android/Android Studio/jre/bin/keytool.exe" \
    "$HOME/AppData/Local/Programs/Android Studio/jbr/bin/keytool.exe" \
    "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" \
    "/Library/Java/JavaVirtualMachines/"*"/Contents/Home/bin/keytool" \
    "/usr/lib/jvm/"*"/bin/keytool" \
    "/opt/android-studio/jbr/bin/keytool"; do
    candidates+=("$pattern")
  done
  # JAVA_HOME wins; among the folders found, take the newest version.
  local first="" sorted
  if [ -n "${JAVA_HOME:-}" ]; then
    for c in "$JAVA_HOME/bin/keytool" "$JAVA_HOME/bin/keytool.exe"; do
      if [ -f "$c" ]; then printf '%s' "$c"; return 0; fi
    done
  fi
  sorted="$(printf '%s\n' "${candidates[@]}" | sort -rV)"
  while IFS= read -r c; do
    if [ -n "$c" ] && [ -f "$c" ]; then first="$c"; break; fi
  done <<<"$sorted"
  [ -n "$first" ] || return 1
  printf '%s' "$first"
}

KEYTOOL="$(find_keytool)" || fail "keytool was not found.
  Install a JDK (17 or newer), or point JAVA_HOME at one, for example:
    export JAVA_HOME=\"/c/Program Files/Java/jdk-17\"
  then run this script again."
echo "Using keytool: $KEYTOOL"

command -v gh >/dev/null 2>&1 || fail "GitHub CLI (gh) was not found. Install it from https://cli.github.com"
gh auth status >/dev/null 2>&1 || fail "gh is not signed in. Run: gh auth login"

# --- 32-character password without a pipe that can die from SIGPIPE --------------------
make_password() {
  local raw p=""
  # head reads a fixed number of bytes from the file itself, so nothing upstream is cut off.
  while [ "${#p}" -lt 32 ]; do
    raw="$(head -c 96 /dev/urandom | base64)"
    raw="${raw//[^A-Za-z0-9]/}"
    p="$p$raw"
  done
  printf '%s' "${p:0:32}"
}

mkdir -p "$DIR"
chmod 700 "$DIR" 2>/dev/null || true

if [ -f "$JKS" ]; then
  echo "A keystore already exists at $JKS. Reusing it (it is never replaced)."
  [ -s "$PASS_FILE" ] || fail "$PASS_FILE is missing or empty. Restore it from your backup, or move the keystore away to create a new key."
  PASS="$(cat "$PASS_FILE")"
  "$KEYTOOL" -list -keystore "$JKS" -storepass "$PASS" -alias "$ALIAS" >/dev/null 2>&1 \
    || fail "The password in $PASS_FILE does not open $JKS (or alias '$ALIAS' is missing)."
else
  PASS="$(make_password)"
  [ "${#PASS}" -eq 32 ] || fail "Could not generate a password."
  # Build in temporary files first, so a failure never leaves a half-made key behind.
  tmp_jks="$DIR/.thekey-release.jks.tmp"
  tmp_pass="$DIR/.password.txt.tmp"
  rm -f "$tmp_jks" "$tmp_pass"
  printf '%s' "$PASS" > "$tmp_pass"
  if ! "$KEYTOOL" -genkeypair -keystore "$tmp_jks" -storetype PKCS12 -alias "$ALIAS" \
      -keyalg RSA -keysize 4096 -validity 36500 \
      -storepass "$PASS" -keypass "$PASS" -dname "CN=The Key, O=The Key" -noprompt; then
    rm -f "$tmp_jks" "$tmp_pass"
    fail "keytool could not create the key (see its message above)."
  fi
  [ -s "$tmp_jks" ] || { rm -f "$tmp_jks" "$tmp_pass"; fail "keytool did not write a keystore."; }
  mv "$tmp_pass" "$PASS_FILE"
  mv "$tmp_jks" "$JKS"
  chmod 600 "$JKS" "$PASS_FILE" 2>/dev/null || true
  echo "Created $JKS"
fi

# base64 without line breaks on GNU (Linux, Git Bash) and BSD (macOS).
b64() { if base64 -w0 "$1" 2>/dev/null; then return 0; fi; base64 -i "$1" | tr -d '\r\n'; }
KEY_B64="$(b64 "$JKS")"
[ -n "$KEY_B64" ] || fail "Could not base64-encode $JKS."

set_secret() {
  printf '%s' "$2" | gh secret set "$1" --repo "$REPO" >/dev/null \
    || fail "Could not set secret $1 on $REPO. You need admin rights on the repository."
  echo "  set $1"
}
echo "Setting secrets on $REPO:"
set_secret THEKEY_KEYSTORE_BASE64 "$KEY_B64"
set_secret THEKEY_KEYSTORE_PASSWORD "$PASS"
set_secret THEKEY_KEY_ALIAS "$ALIAS"
set_secret THEKEY_KEY_PASSWORD "$PASS"

listing="$("$KEYTOOL" -list -v -keystore "$JKS" -storepass "$PASS" -alias "$ALIAS" 2>/dev/null || true)"
fingerprint="$(grep -E "SHA-?256" <<<"$listing" || true)"
echo
echo "Done. Certificate fingerprint:"
echo "${fingerprint%%$'\n'*}"
echo
echo "Back up this folder somewhere safe and offline: $DIR"
echo "Releases now publish automatically on every app change to master."
echo "To publish one right now: gh workflow run release.yml --repo $REPO"
