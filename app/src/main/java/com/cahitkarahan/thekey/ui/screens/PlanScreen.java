package com.cahitkarahan.thekey.ui.screens;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Repeat;
import com.cahitkarahan.thekey.core.Score;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.AiUi;
import com.cahitkarahan.thekey.ui.Coach;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Plan: every open task and habit, seen through one of several lenses (smart order, days,
 * Eisenhower matrix, goals, life areas, quick wins, almost done, someday). One list, many views,
 * so people can think about the same work in the way that fits the moment.
 * Only the chosen view is built, and long sections are capped with "show more".
 */
public final class PlanScreen extends Screen {
    static final String V_SMART = "smart", V_DAY = "day", V_MATRIX = "matrix", V_GOAL = "goal", V_AREA = "area",
            V_QUICK = "quick", V_ALMOST = "almost", V_SOMEDAY = "someday";
    private static final String[] VIEWS = {V_SMART, V_DAY, V_MATRIX, V_GOAL, V_AREA, V_QUICK, V_ALMOST, V_SOMEDAY};
    private static final int[] VIEW_NAMES = {R.string.pl_view_smart, R.string.pl_view_day, R.string.pl_view_matrix,
            R.string.pl_view_goal, R.string.pl_view_area, R.string.pl_view_quick, R.string.pl_view_almost,
            R.string.pl_view_someday};
    /** Tasks untouched this long with no date count as "someday". */
    private static final int SOMEDAY_DAYS = 14;
    private static final int CAP = 8, CAP_LONG = 25, AI_MAX = 100;

    private boolean searchOn;
    private String query = "";
    private final HashSet<String> expanded = new HashSet<String>();
    private int openQuadrant = -1;
    private LinearLayout content;
    private ScrollView scroller;
    private boolean toTop, searchFocus;

    @Override public String title() { return U.s(R.string.tab_plan); }

    @Override public String subtitle() {
        int n = 0;
        for (Item i : st.items) if (i.status == Item.OPEN && (i.kind == Item.TASK || i.kind == Item.HABIT)) n++;
        return n == 0 ? null : U.plural(R.plurals.pl_open, n);
    }

    @Override public boolean isTab() { return true; }

    @Override public boolean fab() { return true; }

    @Override public void onFab() { a.edit(null, null); }

    @Override public void headerActions(List<Object[]> out) {
        out.add(new Object[]{Icons.SEARCH, U.s(R.string.pl_search), new Runnable() {
            @Override public void run() {
                searchOn = !searchOn;
                searchFocus = searchOn;
                if (!searchOn) query = "";
                refresh();
            }
        }});
        out.add(new Object[]{Icons.SORT, U.s(R.string.pl_sort), new Runnable() {
            @Override public void run() { sortSheet(); }
        }});
    }

    @Override public boolean onBack() {
        if (searchOn) { searchOn = false; query = ""; refresh(); return true; }
        return false;
    }

    /** Read from Prefs on every build: the debug hook may set it after this page was created. */
    private static String view() {
        String v = Prefs.s(Prefs.PLAN_VIEW, V_SMART);
        for (String k : VIEWS) if (k.equals(v)) return v;
        return V_SMART;
    }

    private static String aiSort() { return Prefs.s(Prefs.PLAN_AI_SORT, ""); }

    private static String sortBy() { return Prefs.s(Prefs.PLAN_SORT, Score.SMART); }

