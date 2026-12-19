# Release Process

Releases are **fully automatic** and reproducible from public code. Every app change on `master` becomes a signed APK and a signed App Bundle on GitHub Releases and, once Google Play is set up, a release on Google Play.

## Versioning

| Part | Source | Example |
|---|---|---|
| `MAJOR.MINOR` | `VERSION` file | `2.0` |
| `PATCH` | Build number: the Release workflow's run number, never lower than the last released build + 1 | `17` |
| `versionName` | `MAJOR.MINOR.PATCH` | `2.0.17` |
| `versionCode` | `100 + build number` | `117` |
| Git tag | `v<versionName>` | `v2.0.17` |

To start a new minor or major line, change `VERSION` in a pull request.

`versionCode` only ever grows. The 2023 Play builds used 1 to 3, so 2.0 starts above 100. If the run number ever falls behind (for example after the workflow file is renamed, which restarts run numbers), the workflow uses the highest tagged build + 1 instead. Re-running a run that already published stops with an error instead of publishing a copy; use **Re-run failed jobs** to retry only a failed Google Play upload.

## Nobody signs by hand

The signing key is set up **once** (see [Signing](#signing)). After that every release is built, signed, verified and published by GitHub Actions with no human step:

| You do | Actions does |
|---|---|
| Merge a PR (or push) to `master` that changes the app | Tests, signed APK + App Bundle, signature checks, size budget, tag `v2.0.N`, GitHub Release marked *Latest*, Google Play upload (once configured) |
| Put `[skip release]` in the commit message | Skips that one release (CI still runs) |
| Change `VERSION` (e.g. `2.1`) | Next release becomes `2.1.N` |
| Actions → **Release** → *Run workflow* | Publishes the current `master` again as a new patch |

Users on [Obtainium](https://github.com/ImranR98/Obtainium) get each release automatically.

## What happens on a push to `master`

| Workflow | Trigger | Result |
|---|---|---|
| **CI** (`ci.yml`) | every push and PR | unit tests, lint (SARIF to code scanning), debug + release builds, APK size report, 300 KB budget check, artifacts |
| **Release** (`release.yml`) | push to `master` touching `app/**`, `gradle/**`, `*.gradle.kts`, `VERSION`; or manual | signed APK and App Bundle, signature checks, tag `v<version>`, GitHub Release with `TheKey-<version>.apk`, `TheKey-<version>.aab`, their `.sha256` files, `TheKey-<version>-mapping.txt` and notes, marked *Latest*; then the optional Google Play upload |
| **Emulator** (`emulator.yml`) | same paths, or manual | API 16 → 36: every screen in dark and light, then a stress pass (rotation, font scale 2.0, dark/light switch, process death, `monkey`); fails on any crash or ANR; screenshots pushed to the `screenshots` branch (API 16 screenshots come out blank on the emulator) |
| **Wiki Sync** (`wiki-sync.yml`) | push to `master` touching `docs/wiki/**` | publishes this wiki |

### What the Release workflow checks

| Check | Fails the release when |
|---|---|
| `apksigner verify` | the APK is unsigned or signed with the debug key |
| `aapt2 dump badging` | the APK's package, `versionCode` or `versionName` is not the expected one |
| `jarsigner -verify` + `keytool -printcert` | the App Bundle is unsigned, signed with the debug key, or signed with another certificate than the APK |
| `apk-size.sh` | the APK is over 307,200 bytes |

### What the Emulator workflow checks

Each API level (16, 19, 21, 24, 28, 30, 33, 35, 36) runs [`emulator-screens.sh`](https://github.com/theomgdev/The_Key/blob/master/.github/scripts/emulator-screens.sh):

1. Opens every screen with demo data in dark and light (and *Today* in Turkish) and takes screenshots.
2. On API 35, also takes 1080×1920 store screenshots of the eight main screens in English and Turkish.
3. Stress pass: on *Today*, *Goals*, *Settings* and the editor, rotates to landscape, reverse landscape and back, sets font scale 2.0 (also in landscape) and, on API 29+, switches the system dark/light mode, checking each time that the app is still running. Then it backgrounds the app, kills its process and brings it back from the launcher (process death). Finally it runs `adb shell monkey` inside the app's package with fixed seeds (3000 events, 1500 below API 21).
4. Scans the full logcat stream for `FATAL EXCEPTION` or `ANR in com.cahitkarahan.thekey`, and monkey's own crash and ANR lines.

An app failure fails the job. Any other failure (emulator did not boot, adb dropped, image download) is retried once, so a flaky runner does not turn the run red; an app crash is never retried, so a flaky crash cannot hide behind a lucky second try. The full logcat (`logcat-full.txt.gz`) and `monkey.txt` are in each job's artifact.

Against your own emulator: `bash .github/scripts/emulator-screens.sh <api> app/build/outputs/apk/debug/app-debug.apk out` (`STRESS=0` skips the stress pass).

## Signing

The release keystore lives only in encrypted repository secrets:

| Secret | Content |
|---|---|
| `THEKEY_KEYSTORE_BASE64` | base64 of the `.jks` file |
| `THEKEY_KEYSTORE_PASSWORD` | keystore password |
| `THEKEY_KEY_ALIAS` | key alias |
| `THEKEY_KEY_PASSWORD` | key password |

The workflow decodes the keystore into the runner's temporary directory, builds, verifies the signatures and deletes the file. **If the keystore secret is missing (for example in a fork), no release is created.** Pull requests never get access to secrets. The same key signs the APK and the App Bundle; for Google Play it is the **upload key**.

> ⚠️ Keep an offline backup of the keystore and passwords. If the key is lost, existing users cannot update and must reinstall.

The quickest way is the helper script. It creates the key on your own computer, outside the repository, and uploads the four secrets with the GitHub CLI:

```bash
bash tools/make-release-key.sh            # Git Bash on Windows, macOS or Linux
gh workflow run release.yml               # publish the first signed release
```

It needs a JDK (any JDK 17+, or the one inside Android Studio) and `gh` signed in with admin rights. `keytool` is found on `PATH`, in `JAVA_HOME`, or in the usual JDK and Android Studio folders. The key and its password stay in `~/.thekey-signing`; back that folder up offline. Running it again is safe: an existing key is reused, never replaced, and any failure prints a clear `ERROR:` line.

To upload an existing keystore by hand instead:

```bash
base64 -w0 thekey-release.jks > keystore.b64   # macOS: base64 -i thekey-release.jks -o keystore.b64
gh secret set THEKEY_KEYSTORE_BASE64 < keystore.b64
gh secret set THEKEY_KEYSTORE_PASSWORD
gh secret set THEKEY_KEY_ALIAS
gh secret set THEKEY_KEY_PASSWORD
rm keystore.b64
```

## Google Play

### How the automation works

After the GitHub release is published, the **Upload to Google Play** job of `release.yml`:

1. Skips with a notice when the `PLAY_SERVICE_ACCOUNT_JSON` secret is not set. The GitHub release is never affected.
2. Checks that the secret looks like a service account key, without printing it.
3. Uploads `TheKey-<version>.aab` with [`r0adkll/upload-google-play@v1`](https://github.com/r0adkll/upload-google-play) to the track and with the status below, together with `mapping.txt` (so Play Console shows readable stack traces) and the "What's new" text from [`fastlane/metadata/android/<locale>/changelogs/`](https://github.com/theomgdev/The_Key/tree/master/fastlane).

| Setting | Where | Default | Values |
|---|---|---|---|
| Service account key | secret `PLAY_SERVICE_ACCOUNT_JSON` | not set (upload skipped) | the JSON key file's content |
| Track | variable `PLAY_TRACK` | `internal` | `internal`, `alpha` (closed testing), `beta` (open testing), `production`, or a custom closed track's name |
| Release status | variable `PLAY_RELEASE_STATUS` | `draft` | `draft` or `completed` |

**Why `draft` by default:** while an app has never been published (Play Console calls it a draft app), Google Play accepts only draft releases through the API; anything else fails with *"Only releases with status draft may be created on draft app"*. A draft waits in Play Console until you press *Review release* → *Start rollout*, so nothing reaches users by accident. Once the app is live on Play, set `PLAY_RELEASE_STATUS` to `completed` and each release rolls out to `PLAY_TRACK` on its own (the internal track has no review).

```bash
gh variable set PLAY_TRACK --body internal
gh variable set PLAY_RELEASE_STATUS --body completed   # only after the app is live
```

### One-time setup in Play Console (owner)

Only the account owner can do these steps. None can be automated, and some accept Google's terms.

1. **Open the Play developer account.** Sign in to [Play Console](https://play.google.com/console) with the Google account that published The Key 1.x in 2023, if you still have it: the listing, its users and their ratings live there. Otherwise create a new developer account (one-time registration fee and identity verification); then step 2 does not apply and you need a new package name (2c).

2. **Decide what to do with the old listing `com.cahitkarahan.thekey`.** The old signing key is lost, and what that means depends on one setting: open the app in Play Console → *Test and release* → *App integrity* → *Play app signing*.

   a. **Play app signing is on (most likely).** Google Play has required new apps to be published as App Bundles since August 2021, App Bundles require Play app signing, and The Key 1.0 was first published in June 2023. Then Google holds the app signing key, and what was lost is only the *upload key*, which can be replaced. On that page choose **Request upload key reset**, give the reason, and upload the certificate of the release key that CI already uses:

      ```bash
      keytool -export -rfc -keystore ~/.thekey-signing/thekey-release.jks -alias thekey -file upload_certificate.pem
      ```

      Once Google confirms the reset, the bundles from CI are accepted and 1.x users get 2.0 as a normal update (*Settings → Import from The Key 1.x* brings their old lists across). **The catch:** phones that install from Play get Google's app signing key, while GitHub APKs carry your key. Android treats them as different signers, so a Play install can't be updated with a GitHub APK, or the other way round. Moving between the two then means *Settings → Export*, uninstall, install from the other source, *Import*. Play's yearly key upgrade does not change this on older Android versions, so keep the two channels apart and tell users to pick one.

   b. **Play app signing is off** (the key was managed by you). Then the lost key was the app signing key itself, and Google Play cannot accept any update for `com.cahitkarahan.thekey` again. Unpublish the old listing and publish under a new package name (2c).

   c. **New package name** (only for 2b, or if the old account is gone). The Play build then needs its own `applicationId`, for example `com.cahitkarahan.thekey.play`, in `app/build.gradle.kts`, and `PACKAGE_NAME` in `release.yml` must match; GitHub releases can keep `com.cahitkarahan.thekey`. Open an issue for this change before the first upload.

3. **Choose the app signing key (only for a new app, 2c).** It can be changed only before the first release reaches open testing or production, never afterwards.
   - **Recommended: provide your own key.** In *Play app signing*, choose to provide a copy of your app signing key and follow the steps; Google's PEPK tool encrypts `~/.thekey-signing/thekey-release.jks` for the upload. Play builds and GitHub APKs then share one signature, so users can move between Play, GitHub and Obtainium without reinstalling.
   - **Google-generated key (Play's default).** Simplest, but Play builds and GitHub APKs are then signed differently, with the catch described in 2a.
   - Google advises a separate upload key. CI signs the bundle with the same key as the APK and checks that both certificates match. If Play Console insists on a different upload key, the workflow first needs a second keystore secret for the bundle; open an issue.

4. **Upload the first bundle by hand.** The very first version of an app has to be added in Play Console; the API can only add later ones. Download `TheKey-<version>.aab` from the [latest GitHub release](https://github.com/theomgdev/The_Key/releases/latest), then *Test and release* → *Testing* → *Internal testing* → *Create new release* → upload it → add testers (your own Google account is enough) → save.

5. **Create the service account for CI.**
   1. In [Google Cloud Console](https://console.cloud.google.com/), create or pick a project and enable the **Google Play Android Developer API**.
   2. *IAM & Admin* → *Service accounts* → *Create service account* (it needs no Cloud roles) → open it → *Keys* → *Add key* → *Create new key* → *JSON*. A file downloads.
   3. In Play Console → *Users and permissions* → *Invite new users*, enter the service account's e-mail address. Under *App permissions* add The Key and allow viewing app information and releasing to testing tracks; add releasing to production only if CI should do that too. (Play Console's exact wording of these permissions changes now and then.) Send the invitation.
   4. Save the key as a repository secret and delete the file:

      ```bash
      gh secret set PLAY_SERVICE_ACCOUNT_JSON < ~/Downloads/<project>-<id>.json
      rm ~/Downloads/<project>-<id>.json
      ```

   New permissions can take a while to reach the API. If the first upload says the caller has no permission, re-run the job later.

6. **Fill in the store listing** (*Grow users* → *Store presence* → *Main store listing*), in English and Turkish:
   - App name, short and full description: copy them from [`fastlane/metadata/android/en-US/`](https://github.com/theomgdev/The_Key/tree/master/fastlane/metadata/android/en-US) and `tr-TR/`.
   - Images: run `bash .github/scripts/fetch-store-assets.sh`, then upload the icon, the feature graphic and the phone screenshots it copies into `fastlane/metadata/android/<locale>/images/`.
   - *Store settings*: category **Productivity**, a contact e-mail (shown publicly) and the website `https://theomgdev.github.io/The_Key/`.

7. **Complete *Policy and programs* → *App content*.** Answers that match the app are below: [privacy policy](#privacy-policy-url), [data safety](#data-safety-answers), [content rating](#content-rating-questionnaire), [target audience](#target-audience), [app access](#app-access). Ads: **No**. Government app, financial features, health app, news app: **No**.

8. **Test before production.** A *personal* developer account created **after 13 November 2023** must run a closed test with **at least 12 testers who stay opted in for 14 days in a row** before it can apply for production access. Accounts created on or before that date are not covered. In practice: set `PLAY_TRACK` to `alpha` (closed testing), invite testers by e-mail list or Google Group, wait the 14 days, then apply for production on the Dashboard.

9. **Go live.** After review, release to production in Play Console, or set `PLAY_TRACK=production` and `PLAY_RELEASE_STATUS=completed` to let CI do it. Watch *Android vitals* for crashes and ANRs; the uploaded `mapping.txt` makes their stack traces readable.

10. **Keep GitHub APKs installable (Android developer verification).** Google is rolling out developer verification for apps installed on certified Android devices from *any* source: from 30 September 2026 for users in Brazil, Indonesia, Singapore and Thailand, and worldwide in 2027. Apps distributed only on Play are registered automatically, but the GitHub APKs are signed with your own key. Register `com.cahitkarahan.thekey` and that signing key in Play Console's section for apps distributed outside Google Play, so GitHub and Obtainium users can keep installing it.

### Privacy policy URL

- English: `https://theomgdev.github.io/The_Key/privacy/`
- Turkish: `https://theomgdev.github.io/The_Key/tr/gizlilik/`

Both are generated on the `web` branch from the same content as [PRIVACY.md](https://github.com/theomgdev/The_Key/blob/master/PRIVACY.md); change them together.

### Data safety answers

Google Play counts data as **collected** when the app sends it off the device. With AI off, The Key sends nothing. With the optional AI on, it sends task text and chat messages to the provider the user picked, so the honest form declares that, as optional:

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **Yes** | Only the optional AI sends anything: task text and chat messages, to the user's chosen provider |
| Data types | **App activity → Other user-generated content** (task and goal text, notes, reasons); **Messages → Other in-app messages** (AI chat) | That is what an AI action sends |
| Collected / shared | **Collected: yes. Shared: no** | The data goes out only when the user starts an AI action, to the provider the user chose with their own key. Play does not count a transfer as sharing when it follows a user-initiated action and the user reasonably expects the data to go there |
| Processed ephemerally? | **No** | The app cannot promise what the provider keeps |
| Required or optional? | **Optional** | AI is off by default and the app is complete without it |
| Purpose | **App functionality** | Nothing else |
| Is all user data encrypted in transit? | **No** | The cloud providers use HTTPS, but the user may type a plain `http://` address for a local server, and Play allows "yes" only if it holds for all data |
| Can users request deletion? | **No** | The developer holds no data; data on the phone is deleted by uninstalling the app or clearing its data, and data at the provider is under the provider's control |
| Everything else (location, personal info, financial, health, photos, files, contacts, app info and performance, device or other IDs) | **Not collected** | No SDKs, no analytics, no crash reporter. Android vitals and Android's own device backup are run by Google and the OS, not by the app |

A looser reading would treat a provider account the user opened, used with the user's own key, like the user's own cloud storage, which Play does not count as collection. The table takes the stricter reading because it is the more transparent one.

If the app one day accepts only `https://` addresses for AI, the encryption answer can become **yes**.

### Content rating questionnaire

- Category: the one for utility, productivity, communication and other apps.
- Violence, fear, sexuality, nudity, crude humour, profanity, drugs, alcohol, tobacco, gambling: **No**.
- Users can interact or exchange content with other users: **No** (the AI chat is not another person).
- Shares the user's location with others: **No**. Digital purchases: **No**. Unrestricted web access: **No**.
- If the questionnaire asks whether the app shows AI-generated content, answer **Yes**: the optional chat shows text from the provider the user picked.
- The likely result is the lowest rating in every region (such as PEGI 3 or ESRB Everyone), but the questionnaire decides.

Google Play's *AI-generated content* policy covers apps whose central feature is an AI chatbot or AI image generation, and for now leaves out productivity apps that use AI to improve an existing feature. The Key's AI is optional and serves its to-do and goal features. If Google ever treats the app as in scope, the policy expects users to be able to report offensive AI output from inside the app.

### Target audience

Choose **13–15, 16–17 and 18 and over**. Leave out the ages under 13: they put the app under the Families policy, whose extra rules would also cover the AI features. The app is not designed for children.

### App access

Choose **All functionality is available without any access restrictions**: there is no account or sign-in. If Play asks for a note: *"The AI features are optional and use the user's own API key from a provider of their choice, or a local server. Everything else works without a key or a network connection."*

### Target API level

Since 31 August 2026, new apps and app updates on Google Play must target Android 16 (API level 36) or higher. The Key targets API 36 (`targetSdk = 36` in `app/build.gradle.kts`). Google raises this requirement about once a year; raising `targetSdk` and `compileSdk` is a normal pull request, and the emulator workflow tests it on every API level.

### App Bundle details

`app/build.gradle.kts` turns off the App Bundle's **language split**: Play would otherwise install only the strings of the phone's language, and the in-app language switch (*Settings → Language*) needs both English and Turkish. Density splits stay on; there is no native code, so there are no ABI splits. The 300 KB budget applies to the universal APK on GitHub; Play's per-device downloads are a little smaller.

## Release notes

GitHub release notes combine GitHub's auto-generated notes (grouped by PR labels, see `.github/release.yml`) and the list of commits since the previous tag. Meaningful changes are also summarised in [CHANGELOG.md](https://github.com/theomgdev/The_Key/blob/master/CHANGELOG.md).

Google Play's "What's new" comes from `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt`, or `default.txt` when there is none (at most 500 characters per language).

## Manual release

Actions → **Release** → *Run workflow* on `master`.

## Verifying a download

```bash
sha256sum -c TheKey-2.0.17.apk.sha256
apksigner verify --print-certs TheKey-2.0.17.apk

sha256sum -c TheKey-2.0.17.aab.sha256
jarsigner -verify TheKey-2.0.17.aab           # prints "jar verified."
keytool -printcert -jarfile TheKey-2.0.17.aab # same SHA-256 as the APK's certificate
```

Each release's notes show the signing certificate's SHA-256; it is the same for every release.
