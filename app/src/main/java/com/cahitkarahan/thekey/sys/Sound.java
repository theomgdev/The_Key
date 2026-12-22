package com.cahitkarahan.thekey.sys;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

/**
 * Tiny sounds, synthesised on the fly so the app ships no audio files. They play on the system
 * stream (the one touch sounds use), only in normal ringer mode, and can be turned off in Settings.
 */
public final class Sound {
    private Sound() {}

    /** A soft tick (something done), a two-note chime (a Key, an achievement), a rising arpeggio (a new door). */
    public static final int TICK = 0, CHIME = 1, RISE = 2;
    private static final int RATE = 22050;
    private static final short[][] cache = new short[3][];
    private static long last;

    public static void play(Context c, final int kind) {
        if (!Prefs.sounds() || c == null) return;
        long now = System.currentTimeMillis();
        if (now - last < 90) return; // two events from one tap play once
        last = now;
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null || am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        } catch (Throwable t) { return; }
        new Thread(new Runnable() {
            @Override public void run() { out(kind); }
        }, "sound").start();
    }

    @SuppressWarnings("deprecation")
    private static void out(int kind) {
        AudioTrack t = null;
        try {
            short[] pcm = pcm(kind);
            t = new AudioTrack(AudioManager.STREAM_SYSTEM, RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, pcm.length * 2, AudioTrack.MODE_STATIC);
            t.write(pcm, 0, pcm.length);
            t.play();
            Thread.sleep(pcm.length * 1000L / RATE + 80);
        } catch (Throwable ignored) {
        } finally {
            if (t != null) try { t.release(); } catch (Throwable ignored) { }
        }
    }

    private static synchronized short[] pcm(int kind) {
        if (cache[kind] != null) return cache[kind];
        // Notes as {frequency Hz, start ms}; every note is a small bell: a sine with a faint overtone and a soft decay.
        float[][] notes = kind == TICK ? new float[][]{{1318.5f, 0}}
                : kind == CHIME ? new float[][]{{1318.5f, 0}, {1975.5f, 110}}
                : new float[][]{{1046.5f, 0}, {1318.5f, 90}, {1568f, 180}, {2093f, 270}};
        float len = kind == TICK ? 0.09f : kind == CHIME ? 0.55f : 0.85f, decay = kind == TICK ? 45f : 7f;
        int n = (int) (RATE * len);
        float[] mix = new float[n];
        for (float[] note : notes) {
            int s0 = (int) (note[1] / 1000f * RATE);
            for (int i = s0; i < n; i++) {
                float t = (i - s0) / (float) RATE;
                float env = (float) Math.exp(-decay * t) * Math.min(1f, t * 400f);
                mix[i] += env * (float) (Math.sin(2 * Math.PI * note[0] * t) + 0.25 * Math.sin(2 * Math.PI * note[0] * 2.76 * t));
            }
        }
        short[] out = new short[n];
        float gain = kind == TICK ? 0.16f : 0.12f;
        for (int i = 0; i < n; i++) {
            float fade = i > n - 220 ? (n - i) / 220f : 1f; // no click at the end
            out[i] = (short) (Math.max(-1f, Math.min(1f, mix[i] * gain * fade)) * 32767);
        }
        return cache[kind] = out;
    }
}
