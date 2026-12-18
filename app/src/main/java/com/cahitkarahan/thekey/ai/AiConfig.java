package com.cahitkarahan.thekey.ai;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Settings for one AI endpoint. Empty protocol / baseUrl / model fall back to the preset
 * named by providerId. {@link #toJson()} never contains the API key: store it separately.
 */
public final class AiConfig {
    public String providerId, protocol, baseUrl, apiKey, model;
    public double temperature = 0.4;
    public int maxTokens = 1500;
    public int timeoutMs = 60000;

    /** New config pre-filled from a preset (key left empty). */
    public static AiConfig forProvider(AiProvider p) {
        AiConfig c = new AiConfig();
        if (p != null) {
            c.providerId = p.id; c.protocol = p.protocol; c.baseUrl = p.baseUrl; c.model = p.defaultModel;
        }
        return c;
    }

    /** Serializes everything except {@link #apiKey}. */
    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            put(o, "providerId", providerId);
            put(o, "protocol", protocol);
            put(o, "baseUrl", baseUrl);
            put(o, "model", model);
            o.put("temperature", temperature);
            o.put("maxTokens", maxTokens);
            o.put("timeoutMs", timeoutMs);
        } catch (JSONException ignored) { }
        return o;
    }

    /** Reads what {@link #toJson()} wrote; missing fields keep their defaults. apiKey stays null. */
    public static AiConfig fromJson(JSONObject o) {
        AiConfig c = new AiConfig();
        if (o == null) return c;
        c.providerId = str(o, "providerId");
        c.protocol = str(o, "protocol");
        c.baseUrl = str(o, "baseUrl");
        c.model = str(o, "model");
        if (o.has("temperature")) c.temperature = o.optDouble("temperature", c.temperature);
        if (o.has("maxTokens")) c.maxTokens = o.optInt("maxTokens", c.maxTokens);
        if (o.has("timeoutMs")) c.timeoutMs = o.optInt("timeoutMs", c.timeoutMs);
        return c;
    }

    private static void put(JSONObject o, String k, String v) throws JSONException {
        if (v != null) o.put(k, v);
    }

    private static String str(JSONObject o, String k) {
        return o.has(k) && !o.isNull(k) ? o.optString(k) : null;
    }

    /** Never prints the key. */
    @Override public String toString() { return toJson().toString(); }
}
