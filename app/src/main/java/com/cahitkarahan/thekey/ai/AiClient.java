package com.cahitkarahan.thekey.ai;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.net.ssl.SSLException;

/**
 * Blocking HTTP client for three wire protocols: OpenAI chat completions (and every
 * compatible server), Anthropic Messages and Google Gemini. Call from a background thread.
 * Plain HttpURLConnection + org.json, no other dependencies.
 */
public final class AiClient {
    private AiClient() { }

    private static final String UA = "TheKey";

    // ------------------------------------------------------------------ chat

    /**
     * Sends the conversation and returns the full assistant text. With a non-null
     * {@code stream} the reply is streamed (SSE) and each piece goes to
     * {@link AiStream#onDelta}; the full text is still returned. {@code wantJson} asks for a
     * JSON reply where the protocol has a switch for it (OpenAI itself, Gemini); always
     * run the result through {@link #extractJson} anyway.
     */
    public static String chat(AiConfig c, List<AiMessage> messages, boolean wantJson,
                              AiStream stream, AiCancel cancel) throws AiException {
        String proto = protocol(c), key = key(c), model = model(c);
        if (model.length() == 0) throw new AiException(AiException.NO_MODEL, AiException.headline(AiException.NO_MODEL), null);
        if (key.length() == 0 && needsKey(c, proto))
            throw new AiException(AiException.NO_KEY, AiException.headline(AiException.NO_KEY), null);
        boolean sse = stream != null;
        List<AiMessage> msgs = merge(messages);
        StringBuilder system = new StringBuilder();
        String url;
        List<String> h = new ArrayList<String>();
        JSONObject body = new JSONObject();
        try {
            if (AiProvider.ANTHROPIC.equals(proto)) {
                url = base(c) + "/messages";
                anthropicHeaders(h, key);
                JSONArray arr = new JSONArray();
                for (AiMessage m : msgs) {
                    if (AiMessage.SYSTEM.equals(m.role)) { addSys(system, m.text); continue; }
                    arr.put(new JSONObject().put("role", m.role).put("content", m.text));
                }
                body.put("model", model).put("max_tokens", c.maxTokens).put("temperature", c.temperature);
                if (system.length() > 0) body.put("system", system.toString());
                body.put("messages", arr);
                if (sse) body.put("stream", true);
            } else if (AiProvider.GEMINI.equals(proto)) {
                String m = model.startsWith("models/") ? model.substring(7) : model;
                url = base(c) + "/models/" + enc(m) + (sse ? ":streamGenerateContent?alt=sse" : ":generateContent");
                h.add("x-goog-api-key"); h.add(key);
                JSONArray arr = new JSONArray();
                for (AiMessage x : msgs) {
                    if (AiMessage.SYSTEM.equals(x.role)) { addSys(system, x.text); continue; }
                    arr.put(new JSONObject().put("role", AiMessage.ASSISTANT.equals(x.role) ? "model" : "user")
                            .put("parts", parts(x.text)));
                }
                if (system.length() > 0) body.put("systemInstruction", new JSONObject().put("parts", parts(system.toString())));
                body.put("contents", arr);
                // Gemini 3 and later think by default and the thinking counts against maxOutputTokens.
                int maxOut = m.matches("^gemini-([3-9]|\\d\\d).*") ? Math.max(c.maxTokens, 8192) : c.maxTokens;
                JSONObject gen = new JSONObject().put("temperature", c.temperature).put("maxOutputTokens", maxOut);
                if (wantJson) gen.put("responseMimeType", "application/json");
                // 2.5 Flash "thinks" by default and the thinking eats maxOutputTokens; off is fine for to-do work.
                if (m.startsWith("gemini-2.5-flash"))
                    gen.put("thinkingConfig", new JSONObject().put("thinkingBudget", 0));
                body.put("generationConfig", gen);
            } else {
                url = base(c) + "/chat/completions";
                if (key.length() > 0) { h.add("Authorization"); h.add("Bearer " + key); }
                if ("openrouter".equals(c.providerId)) {
                    h.add("HTTP-Referer"); h.add("https://github.com/theomgdev/The_Key");
                    h.add("X-Title"); h.add("The Key");
                }
                JSONArray arr = new JSONArray();
                for (AiMessage m : msgs) arr.put(new JSONObject().put("role", m.role).put("content", m.text));
                body.put("model", model).put("messages", arr);
                boolean isOpenAi = "openai".equals(c.providerId);
                // OpenAI reasoning models (o-series, gpt-5 and later) reject temperature and max_tokens.
                if (isOpenAi && (model.matches("^o\\d.*") || model.matches("^gpt-([5-9]|\\d\\d).*"))) {
                    // hidden reasoning tokens count against this limit; leave room for the answer
                    body.put("max_completion_tokens", Math.max(c.maxTokens, 8000));
                } else {
                    body.put("temperature", c.temperature).put("max_tokens", c.maxTokens);
                }
                if (wantJson && isOpenAi) body.put("response_format", new JSONObject().put("type", "json_object"));
                if (sse) body.put("stream", true);
            }
        } catch (JSONException e) {
            throw bad(e);
        }
        if (sse) { h.add("Accept"); h.add("text/event-stream"); }

        HttpURLConnection conn = send(c, url, "POST", body.toString(), h, cancel, key);
        try {
            String type = conn.getContentType();
            if (sse && type != null && type.contains("event-stream")) return readSse(proto, conn, stream, cancel, key);
            // Non-stream answer (also when a server ignored "stream": true).
            String text = fullText(proto, new JSONObject(readAll(in(conn))), key);
            if (sse && text.length() > 0) stream.onDelta(text);
            return text;
        } catch (IOException e) {
            throw net(e, cancel);
        } catch (JSONException e) {
            throw bad(e);
        } finally {
            close(conn, cancel);
        }
    }

