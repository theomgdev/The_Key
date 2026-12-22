package com.cahitkarahan.thekey.core;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * All data of the app, in memory, persisted as one small JSON file.
 * Writes are atomic (temp file + rename) and the last 7 daily backups are kept.
 * Pure Java: no Android types, so it is unit tested on the JVM.
 */
public final class Store {
    public static final int VERSION = 2;
    public final List<Item> items = new ArrayList<Item>();
    /** Compass lists: [{k:key, n:name (custom only), e:emoji}]. */
    public JSONArray lists = new JSONArray();
    /** Small key/value bag for things that belong with the data (review dates, wins...). */
    public JSONObject meta = new JSONObject();
    private long nextId = 1;
    private File dir;
    public interface Listener { void onStoreChanged(); }
    private final List<Listener> listeners = new ArrayList<Listener>();
    public int version;

    public Store(File dir) { this.dir = dir; }

    // ---- persistence -----------------------------------------------------------
    public File file() { return new File(dir, "thekey.json"); }

    /**
     * Set by {@link #load()} when the data file could not be read: 1 = restored from the newest good
     * backup, 2 = nothing readable. The unreadable file is kept as thekey.json.bad either way.
     */
    public int recovered;

    /** @return true if a data file existed. */
    public boolean load() {
        recovered = 0;
        File f = file();
        if (!f.exists()) {
            File tmp = new File(dir, "thekey.json.tmp");
            if (tmp.exists()) f = tmp; else return false;
        }
        try {
            loadFile(f);
            return true;
        } catch (Exception e) {
            // Corrupt file: keep it aside (the next save would overwrite it) and fall back to the newest backup.
            File bad = new File(dir, "thekey.json.bad");
            bad.delete();
            f.renameTo(bad);
            File[] b = backups();
            for (int i = b.length - 1; i >= 0; i--) {
                try { loadFile(b[i]); recovered = 1; return true; } catch (Exception ignored) {}
            }
            recovered = 2;
            return false;
        }
    }

    private void loadFile(File file) throws Exception {
        JSONObject data = new JSONObject(read(file));
        // An empty array is valid. A missing or malformed one should trigger backup recovery.
        data.getJSONArray("items");
        fromJson(data);
    }

