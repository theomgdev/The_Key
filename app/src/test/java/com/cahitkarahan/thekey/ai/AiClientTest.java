package com.cahitkarahan.thekey.ai;


import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/** Transport tests against a local mock server speaking each protocol. */
public class AiClientTest {
    private MiniHttp server;
    private String root;

    /** What the mock answers next, and what it saw last. */
    private volatile int status = 200;
    private volatile String contentType = "application/json";
    private volatile String[] chunks = {"{}"};
    private volatile long chunkDelayMs = 0;
    private volatile String lastPath, lastQuery, lastMethod, lastBody;
    private volatile MiniHttp.Headers lastHeaders;
    private final List<String> paths = new ArrayList<String>();

    @Before public void start() throws IOException {
        server = new MiniHttp(new MiniHttp.Handler() {
            @Override public void handle(MiniHttp.Exchange ex) throws IOException {
                lastPath = ex.getRequestURI().getPath();
                lastQuery = ex.getRequestURI().getQuery();
                lastMethod = ex.getRequestMethod();
                lastHeaders = ex.getRequestHeaders();
                lastBody = read(ex.getRequestBody());
                synchronized (paths) { paths.add(ex.getRequestURI().toString()); }
                ex.setResponseHeader("Content-Type", contentType);
                String[] cs = nextChunks(ex);
                ex.sendResponseHeaders(status);
                OutputStream os = ex.getResponseBody();
                try {
                    for (String c : cs) {
                        os.write(c.getBytes("UTF-8"));
                        os.flush();
                        if (chunkDelayMs > 0) Thread.sleep(chunkDelayMs);
                    }
                } catch (Exception ignored) {
                }
            }
        });
        root = "http://127.0.0.1:" + server.port();
    }

    /** Hook for paged list tests. */
    private volatile PageHook pageHook;
    interface PageHook { String[] answer(MiniHttp.Exchange ex); }

    private String[] nextChunks(MiniHttp.Exchange ex) {
        PageHook h = pageHook;
        if (h != null) return h.answer(ex);
        return chunks;
    }

