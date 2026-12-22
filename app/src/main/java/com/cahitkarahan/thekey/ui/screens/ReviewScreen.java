package com.cahitkarahan.thekey.ui.screens;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Repeat;
import com.cahitkarahan.thekey.core.Rewards;
import com.cahitkarahan.thekey.core.Score;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Txt;
import com.cahitkarahan.thekey.ui.Editor;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Fx;
import com.cahitkarahan.thekey.ui.Ring;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Rows;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/**
 * Review: the progress principle (seeing progress is the strongest daily motivator) plus
 * Jim Rohn's regular review. Numbers for the last 7 days, a "done list" of wins, life balance,
 * habits, the long horizon, and a door into the guided weekly review.
 */
public final class ReviewScreen extends Screen {
    private static final int DAY_CAP = 5, HABIT_CAP = 8, HORIZON_CAP = 3;
    private final HashSet<String> expanded = new HashSet<String>();
    /** id -> item for this build: Store.goalOf scans the whole list per step, which is O(n²) over thousands of items. */
    private final java.util.HashMap<Long, Item> ids = new java.util.HashMap<Long, Item>();

    @Override public String title() { return U.s(R.string.tab_review); }

    @Override public String subtitle() {
        int n = 0;
        long today = Dates.today();
        for (int d = 0; d < 7; d++) n += st.doneOn(Dates.addDays(today, -d)).size();
        return n == 0 ? null : U.plural(R.plurals.rv_wins_n, n);
    }

    @Override public boolean isTab() { return true; }

