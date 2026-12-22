package com.cahitkarahan.thekey.core;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * One thing in a life: a goal, a task (step), a habit or a note on a compass list.
 * Plain fields on purpose: it keeps the dex tiny and the JSON format obvious.
 * JSON keys are short to keep the data file small; see {@link #toJson()}.
 */
public final class Item {
    public static final int TASK = 0, GOAL = 1, HABIT = 2, NOTE = 3;
    public static final int OPEN = 0, DONE = 1, DROPPED = 2, FADED = 3;
    /** Horizons. Jim Rohn asked for 1, 3, 5 and 10 year goals; tasks live in the short ones. */
    public static final int H_NONE = 0, H_TODAY = 1, H_WEEK = 2, H_MONTH = 3, H_1Y = 4, H_3Y = 5, H_5Y = 6, H_10Y = 7, H_SOMEDAY = 8;

    public long id, parent;
    public int kind, status;
    public String title = "", notes = "";
    /** Rohn: reasons come first. */
    public String why = "";
    /** Rohn: what you become. Identity based motivation. */
    public String who = "";
    /** Implementation intention: "When X, I will Y". */
    public String ifThen = "";
    /** WOOP: the inner obstacle. */
    public String obstacle = "";
    /** Area of life (key of {@link Areas}). */
    public String area = "";
    /** Compass list key for notes (turnons, turnoffs, rules ...). */
    public String list = "";
    public int horizon;
    /** Due date, epoch millis. With {@link #dueTime} false only the day matters. */
    public long due;
    public boolean dueTime;
    /** Reminder time, epoch millis, 0 = none. */
    public long remind;
    /** Estimated minutes, 0 = unknown. */
    public int minutes;
    /** 0 unknown, 1 low, 2 medium, 3 high. */
    public int energy;
    /** 0 unset, 1..5. */
    public int importance;
    /** 0 unset, 1..5. Difficulty / effort. */
    public int effort;
    /** Measurable progress (SMART "M"). */
    public double target, current;
    public String unit = "";
    /** Recurrence rule, see {@link Repeat}. */
    public String repeat = "";
    public int streak, best, misses;
    public long lastDone;
    public long created, updated, completed, touched;
    /** Manual order inside its container (smaller first). */
    public double order;
    /** The Key task: the one thing that makes the day a win. */
    public boolean key;
    /** Finished while it was the Key task (complete() clears {@link #key} on tasks). */
    public boolean keyDone;
    /** Opt-in fading (loss aversion). 0 = never fades. */
    public int fadeDays;
    /** Accountability partner (free text name). */
    public String partner = "";
    /** Number of times it was postponed. Used to ask "what is in the way?". */
    public int postponed;
    /** Actual minutes spent (focus timer). */
    public int spent;
    /** AI scores: criterion key -> {"s":score 0..10, "r":reason}. */
    public JSONObject ai;
    public List<String> tags = new ArrayList<String>();

    public boolean isOpen() { return status == OPEN; }
    public boolean isGoal() { return kind == GOAL; }
    public boolean hasDue() { return due > 0; }

    public double progress() {
        if (target > 0) return Math.max(0, Math.min(1, current / target));
        return status == DONE ? 1 : 0;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            if (parent != 0) o.put("p", parent);
            if (kind != 0) o.put("k", kind);
            if (status != 0) o.put("s", status);
            o.put("t", title);
            put(o, "n", notes); put(o, "why", why); put(o, "who", who); put(o, "if", ifThen);
            put(o, "ob", obstacle); put(o, "a", area); put(o, "l", list); put(o, "u", unit);
            put(o, "r", repeat); put(o, "pt", partner);
            if (horizon != 0) o.put("h", horizon);
            if (due != 0) o.put("d", due);
            if (dueTime) o.put("dt", true);
            if (remind != 0) o.put("rm", remind);
            if (minutes != 0) o.put("m", minutes);
            if (energy != 0) o.put("e", energy);
            if (importance != 0) o.put("i", importance);
            if (effort != 0) o.put("ef", effort);
            putD(o, "tg", target);
            putD(o, "c", current);
            if (streak != 0) o.put("st", streak);
            if (best != 0) o.put("bs", best);
            if (misses != 0) o.put("ms", misses);
            if (lastDone != 0) o.put("ld", lastDone);
            o.put("cr", created);
            if (updated != 0) o.put("up", updated);
            if (completed != 0) o.put("co", completed);
            if (touched != 0) o.put("to", touched);
            putD(o, "o", order);
            if (key) o.put("key", true);
            if (keyDone) o.put("kd", true);
            if (fadeDays != 0) o.put("f", fadeDays);
            if (postponed != 0) o.put("pp", postponed);
            if (spent != 0) o.put("sp", spent);
            if (ai != null && ai.length() > 0) o.put("ai", ai);
            if (!tags.isEmpty()) o.put("tags", new JSONArray(tags));
        } catch (JSONException ignored) {
        }
        return o;
    }

    /** JSON has no NaN/Infinity: put() would throw and drop every field after it, so skip them. */
    private static void putD(JSONObject o, String k, double v) throws JSONException {
        if (v != 0 && !Double.isNaN(v) && !Double.isInfinite(v)) o.put(k, v);
    }

    private static void put(JSONObject o, String k, String v) throws JSONException {
        if (v != null && v.length() > 0) o.put(k, v);
    }

    public static Item fromJson(JSONObject o) {
        Item i = new Item();
        readInto(i, o);
        return i;
    }

    private static void readInto(Item i, JSONObject o) {
        i.id = o.optLong("id");
        i.parent = o.optLong("p");
        i.kind = o.optInt("k");
        i.status = o.optInt("s");
        i.title = str(o, "t"); i.notes = str(o, "n"); i.why = str(o, "why"); i.who = str(o, "who");
        i.ifThen = str(o, "if"); i.obstacle = str(o, "ob"); i.area = str(o, "a"); i.list = str(o, "l");
        i.unit = str(o, "u"); i.repeat = str(o, "r"); i.partner = str(o, "pt");
        i.horizon = o.optInt("h");
        i.due = o.optLong("d");
        i.dueTime = o.optBoolean("dt");
        i.remind = o.optLong("rm");
        i.minutes = o.optInt("m");
        i.energy = o.optInt("e");
        i.importance = o.optInt("i");
        i.effort = o.optInt("ef");
        i.target = o.optDouble("tg", 0);
        i.current = o.optDouble("c", 0);
        i.streak = o.optInt("st"); i.best = o.optInt("bs"); i.misses = o.optInt("ms");
        i.lastDone = o.optLong("ld");
        i.created = o.optLong("cr"); i.updated = o.optLong("up"); i.completed = o.optLong("co"); i.touched = o.optLong("to");
        i.order = o.optDouble("o", 0);
        i.key = o.optBoolean("key");
        i.keyDone = o.optBoolean("kd");
        i.fadeDays = o.optInt("f");
        i.postponed = o.optInt("pp");
        i.spent = o.optInt("sp");
        i.ai = o.optJSONObject("ai");
        JSONArray t = o.optJSONArray("tags");
        if (t != null) for (int k = 0; k < t.length(); k++) {
            String g = t.isNull(k) ? "" : t.optString(k, "").trim(); // a JSON null read back as the tag "null"
            if (g.length() > 0 && !i.hasTag(g)) i.tags.add(g);
        }
        if (Double.isNaN(i.target)) i.target = 0;
        if (Double.isNaN(i.current)) i.current = 0;
        if (Double.isNaN(i.order)) i.order = 0;
        // An imported or hand-edited file may hold values the screens index arrays with.
        i.kind = in(i.kind, NOTE); i.status = in(i.status, FADED); i.horizon = in(i.horizon, H_SOMEDAY);
        i.energy = in(i.energy, 3); i.importance = in(i.importance, 5); i.effort = in(i.effort, 5);
        i.minutes = Math.max(0, i.minutes); i.fadeDays = Math.max(0, i.fadeDays); i.spent = Math.max(0, i.spent);
    }

    private static int in(int v, int max) { return v < 0 || v > max ? 0 : v; }

    static String str(JSONObject o, String k) {
        if (!o.has(k) || o.isNull(k)) return "";
        return o.optString(k, "");
    }

    /** Deep copy: the AI cache is cloned too, so changing the copy never touches the original. */
    public Item copy() {
        Item c = fromJson(toJson());
        if (c.ai != null) {
            try { c.ai = new JSONObject(c.ai.toString()); } catch (JSONException e) { c.ai = null; }
        }
        return c;
    }

    /**
     * Take every field from src (a deep copy, like copy()). Editing in place keeps this object the
     * one the store, open screens and undo snapshots all point to.
     */
    public void set(Item src) {
        if (src == this) return;
        Item c = src.copy();
        tags.clear();
        readInto(this, c.toJson());
        ai = c.ai;
    }

    /** AI score for a criterion key, or -1 when unknown. */
    public double aiScore(String criterion) {
        if (ai == null) return -1;
        JSONObject s = ai.optJSONObject(criterion);
        return s == null ? -1 : s.optDouble("s", -1);
    }

    public String aiReason(String criterion) {
        if (ai == null) return "";
        JSONObject s = ai.optJSONObject(criterion);
        return s == null ? "" : str(s, "r");
    }

    public void setAi(String criterion, double score, String reason) {
        try {
            if (ai == null) ai = new JSONObject();
            JSONObject s = new JSONObject();
            s.put("s", score);
            if (reason != null && reason.length() > 0) s.put("r", reason);
            ai.put(criterion, s);
            // keep the cache bounded
            // (key order is not guaranteed, so never evict the criterion just written)
            if (ai.length() > 12) {
                Iterator<String> it = ai.keys();
                String drop = null;
                while (it.hasNext() && drop == null) {
                    String k = it.next();
                    if (!k.equals(criterion)) drop = k;
                }
                if (drop != null) ai.remove(drop);
            }
        } catch (JSONException ignored) {
        }
    }

    public boolean hasTag(String t) {
        for (String s : tags) if (s.equalsIgnoreCase(t)) return true;
        return false;
    }
}
