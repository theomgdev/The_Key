# Release Process

Releases are **fully automatic** and reproducible from public code.

## Versioning

| Part | Source | Example |
|---|---|---|
| `MAJOR.MINOR` | `VERSION` file | `2.0` |
| `PATCH` | Release workflow run number (`THEKEY_BUILD_NUMBER`) | `17` |
| `versionName` | `MAJOR.MINOR.PATCH` | `2.0.17` |
| `versionCode` | `100 + run number` | `117` |
| Git tag | `v<versionName>` | `v2.0.17` |

To start a new minor or major line, change `VERSION` in a pull request.

## Nobody signs by hand

The signing key is set up **once** (see [Signing](#signing)). After that every release is built, signed, verified and published by GitHub Actions with no human step:

| You do | Actions does |
|---|---|
| Merge a PR (or push) to `master` that changes the app | Tests, signed build, `apksigner` check, size budget, tag `v2.0.N`, GitHub Release marked *Latest* |
| Put `[skip release]` in the commit message | Skips that one release (CI still runs) |
| Change `VERSION` (e.g. `2.1`) | Next release becomes `2.1.N` |
| Actions → **Release** → *Run workflow* | Publishes the current `master` again as a new patch |

Users on [Obtainium](https://github.com/ImranR98/Obtainium) get each release automatically.

## What happens on a push to `master`

| Workflow | Trigger | Result |
|---|---|---|
| **CI** (`ci.yml`) | every push and PR | unit tests, lint (SARIF to code scanning), debug + release builds, APK size report, 300 KB budget check, artifacts |
| **Release** (`release.yml`) | push to `master` touching `app/**`, `gradle/**`, `*.gradle.kts`, `VERSION`; or manual | signed APK, `apksigner` verification, tag `v<version>`, GitHub Release with `TheKey-<version>.apk`, `.sha256` and notes, marked *Latest* |
| **Emulator** (`emulator.yml`) | same paths, or manual | smoke test + screenshots on API 16 → 36 (API 16 screenshots come out blank on the emulator), crash check, screenshots pushed to the `screenshots` branch |
| **Wiki Sync** (`wiki-sync.yml`) | push to `master` touching `docs/wiki/**` | publishes this wiki |

## Signing

The release keystore lives only in encrypted repository secrets:

| Secret | Content |
|---|---|
| `THEKEY_KEYSTORE_BASE64` | base64 of the `.jks` file |
| `THEKEY_KEYSTORE_PASSWORD` | keystore password |
| `THEKEY_KEY_ALIAS` | key alias |
| `THEKEY_KEY_PASSWORD` | key password |

The workflow decodes the keystore into the runner's temporary directory, builds, verifies the signature with `apksigner` and deletes the file. **If the keystore secret is missing (for example in a fork), no release is created.** Pull requests never get access to secrets.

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

## Release notes

Notes combine GitHub's auto-generated notes (grouped by PR labels, see `.github/release.yml`) and the list of commits since the previous tag. Meaningful changes are also summarised in [CHANGELOG.md](https://github.com/theomgdev/The_Key/blob/master/CHANGELOG.md).

## Manual release

Actions → **Release** → *Run workflow* on `master`.

## Verifying a download

```bash
sha256sum -c TheKey-2.0.17.apk.sha256
apksigner verify --print-certs TheKey-2.0.17.apk
```
