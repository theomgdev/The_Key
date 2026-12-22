package com.cahitkarahan.thekey.ui;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Human wording for dates, durations, horizons and areas. */
public final class Fmt {
    private Fmt() {}

    /** A whole number with the locale's thousands separator (1,240 / 1.240). */
    public static String num(long n) { return java.text.NumberFormat.getIntegerInstance().format(n); }

    public static String day(long day) {
        int d = Dates.daysFromToday(day);
        if (d == 0) return U.s(R.string.today);
        if (d == 1) return U.s(R.string.tomorrow);
        if (d == -1) return U.s(R.string.yesterday);
        if (d > 1 && d < 7) return new SimpleDateFormat("EEEE", Locale.getDefault()).format(new Date(day));
        if (d < 0 && d > -7) return U.s(R.string.days_ago, -d);
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(day));
    }

    /** Weekday, day and month in the order the locale uses ("Saturday, December 19" in the US, "19 Aralık Cumartesi"). */
    public static String longDate(long t) {
        String f = "EEEE, d MMMM";
        if (android.os.Build.VERSION.SDK_INT >= 18) {
            try { f = best(); } catch (Throwable ignored) { }
        }
        return new SimpleDateFormat(f, Locale.getDefault()).format(new Date(t));
    }

    @android.annotation.TargetApi(18)
    private static String best() { return android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM"); }

    public static String time(long t) {
        return android.text.format.DateFormat.getTimeFormat(U.ctx).format(new Date(t));
    }

    public static String due(Item i) {
        if (i.due == 0) return null;
        String s = day(i.due);
        return i.dueTime ? s + " " + time(i.due) : s;
    }

    public static String minutes(int m) {
        if (m <= 0) return "";
        if (m < 60) return U.s(R.string.min_short, m);
        int h = m / 60, r = m % 60;
        return r == 0 ? U.s(R.string.hour_short, h) : U.s(R.string.hour_min_short, h, r);
    }

    public static String horizon(int h) {
        String[] n = U.arr(R.array.horizons);
        return h >= 0 && h < n.length ? n[h] : "";
    }

    // Older fonts can show an empty square for newer emoji. Resolve once, without a font bundle.
    private static final String[] AREA_ICONS = {"♥", "$", "▲", "★", "&", "↑", "◆", "◎", "♪"};
    static {
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            android.graphics.Paint paint = new android.graphics.Paint();
            for (int i = 0; i < AREA_ICONS.length; i++) {
                if (paint.hasGlyph(Areas.EMOJI[i])) AREA_ICONS[i] = Areas.EMOJI[i];
            }
        }
    }

    public static String areaIcon(int i) { return AREA_ICONS[i]; }

    public static String area(String key) {
        int i = Areas.index(key);
        if (i < 0) return key == null ? "" : key;
        return areaIcon(i) + " " + U.arr(R.array.areas)[i];
    }

    public static String areaName(String key) {
        int i = Areas.index(key);
        return i < 0 ? (key == null ? "" : key) : U.arr(R.array.areas)[i];
    }

    public static String kind(int k) { return U.arr(R.array.kinds)[k]; }

    public static String repeat(String r) {
        if (r == null || r.length() == 0) return "";
        if (r.equals("d")) return U.s(R.string.rep_daily);
        if (r.equals("wd")) return U.s(R.string.rep_weekdays);
        if (r.equals("y")) return U.s(R.string.rep_yearly);
        if (r.startsWith("n:")) {
            int n;
            try { n = Integer.parseInt(r.substring(2).trim()); } catch (NumberFormatException e) { n = 1; }
            return n <= 1 ? U.s(R.string.rep_daily) : U.s(R.string.rep_every_n, n);
        }
        if (r.startsWith("m:")) return U.s(R.string.rep_monthly, r.substring(2));
        if (r.startsWith("w:")) {
            String[] days = U.arr(R.array.weekdays_short);
            StringBuilder b = new StringBuilder();
            for (String p : r.substring(2).split(",")) {
                try {
                    int d = Integer.parseInt(p.trim());
                    if (d >= 1 && d <= 7) { if (b.length() > 0) b.append(' '); b.append(days[d - 1]); }
                } catch (NumberFormatException ignored) { }
            }
            return b.toString();
        }
        return r;
    }

    /** Turkish puts the sign first (%50); English after (50%). */
    public static String pct(double p) {
        long n = Math.round(p * 100);
        return "tr".equals(Locale.getDefault().getLanguage()) ? "%" + n : n + "%";
    }

    public static String num(double v) {
        if (v == Math.floor(v) && Math.abs(v) < 1e12) return String.valueOf((long) v);
        return String.format(Locale.getDefault(), "%.1f", v);
    }
}
