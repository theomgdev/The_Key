#!/usr/bin/env bash
# Install the debug APK on the running emulator, open every screen in dark and light
# themes using the debug-only demo hooks and take screenshots, then run a stress pass
# (configuration churn, process death, monkey). Fails on any crash or ANR of our package.
#
# Usage: emulator-screens.sh <api-level> <debug-apk> <output-dir>
#
# Env (all optional):
#   SETTLE_SECONDS   wait after each launch before the screenshot (default 3)
#   STRESS           0 skips the stress pass (default 1)
#   STRESS_EVENTS    monkey events (default 3000, 1500 below API 21)
#   STRESS_THROTTLE  ms between monkey events (default 75, 150 below API 21)
#   STORE_API        API level that also shoots the 9:16 store screenshots (default 35)
#
# Runs on the CI host (adb talks to the emulator). Uses `adb shell screencap` + `adb pull`
# instead of `adb exec-out`, because exec-out is not available on very old devices.
# Old devices also ignore the exit status of `adb shell` commands, so commands that only
# exist on newer releases are chosen by API level instead of by trying them.
#
# When the app itself fails (crash, ANR, process gone), the script writes
# <output-dir>/APP_FAILURE. The workflow retries a run that failed for any other
# reason (emulator or runner trouble) once, but never one with that marker.
set -uo pipefail

api="${1:?api level}"
apk="${2:?debug apk}"
out="${3:?output dir}"

pkg="com.cahitkarahan.thekey.debug"
activity="com.cahitkarahan.thekey.MainActivity"
screens="today goals tasks matrix compass review ai settings onboarding add trophies harvest"
themes="dark light"
remote_png="/data/local/tmp/tk_screen.png"
settle_seconds="${SETTLE_SECONDS:-3}"
store_api="${STORE_API:-35}"
# The Play Store wants 2 to 8 phone screenshots with at most a 2:1 aspect ratio.
store_screens="today goals tasks matrix compass review ai settings"

mkdir -p "$out"
rm -f "$out/APP_FAILURE"
failures=0
log() { echo "[api${api}] $*"; }
app_failure() {
  log "::error title=App failure on API ${api}::$*"
  echo "$*" >> "$out/APP_FAILURE"
}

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

# Write a system/global/secure setting. `settings` only exists from API 17.
put_setting() {
  local ns="$1" name="$2" value="$3"
  if [ "$api" -ge 17 ]; then
    adb shell settings put "$ns" "$name" "$value" >/dev/null 2>&1 || true
  else
    adb shell content insert --uri "content://settings/$ns" --bind "name:s:$name" --bind "value:s:$value" >/dev/null 2>&1 || true
  fi
}

# Never show "app isn't responding" or crash dialogs on screen. Slow software rendering
# makes system apps miss their deadlines; our own ANRs are still caught from logcat below.
put_setting global hide_error_dialogs 1
put_setting secure anr_show_background 0
put_setting global show_first_crash_dialog 0
put_setting secure show_first_crash_dialog_dev_option 0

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

focus_line() {
  adb shell dumpsys window windows 2>/dev/null | tr -d '\r' | grep -E "mCurrentFocus|mFocusedWindow" || true
}

# True while a system "isn't responding" / "has stopped" window has focus.
dialog_on_screen() {
  grep -qiE "Application Not Responding|Application Error|not responding|has stopped" <<<"$(focus_line)"
}

# PID of our main process, empty when it is not running. `ps` lists every process
# only with -A from API 26; before that, plain `ps` does.
app_pid() {
  local ps_cmd="ps"
  [ "$api" -ge 26 ] && ps_cmd="ps -A"
  adb shell "$ps_cmd" 2>/dev/null | tr -d '\r' | awk -v p="$pkg" '$NF == p { print $2; exit }'
}

clear_dialogs

# Clean status bar on API 23+ (SystemUI demo mode). Harmless if unsupported.
if [ "$api" -ge 23 ]; then
  put_setting global sysui_demo_allowed 1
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

