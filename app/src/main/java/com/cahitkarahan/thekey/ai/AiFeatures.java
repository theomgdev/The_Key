package com.cahitkarahan.thekey.ai;

import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Score;
import com.cahitkarahan.thekey.core.Store;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the AI does for The Key: prompt building and defensive parsing. Pure Java (no Android
 * UI), so every parser is unit-tested against the messy answers real models give: fenced
 * code, prose around the JSON, numbers as strings, missing fields, invented ids.
 *
 * Build prompts on the UI thread (they read the store), send them from a background thread,
 * parse there, and apply results back on the UI thread.
 */
public final class AiFeatures {
    private AiFeatures() { }

    /** Opening of the fenced block that carries proposed changes in a chat reply. */
    public static final String ACTIONS_FENCE = "```actions";
    public static final int SCORE_BATCH = 40;
    static final int MAX_SNAPSHOT = 80;

    public static final String OP_ADD = "add", OP_UPDATE = "update", OP_COMPLETE = "complete",
            OP_DELETE = "delete", OP_MOVE = "move";

    // ------------------------------------------------------------------ results

    public static final class Smart {
        public String title = "", unit = "", due = "", why = "", explain = "";
        public double target;
    }

    public static final class Step {
        public String title = "";
        public int minutes;
    }

    public static final class Estimate {
        public int minutes, energy, importance;
        public String reason = "";
    }

    public static final class Scored {
        public long id;
        public int score;
        public String reason = "";
    }

    /** One change the assistant proposes. id is 0 for add; ref names a new item for later parents. */
    public static final class Action {
        public String op = "", ref = "";
        public long id;
        public JSONObject fields = new JSONObject();
    }

    public static final class Reply {
        public String text = "";
        public List<Action> actions = new ArrayList<Action>();
    }

    public static final class Pick {
        public long id;
        public String reason = "";
    }

    // ------------------------------------------------------------------ shared prompt bits

    /** The user's language, for "answer in ...". Follows the app language (App sets the default locale). */
    public static String language() {
        Locale l = Locale.getDefault();
        String name = l.getDisplayLanguage(Locale.ENGLISH);
        return name == null || name.length() == 0 ? "English" : name;
    }

    private static String base() {
        return "You help inside The Key, a calm goals and to-do app built on Jim Rohn's method "
                + "(SMART goals, 1/3/5/10-year horizons, the WHY, plan tomorrow tonight) and behaviour research "
                + "(implementation intentions, the 2-minute rule, small wins). Be warm, concrete and brief. "
                + "Today is " + Dates.ymd(Dates.now()) + " (" + weekday() + "). "
                + "Write every human-readable text in " + language() + "; keep JSON keys in English.";
    }

    private static String weekday() {
        String[] d = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        return d[com.cahitkarahan.thekey.core.Repeat.iso(Dates.now()) - 1];
    }

    private static List<AiMessage> msgs(String system, String user) {
        List<AiMessage> m = new ArrayList<AiMessage>();
        m.add(new AiMessage(AiMessage.SYSTEM, system));
        m.add(new AiMessage(AiMessage.USER, user));
        return m;
    }

    static final String[] KINDS = {"task", "goal", "habit", "note"};
    static final String[] HORIZONS = {"none", "today", "week", "month", "1y", "3y", "5y", "10y", "someday"};

    /** One compact line per item. shareLess keeps titles only (plus the id the AI must echo). */
    static String line(Item it, Store st, boolean shareLess) {
        StringBuilder b = new StringBuilder();
        b.append(it.id).append(" | ").append(KINDS[clamp(it.kind, 0, 3)]).append(" | ").append(cut(it.title, 80));
        if (shareLess) return b.toString();
        if (it.key) b.append(" | KEY");
        if (it.due > 0) b.append(" | due ").append(Dates.ymd(it.due));
        if (it.horizon > 0 && it.horizon < HORIZONS.length) b.append(" | ").append(HORIZONS[it.horizon]);
        if (it.minutes > 0) b.append(" | ").append(it.minutes).append("m");
        if (it.importance > 0) b.append(" | imp ").append(it.importance);
        if (it.energy > 0) b.append(" | energy ").append(it.energy);
        if (it.area.length() > 0) b.append(" | ").append(it.area);
        if (it.repeat.length() > 0) b.append(" | repeat ").append(it.repeat);
        if (it.target > 0) b.append(" | ").append(num(it.current)).append("/").append(num(it.target)).append(' ').append(it.unit);
        if (it.parent != 0) b.append(" | parent ").append(it.parent);
        if (it.postponed >= 2) b.append(" | postponed ").append(it.postponed).append("x");
        return b.toString();
    }

