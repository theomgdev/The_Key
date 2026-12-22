package com.cahitkarahan.thekey.core;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;

/**
 * Points, doors (levels) and achievements. Passive by design: nothing to manage, nothing to lose.
 *
 * Points come only from real progress (finishing, checking in, moving a goal, planning, reviewing,
 * focusing, giving a goal its reasons), never from opening the app. The ledger lives in
 * {@link Store#meta} under "rw", so it travels with exports and backups. {@link #sync} reconciles
 * the ledger with the data after every change: whatever path finished a task (a row, a notification,
 * the AI chat, an import) it is counted once, and undoing it takes its points back.
 */
public final class Rewards {
    public static final int P_TASK = 10, P_GOAL_STEP = 5, P_KEY = 15, P_HABIT = 8, P_GOAL = 100, P_TENTH = 5,
            P_PLAN = 10, P_REVIEW = 50, P_FOCUS = 3, P_DETAIL = 5, P_NOTE = 3, P_SWEEP = 15;
    /** Focus earns P_FOCUS per 10 minutes, up to this many minutes a day. */
    public static final int FOCUS_CAP = 120;
    /** Sources, for the harvest list. */
    public static final int S_TASK = 0, S_KEY = 1, S_HABIT = 2, S_GOAL = 3, S_PROGRESS = 4, S_PLAN = 5, S_REVIEW = 6,
            S_FOCUS = 7, S_DETAIL = 8, S_NOTE = 9, S_SWEEP = 10, S_EARLIER = 11;
    public static final int E_POINTS = 0, E_ACH = 1, E_LEVEL = 2, E_SWEEP = 3;
    static final String KEY = "rw";

