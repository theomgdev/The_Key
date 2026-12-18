package com.cahitkarahan.thekey.core;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class ScoreTest extends ClockTestBase {

    private static long ids = 1;

    private static Item item(String title) {
        Item i = new Item();
        i.id = ids++;
        i.title = title;
        return i;
    }

    private static List<String> titles(List<Item> l) {
        List<String> out = new ArrayList<String>();
        for (Item i : l) out.add(i.title);
        return out;
    }

    private static double score(Item i) { return Score.smart(i, null).score; }

    // ---- smart: reasons ------------------------------------------------------------

    @Test
    public void plainItemHasNoReasons() throws Exception {
        Score.Result r = Score.smart(item("x"), null);
        assertTrue(r.reasons.isEmpty());
        assertEquals(3 * 1.4, r.score, 1e-9);
    }

    @Test
    public void importanceReason() throws Exception {
        Item i = item("x");
        i.importance = 4;
        assertTrue(Score.smart(i, null).reasons.contains(Score.R_IMPORTANT));
        i.importance = 3;
        assertFalse(Score.smart(i, null).reasons.contains(Score.R_IMPORTANT));
        i.importance = 1;
        assertTrue(score(i) < score(item("default")));
    }

    @Test
    public void keyReason() throws Exception {
        Item i = item("x");
        i.key = true;
        Score.Result r = Score.smart(i, null);
        assertTrue(r.reasons.contains(Score.R_KEY));
        assertEquals(3 * 1.4 + 8, r.score, 1e-9);
    }

    @Test
    public void habitTimeOfDayIsNotOverdue() throws Exception {
        Item h = item("stretch");
        h.kind = Item.HABIT;
        h.repeat = "d";
        h.due = at(2026, 12, 1, 7, 0); // set two weeks ago: only 07:00 matters
        h.dueTime = true;
        assertFalse(Score.smart(h, null).reasons.contains(Score.R_OVERDUE));
        Item k = item("key tomorrow");
        k.key = true;
        k.due = Dates.addDays(today, 1);
        assertFalse(Score.smart(k, null).reasons.contains(Score.R_KEY)); // tomorrow's Key, not today's
        k.due = today;
        assertTrue(Score.smart(k, null).reasons.contains(Score.R_KEY));
    }

    @Test
    public void dueReasons() throws Exception {
        Item over = item("over"); over.due = Dates.addDays(today, -2);
        Item tod = item("today"); tod.due = at(2026, 12, 16, 23, 0); tod.dueTime = true;
        Item soon = item("soon"); soon.due = Dates.addDays(today, 2);
        Item later = item("later"); later.due = Dates.addDays(today, 10);
        Item far = item("far"); far.due = Dates.addDays(today, 40);
        assertEquals(Arrays.asList(Score.R_OVERDUE), Score.smart(over, null).reasons);
        assertEquals(Arrays.asList(Score.R_TODAY), Score.smart(tod, null).reasons);
        assertEquals(Arrays.asList(Score.R_SOON), Score.smart(soon, null).reasons);
        assertTrue(Score.smart(later, null).reasons.isEmpty());
        assertTrue(score(over) > score(tod));
        assertTrue(score(tod) > score(soon));
        assertTrue(score(soon) > score(later));
        assertTrue(score(later) > score(far));
        assertEquals(score(item("none")), score(far), 1e-9);
        // overdue bonus grows but is capped
        Item veryOld = item("old"); veryOld.due = Dates.addDays(today, -100);
        Item old = item("old2"); old.due = Dates.addDays(today, -8);
        assertTrue(score(veryOld) > score(over));
        assertEquals(score(old), score(veryOld), 1e-9);
    }

    @Test
    public void horizonReasons() throws Exception {
        Item t = item("t"); t.horizon = Item.H_TODAY;
        Item w = item("w"); w.horizon = Item.H_WEEK;
        assertEquals(Arrays.asList(Score.R_PLANNED), Score.smart(t, null).reasons);
        assertTrue(Score.smart(w, null).reasons.isEmpty());
        assertTrue(score(t) > score(w));
        assertTrue(score(w) > score(item("none")));
        // a due date wins over the horizon
        t.due = Dates.addDays(today, 5);
        assertFalse(Score.smart(t, null).reasons.contains(Score.R_PLANNED));
    }

    @Test
    public void goalReason() throws Exception {
        Item i = item("step");
        Item g = item("goal"); g.kind = Item.GOAL;
        Item gw = item("goal why"); gw.kind = Item.GOAL; gw.why = "because";
        Item gk = item("goal key"); gk.kind = Item.GOAL; gk.why = "because"; gk.key = true;
        assertTrue(Score.smart(i, g).reasons.contains(Score.R_GOAL));
        double plain = score(i), sg = Score.smart(i, g).score, sgw = Score.smart(i, gw).score, sgk = Score.smart(i, gk).score;
        assertTrue(sg > plain);
        assertTrue(sgw > sg);
        assertTrue(sgk > sgw);
    }

    @Test
    public void quickAlmostStuckReasons() throws Exception {
        Item q = item("q"); q.minutes = 15;
        assertTrue(Score.smart(q, null).reasons.contains(Score.R_QUICK));
        q.minutes = 16;
        assertFalse(Score.smart(q, null).reasons.contains(Score.R_QUICK));

        Item a = item("a"); a.target = 10; a.current = 8;
        assertTrue(Score.smart(a, null).reasons.contains(Score.R_ALMOST));
        a.current = 10;
        assertFalse(Score.smart(a, null).reasons.contains(Score.R_ALMOST));
        a.current = 5;
        assertFalse(Score.smart(a, null).reasons.contains(Score.R_ALMOST));

        Item s = item("s"); s.postponed = 3;
        assertTrue(Score.smart(s, null).reasons.contains(Score.R_STUCK));
        s.postponed = 2;
        assertFalse(Score.smart(s, null).reasons.contains(Score.R_STUCK));

        Item e = item("e"); e.effort = 1;
        assertTrue(score(e) > score(item("x")));
    }

    @Test
    public void energyMatching() throws Exception {
        Item low = item("low"); low.energy = 1;
        Item high = item("high"); high.energy = 3;
        assertTrue(Score.smart(low, null).reasons.isEmpty()); // user energy unknown
        Score.userEnergy = 2;
        assertTrue(Score.smart(low, null).reasons.contains(Score.R_ENERGY));
        assertFalse(Score.smart(high, null).reasons.contains(Score.R_ENERGY));
        assertTrue(score(low) > score(item("unknown")));
        assertTrue(score(high) < score(item("unknown")));
        Score.userEnergy = 3;
        assertTrue(Score.smart(high, null).reasons.contains(Score.R_ENERGY));
    }

    @Test
    public void keyBeatsEverythingElse() throws Exception {
        Item overdueImportant = item("oi"); overdueImportant.importance = 5; overdueImportant.due = Dates.addDays(today, -1);
        Item keyToday = item("kt"); keyToday.key = true; keyToday.due = today;
        assertTrue(score(keyToday) > score(overdueImportant));
    }

    // ---- sorting ------------------------------------------------------------------------

    private List<Item> sample() {
        ids = 100;
        Item a = item("a"); a.importance = 5; a.due = Dates.addDays(today, 3); a.minutes = 60; a.effort = 4;
        a.created = 1000; a.horizon = Item.H_1Y; a.target = 10; a.current = 2; a.area = "work"; a.order = 3;
        Item b = item("b"); b.importance = 1; b.due = Dates.addDays(today, -1); b.minutes = 5; b.effort = 1;
        b.created = 3000; b.horizon = Item.H_10Y; b.target = 10; b.current = 9; b.area = "health"; b.order = 1;
        Item c = item("c"); c.importance = 0; c.due = 0; c.minutes = 0; c.effort = 0;
        c.created = 2000; c.horizon = Item.H_SOMEDAY; c.area = ""; c.order = 2;
        Item d = item("d"); d.importance = 4; d.due = today; d.minutes = 30; d.effort = 2;
        d.created = 4000; d.horizon = Item.H_WEEK; d.target = 4; d.current = 2; d.area = "people"; d.order = 0.5;
        return new ArrayList<Item>(Arrays.asList(a, b, c, d));
    }

    private List<String> sorted(String by) {
        List<Item> l = sample();
        Score.sort(l, by, false, null);
        return titles(l);
    }

    @Test
    public void sortByEveryBuiltInCriterion() throws Exception {
        Map<String, List<String>> want = new HashMap<String, List<String>>();
        want.put(Score.IMPORTANCE, Arrays.asList("a", "d", "c", "b"));   // unset counts as 3
        want.put(Score.DUE, Arrays.asList("b", "d", "a", "c"));          // no due last
        want.put(Score.QUICK, Arrays.asList("b", "d", "a", "c"));        // unknown last
        want.put(Score.LONG, Arrays.asList("a", "d", "b", "c"));         // unknown last
        want.put(Score.EASY, Arrays.asList("b", "d", "a", "c"));         // unknown last
        want.put(Score.HARD, Arrays.asList("a", "d", "b", "c"));         // unknown last
        want.put(Score.PROGRESS, Arrays.asList("b", "d", "a", "c"));     // no target last
        want.put(Score.FAR, Arrays.asList("b", "a", "d", "c"));          // someday last
        want.put(Score.NEAR, Arrays.asList("d", "a", "b", "c"));         // someday last
        want.put(Score.NEWEST, Arrays.asList("d", "b", "c", "a"));
        want.put(Score.OLDEST, Arrays.asList("a", "c", "b", "d"));
        want.put(Score.AREA, Arrays.asList("b", "d", "a", "c"));         // Areas.KEYS order, none last
        want.put(Score.MANUAL, Arrays.asList("d", "b", "c", "a"));
        want.put(Score.SMART, Arrays.asList("d", "b", "a", "c"));
        for (String by : Score.BUILT_IN) {
            assertTrue("no expectation for " + by, want.containsKey(by));
            assertEquals(by, want.get(by), sorted(by));
        }
        assertEquals(want.size(), Score.BUILT_IN.length);
    }

    @Test
    public void unknownCriterionFallsBackToManual() throws Exception {
        assertEquals(sorted(Score.MANUAL), sorted("whatever"));
    }

    @Test
    public void smartSortMatchesSmartScores() throws Exception {
        List<Item> l = sample();
        Score.sort(l, Score.SMART, false, null);
        for (int k = 1; k < l.size(); k++) assertTrue(score(l.get(k - 1)) >= score(l.get(k)));
    }

    @Test
    public void smartSortUsesGoalLookup() throws Exception {
        ids = 500;
        final Item goal = item("goal"); goal.kind = Item.GOAL; goal.why = "w"; goal.key = true;
        Item x = item("x"); x.parent = goal.id;
        Item y = item("y");
        List<Item> l = new ArrayList<Item>(Arrays.asList(y, x));
        Score.sort(l, Score.SMART, false, null);
        assertEquals(Arrays.asList("y", "x"), titles(l)); // equal without goals: stable
        Score.sort(l, Score.SMART, false, new Score.GoalLookup() {
            public Item goalOf(Item it) { return it.parent == goal.id ? goal : null; }
        });
        assertEquals(Arrays.asList("x", "y"), titles(l));
    }

    @Test
    public void aiSortUsesCachedScoresUnknownLast() throws Exception {
        List<Item> l = sample();
        l.get(0).setAi("fun", 2, "meh");      // a
        l.get(1).setAi("fun", 9, "great");    // b
        l.get(3).setAi("fun", 5, "ok");       // d
        l.get(2).setAi("other", 10, "");      // c has no "fun" score
        Score.sort(l, "fun", true, null);
        assertEquals(Arrays.asList("b", "d", "a", "c"), titles(l));
        // ai=true ignores the built-in meaning of the key
        Item a = l.get(2);
        assertEquals("a", a.title);
        a.setAi(Score.OLDEST, 10, "");
        Score.sort(l, Score.OLDEST, true, null);
        assertEquals("a", l.get(0).title);
    }

    @Test
    public void sortIsStableForTies() throws Exception {
        ids = 900;
        List<Item> l = new ArrayList<Item>();
        for (int k = 0; k < 20; k++) l.add(item("t" + k));
        Score.sort(l, Score.IMPORTANCE, false, null);
        for (int k = 0; k < 20; k++) assertEquals("t" + k, l.get(k).title);
    }

    @Test
    public void sortEmptyAndSingle() throws Exception {
        List<Item> l = new ArrayList<Item>();
        for (String by : Score.BUILT_IN) Score.sort(l, by, false, null);
        l.add(item("one"));
        for (String by : Score.BUILT_IN) Score.sort(l, by, false, null);
        Score.sort(l, "x", true, null);
        assertEquals(1, l.size());
    }

    @Test
    public void compareHelpers() throws Exception {
        assertEquals(-1, Score.ci(1, 2));
        assertEquals(0, Score.ci(2, 2));
        assertEquals(1, Score.ci(3, 2));
        assertEquals(-1, Score.ci(Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertEquals(-1, Score.cl(1L, 2L));
        assertEquals(0, Score.cl(5L, 5L));
        assertEquals(1, Score.cl(Long.MAX_VALUE, Long.MIN_VALUE));
    }
}