    @Override public View build() {
        ids.clear();
        for (Item i : st.items) ids.put(i.id, i);
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 40);
        if (Prefs.rewards()) journey(col);
        weekCard(col);
        reviewCard(col);
        wins(col);
        balance(col);
        habits(col);
        horizon(col);
        return U.scroll(col);
    }

    // ---- the journey: door, points, the trophy room --------------------------------------

    private void journey(LinearLayout col) {
        long xp = Rewards.xp(st);
        int lv = Rewards.levelOf(xp);
        long from = Rewards.doorAt(lv), to = Rewards.doorAt(lv + 1);
        LinearLayout c = U.h();
        c.setGravity(Gravity.CENTER_VERTICAL);
        U.bg(c, U.round(T.surface, 18, T.a(T.accent, 110)));
        U.pad(c, 14, 12, 10, 12);
        Ring r = new Ring(U.ctx, T.accent).stroke(3.5f).label(String.valueOf(lv));
        r.set((float) (xp - from) / Math.max(1, to - from));
        c.addView(r, U.lp(U.dp(46), U.dp(46)));
        LinearLayout t = U.v();
        TextView d = U.title(Fx.door(lv) + " · " + Fx.rank(lv), T.BODY);
        U.ell(d, 1);
        t.addView(d);
        t.addView(Fx.bar((float) (xp - from) / Math.max(1, to - from)), U.lp(U.MP, U.dp(6), 0, 6, 0, 6));
        TextView s = U.tv(Txt.s("rw_journey_line", Fmt.num(Rewards.day(st, Dates.today())[0]), Rewards.earnedCount(st), Rewards.ACH.length),
                T.SMALL, T.muted);
        U.ell(s, 1);
        t.addView(s);
        c.addView(t, U.lp(0, U.WC, 12, 0, 4, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        c.addView(U.icon(Icons.NEXT, T.muted, 18));
        c.setContentDescription(d.getText() + ". " + s.getText());
        U.tap(c, 18, new Runnable() { @Override public void run() { a.push(new TrophyScreen()); } });
        col.addView(c, U.lp(U.MP, U.WC, 0, 8, 0, 0));
    }

    // ---- the week in numbers ----------------------------------------------------------

    private void weekCard(LinearLayout col) {
        long today = Dates.today(), from = Dates.addDays(today, -6), to = Dates.addDays(today, 1);
        int tasks = 0;
        HashSet<Long> moved = new HashSet<Long>();
        for (Item i : st.items) {
            boolean doneNow = i.status == Item.DONE && i.completed >= from && i.completed < to;
            if (doneNow && i.kind == Item.TASK) {
                tasks++;
                Item g = goalOf(i);
                if (g != null) moved.add(g.id);
            }
            if (i.kind == Item.GOAL && (doneNow || (i.target > 0 && i.current > 0 && i.touched >= from))) moved.add(i.id);
        }
        int focus = 0;
        int[] perDay = new int[7];
        String[] labels = new String[7];
        String[] wd = U.arr(R.array.weekdays_short);
        for (int d = 0; d < 7; d++) {
            long day = Dates.addDays(from, d);
            perDay[d] = st.doneOn(day).size();
            labels[d] = wd[Repeat.iso(day) - 1];
            focus += FocusScreen.minutesOn(st, day);
        }
        List<Item> alive = aliveHabits();

        LinearLayout c = U.card();
        U.pad(c, 16, 14, 16, 12);
        c.addView(U.label(U.s(R.string.rv_week)));
        LinearLayout tiles = U.h();
        tiles.setBaselineAligned(false);
        tiles.addView(tile(String.valueOf(tasks), U.s(R.string.rv_tasks_done), T.accent), U.weight(1));
        tiles.addView(tile(String.valueOf(alive.size()), U.s(R.string.rv_habit_streaks), T.coral), U.weight(1));
        tiles.addView(tile(focus > 0 ? Fmt.minutes(focus) : "0", U.s(R.string.rv_focus), T.sky), U.weight(1));
        tiles.addView(tile(String.valueOf(moved.size()), U.s(R.string.rv_goals_moved), T.teal), U.weight(1));
        c.addView(tiles, U.lp(U.MP, U.WC, 0, 10, 0, 6));
        Bars bars = new Bars(U.ctx, perDay, labels);
        bars.setContentDescription(U.s(R.string.rv_chart_desc));
        c.addView(bars, U.lp(U.MP, U.dp(112), 0, 6, 0, 0));
        if (!alive.isEmpty() && Prefs.streaks()) {
            c.addView(U.divider(), U.lp(U.MP, U.WC, 0, 10, 0, 8));
            LinearLayout s = U.h();
            TextView l = U.tv(U.s(R.string.rv_best_streaks), T.SMALL, T.muted);
            s.addView(l, U.lp(U.WC, U.WC, 0, 0, 10, 0));
            LinearLayout chips = U.h();
            int n = 0;
            for (Item h : alive) {
                if (n++ >= 3) break;
                LinearLayout b = U.h();
                U.bg(b, U.round(T.a(T.coral, 30), 12, 0));
                U.pad(b, 6, 3, 8, 3);
                b.addView(U.icon(Icons.FIRE, T.coral, 14));
                TextView t = U.tv(Store.streakNow(h) + "  " + h.title, T.TINY, T.text);
                t.setTypeface(U.medium);
                U.ell(t, 1);
                b.addView(t, U.lp(U.WC, U.WC, 4, 0, 0, 0));
                chips.addView(b, new LinearLayout.LayoutParams(0, U.WC, 1f));
                ((LinearLayout.LayoutParams) b.getLayoutParams()).setMargins(0, 0, U.dp(6), 0);
            }
            s.addView(chips, U.weight(1));
            c.addView(s);
        }
        col.addView(c, U.lp(U.MP, U.WC, 0, 8, 0, 0));
    }

    private View tile(String value, String label, int color) {
        LinearLayout t = U.v();
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView v = U.title(value, T.H2);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        U.ell(v, 1);
        t.addView(v, U.lp(U.MP, U.WC));
        TextView l = U.tv(label, T.TINY, T.muted);
        l.setGravity(Gravity.CENTER);
        U.ell(l, 2);
        t.addView(l, U.lp(U.WC, U.WC, 2, 2, 2, 0));
        t.setContentDescription(value + " " + label);
        return t;
    }

    /**
     * Habits whose streak still stands: at most one missed scheduled day since the last check-in,
     * and only if the grace day was not used already (same rule as Store.complete).
     */
    private List<Item> aliveHabits() {
        List<Item> out = new ArrayList<Item>();
        long today = Dates.today();
        for (Item h : st.of(Item.HABIT, true)) if (Store.streakNow(h) > 0) out.add(h);
        Collections.sort(out, new Comparator<Item>() {
            public int compare(Item x, Item y) { return y.streak < x.streak ? -1 : y.streak == x.streak ? 0 : 1; }
        });
        return out;
    }

    // ---- weekly review entry ---------------------------------------------------------

    /** Highlighted on Sundays and Mondays, or when the last review is more than a week old. */
    static boolean reviewDue() {
        long last = Prefs.l(Prefs.WEEK_REVIEWED, 0), now = Dates.now();
        int dow = Dates.dayOfWeek(now);
        boolean sunMon = dow == Calendar.SUNDAY || dow == Calendar.MONDAY;
        return last == 0 || now - last > 7 * Dates.DAY || (sunMon && now - last > 2 * Dates.DAY);
    }

    private void reviewCard(LinearLayout col) {
        Runnable go = new Runnable() { @Override public void run() { a.push(new WeeklyReview()); } };
        long last = Prefs.l(Prefs.WEEK_REVIEWED, 0);
        LinearLayout c = U.v();
        U.pad(c, 16, 14, 14, 14);
        if (reviewDue()) {
            U.bg(c, U.round(T.a(T.accent, T.dark ? 34 : 40), 20, T.a(T.accent, 140)));
            LinearLayout top = U.h();
            top.addView(U.icon(Icons.CAL, T.accent, 22));
            LinearLayout t = U.v();
            t.addView(U.title(U.s(R.string.rv_due_title), T.H3));
            t.addView(U.tv(U.s(R.string.rv_due_body), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 2, 0, 0));
            top.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            c.addView(top);
            c.addView(U.button(U.s(R.string.rv_start), 0, go), U.lp(U.MP, U.WC, 0, 12, 0, 0));
        } else {
            U.bg(c, U.round(T.surface, 18, T.line));
            LinearLayout r = U.h();
            r.addView(U.icon(Icons.CAL, T.muted, 20));
            TextView t = U.tv(last > 0 ? U.s(R.string.rv_last_review, Fmt.day(last)) : U.s(R.string.rv_never), T.SMALL, T.muted);
            r.addView(t, U.lp(0, U.WC, 12, 0, 8, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            r.addView(U.button(U.s(R.string.rv_start), 2, go));
            c.addView(r);
            U.pad(c, 14, 4, 4, 4);
        }
        col.addView(c, U.lp(U.MP, U.WC, 0, 12, 0, 0));
    }

    // ---- wins --------------------------------------------------------------------------

    private void wins(LinearLayout col) {
        col.addView(Rows.section(U.s(R.string.rv_wins), null, null));
        long today = Dates.today();
        boolean any = false;
        for (int d = 0; d < 7; d++) {
            final long day = Dates.addDays(today, -d);
            List<Item> done = st.doneOn(day);
            if (done.isEmpty()) continue;
            any = true;
            // newest first within the day
            Collections.sort(done, new Comparator<Item>() {
                public int compare(Item x, Item y) { return cmpTime(y, x); }
            });
            TextView h = U.tv(Fmt.day(day) + "  ·  " + done.size(), T.SMALL, T.muted);
            h.setTypeface(U.medium);
            U.pad(h, 4, d == 0 ? 2 : 12, 4, 6);
            col.addView(h);
            LinearLayout card = card();
            final String key = "d" + day;
            boolean all = expanded.contains(key);
            int n = 0;
            for (Item i : done) {
                if (!all && n >= DAY_CAP) break;
                card.addView(Rows.item(a, i, Rows.COMPACT));
                n++;
            }
            col.addView(card);
            more(col, key, done.size(), DAY_CAP);
        }
        if (!any) col.addView(Rows.empty(Icons.LEAF, U.s(R.string.rv_wins_empty), null, null));
    }

    private static int cmpTime(Item x, Item y) {
        long a = x.kind == Item.HABIT ? x.lastDone : x.completed, b = y.kind == Item.HABIT ? y.lastDone : y.completed;
        return a < b ? -1 : a == b ? 0 : 1;
    }

    // ---- balance ------------------------------------------------------------------------

    private String areaOf(Item i) {
        if (i.area.length() > 0) return i.area;
        Item g = goalOf(i);
        return g == null ? "" : g.area;
    }

    /** Same walk as Store.goalOf, through the id map. */
    private Item goalOf(Item it) {
        Item p = ids.get(it.parent);
        for (int guard = 0; p != null && guard < 20; guard++) {
            if (p.kind == Item.GOAL) return p;
            p = ids.get(p.parent);
        }
        return null;
    }

    private void balance(LinearLayout col) {
        int n = Areas.KEYS.length;
        int[] done = new int[n], goals = new int[n];
        long from = Dates.addDays(Dates.today(), -6);
        for (Item i : st.items) {
            int k = Areas.index(areaOf(i));
            if (k < 0) continue;
            if (i.kind == Item.GOAL && i.status == Item.OPEN) goals[k]++;
            boolean d = i.kind == Item.HABIT ? i.lastDone >= from : i.status == Item.DONE && i.completed >= from;
            if (d && i.kind != Item.NOTE) done[k]++;
        }
        int max = 1, rows = 0;
        for (int k = 0; k < n; k++) { max = Math.max(max, done[k]); if (done[k] > 0 || goals[k] > 0) rows++; }
        if (rows == 0) return;
        col.addView(Rows.section(U.s(R.string.rv_balance), null, null));
        LinearLayout c = U.card();
        TextView hint = U.tv(U.s(R.string.rv_balance_hint), T.SMALL, T.muted);
        c.addView(hint, U.lp(U.MP, U.WC, 0, 0, 0, 6));
        for (int k = 0; k < n; k++) {
            if (done[k] == 0 && goals[k] == 0) continue;
            LinearLayout r = U.h();
            TextView name = U.tv(Fmt.area(Areas.KEYS[k]), T.SMALL, T.text);
            U.ell(name, 1);
            r.addView(name, U.weight(1));
            r.addView(U.tv(U.plural(R.plurals.rv_area_line, goals[k], done[k], goals[k]), T.TINY, T.muted));
            c.addView(r, U.lp(U.MP, U.WC, 0, 8, 0, 4));
            c.addView(bar(done[k], max, Areas.COLORS[k]));
        }
        col.addView(c);
    }

    /** A thin rounded bar: filled share in the area color over a quiet track. */
    private View bar(int v, int max, int color) {
        LinearLayout track = U.h();
        U.bg(track, U.round(T.surface2, 4, 0));
        if (v > 0) {
            View fill = new View(U.ctx);
            U.bg(fill, U.round(color, 4, 0));
            track.addView(fill, new LinearLayout.LayoutParams(0, U.dp(8), v));
            if (max > v) track.addView(new View(U.ctx), new LinearLayout.LayoutParams(0, U.dp(8), max - v));
        }
        track.setLayoutParams(U.lp(U.MP, U.dp(8)));
        return track;
    }

    // ---- habits --------------------------------------------------------------------------

    private void habits(LinearLayout col) {
        List<Item> hs = st.of(Item.HABIT, true);
        if (hs.isEmpty()) return;
        Collections.sort(hs, new Comparator<Item>() {
            public int compare(Item x, Item y) { return Score.ci(Store.streakNow(y), Store.streakNow(x)); }
        });
        col.addView(Rows.section(U.s(R.string.rv_habits), null, null));
        LinearLayout card = card();
        boolean all = expanded.contains("habits");
        int n = 0;
        long today = Dates.today();
        for (final Item h : hs) {
            if (!all && n >= HABIT_CAP) break;
            n++;
            LinearLayout r = U.h();
            r.setMinimumHeight(U.dp(56));
            U.pad(r, 14, 8, 10, 8);
            LinearLayout mid = U.v();
            TextView t = U.tv(h.title, T.BODY, T.text);
            U.ell(t, 2);
            mid.addView(t);
            String meta = U.s(R.string.rv_streak_best, Store.streakNow(h), Math.max(h.best, h.streak));
            if (Repeat.is(h.repeat)) meta += "  ·  " + Fmt.repeat(h.repeat);
            TextView m = U.tv(meta, T.SMALL, T.muted);
            U.ell(m, 1);
            mid.addView(m, U.lp(U.MP, U.WC, 0, 2, 0, 0));
            r.addView(mid, U.weight(1));
            boolean doneToday = st.doneToday(h);
            boolean due = !Repeat.is(h.repeat) || Repeat.on(h.repeat, today, h.created);
            if (doneToday) {
                LinearLayout b = U.h();
                U.bg(b, U.round(T.a(T.teal, 34), 12, 0));
                U.pad(b, 8, 4, 10, 4);
                b.addView(U.icon(Icons.CHECK, T.teal, 14));
                b.addView(U.tv(U.s(R.string.rv_h_done), T.TINY, T.teal), U.lp(U.WC, U.WC, 4, 0, 0, 0));
                r.addView(b);
            } else if (due) {
                final View[] from = new View[1];
                TextView chip = U.chip(U.s(R.string.rv_h_due), false, new Runnable() {
                    @Override public void run() { a.toggleDone(h, from[0]); }
                });
                from[0] = chip;
                chip.setContentDescription(U.s(R.string.mark_done) + ": " + h.title);
                r.addView(chip);
            } else {
                r.addView(U.badge(U.s(R.string.rv_h_rest), T.muted));
            }
            U.tap(r, 14, new Runnable() { @Override public void run() { a.edit(h, null); } });
            card.addView(r);
        }
        col.addView(card);
        more(col, "habits", hs.size(), HABIT_CAP);
    }

    // ---- the long horizon ----------------------------------------------------------------

    private void horizon(LinearLayout col) {
        int[] hz = {Item.H_10Y, Item.H_5Y, Item.H_3Y, Item.H_1Y};
        List<List<Item>> groups = new ArrayList<List<Item>>();
        int total = 0;
        for (int h : hz) {
            List<Item> l = new ArrayList<Item>();
            for (Item g : st.of(Item.GOAL, true)) if (g.horizon == h) l.add(g);
            groups.add(l);
            total += l.size();
        }
        col.addView(Rows.section(U.s(R.string.rv_horizon), total > 0 ? U.s(R.string.rv_add_goal) : null, new Runnable() {
            @Override public void run() { Editor.newGoal(a, Item.H_1Y, ""); }
        }));
        if (total == 0) {
            col.addView(Rows.empty(Icons.MOUNTAIN, U.s(R.string.rv_horizon_empty), U.s(R.string.rv_add_goal), new Runnable() {
                @Override public void run() { Editor.newGoal(a, Item.H_1Y, ""); }
            }));
            return;
        }
        LinearLayout card = card();
        boolean first = true;
        for (int k = 0; k < hz.length; k++) {
            List<Item> l = groups.get(k);
            if (l.isEmpty()) continue;
            TextView lab = U.label(Fmt.horizon(hz[k]));
            U.pad(lab, 14, first ? 10 : 14, 14, 2);
            first = false;
            card.addView(lab);
            int n = 0;
            for (Item g : l) {
                if (n++ >= HORIZON_CAP && !expanded.contains("h" + k)) break;
                card.addView(Rows.item(a, g, Rows.COMPACT));
            }
            if (l.size() > HORIZON_CAP && !expanded.contains("h" + k)) {
                final String key = "h" + k;
                TextView m = U.tv(U.s(R.string.pl_show_more, l.size() - HORIZON_CAP), T.SMALL, T.accent);
                m.setTypeface(U.medium);
                m.setMinHeight(U.dp(44));
                m.setGravity(Gravity.CENTER_VERTICAL);
                U.pad(m, 14, 0, 14, 0);
                U.tap(m, 10, new Runnable() { @Override public void run() { expanded.add(key); refresh(); } });
                card.addView(m);
            }
        }
        col.addView(card);
    }

    // ---- helpers ----------------------------------------------------------------------------

    private LinearLayout card() {
        LinearLayout c = U.v();
        U.bg(c, U.round(T.surface, 18, T.line));
        U.pad(c, 2, 2, 2, 2);
        return c;
    }

    private void more(LinearLayout col, final String key, int total, int cap) {
        if (total <= cap) return;
        final boolean all = expanded.contains(key);
        TextView m = U.tv(all ? U.s(R.string.pl_show_less) : U.s(R.string.pl_show_more, total - cap), T.SMALL, T.accent);
        m.setTypeface(U.medium);
        m.setMinHeight(U.dp(44));
        m.setGravity(Gravity.CENTER_VERTICAL);
        U.pad(m, 10, 0, 10, 0);
        U.tap(m, 10, new Runnable() {
            @Override public void run() { if (all) expanded.remove(key); else expanded.add(key); refresh(); }
        });
        col.addView(m, U.lp(U.WC, U.WC));
    }

    /** Seven small rounded bars (one per day, today last and in full accent), counts on top. */
    static final class Bars extends View {
        private final int[] v;
        private final String[] labels;
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private float grow;

        Bars(Context c, int[] values, String[] labels) {
            super(c);
            v = values;
            this.labels = labels;
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setTypeface(U.medium);
            grow = U.Anim.on ? 0 : 1;
        }

        @Override protected void onDraw(Canvas c) {
            int n = v.length;
            if (n == 0) return;
            float w = getWidth(), h = getHeight();
            float labelH = U.dp(18), topH = U.dp(16);
            float chart = h - labelH - topH;
            float slot = w / n, bw = Math.min(U.dp(22), slot * 0.5f), rad = U.dp(6);
            int max = 1;
            for (int x : v) max = Math.max(max, x);
            txt.setTextSize(U.dp(11));
            for (int k = 0; k < n; k++) {
                float cx = slot * k + slot / 2;
                boolean today = k == n - 1;
                float bh = v[k] == 0 ? U.dp(4) : Math.max(U.dp(6), chart * v[k] / (float) max * grow);
                bar.setColor(v[k] == 0 ? T.line : today ? T.accent : T.a(T.accent, 110));
                r.set(cx - bw / 2, topH + chart - bh, cx + bw / 2, topH + chart);
                c.drawRoundRect(r, rad, rad, bar);
                if (v[k] > 0 && grow > 0.95f) {
                    txt.setColor(today ? T.text : T.muted);
                    c.drawText(String.valueOf(v[k]), cx, r.top - U.dp(4), txt);
                }
                txt.setColor(today ? T.text : T.faint);
                c.drawText(labels[k], cx, h - U.dp(4), txt);
            }
            if (grow < 1) {
                grow = Math.min(1, grow + 0.08f);
                postInvalidateDelayed(16);
            }
        }
    }
}
