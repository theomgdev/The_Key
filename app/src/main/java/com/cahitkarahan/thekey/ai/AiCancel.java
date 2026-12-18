package com.cahitkarahan.thekey.ai;

import java.net.HttpURLConnection;

/**
 * Cancellation token for one request. {@link #cancel()} may be called from any thread
 * (including the UI thread): it flags the request and closes the open connection on a
 * short-lived helper thread, so a blocked read returns at once.
 */
public final class AiCancel {
    public volatile boolean cancelled;
    private volatile HttpURLConnection conn;

    public void cancel() {
        cancelled = true;
        final HttpURLConnection c = conn;
        if (c == null) return;
        // disconnect() can touch the socket; never do that on the caller's (maybe UI) thread.
        new Thread(new Runnable() {
            @Override public void run() {
                try { c.disconnect(); } catch (Throwable ignored) { }
            }
        }).start();
    }

    void attach(HttpURLConnection c) {
        conn = c;
        if (cancelled) cancel();
    }

    void detach() { conn = null; }
}
