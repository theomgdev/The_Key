package com.cahitkarahan.thekey.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Transparent priority. Every point has a reason the user can read ("why is this on top?").
 * Inspired by the procrastination equation (Steel): value and expectancy up, delay down.
 */
public final class Score {
    private Score() {}

    public static final String R_KEY = "key", R_OVERDUE = "overdue", R_TODAY = "today", R_SOON = "soon",
            R_IMPORTANT = "important", R_GOAL = "goal", R_QUICK = "quick", R_ALMOST = "almost",
            R_STUCK = "stuck", R_ENERGY = "energy", R_PLANNED = "planned";

    /** Current energy chosen by the user (0 unknown, 1..3). */
    public static int userEnergy = 0;

    public static final class Result {
        public double score;
        public final List<String> reasons = new ArrayList<String>();
    }

    public static Result smart(Item it, Item goal) {
        Result r = new Result();
        double s = 0;
        int imp = it.importance == 0 ? 3 : it.importance;
        s += imp * 1.4;
        if (imp >= 4) r.reasons.add(R_IMPORTANT);
        if (it.key && Store.keyDay(it) == Dates.today()) { s += 8; r.reasons.add(R_KEY); }
        if (it.due > 0 && it.kind != Item.HABIT) { // a habit's due is only its time of day
            int d = Dates.daysFromToday(it.due);
            if (d < 0) { s += 6 + Math.min(3, -d * 0.4); r.reasons.add(R_OVERDUE); }
            else if (d == 0) { s += 5.5; r.reasons.add(R_TODAY); }
            else if (d <= 3) { s += 4 - d * 0.6; r.reasons.add(R_SOON); }
            else if (d <= 14) s += 1.5 - d * 0.08;
        } else if (it.horizon == Item.H_TODAY) { s += 4.5; r.reasons.add(R_PLANNED); }
        else if (it.horizon == Item.H_WEEK) s += 2;
        if (goal != null) {
            s += goal.why.length() > 0 ? 1.6 : 1.0;
            if (goal.key) s += 1;
            r.reasons.add(R_GOAL);
        }
        if (it.minutes > 0 && it.minutes <= 15) { s += 0.9; r.reasons.add(R_QUICK); }
        if (it.effort == 1) s += 0.4;
        if (it.target > 0 && it.progress() >= 0.7 && it.progress() < 1) { s += 1.2; r.reasons.add(R_ALMOST); }
        if (it.postponed >= 3) { s += 0.8; r.reasons.add(R_STUCK); }
        if (userEnergy > 0 && it.energy > 0) {
            if (it.energy <= userEnergy) { s += 0.8; r.reasons.add(R_ENERGY); }
            else s -= 1.5 * (it.energy - userEnergy);
        }
        r.score = s;
        return r;
    }

    // ---- Sorting -------------------------------------------------------------
    public static final String SMART = "smart", IMPORTANCE = "importance", DUE = "due", QUICK = "quick", LONG = "long",
            EASY = "easy", HARD = "hard", NEWEST = "newest", OLDEST = "oldest", FAR = "far", NEAR = "near",
            PROGRESS = "progress", AREA = "area", MANUAL = "manual";
    public static final String[] BUILT_IN = {SMART, IMPORTANCE, DUE, QUICK, LONG, EASY, HARD, PROGRESS, FAR, NEAR, NEWEST, OLDEST, AREA, MANUAL};

    public interface GoalLookup { Item goalOf(Item it); }

    public static void sort(List<Item> list, final String by, final boolean ai, final GoalLookup goals) {
        Comparator<Item> c;
        if (ai) {
            c = new Comparator<Item>() {
                public int compare(Item a, Item b) {
                    return Double.compare(b.aiScore(by), a.aiScore(by));
                }
            };
        } else if (SMART.equals(by)) {
            final java.util.HashMap<Long, Double> cache = new java.util.HashMap<Long, Double>();
            for (Item i : list) cache.put(i.id, smart(i, goals == null ? null : goals.goalOf(i)).score);
            c = new Comparator<Item>() {
                public int compare(Item a, Item b) { return Double.compare(cache.get(b.id), cache.get(a.id)); }
            };
        } else {
            c = new Comparator<Item>() {
                public int compare(Item a, Item b) { return cmp(by, a, b); }
            };
        }
        Collections.sort(list, c);
    }

    static int cmp(String by, Item a, Item b) {
        if (IMPORTANCE.equals(by)) return ci(imp(b), imp(a));
        if (DUE.equals(by)) return cl(dueKey(a), dueKey(b));
        if (QUICK.equals(by)) return ci(minKey(a, true), minKey(b, true));
        if (LONG.equals(by)) return ci(minKey(b, false), minKey(a, false));
        if (EASY.equals(by)) return ci(eff(a, 6), eff(b, 6));
        if (HARD.equals(by)) return ci(eff(b, 0), eff(a, 0));
        if (NEWEST.equals(by)) return cl(b.created, a.created);
        if (OLDEST.equals(by)) return cl(a.created, b.created);
        if (FAR.equals(by)) return ci(hz(b), hz(a));
        if (NEAR.equals(by)) return ci(hzn(a), hzn(b));
        if (PROGRESS.equals(by)) return Double.compare(prog(b), prog(a));
        if (AREA.equals(by)) return ci(areaKey(a), areaKey(b));
        return Double.compare(a.order, b.order);
    }

    private static int imp(Item i) { return i.importance == 0 ? 3 : i.importance; }
    private static long dueKey(Item i) { return i.due == 0 ? Long.MAX_VALUE : i.due; }
    private static int minKey(Item i, boolean asc) { return i.minutes == 0 ? (asc ? Integer.MAX_VALUE : -1) : i.minutes; }
    private static int eff(Item i, int unknown) { return i.effort == 0 ? unknown : i.effort; }
    private static int hz(Item i) { return i.horizon == Item.H_SOMEDAY ? 0 : i.horizon; }
    private static int hzn(Item i) { return i.horizon == 0 || i.horizon == Item.H_SOMEDAY ? 99 : i.horizon; }
    private static double prog(Item i) { return i.target > 0 ? i.progress() : -1; }
    private static int areaKey(Item i) { int x = Areas.index(i.area); return x < 0 ? 99 : x; }

    /** Integer.compare / Long.compare are API 19; keep Android 4.0 safe. */
    public static int ci(int a, int b) { return a < b ? -1 : (a == b ? 0 : 1); }
    public static int cl(long a, long b) { return a < b ? -1 : (a == b ? 0 : 1); }
}