    @After public void stop() { server.stop(); }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        return bo.toString("UTF-8");
    }

    private AiConfig cfg(String providerId, String proto, String base, String key, String model) {
        AiConfig c = new AiConfig();
        c.providerId = providerId; c.protocol = proto; c.baseUrl = base; c.apiKey = key; c.model = model;
        c.timeoutMs = 5000;
        return c;
    }

    private static List<AiMessage> conv() {
        return Arrays.asList(
                new AiMessage("system", "Be brief."),
                new AiMessage("user", "Hi"),
                new AiMessage("assistant", "Hello!"),
                new AiMessage("system", "Answer in JSON."),
                new AiMessage("user", "Plan my day"));
    }

    private static final class Collect implements AiStream {
        final List<String> got = new ArrayList<String>();
        @Override public void onDelta(String chunk) { got.add(chunk); }
    }

    private static String sse(String... datas) {
        StringBuilder sb = new StringBuilder();
        for (String d : datas) sb.append(d.startsWith("event:") || d.startsWith(":") ? d + "\n" : "data: " + d + "\n\n");
        return sb.toString();
    }

    // ---------------------------------------------------------------- OpenAI

    @Test public void openAiNonStream() throws Exception {
        chunks = new String[]{"{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"{\\\"a\\\":1}\"}}]}"};
        AiConfig c = cfg("openai", "openai", root + "/v1/", "sk-test", "gpt-4o-mini");
        String out = AiClient.chat(c, conv(), true, null, null);
        assertEquals("{\"a\":1}", out);
        assertEquals("/v1/chat/completions", lastPath);
        assertEquals("POST", lastMethod);
        assertEquals("Bearer sk-test", lastHeaders.getFirst("Authorization"));
        JSONObject b = new JSONObject(lastBody);
        assertEquals("gpt-4o-mini", b.getString("model"));
        assertEquals(1500, b.getInt("max_tokens"));
        assertEquals(0.4, b.getDouble("temperature"), 1e-9);
        assertEquals("json_object", b.getJSONObject("response_format").getString("type"));
        assertFalse(b.has("stream"));
        assertEquals(5, b.getJSONArray("messages").length());
        assertEquals("system", b.getJSONArray("messages").getJSONObject(0).getString("role"));
    }

    @Test public void openAiReasoningModelUsesMaxCompletionTokens() throws Exception {
        chunks = new String[]{"{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}"};
        AiClient.chat(cfg("openai", null, root + "/v1", "k", "o4-mini"), conv(), false, null, null);
        JSONObject b = new JSONObject(lastBody);
        assertTrue(b.has("max_completion_tokens"));
        assertFalse(b.has("max_tokens"));
        assertFalse(b.has("temperature"));
        AiClient.chat(cfg("openai", null, root + "/v1", "k", "gpt-6-luna"), conv(), false, null, null);
        assertTrue(new JSONObject(lastBody).has("max_completion_tokens"));
    }

    @Test public void compatibleServerNoKeyNoResponseFormat() throws Exception {
        chunks = new String[]{"{\"choices\":[{\"message\":{\"content\":\"hey\"}}]}"};
        AiConfig c = cfg("ollama", null, root + "/v1", "", "llama3.2");
        assertEquals("hey", AiClient.chat(c, conv(), true, null, null));
        assertNull(lastHeaders.getFirst("Authorization"));
        assertFalse(new JSONObject(lastBody).has("response_format"));
    }

    @Test public void openRouterHeaders() throws Exception {
        chunks = new String[]{"{\"choices\":[{\"message\":{\"content\":\"x\"}}]}"};
        AiClient.chat(cfg("openrouter", null, root + "/api/v1", "or-key", null), conv(), false, null, null);
        assertEquals("/api/v1/chat/completions", lastPath);
        assertEquals("https://github.com/theomgdev/The_Key", lastHeaders.getFirst("HTTP-Referer"));
        assertEquals("The Key", lastHeaders.getFirst("X-Title"));
        assertEquals("openrouter/auto", new JSONObject(lastBody).getString("model")); // preset default
    }

    @Test public void openAiStream() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{
                ": OPENROUTER PROCESSING\n\n",
                sse("{\"choices\":[{\"delta\":{\"role\":\"assistant\"}}]}"),
                sse("{\"choices\":[{\"delta\":{\"content\":\"Hel\"}}]}"),
                sse("{\"choices\":[{\"delta\":{\"content\":\"lo ü\"}}]}", "{\"choices\":[{\"delta\":{\"content\":null}}]}"),
                sse("[DONE]"),
        };
        Collect col = new Collect();
        String out = AiClient.chat(cfg("openai", "openai", root + "/v1", "k", "gpt-4o-mini"), conv(), false, col, new AiCancel());
        assertEquals("Hello ü", out);
        assertEquals(Arrays.asList("Hel", "lo ü"), col.got);
        assertTrue(new JSONObject(lastBody).getBoolean("stream"));
        assertEquals("text/event-stream", lastHeaders.getFirst("Accept"));
    }

    @Test public void streamRequestAnsweredWithPlainJson() throws Exception {
        chunks = new String[]{"{\"choices\":[{\"message\":{\"content\":\"whole\"}}]}"};
        Collect col = new Collect();
        assertEquals("whole", AiClient.chat(cfg("custom", null, root + "/v1", "", "m"), conv(), false, col, null));
        assertEquals(Arrays.asList("whole"), col.got);
    }

    @Test public void midStreamErrorThrows() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{sse("{\"choices\":[{\"delta\":{\"content\":\"a\"}}]}"),
                sse("{\"error\":{\"code\":429,\"message\":\"Provider limit\"}}")};
        try {
            AiClient.chat(cfg("openrouter", null, root, "k", "m"), conv(), false, new Collect(), null);
            fail();
        } catch (AiException e) {
            assertEquals(429, e.httpCode);
            assertTrue(e.getMessage().contains("Provider limit"));
        }
    }

    @Test public void error401IsFriendlyAndHidesKey() throws Exception {
        status = 401;
        chunks = new String[]{"{\"error\":{\"message\":\"Incorrect API key provided: sk-secret-123. Find yours at ...\",\"type\":\"invalid_request_error\"}}"};
        try {
            AiClient.chat(cfg("openai", null, root + "/v1", "sk-secret-123", "gpt-4o-mini"), conv(), false, null, null);
            fail();
        } catch (AiException e) {
            assertEquals(401, e.httpCode);
            assertTrue(e.getMessage(), e.getMessage().startsWith("The API key was rejected"));
            assertTrue(e.getMessage().contains("Incorrect API key"));
            assertFalse(e.getMessage().contains("sk-secret-123"));
        }
    }

    @Test public void error429AndLongDetailTruncated() throws Exception {
        status = 429;
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 100; i++) big.append("quota ");
        chunks = new String[]{"{\"message\":\"" + big + "\"}"};
        try {
            AiClient.chat(cfg("mistral", null, root, "k", "m"), conv(), false, null, null);
            fail();
        } catch (AiException e) {
            assertEquals(429, e.httpCode);
            assertTrue(e.getMessage().startsWith("Rate limited or out of credit"));
            assertTrue(e.detail.length() <= 200);
        }
    }

    @Test public void missingKeyAndModel() {
        try {
            AiClient.chat(cfg("openai", null, root, "", "gpt-4o-mini"), conv(), false, null, null);
            fail();
        } catch (AiException e) { assertEquals(AiException.NO_KEY, e.httpCode); }
        try {
            AiClient.chat(cfg("lmstudio", null, root, "", ""), conv(), false, null, null);
            fail();
        } catch (AiException e) { assertEquals(AiException.NO_MODEL, e.httpCode); }
    }

    @Test public void connectionRefusedIsNetworkError() throws Exception {
        ServerSocket ss = new ServerSocket(0);
        int port = ss.getLocalPort();
        ss.close();
        try {
            AiClient.chat(cfg("ollama", null, "http://127.0.0.1:" + port + "/v1", "", "x"), conv(), false, null, null);
            fail();
        } catch (AiException e) {
            assertEquals(AiException.NETWORK, e.httpCode);
            assertTrue(e.getMessage().startsWith("No connection"));
        }
    }

    @Test public void cancelStopsStream() throws Exception {
        contentType = "text/event-stream";
        chunkDelayMs = 300;
        String[] cs = new String[20];
        for (int i = 0; i < cs.length; i++) cs[i] = sse("{\"choices\":[{\"delta\":{\"content\":\"x\"}}]}");
        chunks = cs;
        final AiCancel cancel = new AiCancel();
        final List<String> got = new ArrayList<String>();
        long t0 = System.currentTimeMillis();
        try {
            AiClient.chat(cfg("custom", null, root, "", "m"), conv(), false, new AiStream() {
                @Override public void onDelta(String chunk) { got.add(chunk); cancel.cancel(); }
            }, cancel);
            fail();
        } catch (AiException e) {
            assertEquals(AiException.CANCELLED, e.httpCode);
        }
        assertEquals(1, got.size());
        assertTrue(System.currentTimeMillis() - t0 < 3000);
    }

    @Test public void cancelBeforeStart() {
        AiCancel cancel = new AiCancel();
        cancel.cancel();
        try {
            AiClient.chat(cfg("custom", null, root, "", "m"), conv(), false, null, cancel);
            fail();
        } catch (AiException e) { assertEquals(AiException.CANCELLED, e.httpCode); }
    }

    // ---------------------------------------------------------------- Anthropic

    @Test public void anthropicNonStreamSystemHandling() throws Exception {
        chunks = new String[]{"{\"content\":[{\"type\":\"thinking\",\"thinking\":\"hm\"},{\"type\":\"text\",\"text\":\"Part 1 \"},{\"type\":\"text\",\"text\":\"Part 2\"}]}"};
        String out = AiClient.chat(cfg("anthropic", null, root + "/v1", "ant-key", null), conv(), true, null, null);
        assertEquals("Part 1 Part 2", out);
        assertEquals("/v1/messages", lastPath);
        assertEquals("ant-key", lastHeaders.getFirst("x-api-key"));
        assertEquals("2023-06-01", lastHeaders.getFirst("anthropic-version"));
        assertNull(lastHeaders.getFirst("Authorization"));
        JSONObject b = new JSONObject(lastBody);
        assertEquals(AiProvider.byId("anthropic").defaultModel, b.getString("model"));
        assertEquals("Be brief.\n\nAnswer in JSON.", b.getString("system"));
        JSONArray m = b.getJSONArray("messages");
        assertEquals(3, m.length());
        assertEquals("user", m.getJSONObject(0).getString("role"));
        assertEquals("assistant", m.getJSONObject(1).getString("role"));
        assertEquals("Plan my day", m.getJSONObject(2).getString("content"));
        assertEquals(1500, b.getInt("max_tokens"));
        assertFalse(b.has("stream"));
    }

    @Test public void anthropicMergesSameRoleTurns() throws Exception {
        chunks = new String[]{"{\"content\":[{\"type\":\"text\",\"text\":\"ok\"}]}"};
        AiClient.chat(cfg("anthropic", null, root, "k", "claude-x"),
                Arrays.asList(new AiMessage("user", "a"), new AiMessage("user", "b")), false, null, null);
        JSONArray m = new JSONObject(lastBody).getJSONArray("messages");
        assertEquals(1, m.length());
        assertEquals("a\n\nb", m.getJSONObject(0).getString("content"));
        assertFalse(new JSONObject(lastBody).has("system"));
    }

    @Test public void anthropicStream() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{
                "event: message_start\n" + sse("{\"type\":\"message_start\",\"message\":{\"id\":\"m\"}}"),
                "event: content_block_start\n" + sse("{\"type\":\"content_block_start\",\"index\":0,\"content_block\":{\"type\":\"text\",\"text\":\"\"}}"),
                "event: ping\n" + sse("{\"type\":\"ping\"}"),
                "event: content_block_delta\n" + sse("{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"Hi \"}}"),
                "event: content_block_delta\n" + sse("{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"input_json_delta\",\"partial_json\":\"{\"}}"),
                "event: content_block_delta\n" + sse("{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"there\"}}"),
                "event: message_stop\n" + sse("{\"type\":\"message_stop\"}"),
        };
        Collect col = new Collect();
        String out = AiClient.chat(cfg("anthropic", "anthropic", root + "/v1", "k", "claude-sonnet-4-5"), conv(), false, col, null);
        assertEquals("Hi there", out);
        assertEquals(Arrays.asList("Hi ", "there"), col.got);
        assertTrue(new JSONObject(lastBody).getBoolean("stream"));
    }

    @Test public void anthropicStreamErrorEvent() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{
                "event: content_block_delta\n" + sse("{\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"a\"}}"),
                "event: error\n" + sse("{\"type\":\"error\",\"error\":{\"type\":\"overloaded_error\",\"message\":\"Overloaded\"}}"),
        };
        try {
            AiClient.chat(cfg("anthropic", null, root, "k", "c"), conv(), false, new Collect(), null);
            fail();
        } catch (AiException e) {
            assertEquals(529, e.httpCode);
            assertTrue(e.getMessage().contains("Overloaded"));
        }
    }

    // ---------------------------------------------------------------- Gemini

    @Test public void geminiNonStreamRoleMapping() throws Exception {
        chunks = new String[]{"{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"text\":\"thinking...\",\"thought\":true},{\"text\":\"[1,\"},{\"text\":\"2]\"}]}}]}"};
        String out = AiClient.chat(cfg("gemini", null, root + "/v1beta", "g-key", "gemini-2.5-flash"), conv(), true, null, null);
        assertEquals("[1,2]", out);
        assertEquals("/v1beta/models/gemini-2.5-flash:generateContent", lastPath);
        assertEquals("g-key", lastHeaders.getFirst("x-goog-api-key"));
        assertNull(lastQuery);
        JSONObject b = new JSONObject(lastBody);
        assertEquals("Be brief.\n\nAnswer in JSON.",
                b.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text"));
        JSONArray cs = b.getJSONArray("contents");
        assertEquals(3, cs.length());
        assertEquals("user", cs.getJSONObject(0).getString("role"));
        assertEquals("model", cs.getJSONObject(1).getString("role"));
        assertEquals("Hello!", cs.getJSONObject(1).getJSONArray("parts").getJSONObject(0).getString("text"));
        JSONObject g = b.getJSONObject("generationConfig");
        assertEquals("application/json", g.getString("responseMimeType"));
        assertEquals(1500, g.getInt("maxOutputTokens"));
        assertEquals(0, g.getJSONObject("thinkingConfig").getInt("thinkingBudget"));
    }

    @Test public void geminiStripsModelsPrefixAndNoJsonMime() throws Exception {
        chunks = new String[]{"{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"ok\"}]}}]}"};
        AiClient.chat(cfg("gemini", null, root, "k", "models/gemini-2.5-pro"), conv(), false, null, null);
        assertEquals("/models/gemini-2.5-pro:generateContent", lastPath);
        JSONObject g = new JSONObject(lastBody).getJSONObject("generationConfig");
        assertFalse(g.has("responseMimeType"));
        assertFalse(g.has("thinkingConfig"));
        // Gemini 3 and later think by default: leave room so the answer is not cut off.
        AiClient.chat(cfg("gemini", null, root, "k", null), conv(), false, null, null);
        assertEquals("/models/" + AiProvider.byId("gemini").defaultModel + ":generateContent", lastPath);
        assertTrue(new JSONObject(lastBody).getJSONObject("generationConfig").getInt("maxOutputTokens") >= 8192);
    }

    @Test public void geminiBlocked() throws Exception {
        chunks = new String[]{"{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}"};
        try {
            AiClient.chat(cfg("gemini", null, root, "k", "gemini-2.5-flash"), conv(), false, null, null);
            fail();
        } catch (AiException e) { assertEquals(AiException.BLOCKED, e.httpCode); }
    }

    @Test public void geminiStream() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{
                "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Mer\"}]}}]}\r\n\r\n",
                sse("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"haba\"}]},\"finishReason\":\"STOP\"}],\"usageMetadata\":{}}"),
        };
        Collect col = new Collect();
        String out = AiClient.chat(cfg("gemini", null, root + "/v1beta/", "k", "gemini-2.5-flash"), conv(), false, col, null);
        assertEquals("Merhaba", out);
        assertEquals(Arrays.asList("Mer", "haba"), col.got);
        assertEquals("/v1beta/models/gemini-2.5-flash:streamGenerateContent", lastPath);
        assertEquals("alt=sse", lastQuery);
    }

    @Test public void geminiErrorArrayBody() throws Exception {
        status = 400;
        chunks = new String[]{"[{\"error\":{\"code\":400,\"message\":\"API key not valid. Please pass a valid API key.\"}}]"};
        try {
            AiClient.chat(cfg("gemini", null, root, "k", "gemini-2.5-flash"), conv(), false, null, null);
            fail();
        } catch (AiException e) {
            assertEquals(400, e.httpCode);
            assertEquals("API key not valid. Please pass a valid API key.", e.detail);
        }
    }

    // ---------------------------------------------------------------- listModels

    @Test public void listModelsOpenAi() throws Exception {
        chunks = new String[]{"{\"object\":\"list\",\"data\":[{\"id\":\"gpt-4o\"},{\"id\":\"babbage-002\"},{\"id\":\"gpt-4o-mini\"}]}"};
        List<String> ms = AiClient.listModels(cfg("openai", null, root + "/v1/", "k", null));
        assertEquals(Arrays.asList("babbage-002", "gpt-4o", "gpt-4o-mini"), ms);
        assertEquals("/v1/models", lastPath);
        assertEquals("GET", lastMethod);
        assertEquals("Bearer k", lastHeaders.getFirst("Authorization"));
    }

    @Test public void listModelsAnthropicPaged() throws Exception {
        pageHook = new PageHook() {
            @Override public String[] answer(MiniHttp.Exchange ex) {
                String q = ex.getRequestURI().getQuery();
                if (q.contains("after_id=claude-b"))
                    return new String[]{"{\"data\":[{\"id\":\"claude-a\"}],\"has_more\":false,\"last_id\":\"claude-a\"}"};
                return new String[]{"{\"data\":[{\"id\":\"claude-c\"},{\"id\":\"claude-b\"}],\"has_more\":true,\"last_id\":\"claude-b\"}"};
            }
        };
        List<String> ms = AiClient.listModels(cfg("anthropic", null, root + "/v1", "k", null));
        assertEquals(Arrays.asList("claude-a", "claude-b", "claude-c"), ms);
        assertEquals("/v1/models", lastPath);
        assertEquals("k", lastHeaders.getFirst("x-api-key"));
        assertEquals("2023-06-01", lastHeaders.getFirst("anthropic-version"));
        assertEquals(2, paths.size());
    }

    @Test public void listModelsGemini() throws Exception {
        pageHook = new PageHook() {
            @Override public String[] answer(MiniHttp.Exchange ex) {
                if (ex.getRequestURI().getQuery().contains("pageToken=p2"))
                    return new String[]{"{\"models\":[{\"name\":\"models/gemini-2.0-flash\",\"supportedGenerationMethods\":[\"generateContent\"]}]}"};
                return new String[]{"{\"models\":["
                        + "{\"name\":\"models/gemini-2.5-flash\",\"supportedGenerationMethods\":[\"generateContent\",\"countTokens\"]},"
                        + "{\"name\":\"models/text-embedding-004\",\"supportedGenerationMethods\":[\"embedContent\"]}],"
                        + "\"nextPageToken\":\"p2\"}"};
            }
        };
        List<String> ms = AiClient.listModels(cfg("gemini", null, root + "/v1beta", "gk", null));
        assertEquals(Arrays.asList("gemini-2.0-flash", "gemini-2.5-flash"), ms);
        assertEquals("/v1beta/models", lastPath);
        assertEquals("gk", lastHeaders.getFirst("x-goog-api-key"));
    }

    @Test public void listModelsError() {
        status = 404;
        chunks = new String[]{"Not Found"};
        try {
            AiClient.listModels(cfg("perplexity", null, root, "k", null));
            fail();
        } catch (AiException e) {
            assertEquals(404, e.httpCode);
            assertEquals("Not Found", e.detail);
        }
    }

    // ---------------------------------------------------------------- extractJson & config

    @Test public void extractJson() {
        assertEquals("{\"a\":1}", AiClient.extractJson("{\"a\":1}"));
        assertEquals("{\"a\":[1,2]}", AiClient.extractJson("Sure! Here you go:\n```json\n{\"a\":[1,2]}\n```\nEnjoy."));
        assertEquals("[{\"t\":\"x}\"}]", AiClient.extractJson("Result [see below]: [{\"t\":\"x}\"}] done"));
        assertEquals("{\"q\":\"say \\\"hi\\\" {\"}", AiClient.extractJson("text {\"q\":\"say \\\"hi\\\" {\"} tail"));
        assertEquals("{\"b\":2}", AiClient.extractJson("```\nnot json {oops\n```\n then {\"b\":2}"));
        assertNull(AiClient.extractJson("no json here {broken"));
        assertNull(AiClient.extractJson("[not json] {neither}"));
        assertEquals("{\"n\":-1.5e3,\"ok\":true,\"x\":null,\"l\":[1,2,],}",
                AiClient.extractJson("x {\"n\":-1.5e3,\"ok\":true,\"x\":null,\"l\":[1,2,],}"));
        assertNull(AiClient.extractJson(null));
    }

    @Test public void configJsonExcludesKey() throws Exception {
        AiConfig c = AiConfig.forProvider(AiProvider.byId("groq"));
        c.apiKey = "gsk-secret";
        c.temperature = 0.9;
        c.maxTokens = 777;
        JSONObject o = c.toJson();
        assertFalse(o.has("apiKey"));
        assertFalse(o.toString().contains("gsk-secret"));
        assertFalse(c.toString().contains("gsk-secret"));
        AiConfig d = AiConfig.fromJson(new JSONObject(o.toString()));
        assertEquals("groq", d.providerId);
        assertEquals("openai", d.protocol);
        assertEquals("https://api.groq.com/openai/v1", d.baseUrl);
        assertEquals("llama-3.3-70b-versatile", d.model);
        assertEquals(0.9, d.temperature, 1e-9);
        assertEquals(777, d.maxTokens);
        assertEquals(60000, d.timeoutMs);
        assertNull(d.apiKey);
        assertEquals(0.4, AiConfig.fromJson(new JSONObject()).temperature, 1e-9);
    }

    // ---------------------------------------------------------------- robustness

    @Test public void streamClosedEarlyIsCutOffButKeepsWhatCame() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{sse("{\"choices\":[{\"delta\":{\"content\":\"Half an ans\"}}]}")};
        Collect col = new Collect();
        try {
            AiClient.chat(cfg("groq", null, root + "/v1", "k", "m"), conv(), false, col, null);
            fail();
        } catch (AiException e) {
            assertEquals(AiException.CUT_OFF, e.httpCode);
        }
        assertEquals(Arrays.asList("Half an ans"), col.got);
    }

    @Test public void finishReasonWithoutDoneIsComplete() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{sse("{\"choices\":[{\"delta\":{\"content\":\"ok\"},\"finish_reason\":null}]}"),
                sse("{\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}")};
        assertEquals("ok", AiClient.chat(cfg("custom", null, root + "/v1", "", "m"), conv(), false, new Collect(), null));
    }

    @Test public void anthropicStreamWithoutStopIsCutOff() throws Exception {
        contentType = "text/event-stream";
        chunks = new String[]{"event: content_block_delta\n" + sse("{\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"a\"}}")};
        try {
            AiClient.chat(cfg("anthropic", null, root, "k", "c"), conv(), false, new Collect(), null);
            fail();
        } catch (AiException e) { assertEquals(AiException.CUT_OFF, e.httpCode); }
        // stop_reason in message_delta counts as the end even if message_stop is lost
        chunks = new String[]{"event: content_block_delta\n" + sse("{\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"a\"}}"),
                "event: message_delta\n" + sse("{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"end_turn\"}}")};
        assertEquals("a", AiClient.chat(cfg("anthropic", null, root, "k", "c"), conv(), false, new Collect(), null));
    }

    @Test public void hugeAnswerFailsCleanly() throws Exception {
        StringBuilder mb = new StringBuilder();
        for (int i = 0; i < 1024 * 64; i++) mb.append("xxxxxxxxxxxxxxxx");   // 1 MiB
        String[] cs = new String[10];
        cs[0] = "{\"choices\":[{\"message\":{\"content\":\"";
        for (int i = 1; i < cs.length; i++) cs[i] = mb.toString();
        chunks = cs;
        try {
            AiClient.chat(cfg("custom", null, root + "/v1", "", "m"), conv(), false, null, null);
            fail();
        } catch (AiException e) {
            assertEquals(AiException.BAD_RESPONSE, e.httpCode);
        }
        contentType = "text/event-stream";                                   // one endless line
        try {
            AiClient.chat(cfg("custom", null, root + "/v1", "", "m"), conv(), false, new Collect(), null);
            fail();
        } catch (AiException e) {
            assertEquals(AiException.BAD_RESPONSE, e.httpCode);
        }
    }

    @Test public void badAddressesAreNotNetworkErrors() {
        String[] bad = {"localhost:11434/v1", "ftp://example.com/v1", "http://exa mple.com/v1", "https://"};
        for (String b : bad) {
            try {
                AiClient.chat(cfg("custom", null, b, "", "m"), conv(), false, null, null);
                fail(b);
            } catch (AiException e) {
                assertTrue(b + " -> " + e.httpCode, e.httpCode == AiException.BAD_URL || e.httpCode == AiException.NETWORK);
            }
        }
        try {
            AiClient.chat(cfg("custom", null, "localhost:11434/v1", "", "m"), conv(), false, null, null);
            fail();
        } catch (AiException e) {
            assertEquals(AiException.BAD_URL, e.httpCode);
            assertEquals("Invalid server address", e.getMessage());
        }
    }

    @Test public void pastedFullEndpointStillWorks() throws Exception {
        chunks = new String[]{"{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}"};
        AiClient.chat(cfg("custom", null, root + "/v1/chat/completions/", "", "m"), conv(), false, null, null);
        assertEquals("/v1/chat/completions", lastPath);
        chunks = new String[]{"{\"content\":[{\"type\":\"text\",\"text\":\"ok\"}]}"};
        AiClient.chat(cfg("anthropic", null, root + "/v1/Messages", "k", "c"), conv(), false, null, null);
        assertEquals("/v1/messages", lastPath);
        assertEquals(root + "/v1", AiClient.base(cfg("custom", null, " " + root + "/v1/models// ", "", "m")));
    }

    @Test public void urlProblem() {
        assertEquals(0, AiClient.urlProblem(""));
        assertEquals(0, AiClient.urlProblem(null));
        assertEquals(0, AiClient.urlProblem("https://api.example.com/v1"));
        assertEquals(0, AiClient.urlProblem("HTTPS://API.example.com"));
        assertEquals(0, AiClient.urlProblem("http://localhost:11434/v1"));
        assertEquals(0, AiClient.urlProblem("http://192.168.1.20:1234/v1"));
        assertEquals(0, AiClient.urlProblem("http://10.0.2.2:11434/v1"));
        assertEquals(0, AiClient.urlProblem("http://172.20.0.5/v1"));
        assertEquals(0, AiClient.urlProblem("http://my-pc.local:11434/v1"));
        assertEquals(0, AiClient.urlProblem("http://[::1]:8080/v1"));
        assertEquals(AiClient.URL_CLEARTEXT, AiClient.urlProblem("http://api.example.com/v1"));
        assertEquals(AiClient.URL_CLEARTEXT, AiClient.urlProblem("http://172.32.0.1/v1"));
        assertEquals(AiClient.URL_CLEARTEXT, AiClient.urlProblem("http://8.8.8.8/v1"));
        assertEquals(AiClient.URL_INVALID, AiClient.urlProblem("api.example.com/v1"));
        assertEquals(AiClient.URL_INVALID, AiClient.urlProblem("localhost:11434"));
        assertEquals(AiClient.URL_INVALID, AiClient.urlProblem("https://"));
        assertEquals(AiClient.URL_INVALID, AiClient.urlProblem("https:///v1"));
        assertEquals(AiClient.URL_INVALID, AiClient.urlProblem("http://user@evil.com/v1"));
    }

    @Test public void catalog() {
        AiProvider[] all = AiProvider.all();
        assertEquals(13, all.length);
        for (AiProvider p : all) {
            assertSame(p, AiProvider.byId(p.id));
            assertTrue(p.protocol.equals("openai") || p.protocol.equals("anthropic") || p.protocol.equals("gemini"));
        }
        assertFalse(AiProvider.byId("ollama").needsKey);
        assertFalse(AiProvider.byId("lmstudio").needsKey);
        assertTrue(AiProvider.byId("openai").needsKey);
        assertNull(AiProvider.byId("nope"));
        all[0] = null;
        assertNotNull(AiProvider.all()[0]);
    }
}
