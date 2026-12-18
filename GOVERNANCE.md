# Governance

The Key is a small open-source project with a simple, transparent model.

## Roles

| Role | Who | Responsibilities |
|---|---|---|
| **Maintainer** | Cahit Karahan ([@theomgdev](https://github.com/theomgdev)) | Sets direction, reviews and merges pull requests, cuts releases, enforces the [Code of Conduct](CODE_OF_CONDUCT.md), holds the release signing key. |
| **Contributors** | Anyone who opens an issue, discussion, translation or pull request | Propose and discuss changes, review each other's work. |
| **Collaborators** | Regular contributors invited by the maintainer | Triage issues, label, review pull requests. |

## How decisions are made

1. **Small changes** (bug fixes, docs, translations) are decided in the pull request.
2. **Larger changes** (new features, new permissions, anything that affects size, privacy or minSdk) start as a post in [Discussions → Ideas](https://github.com/theomgdev/The_Key/discussions/categories/ideas). Once there is rough agreement, an issue is opened and work can start.
3. The maintainer has the final say, guided by the project principles below. Decisions and their reasons are written down in the discussion or pull request, so anyone can follow them later.

## Project principles (non-negotiable without a public discussion)

1. **Privacy:** no analytics, no ads, no trackers, no account. Network only for user-configured AI.
2. **Tiny:** release APK under the 300 KB budget enforced by CI.
3. **Zero runtime dependencies.**
4. **Runs on minSdk 14.**
5. **Kind by design:** no dark patterns, no guilt mechanics, everything that could feel punishing is opt-in.
6. **Free and open source** under the MIT license.

## Releases

Every merge to `master` that changes the app produces a signed release automatically (see [Wiki → Release Process](https://github.com/theomgdev/The_Key/wiki/Release-Process)). Only the maintainer holds the signing key; it lives in encrypted GitHub Actions secrets.

## Changes to this document

Proposed through a pull request and discussed openly before merging.
