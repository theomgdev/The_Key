# Architecture

This document describes how The Key 2.0 is put together and why. It is a high-level map, not an API reference; the code is the source of truth for details, and package names below may evolve.

## Goals that shape the design

| Constraint | Consequence |
|---|---|
| Release APK well under **300 KB** | No libraries, no AndroidX, no image assets beyond the launcher icon, aggressive R8 shrinking, code-drawn UI. |
| **minSdk 14** → targetSdk 36 | Only platform APIs; every newer call behind an `SDK_INT` check; no library desugaring. |
| **Offline-first, private** | Local JSON store; the only network code is the optional AI transport. |
| **Never overwhelming** | Progressive disclosure is an architectural concern: screens are composed from sections that can be shown or hidden based on what the user has opted into. |

## Big picture

```
┌──────────────────────────── MainActivity (single Activity) ────────────────────────────┐
│                                                                                         │
│  Navigator ──► Screen (Today, Goals, Tasks, Matrix, Compass, Review, AI, Settings, …)   │
│                   │  builds its View tree in code from UI kit components                │
│                   ▼                                                                     │
│  UI kit (cards, rows, chips, sheets, buttons, progress, key-turn animation, theme)      │
│                                                                                         │
├──────────────────────────────── core (pure Java, unit-tested) ─────────────────────────┤
│  model: Goal, Task, Step, Habit, Area, CompassItem, Review, Settings                    │
│  logic: quick-add parser (EN/TR), smart priority score, streaks, fading, dates          │
│  store: JSON serialisation, atomic writes, rotating backups, migrations, export/import  │
├──────────────────────────────── ai (optional) ─────────────────────────────────────────┤
│  provider registry · transports (OpenAI-compatible, Anthropic, Gemini) · prompts ·      │
│  response parsing · proposed-change model (diff shown to the user before applying)      │
├──────────────────────────────── platform glue ─────────────────────────────────────────┤
│  reminders (AlarmManager), boot receiver, notifications, home-screen widget             │
└─────────────────────────────────────────────────────────────────────────────────────────┘
```

### Single Activity, code-built views

- One `Activity` hosts every screen. A tiny navigator keeps a back stack of screen objects and swaps the content view, handling the back button and configuration changes.
- Screens build their `View` hierarchy **in Java**, using a small internal UI kit instead of XML layouts. This removes layout inflation overhead and resource bloat, and lets one set of components adapt to theme, density and API level at runtime.
- Drawing (icons, progress rings, the key glyph, the matrix grid) uses `Canvas` and `Path`. Icons are vector paths in code, not PNGs.
- Themes are token sets (colours, radii, spacing, type scale) taken from the [brand sheet](BRAND.md). On Android 12+ the accent can follow Material You system colours.

### core: model and store

- The model is plain Java objects with stable string IDs and timestamps (`created`, `updated`, `done`).
- Persistence is a single JSON document (or a few, by type) in app-private storage:
  - **Atomic writes:** write to a temp file, `fsync`, then rename over the old file, so a crash or power loss never leaves a half-written database.
  - **Rotating backups:** the last N good versions are kept; on a parse failure the store falls back to the newest valid backup and tells the user.
  - **Schema version + migrations:** each file carries a version number; migrations are pure functions with unit tests.
  - **Export / import:** the same JSON, through the system file picker (no storage permission). Import validates before replacing anything.
- JSON handling uses the platform `org.json` package (present since API 1), so there is no parsing library.

### Logic worth knowing

| Piece | Notes |
|---|---|
| Quick-add parser | Tokenises one line into title, date/time, `#area`, `!priority`, `~duration`; English and Turkish keyword tables; fully unit-tested with many examples. |
| Smart priority | A transparent weighted score (importance, due date, goal horizon, effort, age). The UI can show *why* a task scored high. No hidden learning. |
| Streaks | "Never miss twice": a single missed period pauses the streak instead of resetting it; two consecutive misses end it. Missed days can be marked as rest or sick days. |
| Fading tasks | Opt-in. Visual fade based on days without interaction; after a threshold the task moves to a reviewable graveyard rather than being deleted. |

### ai: optional, bring-your-own-key

- **Off by default.** Nothing in `core` depends on `ai`.
- A **provider registry** describes each preset: base URL, default model, auth style, whether a key is needed.
- **Transports:** an OpenAI-compatible chat transport covers most providers (OpenAI, OpenRouter, Groq, Mistral, DeepSeek, xAI, Together, Perplexity, Ollama, LM Studio, custom URLs); small adapters cover APIs with their own shape (Anthropic Messages, Gemini).
- Networking is `HttpURLConnection` on a background thread with timeouts and cancellation. On API < 20, TLS 1.2 is enabled explicitly; certificate validation is never weakened.
- The AI never edits data directly. It returns a **structured proposal** (add / edit / complete / delete / reorder), which the UI renders as a diff for the user to approve or reject.
- Keys live in app-private storage, are excluded from exports and logs, and are sent only to the configured base URL.

### Platform glue

- **Reminders** use `AlarmManager` (exact where allowed and needed, inexact otherwise), re-scheduled on boot and on app update.
- **Notifications** create channels on API 26+ and request the runtime permission on API 33+ only when the user turns reminders on.
- **Widget** is an `AppWidgetProvider` with `RemoteViews` showing the Key task and focus list.

## How the APK stays tiny

| Technique | Effect |
|---|---|
| Zero dependencies | No AndroidX / support library classes or resources. |
| R8 full mode, minify + shrink resources | Removes unused code and resources; obfuscates names. |
| Code-built UI, vector paths in code | No layout XML, almost no drawables. |
| Only `en` + supported locales kept | Avoids pulling unneeded resources. |
| No native code | One APK for every ABI. |
| CI budget | `ci.yml` fails if the release APK exceeds 300 KB, and every run prints the size in the job summary. |

## Test strategy

| Level | What | Where |
|---|---|---|
| Unit (JVM) | Parsers, scoring, streaks, dates, store round-trip, migrations, AI request/response mapping | `app/src/test`, `./gradlew testDebugUnitTest` |
| Static | Android lint (incl. `NewApi`), CodeQL | `./gradlew lintDebug`, `codeql.yml` |
| Size | Release APK ≤ 300 KB | `ci.yml` |
| Emulator smoke | Launch every screen with demo data in dark + light on API 16, 19, 21, 24, 28, 30, 33, 35, 36; fail on any crash; publish screenshots | `emulator.yml` → `screenshots` branch |
| Manual | Real devices, TalkBack, large fonts, small screens | before notable releases |

Debug builds accept `tk_demo`, `tk_screen`, `tk_theme` and `tk_lang` intent extras to open a screen with demo data; release builds ignore them.

## Build and release

- Gradle 8.14 wrapper, AGP 8.13, Kotlin DSL build scripts, version catalog in `gradle/libs.versions.toml`.
- `VERSION` (`MAJOR.MINOR`) + `THEKEY_BUILD_NUMBER` (CI run number) → `versionName` `MAJOR.MINOR.run`, `versionCode` `100 + run`.
- Release signing reads `THEKEY_KEYSTORE_FILE`, `THEKEY_KEYSTORE_PASSWORD`, `THEKEY_KEY_ALIAS`, `THEKEY_KEY_PASSWORD` from the environment and falls back to debug signing when they are absent.
- See [Wiki → Release Process](https://github.com/theomgdev/The_Key/wiki/Release-Process).
