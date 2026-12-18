# Building from Source

## Requirements

| Tool | Version |
|---|---|
| Git | any recent |
| JDK | 17 or 21 (Temurin recommended) |
| Android SDK | platform 36 and matching build-tools |
| Android Studio | optional |

The Gradle wrapper (8.14.3) downloads the right Gradle version automatically. The build uses AGP 8.13, Kotlin DSL build scripts and a version catalog (`gradle/libs.versions.toml`).

If you don't use Android Studio, point Gradle to your SDK with `ANDROID_HOME` or a `local.properties` file containing `sdk.dir=/path/to/Android/Sdk` (never commit it).

## Build

```bash
git clone https://github.com/theomgdev/The_Key.git
cd The_Key

./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug         # install on a connected device/emulator
./gradlew testDebugUnitTest    # JVM unit tests
./gradlew lintDebug            # Android lint
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
```

On Windows use `gradlew.bat`.

| Variant | Application id | Signing |
|---|---|---|
| debug | `com.cahitkarahan.thekey.debug` | debug key |
| release | `com.cahitkarahan.thekey` | release key from the environment, or the debug key if none is configured |

## Versioning

`VERSION` holds `MAJOR.MINOR` (e.g. `2.0`). The environment variable `THEKEY_BUILD_NUMBER` becomes the patch: `versionName = 2.0.<n>`, `versionCode = 100 + n`. Locally it defaults to a development value.

## Signing a release build yourself

```bash
keytool -genkeypair -v -keystore my-release.jks -alias thekey \
  -keyalg RSA -keysize 4096 -validity 10000

export THEKEY_KEYSTORE_FILE=$PWD/my-release.jks
export THEKEY_KEYSTORE_PASSWORD=...   # never commit these
export THEKEY_KEY_ALIAS=thekey
export THEKEY_KEY_PASSWORD=...
./gradlew assembleRelease
```

An APK signed with your own key cannot update the official release (and vice versa). Uninstall first if you switch.

## Screenshots and demo data (debug only)

```bash
adb shell am start -W -n com.cahitkarahan.thekey.debug/com.cahitkarahan.thekey.MainActivity \
  --ez tk_demo true --es tk_screen goals --es tk_theme light --es tk_lang tr
adb shell screencap -p /sdcard/tk.png && adb pull /sdcard/tk.png
```

`tk_screen`: today, goals, tasks, matrix, compass, review, ai, settings, onboarding, add.

## Testing on old Android versions

Create an emulator with a **default x86** system image for API 16 or 19 (Android Studio → Device Manager), or use `sdkmanager "system-images;android-19;default;x86"` and `avdmanager`. CI runs the same smoke test on API 16 → 36 ([emulator.yml](https://github.com/theomgdev/The_Key/blob/master/.github/workflows/emulator.yml)).

## Checking the APK size

```bash
./gradlew assembleRelease
ls -l app/build/outputs/apk/release/*.apk
```

The release APK must stay under **300 KB** (307,200 bytes); CI fails above that.
