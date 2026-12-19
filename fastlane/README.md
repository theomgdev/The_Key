# Store listing (fastlane / F-Droid layout)

`metadata/android/<locale>/` holds the Google Play / F-Droid store text in the standard
[fastlane supply](https://docs.fastlane.tools/actions/supply/) and
[F-Droid](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/) layout.
Nothing here is built into the app.

| File | Limit | Used for |
|---|---|---|
| `title.txt` | 30 characters | App name on the store |
| `short_description.txt` | 80 characters | One-line summary |
| `full_description.txt` | 4000 characters | Full description (plain text) |
| `changelogs/default.txt` | 500 characters | "What's new" of every Google Play upload |
| `changelogs/<versionCode>.txt` | 500 characters | Optional: notes for one build instead of `default.txt` |

Locales: `en-US` (default) and `tr-TR`. Keep both in step, and describe only what the app
really does today (see [Features](../docs/wiki/Features.md) and the [CHANGELOG](../CHANGELOG.md)).

The release workflow turns the changelog files into Google Play release notes
([`.github/scripts/play-whatsnew.sh`](../.github/scripts/play-whatsnew.sh)). Versions are
built automatically (`versionCode = 100 + build number`), so `default.txt` stays generic and
points to the GitHub release notes; add `changelogs/<versionCode>.txt` only for a release that
deserves its own words.

## Images

Images are **not** stored on `master` (they would bloat every clone). They live on branches
that already publish them:

| Image | Source |
|---|---|
| Phone screenshots, 1080×1920, EN and TR | `store/<locale>/phoneScreenshots/` on the [`screenshots`](https://github.com/theomgdev/The_Key/tree/screenshots) branch, taken by the emulator workflow on API 35 |
| Hi-res icon, 512×512 | `play-icon-512.png` on the [`web`](https://github.com/theomgdev/The_Key/tree/web) branch |
| Feature graphic, 1024×500 | `feature-graphic.png` / `feature-graphic-tr.png` on the `web` branch |

To copy them into `metadata/android/<locale>/images/` (ignored by git) for a manual upload:

```bash
bash .github/scripts/fetch-store-assets.sh
```
