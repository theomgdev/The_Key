<!--
Thanks for contributing to The Key! 🔑
PR title must be a Conventional Commit, e.g. "feat(today): pin the Key task" or "fix(widget): crash on API 19".
-->

## What and why

<!-- What does this change, and why? Link the issue: "Closes #123". -->

## Type

- [ ] `feat` new feature
- [ ] `fix` bug fix
- [ ] `perf` / `refactor`
- [ ] `i18n` translation
- [ ] `docs` / `ci` / `build` / `chore`

## Screenshots (UI changes)

<!-- Dark and light, before/after if relevant. Debug hook:
adb shell am start -W -n com.cahitkarahan.thekey.debug/com.cahitkarahan.thekey.MainActivity --ez tk_demo true --es tk_screen today --es tk_theme dark --es tk_lang en -->

| Dark | Light |
|---|---|
|  |  |

## APK size impact

<!-- CI prints the release APK size in the job summary. Paste before → after. Budget: 300 KB. -->

- Before: ___ KB
- After: ___ KB

## Checklist

- [ ] No new runtime dependency (no AndroidX, no third-party libraries).
- [ ] **minSdk 14 safe:** no `java.time`, `java.util.Objects`, `String.join`, streams or `Optional`; newer platform APIs are behind `Build.VERSION.SDK_INT` checks; `./gradlew lintDebug` shows no `NewApi` issues.
- [ ] Tested on a recent Android version **and** on an old one (API 16-19 emulator) if this touches UI or platform APIs.
- [ ] All user-visible text is in `strings.xml` (English + Turkish, or noted below).
- [ ] Works in dark and light themes, with large system font and TalkBack basics (labels, 48 dp targets).
- [ ] No new network calls except to the user-configured AI provider; no keys or personal data in logs.
- [ ] Nothing shames, nags or manipulates; anything punishing is opt-in.
- [ ] Unit tests added/updated; `./gradlew testDebugUnitTest` passes.
- [ ] Docs updated (README/README_TR, wiki in `docs/wiki/`, CHANGELOG) if behaviour changed.

## Notes for reviewers

<!-- Anything tricky, trade-offs, follow-ups. -->
