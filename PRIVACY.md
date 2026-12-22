# Privacy Policy

_Last updated: 2026-12-19 · Applies to The Key 2.0 and later, from GitHub, Google Play or any other source · Also on the web: [English](https://thekey.cahitkarahan.com/privacy/), [Türkçe](https://thekey.cahitkarahan.com/tr/gizlilik/)_

**Short version: The Key does not collect anything. Your data stays on your phone.** The only time anything leaves your device is when *you* export a file or *you* turn on the optional AI features with your own key.

## What we collect

Nothing. The Key has:

| | |
|---|---|
| Accounts or sign-up | ❌ None |
| Analytics, telemetry, usage statistics | ❌ None |
| Crash reporting services | ❌ None |
| Advertising, ad IDs, tracking SDKs | ❌ None |
| Third-party libraries in the app | ❌ None (zero runtime dependencies) |
| Servers run by the project | ❌ None |

The maintainer cannot see your tasks, goals, habits, settings or keys, and has no way to.

## Where your data lives

- Tasks, goals, habits, reviews, points and achievements, and settings are stored as JSON in the app's **private storage** on your device, with rotating local backups.
- **Export** writes a file to a place you choose. What happens to that file afterwards (cloud drive, chat app, …) is up to you and that service.
- **Import** reads a file you choose.
- Uninstalling the app or clearing its data deletes everything, including any AI keys.
- Android's own device backup may include app data depending on your phone's settings and Android version; that is handled by your device and your Google/OEM account, not by The Key.

## Permissions

The Key asks only for what a feature needs, when it needs it:

| Permission | Why | When |
|---|---|---|
| Notifications (Android 13+) | Reminders and the evening "plan tomorrow" nudge | Asked only when you turn reminders on |
| Run at startup | Re-schedule your reminders after a reboot, a time change or an app update | Automatically, no data involved |
| Vibrate | Two short pulses when a focus timer ends | Only during a focus session |
| Internet | **Only** for the AI provider you configure | Only used when AI is on and you trigger an AI action |

The Key does not use your location, contacts, camera, microphone, photos, files (except a file you pick for export or import), accounts or advertising ID.

## Optional AI features

AI is **off by default**. If you turn it on:

- **You choose the provider** (OpenAI, Anthropic, Google, OpenRouter, Groq, Mistral, DeepSeek, xAI, Together, Perplexity, a local Ollama / LM Studio server, or any OpenAI-compatible URL).
- **Your API key is stored only on your device.** It is never included in exports, never logged and never sent anywhere except to that provider.
- **Requests go directly from your phone to the provider.** There is no proxy and no server in between.
- **Only what the action needs is sent.** For example, "make this task S.M.A.R.T." sends that task's text and fields; "sort my tasks by …" sends the titles and relevant fields of the tasks being sorted; chat sends your message plus the tasks needed to answer it. Your full database is not uploaded. *Settings → AI → Share less with AI* limits this to titles, never your reasons or notes.
- **Encryption in transit.** The built-in cloud providers are reached over HTTPS. If you type a plain `http://` address (for example a local Ollama or LM Studio server on your own network), that traffic is not encrypted, so use it only on a network you trust.
- **The AI cannot change anything by itself.** Nothing happens until you tap: changes proposed in the chat are shown to you and applied only if you approve them; one-tap helpers (such as putting tasks into life areas) apply when you tap them and offer Undo.
- **What the provider does with the data** is governed by *their* privacy policy and your agreement with them. Many providers offer settings or plans that exclude API data from training; check theirs. If you want nothing to leave your network, use a local model (Ollama or LM Studio).

## Where you got the app

The app behaves the same whatever the source, but the store or site you download it from has its own rules:

- **GitHub Releases / Obtainium:** GitHub counts downloads and keeps standard server logs under [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).
- **Google Play:** Google handles the install and updates under Google's privacy policy. If you allowed it on your phone, Android also sends crash and "app not responding" diagnostics to Google; the maintainer then sees only aggregated statistics and stack traces in Play Console, never your tasks or goals. The app contains no Google or Firebase library.
- **The website** (thekey.cahitkarahan.com) sets no cookies and loads nothing from other servers; GitHub Pages may keep standard server logs.

## Children

The Key is a general-audience productivity tool. It collects no data from anyone, including children.

## Changes

Changes to this policy are made in public, in this file, and listed in the [CHANGELOG](CHANGELOG.md).

## Contact

Questions: open a thread in [Discussions → Q&A](https://github.com/theomgdev/The_Key/discussions/categories/q-a). Security or privacy problems: report them privately as described in [SECURITY.md](SECURITY.md).
