package com.cahitkarahan.thekey.ai;

/**
 * Static catalog of AI provider presets. Users can still type any base URL / model, and
 * "Load models" asks the provider for its live list. Defaults are small, cheap models
 * (checked Dec 2026 for OpenAI, Anthropic, Gemini, Groq and xAI; the others use the
 * provider's own "latest" alias or are unverified).
 */
public final class AiProvider {
    public static final String OPENAI = "openai", ANTHROPIC = "anthropic", GEMINI = "gemini";

    public final String id, name, protocol, baseUrl, defaultModel, keyHint;
    public final boolean needsKey;

    private AiProvider(String id, String name, String protocol, String baseUrl,
                       String defaultModel, String keyHint, boolean needsKey) {
        this.id = id; this.name = name; this.protocol = protocol; this.baseUrl = baseUrl;
        this.defaultModel = defaultModel; this.keyHint = keyHint; this.needsKey = needsKey;
    }

    private static AiProvider p(String id, String name, String proto, String url, String model, String hint) {
        return new AiProvider(id, name, proto, url, model, hint, true);
    }

    private static final String LOCAL_HINT = " On a phone, replace localhost with your computer's IP address.";

    private static final AiProvider[] ALL = {
        p("openai", "OpenAI", OPENAI, "https://api.openai.com/v1", "gpt-6-luna",
                "platform.openai.com → API keys"),
        p("anthropic", "Anthropic (Claude)", ANTHROPIC, "https://api.anthropic.com/v1", "claude-haiku-5-5",
                "console.anthropic.com → API keys"),
        p("gemini", "Google Gemini", GEMINI, "https://generativelanguage.googleapis.com/v1beta", "gemini-3.5-flash-lite",
                "aistudio.google.com → Get API key"),
        p("openrouter", "OpenRouter", OPENAI, "https://openrouter.ai/api/v1", "openrouter/auto",
                "openrouter.ai → Keys"),
        p("groq", "Groq", OPENAI, "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile",
                "console.groq.com → API keys"),
        p("mistral", "Mistral", OPENAI, "https://api.mistral.ai/v1", "mistral-small-latest",
                "console.mistral.ai → API keys"),
        p("deepseek", "DeepSeek", OPENAI, "https://api.deepseek.com/v1", "deepseek-chat",
                "platform.deepseek.com → API keys"),
        p("xai", "xAI (Grok)", OPENAI, "https://api.x.ai/v1", "grok-4.7",
                "console.x.ai → API keys"),
        p("together", "Together AI", OPENAI, "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo",
                "api.together.ai → Settings → API keys"),
        p("perplexity", "Perplexity", OPENAI, "https://api.perplexity.ai", "sonar",
                "perplexity.ai → Settings → API"),
        new AiProvider("ollama", "Ollama (local)", OPENAI, "http://localhost:11434/v1", "llama3.2",
                "No key needed. Runs on your own machine (ollama.com)." + LOCAL_HINT, false),
        new AiProvider("lmstudio", "LM Studio (local)", OPENAI, "http://localhost:1234/v1", "",
                "No key needed. Start the local server in LM Studio." + LOCAL_HINT, false),
        new AiProvider("custom", "Custom (OpenAI-compatible)", OPENAI, "", "",
                "Base URL ending in /v1 and a key from your provider (if it needs one).", false),
    };

    /** All presets, in display order. Returns a copy. */
    public static AiProvider[] all() { return ALL.clone(); }

    /** Preset with this id, or null. */
    public static AiProvider byId(String id) {
        if (id != null) for (AiProvider p : ALL) if (p.id.equals(id)) return p;
        return null;
    }

    @Override public String toString() { return name; }
}
