package com.cahitkarahan.thekey.sys;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * API keys for the optional AI providers. They never leave the device, are excluded from
 * backups (see res/xml/backup_rules.xml) and are encrypted with an Android Keystore key on API 23+.
 * Older phones have no hardware keystore for apps, so there the value sits in app-private storage.
 */
public final class Secrets {
    private Secrets() {}

    private static final String ALIAS = "thekey.ai";
    private static SharedPreferences p;

    public static void init(Context c) {
        if (p == null) p = c.getApplicationContext().getSharedPreferences("secrets", Context.MODE_PRIVATE);
    }

    public static String get(String name) {
        String v;
        try { v = p.getString(name, null); } catch (RuntimeException e) { v = null; }
        if (v == null || v.length() == 0) return "";
        if (v.startsWith("g:")) {
            if (Build.VERSION.SDK_INT < 23) return "";
            try { return decrypt(v.substring(2)); } catch (Throwable t) { return ""; }
        }
        return v.startsWith("p:") ? v.substring(2) : "";
    }

    public static void set(String name, String value) {
        if (value == null || value.trim().length() == 0) { p.edit().remove(name).apply(); return; }
        value = value.trim();
        String stored;
        if (Build.VERSION.SDK_INT >= 23) {
            try { stored = "g:" + encrypt(value); } catch (Throwable t) { stored = "p:" + value; }
        } else stored = "p:" + value;
        p.edit().putString(name, stored).apply();
    }

    public static void clearAll() { p.edit().clear().apply(); }

    @TargetApi(23)
    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS, null)).getSecretKey();
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return g.generateKey();
    }

    @TargetApi(23)
    private static String encrypt(String s) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key());
        byte[] iv = c.getIV(), ct = c.doFinal(s.getBytes("UTF-8"));
        byte[] all = new byte[1 + iv.length + ct.length];
        all[0] = (byte) iv.length;
        System.arraycopy(iv, 0, all, 1, iv.length);
        System.arraycopy(ct, 0, all, 1 + iv.length, ct.length);
        return Base64.encodeToString(all, Base64.NO_WRAP);
    }

    @TargetApi(23)
    private static String decrypt(String b64) throws Exception {
        byte[] all = Base64.decode(b64, Base64.NO_WRAP);
        int n = all[0];
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, all, 1, n));
        return new String(c.doFinal(all, 1 + n, all.length - 1 - n), "UTF-8");
    }
}
