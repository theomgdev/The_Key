package com.cahitkarahan.thekey.core;

import java.util.Calendar;

/**
 * Recurrence rules as tiny strings:
 * "d" daily, "wd" weekdays, "w:1,3,5" on weekdays (1=Mon..7=Sun), "n:3" every 3 days,
 * "m:15" monthly on day 15, "y" yearly. Empty = no repeat.
 */
public final class Repeat {
    private Repeat() {}

    public static boolean is(String r) { return r != null && r.length() > 0; }

    /** ISO weekday 1=Mon..7=Sun. */
    public static int iso(long t) {
        int d = Dates.dayOfWeek(t);
        return d == Calendar.SUNDAY ? 7 : d - 1;
    }

    /** Is the rule scheduled on the given day? */
    public static boolean on(String r, long day, long anchor) {
        if (!is(r)) return false;
        if (r.equals("d")) return true;
        if (r.equals("wd")) return iso(day) <= 5;
        if (r.startsWith("w:")) return r.substring(2).indexOf(String.valueOf(iso(day))) >= 0;
        if (r.startsWith("n:")) {
            int n = Math.max(1, parse(r.substring(2), 1));
            int diff = Dates.daysBetween(anchor == 0 ? day : anchor, day);
            return diff >= 0 && diff % n == 0;
        }
        if (r.startsWith("m:")) {
            Calendar c = Dates.cal(day);
            int want = Math.max(1, parse(r.substring(2), 1));
            int max = c.getActualMaximum(Calendar.DAY_OF_MONTH);
            return c.get(Calendar.DAY_OF_MONTH) == Math.min(want, max);
        }
        if (r.equals("y")) {
            if (anchor == 0) return false;
            Calendar a = Dates.cal(anchor), c = Dates.cal(day);
            // Born on Feb 29: Feb 28 in the other years (it never came round, and next() fell back to tomorrow).
            int want = Math.min(a.get(Calendar.DAY_OF_MONTH), c.getActualMaximum(Calendar.DAY_OF_MONTH));
            return a.get(Calendar.MONTH) == c.get(Calendar.MONTH) && c.get(Calendar.DAY_OF_MONTH) == want;
        }
        return false;
    }

    /** Next scheduled day strictly after 'after'. */
    public static long next(String r, long after, long anchor) {
        long d = Dates.startOfDay(after);
        for (int i = 1; i <= 400; i++) {
            long x = Dates.addDays(d, i);
            if (on(r, x, anchor)) return x;
        }
        return Dates.addDays(d, 1);
    }

    /** Scheduled days in [from, to) — used to count misses for habits. */
    public static int countBetween(String r, long from, long to, long anchor) {
        int n = 0;
        long d = Dates.startOfDay(from);
        for (int i = 0; i < 400 && d < to; i++) {
            if (on(r, d, anchor)) n++;
            d = Dates.addDays(d, 1);
        }
        return n;
    }

    private static int parse(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }
}
