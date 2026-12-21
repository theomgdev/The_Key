package com.cahitkarahan.thekey.ui.screens;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Editor;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Ring;
import com.cahitkarahan.thekey.ui.Rows;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.Sheet;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Goals: the heart of Jim Rohn's method. Open goals grouped by how far away they are (or by life
 * area), a life balance strip that shows which rooms of a life are empty, the dream list, and a
 * quiet place for achieved and "someday" goals.
 */
public final class GoalsScreen extends Screen {
    /** Horizon groups, soonest first: what is near gets done, what is far gives direction. */
    private static final int[] GROUPS = {Item.H_MONTH, Item.H_1Y, Item.H_3Y, Item.H_5Y, Item.H_10Y, Item.H_NONE};

    private boolean byArea, showAchieved, showSomeday;
    private String filter; // area key or null
    /** Goal progress for this build: the sort and every card ask for it, and each ask walks all items. */
    private final java.util.HashMap<Long, Double> prog = new java.util.HashMap<Long, Double>();

    @Override public String title() { return U.s(R.string.g_tab_title); }

    @Override public String subtitle() {
        int n = roots(st.of(Item.GOAL, true)).size();
        return n == 0 ? null : U.plural(R.plurals.g_in_motion, n);
    }

    @Override public boolean isTab() { return true; }

    @Override public boolean fab() { return true; }

    @Override public void onFab() { Editor.newGoal(a, Item.H_1Y, filter); }

    @Override public void headerActions(List<Object[]> out) {
        if (count(st.of(Item.GOAL, false), Item.DONE) == 0) return;
        out.add(new Object[]{Icons.CHECK, U.s(showAchieved ? R.string.g_hide_achieved : R.string.g_show_achieved), new Runnable() {
            @Override public void run() { showAchieved = !showAchieved; refresh(); }
        }});
    }

    @Override public View build() {
        prog.clear();
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 96);
        List<Item> open = roots(st.of(Item.GOAL, true));
        List<Item> achieved = new ArrayList<Item>();
        for (Item g : st.of(Item.GOAL, false)) if (g.status == Item.DONE) achieved.add(g);

        if (open.isEmpty() && achieved.isEmpty()) {
            firstGoal(col);
            col.addView(dreamCard(), U.lp(U.MP, U.WC, 0, 12, 0, 0));
            return U.scroll(col);
        }
        if (filter != null && Areas.index(filter) < 0) filter = null;

        balance(col, st.of(Item.GOAL, true));
        col.addView(segmented(), U.lp(U.MP, U.WC, 0, 14, 0, 2));

        List<Item> shown = new ArrayList<Item>(), someday = new ArrayList<Item>();
        for (Item g : open) {
            if (filter != null && !filter.equals(g.area)) continue;
            if (g.horizon == Item.H_SOMEDAY) someday.add(g); else shown.add(g);
        }
        sortGoals(shown);

        if (shown.isEmpty()) {
            String text = filter != null ? U.s(R.string.g_area_empty, Fmt.areaName(filter))
                    : open.isEmpty() ? U.s(R.string.g_all_achieved) : U.s(R.string.g_only_someday);
            col.addView(Rows.empty(Icons.MOUNTAIN, text, U.s(R.string.g_add_goal), new Runnable() {
                @Override public void run() { onFab(); }
            }));
        } else if (byArea) {
            for (int i = 0; i <= Areas.KEYS.length; i++) {
                String key = i < Areas.KEYS.length ? Areas.KEYS[i] : "";
                List<Item> group = new ArrayList<Item>();
                for (Item g : shown) if (key.equals(Areas.index(g.area) < 0 ? "" : g.area)) group.add(g);
                if (!group.isEmpty()) group(col, areaHeader(key, group.size()), group);
            }
        } else {
            for (int h : GROUPS) {
                List<Item> group = new ArrayList<Item>();
                for (Item g : shown) if (bucket(g.horizon) == h) group.add(g);
                if (!group.isEmpty()) group(col, horizonHeader(h, group.size()), group);
            }
        }

