# Contributing to The Key

Thank you for wanting to help! The Key is a small project with strong opinions about size, privacy and kindness. This guide explains them so your time is well spent.

- 💬 Not sure where to start? Ask in [Discussions](https://github.com/theomgdev/The_Key/discussions).
- 🐞 Found a bug? Use the [bug report form](https://github.com/theomgdev/The_Key/issues/new?template=bug_report.yml).
- 🌍 Want to translate? Jump to [Translations](#translations).
- 🔒 Security problem? Report it privately, see [SECURITY.md](SECURITY.md).

By taking part you agree to follow the [Code of Conduct](CODE_OF_CONDUCT.md).

## Table of contents

1. [Project principles](#project-principles)
2. [Development setup](#development-setup)
3. [Android 4.0 (minSdk 14) rules](#android-40-minsdk-14-rules)
4. [Code style](#code-style)
5. [Tests](#tests)
6. [Commits and pull requests](#commits-and-pull-requests)
7. [How releases work](#how-releases-work)
8. [Translations](#translations)
9. [Adding an AI provider](#adding-an-ai-provider)
10. [Documentation and the wiki](#documentation-and-the-wiki)

## Project principles

These are the rules every change is judged against. If your idea conflicts with one, open an [Idea discussion](https://github.com/theomgdev/The_Key/discussions/categories/ideas) first.

| Principle | What it means in practice |
|---|---|
| **Human first** | Features must make sense psychologically. Read [docs/research/PSYCHOLOGY.md](docs/research/PSYCHOLOGY.md). Nothing that shames, nags or manipulates. Anything that could feel punishing (like fading tasks) is opt-in. |
| **Never overwhelming** | Progressive disclosure. A newcomer sees a calm Today screen; depth (SMART fields, WOOP, matrices, AI) is one tap away, never in the way. |
| **Tiny** | The release APK must stay under the **300 KB budget**. CI fails above it. Every PR shows its size impact. |
| **Zero runtime dependencies** | No AndroidX, no support library, no third-party jars or AARs in the APK. Test-only dependencies (JUnit, `org.json` for JVM tests) are fine. |
| **Runs everywhere** | minSdk 14 (Android 4.0) to targetSdk 36. See the rules below. |
| **Private** | No analytics, no trackers, no network except the AI provider the user configures. |
| **Offline-first** | Every feature except AI must work in airplane mode. |

## Development setup

**You need:**

| Tool | Version |
|---|---|
| JDK | 17 or 21 (Temurin recommended) |
| Android SDK | Platform 36, build-tools matching AGP 8.13 |
| Android Studio | Optional. Any recent stable version works; the project is plain Gradle. |

```bash
git clone https://github.com/theomgdev/The_Key.git
cd The_Key
./gradlew assembleDebug          # build a debug APK
./gradlew installDebug           # install on a connected device or emulator
./gradlew testDebugUnitTest      # JVM unit tests
./gradlew lintDebug              # Android lint (NewApi errors matter!)
./gradlew assembleRelease        # release build; debug-signed if no key is configured
```

The debug build installs side by side with the release build (`com.cahitkarahan.thekey.debug`).

**Demo data and screenshots (debug builds only):** the debug app accepts extras that open a screen with demo data, so you can check layouts quickly:

```bash
adb shell am start -W -n com.cahitkarahan.thekey.debug/com.cahitkarahan.thekey.MainActivity \
  --ez tk_demo true --es tk_screen today --es tk_theme dark --es tk_lang en
# tk_screen: today | goals | tasks | matrix | compass | review | ai | settings | onboarding | add
# tk_theme:  dark | light        tk_lang: en | tr
```

CI uses the same hooks to capture screenshots on API 16 → 36.

**Test on an old API at least once** before opening a PR that touches UI or platform APIs. An API 16 or 19 emulator image (`default`, `x86`) is enough.

## Android 4.0 (minSdk 14) rules

D8 desugars Java 8 *language* features (lambdas, method references, try-with-resources), so you can use those. It does **not** add missing *library* APIs, and we do not enable core library desugaring (it would add size). So:

| Avoid | Use instead | Available from |
|---|---|---|
| `java.time.*` | `java.util.Calendar`, `long` millis, our own date helpers | API 26 |
| `java.util.Objects` | small helpers in our code (`a == null ? b == null : a.equals(b)`) | API 19 |
| `String.join`, `String.repeat`, `String.isBlank` | `StringBuilder` loops / helpers | API 26 / 33+ |
| Streams, `Optional`, `java.util.function.*` | plain loops, null checks, our own small interfaces | API 24 |
| `Map.getOrDefault`, `forEach`, `removeIf`, `List.of` | explicit code | API 24+ |
| `StandardCharsets.UTF_8` | `"UTF-8"` string / a constant | API 19 |
| `View.generateViewId()` | our own id counter | API 17 |
| AndroidX / support library | platform APIs only | – |

Any platform call above API 14 must be guarded:

```java
if (Build.VERSION.SDK_INT >= 21) {
    getWindow().setStatusBarColor(color);
}
```

Also keep in mind:

- **Lint is your friend.** `NewApi` findings are treated as bugs.
- **TLS on old devices:** Android 4.1–4.4 support TLS 1.2 but do not enable it by default, and very old devices miss some newer root certificates. Network code (AI only) must enable TLS 1.2 explicitly on API < 20 and show a clear message when a provider cannot be reached securely. Never weaken certificate checks.
- **Notifications and alarms:** channels exist from API 26, the runtime notification permission from API 33, exact-alarm rules from API 31. Guard each.
- **Small screens and low RAM:** test on a 320 dp wide screen. Do not keep large bitmaps; draw with `Canvas` and vectors in code.

## Code style

- Java, 4-space indentation, no tabs, UTF-8, LF line endings, max ~120 columns.
- Names: `UpperCamelCase` classes, `lowerCamelCase` methods and fields, `UPPER_SNAKE` constants. No Hungarian `m` prefixes.
- No wildcard imports. No reflection. No `System.out` in app code (use a tiny debug-only logger).
- Keep classes small and focused; prefer plain objects and static helpers over frameworks.
- **All user-visible text is a string resource.** Never hard-code UI strings in Java. Strings live in the Python modules in `tools/` (`strings_core.py`, `strings_goals.py`, …) as `(English, Turkish)` pairs; run `python3 tools/genstrings.py` to regenerate the XML in `res/values*/` (and `assets/t/*.txt` for modules marked `ASSET`). Never edit the generated XML by hand.
- Colours, spacing and radii come from the theme tokens, never literal values in a screen.
- UI is built in code. Keep view-building code readable: one method per section, comments for non-obvious layout math.
- Accessibility: every tappable element ≥ 48 dp, has a content description where it has no visible text, and works with TalkBack. Respect the system font size.
- Comments explain *why*, not *what*.

## Tests

- **Unit tests** (`app/src/test`) run on the JVM: parsers (quick add EN/TR), scoring, streak logic, date math, store round-trips, migrations, AI response parsing. New logic needs tests.
- **Emulator smoke tests** run in CI on API 16, 19, 21, 24, 28, 30, 33, 35 and 36: every screen is opened in dark and light themes, screenshots are taken, and the job fails on any crash of our package.
- **First-run navigation** runs before demo data on disposable CI emulators in English (API 28) and Turkish (API 35). It checks visible controls, swipes, required fields, font changes, saving and reopening the first task, goal shortcuts and all six weekly review steps. For failures, inspect the `navigation/` directory in that API's screenshot artifact. The CI script clears the debug package after this test.
- Run `./gradlew testDebugUnitTest lintDebug` before pushing.

## Commits and pull requests

**Branches.** Fork the repo (or create a branch if you are a collaborator) from `master`. Name it `type/short-topic`, e.g. `feat/quick-add-recurrence` or `fix/widget-crash-api19`.

**Commits** follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/):

```
<type>(<optional scope>): <summary in imperative mood>

feat(today): pin the Key task with a long press
fix(widget): avoid crash on API 19 when list is empty
docs(wiki): add Groq setup steps
i18n(tr): translate weekly review screen
```

| Type | Use for |
|---|---|
| `feat` | A user-visible feature |
| `fix` | A bug fix |
| `perf` | Faster or smaller without behaviour change |
| `refactor` | Code change without behaviour change |
| `i18n` | Translations |
| `docs` | Documentation and wiki |
| `test` | Tests only |
| `build` | Gradle, versions, signing |
| `ci` | GitHub Actions |
| `chore` | Anything else |

Add `!` after the type (`feat!:`) for a breaking change, e.g. a data format change that needs migration.

**Pull requests.**

1. Keep them focused: one feature or fix per PR.
2. The **PR title** must be a Conventional Commit (CI checks it); PRs are squash-merged with that title.
3. Fill in the template: what and why, screenshots (dark + light) for UI changes, **APK size impact** (CI posts the size in the job summary), minSdk safety.
4. CI must be green: unit tests, lint, debug + release build, size budget.
5. A maintainer reviews. Please be patient; this is a spare-time project.

## How releases work

You never need to make a release by hand.

1. `VERSION` holds `MAJOR.MINOR` (currently `2.0`). Bump it in a PR for a new minor or major version.
2. Every push to `master` that changes the app (`app/**`, `gradle/**`, `*.gradle.kts`, `VERSION`) runs the **Release** workflow.
3. It builds with `THEKEY_BUILD_NUMBER` = the workflow run number, so the version becomes `MAJOR.MINOR.<run>` and `versionCode` = `100 + run`.
4. The APK is signed with the project key (stored in encrypted Actions secrets), verified with `apksigner`, and published as `TheKey-<version>.apk` plus a `.sha256` file on a new tag `v<version>`, with auto-generated notes.
5. Forks and PRs never have access to the key; their builds are debug-signed and never published.
6. To merge an app change without shipping it, put `[skip release]` in the commit message.

Details: [Wiki → Release Process](https://github.com/theomgdev/The_Key/wiki/Release-Process).

## Translations

The Key ships in English (default) and Turkish. Adding a language is one of the most valuable contributions.

1. Open a [Translation issue](https://github.com/theomgdev/The_Key/issues/new?template=translation.yml) so nobody duplicates work.
2. The English and Turkish strings are generated from `tools/strings_*.py`. For a new language, translate the generated English files instead: copy every `app/src/main/res/values/strings*.xml` file to `app/src/main/res/values-<code>/`, where `<code>` is the [ISO 639-1](https://en.wikipedia.org/wiki/List_of_ISO_639-1_codes) language code (`de`, `es`, `pt-rBR` for Brazilian Portuguese, …), and delete the "Generated" comment at the top.
3. Translate the **values**, never the `name` attributes. Remove entries marked `translatable="false"`. The rewards text (achievements, the harvest) lives in `app/src/main/assets/t/en.txt` to keep the APK small: copy it to `assets/t/<code>.txt` and translate what follows each `=`; `|` separates the items of a list.
4. Keep placeholders exactly: `%1$s`, `%2$d`, `\n`. Escape apostrophes as `\'`.
5. Plurals: use `<plurals>` with the categories your language needs (`one`, `few`, `many`, `other`, …).
6. Tone: second person, short, warm, never preachy. Prefer the informal "you" if your language has one (as the Turkish translation does with *sen*).
7. Add the language code to `app/src/main/res/xml/locales_config.xml` and to the language picker in `SettingsScreen`.
8. Quick-add words ("tomorrow", "next week", "every monday") are understood by `core/QuickParse.java`, which knows English and Turkish today. Adding your language's words there (with tests in `QuickParseTest`) is a welcome separate PR.
9. Open a PR titled `i18n(<code>): add <Language> translation`.

Partial translations are welcome; missing strings fall back to English.

## Adding an AI provider

Most providers speak the OpenAI-compatible chat API, so adding one is usually a few lines.

1. Check whether the provider already works through **Custom (OpenAI-compatible)** with a base URL. If yes, adding a preset is mainly convenience.
2. Add a preset in the provider registry (in the `ai` package): display name, base URL, default model, auth header style (`Authorization: Bearer`, `x-api-key`, query key …), whether a key is required, and a link to where users get a key.
3. If the API is *not* OpenAI-compatible (like Anthropic's Messages API or Gemini's native API), add a small transport class that maps our internal request/response shape. Keep it dependency-free: `HttpURLConnection` + our JSON helper.
4. Requests must go **only** to the configured base URL. Never log keys or full request bodies.
5. Add unit tests for request building and response parsing using recorded (scrubbed) JSON samples.
6. Add a section to [`docs/wiki/AI-Setup.md`](docs/wiki/AI-Setup.md) and the table in both READMEs.
7. Mention the provider in [PRIVACY.md](PRIVACY.md) if it changes what users should know.

## Documentation and the wiki

- Repository docs are English. The only Turkish file is [README_TR.md](README_TR.md), which mirrors [README.md](README.md); update both when you change one.
- The GitHub Wiki is generated from [`docs/wiki/`](docs/wiki). **Edit the files there, not the wiki itself**; the `Wiki Sync` workflow publishes them on every push to `master` and overwrites manual wiki edits.
- Research claims need a source. When you cite a study, say honestly how strong the evidence is.

Thanks again. Every good issue, translation and pull request makes the app better for everyone who uses it. 🔑
