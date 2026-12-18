# AI Setup

The Key works fully without AI. If you want help making tasks S.M.A.R.T., breaking them down, sorting by any criterion or planning through chat, you can connect an AI provider **with your own key**.

## How it works (and what it costs)

- **Your key stays on your phone.** It is stored in the app's private storage, never exported, never logged, never sent anywhere except the provider you choose.
- **Requests go directly from your phone to the provider.** The Key has no server.
- **You pay the provider directly** (most cloud providers bill per use; several have free tiers). Local models are free.
- **Nothing changes without you.** The AI proposes changes; you approve or reject each one.
- **Only what's needed is sent**: the task(s) or goal(s) involved in the action you asked for. See [Privacy](Privacy).

## General steps

1. Create an API key on your provider's website (links below). Prefer a **dedicated key with a spending limit**.
2. In The Key: **Settings → AI → Provider**, choose the provider.
3. Paste the key. The **base URL** and a **default model** are pre-filled for presets; you can change the model.
4. Tap **Test connection**.
5. Use AI from the ✨ button on a task, goal, list or the AI tab.

> **Model names change often.** The models below are examples that were current when this page was written. If one stops working, pick a current one from the provider's model list (many presets can load the list for you).

## Providers

### OpenAI

| | |
|---|---|
| Get a key | https://platform.openai.com/api-keys |
| Base URL | `https://api.openai.com/v1` |
| Example model | a small, inexpensive model from https://developers.openai.com/api/docs/models (for example `gpt-6-luna`) |
| Notes | Requires billing to be set up on the OpenAI platform. |

### Anthropic Claude

| | |
|---|---|
| Get a key | https://console.anthropic.com/ (Settings → API keys) |
| Base URL | `https://api.anthropic.com/v1` (Messages API; the app sends the `x-api-key` and `anthropic-version` headers for you) |
| Example model | `claude-haiku-5-5` (fast and inexpensive) or `claude-sonnet-5-5` |
| Notes | Uses Anthropic's own API format; choose the **Anthropic** preset rather than "OpenAI-compatible". |

### Google Gemini

| | |
|---|---|
| Get a key | https://aistudio.google.com/apikey |
| Base URL | `https://generativelanguage.googleapis.com/v1beta` (the **Gemini** preset uses Google's native API). Alternatively, use **Custom (OpenAI-compatible)** with `https://generativelanguage.googleapis.com/v1beta/openai/`. |
| Example model | a current Flash model, for example `gemini-3.8-flash` |
| Notes | Google AI Studio offers a free tier with rate limits; check Google's terms on how free-tier data may be used. |

### OpenRouter

| | |
|---|---|
| Get a key | https://openrouter.ai/keys |
| Base URL | `https://openrouter.ai/api/v1` |
| Example model | `openrouter/auto` (lets OpenRouter pick), or any `provider/model` id from https://openrouter.ai/models |
| Notes | One key for many providers and models, including some free ones. |

### Groq

| | |
|---|---|
| Get a key | https://console.groq.com/keys |
| Base URL | `https://api.groq.com/openai/v1` |
| Example model | any chat model listed at https://console.groq.com/docs/models |
| Notes | Very fast responses; generous free tier with rate limits. |

### Mistral

| | |
|---|---|
| Get a key | https://console.mistral.ai/api-keys |
| Base URL | `https://api.mistral.ai/v1` |
| Example model | `mistral-small-latest` |
| Notes | European provider. |

### DeepSeek

| | |
|---|---|
| Get a key | https://platform.deepseek.com/api_keys |
| Base URL | `https://api.deepseek.com` (`https://api.deepseek.com/v1` also works) |
| Example model | `deepseek-flash` |
| Notes | Inexpensive. |

### xAI (Grok)

| | |
|---|---|
| Get a key | https://console.x.ai/ |
| Base URL | `https://api.x.ai/v1` |
| Example model | a current Grok model from https://docs.x.ai/ (for example `grok-4.5`) |

### Together AI

| | |
|---|---|
| Get a key | https://api.together.ai/settings/api-keys |
| Base URL | `https://api.together.xyz/v1` |
| Example model | any chat model from https://www.together.ai/models |
| Notes | Many open-weight models. |

### Perplexity

| | |
|---|---|
| Get a key | https://www.perplexity.ai/settings/api |
| Base URL | `https://api.perplexity.ai` |
| Example model | `sonar` |
| Notes | Answers can include web search results; useful for research-type tasks. |

### Ollama (local, free, private)

Run models on your own computer; nothing leaves your network.

1. Install Ollama from https://ollama.com and pull a model, e.g. `ollama pull <model>`.
2. Make Ollama listen on your network: set the environment variable `OLLAMA_HOST=0.0.0.0` and restart it.
3. Find your computer's local IP address (e.g. `192.168.1.20`). Phone and computer must be on the same Wi-Fi.
4. In The Key choose **Ollama** and set the base URL to `http://192.168.1.20:11434/v1`. No key needed.

### LM Studio (local, free, private)

1. Install LM Studio from https://lmstudio.ai and download a model.
2. Open the **Developer** tab, start the server and enable **Serve on Local Network**.
3. In The Key choose **LM Studio** and set the base URL to `http://<your-computer-ip>:1234/v1`. No key needed.

### Any OpenAI-compatible API

Choose **Custom (OpenAI-compatible)** and enter:

| Field | Example |
|---|---|
| Base URL | `https://your-provider.example/v1` (the part before `/chat/completions`) |
| API key | from your provider (leave empty if not required) |
| Model | the provider's model id |

This also works with self-hosted gateways (vLLM, LiteLLM, llama.cpp server, …).

## Troubleshooting

| Problem | Likely cause | Fix |
|---|---|---|
| 401 / "invalid key" | Wrong, revoked or expired key | Create a new key; check for spaces when pasting. |
| 404 / "model not found" | Model name changed or not available on your plan | Pick a current model from the provider's list. |
| 429 / "rate limit" | Free-tier or spending limit reached | Wait, or raise the limit with the provider. |
| Can't reach a local server | Server listens only on `localhost`, firewall, different Wi-Fi | See the Ollama / LM Studio steps; allow the port in your firewall. |
| "Secure connection failed" on Android 4.x–6 | Old devices may lack TLS 1.2 by default or newer root certificates | Update the device if possible, or use a local model over your own network. |
| Answers in the wrong language | Model ignores the hint | Try another model; larger models follow language instructions better. |

## Privacy reminder

Whatever you send to a cloud provider is governed by **their** privacy policy. If that matters for a task, use a local model. More: [Privacy](Privacy).
