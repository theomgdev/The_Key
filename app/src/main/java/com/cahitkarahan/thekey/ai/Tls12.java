package com.cahitkarahan.thekey.ai;

import android.os.Build;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Android 4.1–4.4 (API 16–20) support TLS 1.1/1.2 but leave them switched off, and most AI
 * APIs refuse TLS 1.0. {@link #install()} turns them on for every HttpsURLConnection.
 * Call once at startup. No-op on other versions. Never throws.
 */
public final class Tls12 {
    private static boolean done;

    private Tls12() { }

    /** True when the device can speak TLS 1.2 at all (API 16+). */
    public static boolean supported() { return Build.VERSION.SDK_INT >= 16; }

    public static synchronized void install() {
        if (done) return;
        done = true;
        try {
            int sdk = Build.VERSION.SDK_INT;
            if (sdk < 16 || sdk > 20) return;
            SSLContext ctx = SSLContext.getInstance("TLSv1.2");
            ctx.init(null, null, null);
            HttpsURLConnection.setDefaultSSLSocketFactory(new Factory(ctx.getSocketFactory()));
        } catch (Throwable ignored) { }
    }

    /** Delegating factory that enables TLS 1.1/1.2 on each socket it creates. */
    private static final class Factory extends SSLSocketFactory {
        private final SSLSocketFactory d;

        Factory(SSLSocketFactory d) { this.d = d; }

        private static Socket on(Socket s) {
            if (s instanceof SSLSocket) {
                try {
                    SSLSocket ss = (SSLSocket) s;
                    List<String> want = new ArrayList<String>();
                    for (String p : ss.getEnabledProtocols()) want.add(p);
                    for (String p : ss.getSupportedProtocols())
                        if (("TLSv1.2".equals(p) || "TLSv1.1".equals(p)) && !want.contains(p)) want.add(p);
                    ss.setEnabledProtocols(want.toArray(new String[want.size()]));
                } catch (Throwable ignored) { }
            }
            return s;
        }

        @Override public String[] getDefaultCipherSuites() { return d.getDefaultCipherSuites(); }
        @Override public String[] getSupportedCipherSuites() { return d.getSupportedCipherSuites(); }
        @Override public Socket createSocket() throws IOException { return on(d.createSocket()); }
        @Override public Socket createSocket(Socket s, String h, int p, boolean a) throws IOException {
            return on(d.createSocket(s, h, p, a));
        }
        @Override public Socket createSocket(String h, int p) throws IOException { return on(d.createSocket(h, p)); }
        @Override public Socket createSocket(String h, int p, InetAddress l, int lp) throws IOException {
            return on(d.createSocket(h, p, l, lp));
        }
        @Override public Socket createSocket(InetAddress h, int p) throws IOException { return on(d.createSocket(h, p)); }
        @Override public Socket createSocket(InetAddress h, int p, InetAddress l, int lp) throws IOException {
            return on(d.createSocket(h, p, l, lp));
        }
    }
}
