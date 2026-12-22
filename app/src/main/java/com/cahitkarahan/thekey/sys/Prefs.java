package com.cahitkarahan.thekey.sys;

import android.content.Context;
import android.content.SharedPreferences;

/** App settings. Plain SharedPreferences; AI keys live in {@link Secrets}, never here. */
public final class Prefs {
    private Prefs() {}

    public static final String THEME = "theme", MATERIAL_YOU = "you", LANG = "lang",
        FADE = "fade", FADE_DAYS = "fadeDays", VANISH = "vanish", STREAKS = "streaks", CELEBRATE = "celebrate",
        REMIND = "remind", MORNING = "morning", EVENING = "evening", ENERGY = "energy", ONBOARDED = "onboarded",
        AI_ON = "aiOn", AI_CONFIG = "aiConfig", AI_CONTEXT = "aiContext", QUIET = "quiet", HAPTICS = "haptics",
        FOCUS_MIN = "focusMin", LAST_OPEN = "lastOpen", LEGACY_DONE = "legacyDone", WEEK_REVIEWED = "weekReviewed",
        TODAY_LIMIT = "todayLimit", SHOW_DONE = "showDone", PLAN_VIEW = "planView", PLAN_SORT = "planSort",
        PLAN_AI_SORT = "planAiSort", DETAIL = "detail", TIPS = "tips", REWARDS = "rewards", SOUNDS = "sounds",
        TROPHY_SEEN = "trophySeen", HARVEST_SEEN = "harvestSeen";

    private static SharedPreferences p;

    public static void init(Context c) {
        if (p == null) p = c.getApplicationContext().getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public static SharedPreferences raw() { return p; }

    // A value of another type under a key (an older build, a restored backup) throws ClassCastException
    // on every start; fall back to the default instead of crashing.
    public static int i(String k, int def) { try { return p.getInt(k, def); } catch (RuntimeException e) { return def; } }
    public static boolean b(String k, boolean def) { try { return p.getBoolean(k, def); } catch (RuntimeException e) { return def; } }
    public static String s(String k, String def) { try { return p.getString(k, def); } catch (RuntimeException e) { return def; } }
    public static long l(String k, long def) { try { return p.getLong(k, def); } catch (RuntimeException e) { return def; } }

    public static void put(String k, int v) { p.edit().putInt(k, v).apply(); }
    public static void put(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }
    public static void put(String k, String v) { p.edit().putString(k, v).apply(); }
    public static void put(String k, long v) { p.edit().putLong(k, v).apply(); }

    // Defaults gathered in one place so screens agree.
    public static int theme() { return i(THEME, 0); }
    public static boolean fade() { return b(FADE, false); }
    public static int fadeDays() { return i(FADE_DAYS, 14); }
    public static boolean vanish() { return b(VANISH, false); }
    public static boolean streaks() { return b(STREAKS, true); }
    /** Short coaching notes (Settings > Tips). */
    public static boolean tips() { return b(TIPS, true); }
    public static boolean celebrate() { return b(CELEBRATE, true); }
    /** Points, doors and achievements (Settings > Rewards). The ledger is kept either way. */
    public static boolean rewards() { return b(REWARDS, true); }
    public static boolean sounds() { return b(SOUNDS, true); }
    public static boolean remind() { return b(REMIND, true); }
    public static int morning() { return i(MORNING, 8); }
    public static int evening() { return i(EVENING, 21); }
    public static boolean aiOn() { return b(AI_ON, false); }
    public static int todayLimit() { return i(TODAY_LIMIT, 5); }
    /** Progressive disclosure: 0 = simple, 1 = standard, 2 = expert. */
    public static int detail() { return i(DETAIL, 0); }
}