    /**
     * Achievements: id, metric, threshold, group (0 first steps, 1 rhythm, 2 goals, 3 reflection, 4 doors),
     * tier (0..3). The names live in string arrays in the same order.
     */
    public static final String[] ACH = {
        "first_task", "first_key", "first_why", "first_who", "first_ifthen", "first_plan", "first_note", "first_review", "first_focus",
        "tasks_10", "tasks_50", "tasks_250", "tasks_1000", "keys_7", "keys_30", "keys_100",
        "streak_7", "streak_21", "streak_66", "streak_100", "comeback", "days_7", "days_30", "days_100", "steady_week", "sweep",
        "goal_half", "goal_done", "goals_5", "horizons", "areas", "measurable", "obstacle",
        "reviews_4", "reviews_12", "focus_600", "fresh_start",
        "door_5", "door_10", "door_25"};
    public static final String[] METRIC = {
        "tasks", "keys", "whys", "whos", "ifs", "plans", "notes", "reviews", "focus",
        "tasks", "tasks", "tasks", "tasks", "keys", "keys", "keys",
        "streak", "streak", "streak", "streak", "comeback", "days", "days", "days", "week", "sweep",
        "half", "goals", "goals", "horizons", "areas", "measured", "obstacles",
        "reviews", "reviews", "focus", "fresh",
        "level", "level", "level"};
    public static final int[] NEED = {1, 1, 1, 1, 1, 1, 1, 1, 25, 10, 50, 250, 1000, 7, 30, 100,
        7, 21, 66, 100, 1, 7, 30, 100, 5, 1, 1, 1, 5, 4, 5, 1, 1, 4, 12, 600, 1, 5, 10, 25};
    public static final int[] GROUP = {0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1,
        1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4};
    public static final int[] TIER = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3, 1, 2, 3,
        0, 1, 2, 3, 1, 0, 1, 2, 1, 1, 1, 1, 2, 2, 2, 0, 0, 1, 2, 2, 0, 1, 2, 3};

    /** Something worth showing: points earned, an achievement (index), a new door (level), a cleared day. */
    public static final class Event {
        public final int kind, value;
        Event(int kind, int value) { this.kind = kind; this.value = value; }
    }

    /** One line of today's harvest. */
    public static final class Entry {
        public final int points, source;
        public final long item;
        Entry(int points, int source, long item) { this.points = points; this.source = source; this.item = item; }
    }

    private final Store st;
    private final JSONObject g, got, days, c, ach, prog, focus;
    private final boolean seed;
    private final long now = Dates.now(), today = Dates.today();
    private final String todayYmd = Dates.ymd(today), yesterdayYmd = Dates.ymd(Dates.addDays(today, -1));
    private final HashMap<Long, Item> ids = new HashMap<Long, Item>();
    private int gained;
    private boolean swept;
    /** Details earned now belong to today; credited from before rewards existed, to no day. */
    private final long live;

    private Rewards(Store st) {
        this.st = st;
        JSONObject x = st.meta.optJSONObject(KEY);
        seed = x == null;
        g = x != null ? x : new JSONObject();
        got = obj(g, "got"); days = obj(g, "days"); c = obj(g, "c"); ach = obj(g, "ach"); prog = obj(g, "gp"); focus = obj(g, "fc");
        if (seed) put(st.meta, KEY, g);
        live = seed ? 0 : now;
        for (Item i : st.items) ids.put(i.id, i);
    }

    private static JSONObject obj(JSONObject o, String k) {
        JSONObject v = o.optJSONObject(k);
        if (v == null) { v = new JSONObject(); put(o, k, v); }
        return v;
    }

    private static void put(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (Exception ignored) { } }

    private static void put(JSONObject o, String k, long v) { try { o.put(k, v); } catch (Exception ignored) { } }

    /**
     * Brings the ledger up to date with the data. The first run (no ledger yet) credits what was
     * already done, quietly. lastReview is when the weekly review was last finished (0 = never).
     */
    public static synchronized List<Event> sync(Store st, long lastReview) {
        synchronized (st) {
            Rewards r = new Rewards(st);
            return r.run(lastReview);
        }
    }

    /** Counts a fresh start taken for what carried over (once a day). */
    public static synchronized void freshStart(Store st) {
        synchronized (st) {
            Rewards r = new Rewards(st);
            r.once("fs" + r.todayYmd, 0, S_DETAIL, 0, 0, "fs");
        }
    }

    private List<Event> run(long lastReview) {
        int before = levelOf(g.optLong("xp"));
        long tomorrow = Dates.addDays(today, 1);
        boolean planned = false;
        for (Item i : st.items) {
            String id = String.valueOf(i.id);
            if (i.kind == Item.TASK) {
                String k = "t" + id;
                if (i.status == Item.DONE) {
                    if (!got.has(k)) award(k, P_TASK + (i.keyDone ? P_KEY : 0) + (goalOf(i) != null ? P_GOAL_STEP : 0),
                            i.keyDone ? S_KEY : S_TASK, i.completed > 0 ? i.completed : now, i.id, true, null);
                } else if (got.has(k)) revoke(k);
                if (i.status == Item.OPEN && i.due > 0 && Dates.startOfDay(i.due) == tomorrow
                        && (i.key || (i.touched >= today && Dates.hour(i.touched) >= 16))) planned = true;
            } else if (i.kind == Item.HABIT) habit(i, id);
            else if (i.kind == Item.GOAL) goal(i, id);
            else if (i.kind == Item.NOTE && i.list.length() > 0) once("n" + id, P_NOTE, S_NOTE, live, i.id, null);
            if (i.ifThen.trim().length() > 0) once("if" + id, P_DETAIL, S_DETAIL, live, i.id, null);
        }
        if (planned) once("pt" + Dates.ymd(tomorrow), P_PLAN, S_PLAN, now, 0, "pt");
        if (lastReview > 0) once("wr" + Dates.ymd(Dates.weekStart(lastReview)), P_REVIEW, S_REVIEW, lastReview, 0, "wr");
        focus();
        sweep();
        prune();

        List<Event> out = new ArrayList<Event>();
        if (seed) { unlock(null); return out; } // the past is credited quietly
        if (gained > 0) out.add(new Event(E_POINTS, gained));
        if (swept) out.add(new Event(E_SWEEP, 0));
        int after = levelOf(g.optLong("xp"));
        if (after > before) out.add(new Event(E_LEVEL, after));
        unlock(out);
        return out;
    }

    private void habit(Item h, String id) {
        if (seed && h.best > 0) {
            int past = h.best - (h.lastDone >= Dates.addDays(today, -1) ? 1 : 0);
            if (past > 0) { award("hs" + id, past * P_HABIT, S_EARLIER, 0, h.id, false, null); add("hc", past); }
        }
        // Check-ins happen on the day itself; yesterday is still read for one done from a notification.
        if (h.lastDone >= Dates.addDays(today, -1)) {
            String k = "h" + id + ":" + Dates.ymd(h.lastDone);
            if (!got.has(k)) {
                boolean key = h.key && h.lastDone >= today;
                boolean back = st.meta.optLong("prevMisses" + h.id, -1) == 0 && h.misses == 1 && h.streak > 1;
                award(k, P_HABIT + (key ? P_KEY : 0) + streakBonus(h.streak), key ? S_KEY : S_HABIT, h.lastDone, h.id, true,
                        key ? (back ? "hc,hk,cb" : "hc,hk") : back ? "hc,cb" : "hc");
            }
        }
        String t = "h" + id + ":" + todayYmd;
        if (h.lastDone < today && got.has(t)) revoke(t); // today's check-in was undone
    }

    /** A little extra at the streak lengths habit research points to (a week, three weeks, 66 days...). */
    static int streakBonus(int s) {
        if (s == 7) return 15;
        if (s == 21) return 30;
        if (s == 66) return 66;
        if (s > 0 && s % 100 == 0) return 100;
        return 0;
    }

    private void goal(Item gl, String id) {
        String k = "g" + id;
        if (gl.status == Item.DONE) {
            if (!got.has(k)) award(k, P_GOAL, S_GOAL, gl.completed > 0 ? gl.completed : now, gl.id, true, null);
        } else if (got.has(k)) revoke(k);
        if (gl.why.trim().length() > 0) once("w" + id, P_DETAIL, S_DETAIL, live, gl.id, null);
        if (gl.who.trim().length() > 0) once("o" + id, P_DETAIL, S_DETAIL, live, gl.id, null);
        if (gl.obstacle.trim().length() > 0) once("b" + id, P_DETAIL, S_DETAIL, live, gl.id, null);
        if (gl.target > 0) {
            once("m" + id, P_DETAIL, S_DETAIL, live, gl.id, null);
            // Each new tenth of the way is worth a little (goal-gradient); a value that falls and climbs back earns nothing twice.
            int tenths = (int) Math.floor(gl.progress() * 10 + 1e-9), was = prog.optInt(id);
            if (tenths > was) {
                put(prog, id, tenths);
                addPoints((tenths - was) * P_TENTH, seed ? null : todayYmd, false);
                if (!seed) entry("p" + id + ":" + todayYmd, (tenths - was) * P_TENTH, S_PROGRESS, gl.id);
                if (was < 5 && tenths >= 5) add("gh", 1);
            }
        }
    }

    private void focus() {
        // FocusScreen keeps minutes per day in meta as fm<yyyy-mm-dd>.
        Iterator<String> it = st.meta.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (!k.startsWith("fm") || k.length() != 12) continue;
            String day = k.substring(2);
            if (!seed && day.compareTo(yesterdayYmd) < 0) continue;
            int m = Math.max(0, st.meta.optInt(k)), was = focus.optInt(day);
            if (m <= was) continue;
            int pts = (Math.min(m, FOCUS_CAP) / 10 - Math.min(was, FOCUS_CAP) / 10) * P_FOCUS;
            put(focus, day, m);
            add("fm", m - was);
            if (pts > 0) {
                addPoints(pts, day, false);
                if (!seed && day.equals(todayYmd)) entry("f:" + day, pts, S_FOCUS, 0);
            }
        }
    }

    /** Everything on today's list finished, at least three tasks: a clean sweep, once a day. */
    private void sweep() {
        if (seed || got.has("cs" + todayYmd)) return;
        int done = 0;
        for (Item i : st.items) {
            if (i.kind != Item.TASK) continue;
            // only what was on today's list: due by today, picked for today, or the Key
            if (i.status == Item.DONE && i.completed >= today
                    && (i.keyDone || i.horizon == Item.H_TODAY || (i.due > 0 && Dates.startOfDay(i.due) <= today))) done++;
            else if (i.status == Item.OPEN && st.isToday(i)) return;
        }
        if (done >= 3) { once("cs" + todayYmd, P_SWEEP, S_SWEEP, now, 0, "cs"); swept = true; }
    }

    /** Habit check-ins can be undone only on their own day; their keys need not stay forever. */
    private void prune() {
        List<String> drop = new ArrayList<String>();
        Iterator<String> it = got.keys();
        while (it.hasNext()) {
            String k = it.next();
            int colon = k.indexOf(':');
            if (colon > 0 && (k.charAt(0) == 'h' || k.charAt(0) == 'p' || k.charAt(0) == 'f')
                    && k.substring(colon + 1).compareTo(yesterdayYmd) < 0) drop.add(k);
        }
        for (String k : drop) got.remove(k);
        it = focus.keys();
        drop.clear();
        while (it.hasNext()) { String k = it.next(); if (k.compareTo(yesterdayYmd) < 0) drop.add(k); }
        if (!seed) for (String k : drop) focus.remove(k);
    }

    private Item goalOf(Item it) {
        Item p = ids.get(it.parent);
        for (int guard = 0; p != null && guard < 20; guard++) {
            if (p.kind == Item.GOAL) return p;
            p = ids.get(p.parent);
        }
        return null;
    }

    // ---- ledger ------------------------------------------------------------------------

    /** Points that count once for good (a reason written, a plan made). */
    private void once(String k, int pts, int src, long when, long item, String counters) {
        if (!got.has(k)) award(k, pts, src, when, item, false, counters);
    }

    /** when = 0: not tied to a day (still counted in the total). */
    private void award(String k, int pts, int src, long when, long item, boolean win, String counters) {
        String day = when > 0 ? Dates.ymd(when) : null;
        JSONArray e = new JSONArray();
        e.put(pts).put(src).put(day == null ? "" : day).put(item).put(win ? 1 : 0).put(counters == null ? "" : counters);
        put(got, k, e);
        addPoints(pts, day, win);
        if (counters != null) for (String n : counters.split(",")) add(n, 1);
    }

    private void revoke(String k) {
        JSONArray e = got.optJSONArray(k);
        got.remove(k);
        if (e == null) return;
        int pts = e.optInt(0);
        String day = e.optString(2);
        put(g, "xp", Math.max(0, g.optLong("xp") - pts));
        JSONArray d = day.length() > 0 ? days.optJSONArray(day) : null;
        if (d != null) {
            int p = Math.max(0, d.optInt(0) - pts), w = Math.max(0, d.optInt(1) - e.optInt(4));
            if (p == 0 && w == 0) days.remove(day); else put(days, day, new JSONArray().put(p).put(w));
        }
        String cs = e.optString(5);
        if (cs.length() > 0) for (String n : cs.split(",")) add(n, -1);
    }

    private void addPoints(int pts, String day, boolean win) {
        put(g, "xp", g.optLong("xp") + pts);
        if (!seed) gained += pts;
        if (day == null) return;
        JSONArray d = days.optJSONArray(day);
        put(days, day, new JSONArray().put((d == null ? 0 : d.optInt(0)) + pts).put((d == null ? 0 : d.optInt(1)) + (win ? 1 : 0)));
    }

    /** Points not tied to one key (progress, focus) still show in today's harvest. */
    private void entry(String k, int pts, int src, long item) {
        JSONArray old = got.optJSONArray(k);
        int p = old == null ? pts : old.optInt(0) + pts;
        // Shown in the harvest but never taken back: the day's total already holds them.
        put(got, k, new JSONArray().put(p).put(src).put(todayYmd).put(item).put(0).put("").put(1));
    }

    private void add(String counter, int n) { put(c, counter, Math.max(0, c.optLong(counter) + n)); }

    private void unlock(List<Event> out) {
        HashMap<String, Integer> m = metrics(st, g);
        for (int k = 0; k < ACH.length; k++) {
            if (ach.has(ACH[k])) continue;
            Integer v = m.get(METRIC[k]);
            if (v != null && v >= NEED[k]) {
                put(ach, ACH[k], out == null ? 0 : now);
                if (out != null) out.add(new Event(E_ACH, k));
            }
        }
    }

    // ---- reading -----------------------------------------------------------------------

    private static JSONObject ledger(Store st) {
        JSONObject g = st.meta.optJSONObject(KEY);
        return g != null ? g : new JSONObject();
    }

    public static long xp(Store st) { return ledger(st).optLong("xp"); }

    /** Points earned on a day (and how many wins). */
    public static int[] day(Store st, long day) {
        JSONObject d = ledger(st).optJSONObject("days");
        JSONArray a = d == null ? null : d.optJSONArray(Dates.ymd(day));
        return a == null ? new int[2] : new int[]{a.optInt(0), a.optInt(1)};
    }

    /** When an achievement was earned: -1 not yet, 0 earned before rewards existed, else the time. */
    public static long earned(Store st, int k) {
        JSONObject a = ledger(st).optJSONObject("ach");
        return a == null || !a.has(ACH[k]) ? -1 : a.optLong(ACH[k]);
    }

    /** The newest achievement's time (0 when none were earned since rewards began). */
    public static long lastEarned(Store st) {
        JSONObject a = ledger(st).optJSONObject("ach");
        long t = 0;
        if (a != null) for (Iterator<String> it = a.keys(); it.hasNext(); ) t = Math.max(t, a.optLong(it.next()));
        return t;
    }

    public static int earnedCount(Store st) {
        JSONObject a = ledger(st).optJSONObject("ach");
        return a == null ? 0 : a.length();
    }

    /** How far along an achievement is: {value, needed}. */
    public static int[] progress(Store st, int k) {
        Integer v = metrics(st, ledger(st)).get(METRIC[k]);
        return new int[]{Math.min(v == null ? 0 : v, NEED[k]), NEED[k]};
    }

    /** Today's harvest, biggest first. */
    public static List<Entry> today(Store st) {
        List<Entry> out = new ArrayList<Entry>();
        JSONObject got = ledger(st).optJSONObject("got");
        if (got == null) return out;
        String t = Dates.ymd(Dates.today());
        Iterator<String> it = got.keys();
        while (it.hasNext()) {
            JSONArray e = got.optJSONArray(it.next());
            if (e != null && t.equals(e.optString(2)) && e.optInt(0) > 0) out.add(new Entry(e.optInt(0), e.optInt(1), e.optLong(3)));
        }
        java.util.Collections.sort(out, new java.util.Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) { return b.points - a.points; }
        });
        return out;
    }

    static HashMap<String, Integer> metrics(Store st, JSONObject g) {
        HashMap<String, Integer> m = new HashMap<String, Integer>();
        int tasks = 0, keys = 0, whys = 0, whos = 0, ifs = 0, notes = 0, goals = 0, streak = 0, measured = 0, obstacles = 0;
        HashSet<Integer> horizons = new HashSet<Integer>();
        HashSet<String> areas = new HashSet<String>();
        for (Item i : st.items) {
            if (i.ifThen.trim().length() > 0) ifs++;
            if (i.kind == Item.TASK && i.status == Item.DONE) { tasks++; if (i.keyDone) keys++; }
            else if (i.kind == Item.HABIT) streak = Math.max(streak, Math.max(i.best, i.streak));
            else if (i.kind == Item.NOTE && i.list.length() > 0) notes++;
            else if (i.kind == Item.GOAL && i.status != Item.DROPPED) {
                if (i.status == Item.DONE) goals++;
                if (i.why.trim().length() > 0) whys++;
                if (i.who.trim().length() > 0) whos++;
                if (i.obstacle.trim().length() > 0) obstacles++;
                if (i.target > 0) measured++;
                if (i.horizon == Item.H_1Y || i.horizon == Item.H_3Y || i.horizon == Item.H_5Y || i.horizon == Item.H_10Y) horizons.add(i.horizon);
                if (i.area.length() > 0) areas.add(i.area);
            }
        }
        JSONObject c = g.optJSONObject("c");
        if (c == null) c = new JSONObject();
        JSONObject days = g.optJSONObject("days");
        int winDays = 0, week = 0;
        if (days != null) {
            Iterator<String> it = days.keys();
            while (it.hasNext()) { JSONArray d = days.optJSONArray(it.next()); if (d != null && d.optInt(1) > 0) winDays++; }
            long t = Dates.today();
            for (int k = 0; k < 7; k++) {
                JSONArray d = days.optJSONArray(Dates.ymd(Dates.addDays(t, -k)));
                if (d != null && d.optInt(1) > 0) week++;
            }
        }
        m.put("tasks", tasks); m.put("keys", keys + c.optInt("hk")); m.put("whys", whys); m.put("whos", whos);
        m.put("ifs", ifs); m.put("plans", c.optInt("pt")); m.put("notes", notes); m.put("reviews", c.optInt("wr"));
        m.put("focus", c.optInt("fm")); m.put("streak", streak); m.put("comeback", c.optInt("cb")); m.put("days", winDays);
        m.put("week", week); m.put("sweep", c.optInt("cs")); m.put("half", c.optInt("gh")); m.put("goals", goals);
        m.put("horizons", horizons.size()); m.put("areas", areas.size()); m.put("measured", measured);
        m.put("obstacles", obstacles); m.put("fresh", c.optInt("fs")); m.put("level", levelOf(g.optLong("xp")));
        return m;
    }

    // ---- doors ---------------------------------------------------------------------------

    /** Points needed to reach a door: each next door asks 50 more than the one before (100, 150, 200...). */
    public static long doorAt(int level) {
        long l = Math.max(1, level) - 1;
        return 100 * l + 25 * l * (l - 1);
    }

    public static int levelOf(long xp) {
        int l = 1;
        while (doorAt(l + 1) <= xp && l < 999) l++;
        return l;
    }

    /** Title index for a door (string array rank_names). */
    public static int rank(int level) {
        int[] from = {1, 3, 5, 8, 12, 16, 21, 28, 36, 50};
        int r = 0;
        for (int k = 0; k < from.length; k++) if (level >= from[k]) r = k;
        return r;
    }
}