    private static void addSys(StringBuilder sb, String t) {
        if (t.length() == 0) return;
        if (sb.length() > 0) sb.append("\n\n");
        sb.append(t);
    }

    private static JSONArray parts(String text) throws JSONException {
        return new JSONArray().put(new JSONObject().put("text", text));
    }

    /** Joins consecutive turns of the same role (Anthropic and Gemini want alternation). */
    private static List<AiMessage> merge(List<AiMessage> in) {
        List<AiMessage> out = new ArrayList<AiMessage>();
        if (in == null) return out;
        for (AiMessage m : in) {
            if (m == null) continue;
            int n = out.size();
            if (n > 0 && out.get(n - 1).role.equals(m.role) && !AiMessage.SYSTEM.equals(m.role)) {
                out.set(n - 1, new AiMessage(m.role, out.get(n - 1).text + "\n\n" + m.text));
            } else out.add(m);
        }
        return out;
    }

    /** Text of a complete (non-stream) reply. */
    private static String fullText(String proto, JSONObject r, String key) throws AiException, JSONException {
        if (r.has("error") && !r.isNull("error")) throw streamError(r, key);
        StringBuilder sb = new StringBuilder();
        if (AiProvider.ANTHROPIC.equals(proto)) {
            JSONArray a = r.optJSONArray("content");
            if (a == null) throw bad(null);
            for (int i = 0; i < a.length(); i++) {
                JSONObject b = a.optJSONObject(i);
                if (b != null && "text".equals(b.optString("type"))) sb.append(b.optString("text"));
            }
        } else if (AiProvider.GEMINI.equals(proto)) {
            if (!geminiText(r, sb)) {
                JSONObject fb = r.optJSONObject("promptFeedback");
                if (fb != null && fb.has("blockReason"))
                    throw new AiException(AiException.BLOCKED, AiException.headline(AiException.BLOCKED), fb.optString("blockReason"));
                if (r.optJSONArray("candidates") == null) throw bad(null);
            }
        } else {
            JSONArray ch = r.optJSONArray("choices");
            JSONObject msg = ch == null ? null : ch.optJSONObject(0);
            msg = msg == null ? null : msg.optJSONObject("message");
            if (msg == null) throw bad(null);
            String t = str(msg, "content");
            if (t != null) sb.append(t);
        }
        return sb.toString();
    }