    private static String num(double v) {
        return v == Math.floor(v) && Math.abs(v) < 1e12 ? String.valueOf((long) v) : String.valueOf(v);
    }

    private static String about(Item it, Item goal) {
        StringBuilder b = new StringBuilder();
        b.append("Item (").append(KINDS[clamp(it.kind, 0, 3)]).append("): ").append(cut(it.title, 200)).append('\n');
        if (it.why.length() > 0) b.append("Why: ").append(cut(it.why, 300)).append('\n');
        if (it.notes.length() > 0) b.append("Notes: ").append(cut(it.notes, 300)).append('\n');
        if (it.due > 0) b.append("Due: ").append(Dates.ymd(it.due)).append('\n');
        if (it.horizon > 0 && it.horizon < HORIZONS.length) b.append("Horizon: ").append(HORIZONS[it.horizon]).append('\n');
        if (it.target > 0) b.append("Measure: ").append(num(it.current)).append(" of ").append(num(it.target)).append(' ').append(it.unit).append('\n');
        if (it.minutes > 0) b.append("Estimate: ").append(it.minutes).append(" min\n");
        if (it.area.length() > 0) b.append("Life area: ").append(it.area).append('\n');
        if (goal != null && goal != it) {
            b.append("It serves the goal: ").append(cut(goal.title, 200)).append('\n');
            if (goal.why.length() > 0) b.append("Goal's why: ").append(cut(goal.why, 300)).append('\n');
        }
        return b.toString();
    }

    // ------------------------------------------------------------------ smartify

    public static List<AiMessage> smartifyPrompt(Item it, Item goal) {
        String sys = base() + "\nRewrite the user's item so it is SMART: Specific, Measurable, Achievable, Relevant, "
                + "Time-bound. Keep their intent and voice, under 90 characters, no quotes, no emoji. "
                + "Suggest a numeric target and unit only when it truly helps, a due date only if a deadline fits, "
                + "and a one-sentence WHY only if the item has none.\n"
                + "Reply with ONE JSON object and nothing else:\n"
                + "{\"title\":\"...\",\"target\":number or null,\"unit\":\"...\",\"due\":\"yyyy-mm-dd\" or \"\","
                + "\"why\":\"...\" or \"\",\"explain\":\"one short line on what you changed\"}";
        return msgs(sys, about(it, goal));
    }

    /** Null when the answer has no usable title. */
    public static Smart parseSmart(String reply) {
        JSONObject o = object(reply);
        if (o == null) return null;
        Smart s = new Smart();
        s.title = text(o, 140, "title", "smart_title", "rewrite", "suggestion");
        if (s.title.length() == 0) return null;
        double t = number(o.opt("target"), 0);
        if (t > 0 && t < 1e9) {
            s.target = t;
            s.unit = text(o, 24, "unit");
        }
        String due = text(o, 20, "due", "deadline", "date");
        long d = due.length() >= 10 ? Dates.parseYmd(due) : 0;
        if (d > 0 && Dates.startOfDay(d) >= Dates.today()) s.due = Dates.ymd(d);
        s.why = text(o, 240, "why", "reason_why");
        s.explain = text(o, 200, "explain", "explanation", "note", "reason");
        return s;
    }

    // ------------------------------------------------------------------ breakdown

    public static List<AiMessage> breakdownPrompt(Item it, Item goal, List<Item> existingSteps) {
        StringBuilder u = new StringBuilder(about(it, goal));
        if (existingSteps != null && !existingSteps.isEmpty()) {
            u.append("Steps it already has (do not repeat them):\n");
            int n = 0;
            for (Item c : existingSteps) {
                if (n++ >= 20) break;
                u.append("- ").append(cut(c.title, 80)).append(c.status == Item.DONE ? " (done)" : "").append('\n');
            }
        }
        String sys = base() + "\nBreak the item into 3 to 8 concrete next steps, in order. Each step starts with a verb, "
                + "is doable in one sitting and under 70 characters. The first step must be tiny (under 2 minutes, "
                + "the 2-minute rule) so starting is easy. Estimate minutes for each.\n"
                + "Reply with ONE JSON object and nothing else:\n"
                + "{\"steps\":[{\"title\":\"...\",\"minutes\":number}]}";
        return msgs(sys, u.toString());
    }