# Stream the whole log to a file: the stress pass writes far more than the device's
# ring buffer keeps, and a crash early on would otherwise scroll away.
adb logcat -c || true
adb logcat -v threadtime > "$out/logcat-full.txt" 2>/dev/null &
logcat_pid=$!
trap 'kill "$logcat_pid" 2>/dev/null || true' EXIT

# Start the app with the debug demo hooks. $1 screen, $2 theme, $3 lang. Returns 1 if it
# could not be started.
launch() {
  local screen="$1" theme="$2" lang="$3" start_out
  adb shell am force-stop "$pkg" >/dev/null 2>&1 || true
  start_out=$(adb shell am start -W -n "$pkg/$activity" \
      --ez tk_demo true --es tk_screen "$screen" --es tk_theme "$theme" --es tk_lang "$lang" 2>&1 | tr -d '\r')
  if grep -qiE "^Error|Exception|does not exist" <<<"$start_out"; then
    log "::error::Could not start ${screen}-${theme}-${lang}: ${start_out}"
    return 1
  fi
  sleep "$settle_seconds"
  clear_dialogs
  local tries=0
  while dialog_on_screen && [ "$tries" -lt 5 ]; do
    log "System dialog on screen, closing it"
    adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
    clear_dialogs
    sleep 1
    tries=$((tries + 1))
  done
  return 0
}

capture() {
  # $1 destination png
  if adb shell screencap -p "$remote_png" >/dev/null 2>&1 && adb pull "$remote_png" "$1" >/dev/null 2>&1; then
    log "📸 ${1#"$out"/}"
  else
    log "::warning::Screenshot failed for ${1#"$out"/}"
  fi
  adb shell rm -f "$remote_png" >/dev/null 2>&1 || true
}

shoot() {
  # $1 screen, $2 theme, $3 lang, [$4 destination png]
  local dest="${4:-$out/$1-$2-$3.png}"
  if ! launch "$1" "$2" "$3"; then
    failures=$((failures + 1))
    return
  fi
  capture "$dest"
}

# Use a clean CI emulator, never clear a developer's local data. Run before demo seeding.
if [ "${GITHUB_ACTIONS:-}" = true ] && { [ "$api" = 28 ] || [ "$api" = 35 ]; }; then
  lang=en
  if [ "$api" = 35 ]; then
    lang=tr
    adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS
  fi
  if ! python3 .github/scripts/check-navigation.py "$lang" "$out"; then
    app_failure "Navigation failed ($lang); see the navigation screenshot and view hierarchy"
  fi
  adb shell pm clear "$pkg"
  clear_dialogs
fi

# ---- 1. Every screen, dark and light ----------------------------------------------
for theme in $themes; do
  for screen in $screens; do
    shoot "$screen" "$theme" en
  done
  shoot today "$theme" tr
done

# ---- 2. Store screenshots (one API level): 1080x1920, every main screen, EN and TR --
if [ "$api" = "$store_api" ]; then
  log "Store screenshots (1080x1920)"
  adb shell wm size 1080x1920 >/dev/null 2>&1 || true
  for lang in en tr; do
    mkdir -p "$out/store/$lang"
    n=0
    for screen in $store_screens; do
      n=$((n + 1))
      # Alternate the themes so the listing shows both.
      if [ $((n % 2)) -eq 1 ]; then theme=dark; else theme=light; fi
      shoot "$screen" "$theme" "$lang" "$out/store/$lang/$(printf '%02d' "$n")-${screen}-${theme}.png"
    done
  done
  adb shell wm size reset >/dev/null 2>&1 || true
fi

# ---- 3. Stress pass ----------------------------------------------------------------
# Expect the app to be in front and alive after a step. $1 describes the step.
expect_alive() {
  sleep 2
  if [ -z "$(app_pid)" ]; then
    app_failure "The app is not running after: $1"
    return 1
  fi
  if dialog_on_screen; then
    log "::warning::A system dialog is on screen after: $1 ($(focus_line | head -n 1))"
    clear_dialogs
  fi
  log "✓ alive after: $1"
}

