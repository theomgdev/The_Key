# Security Policy

## Supported versions

| Version | Supported |
|---|---|
| 2.0.x (latest release) | ✅ |
| 1.x (2023 app) | ❌ (replaced by the 2.0 rewrite) |

Only the latest release on [GitHub Releases](https://github.com/theomgdev/The_Key/releases/latest) receives fixes. Please update before reporting.

## Reporting a vulnerability

**Please do not open a public issue for security problems.**

Use GitHub's private vulnerability reporting:

1. Go to the [Security tab](https://github.com/theomgdev/The_Key/security) of this repository.
2. Click **Report a vulnerability** (or open [this form](https://github.com/theomgdev/The_Key/security/advisories/new) directly).
3. Describe the issue, the affected version, steps to reproduce and the impact you expect.

What to expect:

| Step | Target time |
|---|---|
| Acknowledgement | within 7 days |
| First assessment | within 14 days |
| Fix released (if confirmed) | as fast as practical, usually within 30 days |

The Key is maintained by one person in their free time, so these are good-faith targets, not guarantees. You will be credited in the advisory and the changelog unless you prefer otherwise.

## Scope and threat model

The Key is an offline app with no server and no account system. The interesting attack surface is small but real:

| Area | Notes |
|---|---|
| **AI provider API keys** | Stored **only on the device**, in the app's private storage. Never synced, never sent anywhere except the provider you configured, never written to exports or logs. A bug that leaks a key (to logs, exports, backups, other apps or the wrong host) is a security issue. |
| **Network requests** | Only to the AI provider base URL you configure. Requests to any other host are a security issue. Plain `http://` is intended only for local servers (Ollama, LM Studio) on your own network. |
| **Import / export** | Importing a crafted JSON file must not crash the app in a loop, corrupt existing data or execute anything. |
| **AI-proposed changes** | The AI can only *propose* edits; nothing is applied without your approval. A way to bypass that approval (for example via prompt injection inside a task title) is a security issue. |
| **Exported components** | Activities, receivers or widgets that other apps can abuse. |

Out of scope: rooted or otherwise compromised devices, physical access to an unlocked phone, and the security of third-party AI providers themselves.

## Your API keys

- Keys stay on your device. Uninstalling the app or clearing its data deletes them.
- Prefer a key with a spending limit and, where the provider allows, a key you created only for The Key.
- If you think a key was exposed, revoke it in your provider's dashboard and create a new one.