    /** Up to 8 steps; empty list when nothing usable came back. */
    public static List<Step> parseSteps(String reply) {
        List<Step> out = new ArrayList<Step>();
        Object r = root(reply);
        JSONArray a = r instanceof JSONArray ? (JSONArray) r : null;
        if (r instanceof JSONObject) {
            JSONObject o = (JSONObject) r;
            a = o.optJSONArray("steps");
            if (a == null) a = o.optJSONArray("next_steps");
            if (a == null) a = firstArray(o);
        }
        if (a == null) return out;
        Set<String> seen = new HashSet<String>();
        for (int i = 0; i < a.length() && out.size() < 8; i++) {
            Object v = a.opt(i);
            Step s = new Step();
            if (v instanceof String) s.title = clean((String) v, 100);
            else if (v instanceof JSONObject) {
                JSONObject o = (JSONObject) v;
                s.title = text(o, 100, "title", "step", "name", "text");
                s.minutes = clamp((int) Math.round(number(first(o, "minutes", "min", "estimate", "duration"), 0)), 0, 480);
            }
            if (s.title.length() == 0 || !seen.add(s.title.toLowerCase(Locale.ROOT))) continue;
            out.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------ estimate

    public static List<AiMessage> estimatePrompt(Item it, Item goal) {
        String sys = base() + "\nEstimate this item honestly for an ordinary person: minutes of focused work "
                + "(for a habit: one session), energy it needs (1 low, 2 medium, 3 high) and importance for the "
                + "person's life (1 to 5, 5 = changes their life, judged by its goal and why).\n"
                + "Reply with ONE JSON object and nothing else:\n"
                + "{\"minutes\":number,\"energy\":1-3,\"importance\":1-5,\"reason\":\"one short line\"}";
        return msgs(sys, about(it, goal));
    }

    /** Null unless at least one of the three numbers is usable. */
    public static Estimate parseEstimate(String reply) {
        JSONObject o = object(reply);
        if (o == null) return null;
        Estimate e = new Estimate();
        e.minutes = clamp((int) Math.round(number(first(o, "minutes", "min", "time", "duration"), 0)), 0, 1440);
        e.energy = clamp((int) Math.round(number(o.opt("energy"), 0)), 0, 3);
        e.importance = clamp((int) Math.round(number(o.opt("importance"), 0)), 0, 5);
        e.reason = text(o, 200, "reason", "why", "explain");
        if (e.reason.length() == 0) {
            Object rs = o.opt("reasons");
            if (rs instanceof JSONObject) {
                StringBuilder b = new StringBuilder();
                for (Iterator<String> k = ((JSONObject) rs).keys(); k.hasNext(); ) {
                    String v = ((JSONObject) rs).optString(k.next());
                    if (v.length() > 0) b.append(b.length() > 0 ? " " : "").append(v);
                }
                e.reason = clean(b.toString(), 200);
            } else if (rs instanceof JSONArray) e.reason = clean(((JSONArray) rs).optString(0), 200);
            else if (rs instanceof String) e.reason = clean((String) rs, 200);
        }
        if (e.minutes == 0 && e.energy == 0 && e.importance == 0) return null;
        return e;
    }

    // ------------------------------------------------------------------ categorize

    public static List<AiMessage> categorizePrompt(List<Item> items, boolean shareLess) {
        StringBuilder u = new StringBuilder("Items (id | kind | title ...):\n");
        for (Item it : items) u.append(line(it, null, shareLess)).append('\n');
        StringBuilder keys = new StringBuilder();
        for (String k : Areas.KEYS) keys.append(keys.length() > 0 ? ", " : "").append(k);
        String sys = base() + "\nPut each item in one life area. Areas: " + keys
                + " (things = home and possessions, growth = personal growth, giving = contribution, joy = fun).\n"
                + "Reply with ONE JSON object and nothing else: {\"areas\":{\"<id>\":\"<area>\"}}";
        return msgs(sys, u.toString());
    }

    /** id -> area key, only for asked ids and known areas. */
    public static Map<Long, String> parseAreas(String reply, List<Item> asked) {
        Map<Long, String> out = new HashMap<Long, String>();
        Set<Long> ids = ids(asked);
        Object r = root(reply);
        if (r instanceof JSONObject) {
            JSONObject o = (JSONObject) r;
            JSONObject m = o.optJSONObject("areas");
            JSONArray a = o.optJSONArray("areas");
            if (a == null) a = o.optJSONArray("items");
            if (m == null && a == null) m = o;
            if (m != null) for (Iterator<String> k = m.keys(); k.hasNext(); ) {
                String key = k.next();
                put(out, ids, parseId(key), m.optString(key));
            }
            if (a != null) r = a;
        }
        if (r instanceof JSONArray) {
            JSONArray a = (JSONArray) r;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) put(out, ids, parseId(o.opt("id")), o.optString("area"));
            }
        }
        return out;
    }

