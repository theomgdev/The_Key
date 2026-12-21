package com.cahitkarahan.thekey.core;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Natural language quick add, English and Turkish.
 * "call mom tomorrow 6pm #family !2 ~15m every monday" -> title "call mom", due tomorrow 18:00, ...
 * Recognised words are removed from the title; everything else stays as typed.
 */
public final class QuickParse {
    private QuickParse() {}

    public static final class Result {
        public String title = "";
        public long due;
        public boolean dueTime;
        public int importance, minutes;
        public String area = "", repeat = "";
        public boolean key;
        public java.util.List<String> tags = new java.util.ArrayList<String>();

        public void applyTo(Item i) {
            i.title = title;
            if (due != 0) { i.due = due; i.dueTime = dueTime; }
            if (importance != 0) i.importance = importance;
            if (minutes != 0) i.minutes = minutes;
            if (area.length() > 0) i.area = area;
            if (repeat.length() > 0) { i.repeat = repeat; if (i.kind == Item.TASK) i.kind = Item.HABIT; }
            if (key) i.key = true;
            for (String t : tags) if (!i.hasTag(t)) i.tags.add(t);
        }
    }

    private static final String[] DAYS_EN = {"sunday|sun", "monday|mon", "tuesday|tue|tues", "wednesday|wed", "thursday|thu|thur|thurs", "friday|fri", "saturday|sat"};
    private static final String[] DAYS_TR = {"pazar", "pazartesi|pzt", "salı|sali", "çarşamba|carsamba|çrş", "perşembe|persembe|prş", "cuma", "cumartesi|cmt"};

    private static String s;
    private static Result r;

