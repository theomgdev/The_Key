package com.cahitkarahan.thekey.core;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class RewardsTest extends ClockTestBase {
    private Store st;

    @Before
    public void setUp() {
        st = new Store(new File("build/tmp-rewards"));
        Rewards.sync(st, 0); // an empty store: the ledger starts here, quietly
    }

    private Item add(int kind, String title) {
        Item i = new Item();
        i.kind = kind;
        i.title = title;
        return st.add(i);
    }

    private List<Rewards.Event> sync() { return Rewards.sync(st, 0); }

    private static int points(List<Rewards.Event> ev) {
        int p = 0;
        for (Rewards.Event e : ev) if (e.kind == Rewards.E_POINTS) p += e.value;
        return p;
    }

    private static boolean has(List<Rewards.Event> ev, int kind) {
        for (Rewards.Event e : ev) if (e.kind == kind) return true;
        return false;
    }

    private static int ach(String id) {
        for (int k = 0; k < Rewards.ACH.length; k++) if (Rewards.ACH[k].equals(id)) return k;
        throw new AssertionError(id);
    }

    @Test public void tablesLineUp() {
        int n = Rewards.ACH.length;
        assertEquals(n, Rewards.METRIC.length);
        assertEquals(n, Rewards.NEED.length);
        assertEquals(n, Rewards.GROUP.length);
        assertEquals(n, Rewards.TIER.length);
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        for (String id : Rewards.ACH) assertTrue("duplicate " + id, ids.add(id));
        java.util.HashMap<String, Integer> m = Rewards.metrics(st, new JSONObject());
        for (String metric : Rewards.METRIC) assertTrue("unknown metric " + metric, m.containsKey(metric));
    }

    @Test public void doors() {
        assertEquals(0, Rewards.doorAt(1));
        assertEquals(100, Rewards.doorAt(2));
        assertEquals(250, Rewards.doorAt(3));
        assertEquals(450, Rewards.doorAt(4));
        assertEquals(1, Rewards.levelOf(0));
        assertEquals(1, Rewards.levelOf(99));
        assertEquals(2, Rewards.levelOf(100));
        assertEquals(3, Rewards.levelOf(250));
        for (int l = 1; l < 60; l++) assertEquals(l, Rewards.levelOf(Rewards.doorAt(l)));
        assertEquals(0, Rewards.rank(1));
        assertEquals(9, Rewards.rank(80));
    }

    @Test public void finishingEarnsAndUndoTakesBack() {
        Item t = add(Item.TASK, "Write the intro");
        assertEquals(0, points(sync()));
        st.complete(t, true);
        List<Rewards.Event> ev = sync();
        assertEquals(Rewards.P_TASK, points(ev));
        assertTrue(has(ev, Rewards.E_ACH)); // first step
        assertEquals(Rewards.P_TASK, Rewards.xp(st));
        assertEquals(0, points(sync())); // counted once
        st.complete(t, false);
        sync();
        assertEquals(0, Rewards.xp(st));
        assertEquals(0, Rewards.day(st, today)[0]);
        st.complete(t, true);
        assertEquals(Rewards.P_TASK, points(sync())); // and again, once
        assertTrue(Rewards.earned(st, ach("first_task")) > 0);
    }

    @Test public void keyAndGoalStepAddUp() {
        Item g = add(Item.GOAL, "Run a marathon");
        Item t = add(Item.TASK, "Run 5 km");
        t.parent = g.id;
        t.key = true;
        sync();
        st.complete(t, true);
        assertTrue(t.keyDone);
        assertEquals(Rewards.P_TASK + Rewards.P_KEY + Rewards.P_GOAL_STEP, points(sync()));
        assertEquals(1, Rewards.progress(st, ach("first_key"))[0]);
        List<Rewards.Entry> today = Rewards.today(st);
        assertEquals(1, today.size());
        assertEquals(Rewards.S_KEY, today.get(0).source);
        assertEquals(t.id, today.get(0).item);
        st.complete(t, false);
        assertFalse(t.keyDone);
    }

    @Test public void habitCheckInAndUndo() {
        Item h = add(Item.HABIT, "Read");
        h.repeat = "daily";
        sync();
        st.complete(h, true);
        assertEquals(Rewards.P_HABIT, points(sync()));
        st.complete(h, false);
        sync();
        assertEquals(0, Rewards.xp(st));
        assertEquals(0, Rewards.day(st, today)[1]);
    }

    @Test public void streakMilestoneBonus() {
        Item h = add(Item.HABIT, "Walk");
        h.repeat = "daily";
        h.streak = 6;
        h.best = 6;
        h.lastDone = Dates.addDays(today, -1) + Dates.HOUR;
        // the check-in done yesterday was counted then
        setNow(Dates.addDays(now, -1));
        sync();
        setNow(now);
        st.complete(h, true);
        assertEquals(7, h.streak);
        assertEquals(Rewards.P_HABIT + Rewards.streakBonus(7), points(sync()));
    }

    @Test public void goalProgressByTenthsNeverTwice() {
        Item g = add(Item.GOAL, "Save");
        g.target = 10;
        g.current = 5;
        List<Rewards.Event> ev = sync();
        // the measure itself (a detail) plus five tenths
        assertEquals(Rewards.P_DETAIL + 5 * Rewards.P_TENTH, points(ev));
        assertTrue(Rewards.earned(st, ach("goal_half")) > 0);
        g.current = 3;
        assertEquals(0, points(sync()));
        g.current = 5;
        assertEquals(0, points(sync()));
        g.current = 6;
        assertEquals(Rewards.P_TENTH, points(sync()));
    }

    @Test public void goalReachedAndReopened() {
        Item g = add(Item.GOAL, "Learn Spanish");
        sync();
        st.complete(g, true);
        assertEquals(Rewards.P_GOAL, points(sync()));
        st.complete(g, false);
        sync();
        assertEquals(0, Rewards.xp(st));
    }

    @Test public void detailsCountOnceEvenIfRetyped() {
        Item g = add(Item.GOAL, "Move abroad");
        g.why = "To be near family";
        assertEquals(Rewards.P_DETAIL, points(sync()));
        g.why = "";
        sync();
        g.why = "Again";
        assertEquals(0, points(sync()));
        assertEquals(Rewards.P_DETAIL, Rewards.xp(st));
    }

    @Test public void levelUpIsAnEvent() {
        for (int k = 0; k < 9; k++) st.complete(add(Item.TASK, "t" + k), true);
        assertFalse(has(sync(), Rewards.E_LEVEL)); // 90 points
        st.complete(add(Item.TASK, "ten"), true);
        List<Rewards.Event> ev = sync();
        assertTrue(has(ev, Rewards.E_LEVEL));
        for (Rewards.Event e : ev) if (e.kind == Rewards.E_LEVEL) assertEquals(2, e.value);
    }

    @Test public void cleanSweepOncePerDay() {
        Item a1 = add(Item.TASK, "a"), b = add(Item.TASK, "b"), c = add(Item.TASK, "c");
        for (Item i : new Item[]{a1, b, c}) i.horizon = Item.H_TODAY;
        st.complete(a1, true);
        st.complete(b, true);
        assertFalse(has(sync(), Rewards.E_SWEEP));
        st.complete(c, true);
        List<Rewards.Event> ev = sync();
        assertTrue(has(ev, Rewards.E_SWEEP));
        assertEquals(Rewards.P_TASK + Rewards.P_SWEEP, points(ev));
        st.complete(add(Item.TASK, "d"), true);
        assertFalse(has(sync(), Rewards.E_SWEEP));
    }

    @Test public void focusIsCapped() throws Exception {
        st.meta.put("fm" + Dates.ymd(today), 35);
        assertEquals(3 * Rewards.P_FOCUS, points(sync()));
        st.meta.put("fm" + Dates.ymd(today), 300);
        sync();
        int[] d = Rewards.day(st, today);
        assertEquals(Rewards.FOCUS_CAP / 10 * Rewards.P_FOCUS, d[0]);
    }

    @Test public void planTomorrowTonightAndWeeklyReviewOnce() {
        Item t = add(Item.TASK, "Call the bank");
        t.due = Dates.addDays(today, 1);
        t.key = true;
        assertEquals(Rewards.P_PLAN, points(sync()));
        assertEquals(0, points(sync()));
        assertEquals(Rewards.P_REVIEW, points(Rewards.sync(st, now)));
        assertEquals(0, points(Rewards.sync(st, now + Dates.HOUR)));
    }

    @Test public void firstRunCreditsThePastQuietly() throws Exception {
        Store old = new Store(new File("build/tmp-rewards"));
        for (int k = 0; k < 3; k++) {
            Item i = new Item();
            i.kind = Item.TASK;
            i.title = "done " + k;
            old.add(i);
            old.complete(i, true);
        }
        Item h = new Item();
        h.kind = Item.HABIT;
        h.best = 10;
        old.add(h);
        List<Rewards.Event> ev = Rewards.sync(old, 0);
        assertTrue(ev.isEmpty());
        assertEquals(3 * Rewards.P_TASK + 10 * Rewards.P_HABIT, Rewards.xp(old));
        assertEquals(0, Rewards.earned(old, ach("first_task"))); // earned before rewards began
        assertEquals(0, Rewards.earned(old, ach("streak_7")));
        // survives a save and load without counting anything twice
        Store back = new Store(new File("build/tmp-rewards"));
        back.fromJson(new JSONObject(old.toJson().toString()));
        assertTrue(Rewards.sync(back, 0).isEmpty());
        assertEquals(Rewards.xp(old), Rewards.xp(back));
    }

    @Test public void harvestListMatchesTheDay() {
        Item g = add(Item.GOAL, "G");
        g.target = 4;
        Item t = add(Item.TASK, "T");
        sync();
        st.complete(t, true);
        g.current = 2;
        sync();
        int sum = 0;
        for (Rewards.Entry e : Rewards.today(st)) sum += e.points;
        assertEquals(Rewards.day(st, today)[0], sum);
        assertEquals(1, Rewards.day(st, today)[1]); // the task is the win; progress shows but is not one
    }
}