    private static void put(Map<Long, String> out, Set<Long> ids, long id, String area) {
        String a = area == null ? "" : area.trim().toLowerCase(Locale.ROOT);
        if (Areas.index(a) < 0) a = Areas.fromWord(a);
        if (ids.contains(id) && a.length() > 0) out.put(id, a);
    }

    // ------------------------------------------------------------------ score by a criterion

    /** One message list per batch of at most {@link #SCORE_BATCH} items. */
    public static List<List<AiMessage>> scorePrompts(List<Item> items, String criterion, Store st, boolean shareLess) {
        List<List<AiMessage>> out = new ArrayList<List<AiMessage>>();
        String sys = base() + "\nScore each item from 0 to 100 for this criterion: \"" + cut(criterion, 80) + "\". "
                + "Use the whole range so the order is clear, judge each item on its own, and give a reason "
                + "of at most 60 characters.\n"
                + "Reply with ONE JSON object and nothing else: {\"scores\":[{\"id\":number,\"score\":0-100,\"reason\":\"...\"}]}";
        for (int i = 0; i < items.size(); i += SCORE_BATCH) {
            StringBuilder u = new StringBuilder("Items (id | kind | title ...):\n");
            for (Item it : items.subList(i, Math.min(items.size(), i + SCORE_BATCH))) {
                u.append(line(it, st, shareLess));
                if (!shareLess && st != null) {
                    Item g = st.goalOf(it);
                    if (g != null) u.append(" | goal: ").append(cut(g.title, 60));
                }
                u.append('\n');
            }
            out.add(msgs(sys, u.toString()));
        }
        return out;
    }