set_rotation() {
  put_setting system accelerometer_rotation 0
  put_setting system user_rotation "$1"
  sleep 2
}

monkey_injected() {
  awk '/Events injected:/ { n += $NF } END { print n + 0 }' "$out/monkey.txt" 2>/dev/null || echo 0
}

kill_monkey() {
  local ps_cmd="ps" p
  [ "$api" -ge 26 ] && ps_cmd="ps -A"
  for p in $(adb shell "$ps_cmd" 2>/dev/null | tr -d '\r' | awk '$NF == "com.android.commands.monkey" { print $2 }'); do
    adb shell kill "$p" >/dev/null 2>&1 || true
  done
}

stress() {
  log "Stress pass"
  local s

  # Rotation, font scale and dark/light while the app is open, on screens with a lot of layout.
  for s in today goals settings add; do
    launch "$s" dark en || { failures=$((failures + 1)); continue; }
    expect_alive "open ${s}" || continue
    set_rotation 1 && expect_alive "${s}: landscape"
    set_rotation 3 && expect_alive "${s}: reverse landscape"
    set_rotation 0 && expect_alive "${s}: portrait"
    put_setting system font_scale 2.0 && expect_alive "${s}: font scale 2.0"
    set_rotation 1 && expect_alive "${s}: landscape at font scale 2.0"
    set_rotation 0
    put_setting system font_scale 1.0 && expect_alive "${s}: font scale 1.0"
    if [ "$api" -ge 29 ]; then
      adb shell cmd uimode night yes >/dev/null 2>&1; expect_alive "${s}: system dark mode"
      adb shell cmd uimode night no >/dev/null 2>&1; expect_alive "${s}: system light mode"
    fi
  done
  # Screenshot of the largest text size, for a human look at clipping.
  put_setting system font_scale 2.0
  launch today light en && capture "$out/stress-today-fontscale2.png"
  put_setting system font_scale 1.0

  # Process death: put the app in the background, let the system kill it, come back.
  # Android recreates the activity from its saved state; it must not crash.
  for s in add goals; do
    launch "$s" light en || { failures=$((failures + 1)); continue; }
    expect_alive "open ${s} before process death" || continue
    adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1 || true
    sleep 3
    local pid
    pid=$(app_pid)
    adb shell am kill "$pkg" >/dev/null 2>&1 || true
    sleep 2
    if [ -n "$(app_pid)" ] && [ -n "$pid" ]; then
      # `am kill` only kills background processes it considers safe to kill; the debug
      # build is debuggable, so its own user can kill it the way low memory would.
      adb shell run-as "$pkg" kill -9 "$pid" >/dev/null 2>&1 || true
      sleep 2
    fi
    if [ -n "$(app_pid)" ]; then
      log "::warning::Could not kill the background app on API ${api}; process-death check skipped for ${s}"
      continue
    fi
    log "Killed the background app (${s}); relaunching"
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/$activity" >/dev/null 2>&1 || true
    sleep "$settle_seconds"
    clear_dialogs
    expect_alive "process death on ${s}" || continue
    if ! grep -q "$pkg" <<<"$(focus_line)"; then
      log "::warning::After process death the app is running but not focused: $(focus_line | head -n 1)"
    fi
    capture "$out/stress-restored-${s}.png"
  done

  # Monkey: random taps, swipes and keys inside our package, fixed seeds, in chunks so a
  # stuck run can be stopped and system dialogs closed in between. Crashes and ANRs are
  # collected from logcat afterwards; --ignore-* keeps a slow system app from ending it.
  local events throttle chunk=500 done_events=0 seed rc limit
  if [ "$api" -lt 21 ]; then
    events="${STRESS_EVENTS:-1500}"; throttle="${STRESS_THROTTLE:-150}"
  else
    events="${STRESS_EVENTS:-3000}"; throttle="${STRESS_THROTTLE:-75}"
  fi
  launch today dark en || failures=$((failures + 1))
  : > "$out/monkey.txt"
  while [ "$done_events" -lt "$events" ]; do
    seed=$((4200 + done_events))
    limit=$((chunk * throttle / 1000 + 120))
    log "Monkey: events ${done_events}-$((done_events + chunk)) of ${events}, seed ${seed}"
    timeout "$limit" adb shell monkey -p "$pkg" -s "$seed" --throttle "$throttle" \
        --pct-syskeys 0 --pct-trackball 0 \
        --ignore-crashes --ignore-timeouts --ignore-security-exceptions \
        -v "$chunk" >> "$out/monkey.txt" 2>&1
    rc=$?
    if [ "$rc" -eq 124 ]; then
      log "::warning::Monkey chunk did not finish in ${limit}s; stopping it"
      kill_monkey
    fi
    done_events=$((done_events + chunk))
    clear_dialogs
  done
  set_rotation 0
  put_setting system accelerometer_rotation 1
  local monkey_bad
  monkey_bad=$(grep -E "// (CRASH|NOT RESPONDING): com\.cahitkarahan\.thekey" "$out/monkey.txt" | sort -u || true)
  if [ -n "$monkey_bad" ]; then
    app_failure "Monkey reported: ${monkey_bad//$'\n'/; }"
  fi
  log "Monkey done: $(monkey_injected) events injected"
}

