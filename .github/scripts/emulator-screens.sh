#!/usr/bin/env bash
# Install the debug APK on the running emulator, open every screen in dark and light
# themes using the debug-only demo hooks, take screenshots and fail on any crash or ANR
# of our package.
#
# Usage: emulator-screens.sh <api-level> <debug-apk> <output-dir>
#
# Runs on the CI host (adb talks to the emulator). Uses `adb shell screencap` + `adb pull`
# instead of `adb exec-out`, because exec-out is not available on very old devices.
set -uo pipefail

api="${1:?api level}"
apk="${2:?debug apk}"
out="${3:?output dir}"

pkg="com.cahitkarahan.thekey.debug"
activity="com.cahitkarahan.thekey.MainActivity"
screens="today goals tasks matrix compass review ai settings onboarding add"
themes="dark light"
remote_png="/data/local/tmp/tk_screen.png"
settle_seconds="${SETTLE_SECONDS:-3}"

mkdir -p "$out"
failures=0
log() { echo "[api${api}] $*"; }

adb wait-for-device
# Wait until the package manager is really up (old images report boot before it is ready).
for _ in $(seq 1 60); do
  if grep -q package: <<<"$(adb shell pm path android 2>/dev/null)"; then break; fi
  sleep 2
done

# Wait for the full boot, not just adb. Launching while the launcher is still doing its
# first-run work is what makes it hang and show "Pixel Launcher isn't responding".
for _ in $(seq 1 120); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then break; fi
  sleep 2
done

# Never show "app isn't responding" or crash dialogs on screen. Slow software rendering
# makes system apps miss their deadlines; our own ANRs are still caught from logcat below.
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
adb shell settings put secure anr_show_background 0 >/dev/null 2>&1 || true
adb shell settings put global show_first_crash_dialog 0 >/dev/null 2>&1 || true
adb shell settings put secure show_first_crash_dialog_dev_option 0 >/dev/null 2>&1 || true

# Let the home screen finish starting, then stop it: it is not needed for screenshots
# and a stopped launcher cannot show a dialog. It restarts on its own when Home is pressed.
launchers="com.google.android.apps.nexuslauncher com.android.launcher3 com.android.launcher com.google.android.launcher"
adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1 || true
sleep "${LAUNCHER_SETTLE_SECONDS:-20}"

clear_dialogs() {
  local l
  for l in $launchers; do adb shell am force-stop "$l" >/dev/null 2>&1 || true; done
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
}

# True while a system "isn't responding" / "has stopped" window has focus.
dialog_on_screen() {
  adb shell dumpsys window windows 2>/dev/null | tr -d '\r' \
    | grep -E "mCurrentFocus|mFocusedWindow" \
    | grep -qiE "Application Not Responding|Application Error|not responding|has stopped"
}

clear_dialogs

# Clean status bar on API 23+ (SystemUI demo mode). Harmless if unsupported.
if [ "$api" -ge 23 ]; then
  adb shell settings put global sysui_demo_allowed 1 >/dev/null 2>&1 || true
  adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null 2>&1 || true
  adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0900 >/dev/null 2>&1 || true
  adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null 2>&1 || true
  adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null 2>&1 || true
fi

log "Installing $apk"
# Old images can drop the package manager for a moment after boot; retry a few times.
for attempt in 1 2 3 4 5 6; do
  install_out=$(adb install -r "$apk" 2>&1)
  echo "$install_out"
  if grep -q "Success" <<<"$install_out"; then break; fi
  log "Install attempt ${attempt} failed, retrying"
  sleep 15
done
if ! grep -q "Success" <<<"$install_out"; then
  log "::error::Install failed on API ${api}"
  exit 1
fi

adb logcat -c || true

shoot() {
  # $1 screen, $2 theme, $3 lang
  local screen="$1" theme="$2" lang="$3"
  local name="${screen}-${theme}-${lang}"
  adb shell am force-stop "$pkg" >/dev/null 2>&1 || true
  local start_out
  start_out=$(adb shell am start -W -n "$pkg/$activity" \
      --ez tk_demo true --es tk_screen "$screen" --es tk_theme "$theme" --es tk_lang "$lang" 2>&1 | tr -d '\r')
  if grep -qiE "^Error|Exception|does not exist" <<<"$start_out"; then
    log "::error::Could not start ${name}: ${start_out}"
    failures=$((failures + 1))
    return
  fi
  sleep "$settle_seconds"
  clear_dialogs
  local tries=0
  while dialog_on_screen && [ "$tries" -lt 5 ]; do
    log "System dialog on screen before ${name}, closing it"
    adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
    clear_dialogs
    sleep 1
    tries=$((tries + 1))
  done
  if adb shell screencap -p "$remote_png" >/dev/null 2>&1 && adb pull "$remote_png" "$out/${name}.png" >/dev/null 2>&1; then
    log "📸 ${name}.png"
  else
    log "::warning::Screenshot failed for ${name}"
  fi
  adb shell rm -f "$remote_png" >/dev/null 2>&1 || true
}

for theme in $themes; do
  for screen in $screens; do
    shoot "$screen" "$theme" en
  done
  shoot today "$theme" tr
done

adb shell am force-stop "$pkg" >/dev/null 2>&1 || true
adb logcat -d -v threadtime > "$out/logcat.txt" 2>/dev/null || true

# Crash detection: any FATAL EXCEPTION whose following stack mentions our package,
# or an ANR reported for our package.
crash_report=$(awk -v pkg="com.cahitkarahan.thekey" '
  /FATAL EXCEPTION/ { inblock = 1; buf = $0 "\n"; lines = 0; ours = 0; next }
  inblock {
    buf = buf $0 "\n"; lines++
    if (index($0, pkg) > 0) ours = 1
    if (lines >= 40 || $0 !~ /AndroidRuntime/) {
      if (ours) printf "%s----\n", buf
      inblock = 0
    }
  }
  END { if (inblock && ours) printf "%s----\n", buf }
' "$out/logcat.txt")
anr_report=$(grep -E "ANR in com\.cahitkarahan\.thekey" "$out/logcat.txt" || true)

{
  echo "### API ${api}"
  echo
  echo "Screenshots: $(find "$out" -name '*.png' | wc -l)"
} >> "${GITHUB_STEP_SUMMARY:-/dev/null}"

if [ -n "$crash_report" ] || [ -n "$anr_report" ]; then
  log "::error title=App crashed on API ${api}::See logcat below and the uploaded artifact."
  echo "$crash_report"
  echo "$anr_report"
  {
    echo
    echo "❌ **Crash or ANR detected**"
    echo
    echo '```'
    echo "$crash_report" | head -80
    echo "$anr_report"
    echo '```'
  } >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
  exit 1
fi

if [ "$failures" -gt 0 ]; then
  log "::error::${failures} screen(s) failed to start on API ${api}"
  exit 1
fi

echo "✅ No crashes" >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
log "All screens opened without crashes."