    /** Scores for asked ids only, 0..100, reasons cut to 60 chars. */
    public static List<Scored> parseScores(String reply, List<Item> asked) {
        List<Scored> out = new ArrayList<Scored>();
        Set<Long> ids = ids(asked), done = new HashSet<Long>();
        Object r = root(reply);
        JSONArray a = r instanceof JSONArray ? (JSONArray) r : null;
        if (r instanceof JSONObject) {
            JSONObject o = (JSONObject) r;
            a = o.optJSONArray("scores");
            if (a == null) a = o.optJSONArray("items");
            if (a == null) {
                JSONObject m = o.optJSONObject("scores");
                if (m == null) m = o;
                for (Iterator<String> k = m.keys(); k.hasNext(); ) {       // {"12": 80} or {"12": {...}}
                    String key = k.next();
                    Object v = m.opt(key);
                    Scored s = new Scored();
                    s.id = parseId(key);
                    if (v instanceof JSONObject) {
                        s.score = score(first((JSONObject) v, "score", "s", "value"));
                        s.reason = text((JSONObject) v, 60, "reason", "r", "why");
                    } else s.score = score(v);
                    if (s.score >= 0 && ids.contains(s.id) && done.add(s.id)) out.add(s);
                }
            }
        }
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Scored s = new Scored();
            s.id = parseId(o.opt("id"));
            s.score = score(first(o, "score", "s", "value"));
            s.reason = text(o, 60, "reason", "r", "why");
            if (s.score >= 0 && ids.contains(s.id) && done.add(s.id)) out.add(s);
        }
        return out;
    }

    private static int score(Object v) {
        if (v == null) return -1;
        double d = number(v, -1);
        if (d < 0) return -1;
        return clamp((int) Math.round(d), 0, 100);
    }

    // ------------------------------------------------------------------ what now

    /** Up to 30 open things that could be done now, best first by the transparent score. */
    public static List<Item> candidates(Store st, Set<Long> exclude) {
        List<Item> c = new ArrayList<Item>();
        for (Item i : st.items) {
            if (i.status != Item.OPEN || (exclude != null && exclude.contains(i.id))) continue;
            if (i.kind == Item.TASK) c.add(i);
            else if (i.kind == Item.HABIT && st.isToday(i) && !st.doneToday(i)) c.add(i);
        }
        Score.sort(c, Score.SMART, false, st.lookup);
        return c.size() > 30 ? new ArrayList<Item>(c.subList(0, 30)) : c;
    }

    public static List<AiMessage> whatNowPrompt(List<Item> cands, Store st, int energy, int minutesFree, boolean shareLess) {
        StringBuilder u = new StringBuilder();
        u.append("My energy right now: ").append(energy <= 1 ? "low" : energy == 2 ? "medium" : "high")
                .append(". Free time: ").append(minutesFree).append(" minutes.\nOptions (id | kind | title ...):\n");
        for (Item it : cands) {
            u.append(line(it, st, shareLess));
            if (!shareLess) {
                Item g = st.goalOf(it);
                if (g != null) u.append(" | goal: ").append(cut(g.title, 60));
            }
            u.append('\n');
        }
        String sys = base() + "\nPick the ONE option that is the best use of the next block of time: it fits the "
                + "free time and energy, moves an important goal, and respects deadlines and the Key task. "
                + "The reason speaks to the person (\"you\"), one encouraging sentence under 140 characters.\n"
                + "Reply with ONE JSON object and nothing else: {\"id\":number,\"reason\":\"...\"}";
        return msgs(sys, u.toString());
    }

    /** Null when the answer names no listed option. */
    public static Pick parsePick(String reply, List<Item> cands) {
        Object r = root(reply);
        JSONObject o = r instanceof JSONObject ? (JSONObject) r
                : r instanceof JSONArray ? ((JSONArray) r).optJSONObject(0) : null;
        if (o == null) return null;
        if (o.optJSONObject("pick") != null) o = o.optJSONObject("pick");
        Pick p = new Pick();
        p.id = parseId(first(o, "id", "item", "item_id"));
        if (!ids(cands).contains(p.id)) return null;
        p.reason = text(o, 200, "reason", "why", "explain");
        return p;
    }

    // ------------------------------------------------------------------ chat

    /**
     * System prompt with a compact model of the user's data and a bounded snapshot:
     * open goals (with why), today's list and up to {@link #MAX_SNAPSHOT} open items.
     * shareLess sends titles only.
     */
    public static String chatSystem(Store st, boolean shareLess) {
        StringBuilder b = new StringBuilder(base());
        b.append("\n\nYou are the user's planning partner. Help them choose, plan, break down and review. "
                + "Prefer one clear suggestion over long lists. Use short paragraphs or a few bullet points, "
                + "no tables, no headings. Never show item ids to the user.\n\n"
                + "DATA MODEL: items have a kind (task, goal, habit, note). Goals have a horizon (week, month, 1y, 3y, "
                + "5y, 10y, someday) and a WHY. Tasks are steps; \"parent\" links a step to a goal. KEY marks the one "
                + "task that makes today a win (only one). Habits repeat: d daily, wd weekdays, w:1,3,5 on weekdays "
                + "(1=Mon..7=Sun), n:3 every 3 days, m:15 monthly on day 15, y yearly. Importance 1-5, minutes, "
                + "energy 1-3, area one of ");
        for (int i = 0; i < Areas.KEYS.length; i++) b.append(i > 0 ? ", " : "").append(Areas.KEYS[i]);
        b.append(".\n\nCHANGING DATA: only when the user asks for changes or agrees to your suggestion, end your "
                + "message with exactly one block like this (the app shows it as a checklist the user approves):\n"
                + ACTIONS_FENCE + "\n{\"actions\":[{\"op\":\"add\",\"ref\":\"g1\",\"fields\":{\"title\":\"...\",\"kind\":\"goal\",\"horizon\":\"1y\",\"why\":\"...\"}},"
                + "{\"op\":\"add\",\"fields\":{\"title\":\"...\",\"parent\":\"g1\",\"due\":\"yyyy-mm-dd\",\"minutes\":15}},"
                + "{\"op\":\"update\",\"id\":12,\"fields\":{\"importance\":4}},{\"op\":\"complete\",\"id\":7},"
                + "{\"op\":\"move\",\"id\":9,\"fields\":{\"due\":\"yyyy-mm-dd\"}},{\"op\":\"delete\",\"id\":3}]}\n```\n"
                + "ops: add, update, complete, delete, move. fields: title, kind, due (yyyy-mm-dd or \"\" to clear), "
                + "minutes, importance, area, parent (an id or a ref), horizon (today, week, month, 1y, 3y, 5y, 10y, "
                + "someday), why, repeat, key (true/false). Use only ids listed below. Describe the changes in "
                + "plain words before the block.\n\n");
        b.append("USER'S DATA").append(shareLess ? " (titles only, by the user's choice)" : "").append(":\n");
        List<Item> goals = st.of(Item.GOAL, true);
        b.append("Open goals:\n");
        if (goals.isEmpty()) b.append("(none)\n");
        int n = 0;
        Set<Long> listed = new HashSet<Long>();
        for (Item g : goals) {
            if (n++ >= 25) break;
            listed.add(g.id);
            b.append("- ").append(line(g, st, shareLess));
            if (!shareLess) {
                b.append(" | progress ").append(Math.round(st.progress(g) * 100)).append('%');
                if (g.why.length() > 0) b.append(" | why: ").append(cut(g.why, 120));
            }
            b.append('\n');
        }
        List<Item> today = st.today();
        b.append("Today:\n");
        if (today.isEmpty()) b.append("(nothing planned)\n");
        for (Item t : today) {
            if (listed.size() >= MAX_SNAPSHOT) break;
            listed.add(t.id);
            b.append("- ").append(line(t, st, shareLess)).append('\n');
        }
        b.append("Done today: ").append(st.doneOn(Dates.today()).size())
                .append(". Done in the last 7 days: ")
                .append(st.doneBetween(Dates.addDays(Dates.today(), -6), Dates.addDays(Dates.today(), 1))).append(".\n");
        // a few recent wins, so "review my week" has something real to talk about
        long weekAgo = Dates.addDays(Dates.today(), -6);
        int wins = 0;
        for (Item i : st.items) {
            if (wins >= 15) break;
            if (i.status == Item.DONE && i.completed >= weekAgo && i.kind != Item.NOTE) {
                if (wins++ == 0) b.append("Recently done:\n");
                b.append("- ").append(cut(i.title, 80)).append(" (").append(Dates.ymd(i.completed)).append(")\n");
            }
        }
        List<Item> rest = new ArrayList<Item>();
        for (Item i : st.items)
            if (i.status == Item.OPEN && i.kind != Item.NOTE && i.kind != Item.GOAL && !listed.contains(i.id)) rest.add(i);
        Score.sort(rest, Score.SMART, false, st.lookup);
        if (!rest.isEmpty()) b.append("Other open tasks and habits:\n");
        int more = 0;
        for (Item i : rest) {
            if (listed.size() >= MAX_SNAPSHOT) { more++; continue; }
            listed.add(i.id);
            b.append("- ").append(line(i, st, shareLess)).append('\n');
        }
        if (more > 0) b.append("(").append(more).append(" more not shown)\n");
        return b.toString();
    }

    /** What to show while a reply streams in: the text without the (partial) actions block. */
    public static String visibleText(String partial) {
        if (partial == null) return "";
        int f = partial.indexOf(ACTIONS_FENCE);
        String s = f >= 0 ? partial.substring(0, f) : partial;
        // hide a fence that is still arriving ("`", "``", "```act")
        for (int k = Math.min(ACTIONS_FENCE.length() - 1, s.length()); k > 0; k--) {
            if (s.endsWith(ACTIONS_FENCE.substring(0, k))) { s = s.substring(0, s.length() - k); break; }
        }
        return s.replaceAll("\\s+$", "");
    }

    /** Splits a full reply into text and proposed actions. Never throws. */
    public static Reply parseReply(String full) {
        Reply r = new Reply();
        if (full == null) return r;
        String text = full, block = null;
        int f = full.indexOf(ACTIONS_FENCE);
        if (f >= 0) {
            text = full.substring(0, f);
            block = full.substring(f + ACTIONS_FENCE.length());
        } else {
            // a model may use ```json for the block; take it only when it really holds actions
            int j = full.lastIndexOf("```json");
            if (j >= 0 && full.indexOf("\"actions\"", j) > 0) {
                text = full.substring(0, j);
                block = full.substring(j + 7);
            } else if (full.trim().startsWith("{")) {
                // some providers answer the whole turn as JSON: {"reply": "...", "actions": [...]}
                JSONObject o = object(full);
                if (o != null && (o.has("reply") || o.has("text") || o.has("message"))) {
                    r.text = text(o, 20000, "reply", "text", "message");
                    r.actions = actions(o.optJSONArray("actions"));
                    return r;
                }
            }
        }
        r.text = rtrim(text);
        if (block != null) {
            Object v = root(block);
            JSONArray a = v instanceof JSONArray ? (JSONArray) v
                    : v instanceof JSONObject ? ((JSONObject) v).optJSONArray("actions") : null;
            r.actions = actions(a);
        }
        return r;
    }

    private static final Set<String> OPS = new HashSet<String>();
    static {
        OPS.add(OP_ADD); OPS.add(OP_UPDATE); OPS.add(OP_COMPLETE); OPS.add(OP_DELETE); OPS.add(OP_MOVE);
    }

    static List<Action> actions(JSONArray a) {
        List<Action> out = new ArrayList<Action>();
        if (a == null) return out;
        for (int i = 0; i < a.length() && out.size() < 30; i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Action x = new Action();
            x.op = o.optString("op", o.optString("action")).trim().toLowerCase(Locale.ROOT);
            if (x.op.equals("create") || x.op.equals("new")) x.op = OP_ADD;
            if (x.op.equals("edit") || x.op.equals("change")) x.op = OP_UPDATE;
            if (x.op.equals("done") || x.op.equals("finish")) x.op = OP_COMPLETE;
            if (x.op.equals("remove")) x.op = OP_DELETE;
            if (!OPS.contains(x.op)) continue;
            x.id = parseId(o.opt("id"));
            x.ref = o.optString("ref", "").trim();
            JSONObject fl = o.optJSONObject("fields");
            if (fl == null) {                       // flattened: {"op":"add","title":"..."}
                fl = new JSONObject();
                for (Iterator<String> k = o.keys(); k.hasNext(); ) {
                    String key = k.next();
                    if (!key.equals("op") && !key.equals("action") && !key.equals("id") && !key.equals("ref"))
                        try { fl.put(key, o.opt(key)); } catch (JSONException ignored) { }
                }
            }
            x.fields = fl;
            if (x.op.equals(OP_ADD) && clean(fl.optString("title"), 200).length() == 0) continue;
            if (!x.op.equals(OP_ADD) && x.id <= 0) continue;
            out.add(x);
        }
        return out;
    }

    /**
     * Applies proposed fields to an item, ignoring anything invalid. parent may be an id or a
     * ref of an item added earlier in the same batch. Returns true if anything changed.
     */
    public static boolean applyFields(Item it, JSONObject f, Store st, Map<String, Long> refs) {
        if (f == null) return false;
        boolean ch = false;
        String t = clean(f.optString("title", ""), 200);
        if (f.has("title") && t.length() > 0 && !t.equals(it.title)) { it.title = t; ch = true; }
        if (f.has("kind")) {
            int k = indexOf(KINDS, f.optString("kind"));
            if (k >= 0 && k != it.kind) { it.kind = k; ch = true; }
        }
        if (f.has("due")) {
            String d = f.optString("due", "").trim();
            long v = d.length() >= 10 ? Dates.parseYmd(d) : 0;
            if (d.length() == 0 || "null".equals(d) || f.isNull("due")) { if (it.due != 0) { it.due = 0; it.dueTime = false; ch = true; } }
            else if (v > 0) {
                v = d.length() >= 16 ? v : Dates.startOfDay(v);
                if (v != it.due) { it.due = v; it.dueTime = d.length() >= 16; ch = true; }
                if (it.horizon == Item.H_TODAY && Dates.startOfDay(v) != Dates.today()) it.horizon = Item.H_NONE;
            }
        }
        if (f.has("minutes")) {
            int m = clamp((int) Math.round(number(f.opt("minutes"), -1)), -1, 1440);
            if (m >= 0 && m != it.minutes) { it.minutes = m; ch = true; }
        }
        if (f.has("importance")) {
            int m = (int) Math.round(number(f.opt("importance"), -1));
            if (m >= 1 && m <= 5 && m != it.importance) { it.importance = m; ch = true; }
        }
        if (f.has("energy")) {
            int m = (int) Math.round(number(f.opt("energy"), -1));
            if (m >= 1 && m <= 3 && m != it.energy) { it.energy = m; ch = true; }
        }
        if (f.has("area")) {
            String a = f.optString("area", "").trim().toLowerCase(Locale.ROOT);
            if (Areas.index(a) < 0) a = Areas.fromWord(a);
            if (a.length() > 0 && !a.equals(it.area)) { it.area = a; ch = true; }
        }
        if (f.has("horizon")) {
            int h = indexOf(HORIZONS, f.optString("horizon"));
            if (h >= 0 && h != it.horizon) { it.horizon = h; ch = true; }
        }
        if (f.has("why")) {
            String w = clean(f.optString("why", ""), 400);
            if (w.length() > 0 && !w.equals(it.why)) { it.why = w; ch = true; }
        }
        if (f.has("repeat")) {
            String r = f.optString("repeat", "").trim();
            if ("none".equals(r) || "null".equals(r)) r = "";
            if ((r.length() == 0 || REPEAT.matcher(r).matches()) && !r.equals(it.repeat)) {
                it.repeat = r;
                if (r.length() > 0 && it.kind == Item.TASK) it.kind = Item.HABIT;
                ch = true;
            }
        }
        if (f.has("key")) {
            boolean k = f.optBoolean("key", false);
            if (k != it.key) { it.key = k; ch = true; }
        }
        if (f.has("parent")) {
            Object p = f.opt("parent");
            long pid = -1;                                    // -1: nothing usable, leave as is
            if (p == null || JSONObject.NULL.equals(p)) pid = 0;
            else if (p instanceof Number) pid = ((Number) p).longValue();
            else if (p instanceof String) {
                String s = ((String) p).trim();
                if (refs != null && refs.containsKey(s)) pid = refs.get(s);
                else if (s.length() == 0 || "none".equals(s)) pid = 0;
                else if (s.matches("#?(id:)?\\s*\\d+")) pid = parseId(s);
            }
            boolean ok = pid == 0 || (pid > 0 && pid != it.id && (st == null || st.get(pid) != null));
            if (ok && pid != it.parent) {
                it.parent = pid;
                ch = true;
            }
        }
        if (f.has("target")) {
            double v = number(f.opt("target"), -1);
            if (v > 0 && v < 1e9 && v != it.target) { it.target = v; ch = true; }
        }
        if (f.has("unit")) {
            String u = clean(f.optString("unit", ""), 24);
            if (!u.equals(it.unit)) { it.unit = u; ch = true; }
        }
        return ch;
    }

    private static final Pattern REPEAT = Pattern.compile("d|wd|y|w:[1-7](,[1-7])*|n:\\d{1,3}|m:\\d{1,2}");

    // ------------------------------------------------------------------ JSON helpers

    /** Parsed root value (JSONObject or JSONArray) of the first JSON in the text, or null. */
    static Object root(String text) {
        String j = AiClient.extractJson(text);
        if (j == null) return null;
        try { return new JSONTokener(j).nextValue(); } catch (JSONException e) { return null; }
    }

    /** First JSON object (an array's first object counts too). */
    static JSONObject object(String text) {
        Object r = root(text);
        if (r instanceof JSONObject) return (JSONObject) r;
        if (r instanceof JSONArray) return ((JSONArray) r).optJSONObject(0);
        return null;
    }

    private static JSONArray firstArray(JSONObject o) {
        for (Iterator<String> k = o.keys(); k.hasNext(); ) {
            JSONArray a = o.optJSONArray(k.next());
            if (a != null) return a;
        }
        return null;
    }

    private static Object first(JSONObject o, String... keys) {
        for (String k : keys) if (o.has(k) && !o.isNull(k)) return o.opt(k);
        return null;
    }

    private static String text(JSONObject o, int max, String... keys) {
        Object v = first(o, keys);
        return v instanceof String || v instanceof Number ? clean(String.valueOf(v), max) : "";
    }

    private static final Pattern NUM = Pattern.compile("-?\\d+(?:[.,]\\d+)?");

    /** Number from a JSON value; strings like "25 min" or "4/5" give their first number. */
    static double number(Object v, double def) {
        if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            return Double.isNaN(d) || Double.isInfinite(d) ? def : d;
        }
        if (v instanceof String) {
            Matcher m = NUM.matcher((String) v);
            if (m.find()) try { return Double.parseDouble(m.group().replace(',', '.')); } catch (NumberFormatException ignored) { }
        }
        return def;
    }

    /** Item id from 12, "12", "id:12", "#12"; 0 when none. */
    static long parseId(Object v) {
        if (v instanceof Number) return ((Number) v).longValue();
        if (v instanceof String) {
            Matcher m = Pattern.compile("\\d+").matcher((String) v);
            if (m.find()) try { return Long.parseLong(m.group()); } catch (NumberFormatException ignored) { }
        }
        return 0;
    }

    private static Set<Long> ids(List<Item> items) {
        Set<Long> s = new HashSet<Long>();
        if (items != null) for (Item i : items) s.add(i.id);
        return s;
    }

    /** Trims, collapses whitespace, strips wrapping quotes and cuts to max chars. */
    static String clean(String s, int max) {
        if (s == null || "null".equals(s)) return "";
        s = s.replaceAll("\\s+", " ").trim();
        if (s.length() >= 2 && (s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"'
                || s.charAt(0) == '\u201C' && s.charAt(s.length() - 1) == '\u201D')) s = s.substring(1, s.length() - 1).trim();
        return cut(s, max);
    }

    static String cut(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        int end = Math.max(1, max - 1);
        if (Character.isHighSurrogate(s.charAt(end - 1))) end--;   // never split an emoji in half
        return s.substring(0, end).trim() + "\u2026";
    }

    private static int indexOf(String[] arr, String v) {
        if (v == null) return -1;
        v = v.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(v)) return i;
        return -1;
    }

    static int clamp(int v, int lo, int hi) { return v < lo ? lo : v > hi ? hi : v; }

    /** Trailing whitespace off, in linear time: a regex like \\s+$ backtracks on long model output. */
    static String rtrim(String t) {
        int e = t.length();
        while (e > 0 && Character.isWhitespace(t.charAt(e - 1))) e--;
        return t.substring(0, e);
    }
}
