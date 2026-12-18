# Contributing

Thank you for helping! The complete guide is **[CONTRIBUTING.md](https://github.com/theomgdev/The_Key/blob/master/CONTRIBUTING.md)**. The short version:

| Principle | Rule |
|---|---|
| Human first | No shaming, no dark patterns; anything punishing is opt-in. |
| Never overwhelming | Progressive disclosure; calm defaults. |
| Tiny | Release APK under 300 KB (CI-enforced). |
| Zero dependencies | No AndroidX or third-party runtime libraries. |
| minSdk 14 | No `java.time`, `Objects`, `String.join`, streams; guard newer APIs with `SDK_INT`. |
| Private | No analytics; network only for user-configured AI. |

## Ways to help

- **Report bugs** with the [bug form](https://github.com/theomgdev/The_Key/issues/new?template=bug_report.yml).
- **Share ideas** in [Discussions → Ideas](https://github.com/theomgdev/The_Key/discussions/categories/ideas).
- **Translate**: see [Translating](Translating).
- **Improve docs and this wiki**: edit files in [`docs/wiki/`](https://github.com/theomgdev/The_Key/tree/master/docs/wiki) and open a PR.
- **Write code**: look for issues labelled [good first issue](https://github.com/theomgdev/The_Key/labels/good%20first%20issue) or [help wanted](https://github.com/theomgdev/The_Key/labels/help%20wanted).

## Workflow

1. Fork, branch from `master` (`feat/…`, `fix/…`).
2. Commit with [Conventional Commits](https://www.conventionalcommits.org/) (`feat(today): …`).
3. Run `./gradlew testDebugUnitTest lintDebug assembleRelease`.
4. Open a PR with a Conventional Commit title; fill in the template (screenshots, size impact, minSdk safety).
5. CI must pass; a maintainer reviews and squash-merges.

Please follow the [Code of Conduct](https://github.com/theomgdev/The_Key/blob/master/CODE_OF_CONDUCT.md).
