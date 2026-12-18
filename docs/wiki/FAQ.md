# FAQ

### Is The Key really free?
Yes. Free, open source (MIT), no ads, no in-app purchases, no paid tier. The only possible cost is your own AI provider if you choose a paid one.

### Why isn't it on Google Play?
The 2.0 rewrite is distributed through [GitHub Releases](https://github.com/theomgdev/The_Key/releases/latest), which needs no account and works on every Android version we support. You can get automatic updates with [Obtainium](https://github.com/ImranR98/Obtainium). Other stores may come later; follow [Discussions](https://github.com/theomgdev/The_Key/discussions) for news.

### Is it safe to install an APK from GitHub?
Releases are built by GitHub Actions directly from the public source code, signed with the same project key every time and published with a SHA-256 checksum. Android refuses to update an installed app with an APK signed by a different key, which protects you from tampered updates.

### Which Android versions are supported?
Android 4.0 (API 14) to Android 16 (API 36). Every change is smoke-tested on emulators from API 16 to 36.

### Why is it so small?
No libraries, no AndroidX, UI drawn in code, aggressive shrinking. See [Architecture](https://github.com/theomgdev/The_Key/blob/master/docs/ARCHITECTURE.md).

### Do I need the AI?
No. The app is complete without it. AI is off until you turn it on.

### Which AI provider should I pick?
For privacy, a local model (Ollama or LM Studio). For a free start, a provider with a free tier (e.g. Google AI Studio, Groq, some OpenRouter models). For the best results on complex planning, a larger model from any major provider. See [AI Setup](AI-Setup).

### Does the app sync between devices?
Not built-in, by design (no servers). Use Export / Import to move data. Sync through a folder you control may come later; share your ideas in Discussions.

### I missed a day. Did I lose my streak?
No. Streaks follow "never miss twice": one missed day pauses the streak. See [The Psychology](The-Psychology).

### What are fading tasks?
An **opt-in** feature: tasks you ignore slowly fade and then move to a graveyard you can review and restore. It keeps lists honest. It is off by default and nothing is deleted without passing through the graveyard.

### How do I back up my data?
Settings → Export. The app also keeps rotating local backups automatically.

### The AI says "secure connection failed" on my old phone.
Android 4.x–6 devices may not enable TLS 1.2 by default or may lack newer root certificates. Use a local model on your network, or a newer device for cloud providers. Details in [AI Setup](AI-Setup#troubleshooting).

### Can I use it in another language?
English and Turkish today. Help us add yours: [Translating](Translating).

### Is The Key affiliated with Jim Rohn?
No. The app is inspired by his published teachings and credits him; it is not affiliated with or endorsed by Jim Rohn International.

### I found a bug / have an idea.
Bugs: [open an issue](https://github.com/theomgdev/The_Key/issues/new/choose). Ideas and questions: [Discussions](https://github.com/theomgdev/The_Key/discussions).
