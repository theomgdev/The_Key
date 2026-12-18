# Privacy Policy

_Last updated: 2026-12-18 · Applies to The Key 2.0 and later_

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

- Tasks, goals, habits, reviews and settings are stored as JSON in the app's **private storage** on your device, with rotating local backups.
- **Export** writes a file to a place you choose. What happens to that file afterwards (cloud drive, chat app, …) is up to you and that service.
- **Import** reads a file you choose.
- Uninstalling the app or clearing its data deletes everything, including any AI keys.
- Android's own device backup may include app data depending on your phone's settings and Android version; that is handled by your device and your Google/OEM account, not by The Key.

## Permissions

The Key asks only for what a feature needs, when it needs it. Typical examples:

| Permission | Why | When |
|---|---|---|
| Notifications (Android 13+) | Reminders and the evening "plan tomorrow" nudge | Only if you turn reminders on |
| Exact alarms (where Android requires it) | Reminders at the time you set | Only if you use timed reminders |
| Run at startup | Re-schedule your reminders after a reboot | Automatically, no data involved |
| Internet | **Only** for the AI provider you configure | Only used when AI is on and you trigger an AI action |

## Optional AI features

AI is **off by default**. If you turn it on:

- **You choose the provider** (OpenAI, Anthropic, Google, OpenRouter, Groq, Mistral, DeepSeek, xAI, Together, Perplexity, a local Ollama / LM Studio server, or any OpenAI-compatible URL).
- **Your API key is stored only on your device.** It is never included in exports, never logged and never sent anywhere except to that provider.
- **Requests go directly from your phone to the provider.** There is no proxy and no server in between.
- **Only what the action needs is sent.** For example, "make this task S.M.A.R.T." sends that task's text and fields; "sort my tasks by …" sends the titles and relevant fields of the tasks being sorted; chat sends your message plus the tasks needed to answer it. Your full database is not uploaded.
- **The AI cannot change anything by itself.** Every proposed change is shown to you and applied only if you approve it.
- **What the provider does with the data** is governed by *their* privacy policy and your agreement with them. Many providers offer settings or plans that exclude API data from training; check theirs. If you want nothing to leave your network, use a local model (Ollama or LM Studio).

## Children

The Key is a general-audience productivity tool. It collects no data from anyone, including children.

## Changes

Changes to this policy are made in public, in this file, and listed in the [CHANGELOG](CHANGELOG.md).

## Contact

Questions: open a thread in [Discussions → Q&A](https://github.com/theomgdev/The_Key/discussions/categories/q-a). Security or privacy problems: report them privately as described in [SECURITY.md](SECURITY.md).