    @Override public View build() {
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 96);
        if (searchOn) searchBar(col);
        viewChips(col);
        sortChip(col);
        // The energy filter is an Expert tool; it stays visible while one is set so it can be cleared.
        if (V_SMART.equals(view()) && query.length() == 0 && !sortedByUser() && (Prefs.detail() >= 2 || Score.userEnergy != 0)) energyRow(col);
        content = U.v();
        col.addView(content, U.lp(U.MP, U.WC));
        fill();
        return keepScroll(col);
    }

    /**
     * Keeps the scroll position across data changes and coming back from a pushed page, but starts at
     * the top when the view or the sort changes (see top()). Returned bare, so tapping the Plan tab
     * again scrolls to the top like on the other tabs.
     */
    private View keepScroll(View col) {
        int y = scroller != null && !toTop ? scroller.getScrollY() : 0;
        toTop = false;
        final ScrollView s = U.scroll(col);
        scroller = s;
        if (y > 0) {
            final int yy = y;
            s.post(new Runnable() { @Override public void run() { s.scrollTo(0, yy); } });
        }
        return s;
    }

    /** A new view or order starts at the top: a fresh show, which (unlike a refresh) keeps no scroll. */
    private void top() {
        toTop = true;
        if (a.current() == this) a.showTab(2); else refresh();
    }

    // ---- header controls --------------------------------------------------------

    private void searchBar(LinearLayout col) {
        LinearLayout bar = U.h();
        U.bg(bar, U.round(T.surface2, 16, T.line));
        U.pad(bar, 12, 0, 2, 0);
        bar.addView(U.icon(Icons.SEARCH, T.muted, 18));
        final EditText e = new EditText(U.ctx);
        e.setHint(U.s(R.string.pl_search_hint));
        e.setHintTextColor(T.faint);
        e.setTextColor(T.text);
        e.setTextSize(T.BODY);
        e.setSingleLine(true);
        e.setBackgroundColor(0);
        e.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        e.setPadding(U.dp(10), U.dp(12), 0, U.dp(12));
        e.setText(query);
        e.setSelection(query.length());
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                String q = s.toString().trim();
                if (q.equals(query)) return;
                query = q;
                fill(); // only the results change, so the field keeps focus and the keyboard
            }
        });
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) { U.hideKeyboard(v); return true; }
        });
        bar.addView(e, U.weight(1));
        bar.addView(U.iconBtn(Icons.CLOSE, T.muted, U.s(R.string.pl_search_clear), new Runnable() {
            @Override public void run() { searchOn = false; query = ""; U.hideKeyboard(e); refresh(); }
        }));
        col.addView(bar, U.lp(U.MP, U.WC, 0, 6, 0, 6));
        // only when search was just opened: a rebuild (a task ticked off below) must not pop the keyboard again
        if (searchFocus) { searchFocus = false; U.showKeyboard(e); }
    }

    private void viewChips(LinearLayout col) {
        final HorizontalScrollView hs = new HorizontalScrollView(U.ctx);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        hs.setContentDescription(U.s(R.string.pl_views));
        LinearLayout row = U.h();
        U.pad(row, 16, 6, 8, 6);
        String cur = view();
        View sel = null;
        for (int k = 0; k < VIEWS.length; k++) {
            final String v = VIEWS[k];
            boolean on = v.equals(cur);
            TextView c = U.chip(U.s(VIEW_NAMES[k]), on, new Runnable() {
                @Override public void run() {
                    if (v.equals(view())) return;
                    Prefs.put(Prefs.PLAN_VIEW, v);
                    expanded.clear();
                    openQuadrant = -1;
                    top();
                }
            });
            if (on) { sel = c; c.setSelected(true); }
            row.addView(c, U.lp(U.WC, U.WC, 0, 0, 8, 0));
        }
        hs.addView(row);
        // bleed to the screen edges so the chips scroll under the page padding
        col.addView(hs, U.lp(U.MP, U.WC, -16, 0, -16, 0));
        final View s = sel;
        if (s != null) hs.post(new Runnable() {
            @Override public void run() {
                if (s.getRight() > hs.getWidth() - U.dp(16)) hs.scrollTo(s.getLeft() - U.dp(16), 0);
            }
        });
    }

    /** Shows a non-default sort as a dismissible chip, so a changed order never surprises. */
    private void sortChip(LinearLayout col) {
        String ai = aiSort(), by = sortBy();
        boolean isAi = ai.length() > 0;
        if (!isAi && Score.SMART.equals(by)) return;
        int color = isAi ? T.violet : T.accent;
        LinearLayout c = U.h();
        U.bg(c, U.round(T.a(color, T.dark ? 34 : 30), 16, T.a(color, 90)));
        U.pad(c, 12, 0, 2, 0);
        if (isAi) c.addView(U.icon(Icons.SPARK, color, 16), U.lp(U.dp(16), U.dp(16), 0, 0, 8, 0));
        TextView t = U.tv(isAi ? U.s(R.string.pl_ai_sorted, ai) : U.s(R.string.pl_sorted_by, sortName(by)), T.SMALL, T.text);
        t.setTypeface(U.medium);
        U.ell(t, 1);
        c.addView(t, U.weight(1));
        c.addView(U.iconBtn(Icons.CLOSE, T.muted, U.s(R.string.pl_clear_sort), new Runnable() {
            @Override public void run() {
                Prefs.put(Prefs.PLAN_AI_SORT, "");
                Prefs.put(Prefs.PLAN_SORT, Score.SMART);
                top();
            }
        }));
        col.addView(c, U.lp(U.MP, U.WC, 0, 2, 0, 4));
    }

    /** Energy right now. It nudges the smart order toward tasks that fit (Score.userEnergy). */
    private void energyRow(LinearLayout col) {
        LinearLayout r = U.h();
        U.pad(r, 4, 2, 0, 2);
        r.addView(U.icon(Icons.BOLT, T.muted, 16));
        TextView l = U.tv(U.s(R.string.pl_energy_now), T.SMALL, T.muted);
        U.ell(l, 1);
        r.addView(l, U.lp(0, U.WC, 6, 0, 0, 0));
        ((LinearLayout.LayoutParams) l.getLayoutParams()).weight = 1;
        int[] names = {R.string.pl_en_low, R.string.pl_en_med, R.string.pl_en_high};
        for (int k = 0; k < 3; k++) {
            final int level = k + 1;
            boolean on = Score.userEnergy == level;
            r.addView(U.chip(U.s(names[k]), on, new Runnable() {
                @Override public void run() {
                    int v = Score.userEnergy == level ? 0 : level;
                    Score.userEnergy = v;
                    Prefs.put(Prefs.ENERGY, v);
                    refresh();
                }
            }), U.lp(U.WC, U.WC, 6, 0, 0, 0));
        }
        col.addView(r, U.lp(U.MP, U.WC, 0, 2, 0, 2));
    }

    // ---- data ---------------------------------------------------------------------

    /** Open tasks and habits that match the search. */
    private List<Item> pool() {
        List<Item> out = new ArrayList<Item>();
        String q = q();
        for (Item i : st.items) {
            if (i.status != Item.OPEN || (i.kind != Item.TASK && i.kind != Item.HABIT)) continue;
            if (q.length() == 0 || matches(i, q)) out.add(i);
        }
        return out;
    }

    private String q() { return fold(query); }

    /**
     * Lower case with I, İ and ı all folded to i. Lower-casing depends on the locale ("I" is "ı" in
     * Turkish, "i" elsewhere), so "ISTANBUL" missed "istanbul" on a Turkish phone and "IŞIK" missed
     * "ışık" on any other; typing without the Turkish letters now finds them too.
     */
    static String fold(String s) { return s.replace('İ', 'i').replace('I', 'i').replace('ı', 'i').toLowerCase(Locale.ROOT); }

    private static boolean matches(Item i, String q) {
        if (fold(i.title).contains(q) || fold(i.notes).contains(q)) return true;
        for (String t : i.tags) if (fold(t).contains(q)) return true;
        return false;
    }

    /** Applies the chosen sort; "natural" is the view's own order when the user kept smart order. */
    private void order(List<Item> l, String natural) {
        String ai = aiSort(), by = sortBy();
        if (ai.length() > 0) Score.sort(l, ai, true, st.lookup);
        else if (Score.SMART.equals(by)) Score.sort(l, natural, false, st.lookup);
        else Score.sort(l, by, false, st.lookup);
    }

    private static boolean sortedByUser() { return aiSort().length() > 0 || !Score.SMART.equals(sortBy()); }

    // ---- content ------------------------------------------------------------------

    private void fill() {
        if (content == null) return;
        content.removeAllViews();
        List<Item> pool = pool();
        String v = view();
        if (pool.isEmpty() && query.length() == 0 && !V_SOMEDAY.equals(v) && !V_ALMOST.equals(v)) {
            content.addView(Rows.empty(Icons.PLAN, U.s(R.string.pl_empty), U.s(R.string.pl_add_task), new Runnable() {
                @Override public void run() { a.edit(null, null); }
            }));
            return;
        }
        if (V_DAY.equals(v)) byDay(pool);
        else if (V_MATRIX.equals(v)) matrix(pool);
        else if (V_GOAL.equals(v)) byGoal(pool);
        else if (V_AREA.equals(v)) byArea(pool);
        else if (V_QUICK.equals(v)) quick(pool);
        else if (V_ALMOST.equals(v)) almost();
        else if (V_SOMEDAY.equals(v)) someday(pool);
        else smart(pool);
        if (content.getChildCount() == 0) {
            String msg = query.length() > 0 ? U.s(R.string.pl_no_match, query) : U.s(R.string.pl_view_empty);
            content.addView(Rows.empty(query.length() > 0 ? Icons.SEARCH : Icons.LEAF, msg, null, null));
        }
    }

    private void smart(List<Item> pool) {
        if (pool.isEmpty()) return;
        order(pool, Score.SMART);
        if (sortedByUser()) {
            section("all", null, null, pool, CAP_LONG, Rows.SHOW_GOAL, false);
            return;
        }
        int top = Math.min(5, pool.size());
        section("top", U.s(R.string.pl_smart_top), null, pool.subList(0, top), top, Rows.SHOW_GOAL, true);
        if (pool.size() > top)
            section("rest", U.s(R.string.pl_smart_rest), null, pool.subList(top, pool.size()), CAP_LONG, Rows.SHOW_GOAL, false);
    }

    private void byDay(List<Item> pool) {
        long today = Dates.today(), tomorrow = Dates.addDays(today, 1);
        long nextWeek = Dates.addDays(Dates.weekStart(today), 7);
        List<Item> over = new ArrayList<Item>(), tod = new ArrayList<Item>(), tom = new ArrayList<Item>(),
                week = new ArrayList<Item>(), later = new ArrayList<Item>(), none = new ArrayList<Item>();
        for (Item i : pool) {
            long d = day(i);
            if (d == 0) {
                if (i.horizon == Item.H_WEEK) week.add(i);
                else if (i.horizon >= Item.H_MONTH && i.horizon != Item.H_SOMEDAY) later.add(i);
                else none.add(i);
            } else if (d < today) over.add(i);
            else if (d == today) tod.add(i);
            else if (d == tomorrow) tom.add(i);
            else if (d < nextWeek) week.add(i);
            else later.add(i);
        }
        order(over, Score.SMART);
        order(tod, Score.SMART);
        order(tom, Score.SMART);
        order(week, Score.DUE);
        order(later, Score.DUE);
        order(none, Score.SMART);
        if (!over.isEmpty()) {
            content.addView(Rows.section(U.s(R.string.pl_d_overdue) + "  ·  " + over.size(), U.s(R.string.fresh_start), new Runnable() {
                @Override public void run() { Coach.freshStart(a); }
            }));
            list("over", over, CAP, Rows.SHOW_GOAL, false);
        }
        section("today", U.s(R.string.today), null, tod, 12, Rows.SHOW_GOAL, false);
        section("tomorrow", U.s(R.string.tomorrow), null, tom, CAP, Rows.SHOW_GOAL, false);
        section("week", U.s(R.string.pl_d_week), null, week, CAP, Rows.SHOW_GOAL, false);
        section("later", U.s(R.string.pl_d_later), null, later, CAP, Rows.SHOW_GOAL, false);
        section("none", U.s(R.string.pl_d_nodate), null, none, CAP, Rows.SHOW_GOAL, false);
    }

    /**
     * The day an item belongs to (start of day), or 0 when it has none.
     * Habits belong to their next scheduled day; Key and "today" tasks to today.
     */
    private long day(Item i) {
        long today = Dates.today();
        if (i.kind == Item.HABIT) {
            if (!Repeat.is(i.repeat)) return i.key ? today : 0;
            if (Repeat.on(i.repeat, today, i.created) && !st.doneToday(i)) return today;
            return Repeat.next(i.repeat, today, i.created);
        }
        if (i.due > 0) return Dates.startOfDay(i.due);
        if (i.key || i.horizon == Item.H_TODAY) return today; // a dated Key already returned its own day above
        return 0;
    }

    // ---- matrix -------------------------------------------------------------------

    private boolean important(Item i) {
        if (i.importance >= 4 || i.key) return true;
        Item g = st.goalOf(i);
        return g != null && (g.importance >= 4 || g.key);
    }

    /** Due within two days, overdue, or planned for today. */
    private boolean urgent(Item i) {
        long d = day(i);
        return d > 0 && Dates.daysFromToday(d) <= 2;
    }

    private void matrix(List<Item> pool) {
        List<List<Item>> q = new ArrayList<List<Item>>();
        for (int k = 0; k < 4; k++) q.add(new ArrayList<Item>());
        for (Item i : pool) {
            boolean imp = important(i), urg = urgent(i);
            q.get(imp && urg ? 0 : imp ? 1 : urg ? 2 : 3).add(i);
        }
        for (List<Item> l : q) order(l, Score.SMART);
        int[] names = {R.string.pl_q_do, R.string.pl_q_plan, R.string.pl_q_quick, R.string.pl_q_later};
        int[] hints = {R.string.pl_q_do_hint, R.string.pl_q_plan_hint, R.string.pl_q_quick_hint, R.string.pl_q_later_hint};
        int[] colors = {T.coral, T.accent, T.sky, T.muted};
        LinearLayout grid = U.v();
        for (int r = 0; r < 2; r++) {
            LinearLayout row = U.h();
            row.setBaselineAligned(false);
            row.setGravity(Gravity.TOP);
            for (int c = 0; c < 2; c++) {
                int k = r * 2 + c;
                // MATCH_PARENT height makes both cells of a row as tall as the taller one
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, U.MP, 1f);
                lp.setMargins(c == 0 ? 0 : U.dp(5), 0, c == 0 ? U.dp(5) : 0, 0);
                row.addView(quadrant(k, U.s(names[k]), U.s(hints[k]), colors[k], q.get(k)), lp);
            }
            grid.addView(row, U.lp(U.MP, U.WC, 0, r == 0 ? 8 : 10, 0, 0));
        }
        content.addView(grid);
        if (openQuadrant >= 0) {
            int k = openQuadrant;
            content.addView(Rows.section(U.s(names[k]) + "  ·  " + q.get(k).size(), U.s(R.string.hide), new Runnable() {
                @Override public void run() { openQuadrant = -1; refresh(); }
            }));
            if (q.get(k).isEmpty()) content.addView(hint(U.s(R.string.pl_q_clear)));
            else list("q" + k, q.get(k), CAP_LONG, Rows.SHOW_GOAL, false);
        } else {
            TextView tip = hint(U.s(R.string.pl_q_tip));
            tip.setGravity(Gravity.CENTER);
            content.addView(tip, U.lp(U.MP, U.WC, 0, 12, 0, 0));
        }
    }

    private View quadrant(final int k, String name, String hint, int color, List<Item> items) {
        LinearLayout c = U.v();
        boolean open = openQuadrant == k;
        int fill = T.dark ? (open ? 50 : 26) : (open ? 56 : 30);
        U.bg(c, U.round(T.a(color, fill), 18, T.a(color, open ? 170 : 80)));
        U.pad(c, 12, 4, 6, 10);
        LinearLayout head = U.h();
        head.setMinimumHeight(U.dp(44));
        TextView t = U.tv(name, T.BODY, T.text);
        t.setTypeface(U.medium);
        U.ell(t, 2);
        head.addView(t, U.weight(1));
        head.addView(U.badge(String.valueOf(items.size()), color == T.muted ? T.text : color));
        U.tap(head, 12, new Runnable() {
            @Override public void run() { openQuadrant = openQuadrant == k ? -1 : k; refresh(); }
        });
        head.setContentDescription(name + ", " + items.size());
        c.addView(head);
        TextView h = U.tv(hint, T.TINY, T.muted);
        U.ell(h, 2);
        c.addView(h, U.lp(U.MP, U.WC, 0, 0, 0, 4));
        int n = 0;
        for (Item i : items) {
            if (n++ >= 3) break;
            c.addView(mini(i));
        }
        if (items.isEmpty()) {
            TextView e = U.tv(U.s(R.string.pl_q_clear), T.SMALL, T.faint);
            U.pad(e, 0, 8, 0, 4);
            c.addView(e);
        } else if (items.size() > 3) {
            TextView m = U.tv(U.s(R.string.pl_q_more, items.size() - 3), T.SMALL, T.accent);
            m.setTypeface(U.medium);
            m.setMinHeight(U.dp(40));
            m.setGravity(Gravity.CENTER_VERTICAL);
            U.pad(m, 4, 0, 8, 0);
            U.tap(m, 10, new Runnable() { @Override public void run() { openQuadrant = k; refresh(); } });
            c.addView(m);
        }
        return c;
    }

    /** Compact row for a matrix cell: a small check and the title. */
    private View mini(final Item it) {
        LinearLayout r = U.h();
        r.setMinimumHeight(U.dp(44));
        final View dot = new View(U.ctx);
        android.graphics.drawable.GradientDrawable g = U.oval(0);
        g.setStroke(U.dp(1.6f), it.key ? T.accent : it.kind == Item.HABIT ? T.teal : T.muted);
        U.bg(dot, g);
        FrameLayout hit = new FrameLayout(U.ctx);
        hit.addView(dot, U.flp(U.dp(16), U.dp(16), Gravity.CENTER));
        hit.setContentDescription(U.s(R.string.mark_done) + ": " + it.title);
        U.tap(hit, 18, new Runnable() { @Override public void run() { a.toggleDone(it, dot); } });
        r.addView(hit, U.lp(U.dp(40), U.dp(44)));
        TextView t = U.tv(it.title, T.SMALL, T.text);
        U.ell(t, 2);
        r.addView(t, U.weight(1));
        U.tap(r, 10, new Runnable() { @Override public void run() { a.edit(it, null); } });
        r.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { U.haptic(v); Rows.menu(a, it); return true; }
        });
        r.setContentDescription(it.title);
        return r;
    }

    // ---- goals and areas ------------------------------------------------------------

    private void byGoal(List<Item> pool) {
        LinkedHashMap<Long, List<Item>> byGoal = new LinkedHashMap<Long, List<Item>>();
        List<Item> loose = new ArrayList<Item>();
        for (Item i : pool) {
            Item g = st.goalOf(i);
            if (g == null || g.status != Item.OPEN) { loose.add(i); continue; }
            List<Item> l = byGoal.get(g.id);
            if (l == null) { l = new ArrayList<Item>(); byGoal.put(g.id, l); }
            l.add(i);
        }
        List<Item> goals = st.of(Item.GOAL, true);
        sortGoals(goals);
        List<Item> stepless = new ArrayList<Item>();
        for (Item g : goals) {
            List<Item> l = byGoal.get(g.id);
            if (l == null) {
                if (query.length() == 0) stepless.add(g);
                continue;
            }
            order(l, Score.SMART);
            content.addView(goalHead(g));
            list("g" + g.id, l, 5, 0, false);
        }
        if (!loose.isEmpty()) {
            order(loose, Score.SMART);
            section("loose", U.s(R.string.pl_g_unlinked), U.s(R.string.pl_g_unlinked_hint), loose, CAP, 0, false);
        }
        if (!stepless.isEmpty()) {
            content.addView(Rows.section(U.s(R.string.pl_g_no_step) + "  ·  " + stepless.size(), null, null));
            content.addView(hint(U.s(R.string.pl_g_no_step_hint)));
            LinearLayout card = card();
            int n = 0;
            for (final Item g : stepless) {
                if (n++ >= CAP && !expanded.contains("stepless")) break;
                LinearLayout r = U.h();
                r.addView(Rows.item(a, g, Rows.COMPACT), U.weight(1));
                r.addView(U.chip(U.s(R.string.add_step), false, new Runnable() {
                    @Override public void run() { a.edit(null, g); }
                }), U.lp(U.WC, U.WC, 4, 0, 8, 0));
                card.addView(r);
            }
            content.addView(card);
            more("stepless", stepless.size(), CAP);
        }
    }

    /** Key goals first, then the most important, then the closest to done. */
    private void sortGoals(List<Item> goals) {
        final HashMap<Long, Double> prog = new HashMap<Long, Double>();
        for (Item g : goals) prog.put(g.id, st.progress(g));
        Collections.sort(goals, new Comparator<Item>() {
            public int compare(Item x, Item y) {
                if (x.key != y.key) return x.key ? -1 : 1;
                int ix = x.importance == 0 ? 3 : x.importance, iy = y.importance == 0 ? 3 : y.importance;
                if (ix != iy) return Score.ci(iy, ix);
                return Double.compare(prog.get(y.id), prog.get(x.id));
            }
        });
    }

    private View goalHead(final Item g) {
        LinearLayout h = U.h();
        U.pad(h, 4, 16, 4, 6);
        h.setMinimumHeight(U.dp(44));
        int color = Areas.index(g.area) >= 0 ? Areas.color(g.area) : T.accent;
        double p = st.progress(g);
        Ring r = new Ring(U.ctx, color).stroke(3);
        r.set((float) p);
        h.addView(r, U.lp(U.dp(22), U.dp(22), 0, 0, 10, 0));
        TextView t = U.tv(g.title, T.BODY, T.text);
        t.setTypeface(U.medium);
        U.ell(t, 2);
        h.addView(t, U.weight(1));
        if (g.key) h.addView(U.icon(Icons.KEY, T.accent, 16), U.lp(U.dp(16), U.dp(16), 6, 0, 0, 0));
        h.addView(U.tv(Fmt.pct(p), T.SMALL, T.muted), U.lp(U.WC, U.WC, 8, 0, 0, 0));
        h.addView(U.icon(Icons.NEXT, T.faint, 16), U.lp(U.dp(16), U.dp(16), 4, 0, 0, 0));
        U.tap(h, 12, new Runnable() { @Override public void run() { a.openGoal(g); } });
        h.setContentDescription(g.title + ", " + Fmt.pct(p));
        return h;
    }

    /** An item's life area: its own, or the area of the goal it serves. */
    private String areaOf(Item i) {
        if (i.area.length() > 0) return i.area;
        Item g = st.goalOf(i);
        return g == null ? "" : g.area;
    }

    private void byArea(List<Item> pool) {
        Map<String, List<Item>> m = new HashMap<String, List<Item>>();
        for (Item i : pool) {
            String k = areaOf(i);
            if (Areas.index(k) < 0) k = "";
            List<Item> l = m.get(k);
            if (l == null) { l = new ArrayList<Item>(); m.put(k, l); }
            l.add(i);
        }
        for (String k : Areas.KEYS) {
            List<Item> l = m.get(k);
            if (l == null) continue;
            order(l, Score.SMART);
            section("a" + k, Fmt.area(k), null, l, 6, Rows.SHOW_GOAL, false);
        }
        List<Item> none = m.get("");
        if (none != null) {
            order(none, Score.SMART);
            section("a-", U.s(R.string.pl_a_none), null, none, 6, Rows.SHOW_GOAL, false);
        }
    }

    // ---- quick, almost, someday -------------------------------------------------------

    private void quick(List<Item> pool) {
        List<Item> l = new ArrayList<Item>();
        for (Item i : pool) if ((i.minutes > 0 && i.minutes <= 15) || i.effort == 1) l.add(i);
        if (l.isEmpty()) return;
        order(l, Score.QUICK);
        section("quick", U.s(R.string.pl_view_quick), U.s(R.string.pl_quick_hint), l, CAP_LONG, Rows.SHOW_GOAL, false);
    }

    /** Goal gradient: what is closest to done pulls hardest. Goals and measurable tasks. */
    private void almost() {
        final HashMap<Long, Double> prog = new HashMap<Long, Double>();
        List<Item> l = new ArrayList<Item>();
        String q = q();
        for (Item i : st.items) {
            if (i.status != Item.OPEN || i.kind == Item.NOTE) continue;
            if (i.kind != Item.GOAL && i.target <= 0) continue;
            double p = i.kind == Item.GOAL ? st.progress(i) : i.progress();
            if (p <= 0 || p >= 1) continue;
            if (q.length() > 0 && !matches(i, q)) continue;
            prog.put(i.id, p);
            l.add(i);
        }
        if (l.isEmpty()) return;
        if (sortedByUser()) order(l, Score.PROGRESS);
        else Collections.sort(l, new Comparator<Item>() {
            public int compare(Item x, Item y) { return Double.compare(prog.get(y.id), prog.get(x.id)); }
        });
        content.addView(Rows.section(U.s(R.string.pl_view_almost) + "  ·  " + l.size(), null, null));
        content.addView(hint(U.s(R.string.pl_almost_hint)));
        LinearLayout card = card();
        int n = 0;
        for (Item i : l) {
            if (n++ >= CAP_LONG && !expanded.contains("almost")) break;
            LinearLayout r = U.h();
            r.addView(row(i, Rows.SHOW_GOAL, false), U.weight(1));
            TextView pct = U.tv(Fmt.pct(prog.get(i.id)), T.SMALL, T.accent);
            pct.setTypeface(U.medium);
            r.addView(pct, U.lp(U.WC, U.WC, 4, 0, 12, 0));
            card.addView(r);
        }
        content.addView(card);
        more("almost", l.size(), CAP_LONG);
    }

    private void someday(List<Item> pool) {
        long now = Dates.now();
        List<Item> l = new ArrayList<Item>();
        for (Item i : pool) {
            if (i.horizon == Item.H_SOMEDAY) l.add(i);
            else if (i.kind == Item.TASK && i.due == 0 && i.horizon == Item.H_NONE && !i.key
                    && now - Math.max(i.touched, i.created) > SOMEDAY_DAYS * Dates.DAY) l.add(i);
        }
        if (!l.isEmpty()) {
            order(l, Score.OLDEST);
            section("someday", U.s(R.string.pl_view_someday), U.s(R.string.pl_someday_hint), l, CAP_LONG, Rows.SHOW_GOAL, false);
        }
        List<Item> faded = new ArrayList<Item>();
        String q = q();
        for (Item i : st.items) if (i.status == Item.FADED && (q.length() == 0 || matches(i, q))) faded.add(i);
        if (faded.isEmpty()) return;
        Collections.sort(faded, new Comparator<Item>() {
            public int compare(Item x, Item y) { return Score.cl(y.completed, x.completed); }
        });
        content.addView(Rows.section(U.s(R.string.pl_faded) + "  ·  " + faded.size(), null, null));
        content.addView(hint(U.s(R.string.pl_faded_hint)));
        LinearLayout card = card();
        int n = 0;
        for (final Item i : faded) {
            if (n++ >= CAP && !expanded.contains("faded")) break;
            LinearLayout r = U.h();
            View row = Rows.item(a, i, Rows.COMPACT | Rows.NO_CHECK);
            row.setAlpha(0.7f);
            r.addView(row, U.weight(1));
            r.addView(U.chip(U.s(R.string.pl_restore), false, new Runnable() {
                @Override public void run() {
                    i.status = Item.OPEN;
                    i.completed = 0;
                    st.touch(i); // fresh again, so it does not fade right back
                    st.changed();
                    a.snack(U.s(R.string.pl_restored), U.s(R.string.undo), new Runnable() {
                        @Override public void run() { i.status = Item.FADED; i.completed = Dates.now(); st.changed(); }
                    });
                }
            }), U.lp(U.WC, U.WC, 4, 0, 8, 0));
            card.addView(r);
        }
        content.addView(card);
        more("faded", faded.size(), CAP);
    }

    // ---- building blocks ------------------------------------------------------------

    /** A titled section with an optional hint, a card of rows, and "show more". */
    private void section(String key, String title, String hint, List<Item> items, int cap, int flags, boolean reasons) {
        if (items.isEmpty()) return;
        if (title != null) content.addView(Rows.section(title + "  ·  " + items.size(), null, null));
        else content.addView(U.space(8));
        if (hint != null) content.addView(hint(hint));
        list(key, items, cap, flags, reasons);
    }

    private void list(String key, List<Item> items, int cap, int flags, boolean reasons) {
        LinearLayout card = card();
        boolean all = expanded.contains(key);
        int n = 0;
        for (Item i : items) {
            if (!all && n >= cap) break;
            card.addView(row(i, flags, reasons));
            n++;
        }
        content.addView(card);
        more(key, items.size(), cap);
    }

    private void more(final String key, int total, int cap) {
        if (total <= cap) return;
        final boolean all = expanded.contains(key);
        TextView m = U.tv(all ? U.s(R.string.pl_show_less) : U.s(R.string.pl_show_more, total - cap), T.SMALL, T.accent);
        m.setTypeface(U.medium);
        m.setMinHeight(U.dp(44));
        m.setGravity(Gravity.CENTER_VERTICAL);
        U.pad(m, 10, 0, 10, 0);
        U.tap(m, 10, new Runnable() {
            @Override public void run() { if (all) expanded.remove(key); else expanded.add(key); fill(); }
        });
        content.addView(m, U.lp(U.WC, U.WC));
    }

    /** The shared row, plus one quiet line saying why it is here (smart reasons or the AI's reason). */
    private View row(Item it, int flags, boolean reasons) {
        View r = Rows.item(a, it, flags);
        String ai = aiSort();
        boolean isAi = ai.length() > 0;
        String extra = isAi ? it.aiReason(ai) : reasons ? reasons(it) : null;
        if (extra == null || extra.length() == 0) return r;
        LinearLayout w = U.v();
        w.addView(r);
        TextView t = U.tv(isAi ? extra : U.s(R.string.pl_why, extra), T.SMALL, isAi ? T.violet : T.accent);
        U.ell(t, 2);
        U.pad(t, 48, 0, 12, 10);
        w.addView(t);
        return w;
    }

    private String reasons(Item it) {
        Score.Result r = Score.smart(it, st.goalOf(it));
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (String code : r.reasons) {
            int res = reasonRes(code);
            if (res == 0) continue;
            if (n++ >= 3) break;
            if (b.length() > 0) b.append(" · ");
            b.append(U.s(res));
        }
        return b.toString();
    }

    private static int reasonRes(String c) {
        if (Score.R_KEY.equals(c)) return R.string.pl_r_key;
        if (Score.R_OVERDUE.equals(c)) return R.string.pl_r_overdue;
        if (Score.R_TODAY.equals(c)) return R.string.pl_r_today;
        if (Score.R_SOON.equals(c)) return R.string.pl_r_soon;
        if (Score.R_IMPORTANT.equals(c)) return R.string.pl_r_important;
        if (Score.R_GOAL.equals(c)) return R.string.pl_r_goal;
        if (Score.R_QUICK.equals(c)) return R.string.pl_r_quick;
        if (Score.R_ALMOST.equals(c)) return R.string.pl_r_almost;
        if (Score.R_STUCK.equals(c)) return R.string.pl_r_stuck;
        if (Score.R_ENERGY.equals(c)) return R.string.pl_r_energy;
        if (Score.R_PLANNED.equals(c)) return R.string.pl_r_planned;
        return 0;
    }

    private LinearLayout card() {
        LinearLayout c = U.v();
        U.bg(c, U.round(T.surface, 18, T.line));
        U.pad(c, 2, 2, 2, 2);
        return c;
    }

    private TextView hint(String s) {
        TextView t = U.tv(s, T.SMALL, T.muted);
        U.pad(t, 4, 0, 4, 8);
        return t;
    }

    // ---- sorting ----------------------------------------------------------------------

    private static String sortName(String by) {
        String[] names = U.arr(R.array.pl_sort_names);
        for (int k = 0; k < Score.BUILT_IN.length && k < names.length; k++) if (Score.BUILT_IN[k].equals(by)) return names[k];
        return by;
    }

    private void sortSheet() {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.pl_sort_title), T.H2), U.lp(U.MP, U.WC, 4, 4, 4, 8));
        String[] names = U.arr(R.array.pl_sort_names);
        String cur = aiSort().length() > 0 ? "" : sortBy();
        for (int k = 0; k < Score.BUILT_IN.length && k < names.length; k++) {
            final String by = Score.BUILT_IN[k];
            boolean on = by.equals(cur);
            LinearLayout r = U.h();
            r.setMinimumHeight(U.dp(48));
            U.pad(r, 8, 0, 8, 0);
            TextView t = U.tv(names[k], T.BODY, on ? T.accent : T.text);
            if (on) t.setTypeface(U.medium);
            r.addView(t, U.weight(1));
            if (on) r.addView(U.icon(Icons.CHECK, T.accent, 20));
            U.tap(r, 12, new Runnable() {
                @Override public void run() {
                    if (!s.isOpen()) return;
                    Prefs.put(Prefs.PLAN_SORT, by);
                    Prefs.put(Prefs.PLAN_AI_SORT, "");
                    s.dismiss();
                    top();
                }
            });
            r.setContentDescription(names[k]);
            s.add(r);
        }
        if (!AiUi.ready()) return;
        s.add(U.divider(), U.lp(U.MP, U.WC, 0, 12, 0, 12));
        LinearLayout head = U.h();
        head.addView(U.icon(Icons.SPARK, T.violet, 18));
        TextView l = U.tv(U.s(R.string.pl_ai_sort), T.BODY, T.text);
        l.setTypeface(U.medium);
        head.addView(l, U.lp(0, U.WC, 8, 0, 0, 0));
        ((LinearLayout.LayoutParams) l.getLayoutParams()).weight = 1;
        s.add(head, U.lp(U.MP, U.WC, 4, 0, 4, 8));
        LinearLayout in = U.h();
        final EditText e = U.field(U.s(R.string.pl_ai_hint), false);
        e.setImeOptions(EditorInfo.IME_ACTION_GO);
        e.setText(aiSort());
        in.addView(e, U.weight(1));
        final Runnable go = new Runnable() {
            @Override public void run() {
                String c = e.getText().toString().trim();
                if (c.length() == 0 || !s.isOpen()) return; // a double tap would send two AI requests
                s.dismiss();
                aiSortBy(c);
            }
        };
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) { go.run(); return true; }
        });
        in.addView(U.button(U.s(R.string.pl_ai_go), 0, go), U.lp(U.WC, U.WC, 8, 0, 0, 0));
        s.add(in);
        HorizontalScrollView hs = new HorizontalScrollView(U.ctx);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = U.h();
        U.pad(chips, 0, 10, 0, 4);
        for (final String sug : U.arr(R.array.pl_ai_suggest)) {
            chips.addView(U.chip(sug, false, new Runnable() {
                @Override public void run() { if (!s.isOpen()) return; s.dismiss(); aiSortBy(sug); }
            }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
        }
        hs.addView(chips);
        s.add(hs);
    }

    /** Scores the open items by a free-text criterion, then shows them in that order. */
    private void aiSortBy(final String criterion) {
        List<Item> items = pool();
        Score.sort(items, Score.SMART, false, st.lookup);
        if (items.size() > AI_MAX) items = new ArrayList<Item>(items.subList(0, AI_MAX));
        final List<Item> scored = items;
        AiUi.sortBy(a, items, criterion, new Runnable() {
            @Override public void run() {
                // Only switch the page to this order when the AI gave scores (not after an error or no key).
                boolean any = false;
                for (Item i : scored) if (i.aiScore(criterion) >= 0) { any = true; break; }
                if (!any) return;
                Prefs.put(Prefs.PLAN_AI_SORT, criterion);
                st.changed(); // saves the AI scores
                top();
            }
        });
    }
}
