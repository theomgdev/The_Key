#!/usr/bin/env bash
# Build the Google Play "What's new" files for one release from the fastlane metadata.
#
# Usage: play-whatsnew.sh <version-code> <output-dir> [metadata-dir]
#
# For every locale folder in fastlane/metadata/android/<locale>/ it takes
# changelogs/<version-code>.txt, or changelogs/default.txt when there is none, and
# writes <output-dir>/whatsnew-<locale> (the layout r0adkll/upload-google-play reads).
# Google Play allows at most 500 characters per language; longer text is cut at a line
# break with an ellipsis. Prints the number of files written.
set -euo pipefail

code="${1:?version code}"
out="${2:?output dir}"
meta="${3:-fastlane/metadata/android}"

mkdir -p "$out"
count=0
for dir in "$meta"/*/; do
  [ -d "$dir" ] || continue
  locale=$(basename "$dir")
  src="${dir}changelogs/${code}.txt"
  [ -f "$src" ] || src="${dir}changelogs/default.txt"
  [ -f "$src" ] || continue
  python3 -I - "$src" "$out/whatsnew-${locale}" <<'PY'
import sys
text = open(sys.argv[1], encoding="utf-8").read().strip()
limit = 500
if len(text) > limit:
    cut = text[: limit - 1]
    nl = cut.rfind("\n")
    text = (cut[:nl] if nl > limit // 2 else cut).rstrip() + "…"
open(sys.argv[2], "w", encoding="utf-8").write(text)
PY
  count=$((count + 1))
done
echo "$count"
