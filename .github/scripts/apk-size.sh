#!/usr/bin/env bash
# Report APK sizes in the GitHub job summary and enforce the release size budget.
#
# Usage: apk-size.sh <budget-bytes> <release-apk> [debug-apk]
# Env:   GITHUB_STEP_SUMMARY (optional), GH_TOKEN + GITHUB_REPOSITORY (optional, to compare
#        with the latest published release).
set -euo pipefail

budget="${1:?budget in bytes}"
release_apk="${2:?path to release apk}"
debug_apk="${3:-}"
summary="${GITHUB_STEP_SUMMARY:-/dev/stdout}"

size_of() { stat -c %s "$1"; }
kb() { awk -v b="$1" 'BEGIN { printf "%.1f", b / 1024 }'; }

[ -f "$release_apk" ] || { echo "::error::Release APK not found: $release_apk"; exit 1; }

rel_bytes=$(size_of "$release_apk")
pct=$(awk -v a="$rel_bytes" -v b="$budget" 'BEGIN { printf "%.0f", a * 100 / b }')

# Size of the APK attached to the latest published release, if any (best effort).
latest_line="n/a"
if command -v gh >/dev/null 2>&1 && [ -n "${GH_TOKEN:-}" ] && [ -n "${GITHUB_REPOSITORY:-}" ]; then
  latest_bytes=$(gh release view --repo "$GITHUB_REPOSITORY" --json assets \
      --jq '[.assets[] | select(.name | endswith(".apk"))][0].size // empty' 2>/dev/null || true)
  latest_tag=$(gh release view --repo "$GITHUB_REPOSITORY" --json tagName --jq .tagName 2>/dev/null || true)
  if [ -n "${latest_bytes:-}" ]; then
    delta=$(( rel_bytes - latest_bytes ))
    sign=""; [ "$delta" -gt 0 ] && sign="+"
    latest_line="$(kb "$latest_bytes") KB (${latest_tag}) → ${sign}${delta} bytes"
  fi
fi

status="✅ within budget"
over=0
if [ "$rel_bytes" -gt "$budget" ]; then
  status="❌ over budget"
  over=1
fi

{
  echo "## 📦 APK size"
  echo
  echo "| APK | Bytes | KB |"
  echo "|---|---:|---:|"
  echo "| Release \`$(basename "$release_apk")\` | ${rel_bytes} | $(kb "$rel_bytes") |"
  if [ -n "$debug_apk" ] && [ -f "$debug_apk" ]; then
    dbg=$(size_of "$debug_apk")
    echo "| Debug \`$(basename "$debug_apk")\` | ${dbg} | $(kb "$dbg") |"
  fi
  echo
  echo "| Budget | Used | Status | vs. latest release |"
  echo "|---:|---:|---|---|"
  echo "| ${budget} bytes ($(kb "$budget") KB) | ${pct}% | ${status} | ${latest_line} |"
  echo
  echo "<details><summary>Largest entries in the release APK</summary>"
  echo
  echo "| Entry | Compressed bytes | Uncompressed bytes |"
  echo "|---|---:|---:|"
  unzip -v "$release_apk" | awk 'NR>3 && $1 ~ /^[0-9]+$/ && NF>=8 { print $3 "\t" $1 "\t" $8 }' \
    | sort -rn | head -15 | awk -F'\t' '{ printf "| `%s` | %s | %s |\n", $3, $1, $2 }'
  echo
  echo "</details>"
} > "${TMPDIR:-/tmp}/apk-size.md"
cat "${TMPDIR:-/tmp}/apk-size.md" >> "$summary"
# The same table in the log: artifacts and job summaries are not always reachable.
[ "$summary" = /dev/stdout ] || cat "${TMPDIR:-/tmp}/apk-size.md"

echo "Release APK: ${rel_bytes} bytes ($(kb "$rel_bytes") KB), budget ${budget} bytes, ${pct}% used."
if [ "$over" -eq 1 ]; then
  echo "::error title=APK size budget exceeded::Release APK is ${rel_bytes} bytes, budget is ${budget} bytes."
  exit 1
fi
