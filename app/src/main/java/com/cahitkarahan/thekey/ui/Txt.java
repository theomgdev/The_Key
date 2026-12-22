package com.cahitkarahan.thekey.ui;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Locale;

/**
 * Text kept in assets/t/&lt;language&gt;.txt (generated from tools/strings_*.py modules marked ASSET).
 * The APK compresses assets but must store the resource table as is, so longer text costs about
 * half as much here. Falls back to English for a language without its own file, then to the key.
 */
public final class Txt {
    private Txt() {}

    private static String lang;
    private static HashMap<String, String> map;

    @SuppressWarnings("deprecation")
    private static synchronized HashMap<String, String> map() {
        Locale loc = U.ctx.getResources().getConfiguration().locale;
        String l = loc == null ? "en" : loc.getLanguage();
        if (map == null || !l.equals(lang)) {
            lang = l;
            map = new HashMap<String, String>();
            load("en");
            if (!"en".equals(l)) load(l);
        }
        return map;
    }

    private static void load(String l) {
        BufferedReader r = null;
        try {
            InputStream in = U.ctx.getAssets().open("t/" + l + ".txt");
            r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = r.readLine()) != null; ) {
                int eq = line.indexOf('=');
                if (eq > 0 && line.charAt(0) != '#') map.put(line.substring(0, eq), line.substring(eq + 1));
            }
        } catch (Exception ignored) {
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignored) { } // closes the asset stream too
        }
    }

    public static String s(String key) {
        String v = map().get(key);
        return v == null ? key : v;
    }

    @SuppressWarnings("deprecation")
    public static String s(String key, Object... args) {
        try { return String.format(U.ctx.getResources().getConfiguration().locale, s(key), args); }
        catch (RuntimeException e) { return s(key); }
    }

    public static String[] arr(String key) { return s(key).split("\\|", -1); }
}