    public synchronized void fromJson(JSONObject o) {
        items.clear();
        version = o.optInt("v", VERSION);
        JSONArray a = o.optJSONArray("items");
        long max = 0;
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (x == null) continue;
            Item it = Item.fromJson(x);
            max = Math.max(max, it.id);
            items.add(it);
        }
        // Items without an id, or sharing one (a merged or hand-edited file), get a fresh id each:
        // two items with one id would edit, complete and delete each other.
        java.util.HashSet<Long> seen = new java.util.HashSet<Long>();
        for (Item it : items) {
            if (it.id <= 0 || !seen.add(it.id)) { it.id = ++max; seen.add(it.id); }
            if (it.parent == it.id) it.parent = 0; // its own parent would hide it from every list
        }
        nextId = max + 1;
        JSONArray l = o.optJSONArray("lists");
        lists = l != null ? l : new JSONArray();
        JSONObject m = o.optJSONObject("meta");
        meta = m != null ? m : new JSONObject();
    }

    /** What an import may do with a file: 0 = a backup of ours, 1 = not one, 2 = from a newer app version. */
    public static int check(JSONObject o) {
        // Every export since 2.0 carries "app"; a JSON with some "items" array from elsewhere is not ours.
        if (o == null || o.optJSONArray("items") == null || !"thekey".equals(o.optString("app"))) return 1;
        return o.optInt("v", VERSION) > VERSION ? 2 : 0; // a newer file would lose fields it has and we don't
    }

    public synchronized JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("v", VERSION);
            o.put("app", "thekey");
            o.put("saved", Dates.now());
            JSONArray a = new JSONArray();
            for (Item i : items) a.put(i.toJson());
            o.put("items", a);
            o.put("lists", lists);
            o.put("meta", meta);
        } catch (Exception ignored) {
        }
        return o;
    }

    /** Atomic save. Safe to call from a background thread (two saves never share the temp file). */
    public synchronized void save() throws Exception {
        String json = toJson().toString();
        dir.mkdirs();
        File tmp = new File(dir, "thekey.json.tmp");
        writeSynced(tmp, json);
        File f = file();
        // rename(2) replaces atomically on every Android version; delete + rename is the fallback
        // (load() reads the complete temp file if the process dies in between).
        if (!tmp.renameTo(f)) {
            f.delete();
            if (!tmp.renameTo(f)) throw new Exception("rename failed");
        }
        backupDaily(json);
    }

    private static void writeSynced(File f, String s) throws Exception {
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(s.getBytes("UTF-8"));
            out.flush();
            out.getFD().sync();
        } finally {
            out.close();
        }
    }

    private void backupDaily(String json) {
        try {
            File bd = new File(dir, "backups");
            bd.mkdirs();
            File b = new File(bd, "thekey-" + Dates.ymd(Dates.now()) + ".json");
            // A crash mid-write once left a cut-off backup that blocked the whole day's backup.
            if (!b.exists() || b.length() == 0) {
                File tmp = new File(dir, "backup.tmp"); // outside backups/, so it is never listed as one
                writeSynced(tmp, json);
                // Some filesystems cannot rename over an existing file. Only remove an empty backup.
                if (b.isFile() && b.length() == 0) b.delete();
                if (!tmp.renameTo(b)) tmp.delete();
            }
            File[] all = backups();
            for (int i = 0; i < all.length - 7; i++) all[i].delete();
        } catch (Exception ignored) {
        }
    }

    public File[] backups() {
        File[] b = new File(dir, "backups").listFiles();
        if (b == null) return new File[0];
        Arrays.sort(b);
        return b;
    }

    public static String read(File f) throws Exception { return read(new FileInputStream(f)); }

    public static String read(InputStream in) throws Exception {
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            String t = bo.toString("UTF-8");
            // A backup saved again by a Windows editor starts with a byte order mark, which JSON rejects.
            return t.length() > 0 && t.charAt(0) == '\uFEFF' ? t.substring(1) : t;
        } finally {
            in.close();
        }
    }

    // ---- listeners ----------------------------------------------------------------
    public void listen(Listener l) { if (!listeners.contains(l)) listeners.add(l); }
    public void unlisten(Listener l) { listeners.remove(l); }
    public void changed() { for (Listener l : new ArrayList<Listener>(listeners)) l.onStoreChanged(); }

    // ---- queries ----------------------------------------------------------------
    /** id -> position in {@link #items}; checked on every hit because screens edit the list directly. */
    private final java.util.HashMap<Long, Integer> index = new java.util.HashMap<Long, Integer>();

    public synchronized Item get(long id) {
        // Goal lookups while sorting call this for every item: a linear scan made 10k items sort slowly.
        if (id == 0) return null; // "no parent": every item gets an id when added or loaded
        Integer at = index.get(id);
        if (at != null && at < items.size() && items.get(at).id == id) return items.get(at);
        for (int k = 0; k < items.size(); k++) {
            if (items.get(k).id != id) continue;
            index.clear();
            for (int j = items.size() - 1; j >= 0; j--) index.put(items.get(j).id, j); // first one wins, as before
            return items.get(k);
        }
        return null;
    }

    public List<Item> children(long id) {
        List<Item> out = new ArrayList<Item>();
        for (Item i : items) if (i.parent == id && i.status != Item.FADED) out.add(i);
        Collections.sort(out, new java.util.Comparator<Item>() {
            public int compare(Item a, Item b) {
                // open first; closed ones (done, dropped) by order. Returning 0 for done vs dropped
                // broke the comparator contract and could crash TimSort on long lists.
                boolean ao = a.status == Item.OPEN, bo = b.status == Item.OPEN;
                if (ao != bo) return ao ? -1 : 1;
                return Double.compare(a.order, b.order);
            }
        });
        return out;
    }

    /** The goal an item serves (walks up parents). */
    public Item goalOf(Item it) {
        Item p = it == null ? null : get(it.parent);
        int guard = 0;
        while (p != null && guard++ < 20) {
            if (p.kind == Item.GOAL) return p;
            p = get(p.parent);
        }
        return null;
    }

    public final Score.GoalLookup lookup = new Score.GoalLookup() {
        public Item goalOf(Item it) { return Store.this.goalOf(it); }
    };

    /** Goal progress: measurable target if set, else share of finished steps. */
    public double progress(Item g) {
        if (g.target > 0) return g.progress();
        if (g.status == Item.DONE) return 1;
        List<Item> c = children(g.id);
        int n = 0, d = 0;
        for (Item i : c) {
            if (i.status == Item.DROPPED) continue;
            n++;
            if (i.status == Item.DONE) d++;
        }
        return n == 0 ? 0 : d / (double) n;
    }

    public List<Item> of(int kind, boolean openOnly) {
        List<Item> out = new ArrayList<Item>();
        for (Item i : items) if (i.kind == kind && (!openOnly || i.status == Item.OPEN)) out.add(i);
        return out;
    }

    /** Open, actionable tasks (not goals, not notes). */
    public List<Item> openTasks() {
        List<Item> out = new ArrayList<Item>();
        for (Item i : items) if (i.kind == Item.TASK && i.status == Item.OPEN) out.add(i);
        return out;
    }

    /** What belongs to today: overdue, due today, planned for today, key task. */
    public boolean isToday(Item i) {
        if (i.status != Item.OPEN || i.kind == Item.NOTE || i.kind == Item.GOAL) return false;
        if (i.kind == Item.HABIT) return Repeat.on(i.repeat, Dates.today(), i.created) || i.key;
        if (i.key && keyDay(i) == Dates.today()) return true;
        if (i.horizon == Item.H_TODAY) return true;
        return i.due > 0 && Dates.startOfDay(i.due) <= Dates.today();
    }

    public List<Item> today() {
        List<Item> out = new ArrayList<Item>();
        for (Item i : items) if (isToday(i)) out.add(i);
        Score.sort(out, Score.SMART, false, lookup);
        return out;
    }

    public List<Item> doneOn(long day) {
        List<Item> out = new ArrayList<Item>();
        long a = Dates.startOfDay(day), b = Dates.addDays(a, 1);
        for (Item i : items) {
            if (i.kind == Item.HABIT && i.lastDone >= a && i.lastDone < b) out.add(i);
            else if (i.status == Item.DONE && i.completed >= a && i.completed < b) out.add(i);
        }
        return out;
    }

    public int doneBetween(long from, long to) {
        int n = 0;
        for (Item i : items) if (i.status == Item.DONE && i.completed >= from && i.completed < to) n++;
        return n;
    }

    /**
     * The day a Key belongs to. A Key set tonight on a task due tomorrow is tomorrow's Key;
     * any other Key (no date, due today, overdue, habits) is today's.
     */
    public static long keyDay(Item i) {
        long today = Dates.today();
        if (i.kind == Item.HABIT || i.due <= 0) return today;
        return Math.max(Dates.startOfDay(i.due), today);
    }

    /** Today's Key. If a day rolled over with two (yesterday's unfinished and tonight's plan), the planned one wins. */
    public Item keyTask() {
        long today = Dates.today();
        Item best = null;
        for (Item i : items) {
            if (!i.key || i.status != Item.OPEN || (i.kind != Item.TASK && i.kind != Item.HABIT) || keyDay(i) != today) continue;
            if (best == null || planned(i) > planned(best)) best = i;
        }
        return best;
    }

    /** The day a Key was planned for; a habit's due is only its time of day, so it plans nothing. */
    private static long planned(Item i) { return i.kind == Item.HABIT || i.due <= 0 ? 0 : Dates.startOfDay(i.due); }

    /** One Key per day: drop the extra Keys that a new day leaves behind. Returns how many were cleared. */
    public synchronized int tidyKeys() {
        Item k = keyTask();
        if (k == null) return 0;
        int n = 0;
        long today = Dates.today();
        for (Item i : items) {
            if (i != k && i.key && (i.kind == Item.TASK || i.kind == Item.HABIT) && keyDay(i) == today) { i.key = false; n++; }
        }
        return n;
    }

    public boolean doneToday(Item h) { return h.lastDone >= Dates.today(); }

    /**
     * The streak as it stands today. The stored streak only changes on a check-in, so after two
     * missed days (or one, once the grace day is used) it would still show the old number.
     */
    public static int streakNow(Item h) {
        if (h.kind != Item.HABIT || h.streak < 1 || h.lastDone == 0) return 0;
        if (!Repeat.is(h.repeat)) return h.streak;
        // Count missed scheduled days, stopping as soon as the streak is surely gone (cheap on long gaps).
        int allowed = h.misses == 0 ? 1 : 0, missed = 0;
        long today = Dates.today();
        for (long d = Dates.addDays(Dates.startOfDay(h.lastDone), 1); d < today; d = Dates.addDays(d, 1)) {
            if (Repeat.on(h.repeat, d, h.created) && ++missed > allowed) return 0;
        }
        return h.streak;
    }

    // ---- mutations -------------------------------------------------------------------
    public synchronized Item add(Item i) {
        long now = Dates.now();
        if (i.id == 0) i.id = nextId++;
        else nextId = Math.max(nextId, i.id + 1);
        if (i.created == 0) i.created = now;
        i.updated = now;
        i.touched = now;
        if (i.order == 0) i.order = now / 1000.0;
        if (i.key) clearKeyExcept(i);
        items.add(i);
        return i;
    }

    public void touch(Item i) {
        i.updated = Dates.now();
        i.touched = i.updated;
        if (i.key) clearKeyExcept(i);
    }

    private void clearKeyExcept(Item k) {
        // Only one Key task per day (tonight's plan for tomorrow keeps today's Key). Goals and compass notes keep their own highlight.
        if (k.kind != Item.TASK && k.kind != Item.HABIT) return;
        long day = keyDay(k);
        for (Item i : items) if (i != k && i.key && (i.kind == Item.TASK || i.kind == Item.HABIT) && keyDay(i) == day) i.key = false;
    }

    /** Toggle completion. Habits count per day with a forgiving streak ("never miss twice"). */
    public synchronized void complete(Item i, boolean done) {
        long now = Dates.now();
        if (i.kind == Item.HABIT) {
            long today = Dates.today();
            if (done && i.lastDone < today) {
                // remember the state before today so an accidental tap can be undone exactly
                meta(i, "prevStreak", i.streak);
                meta(i, "prevMisses", i.misses);
                meta(i, "prevBest", i.best);
                int missed = i.lastDone == 0 ? 0 : Repeat.countBetween(i.repeat, Dates.addDays(i.lastDone, 1), today, i.created);
                if (i.lastDone == 0) i.streak = 1;
                else if (missed == 0) {
                    i.streak++;
                    if (i.streak % 7 == 0) i.misses = 0; // a clean week earns the grace back
                } else if (missed == 1 && i.misses == 0) { i.streak++; i.misses = 1; } // one grace day (kept even on day 7)
                else { i.streak = 1; i.misses = 0; }
                i.best = Math.max(i.best, i.streak);
                meta(i, "prevDone", i.lastDone);
                i.lastDone = now;
            } else if (!done && i.lastDone >= today) {
                if (meta.has("prevStreak" + i.id)) {
                    i.streak = (int) metaLong(i, "prevStreak");
                    i.misses = (int) metaLong(i, "prevMisses");
                    i.best = (int) metaLong(i, "prevBest");
                } else {
                    i.streak = Math.max(0, i.streak - 1); // data saved by an older version
                }
                i.lastDone = metaLong(i, "prevDone");
            }
        } else {
            i.status = done ? Item.DONE : Item.OPEN;
            i.completed = done ? now : 0;
            if (done && i.target > 0 && i.current < i.target && i.kind != Item.GOAL) i.current = i.target;
            i.keyDone = done && i.key && i.kind != Item.GOAL;
            if (done) i.key = i.kind == Item.GOAL && i.key;
        }
        touch(i);
    }

    private void meta(Item i, String k, long v) {
        try { meta.put(k + i.id, v); } catch (Exception ignored) {}
    }

    private long metaLong(Item i, String k) { return meta.optLong(k + i.id); }

    /** Remove an item and everything under it. Returns the removed items (for undo). */
    public synchronized List<Item> remove(Item root) {
        List<Item> gone = new ArrayList<Item>();
        collect(root, gone);
        items.removeAll(gone);
        return gone;
    }

    private void collect(Item it, List<Item> out) {
        out.add(it);
        for (Item c : new ArrayList<Item>(items)) if (c.parent == it.id && !out.contains(c)) collect(c, out);
    }

    public synchronized void restore(List<Item> gone) {
        for (Item i : gone) if (get(i.id) == null) items.add(i);
    }

    /** Postpone to a day; counts postponements so the app can ask what is in the way. */
    public void postpone(Item i, long day) {
        i.due = i.dueTime ? Dates.atTime(day, Dates.hour(i.due), Dates.minute(i.due)) : Dates.startOfDay(day);
        if (i.horizon == Item.H_TODAY) i.horizon = Item.H_NONE;
        i.postponed++;
        touch(i);
    }

    /**
     * Loss-aversion mode (opt-in). Untouched open tasks fade after N days.
     * vanish=false moves them to the "faded" graveyard; vanish=true deletes them for good.
     * @return how many faded
     */
    public synchronized int applyFading(int globalDays, boolean vanish) {
        long now = Dates.now();
        int n = 0;
        // A task whose steps are being worked on is alive even if the task itself was not touched.
        java.util.HashMap<Long, Long> kids = new java.util.HashMap<Long, Long>();
        for (Item c : items) {
            if (c.parent == 0) continue;
            Long t = kids.get(c.parent);
            long l = Math.max(c.touched, c.completed);
            if (t == null || l > t) kids.put(c.parent, l);
        }
        for (Item i : new ArrayList<Item>(items)) {
            if (i.status != Item.OPEN || i.kind != Item.TASK || i.key) continue;
            int days = i.fadeDays > 0 ? i.fadeDays : globalDays;
            if (days <= 0) continue;
            Long k = kids.get(i.id);
            long last = Math.max(Math.max(i.touched, i.created), k == null ? 0 : k);
            if (now - last > days * Dates.DAY) {
                n++;
                if (vanish) {
                    items.remove(i);
                    // its leftover steps (done ones, a Key) move up to the goal instead of pointing nowhere
                    for (Item c : items) if (c.parent == i.id) c.parent = i.parent;
                }
                else { i.status = Item.FADED; i.completed = now; }
            }
        }
        return n;
    }

    /** 0..1 how faded an item looks (for the UI), 0 = fresh. */
    public static double fade(Item i, int globalDays) {
        int days = i.fadeDays > 0 ? i.fadeDays : globalDays;
        if (days <= 0 || i.status != Item.OPEN || i.kind != Item.TASK || i.key) return 0;
        double age = (Dates.now() - Math.max(i.touched, i.created)) / (double) Dates.DAY;
        return Math.max(0, Math.min(1, (age - days * 0.5) / (days * 0.5)));
    }

    // ---- compass lists ----------------------------------------------------------
    public void ensureList(String key, String name, String emoji) {
        for (int i = 0; i < lists.length(); i++) {
            JSONObject o = lists.optJSONObject(i);
            if (o != null && key.equals(o.optString("k"))) return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("k", key);
            if (name != null && name.length() > 0) o.put("n", name);
            o.put("e", emoji);
            lists.put(o);
        } catch (Exception ignored) {
        }
    }

    public List<Item> listItems(String key) {
        List<Item> out = new ArrayList<Item>();
        for (Item i : items) if (i.kind == Item.NOTE && key.equals(i.list)) out.add(i);
        Collections.sort(out, new java.util.Comparator<Item>() {
            public int compare(Item a, Item b) {
                if (a.key != b.key) return a.key ? -1 : 1;
                return Double.compare(a.order, b.order);
            }
        });
        return out;
    }

    // ---- legacy (The Key 1.x) ----------------------------------------------------
    /**
     * Import lists of The Key 1.x: JSON files named "<emoji> <name>_<FLAGS>_<n>.json"
     * where FLAGS contain A(checkable) T(time) R(reason) B(be/who) P(priority highlight).
     */
    public int importLegacy(File legacyDir) {
        File[] fs = legacyDir == null ? null : legacyDir.listFiles();
        if (fs == null) return 0;
        Arrays.sort(fs);
        int n = 0;
        for (File f : fs) {
            String name = f.getName();
            if (!name.endsWith(".json") || name.startsWith("thekey")) continue;
            try {
                n += importLegacyList(name.substring(0, name.length() - 5), new JSONArray(read(f)));
            } catch (Exception ignored) {
            }
        }
        return n;
    }

    public int importLegacyList(String base, JSONArray arr) {
        // "<emoji> <name>_<flags>_<n>": the flags and the number are the trailing parts, so a
        // name with "_" in it ("to_do") keeps its full name.
        String[] parts = base.split("_");
        int end = parts.length;
        while (end > 1 && parts[end - 1].matches("[ATRBP]|\\d+")) end--;
        boolean goals = Arrays.asList(parts).subList(end, parts.length).contains("T");
        StringBuilder nm = new StringBuilder(parts[0]);
        for (int k = 1; k < end; k++) nm.append('_').append(parts[k]);
        String title = nm.toString().trim();
        String emoji = "";
        int sp = title.indexOf(' ');
        if (sp > 0 && sp <= 4) { emoji = title.substring(0, sp); title = title.substring(sp + 1); }
        // Both lowercases: in a Turkish locale "HELP" is fine but "İ"/"I" differ from English.
        String lower = title.toLowerCase(java.util.Locale.ROOT) + " " + title.toLowerCase(new java.util.Locale("tr", "TR"));
        // Only the built-in help list is obsolete; a list of the user's own named "Helping others" is kept.
        String bare = title.toLowerCase(java.util.Locale.ROOT);
        boolean helpWord = lower.contains("help") || lower.contains("yardım") || lower.contains("yardim");
        if (bare.equals("help") || bare.equals("yardım") || bare.equals("yardim") || (helpWord && emoji.startsWith("ℹ"))) return 0;
        String key;
        if (lower.contains("turn-on") || lower.contains("heyecan")) key = "turnons";
        else if (lower.contains("turn-off") || lower.contains("söndür") || lower.contains("bitir")) key = "turnoffs";
        else if (lower.contains("rule") || lower.contains("kural")) key = "rules";
        else key = "l" + Math.abs(title.hashCode());
        if (!goals) ensureList(key, key.startsWith("l") ? title : "", emoji.length() > 0 ? emoji : "📌");
        int n = 0, before = items.size();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            Item it = new Item();
            it.title = o.optString("text", "").trim();
            if (it.title.length() == 0) continue;
            it.created = parseIso(o.optString("date", ""));
            if (legacyHas(before, goals ? Item.GOAL : Item.NOTE, key, it.title, it.created)) continue; // imported before
            if (goals) {
                it.kind = Item.GOAL;
                it.why = o.optString("reason", "");
                it.who = o.optString("who", "");
                String t = o.optString("time", "1");
                it.horizon = t.startsWith("10") ? Item.H_10Y : t.startsWith("5") ? Item.H_5Y : t.startsWith("3") ? Item.H_3Y : Item.H_1Y;
                if (o.optBoolean("isChecked")) { it.status = Item.DONE; it.completed = it.created; }
            } else {
                it.kind = Item.NOTE;
                it.list = key;
            }
            it.key = o.optBoolean("isHighlighted") && !goals;
            it.order = i + 1; // 0 means "unset" to add(), which would push the first entry to the end
            add(it);
            if (it.created == 0) it.created = Dates.now();
            n++;
        }
        return n;
    }

    /** Importing again (Settings, or a second try) must not double every list. */
    private boolean legacyHas(int upTo, int kind, String list, String title, long created) {
        for (int k = 0; k < upTo; k++) {
            Item x = items.get(k);
            if (x.kind == kind && x.title.equals(title) && (kind == Item.GOAL || list.equals(x.list)) && (created == 0 || x.created == created)) return true;
        }
        return false;
    }

    /** Legacy dates look like 2023-06-20T21:54:05Z; the Z means UTC, not local time. */
    static long parseIso(String s) {
        long t = Dates.parseYmd(s);
        if (t == 0 || s == null) return t;
        s = s.trim();
        if (s.length() >= 17 && s.endsWith("Z")) {
            try {
                java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
                c.clear();
                c.set(Integer.parseInt(s.substring(0, 4)), Integer.parseInt(s.substring(5, 7)) - 1, Integer.parseInt(s.substring(8, 10)),
                        Integer.parseInt(s.substring(11, 13)), Integer.parseInt(s.substring(14, 16)),
                        s.length() >= 20 && s.charAt(16) == ':' ? Integer.parseInt(s.substring(17, 19)) : 0);
                return c.getTimeInMillis();
            } catch (Exception ignored) {
            }
        }
        return t;
    }
}
