package com.cahitkarahan.thekey.core;

import java.util.Calendar;

/** Small calendar helpers. Calendar instead of java.time keeps Android 4.0 support without desugaring. */
public final class Dates {
    public static final long MIN = 60000L, HOUR = 60 * MIN, DAY = 24 * HOUR;
    /** Overridable clock for tests. */
    public static long fixedNow = 0;

    private Dates() {}

    public static long now() { return fixedNow != 0 ? fixedNow : System.currentTimeMillis(); }

    public static Calendar cal(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return c;
    }

    public static long startOfDay(long t) {
        Calendar c = cal(t);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long today() { return startOfDay(now()); }

    public static long addDays(long t, int days) {
        Calendar c = cal(t);
        c.add(Calendar.DAY_OF_YEAR, days);
        return c.getTimeInMillis();
    }

    public static long addMonths(long t, int m) {
        Calendar c = cal(t);
        c.add(Calendar.MONTH, m);
        return c.getTimeInMillis();
    }

    /** Whole days from today to t (negative = past). DST safe. */
    public static int daysFromToday(long t) { return daysBetween(today(), startOfDay(t)); }

    public static int daysBetween(long a, long b) {
        return (int) Math.round((startOfDay(b) - startOfDay(a)) / (double) DAY);
    }

    public static int dayOfWeek(long t) { return cal(t).get(Calendar.DAY_OF_WEEK); } // 1=Sun .. 7=Sat

    public static long atTime(long day, int hour, int minute) {
        Calendar c = cal(startOfDay(day));
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        return c.getTimeInMillis();
    }

    public static int hour(long t) { return cal(t).get(Calendar.HOUR_OF_DAY); }
    public static int minute(long t) { return cal(t).get(Calendar.MINUTE); }

    /** Next given weekday (1=Sun..7=Sat) strictly after today unless allowToday. */
    public static long nextWeekday(int dow, boolean allowToday) {
        long d = today();
        for (int i = allowToday ? 0 : 1; i < 8; i++) {
            long x = addDays(d, i);
            if (dayOfWeek(x) == dow) return x;
        }
        return d;
    }

    /** Monday of this week (ISO style). */
    public static long weekStart(long t) {
        long d = startOfDay(t);
        int dow = dayOfWeek(d);
        int back = dow == Calendar.SUNDAY ? 6 : dow - Calendar.MONDAY;
        return addDays(d, -back);
    }

    public static boolean isFreshStart(long t) {
        Calendar c = cal(t);
        return c.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY || c.get(Calendar.DAY_OF_MONTH) == 1;
    }

    public static String hm(long t) {
        int h = hour(t), m = minute(t);
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }

    public static String ymd(long t) {
        Calendar c = cal(t);
        int m = c.get(Calendar.MONTH) + 1, d = c.get(Calendar.DAY_OF_MONTH);
        return c.get(Calendar.YEAR) + "-" + (m < 10 ? "0" : "") + m + "-" + (d < 10 ? "0" : "") + d;
    }

    /** Parse yyyy-mm-dd (optionally with THH:mm). Returns 0 on failure. */
    public static long parseYmd(String s) {
        try {
            s = s.trim();
            int y = Integer.parseInt(s.substring(0, 4));
            int m = Integer.parseInt(s.substring(5, 7));
            int d = Integer.parseInt(s.substring(8, 10));
            if (y < 1 || m < 1 || m > 12 || d < 1) return 0;
            Calendar c = Calendar.getInstance();
            c.clear();
            c.set(y, m - 1, 1, 0, 0, 0);
            // Calendar is lenient: 2026-02-31 would quietly become March 3rd.
            if (d > c.getActualMaximum(Calendar.DAY_OF_MONTH)) return 0;
            c.set(Calendar.DAY_OF_MONTH, d);
            if (s.length() >= 16 && (s.charAt(10) == 'T' || s.charAt(10) == ' ')) {
                int h = Integer.parseInt(s.substring(11, 13)), mi = Integer.parseInt(s.substring(14, 16));
                if (h < 24 && mi < 60) { c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, mi); }
            }
            return c.getTimeInMillis();
        } catch (Exception e) {
            return 0;
        }
    }
}