if [ "${STRESS:-1}" != "0" ]; then
  stress
fi

adb shell am force-stop "$pkg" >/dev/null 2>&1 || true
sleep 1
kill "$logcat_pid" 2>/dev/null || true
wait "$logcat_pid" 2>/dev/null || true
# The ring buffer dump is what gets published next to the screenshots; the full stream
# stays in the workflow artifact only.
adb logcat -d -v threadtime > "$out/logcat.txt" 2>/dev/null || true

# Crash detection: any FATAL EXCEPTION whose following stack mentions our package,
# or an ANR reported for our package. Both logs are scanned (the stream can miss the
# start if adb reconnects; the dump can miss old lines); repeated blocks are shown once.
scan_crashes() {
  awk -v pkg="com.cahitkarahan.thekey" '
    function flush() { if (inblock && ours && !(buf in seen)) { seen[buf] = 1; printf "%s----\n", buf } inblock = 0 }
    /FATAL EXCEPTION/ { flush(); inblock = 1; buf = $0 "\n"; lines = 0; ours = 0; next }
    inblock {
      if (lines >= 40 || $0 !~ /AndroidRuntime/) { flush(); next }
      buf = buf $0 "\n"; lines++
      if (index($0, pkg) > 0) ours = 1
    }
    END { flush() }
  ' "$@"
}
crash_report=$(scan_crashes "$out/logcat-full.txt" "$out/logcat.txt")
anr_report=$(grep -hE "ANR in com\.cahitkarahan\.thekey" "$out/logcat-full.txt" "$out/logcat.txt" | sed -E 's/^.*(ANR in )/\1/' | sort -u || true)
gzip -f "$out/logcat-full.txt" 2>/dev/null || true

{
  echo "### API ${api}"
  echo
  echo "Screenshots: $(find "$out" -name '*.png' | wc -l)"
  if [ "${STRESS:-1}" != "0" ]; then
    echo
    echo "Stress: rotation, font scale 2.0, dark/light (API 29+), process death, monkey ($(monkey_injected) events injected)"
  fi
} >> "${GITHUB_STEP_SUMMARY:-/dev/null}"

if [ -n "$crash_report" ] || [ -n "$anr_report" ]; then
  app_failure "Crash or ANR of ${pkg} in logcat"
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
fi

if [ -f "$out/APP_FAILURE" ]; then
  {
    echo
    echo "❌ **App failure:**"
    sed 's/^/- /' "$out/APP_FAILURE"
  } >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
  exit 1
fi

if [ "$failures" -gt 0 ]; then
  log "::error::${failures} screen(s) failed to start on API ${api}"
  exit 1
fi

echo "✅ No crashes" >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
log "All screens opened and the stress pass finished without crashes."