    public static synchronized Result parse(String input) {
        r = new Result();
        s = " " + (input == null ? "" : input.trim()) + " ";
        // --- repeat ---
        if (cut("(?:every|her)\\s+(\\d{1,3})\\s*(?:days?|günde|gunde|gün|gun)")) r.repeat = "n:" + g1;
        else if (cut("every\\s+day|daily|her\\s+gün|her\\s+gun|hergün|günlük|gunluk")) r.repeat = "d";
        else if (cut("weekdays|every\\s+weekday|hafta\\s+içi|hafta\\s+ici|haftaiçi")) r.repeat = "wd";
        else if (cut("weekly|every\\s+week|her\\s+hafta|haftalık|haftalik")) r.repeat = "w:" + Repeat.iso(Dates.now());
        else if (cut("monthly|every\\s+month|her\\s+ay|aylık|aylik")) r.repeat = "m:" + Dates.cal(Dates.now()).get(java.util.Calendar.DAY_OF_MONTH);
        else if (cut("yearly|every\\s+year|her\\s+yıl|her\\s+yil|yıllık|yillik")) r.repeat = "y";
        else {
            for (int d = 0; d < 7; d++) {
                if (cut("(?:every|her)\\s+(?:" + DAYS_EN[d] + "|" + DAYS_TR[d] + ")")) {
                    int iso = d == 0 ? 7 : d;
                    r.repeat = "w:" + iso;
                    r.due = Dates.nextWeekday(d + 1, true);
                    break;
                }
            }
        }
        // --- importance ---
        if (cut("!([1-3])")) r.importance = 2 + Integer.parseInt(g1);
        else if (cut("!!!")) r.importance = 5;
        else if (cut("!!")) r.importance = 4;
        else if (cut("!")) r.importance = 3;
        // --- duration ---
        if (find("~(\\d+(?:[.,]\\d+)?)\\s*(h|hr|hrs|hours?|sa|saat)")) duration(60);
        else if (find("~(\\d+)\\s*(m|min|mins|minutes?|dk|dakika)?")) duration(1);
        // --- key task ---
        if (cut("\\*|🔑")) r.key = true;
        // --- tags / area ---
        Matcher m = Pattern.compile("\\s#([\\p{L}\\p{N}_-]+)").matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String w = m.group(1);
            String a = Areas.fromWord(w);
            if (a.length() > 0 && r.area.length() == 0) r.area = a;
            else r.tags.add(w);
            m.appendReplacement(sb, " ");
        }
        m.appendTail(sb);
        s = sb.toString();
        // An explicit "saat 10.05" is a clock even when both numbers form a valid date.
        final String at = "(?:at\\s+|@|saat\\s+)", suf = "(?:['’]?[dt][ae])?";
        String explicit = at + "(\\d{1,2})[:.](\\d{2})\\s*(am|pm)?" + suf + "(?!\\.\\d)";
        boolean hasClock = find(explicit);
        int[] t = hasClock ? readClock() : null;
        // --- date ---
        long day = 0;
        if (cut("today|bugün|bugun")) day = Dates.today();
        else if (cut("tonight|this\\s+evening|bu\\s+akşam|bu\\s+aksam|bu\\s+gece")) { day = Dates.today(); defaultHour = 20; }
        else if (cut("day\\s+after\\s+tomorrow|öbür\\s+gün|obur\\s+gun|ertesi\\s+gün")) day = Dates.addDays(Dates.today(), 2);
        else if (cut("tomorrow|tmrw?|yarın|yarin")) day = Dates.addDays(Dates.today(), 1);
        else if (cut("next\\s+week|haftaya|gelecek\\s+hafta|önümüzdeki\\s+hafta")) day = Dates.addDays(Dates.weekStart(Dates.now()), 7);
        else if (cut("this\\s+weekend|weekend|hafta\\s+sonu|haftasonu")) day = Dates.nextWeekday(7, true);
        else if (cut("next\\s+month|gelecek\\s+ay")) day = Dates.addMonths(Dates.today(), 1);
        else if (cut("next\\s+year|seneye|gelecek\\s+yıl|gelecek\\s+yil")) day = Dates.addMonths(Dates.today(), 12);
        else if (cut("in\\s+(\\d{1,3})\\s+days?")) day = Dates.addDays(Dates.today(), Integer.parseInt(g1));
        else if (cut("(\\d{1,3})\\s+(?:gün|gun)\\s+sonra")) day = Dates.addDays(Dates.today(), Integer.parseInt(g1));
        else if (cut("in\\s+(\\d{1,2})\\s+weeks?")) day = Dates.addDays(Dates.today(), 7 * Integer.parseInt(g1));
        else if (cut("(\\d{1,2})\\s+hafta\\s+sonra")) day = Dates.addDays(Dates.today(), 7 * Integer.parseInt(g1));
        else if (find("(\\d{4}-\\d{2}-\\d{2})") && (day = Dates.parseYmd(g1)) != 0) drop();
        else if ((!hasClock || t != null) && find("(\\d{1,2})[./](\\d{1,2})(?:[./](\\d{2,4}))?") && !decimal() && (day = dm(g1, g2, g3)) != 0) drop();
        else if (r.repeat.length() == 0) {
            for (int d = 0; d < 7; d++) {
                // "sun cream", "SAT prep", "wed in June": the short forms that are also words count
                // as a day only after "on" or "next"; "pazara git" is going to the market.
                if (find("(?:on\\s+|next\\s+)?(?:" + DAYS_EN[d] + "|" + DAYS_TR[d] + ")(?:\\s+günü|ya|ye|a|e)?")
                        && !s.substring(mStart, mEnd).trim().toLowerCase(Locale.ROOT).matches("sun|sat|wed|pazara")) {
                    drop();
                    day = Dates.nextWeekday(d + 1, false);
                    break;
                }
            }
        }
        // --- time ---
        int hh = -1, mm = 0;
        // Turkish writes 10.30 as well as 10:30 and adds a suffix: 15:30'da, saat 9'da, akşam 8'de.
        // An impossible time ("25:10") stays in the title instead of being dropped.
        if (t == null) t = clock("(\\d{1,2}):(\\d{2})\\s*(am|pm)?" + suf);
        // a bare 14.30 is a time only next to a day ("yarın 14.30"); "pay 12.50", "yarın 12.50 TL" stay numbers
        String dot = "(\\d{1,2})\\.(\\d{2})\\s*(am|pm)?" + suf;
        if (t == null && (day != 0 || r.due != 0) && find(dot) && !UNIT.matcher(s.substring(mEnd).trim()).matches()) t = clock(dot);
        if (t != null) { hh = t[0]; mm = t[1]; }
        else if (find("(?:at\\s+|@)?(\\d{1,2})\\s*(am|pm)")) {
            hh = ampm(Integer.parseInt(g1), g2);
        } else if (find(at + "(\\d{1,2})" + suf + "(?!\\.\\d)")) {
            hh = Integer.parseInt(g1);
        } else if (find("(?:akşam|aksam)\\s+(\\d{1,2})" + suf)) {
            hh = Integer.parseInt(g1);
            if (hh < 12) hh += 12;
        } else if (find("sabah\\s+(\\d{1,2})" + suf)) {
            hh = Integer.parseInt(g1);
        }
        if (hh > 23) hh = -1;
        if (t == null && hh >= 0) drop();
        if (hh < 0 && defaultHour > 0 && day != 0) hh = defaultHour;
        defaultHour = 0;
        if (hh >= 0) {
            if (day == 0 && r.due != 0) {
                // "every monday 6pm": the weekday picked above stays; a time already gone today means next week.
                day = Dates.startOfDay(r.due);
                if (Dates.atTime(day, hh, mm) < Dates.now()) day = Dates.addDays(day, 7);
            } else if (day == 0) {
                day = Dates.today();
                if (Dates.atTime(day, hh, mm) < Dates.now()) day = Dates.addDays(day, 1);
            }
            r.due = Dates.atTime(day, hh, mm);
            r.dueTime = true;
        } else if (day != 0) {
            r.due = day;
        }
        if (r.repeat.length() > 0 && r.due == 0) r.due = Dates.today();
        r.title = s.replaceAll("\\s+", " ").trim();
        if (r.title.length() == 0 && input != null) r.title = input.trim();
        return r;
    }

    private static int defaultHour;
    private static String g1, g2, g3;

    private static int mStart, mEnd;

    /** Find a whole-word match (case-insensitive), store groups, remove it. */
    private static boolean cut(String regex) {
        if (!find(regex)) return false;
        drop();
        return true;
    }

    /** Find a whole-word match (case-insensitive) and store its groups, without removing it. */
    private static boolean find(String regex) {
        Matcher m = Pattern.compile("(?<=\\s)(?:" + regex + ")(?=[\\s,.;]|$)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(s);
        if (!m.find()) return false;
        g1 = m.groupCount() >= 1 ? m.group(1) : null;
        g2 = m.groupCount() >= 2 ? m.group(2) : null;
        g3 = m.groupCount() >= 3 ? m.group(3) : null;
        mStart = m.start();
        mEnd = m.end();
        return true;
    }

    /** Remove the last {@link #find} match from the text. */
    private static void drop() { s = s.substring(0, mStart) + " " + s.substring(mEnd); }

    /** A valid hh:mm match, removed from the text, as {hour, minute}; null leaves the text alone. */
    private static int[] clock(String regex) {
        return find(regex) ? readClock() : null;
    }

    private static int[] readClock() {
        int h = ampm(Integer.parseInt(g1), g3), m = Integer.parseInt(g2);
        if (h < 0 || h > 23 || m > 59) return null;
        drop();
        return new int[]{h, m};
    }

    private static int ampm(int h, String ap) {
        if (ap == null) return h;
        if (h < 1 || h > 12) return -1;
        ap = ap.toLowerCase(Locale.ROOT);
        if (ap.equals("pm") && h < 12) return h + 12;
        if (ap.equals("am") && h == 12) return 0;
        return h;
    }

    // Live preview also parses pasted text. Keep unrepresentable durations verbatim.
    private static void duration(int scale) {
        long minutes = Math.round(num(g1) * scale);
        if (minutes > 0 && minutes <= Integer.MAX_VALUE) {
            r.minutes = (int) minutes;
            drop();
        }
    }

    private static double num(String x) {
        try { return Double.parseDouble(x.replace(',', '.')); } catch (Exception e) { return 0; }
    }

    private static final Pattern UNIT = Pattern.compile("(?:kg|g|gr|mg|km|m|cm|mm|mi|l|lt|ml|lb|lbs|oz|h|hr|hrs|hours?|min|mins|minutes?|"
            + "kilo|gram|litre|liter|metre|meter|saat|dakika|dk|sa|adet|tane|kez|kat|x|%|tl|lira|usd|eur|euro|dollars?|dolar|"
            + "gbp|€|\\$|₺)(?![\\p{L}\\p{N}]).*", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    /**
     * "1.5 kg" or "2.5 saat" is a number, not the 1st of May: a dotted pair without a year followed by
     * a unit is a decimal. "5.1", "15.3", "3/5" and "1.5.2027" stay dates.
     */
    private static boolean decimal() {
        String hit = s.substring(mStart, mEnd);
        if (hit.indexOf('.') < 0 || g3 != null) return false;
        return UNIT.matcher(s.substring(mEnd).trim()).matches();
    }

    private static long dm(String d, String m, String y) {
        try {
            int dd = Integer.parseInt(d), mo = Integer.parseInt(m);
            if (dd < 1 || dd > 31 || mo < 1 || mo > 12) return 0;
            int yr = Dates.cal(Dates.today()).get(java.util.Calendar.YEAR);
            if (y != null) {
                yr = Integer.parseInt(y);
                if (yr < 100) yr += 2000;
                if (yr < 1970 || yr > 2200) return 0;
                return ymd(yr, mo, dd);
            }
            // No year: the next time that day comes, so "29.02" finds the next leap year and
            // "31.04" (no such day) is not a date at all instead of quietly becoming May 1st.
            for (int k = 0; k < 8; k++) {
                long t = ymd(yr + k, mo, dd);
                if (t >= Dates.today()) return t;
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static long ymd(int y, int m, int d) {
        return Dates.parseYmd(y + "-" + (m < 10 ? "0" : "") + m + "-" + (d < 10 ? "0" : "") + d);
    }
}
