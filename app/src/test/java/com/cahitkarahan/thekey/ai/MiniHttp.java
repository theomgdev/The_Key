package com.cahitkarahan.thekey.ai;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A tiny HTTP/1.1 server for transport tests. Android unit tests compile against android.jar,
 * which has no com.sun.net.httpserver, so this stands in for it with plain sockets.
 * Responses are streamed without a length and end when the connection closes.
 */
final class MiniHttp {
    interface Handler { void handle(Exchange ex) throws IOException; }

    /** Request headers, looked up without regard to case. */
    static final class Headers {
        private final List<String[]> all = new ArrayList<String[]>();
        void add(String k, String v) { all.add(new String[]{k, v}); }
        String getFirst(String k) {
            for (String[] h : all) if (h[0].equalsIgnoreCase(k)) return h[1];
            return null;
        }
    }

    static final class Exchange {
        private final String method;
        private final URI uri;
        private final Headers headers = new Headers();
        private final InputStream body;
        private final OutputStream out;
        private final Headers responseHeaders = new Headers();
        private boolean sent;

        Exchange(String method, URI uri, InputStream body, OutputStream out) {
            this.method = method; this.uri = uri; this.body = body; this.out = out;
        }
        String getRequestMethod() { return method; }
        URI getRequestURI() { return uri; }
        Headers getRequestHeaders() { return headers; }
        InputStream getRequestBody() { return body; }
        void setResponseHeader(String k, String v) { responseHeaders.add(k, v); }

        void sendResponseHeaders(int status) throws IOException {
            if (sent) return;
            sent = true;
            StringBuilder sb = new StringBuilder("HTTP/1.1 ").append(status).append(' ').append(status < 400 ? "OK" : "Error").append("\r\n");
            for (String[] h : responseHeaders.all) sb.append(h[0]).append(": ").append(h[1]).append("\r\n");
            sb.append("Connection: close\r\n\r\n");
            out.write(sb.toString().getBytes("ISO-8859-1"));
            out.flush();
        }
        OutputStream getResponseBody() { return out; }
    }

    private final ServerSocket socket;
    private volatile boolean running = true;

    MiniHttp(final Handler handler) throws IOException {
        socket = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                while (running) {
                    final Socket s;
                    try { s = socket.accept(); } catch (IOException e) { return; }
                    Thread w = new Thread(new Runnable() {
                        @Override public void run() { serve(s, handler); }
                    });
                    w.setDaemon(true);
                    w.start();
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    int port() { return socket.getLocalPort(); }

    void stop() {
        running = false;
        try { socket.close(); } catch (IOException ignored) { }
    }

    private static void serve(Socket s, Handler handler) {
        try {
            InputStream in = s.getInputStream();
            String request = line(in);
            if (request == null) return;
            String[] parts = request.split(" ");
            Exchange ex = new Exchange(parts[0], URI.create(parts[1]), null, s.getOutputStream());
            int length = 0;
            String h;
            while ((h = line(in)) != null && h.length() > 0) {
                int c = h.indexOf(':');
                if (c <= 0) continue;
                String k = h.substring(0, c).trim(), v = h.substring(c + 1).trim();
                ex.headers.add(k, v);
                if (k.toLowerCase(Locale.ROOT).equals("content-length")) length = Integer.parseInt(v);
            }
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            for (int i = 0; i < length; i++) {
                int b = in.read();
                if (b < 0) break;
                body.write(b);
            }
            Exchange full = new Exchange(ex.method, ex.uri, new java.io.ByteArrayInputStream(body.toByteArray()), ex.out);
            full.headers.all.addAll(ex.headers.all);
            handler.handle(full);
            full.sendResponseHeaders(200);
        } catch (IOException ignored) {
        } finally {
            try { s.close(); } catch (IOException ignored) { }
        }
    }

    private static String line(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int b;
        while ((b = in.read()) >= 0) {
            if (b == '\n') break;
            if (b != '\r') sb.append((char) b);
        }
        return b < 0 && sb.length() == 0 ? null : sb.toString();
    }
}
