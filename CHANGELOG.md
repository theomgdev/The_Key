# Changelog

All notable changes to The Key are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html) in the form `MAJOR.MINOR.BUILD`: `MAJOR.MINOR` comes from the [`VERSION`](VERSION) file and `BUILD` is the CI run number of the release workflow. Every published build is listed on [GitHub Releases](https://github.com/theomgdev/The_Key/releases) with auto-generated notes; this file summarises the meaningful changes.

## [Unreleased]

### Added
- **Quiet rewards.** Points for real progress only (tasks, Key tasks, habit check-ins, each tenth of a measurable goal, planning tomorrow tonight, weekly reviews, focus time, a goal's *why*, *who*, obstacle and measure), **doors** (levels) with titles, and **40 achievements**. Undo takes back only what it undid; nothing is earned for opening the app and nothing decays. The first launch credits what you had already done, quietly.
- **Trophy room** (trophy icon at the top of every tab): your door and how far to the next, points for the last 7 days, every achievement with its progress, and the full list of how points are earned.
- **Today's harvest**: in the evening a card on *Today* opens the day's wins with their points, the next door and a way into planning tomorrow. *Review* starts with your door and today's points.
- Small reward moments: a rising "+10", an achievement banner, a door-opening sheet, light confetti for big moments and a clean sweep of today's list, and tiny synthesised chimes (no audio files; silent in silent and vibrate mode).
- Settings → *Points & achievements* and *Sounds*.

### Changed
- The adaptive icon layers now live in `drawable-anydpi-v26`, so the build no longer rasterises them into PNGs for Android versions that never use them (about 16 KB smaller).

### Fixed
- First launch and weekly review keep their navigation buttons visible while the content scrolls. The introduction also accepts horizontal swipes. Only the final button saves a goal.
- The introduction restores drafts when Android recreates the screen and shows the Standard detail option. Goals offers shortcuts for the other areas you picked.
- Quick add treats “saat 10.05” as a time, keeps invalid dates and times in the title, and handles pasted durations that are too large to store.
- Recovery skips files missing their item list and can replace an empty daily backup on filesystems that block renaming over an existing file.

### Added
- Google Play readiness: every release also ships a signed Android App Bundle (`TheKey-<version>.aab`) and the R8 `mapping.txt`; an optional workflow step uploads the bundle to a Google Play track once the owner adds a service account key. Store listing text in English and Turkish under `fastlane/metadata/android/`.
- Privacy policy pages on the website (English and Turkish), for the Play listing.
- CI stress test on every emulator API level (16 → 36): rotation, font scale 2.0, dark/light switch, process death and a `monkey` run, failing on any crash or ANR.

### Changed
- App Bundles keep both languages in every install, so the in-app language switch also works for Google Play installs.
- Privacy policy: lists exactly the permissions the app uses (no exact-alarm permission; vibration is only for the focus timer), the *Share less with AI* setting, unencrypted `http://` addresses for local AI servers, and what GitHub, Google Play and the website see.

## [2.0.0] - Unreleased

**A complete rewrite.** Nothing from the 2023 codebase was kept except the idea, the name and the Compass lists.

### Added
- Today view with **The Key task** (the one thing) and a short focus list.
- Quick add with natural language in English and Turkish (dates, times, `#area`, `!priority`, `~duration`).
- Goals by horizon (1 / 3 / 5 / 10 years) and life areas, with *Why*, *Who I become*, S.M.A.R.T. fields and measurable progress.
- Steps and sub-tasks.
- Habits with forgiving streaks ("never miss twice").
- Views: smart priority (transparent score), Eisenhower matrix, by horizon, by area, quick wins, closest to done.
- Compass lists: turn-ons, turn-offs, rules to myself.
- Weekly review and fresh-start prompts.
- Focus timer, reminders and an evening "plan tomorrow tonight" nudge.
- Implementation intentions ("When X, I will Y") and WOOP fields.
- Optional, opt-in "fading tasks" with a graveyard to review.
- "Key turn" celebration on completion.
- Home-screen widget.
- Themes: Midnight Brass (dark), Parchment (light), AMOLED, Material You accent on Android 12+.
- Optional AI with your own key: OpenAI, Anthropic, Google Gemini, OpenRouter, Groq, Mistral, DeepSeek, xAI, Together, Perplexity, Ollama / LM Studio and any OpenAI-compatible URL. Make tasks S.M.A.R.T., break them down, estimate, prioritise, sort by any criterion, categorise, chat to edit tasks (with approval), weekly review summary, "what should I do now?".
- Export / import, atomic writes and rotating backups.
- English and Turkish.
- Project infrastructure: CI with APK size budget, signed automatic releases, emulator screenshot matrix (API 16 → 36), CodeQL, wiki sync, issue and discussion forms, full documentation.

### Changed
- Minimum Android version lowered from 5.0 (API 21) to **4.0 (API 14)**; target raised to Android 16 (API 36).
- Rebuilt in pure Java with **zero runtime dependencies** and a code-built UI; APK target well under 300 KB (1.02 was about 3.2 MB).
- Distribution moved to GitHub Releases (Obtainium-friendly).

### Removed
- Storage permission. Export and import use the system file picker instead.

## [1.02] - 2023-07-02

### Fixed
- Crash caused by the runtime storage permission request.

### Added
- Ordered lists, emojis as list pointers and list-specific hints.

## [1.01] - 2023-06-23

_Reconstructed from git history._

### Fixed
- Added `android:exported` to activities for Android 12 compatibility.

## [1.0] - 2023-06-22

_Reconstructed from git history._

### Added
- First public version (minSdk 21): goal lists with time frames (1 year or less, 3, 5, 10 years or more), the reason behind each goal and who you need to become.
- Turn-Ons, Turn-Offs and Rules & Advices lists (the origin of 2.0's Compass lists).
- Automatic local backups and in-app help about Jim Rohn's method.

[Unreleased]: https://github.com/theomgdev/The_Key/compare/master...HEAD
[2.0.0]: https://github.com/theomgdev/The_Key/releases
[1.02]: https://github.com/theomgdev/The_Key/commit/b83e6df
[1.01]: https://github.com/theomgdev/The_Key/commit/055dde0
[1.0]: https://github.com/theomgdev/The_Key/commit/eb4dfc9