        if (!someday.isEmpty()) somedaySection(col, someday);
        col.addView(dreamCard(), U.lp(U.MP, U.WC, 0, 22, 0, 0));
        achievedSection(col, achieved);
        return U.scroll(col);
    }

    // ---- data helpers ----

    /** Goals whose parent goal is still open live on that goal's page, not here. */
    private List<Item> roots(List<Item> goals) {
        List<Item> out = new ArrayList<Item>();
        for (Item g : goals) {
            Item p = st.goalOf(g);
            if (p == null || p.status != Item.OPEN) out.add(g);
        }
        return out;
    }

    private static int count(List<Item> l, int status) {
        int n = 0;
        for (Item i : l) if (i.status == status) n++;
        return n;
    }

    /** Short horizons (today, week) are task words; for goals they all mean "this month". */
    private static int bucket(int h) { return h == Item.H_TODAY || h == Item.H_WEEK ? Item.H_MONTH : h; }

    private void sortGoals(List<Item> l) {
        Collections.sort(l, new Comparator<Item>() {
            @Override public int compare(Item x, Item y) {
                // deadlines first, then the furthest along (goal-gradient: finish what is close)
                long dx = x.due == 0 ? Long.MAX_VALUE : x.due, dy = y.due == 0 ? Long.MAX_VALUE : y.due;
                if (dx != dy) return dx < dy ? -1 : 1;
                return Double.compare(progress(y), progress(x));
            }
        });
    }

    private double progress(Item g) {
        Double p = prog.get(g.id);
        if (p == null) { p = st.progress(g); prog.put(g.id, p); }
        return p;
    }

    private Item nextStep(Item g) {
        for (Item c : st.children(g.id))
            if (c.status == Item.OPEN && (c.kind == Item.TASK || c.kind == Item.HABIT)) return c;
        return null;
    }

    // ---- life balance ----

    /** Nine small bars, one per life area. Height = open goals there. Tap to filter. */
    private void balance(LinearLayout col, List<Item> open) {
        int[] n = new int[Areas.KEYS.length];
        int max = 1, empty = 0;
        for (Item g : open) { int i = Areas.index(g.area); if (i >= 0) n[i]++; }
        for (int v : n) { max = Math.max(max, v); if (v == 0) empty++; }

        LinearLayout c = U.card();
        U.pad(c, 14, 12, 14, 8);
        LinearLayout top = U.h();
        top.addView(U.label(U.s(R.string.g_balance)), U.weight(1));
        TextView hint = U.tv(filter != null ? U.s(R.string.g_show_all)
                : empty > 0 ? U.plural(R.plurals.g_empty_areas, empty) : U.s(R.string.g_balance_full), T.SMALL,
                filter != null ? T.accent : T.muted);
        if (filter != null) {
            hint.setTypeface(U.medium);
            U.pad(hint, 10, 6, 4, 6);
            U.tap(hint, 10, new Runnable() { @Override public void run() { filter = null; refresh(); } });
        }
        top.addView(hint);
        c.addView(top);

        LinearLayout bars = U.h();
        bars.setGravity(Gravity.BOTTOM);
        for (int i = 0; i < n.length; i++) {
            final String key = Areas.KEYS[i];
            boolean on = key.equals(filter), dim = filter != null && !on;
            int color = Areas.COLORS[i];
            LinearLayout cell = U.v();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            U.pad(cell, 0, 8, 0, 4);
            FrameLayout well = new FrameLayout(U.ctx);
            U.bg(well, U.round(T.a(color, 26), 5, 0));
            View bar = new View(U.ctx);
            U.bg(bar, U.round(n[i] == 0 ? T.a(color, 60) : color, 5, 0));
            int h = n[i] == 0 ? U.dp(4) : U.dp(10) + (int) (U.dp(30) * n[i] / (float) max);
            well.addView(bar, U.flp(U.MP, h, Gravity.BOTTOM));
            cell.addView(well, U.lp(U.dp(14), U.dp(40)));
            TextView e = U.tv(Fmt.areaIcon(i), T.SMALL, T.text);
            e.setGravity(Gravity.CENTER);
            cell.addView(e, U.lp(U.WC, U.WC, 0, 6, 0, 0));
            View dot = new View(U.ctx);
            U.bg(dot, U.oval(on ? T.accent : 0));
            cell.addView(dot, U.lp(U.dp(4), U.dp(4), 0, 3, 0, 0));
            if (dim) cell.setAlpha(0.4f);
            cell.setContentDescription(Fmt.areaName(key) + ": " + n[i]);
            U.tap(cell, 12, new Runnable() {
                @Override public void run() { filter = key.equals(filter) ? null : key; refresh(); }
            });
            bars.addView(cell, U.weight(1));
        }
        c.addView(bars);
        // The introduction keeps up to two more interests after the first goal.
        org.json.JSONArray focus = st.meta.optJSONArray("focusAreas");
        if (filter == null && focus != null) {
            U.Flow suggestions = new U.Flow();
            for (int i = 1; i < Math.min(3, focus.length()); i++) {
                final String area = focus.optString(i);
                int index = Areas.index(area);
                if (index < 0 || n[index] > 0) continue;
                suggestions.addView(U.chip(U.s(R.string.g_add_in_area, Fmt.areaName(area)), false,
                        () -> Editor.newGoal(a, Item.H_1Y, area)));
            }
            if (suggestions.getChildCount() > 0) c.addView(suggestions, U.lp(U.MP, U.WC, 0, 6, 0, 2));
        }
        col.addView(c, U.lp(U.MP, U.WC, 0, 8, 0, 0));
    }

    // ---- grouping ----

    private View segmented() {
        LinearLayout s = U.h();
        U.bg(s, U.round(T.surface2, 14, T.line));
        U.pad(s, 3, 3, 3, 3);
        s.addView(segment(U.s(R.string.g_by_horizon), !byArea, false), U.weight(1));
        s.addView(segment(U.s(R.string.g_by_area), byArea, true), U.weight(1));
        return s;
    }

    private View segment(String text, boolean on, final boolean area) {
        TextView t = U.tv(text, T.SMALL, on ? T.text : T.muted);
        t.setTypeface(U.medium);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(U.dp(40));
        if (on) U.bg(t, U.round(T.surface, 11, T.line));
        t.setSelected(on); // TalkBack says which grouping is on
        U.tap(t, 11, new Runnable() { @Override public void run() { byArea = area; refresh(); } });
        return t;
    }

    private View horizonHeader(int h, int n) { return header(null, 0, horizonName(h), n); }

    private View areaHeader(String key, int n) {
        int i = Areas.index(key);
        return header(i < 0 ? null : Fmt.areaIcon(i), i < 0 ? T.faint : Areas.COLORS[i],
                i < 0 ? U.s(R.string.g_no_area) : Fmt.areaName(key), n);
    }

    private View header(String emoji, int color, String name, int n) {
        LinearLayout l = U.h();
        U.pad(l, 4, 20, 4, 8);
        if (color != 0) {
            View dot = new View(U.ctx);
            U.bg(dot, U.oval(color));
            l.addView(dot, U.lp(U.dp(8), U.dp(8), 0, 0, 8, 0));
        }
        if (emoji != null) l.addView(U.tv(emoji, T.SMALL, T.text), U.lp(U.WC, U.WC, 0, 0, 6, 0));
        l.addView(U.label(name));
        l.addView(U.tv("  " + n, T.TINY, T.faint));
        return l;
    }

    private void group(LinearLayout col, View head, List<Item> goals) {
        col.addView(head);
        int i = 0;
        for (Item g : goals) {
            View card = card(g);
            col.addView(card, U.lp(U.MP, U.WC, 0, i == 0 ? 0 : 8, 0, 0));
            U.enter(card, Math.min(i++, 6) * 30);
        }
    }

    private static String horizonName(int h) {
        int b = bucket(h);
        return b == Item.H_MONTH ? U.s(R.string.g_this_month) : b == Item.H_NONE ? U.s(R.string.g_no_horizon) : Fmt.horizon(b);
    }

    // ---- the goal card ----

    private View card(final Item g) {
        boolean hasArea = Areas.index(g.area) >= 0;
        int color = hasArea ? Areas.color(g.area) : T.accent;
        double p = progress(g);
        LinearLayout c = U.h();
        c.setGravity(Gravity.TOP);
        U.bg(c, U.round(T.surface, 18, T.line));
        U.pad(c, 0, 0, 14, 0);

        // area color as a slim accent on the left edge
        View stripe = new View(U.ctx);
        U.bg(stripe, U.round(color, 2, 0));
        c.addView(stripe, U.lp(U.dp(4), U.MP, 0, 16, 0, 16));

        LinearLayout mid = U.v();
        U.pad(mid, 12, 14, 8, 14);
        TextView t = U.title(g.title, T.H3);
        U.ell(t, 2);
        mid.addView(t);
        if (g.why.trim().length() > 0) {
            TextView why = U.tv(g.why.trim(), T.SMALL, T.muted);
            why.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
            U.ell(why, 2);
            mid.addView(why, U.lp(U.MP, U.WC, 0, 4, 0, 0));
        }
        LinearLayout meta = U.h();
        if (byArea) meta.addView(U.badge(horizonName(g.horizon), T.accent), U.lp(U.WC, U.WC, 0, 0, 6, 0));
        else if (hasArea) meta.addView(U.badge(Fmt.area(g.area), color), U.lp(U.WC, U.WC, 0, 0, 6, 0));
        if (g.due > 0) {
            boolean late = Dates.daysFromToday(g.due) < 0;
            meta.addView(U.badge(U.s(R.string.g_by_date, Fmt.day(g.due)), late ? T.coral : T.muted));
        }
        if (meta.getChildCount() > 0) mid.addView(meta, U.lp(U.MP, U.WC, 0, 8, 0, 0));
        Item next = nextStep(g);
        if (next != null) {
            LinearLayout nr = U.h();
            nr.addView(U.icon(Icons.NEXT, T.accent, 14));
            TextView nt = U.tv(next.title, T.SMALL, T.text);
            U.ell(nt, 1);
            nr.addView(nt, U.lp(0, U.WC, 4, 0, 0, 0));
            ((LinearLayout.LayoutParams) nt.getLayoutParams()).weight = 1;
            mid.addView(nr, U.lp(U.MP, U.WC, 0, 8, 0, 0));
        } else if (p < 1) {
            mid.addView(U.tv(U.s(R.string.g_no_next), T.SMALL, T.faint), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        }
        c.addView(mid, U.weight(1));

        LinearLayout right = U.v();
        right.setGravity(Gravity.CENTER_HORIZONTAL);
        U.pad(right, 0, 16, 0, 12);
        Ring r = new Ring(U.ctx, p >= 0.7 ? T.teal : color).stroke(4).label(Fmt.pct(p));
        r.set((float) p);
        right.addView(r, U.lp(U.dp(50), U.dp(50)));
        if (g.target > 0) {
            TextView m = U.tv(Fmt.num(g.current) + "/" + Fmt.num(g.target) + (g.unit.length() > 0 ? " " + g.unit : ""), T.TINY, T.muted);
            m.setGravity(Gravity.CENTER);
            U.ell(m, 1);
            right.addView(m, U.lp(U.dp(64), U.WC, 0, 6, 0, 0));
        }
        c.addView(right);

        c.setMinimumHeight(U.dp(72));
        // TalkBack hears what the card shows: title, progress, deadline and the next step
        StringBuilder cd = new StringBuilder(g.title).append(", ").append(Fmt.pct(p));
        if (g.due > 0) cd.append(", ").append(U.s(R.string.g_by_date, Fmt.day(g.due)));
        if (next != null) cd.append(", ").append(U.s(R.string.g_share_next, next.title));
        c.setContentDescription(cd);
        U.tap(c, 18, new Runnable() { @Override public void run() { a.openGoal(g); } });
        c.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { U.haptic(v); Rows.menu(a, g); return true; }
        });
        return c;
    }

    // ---- someday, achieved ----

    /** Someday goals rest out of sight, but get a nudge: is one ready to become real this year? */
    private void somedaySection(LinearLayout col, List<Item> someday) {
        col.addView(Rows.section(U.s(R.string.g_someday_n, someday.size()), U.s(showSomeday ? R.string.g_hide : R.string.g_revisit),
                new Runnable() { @Override public void run() { showSomeday = !showSomeday; refresh(); } }));
        if (!showSomeday) return;
        if (Prefs.tips()) {
            TextView tip = U.tv(U.s(R.string.g_someday_tip), T.SMALL, T.muted);
            U.pad(tip, 4, 0, 4, 8);
            col.addView(tip);
        }
        LinearLayout list = list();
        for (final Item g : someday) {
            LinearLayout row = U.h();
            row.addView(Rows.item(a, g, Rows.COMPACT), U.weight(1));
            TextView go = U.tv(U.s(R.string.g_this_year), T.SMALL, T.accent);
            go.setTypeface(U.medium);
            go.setGravity(Gravity.CENTER);
            go.setMinHeight(U.dp(44));
            U.pad(go, 10, 0, 12, 0);
            U.tap(go, 12, new Runnable() {
                @Override public void run() {
                    g.horizon = Item.H_1Y;
                    st.touch(g);
                    st.changed();
                    a.snack(U.s(R.string.g_moved_year, g.title), U.s(R.string.g_undo), new Runnable() {
                        @Override public void run() { g.horizon = Item.H_SOMEDAY; st.touch(g); st.changed(); }
                    });
                }
            });
            row.addView(go);
            list.addView(row);
        }
        col.addView(list);
    }

    private void achievedSection(LinearLayout col, List<Item> achieved) {
        List<Item> l = new ArrayList<Item>();
        for (Item g : achieved) if (filter == null || filter.equals(g.area)) l.add(g);
        if (l.isEmpty()) return;
        Collections.sort(l, new Comparator<Item>() {
            @Override public int compare(Item x, Item y) { return x.completed == y.completed ? 0 : x.completed > y.completed ? -1 : 1; }
        });
        col.addView(Rows.section(U.s(R.string.g_achieved_n, l.size()), U.s(showAchieved ? R.string.g_hide : R.string.g_show),
                new Runnable() { @Override public void run() { showAchieved = !showAchieved; refresh(); } }));
        if (!showAchieved) return;
        LinearLayout list = list();
        for (Item g : l) list.addView(Rows.item(a, g, Rows.COMPACT));
        col.addView(list);
    }

    private LinearLayout list() {
        LinearLayout c = U.v();
        U.bg(c, U.round(T.surface, 18, T.line));
        U.pad(c, 2, 2, 2, 2);
        return c;
    }

    // ---- first run and the dream list ----

    /** Rohn starts far away: picture the life first, then work back to this year. */
    private void firstGoal(LinearLayout col) {
        LinearLayout c = U.card();
        U.pad(c, 20, 22, 20, 20);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        U.bg(c, U.round(T.a(T.accent, T.dark ? 22 : 28), 18, T.a(T.accent, 90)));
        c.addView(U.icon(Icons.MOUNTAIN, T.accent, 40));
        TextView t = U.title(U.s(R.string.g_start_title), T.H2);
        t.setGravity(Gravity.CENTER);
        c.addView(t, U.lp(U.WC, U.WC, 0, 12, 0, 0));
        TextView b = U.tv(U.s(R.string.g_start_body), T.BODY, T.muted);
        b.setGravity(Gravity.CENTER);
        c.addView(b, U.lp(U.WC, U.WC, 0, 8, 0, 16));
        c.addView(U.button(U.s(R.string.g_start_10y), 0, new Runnable() {
            @Override public void run() { Editor.newGoal(a, Item.H_10Y, null); }
        }), U.lp(U.MP, U.WC));
        c.addView(U.button(U.s(R.string.g_start_1y), 1, new Runnable() {
            @Override public void run() { Editor.newGoal(a, Item.H_1Y, null); }
        }), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        col.addView(c, U.lp(U.MP, U.WC, 0, 10, 0, 0));
    }

    private View dreamCard() {
        LinearLayout c = U.card();
        LinearLayout r = U.h();
        r.addView(U.icon(Icons.STAR, T.accent, 22));
        LinearLayout t = U.v();
        t.addView(U.title(U.s(R.string.g_dream_title), T.H3));
        t.addView(U.tv(U.s(R.string.g_dream_body), T.SMALL, T.muted));
        r.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        r.addView(U.icon(Icons.NEXT, T.muted, 18));
        c.addView(r);
        U.tap(c, 18, new Runnable() { @Override public void run() { dreamSheet(); } });
        return c;
    }

    /** Be, do, have, see, go, share: six doors into what a person really wants. */
    private void dreamSheet() {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.g_dream_title), T.H2));
        s.add(U.tv(U.s(R.string.g_dream_explain), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 10));
        String[] q = U.arr(R.array.g_dream_prompts);
        String[] icons = {Icons.USER, Icons.BOLT, Icons.BOX, Icons.EYE, Icons.GLOBE, Icons.HEART};
        // a likely area per prompt; the editor lets the person change it
        final String[] areas = {"growth", "skills", "things", "joy", "joy", "giving"};
        for (int i = 0; i < 6 && i < q.length; i++) {
            final String area = areas[i];
            s.add(Rows.action(icons[i], q[i], new Runnable() {
                @Override public void run() {
                    if (!s.isOpen()) return; // a double tap would open two editors
                    s.dismiss();
                    // the answer lands in Someday: keep that section open so it does not seem to vanish
                    showSomeday = true;
                    Editor.newGoal(a, Item.H_SOMEDAY, area);
                }
            }));
        }
    }
}