    /** Appends candidates[0].content.parts[].text (skipping thoughts); false if no candidate. */
    private static boolean geminiText(JSONObject r, StringBuilder sb) {
        JSONArray cands = r.optJSONArray("candidates");
        JSONObject c0 = cands == null ? null : cands.optJSONObject(0);
        if (c0 == null) return false;
        JSONObject content = c0.optJSONObject("content");
        JSONArray ps = content == null ? null : content.optJSONArray("parts");
        if (ps != null) for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p != null && !p.optBoolean("thought") && p.has("text")) sb.append(p.optString("text"));
        }
        return true;
    }

    // ------------------------------------------------------------------ SSE

    private static String readSse(String proto, HttpURLConnection conn, AiStream stream,
                                  AiCancel cancel, String key) throws IOException, AiException {
        BufferedReader in = new BufferedReader(new InputStreamReader(in(conn), "UTF-8"));
        try {
            return readSse(proto, in, stream, cancel, key);
        } finally {
            try { in.close(); } catch (IOException ignored) { }
        }
    }

    private static String readSse(String proto, BufferedReader in, AiStream stream,
                                  AiCancel cancel, String key) throws IOException, AiException {
        StringBuilder full = new StringBuilder(), data = new StringBuilder();
        boolean[] ended = {false};
        String line;
        while (true) {
            if (cancel != null && cancel.cancelled) throw cancelled();
            line = in.readLine();
            if (line == null || line.length() == 0) {           // end of one event
                if (data.length() > 0 && event(proto, data.toString(), full, stream, key, ended)) { ended[0] = true; break; }
                data.setLength(0);
                if (line == null) break;
            } else if (line.startsWith("data:")) {
                if (data.length() > 0) data.append('\n');
                data.append(line.substring(line.startsWith("data: ") ? 6 : 5));
            } // "event:", "id:", ": comment" lines: the JSON "type" field is enough
        }
        if (cancel != null && cancel.cancelled) throw cancelled();
        // The connection closed before the provider said it was done: show what came, but say it is incomplete.
        if (!ended[0]) throw new AiException(AiException.CUT_OFF, AiException.headline(AiException.CUT_OFF), null);
        return full.toString();
    }

    /**
     * Handles one SSE data payload. Returns true when the stream is finished; sets ended[0]
     * once the provider has said the answer is complete (a finish reason), even if more follows.
     */
    private static boolean event(String proto, String data, StringBuilder full, AiStream stream,
                                 String key, boolean[] ended) throws AiException {
        data = data.trim();
        if ("[DONE]".equals(data)) return true;
        JSONObject o;
        try { o = new JSONObject(data); } catch (JSONException e) { return false; } // ignore junk
        String type = o.optString("type");
        if ((o.has("error") && !o.isNull("error")) || "error".equals(type)) throw streamError(o, key);
        StringBuilder sb = new StringBuilder();
        if (AiProvider.ANTHROPIC.equals(proto)) {
            if ("message_stop".equals(type)) return true;
            JSONObject d = o.optJSONObject("delta");
            if ("message_delta".equals(type) && d != null && str(d, "stop_reason") != null) ended[0] = true;
            if ("content_block_delta".equals(type) && d != null && "text_delta".equals(d.optString("type")))
                sb.append(d.optString("text"));
        } else if (AiProvider.GEMINI.equals(proto)) {
            geminiText(o, sb);
            JSONArray cs = o.optJSONArray("candidates");
            JSONObject c0 = cs == null ? null : cs.optJSONObject(0);
            if (c0 != null && str(c0, "finishReason") != null) ended[0] = true;
        } else {
            JSONArray ch = o.optJSONArray("choices");
            JSONObject c0 = ch == null ? null : ch.optJSONObject(0);
            if (c0 != null && str(c0, "finish_reason") != null) ended[0] = true;
            JSONObject d = c0 == null ? null : c0.optJSONObject("delta");
            String t = d == null ? null : str(d, "content");
            if (t != null) sb.append(t);
        }
        if (sb.length() > 0) {
            full.append(sb);
            stream.onDelta(sb.toString());
        }
        return false;
    }

    /** Error object inside a 200 reply or a stream event. */
    private static AiException streamError(JSONObject o, String key) {
        JSONObject e = o.optJSONObject("error");
        int code = AiException.BAD_RESPONSE;
        if (e != null) {
            int n = e.optInt("code", 0);
            if (n >= 400 && n < 600) code = n;
            String t = e.optString("type");
            if ("overloaded_error".equals(t)) code = 529;
            else if ("rate_limit_error".equals(t)) code = 429;
            else if ("authentication_error".equals(t)) code = 401;
        }
        String msg = scrub(errorMessage(o.toString()), key);
        return code == AiException.BAD_RESPONSE
                ? new AiException(code, "The AI service reported an error", msg)
                : AiException.http(code, msg);
    }

    // ------------------------------------------------------------------ models

    /**
     * Model ids the endpoint offers, sorted. OpenAI-compatible: GET /models;
     * Anthropic: GET /v1/models; Gemini: GET /v1beta/models (only generateContent models,
     * without the "models/" prefix). Some servers (e.g. Perplexity) have no list: that
     * throws, and the user can still type a model id.
     */
    public static List<String> listModels(AiConfig c) throws AiException {
        String proto = protocol(c), key = key(c), base = base(c);
        if (key.length() == 0 && needsKey(c, proto))
            throw new AiException(AiException.NO_KEY, AiException.headline(AiException.NO_KEY), null);
        List<String> h = new ArrayList<String>(), out = new ArrayList<String>();
        String page = null;
        try {
            for (int guard = 0; guard < 20; guard++) {
                String url;
                if (AiProvider.ANTHROPIC.equals(proto)) {
                    anthropicHeaders(h, key);
                    url = base + "/models?limit=1000" + (page != null ? "&after_id=" + enc(page) : "");
                } else if (AiProvider.GEMINI.equals(proto)) {
                    h.add("x-goog-api-key"); h.add(key);
                    url = base + "/models?pageSize=1000" + (page != null ? "&pageToken=" + enc(page) : "");
                } else {
                    if (key.length() > 0) { h.add("Authorization"); h.add("Bearer " + key); }
                    url = base + "/models";
                }
                HttpURLConnection conn = send(c, url, "GET", null, h, null, key);
                JSONObject r;
                try {
                    r = new JSONObject(readAll(in(conn)));
                } finally {
                    close(conn, null);
                }
                h.clear();
                page = null;
                if (AiProvider.GEMINI.equals(proto)) {
                    JSONArray a = r.optJSONArray("models");
                    if (a != null) for (int i = 0; i < a.length(); i++) {
                        JSONObject m = a.optJSONObject(i);
                        if (m == null || !supports(m.optJSONArray("supportedGenerationMethods"))) continue;
                        String n = m.optString("name");
                        out.add(n.startsWith("models/") ? n.substring(7) : n);
                    }
                    if (r.has("nextPageToken") && r.optString("nextPageToken").length() > 0) page = r.optString("nextPageToken");
                } else {
                    JSONArray a = r.optJSONArray("data");
                    if (a == null) a = r.optJSONArray("models"); // a few compatible servers
                    if (a == null) throw bad(null);
                    for (int i = 0; i < a.length(); i++) {
                        JSONObject m = a.optJSONObject(i);
                        String id = m == null ? a.optString(i) : str(m, "id");
                        if (id == null && m != null) id = str(m, "name");
                        if (id != null && id.length() > 0) out.add(id);
                    }
                    if (AiProvider.ANTHROPIC.equals(proto) && r.optBoolean("has_more") && r.has("last_id"))
                        page = r.optString("last_id");
                }
                if (page == null) break;
            }
        } catch (IOException e) {
            throw net(e, null);
        } catch (JSONException e) {
            throw bad(e);
        }
        Collections.sort(out);
        return out;
    }

    private static boolean supports(JSONArray methods) {
        if (methods != null) for (int i = 0; i < methods.length(); i++)
            if ("generateContent".equals(methods.optString(i))) return true;
        return false;
    }

    // ------------------------------------------------------------------ JSON extraction

    /**
     * The first complete top-level JSON object or array in {@code text}, or null. Copes with
     * ```json fences, prose before/after and brackets inside strings.
     */
    public static String extractJson(String text) {
        if (text == null) return null;
        int f = text.indexOf("```");
        if (f >= 0) {                                   // try the fenced block first
            int nl = text.indexOf('\n', f);
            int end = nl < 0 ? -1 : text.indexOf("```", nl);
            if (end > 0) {
                String r = scan(text.substring(nl + 1, end));
                if (r != null) return r;
            }
        }
        return scan(text);
    }

    private static String scan(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch != '{' && ch != '[') continue;
            int end = value(s, i);
            if (end > 0) return s.substring(i, end);
        }
        return null;
    }

    /*
     * Tiny strict JSON checker (org.json's own parser is lenient and would accept
     * "[see below]"). Each method returns the index just past the value, or -1.
     * Only leniency: a trailing comma before } or ], which models sometimes emit.
     */
    private static int value(String s, int i) {
        i = ws(s, i);
        if (i >= s.length()) return -1;
        char ch = s.charAt(i);
        if (ch == '{' || ch == '[') {
            char close = ch == '{' ? '}' : ']';
            i = ws(s, i + 1);
            while (i < s.length() && s.charAt(i) != close) {
                if (ch == '{') {
                    if (s.charAt(i) != '"' || (i = string(s, i)) < 0) return -1;
                    i = ws(s, i);
                    if (i >= s.length() || s.charAt(i) != ':') return -1;
                    i++;
                }
                if ((i = value(s, i)) < 0) return -1;
                i = ws(s, i);
                if (i < s.length() && s.charAt(i) == ',') i = ws(s, i + 1);
                else if (i >= s.length() || s.charAt(i) != close) return -1;
            }
            return i < s.length() ? i + 1 : -1;
        }
        if (ch == '"') return string(s, i);
        if (s.startsWith("true", i)) return i + 4;
        if (s.startsWith("false", i)) return i + 5;
        if (s.startsWith("null", i)) return i + 4;
        int j = i;
        while (j < s.length() && "+-0123456789.eE".indexOf(s.charAt(j)) >= 0) j++;
        if (j == i) return -1;
        try { Double.parseDouble(s.substring(i, j)); return j; } catch (NumberFormatException e) { return -1; }
    }

    private static int string(String s, int i) {
        for (i++; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\') i++;
            else if (ch == '"') return i + 1;
        }
        return -1;
    }

    private static int ws(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return i;
    }

    // ------------------------------------------------------------------ HTTP plumbing

    private static void anthropicHeaders(List<String> h, String key) {
        h.add("x-api-key"); h.add(key);
        h.add("anthropic-version"); h.add("2023-06-01");
    }

    /** Opens the connection, sends the body and fails with a friendly AiException on non-2xx. */
    private static HttpURLConnection send(AiConfig c, String url, String method, String body,
                                          List<String> headers, AiCancel cancel, String key) throws AiException {
        if (cancel != null && cancel.cancelled) throw cancelled();
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            if (cancel != null) cancel.attach(conn);
            conn.setConnectTimeout(c.timeoutMs);
            conn.setReadTimeout(c.timeoutMs);
            conn.setRequestMethod(method);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", UA);
            for (int i = 0; i + 1 < headers.size(); i += 2) conn.setRequestProperty(headers.get(i), headers.get(i + 1));
            if (body != null) {
                byte[] b = body.getBytes("UTF-8");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                // No fixed-length streaming mode: with it, some HttpURLConnection versions drop
                // the error body of a 401, and these request bodies are small anyway.
                OutputStream os = conn.getOutputStream();
                try { os.write(b); } finally { os.close(); }
            }
            int code;
            try {
                code = conn.getResponseCode();
            } catch (IOException e) {
                // Old Android throws instead of returning 401 when no WWW-Authenticate header came.
                String m = String.valueOf(e.getMessage());
                if (!m.contains("authentication challenge")) throw e;
                code = 401;
            }
            if (code >= 200 && code < 300) return conn;
            String err = null;
            try { InputStream es = conn.getErrorStream(); err = readAll(es == null ? null : new Limited(es, 64 * 1024)); }
            catch (IOException ignored) { }
            throw AiException.http(code, scrub(errorMessage(err), key));
        } catch (MalformedURLException e) {
            throw badUrl();
        } catch (IOException e) {
            close(conn, cancel);
            throw net(e, cancel);
        } catch (AiException e) {
            close(conn, cancel);
            throw e;
        } catch (RuntimeException e) {                  // e.g. malformed URL host, ftp:// (not HTTP)
            close(conn, cancel);
            throw badUrl();
        }
    }

    private static AiException badUrl() {
        return new AiException(AiException.BAD_URL, AiException.headline(AiException.BAD_URL), null);
    }

    /** Biggest answer read: far above any real reply or model list, low enough to never run out of memory. */
    static final int MAX_BYTES = 8 * 1024 * 1024;

    private static InputStream in(HttpURLConnection conn) throws IOException {
        return new Limited(conn.getInputStream(), MAX_BYTES);
    }

    /** Thrown by {@link Limited} when a server sends more than we are willing to read. */
    private static final class TooBig extends IOException {
        private static final long serialVersionUID = 1L;
    }

    /** Stops a runaway or hostile server from filling the memory: fails after max bytes. */
    private static final class Limited extends java.io.FilterInputStream {
        private long left;

        Limited(InputStream in, long max) { super(in); left = max; }

        @Override public int read() throws IOException {
            if (left <= 0) throw new TooBig();
            int b = super.read();
            if (b >= 0) left--;
            return b;
        }

        @Override public int read(byte[] b, int off, int len) throws IOException {
            if (left <= 0) throw new TooBig();
            int n = super.read(b, off, (int) Math.min(len, left));
            if (n > 0) left -= n;
            return n;
        }
    }

    private static void close(HttpURLConnection conn, AiCancel cancel) {
        if (cancel != null) cancel.detach();
        if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) { }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        } finally {
            in.close();
        }
    }

    /** Best-effort provider error text from an error body, truncated to ~200 chars. */
    private static String errorMessage(String body) {
        if (body == null) return null;
        String msg = body.trim();
        try {
            Object v = new JSONTokener(msg).nextValue();
            if (v instanceof JSONArray) v = ((JSONArray) v).opt(0);   // Gemini sometimes wraps in [ ]
            if (v instanceof JSONObject) {
                JSONObject o = (JSONObject) v;
                Object e = o.opt("error");
                if (e instanceof JSONObject && ((JSONObject) e).has("message")) msg = ((JSONObject) e).optString("message");
                else if (e instanceof String) msg = (String) e;
                else if (o.has("message")) msg = o.optString("message");
                else if (o.has("detail")) msg = String.valueOf(o.opt("detail"));
            }
        } catch (JSONException ignored) { }
        msg = msg.replaceAll("\\s+", " ").trim();
        if (msg.length() == 0) return null;
        return msg.length() > 200 ? msg.substring(0, 197) + "..." : msg;
    }

    /** Removes the API key from text that came back from the server. */
    private static String scrub(String s, String key) {
        if (s == null || key == null || key.length() < 4) return s;
        return s.replace(key, "***");
    }

    private static AiException net(IOException e, AiCancel cancel) {
        if (cancel != null && cancel.cancelled) return cancelled();
        if (e instanceof TooBig) return new AiException(AiException.BAD_RESPONSE, AiException.headline(AiException.BAD_RESPONSE), "answer too large");
        if (e instanceof SocketTimeoutException) return new AiException(AiException.TIMEOUT, AiException.headline(AiException.TIMEOUT), null);
        String why = e instanceof UnknownHostException ? "server not found"
                : e instanceof ConnectException ? "could not reach the server"
                : e instanceof SSLException ? "secure connection failed" : null;
        return new AiException(AiException.NETWORK, AiException.headline(AiException.NETWORK), why);
    }

    private static AiException cancelled() {
        return new AiException(AiException.CANCELLED, AiException.headline(AiException.CANCELLED), null);
    }

    private static AiException bad(Exception e) {
        return new AiException(AiException.BAD_RESPONSE, AiException.headline(AiException.BAD_RESPONSE), null);
    }

    // ------------------------------------------------------------------ config helpers

    private static String str(JSONObject o, String k) {
        return o.has(k) && !o.isNull(k) ? o.optString(k) : null;
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8").replace("+", "%20"); } catch (IOException e) { return s; }
    }

    private static boolean empty(String s) { return s == null || s.trim().length() == 0; }

    static String protocol(AiConfig c) {
        if (!empty(c.protocol)) return c.protocol.trim();
        AiProvider p = AiProvider.byId(c.providerId);
        return p != null ? p.protocol : AiProvider.OPENAI;
    }

    /** Base URL without trailing slashes, falling back to the preset's. */
    static String base(AiConfig c) {
        String b = c.baseUrl;
        if (empty(b)) {
            AiProvider p = AiProvider.byId(c.providerId);
            b = p != null ? p.baseUrl : "";
        }
        b = b.trim();
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        // People paste the full endpoint from a provider's docs; the paths are added here.
        String l = b.toLowerCase(Locale.ROOT);
        for (String tail : TAILS)
            if (l.endsWith(tail)) { b = b.substring(0, b.length() - tail.length()); break; }
        return b;
    }

    private static final String[] TAILS = {"/chat/completions", "/messages", "/models"};

    /**
     * What is wrong with a typed server address: 0 fine (or empty: the preset's is used),
     * {@link #URL_INVALID} not an http(s) address, {@link #URL_CLEARTEXT} plain http to a
     * machine outside the local network, so the key and the data would cross the internet unencrypted.
     */
    public static int urlProblem(String url) {
        if (url == null || url.trim().length() == 0) return 0;
        String u = url.trim().toLowerCase(Locale.ROOT);
        boolean http = u.startsWith("http://");
        if (!http && !u.startsWith("https://")) return URL_INVALID;
        String host = u.substring(http ? 7 : 8);
        int end = 0;
        if (host.startsWith("[")) end = host.indexOf(']') + 1;
        else while (end < host.length() && ":/?#".indexOf(host.charAt(end)) < 0) end++;
        host = host.substring(0, Math.max(0, end));
        if (host.length() == 0 || host.indexOf(' ') >= 0 || host.indexOf('@') >= 0) return URL_INVALID;
        return http && !local(host) ? URL_CLEARTEXT : 0;
    }

    public static final int URL_INVALID = 1, URL_CLEARTEXT = 2;

    /** localhost, the emulator's host alias, private IPv4 ranges, link-local and mDNS names. */
    static boolean local(String h) {
        if (h.equals("localhost") || h.endsWith(".local") || h.endsWith(".lan") || h.equals("[::1]")
                || h.startsWith("[fe80:") || h.startsWith("[fd") || h.startsWith("[fc")) return true;
        String[] p = h.split("\\.");
        if (p.length != 4) return false;
        int[] n = new int[4];
        try { for (int i = 0; i < 4; i++) n[i] = Integer.parseInt(p[i]); } catch (NumberFormatException e) { return false; }
        return n[0] == 127 || n[0] == 10 || (n[0] == 192 && n[1] == 168) || (n[0] == 172 && n[1] >= 16 && n[1] <= 31)
                || (n[0] == 169 && n[1] == 254) || (n[0] == 100 && n[1] >= 64 && n[1] <= 127);
    }

    private static String model(AiConfig c) {
        if (!empty(c.model)) return c.model.trim();
        AiProvider p = AiProvider.byId(c.providerId);
        return p != null ? p.defaultModel : "";
    }

    private static String key(AiConfig c) { return c.apiKey == null ? "" : c.apiKey.trim(); }

    private static boolean needsKey(AiConfig c, String proto) {
        if (!AiProvider.OPENAI.equals(proto)) return true;
        AiProvider p = AiProvider.byId(c.providerId);
        return p != null && p.needsKey;
    }
}
