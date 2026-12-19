#!/usr/bin/env bash
# Copy the store images into the fastlane layout, for a manual Play Console upload or
# for tools such as fastlane supply. Nothing here is committed to master: the images
# stay on the branches that already publish them, and fastlane/.gitignore ignores the
# copies.
#
#   screenshots branch  store/<locale>/phoneScreenshots/*.png  (CI, API 35, 1080x1920)
#   web branch          play-icon-512.png, feature-graphic[-tr].png  (rendered by _src/render-images.py)
#
# Usage: bash .github/scripts/fetch-store-assets.sh [remote]   (default remote: origin)
set -euo pipefail

remote="${1:-origin}"
root=$(git rev-parse --show-toplevel)
meta="$root/fastlane/metadata/android"

git -C "$root" fetch --quiet --depth 1 "$remote" screenshots web

copy_from() {
  # $1 ref, $2 path in ref, $3 destination file
  if git -C "$root" cat-file -e "$1:$2" 2>/dev/null; then
    mkdir -p "$(dirname "$3")"
    git -C "$root" show "$1:$2" > "$3"
    echo "  ${3#"$root"/}"
  else
    echo "  (missing on $1: $2)"
  fi
}

for locale_dir in "$meta"/*/; do
  locale=$(basename "$locale_dir")
  images="${locale_dir}images"
  echo "$locale"
  rm -rf "$images/phoneScreenshots"
  for f in $(git -C "$root" ls-tree --name-only "$remote/screenshots" "store/${locale}/phoneScreenshots/" 2>/dev/null); do
    copy_from "$remote/screenshots" "$f" "$images/phoneScreenshots/$(basename "$f")"
  done
  case "$locale" in tr*) graphic=feature-graphic-tr.png ;; *) graphic=feature-graphic.png ;; esac
  copy_from "$remote/web" play-icon-512.png "$images/icon.png"
  copy_from "$remote/web" "$graphic" "$images/featureGraphic.png"
done
