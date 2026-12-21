package com.cahitkarahan.thekey.core;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class StoreTest extends ClockTestBase {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File dir;
    private Store st;

    @Before
    public void setUp() throws Exception {
        dir = new File(tmp.getRoot(), "data");
        st = new Store(dir);
    }

    private Item add(int kind, String title) {
        Item i = new Item();
        i.kind = kind;
        i.title = title;
        return st.add(i);
    }

    private Item task(String title) { return add(Item.TASK, title); }

    private Item child(Item parent, int kind, String title) {
        Item i = new Item();
        i.kind = kind;
        i.title = title;
        i.parent = parent.id;
        return st.add(i);
    }

    private static List<String> titles(List<Item> l) {
        List<String> out = new ArrayList<String>();
        for (Item i : l) out.add(i.title);
        return out;
    }

    private static void write(File f, String s) throws Exception {
        f.getParentFile().mkdirs();
        FileOutputStream o = new FileOutputStream(f);
        try { o.write(s.getBytes("UTF-8")); } finally { o.close(); }
    }

    // ---- persistence -----------------------------------------------------------------

    @Test
    public void saveAndLoadRoundTrip() throws Exception {
        Item g = add(Item.GOAL, "Run a marathon");
        g.why = "health";
        g.horizon = Item.H_1Y;
        Item s = child(g, Item.TASK, "Buy shoes 👟");
        s.tags.add("gear");
        s.setAi("smart", 6, "soon");
        Item h = add(Item.HABIT, "Stretch");
        h.repeat = "d";
        st.ensureList("turnons", "", "🔥");
        st.meta.put("lastReview", 123L);
        st.save();

        File f = new File(dir, "thekey.json");
        assertTrue(f.exists());
        assertFalse(new File(dir, "thekey.json.tmp").exists());
        File[] b = st.backups();
        assertEquals(1, b.length);
        assertEquals("thekey-2026-12-16.json", b[0].getName());
        JSONObject raw = new JSONObject(Store.read(f));
        assertEquals(Store.VERSION, raw.getInt("v"));
        assertEquals("thekey", raw.getString("app"));
        assertEquals(now, raw.getLong("saved"));

        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(3, other.items.size());
        assertEquals(Store.VERSION, other.version);
        for (Item a : st.items) ItemTest.assertSame(a, other.get(a.id));
        assertEquals(6, other.get(s.id).aiScore("smart"), 0);
        assertEquals(1, other.lists.length());
        assertEquals("turnons", other.lists.getJSONObject(0).getString("k"));
        assertEquals(123L, other.meta.getLong("lastReview"));
        // ids keep counting after a load
        Item n = new Item();
        other.add(n);
        assertTrue(n.id > h.id);
    }

    @Test
    public void loadMissingFileReturnsFalse() throws Exception {
        assertFalse(st.load());
        assertTrue(st.items.isEmpty());
    }

    @Test
    public void loadUsesLeftoverTempFile() throws Exception {
        task("from tmp");
        write(new File(dir, "thekey.json.tmp"), st.toJson().toString());
        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(Arrays.asList("from tmp"), titles(other.items));
    }

    @Test
    public void saveOverwritesAndKeepsOneBackupPerDay() throws Exception {
        task("first");
        st.save();
        task("second");
        st.save();
        Store other = new Store(dir);
        other.load();
        assertEquals(2, other.items.size());
        assertEquals(1, st.backups().length);
        // the daily backup holds the first save of the day
        JSONObject b = new JSONObject(Store.read(st.backups()[0]));
        assertEquals(1, b.getJSONArray("items").length());
    }

    @Test
    public void keepsAtMostSevenBackups() throws Exception {
        for (int d = 0; d < 10; d++) {
            setNow(Dates.addDays(now, d));
            task("day " + d);
            st.save();
        }
        File[] b = st.backups();
        assertEquals(7, b.length);
        assertEquals("thekey-2026-12-19.json", b[0].getName()); // the three oldest are gone
        assertEquals("thekey-2026-12-25.json", b[6].getName());
        assertTrue(new File(dir, "backups").isDirectory());
    }

    @Test
    public void corruptFileFallsBackToNewestBackup() throws Exception {
        task("monday");
        st.save();
        setNow(Dates.addDays(now, 1));
        task("tuesday");
        st.save();
        write(new File(dir, "thekey.json"), "{\"items\": [ broken");
        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(Arrays.asList("monday", "tuesday"), titles(other.items));
    }

    @Test
    public void corruptNewestBackupFallsBackToOlderOne() throws Exception {
        task("monday");
        st.save();
        setNow(Dates.addDays(now, 1));
        task("tuesday");
        st.save();
        write(new File(dir, "thekey.json"), "garbage");
        write(new File(dir, "backups/thekey-2026-12-17.json"), "garbage too");
        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(Arrays.asList("monday"), titles(other.items));
    }

    @Test
    public void corruptFileWithoutBackupsReturnsFalse() throws Exception {
        write(new File(dir, "thekey.json"), "not json");
        assertFalse(st.load());
        assertEquals(0, st.backups().length);
    }

    @Test
    public void fromJsonGivesIdsToItemsWithoutOne() throws Exception {
        st.fromJson(new JSONObject("{\"items\":[{\"t\":\"a\"},{\"id\":5,\"t\":\"b\"},{\"t\":\"c\"},\"junk\"]}"));
        assertEquals(3, st.items.size());
        List<Long> ids = new ArrayList<Long>();
        for (Item i : st.items) {
            assertTrue(i.id != 0);
            assertFalse(ids.contains(i.id));
            ids.add(i.id);
        }
        Item n = st.add(new Item());
        assertFalse(ids.contains(n.id));
        assertNotNull(st.lists);
        assertNotNull(st.meta);
    }

    @Test
    public void readHandlesUtf8() throws Exception {
        File f = new File(dir, "x.txt");
        write(f, "çğıöşü 🔑");
        assertEquals("çğıöşü 🔑", Store.read(f));
    }

    // ---- add / key / listeners --------------------------------------------------------------

    @Test
    public void addAssignsIdsAndTimes() throws Exception {
        Item a = task("a");
        Item b = task("b");
        assertEquals(1, a.id);
        assertEquals(2, b.id);
        assertEquals(now, a.created);
        assertEquals(now, a.updated);
        assertEquals(now, a.touched);
        assertTrue(a.order > 0);
        Item c = new Item();
        c.id = 50;
        c.created = 7;
        c.order = 2;
        st.add(c);
        assertEquals(7, c.created);
        assertEquals(2, c.order, 0);
        assertEquals(51, task("d").id);
        assertSame(b, st.get(2));
        assertNull(st.get(999));
    }

    @Test
    public void onlyOneKeyTask() throws Exception {
        Item a = task("a");
        a.key = true;
        st.touch(a);
        Item g = add(Item.GOAL, "g");
        g.key = true;
        Item b = new Item();
        b.title = "b";
        b.key = true;
        st.add(b);
        assertFalse(a.key);
        assertTrue(b.key);
        assertTrue(g.key); // goals keep their highlight
        assertSame(b, st.keyTask());
        Item h = add(Item.HABIT, "h");
        h.key = true;
        st.touch(h);
        assertFalse(b.key);
        assertSame(h, st.keyTask());
    }

    @Test
    public void tomorrowsKeyKeepsTodaysKey() throws Exception {
        Item a = task("today");
        a.key = true;
        st.touch(a);
        // Plan tomorrow tonight: a Key on a task due tomorrow belongs to tomorrow.
        Item b = task("tomorrow");
        b.due = Dates.addDays(today, 1);
        b.key = true;
        st.touch(b);
        assertTrue(a.key);
        assertTrue(b.key);
        assertSame(a, st.keyTask());
        assertTrue(st.isToday(a));
        assertFalse(st.isToday(b));
        assertEquals(Dates.addDays(today, 1), Store.keyDay(b));
        // A second Key for tomorrow replaces the first one, today's stays.
        Item c = task("tomorrow 2");
        c.due = Dates.addDays(today, 1) + 9 * Dates.HOUR;
        c.dueTime = true;
        c.key = true;
        st.touch(c);
        assertFalse(b.key);
        assertTrue(a.key);
        // Next morning the planned Key wins over yesterday's unfinished one.
        Dates.fixedNow = now + Dates.DAY;
        assertSame(c, st.keyTask());
        assertEquals(1, st.tidyKeys());
        assertFalse(a.key);
        assertTrue(c.key);
        assertEquals(0, st.tidyKeys());
    }

    @Test
    public void listeners() throws Exception {
        final int[] calls = {0};
        Store.Listener l = new Store.Listener() { public void onStoreChanged() { calls[0]++; } };
        st.listen(l);
        st.listen(l);
        st.changed();
        assertEquals(1, calls[0]);
        st.unlisten(l);
        st.changed();
        assertEquals(1, calls[0]);
    }

    // ---- tree ------------------------------------------------------------------------------

    @Test
    public void goalOfWalksThroughNestedSteps() throws Exception {
        Item g = add(Item.GOAL, "goal");
        Item s1 = child(g, Item.TASK, "step");
        Item s2 = child(s1, Item.TASK, "sub step");
        Item s3 = child(s2, Item.HABIT, "sub sub");
        assertSame(g, st.goalOf(s1));
        assertSame(g, st.goalOf(s2));
        assertSame(g, st.goalOf(s3));
        assertNull(st.goalOf(g));
        assertNull(st.goalOf(task("loose")));
        assertNull(st.goalOf(null));
        assertSame(g, st.lookup.goalOf(s2));
        // sub goals: the nearest goal wins
        Item sub = child(g, Item.GOAL, "sub goal");
        Item t = child(sub, Item.TASK, "t");
        assertSame(sub, st.goalOf(t));
    }

    @Test
    public void goalOfSurvivesCycles() throws Exception {
        Item a = task("a");
        Item b = task("b");
        a.parent = b.id;
        b.parent = a.id;
        assertNull(st.goalOf(a));
    }

    @Test
    public void childrenOpenFirstThenOrderWithoutFaded() throws Exception {
        Item g = add(Item.GOAL, "g");
        Item c1 = child(g, Item.TASK, "c1"); c1.order = 3;
        Item c2 = child(g, Item.TASK, "c2"); c2.order = 1; c2.status = Item.DONE;
        Item c3 = child(g, Item.TASK, "c3"); c3.order = 2;
        Item c4 = child(g, Item.TASK, "c4"); c4.order = 0; c4.status = Item.FADED;
        Item c5 = child(g, Item.TASK, "c5"); c5.order = 0.5; c5.status = Item.DROPPED;
        Item c6 = child(g, Item.TASK, "c6"); c6.order = 0.1; c6.status = Item.DONE;
        assertEquals(Arrays.asList("c3", "c1", "c6", "c5", "c2"), titles(st.children(g.id)));
    }

    @Test
    public void childrenSortHonoursComparatorContractOnLargeLists() throws Exception {
        Item g = add(Item.GOAL, "g");
        java.util.Random rnd = new java.util.Random(7);
        for (int k = 0; k < 2000; k++) {
            Item c = child(g, Item.TASK, "c" + k);
            c.order = rnd.nextInt(50);
            c.status = rnd.nextInt(3); // OPEN, DONE, DROPPED
        }
        List<Item> c = st.children(g.id);
        assertEquals(2000, c.size());
        boolean closed = false;
        for (Item i : c) {
            if (i.status != Item.OPEN) closed = true;
            else assertFalse("open item after a closed one", closed);
        }
    }

    @Test
    public void progressUsesTargetOrSteps() throws Exception {
        Item m = add(Item.GOAL, "measurable");
        m.target = 10; m.current = 5;
        child(m, Item.TASK, "ignored").status = Item.DONE;
        assertEquals(0.5, st.progress(m), 1e-9);

        Item g = add(Item.GOAL, "steps");
        assertEquals(0, st.progress(g), 0);
        child(g, Item.TASK, "done").status = Item.DONE;
        child(g, Item.TASK, "open");
        child(g, Item.TASK, "dropped").status = Item.DROPPED;
        child(g, Item.TASK, "faded").status = Item.FADED;
        assertEquals(0.5, st.progress(g), 1e-9);
        g.status = Item.DONE;
        assertEquals(1, st.progress(g), 0);
    }

    @Test
    public void removeAndRestoreWithChildren() throws Exception {
        Item g = add(Item.GOAL, "g");
        Item s1 = child(g, Item.TASK, "s1");
        Item s2 = child(s1, Item.TASK, "s2");
        child(g, Item.TASK, "s3");
        Item other = task("other");
        List<Item> gone = st.remove(g);
        assertEquals(4, gone.size());
        assertSame(g, gone.get(0));
        assertTrue(gone.contains(s2));
        assertEquals(Arrays.asList("other"), titles(st.items));
        st.restore(gone);
        assertEquals(5, st.items.size());
        assertSame(g, st.goalOf(s2));
        st.restore(gone); // no duplicates
        assertEquals(5, st.items.size());
        assertEquals(1, st.remove(other).size());
    }

    // ---- queries ----------------------------------------------------------------------------

    @Test
    public void ofAndOpenTasks() throws Exception {
        task("t1");
        task("t2").status = Item.DONE;
        add(Item.GOAL, "g");
        add(Item.HABIT, "h");
        assertEquals(Arrays.asList("t1"), titles(st.openTasks()));
        assertEquals(2, st.of(Item.TASK, false).size());
        assertEquals(1, st.of(Item.TASK, true).size());
        assertEquals(1, st.of(Item.GOAL, true).size());
    }

    @Test
    public void todayMembership() throws Exception {
        setNow(at(2026, 12, 1, 9, 0));
        Item habitDaily = add(Item.HABIT, "habit daily"); habitDaily.repeat = "d";
        Item habitMon = add(Item.HABIT, "habit monday"); habitMon.repeat = "w:1";
        Item habitWed = add(Item.HABIT, "habit wednesday"); habitWed.repeat = "w:3";
        Item habitKey = add(Item.HABIT, "habit key"); habitKey.repeat = "w:1"; habitKey.key = true;
        Item habitDone = add(Item.HABIT, "habit done today"); habitDone.repeat = "d";
        setNow(now);
        st.complete(habitDone, true);

        Item overdue = task("overdue"); overdue.due = Dates.addDays(today, -3);
        Item dueToday = task("due today 18:00"); dueToday.due = at(2026, 12, 16, 18, 0); dueToday.dueTime = true;
        Item tomorrow = task("tomorrow"); tomorrow.due = Dates.addDays(today, 1);
        Item planned = task("planned"); planned.horizon = Item.H_TODAY;
        Item week = task("week"); week.horizon = Item.H_WEEK;
        Item plain = task("plain");
        Item done = task("done overdue"); done.due = Dates.addDays(today, -1); done.status = Item.DONE;
        Item note = add(Item.NOTE, "note"); note.due = today; note.key = true;
        Item goal = add(Item.GOAL, "goal"); goal.due = today; goal.key = true;
        Item key = task("key"); key.key = true;
        st.touch(key); // key exclusivity: clears habitKey
        assertFalse(habitKey.key);

        List<String> t = titles(st.today());
        assertTrue(t.contains("habit daily"));
        assertTrue(t.contains("habit wednesday"));
        assertTrue(t.contains("habit done today"));
        assertFalse(t.contains("habit monday"));
        assertFalse(t.contains("habit key"));
        assertTrue(t.contains("overdue"));
        assertTrue(t.contains("due today 18:00"));
        assertTrue(t.contains("planned"));
        assertTrue(t.contains("key"));
        assertFalse(t.contains("tomorrow"));
        assertFalse(t.contains("week"));
        assertFalse(t.contains("plain"));
        assertFalse(t.contains("done overdue"));
        assertFalse(t.contains("note"));
        assertFalse(t.contains("goal"));
        assertEquals(7, t.size());
        assertEquals("key", t.get(0)); // smart order: the Key task first

        // a key habit shows even on a day it is not scheduled
        habitMon.key = true;
        st.touch(habitMon);
        assertTrue(st.isToday(habitMon));
    }

    @Test
    public void doneOnAndBetween() throws Exception {
        Item t = task("t");
        st.complete(t, true);
        Item h = add(Item.HABIT, "h");
        h.repeat = "d";
        st.complete(h, true);
        Item y = task("yesterday");
        y.status = Item.DONE;
        y.completed = Dates.addDays(now, -1);
        assertEquals(Arrays.asList("t", "h"), titles(st.doneOn(now)));
        assertEquals(Arrays.asList("yesterday"), titles(st.doneOn(Dates.addDays(today, -1))));
        assertEquals(2, st.doneBetween(Dates.addDays(today, -1), Dates.addDays(today, 1)));
        assertEquals(1, st.doneBetween(today, Dates.addDays(today, 1)));
        assertTrue(st.doneToday(h));
        assertNull(st.keyTask());
    }

    // ---- completion -------------------------------------------------------------------------

    @Test
    public void completeTaskAndUndo() throws Exception {
        Item t = task("t");
        t.key = true;
        t.target = 5;
        t.current = 2;
        setNow(now + 1000);
        st.complete(t, true);
        assertEquals(Item.DONE, t.status);
        assertEquals(now + 1000, t.completed);
        assertEquals(5, t.current, 0);
        assertFalse(t.key);
        assertEquals(now + 1000, t.touched);
        st.complete(t, false);
        assertEquals(Item.OPEN, t.status);
        assertEquals(0, t.completed);

        Item g = add(Item.GOAL, "g");
        g.key = true;
        g.target = 10;
        g.current = 3;
        st.complete(g, true);
        assertTrue(g.key);           // goals keep their highlight
        assertEquals(3, g.current, 0); // and their measured progress
    }

    private Item dailyHabit() {
        setNow(at(2026, 12, 1, 8, 0));
        Item h = add(Item.HABIT, "stretch");
        h.repeat = "d";
        return h;
    }

    private void doneOn(Item h, int dayOfDec) {
        setNow(at(2026, 12, dayOfDec, 21, 0));
        st.complete(h, true);
    }

    @Test
    public void habitStreakCountsConsecutiveDays() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        assertEquals(1, h.streak);
        doneOn(h, 2);
        doneOn(h, 3);
        assertEquals(3, h.streak);
        assertEquals(3, h.best);
        assertEquals(0, h.misses);
        assertEquals(at(2026, 12, 3, 21, 0), h.lastDone);
        // a second tap the same day changes nothing
        st.complete(h, true);
        assertEquals(3, h.streak);
    }

    @Test
    public void liveStreakDropsAfterMissedDays() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        doneOn(h, 2);
        doneOn(h, 3);
        setNow(at(2026, 12, 4, 9, 0));
        assertEquals(3, Store.streakNow(h)); // today is still open
        setNow(at(2026, 12, 5, 9, 0));
        assertEquals(3, Store.streakNow(h)); // one miss: the grace day keeps it
        setNow(at(2026, 12, 6, 9, 0));
        assertEquals(0, Store.streakNow(h)); // two misses: gone, even though nothing was tapped
        assertEquals(3, h.streak);
        doneOn(h, 8);
        doneOn(h, 10); // grace used
        setNow(at(2026, 12, 12, 9, 0));
        assertEquals(0, Store.streakNow(h)); // a second miss right after the grace breaks it
        Item t = add(Item.TASK, "t");
        assertEquals(0, Store.streakNow(t));
    }

    @Test
    public void habitForgivesOneMissButNotTwoInARow() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        doneOn(h, 2);
        doneOn(h, 4); // missed the 3rd: grace
        assertEquals(3, h.streak);
        assertEquals(1, h.misses);
        doneOn(h, 7); // missed 5th and 6th: reset
        assertEquals(1, h.streak);
        assertEquals(0, h.misses);
        assertEquals(3, h.best);
    }

    @Test
    public void habitGraceIsUsedOnlyOncePerCleanWeek() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        doneOn(h, 3); // grace used
        assertEquals(2, h.streak);
        assertEquals(1, h.misses);
        doneOn(h, 5); // another single miss: no grace left
        assertEquals(1, h.streak);
        // a clean week earns the grace back
        Item g = add(Item.HABIT, "g");
        g.repeat = "d";
        g.created = at(2026, 12, 1, 8, 0);
        doneOn(g, 1);
        doneOn(g, 3); // grace, streak 2
        for (int d = 4; d <= 8; d++) doneOn(g, d); // streak 7
        assertEquals(7, g.streak);
        assertEquals(0, g.misses);
        doneOn(g, 10); // single miss forgiven again
        assertEquals(8, g.streak);
        assertEquals(1, g.misses);
    }

    @Test
    public void habitOnlyCountsScheduledDays() throws Exception {
        setNow(at(2026, 11, 30, 8, 0));
        Item h = add(Item.HABIT, "mon wed fri");
        h.repeat = "w:1,3,5";
        doneOn(h, 7);  // Monday
        doneOn(h, 9);  // Wednesday
        doneOn(h, 11); // Friday
        doneOn(h, 14); // Monday: weekend is not a miss
        assertEquals(4, h.streak);
        assertEquals(0, h.misses);
    }

    @Test
    public void uncompletingHabitTodayRestoresState() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        doneOn(h, 2);
        long prev = h.lastDone;
        doneOn(h, 3);
        assertEquals(3, h.streak);
        st.complete(h, false);
        assertEquals(2, h.streak);
        assertEquals(prev, h.lastDone);
        assertFalse(st.doneToday(h));
        st.complete(h, true);
        assertEquals(3, h.streak);
        assertTrue(st.doneToday(h));
        // un-completing when not done today does nothing
        setNow(at(2026, 12, 4, 9, 0));
        st.complete(h, false);
        assertEquals(3, h.streak);
    }

    @Test
    public void undoAndRedoOfAGraceDayKeepsTheStreak() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        doneOn(h, 2);
        doneOn(h, 3);
        doneOn(h, 5); // grace day
        assertEquals(4, h.streak);
        assertEquals(1, h.misses);
        st.complete(h, false); // oops, wrong tap
        assertEquals(3, h.streak);
        assertEquals(0, h.misses);
        st.complete(h, true);  // tapped again the same day
        assertEquals(4, h.streak);
        assertEquals(1, h.misses);
    }

    @Test
    public void undoOfAResetRestoresTheOldStreak() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        doneOn(h, 2);
        doneOn(h, 3);
        doneOn(h, 7); // reset
        assertEquals(1, h.streak);
        st.complete(h, false);
        assertEquals(3, h.streak);
        assertEquals(3, h.best);
    }

    @Test
    public void firstHabitCompletionAndUndo() throws Exception {
        Item h = dailyHabit();
        doneOn(h, 1);
        st.complete(h, false);
        assertEquals(0, h.streak);
        assertEquals(0, h.lastDone);
    }

    // ---- postpone / fading -----------------------------------------------------------------

    @Test
    public void postponeMovesDayKeepsTimeAndCounts() throws Exception {
        Item a = task("a");
        a.due = at(2026, 12, 16, 18, 45);
        a.dueTime = true;
        a.horizon = Item.H_TODAY;
        st.postpone(a, day(2026, 12, 18));
        assertEquals(at(2026, 12, 18, 18, 45), a.due);
        assertEquals(1, a.postponed);
        assertEquals(Item.H_NONE, a.horizon);
        st.postpone(a, at(2026, 12, 20, 9, 0));
        assertEquals(at(2026, 12, 20, 18, 45), a.due);
        assertEquals(2, a.postponed);

        Item b = task("b");
        b.horizon = Item.H_WEEK;
        st.postpone(b, at(2026, 12, 17, 15, 0));
        assertEquals(day(2026, 12, 17), b.due);
        assertEquals(Item.H_WEEK, b.horizon);
        assertEquals(1, b.postponed);
        // three postponements make it "stuck"
        st.postpone(b, day(2026, 12, 18));
        st.postpone(b, day(2026, 12, 19));
        assertTrue(Score.smart(b, null).reasons.contains(Score.R_STUCK));
    }

    @Test
    public void postponeAcrossDstKeepsWallClock() throws Exception {
        Item a = task("a");
        a.due = at(2026, 3, 7, 9, 0);
        a.dueTime = true;
        st.postpone(a, day(2026, 3, 9));
        assertEquals(at(2026, 3, 9, 9, 0), a.due);
    }

    private Item oldTask(String title, int daysAgo) {
        long saved = Dates.fixedNow;
        setNow(Dates.addDays(now, -daysAgo));
        Item t = task(title);
        setNow(saved);
        return t;
    }

    @Test
    public void fadingToGraveyard() throws Exception {
        Item stale = oldTask("stale", 10);
        Item fresh = oldTask("fresh", 2);
        Item key = oldTask("key", 30);
        key.key = true;
        Item goal = add(Item.GOAL, "goal");
        goal.created = goal.touched = Dates.addDays(now, -30);
        Item habit = oldTask("habit", 30);
        habit.kind = Item.HABIT;
        Item done = oldTask("done", 30);
        done.status = Item.DONE;
        Item touched = oldTask("touched", 30);
        st.touch(touched);
        Item custom = oldTask("custom", 4);
        custom.fadeDays = 3;

        assertEquals(2, st.applyFading(7, false));
        assertEquals(Item.FADED, stale.status);
        assertEquals(now, stale.completed);
        assertEquals(Item.FADED, custom.status);
        assertEquals(Item.OPEN, fresh.status);
        assertEquals(Item.OPEN, key.status);
        assertEquals(Item.OPEN, goal.status);
        assertEquals(Item.OPEN, habit.status);
        assertEquals(Item.OPEN, touched.status);
        assertEquals(Item.DONE, done.status);
        assertNotNull(st.get(stale.id)); // still in the graveyard
        assertEquals(0, st.applyFading(7, false)); // nothing more
    }

    @Test
    public void fadingVanishDeletes() throws Exception {
        Item stale = oldTask("stale", 10);
        oldTask("fresh", 1);
        Item key = oldTask("key", 50);
        key.key = true;
        assertEquals(1, st.applyFading(7, true));
        assertNull(st.get(stale.id));
        assertEquals(Arrays.asList("fresh", "key"), titles(st.items));
    }

    @Test
    public void fadingOffByDefault() throws Exception {
        oldTask("ancient", 400);
        assertEquals(0, st.applyFading(0, false));
        assertEquals(0, st.applyFading(0, true));
        assertEquals(1, st.items.size());
    }

    @Test
    public void fadedItemsLeaveChildrenLists() throws Exception {
        Item g = add(Item.GOAL, "g");
        setNow(Dates.addDays(now, -20));
        Item s = child(g, Item.TASK, "s");
        setNow(now);
        st.applyFading(7, false);
        assertEquals(Item.FADED, s.status);
        assertTrue(st.children(g.id).isEmpty());
    }

    @Test
    public void fadeRatio() throws Exception {
        Item t = new Item();
        t.created = t.touched = now;
        assertEquals(0, Store.fade(t, 10), 0);
        t.created = 0;
        t.touched = Dates.addDays(now, -5);
        assertEquals(0, Store.fade(t, 10), 1e-9);
        t.touched = now - (long) (7.5 * Dates.DAY);
        assertEquals(0.5, Store.fade(t, 10), 1e-9);
        t.touched = now - 10 * Dates.DAY;
        assertEquals(1, Store.fade(t, 10), 1e-9);
        t.touched = now - 100 * Dates.DAY;
        assertEquals(1, Store.fade(t, 10), 0);
        assertEquals(0, Store.fade(t, 0), 0);  // off
        t.fadeDays = 400;
        assertEquals(0, Store.fade(t, 10), 0); // own setting wins
        t.fadeDays = 0;
        t.key = true;
        assertEquals(0, Store.fade(t, 10), 0);
        t.key = false;
        t.status = Item.DONE;
        assertEquals(0, Store.fade(t, 10), 0);
        t.status = Item.OPEN;
        t.kind = Item.NOTE;
        assertEquals(0, Store.fade(t, 10), 0);
        // created counts when never touched
        Item c = new Item();
        c.created = now - 10 * Dates.DAY;
        assertEquals(1, Store.fade(c, 10), 1e-9);
    }

    // ---- compass lists ---------------------------------------------------------------------

    @Test
    public void ensureListIsIdempotent() throws Exception {
        st.ensureList("turnons", "", "🔥");
        st.ensureList("turnons", "Other", "x");
        st.ensureList("lbooks", "Books", "📚");
        assertEquals(2, st.lists.length());
        JSONObject a = st.lists.getJSONObject(0);
        assertEquals("🔥", a.getString("e"));
        assertFalse(a.has("n"));
        assertEquals("Books", st.lists.getJSONObject(1).getString("n"));
        st.ensureList("x", null, "e");
        assertEquals(3, st.lists.length());
    }

    @Test
    public void listItemsKeyFirstThenOrder() throws Exception {
        Item a = add(Item.NOTE, "a"); a.list = "rules"; a.order = 1;
        Item b = add(Item.NOTE, "b"); b.list = "rules"; b.order = 2; b.key = true;
        Item c = add(Item.NOTE, "c"); c.list = "rules"; c.order = 0.5;
        Item d = add(Item.NOTE, "d"); d.list = "turnons"; d.order = 0;
        Item e = task("e"); e.list = "rules";
        assertEquals(Arrays.asList("b", "c", "a"), titles(st.listItems("rules")));
        assertEquals(Arrays.asList("d"), titles(st.listItems("turnons")));
        assertTrue(st.listItems("none").isEmpty());
    }

    // ---- legacy import (The Key 1.x) ---------------------------------------------------------

    private File legacyDir() throws Exception {
        File ld = new File(tmp.getRoot(), "legacy");
        ld.mkdirs();
        write(new File(ld, "🎯 My Goals_A_T_R_B_P_0.json"),
                "[{\"date\":\"2023-06-20T21:54:05Z\",\"isHighlighted\":false,\"isExpanded\":false,\"reason\":\"r\",\"text\":\"Teach 3 people\",\"time\":\"3\",\"isChecked\":true,\"who\":\"w\"},"
                        + "{\"date\":\"2023-06-21T08:00:00Z\",\"isHighlighted\":true,\"reason\":\"\",\"text\":\"Ten year plan\",\"time\":\"10\",\"isChecked\":false,\"who\":\"\"},"
                        + "{\"date\":\"2023-06-21T08:00:00Z\",\"text\":\"Five\",\"time\":\"5\"},"
                        + "{\"date\":\"2023-06-21T08:00:00Z\",\"text\":\"One\",\"time\":\"1\"},"
                        + "{\"date\":\"\",\"text\":\"  \"}]");
        write(new File(ld, "🔥 My Turn-Ons_P_1.json"),
                "[{\"date\":\"2023-06-20T21:54:05Z\",\"isHighlighted\":true,\"text\":\"Night sleep\"}]");
        write(new File(ld, "ℹ️ Help_P_4.json"),
                "[{\"date\":\"2023-06-20T21:54:05Z\",\"isHighlighted\":false,\"text\":\"Tap to add\"}]");
        write(new File(ld, "📚 Books_P_5.json"),
                "[{\"date\":\"2023-06-20T21:54:05Z\",\"isHighlighted\":false,\"text\":\"Dune\"},"
                        + "{\"date\":\"2023-06-20T21:55:05Z\",\"isHighlighted\":false,\"text\":\"Sapiens\"},"
                        + "{\"date\":\"2023-06-20T21:56:05Z\",\"isHighlighted\":false,\"text\":\"Hobbit\"}]");
        write(new File(ld, "🧊 My Turn-Offs_P_2.json"), "[{\"text\":\"Doom scrolling\"}]");
        write(new File(ld, "📏 My Rules_P_3.json"), "[{\"text\":\"No phone in bed\"}]");
        write(new File(ld, "thekey.json"), "{\"items\":[]}");
        write(new File(ld, "notes.txt"), "[{\"text\":\"not json name\"}]");
        write(new File(ld, "broken_P_9.json"), "[{ nope");
        return ld;
    }

    private Item byTitle(String t) {
        for (Item i : st.items) if (i.title.equals(t)) return i;
        fail("missing " + t);
        return null;
    }

    private JSONObject list(String key) throws Exception {
        for (int i = 0; i < st.lists.length(); i++)
            if (key.equals(st.lists.getJSONObject(i).optString("k"))) return st.lists.getJSONObject(i);
        return null;
    }

    @Test
    public void importLegacyGoals() throws Exception {
        assertEquals(10, st.importLegacy(legacyDir()));
        Item g = byTitle("Teach 3 people");
        assertEquals(Item.GOAL, g.kind);
        assertEquals(Item.H_3Y, g.horizon);
        assertEquals(Item.DONE, g.status);
        assertEquals("r", g.why);
        assertEquals("w", g.who);
        assertFalse(g.key);
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(2023, Calendar.JUNE, 20, 21, 54, 5);
        assertEquals("ISO dates with Z are UTC", utc.getTimeInMillis(), g.created);
        assertEquals(g.created, g.completed);
        Item ten = byTitle("Ten year plan");
        assertEquals(Item.H_10Y, ten.horizon);
        assertEquals(Item.OPEN, ten.status);
        assertFalse(ten.key); // goals never become the Key task
        assertEquals(Item.H_5Y, byTitle("Five").horizon);
        assertEquals(Item.H_1Y, byTitle("One").horizon);
        for (int i = 0; i < st.lists.length(); i++) // goals are not a compass list
            assertNotEquals("My Goals", st.lists.getJSONObject(i).optString("n"));
    }

    @Test
    public void importLegacyCompassLists() throws Exception {
        st.importLegacy(legacyDir());
        Item n = byTitle("Night sleep");
        assertEquals(Item.NOTE, n.kind);
        assertEquals("turnons", n.list);
        assertTrue(n.key);
        JSONObject on = list("turnons");
        assertNotNull(on);
        assertEquals("🔥", on.getString("e"));
        assertFalse(on.has("n"));
        assertEquals("turnoffs", byTitle("Doom scrolling").list);
        assertEquals("rules", byTitle("No phone in bed").list);
        assertNotNull(list("turnoffs"));
        assertNotNull(list("rules"));
        // obsolete help list is skipped, other files ignored
        for (Item i : st.items) {
            assertNotEquals("Tap to add", i.title);
            assertNotEquals("not json name", i.title);
        }
    }

    @Test
    public void importLegacyCustomListKeepsNameAndOrder() throws Exception {
        st.importLegacy(legacyDir());
        Item dune = byTitle("Dune");
        assertEquals(Item.NOTE, dune.kind);
        assertTrue(dune.list.startsWith("l"));
        JSONObject l = list(dune.list);
        assertNotNull(l);
        assertEquals("Books", l.getString("n"));
        assertEquals("📚", l.getString("e"));
        assertEquals(Arrays.asList("Dune", "Sapiens", "Hobbit"), titles(st.listItems(dune.list)));
        assertFalse(dune.key);
    }

    @Test
    public void importLegacyEdgeCases() throws Exception {
        assertEquals(0, st.importLegacy(null));
        assertEquals(0, st.importLegacy(new File(tmp.getRoot(), "does-not-exist")));
        assertEquals(0, st.importLegacyList("ℹ️ Yardım_P_4", new JSONArray("[{\"text\":\"x\"}]")));
        // a list without an emoji gets the default pin
        assertEquals(1, st.importLegacyList("Ideas_P_7", new JSONArray("[{\"text\":\"x\"},null,{\"text\":\"\"}]")));
        JSONObject l = list(byTitle("x").list);
        assertEquals("Ideas", l.getString("n"));
        assertEquals("📌", l.getString("e"));
        // missing date: created is now
        assertEquals(now, byTitle("x").created);
        // imported data survives a save/load
        st.importLegacy(legacyDir());
        st.save();
        Store other = new Store(dir);
        other.load();
        assertEquals(st.items.size(), other.items.size());
        assertEquals(st.lists.length(), other.lists.length());
    }

    @Test
    public void parseIso() throws Exception {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(2023, Calendar.JUNE, 20, 21, 54, 5);
        assertEquals(utc.getTimeInMillis(), Store.parseIso("2023-06-20T21:54:05Z"));
        assertEquals(day(2023, 6, 20), Store.parseIso("2023-06-20"));
        assertEquals(at(2023, 6, 20, 21, 54), Store.parseIso("2023-06-20T21:54"));
        assertEquals(0, Store.parseIso(""));
        assertEquals(0, Store.parseIso("junk"));
    }

    // ---- QA: data integrity ------------------------------------------------------------------

    @Test
    public void fromJsonGivesDuplicateIdsFreshOnes() throws Exception {
        // a merged or hand-edited backup: two items share id 5, one is its own parent
        st.fromJson(new JSONObject("{\"items\":[{\"id\":5,\"t\":\"a\"},{\"id\":5,\"t\":\"b\"},{\"t\":\"c\"},{\"id\":9,\"p\":9,\"t\":\"self\"},{\"id\":-3,\"t\":\"neg\"}]}"));
        assertEquals(5, st.items.size());
        java.util.HashSet<Long> ids = new java.util.HashSet<Long>();
        for (Item i : st.items) { assertTrue(i.id > 0); assertTrue("unique id", ids.add(i.id)); }
        assertEquals("a", st.get(5).title); // the first keeps its id
        assertEquals(0, byTitle("self").parent);
        Item n = st.add(new Item());
        assertFalse(ids.contains(n.id));
        // completing one no longer completes the other
        st.complete(byTitle("b"), true);
        assertEquals(Item.OPEN, byTitle("a").status);
    }

    @Test
    public void fromJsonIdWithoutOneNeverCollidesWithALaterId() throws Exception {
        // the old scheme gave the first id-less item max+1+1000000, which a later item could already have
        st.fromJson(new JSONObject("{\"items\":[{\"t\":\"a\"},{\"id\":1000001,\"t\":\"b\"}]}"));
        assertNotEquals(st.items.get(0).id, st.items.get(1).id);
    }

    @Test
    public void corruptFileIsKeptAsideAndReported() throws Exception {
        task("monday");
        st.save();
        write(new File(dir, "thekey.json"), "{\"items\": [ cut off");
        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(1, other.recovered);
        assertEquals(Arrays.asList("monday"), titles(other.items));
        File bad = new File(dir, "thekey.json.bad");
        assertTrue("unreadable file kept for recovery", bad.exists());
        assertEquals("{\"items\": [ cut off", Store.read(bad));
        // nothing readable at all: still kept, and reported
        write(new File(dir, "thekey.json"), "");
        for (File f : other.backups()) f.delete();
        Store third = new Store(dir);
        assertFalse(third.load());
        assertEquals(2, third.recovered);
        assertTrue(new File(dir, "thekey.json.bad").exists());
        assertFalse(new File(dir, "thekey.json").exists());
        // a good load clears the flag
        task("x");
        st.save();
        assertTrue(third.load());
        assertEquals(0, third.recovered);
    }

    @Test
    public void zeroByteFileFallsBackToBackup() throws Exception {
        task("kept");
        st.save();
        write(new File(dir, "thekey.json"), "");
        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(Arrays.asList("kept"), titles(other.items));
    }

    @Test
    public void missingItemArrayIsNotAnEmptyStore() throws Exception {
        task("kept");
        st.save();
        write(st.file(), "{}");
        write(new File(dir, "backups/thekey-2026-12-17.json"), "{\"items\":null}");
        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(1, other.recovered);
        assertEquals(Arrays.asList("kept"), titles(other.items));
        assertEquals("{}", Store.read(new File(dir, "thekey.json.bad")));
        // An intentionally empty list, including an older format without app metadata, is valid.
        write(st.file(), "{\"items\":[]}");
        assertTrue(other.load());
        assertEquals(0, other.recovered);
        assertTrue(other.items.isEmpty());
    }

    @Test
    public void emptyDailyBackupIsRewritten() throws Exception {
        // a crash while writing today's backup used to leave it empty for the whole day
        write(new File(dir, "backups/thekey-2026-12-16.json"), "");
        task("a");
        st.save();
        File[] b = st.backups();
        assertEquals(1, b.length);
        assertEquals(1, new JSONObject(Store.read(b[0])).getJSONArray("items").length());
        assertFalse(new File(dir, "backup.tmp").exists());
    }

    @Test
    public void concurrentSavesNeverLeaveABrokenFile() throws Exception {
        for (int k = 0; k < 200; k++) task("t" + k);
        Thread[] ts = new Thread[4];
        final Exception[] err = new Exception[1];
        for (int k = 0; k < ts.length; k++) {
            ts[k] = new Thread(new Runnable() {
                public void run() {
                    try { for (int j = 0; j < 20; j++) st.save(); } catch (Exception e) { err[0] = e; }
                }
            });
            ts[k].start();
        }
        for (Thread t : ts) t.join();
        assertNull(err[0]);
        Store other = new Store(dir);
        assertTrue(other.load());
        assertEquals(0, other.recovered);
        assertEquals(200, other.items.size());
    }

    @Test
    public void getStaysRightWhenScreensEditTheListDirectly() throws Exception {
        Item a = task("a"), b = task("b"), c = task("c");
        assertSame(b, st.get(b.id));
        st.items.remove(a);              // what the AI undo does
        assertSame(b, st.get(b.id));
        assertSame(c, st.get(c.id));
        assertNull(st.get(a.id));
        Item b2 = b.copy();
        st.items.set(st.items.indexOf(b), b2); // what the AI apply does
        assertSame(b2, st.get(b.id));
        st.items.add(0, a);
        assertSame(a, st.get(a.id));
        assertSame(c, st.get(c.id));
        assertNull(st.get(0));
    }

    @Test
    public void tenThousandItemsStayFast() throws Exception {
        List<Item> goals = new ArrayList<Item>();
        for (int k = 0; k < 500; k++) goals.add(add(Item.GOAL, "goal " + k));
        for (int k = 0; k < 9500; k++) {
            Item t = new Item();
            t.title = "task " + k;
            t.parent = k % 2 == 0 ? goals.get(k % 500).id : 0;
            t.due = k % 3 == 0 ? Dates.addDays(today, k % 20) : 0;
            st.add(t);
        }
        long t0 = System.nanoTime();
        List<Item> open = st.openTasks();
        Score.sort(open, Score.SMART, false, st.lookup);
        st.save();
        Store other = new Store(dir);
        assertTrue(other.load());
        long ms = (System.nanoTime() - t0) / 1000000;
        assertEquals(10000, other.items.size());
        assertTrue("sort + save + load of 10k items took " + ms + " ms", ms < 3000);
    }

    @Test
    public void habitGraceUsedOnTheSeventhDayIsNotRefundedAtOnce() throws Exception {
        Item h = dailyHabit();
        for (int d = 1; d <= 6; d++) doneOn(h, d); // streak 6
        doneOn(h, 8); // missed the 7th: grace, streak 7
        assertEquals(7, h.streak);
        assertEquals("the grace just used stays used", 1, h.misses);
        doneOn(h, 10); // another single miss right away: no second grace
        assertEquals(1, h.streak);
    }

    // ---- QA: legacy import ------------------------------------------------------------------

    @Test
    public void importLegacyTwiceDoesNotDuplicate() throws Exception {
        int first = st.importLegacy(legacyDir());
        int size = st.items.size(), lists = st.lists.length();
        assertEquals(0, st.importLegacy(legacyDir()));
        assertEquals(size, st.items.size());
        assertEquals(lists, st.lists.length());
        assertTrue(first > 0);
        // same text twice inside one list is still imported twice
        assertEquals(2, st.importLegacyList("Ideas_P_7", new JSONArray("[{\"text\":\"same\"},{\"text\":\"same\"}]")));
    }

    @Test
    public void importLegacyKeepsListsThatOnlyMentionHelp() throws Exception {
        assertEquals(0, st.importLegacyList("ℹ️ Help_P_4", new JSONArray("[{\"text\":\"Tap to add\"}]")));
        assertEquals(0, st.importLegacyList("Help_P_4", new JSONArray("[{\"text\":\"Tap to add\"}]")));
        assertEquals(1, st.importLegacyList("🤝 Helping others_P_8", new JSONArray("[{\"text\":\"Visit grandma\"}]")));
        assertEquals(1, st.importLegacyList("🙏 Yardım edeceklerim_P_9", new JSONArray("[{\"text\":\"Ali\"}]")));
        assertEquals("Helping others", list(byTitle("Visit grandma").list).getString("n"));
    }

    @Test
    public void importLegacyNameWithUnderscores() throws Exception {
        assertEquals(1, st.importLegacyList("📝 to_do_later_P_6", new JSONArray("[{\"text\":\"Paint\"}]")));
        assertEquals("to_do_later", list(byTitle("Paint").list).getString("n"));
        assertEquals(1, st.importLegacyList("🎯 My_Goals_A_T_R_B_P_0", new JSONArray("[{\"text\":\"G\",\"time\":\"5\"}]")));
        assertEquals(Item.GOAL, byTitle("G").kind);
    }

    @Test
    public void importLegacyTurkishUpperCaseNames() throws Exception {
        java.util.Locale saved = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.ENGLISH);
            st.importLegacyList("🧊 BENİ BİTİRENLER_P_2", new JSONArray("[{\"text\":\"a\"}]"));
            st.importLegacyList("📏 KURALLARIM_P_3", new JSONArray("[{\"text\":\"b\"}]"));
            assertEquals("turnoffs", byTitle("a").list);
            assertEquals("rules", byTitle("b").list);
        } finally {
            java.util.Locale.setDefault(saved);
        }
    }

    @Test
    public void importLegacyStringBooleansAndOddFiles() throws Exception {
        // Sketchware maps often store booleans and numbers as strings
        assertEquals(1, st.importLegacyList("🎯 Goals_A_T_R_B_P_0",
                new JSONArray("[{\"text\":\"G\",\"isChecked\":\"true\",\"time\":10,\"date\":\"not a date\"}]")));
        Item g = byTitle("G");
        assertEquals(Item.DONE, g.status);
        assertEquals(Item.H_10Y, g.horizon);
        assertEquals(now, g.created);
        File ld = new File(tmp.getRoot(), "odd");
        write(new File(ld, "empty_P_1.json"), "");
        write(new File(ld, "object_P_2.json"), "{\"text\":\"x\"}");
        write(new File(ld, "numbers_P_3.json"), "[1,2,3]");
        new File(ld, "folder.json").mkdirs();
        write(new File(ld, ".json"), "[{\"text\":\"no name\"}]");
        st.importLegacy(ld); // never throws
    }

    @Test
    public void taskWithActiveStepsDoesNotFade() throws Exception {
        Item parent = oldTask("renovate", 30);
        Item step = child(parent, Item.TASK, "paint"); // touched now
        Item idle = oldTask("idle", 30);
        Item old = child(idle, Item.TASK, "old step");
        old.created = old.touched = Dates.addDays(now, -30);
        assertEquals(2, st.applyFading(7, false)); // idle and its old step
        assertEquals(Item.OPEN, parent.status);
        assertEquals(Item.OPEN, step.status);
        assertEquals(Item.FADED, idle.status);
    }

    @Test
    public void vanishedTaskHandsItsLeftoverStepsToTheGoal() throws Exception {
        Item g = add(Item.GOAL, "g");
        Item t = child(g, Item.TASK, "t");
        t.created = t.touched = Dates.addDays(now, -30);
        Item done = child(t, Item.TASK, "done step");
        st.complete(done, true);
        done.touched = done.completed = Dates.addDays(now, -30);
        assertEquals(1, st.applyFading(7, true));
        assertNull(st.get(t.id));
        assertEquals(g.id, done.parent);
    }

    @Test
    public void checkTellsBackupsApart() throws Exception {
        task("a");
        assertEquals(0, Store.check(st.toJson()));
        assertEquals(0, Store.check(new JSONObject("{\"app\":\"thekey\",\"items\":[]}")));
        assertEquals(1, Store.check(new JSONObject("{\"items\":[{\"t\":\"x\"}]}")));      // no app: someone else's
        assertEquals(1, Store.check(new JSONObject("{\"app\":\"other\",\"items\":[]}")));
        assertEquals(1, Store.check(new JSONObject("{\"app\":\"thekey\",\"items\":{}}")));
        assertEquals(1, Store.check(new JSONObject("{\"app\":\"thekey\"}")));
        assertEquals(1, Store.check(null));
        assertEquals(2, Store.check(new JSONObject("{\"app\":\"thekey\",\"v\":" + (Store.VERSION + 1) + ",\"items\":[]}")));
    }

    @Test
    public void readSkipsAByteOrderMark() throws Exception {
        task("a");
        File f = new File(dir, "edited.json");
        write(f, "\uFEFF" + st.toJson().toString());
        JSONObject o = new JSONObject(Store.read(f)); // threw "A JSONObject text must begin with '{'"
        assertEquals(0, Store.check(o));
        assertEquals("", Store.read(new java.io.ByteArrayInputStream(new byte[0])));
    }

    @Test
    public void tonightsPlannedKeyBeatsAHabitKey() throws Exception {
        // a habit made with "gym every monday 7am" keeps a time-of-day due next Monday
        Item h = add(Item.HABIT, "gym");
        h.repeat = "w:1";
        h.due = at(2026, 12, 21, 7, 0);
        h.key = true;
        st.touch(h);
        Item plan = task("write report");
        plan.due = Dates.addDays(today, 1);
        plan.key = true;
        st.touch(plan);
        assertTrue(h.key);
        Dates.fixedNow = now + Dates.DAY; // next morning
        assertSame("the plan made last night wins", plan, st.keyTask());
        assertEquals(1, st.tidyKeys());
        assertTrue(plan.key);
        assertFalse(h.key);
    }
}
