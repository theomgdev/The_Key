package com.cahitkarahan.thekey.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;

/**
 * Theme tokens. "Midnight Brass" (dark), "Parchment" (light) and a true-black AMOLED variant.
 * Colors are plain ints so views can be built in code without XML styles.
 */
public final class T {
    private T() {}

    public static final int MODE_SYSTEM = 0, MODE_DARK = 1, MODE_LIGHT = 2, MODE_AMOLED = 3;

    public static boolean dark = true;
    public static int bg, surface, surface2, line, text, muted, faint, accent, accentDeep, onAccent,
            teal, coral, sky, violet, scrim;

    // "faint" carries real text too (tips, notes, hints), so it stays near 4.5:1 on cards in both themes.

    /** Text sizes in sp. */
    public static final float H1 = 26, H2 = 20, H3 = 17, BODY = 15, SMALL = 13, TINY = 11;

    public static void apply(Context c, int mode, boolean materialYou) {
        boolean sysDark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        dark = mode == MODE_DARK || mode == MODE_AMOLED || (mode == MODE_SYSTEM && (sysDark || Build.VERSION.SDK_INT < 29));
        if (dark) {
            bg = 0xFF0E1116; surface = 0xFF161B22; surface2 = 0xFF1E242D; line = 0xFF2A313B;
            text = 0xFFECE7DD; muted = 0xFF9AA3AE; faint = 0xFF7B8490;
            accent = 0xFFE0B04A; accentDeep = 0xFFB7862B; onAccent = 0xFF14110A;
            teal = 0xFF3CC6B0; coral = 0xFFF0715F; sky = 0xFF7AA2F7; violet = 0xFFB69CFF;
            scrim = 0xB3000000;
            if (mode == MODE_AMOLED) { bg = 0xFF000000; surface = 0xFF0B0D10; surface2 = 0xFF14181D; line = 0xFF22282F; }
        } else {
            bg = 0xFFF6F1E7; surface = 0xFFFFFDF8; surface2 = 0xFFEFE8DA; line = 0xFFE2D8C6;
            text = 0xFF1D1B17; muted = 0xFF6D675C; faint = 0xFF7A7367;
            accent = 0xFFB7862B; accentDeep = 0xFF8E6519; onAccent = 0xFFFFFFFF;
            teal = 0xFF1E9E8A; coral = 0xFFD2553F; sky = 0xFF3F6FD8; violet = 0xFF7A5AE0;
            scrim = 0x80000000;
        }
        if (materialYou && Build.VERSION.SDK_INT >= 31) {
            try {
                int id = dark ? android.R.color.system_accent1_200 : android.R.color.system_accent1_600;
                accent = c.getResources().getColor(id, c.getTheme());
                accentDeep = c.getResources().getColor(dark ? android.R.color.system_accent1_400
                        : android.R.color.system_accent1_800, c.getTheme());
                onAccent = dark ? 0xFF111111 : 0xFFFFFFFF;
            } catch (Throwable ignored) { }
        }
    }

    /** Same color with a new alpha (0..255). */
    public static int a(int color, int alpha) { return (color & 0x00FFFFFF) | (alpha << 24); }

    /** Blend two colors; f = 0 gives a, 1 gives b. */
    public static int mix(int a, int b, float f) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = (a >>> 24);
        int br = (b >> 16) & 255, bgc = (b >> 8) & 255, bb = b & 255, ba = (b >>> 24);
        return ((int) (aa + (ba - aa) * f) << 24) | ((int) (ar + (br - ar) * f) << 16)
                | ((int) (ag + (bgc - ag) * f) << 8) | (int) (ab + (bb - ab) * f);
    }
}
