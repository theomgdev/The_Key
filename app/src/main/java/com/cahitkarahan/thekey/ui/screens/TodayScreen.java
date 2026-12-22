package com.cahitkarahan.thekey.ui.screens;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.QuickParse;
import com.cahitkarahan.thekey.core.Rewards;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Txt;
import com.cahitkarahan.thekey.ui.Coach;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Ring;
import com.cahitkarahan.thekey.ui.Rows;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import java.util.ArrayList;
import java.util.List;

/**
 * Today: one Key task, a short focus list, today's habits, and what carried over.
 * The list is capped (5 by default) so the day never looks impossible.
 */
public final class TodayScreen extends Screen {
    private boolean showAll, showDone, showOverdue;
    /** Rows past this many in "carried over" wait behind "show more", so a long backlog never slows every tap. */
    private static final int OVERDUE_CAP = 8;
    private String draft = "";
    private boolean refocus;

    @Override public String title() { return U.s(R.string.tab_today); }

    @Override public String subtitle() { return Fmt.longDate(Dates.now()); }

    @Override public boolean isTab() { return true; }

    @Override public boolean fab() { return true; }

    @Override public View build() {
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 96);

        greeting(col);
        quickAdd(col);
        keyCard(col);

        long today = Dates.today();
        List<Item> all = st.today();
        Item theKey = st.keyTask();
        List<Item> overdue = new ArrayList<Item>(), focus = new ArrayList<Item>(), habits = new ArrayList<Item>();
        for (Item i : all) {
            if (i == theKey) continue;
            if (i.kind == Item.HABIT) habits.add(i);
            else if (i.due > 0 && Dates.startOfDay(i.due) < today && i.horizon != Item.H_TODAY) overdue.add(i);
            else focus.add(i);
        }
        List<Item> doneToday = st.doneOn(today);
        int doneTasks = 0;
        for (Item i : doneToday) if (i.kind == Item.TASK) doneTasks++;

        // focus list
        int limit = Prefs.todayLimit();
        // carried-over tasks count too: finishing one moves it into "done", so leaving them out
        // made the day read "1 of 1" while older tasks were still waiting below
        int total = focus.size() + overdue.size() + doneTasks + (theKey != null ? 1 : 0);
        LinearLayout head = U.h();
        U.pad(head, 4, 18, 0, 4);
        head.addView(U.label(U.s(R.string.focus)), U.weight(1));
        if (total > 0) {
            Ring r = new Ring(U.ctx, T.teal).stroke(2.5f);
            r.set(total == 0 ? 0 : (float) doneTasks / total);
            head.addView(r, U.lp(U.dp(16), U.dp(16), 0, 0, 6, 0));
            head.addView(U.tv(U.s(R.string.n_of_m_done, doneTasks, total), T.SMALL, T.muted));
        }
        col.addView(head);
        if (focus.isEmpty()) {
            col.addView(Rows.empty(Icons.LEAF, U.s(doneTasks > 0 ? R.string.today_clear_done : R.string.today_clear),
                    U.s(R.string.plan_pick), new Runnable() { @Override public void run() { a.showTab(2); } }));
        } else {
            LinearLayout card = list();
            int shown = 0;
            for (Item i : focus) {
                if (!showAll && shown >= limit) break;
                card.addView(Rows.item(a, i, Rows.SHOW_GOAL));
                shown++;
            }
            col.addView(card);
            if (focus.size() > limit) {
                final int extra = focus.size() - limit;
                TextView m = U.tv(showAll ? U.s(R.string.show_less) : U.s(R.string.n_more, extra), T.SMALL, T.accent);
                m.setTypeface(U.medium);
                U.pad(m, 8, 10, 8, 4);
                U.tap(m, 10, new Runnable() { @Override public void run() { showAll = !showAll; refresh(); } });
                col.addView(m);
                if (!showAll && extra >= 3 && Prefs.tips()) {
                    TextView tip = U.tv(U.s(R.string.too_much_tip), T.SMALL, T.muted);
                    U.pad(tip, 8, 2, 8, 0);
                    col.addView(tip);
                }
            }
        }

        if (!habits.isEmpty()) habitsRow(col, habits);

        if (!overdue.isEmpty()) {
            col.addView(Rows.section(U.s(R.string.carried_over, overdue.size()), U.s(R.string.fresh_start), new Runnable() {
                @Override public void run() { Coach.freshStart(a); }
            }));
            LinearLayout card = list();
            int n = 0;
            for (Item i : overdue) {
                if (!showOverdue && n++ >= OVERDUE_CAP) break;
                card.addView(Rows.item(a, i, Rows.SHOW_GOAL | Rows.COMPACT));
            }
            col.addView(card);
            if (overdue.size() > OVERDUE_CAP) {
                TextView m = U.tv(showOverdue ? U.s(R.string.show_less) : U.s(R.string.n_more, overdue.size() - OVERDUE_CAP), T.SMALL, T.accent);
                m.setTypeface(U.medium);
                m.setMinHeight(U.dp(44));
                m.setGravity(Gravity.CENTER_VERTICAL);
                U.pad(m, 8, 0, 8, 0);
                U.tap(m, 10, new Runnable() { @Override public void run() { showOverdue = !showOverdue; refresh(); } });
                col.addView(m);
            }
        }

        eveningCard(col);
        whyLine(col);

        int doneCount = doneToday.size();
        if (doneCount > 0) {
            col.addView(Rows.section(U.s(R.string.done_today, doneCount), U.s(showDone ? R.string.hide : R.string.show), new Runnable() {
                @Override public void run() { showDone = !showDone; refresh(); }
            }));
            if (showDone) {
                LinearLayout card = list();
                for (Item i : doneToday) card.addView(Rows.item(a, i, Rows.COMPACT));
                col.addView(card);
            }
        }
        return U.scroll(col);
    }

    private LinearLayout list() {
        LinearLayout c = U.v();
        U.bg(c, U.round(T.surface, 18, T.line));
        U.pad(c, 2, 2, 2, 2);
        return c;
    }

    private void greeting(LinearLayout col) {
        int h = Dates.hour(Dates.now());
        if (Dates.isFreshStart(Dates.now()) && st.keyTask() == null) {
            LinearLayout c = U.card();
            U.bg(c, U.round(T.a(T.teal, 30), 18, T.a(T.teal, 90)));
            c.addView(U.title(U.s(R.string.fresh_start_title), T.H3));
            c.addView(U.tv(U.s(R.string.fresh_start_body), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 0));
            col.addView(c, U.lp(U.MP, U.WC, 0, 8, 0, 4));
        } else if (st.items.size() < 3) {
            TextView t = U.tv(U.s(h < 12 ? R.string.morning_line : h < 18 ? R.string.afternoon_line : R.string.evening_line), T.BODY, T.muted);
            U.pad(t, 4, 6, 4, 4);
            col.addView(t);
        }
    }

    private void quickAdd(LinearLayout col) {
        LinearLayout bar = U.h();
        U.bg(bar, U.round(T.surface2, 16, T.line));
        U.pad(bar, 14, 2, 4, 2);
        final EditText e = new EditText(U.ctx);
        e.setHint(U.s(R.string.quick_hint));
        e.setHintTextColor(T.faint);
        e.setTextColor(T.text);
        e.setTextSize(T.BODY);
        e.setSingleLine(true);
        e.setBackgroundColor(0);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        e.setText(draft);
        e.setSelection(draft.length()); // a rebuild (rotation, a tap elsewhere) keeps typing at the end
        e.setPadding(0, U.dp(12), 0, U.dp(12));
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { draft = s.toString(); }
        });
        final Runnable add = new Runnable() {
            @Override public void run() {
                String s = e.getText().toString().trim();
                if (s.length() == 0) { a.edit(null, null); return; }
                Item it = new Item();
                it.kind = Item.TASK;
                QuickParse.parse(s).applyTo(it);
                if (it.title.length() == 0) it.title = s;
                if (it.due == 0 && it.kind == Item.TASK) it.horizon = Item.H_TODAY;
                st.add(it);
                draft = "";
                refocus = true;
                st.changed();
                // "today" only when it is: a date in the text or a repeat lands it elsewhere
                String msg = it.kind == Item.HABIT ? U.s(R.string.pl_added_habit, it.title)
                        : it.due > 0 && Dates.startOfDay(it.due) > Dates.today() ? U.s(R.string.pl_added_for, Fmt.day(it.due), it.title)
                        : U.s(R.string.added_today, it.title);
                a.snack(msg, U.s(R.string.edit), editLater(it));
            }
        };
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) {
                if (id == EditorInfo.IME_ACTION_DONE || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_DOWN)) {
                    // Done on an empty field just closes the keyboard; the + button opens the full editor
                    if (e.getText().toString().trim().length() == 0) U.hideKeyboard(e); else add.run();
                    return true;
                }
                return false;
            }
        });
        bar.addView(e, U.weight(1));
        if (refocus) { refocus = false; U.showKeyboard(e); }
        bar.addView(U.iconBtn(Icons.PLUS, T.accent, U.s(R.string.add), add));
        col.addView(bar, U.lp(U.MP, U.WC, 0, 8, 0, 4));
    }

    private Runnable editLater(final Item it) { return new Runnable() { @Override public void run() { a.edit(it, null); } }; }

    private void keyCard(LinearLayout col) {
        final Item k = st.keyTask();
        LinearLayout c = U.v();
        U.pad(c, 16, 14, 12, 14);
        if (k != null) {
            U.bg(c, U.round(T.a(T.accent, T.dark ? 34 : 40), 20, T.a(T.accent, 140)));
            LinearLayout top = U.h();
            top.addView(U.icon(Icons.KEY, T.accent, 18));
            TextView l = U.label(U.s(R.string.key_today));
            l.setTextColor(T.accent);
            top.addView(l, U.lp(0, U.WC, 8, 0, 0, 0));
            ((LinearLayout.LayoutParams) l.getLayoutParams()).weight = 1;
            top.addView(U.iconBtn(Icons.TIMER, T.text, U.s(R.string.focus_on_this), new Runnable() {
                @Override public void run() { com.cahitkarahan.thekey.ui.Focus.start(a, k); }
            }));
            c.addView(top);
            View row = Rows.item(a, k, Rows.SHOW_GOAL);
            c.addView(row);
            Item g = st.goalOf(k);
            if (g != null && g.why.length() > 0) {
                TextView why = U.tv("“" + g.why + "”", T.SMALL, T.muted);
                why.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC));
                U.ell(why, 2);
                c.addView(why, U.lp(U.MP, U.WC, 48, 0, 8, 0));
            }
        } else {
            U.bg(c, U.round(T.surface, 20, T.a(T.accent, 120)));
            LinearLayout top = U.h();
            top.addView(U.icon(Icons.KEY, T.accent, 22));
            LinearLayout t = U.v();
            t.addView(U.title(U.s(R.string.key_pick_title), T.H3));
            t.addView(U.tv(U.s(R.string.key_pick_body), T.SMALL, T.muted));
            top.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            c.addView(top);
            U.tap(c, 20, new Runnable() { @Override public void run() { Coach.pickKey(a); } });
        }
        col.addView(c, U.lp(U.MP, U.WC, 0, 10, 0, 0));
    }

    private void habitsRow(LinearLayout col, List<Item> habits) {
        col.addView(Rows.section(U.s(R.string.habits), null, null));
        LinearLayout card = list();
        for (Item h : habits) card.addView(Rows.item(a, h, Rows.COMPACT));
        col.addView(card);
    }

    private void eveningCard(LinearLayout col) {
        int h = Dates.hour(Dates.now());
        if (h < Prefs.evening() - 3) return;
        harvestCard(col);
        long tomorrow = Dates.addDays(Dates.today(), 1);
        int planned = 0;
        for (Item i : st.openTasks()) if (i.due > 0 && Dates.startOfDay(i.due) == tomorrow) planned++;
        LinearLayout c = U.card();
        LinearLayout r = U.h();
        r.addView(U.icon(Icons.MOON, T.sky, 22));
        LinearLayout t = U.v();
        t.addView(U.title(U.s(R.string.plan_tomorrow_title), T.H3));
        t.addView(U.tv(planned > 0 ? U.plural(R.plurals.planned_tomorrow, planned) : U.s(R.string.plan_tomorrow_body), T.SMALL, T.muted));
        r.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        r.addView(U.icon(Icons.NEXT, T.muted, 18));
        c.addView(r);
        U.tap(c, 18, new Runnable() { @Override public void run() { Coach.planTomorrow(a); } });
        col.addView(c, U.lp(U.MP, U.WC, 0, 18, 0, 0));
    }

    /** Evening: what the day's work earned, one tap from the harvest. Only when there is something to reap. */
    private void harvestCard(LinearLayout col) {
        if (!Prefs.rewards()) return;
        int[] day = Rewards.day(st, Dates.today());
        if (day[1] == 0) return;
        LinearLayout c = U.v();
        U.bg(c, U.round(T.a(T.accent, T.dark ? 26 : 30), 20, T.a(T.accent, 110)));
        U.pad(c, 16, 14, 14, 14);
        LinearLayout r = U.h();
        r.setGravity(android.view.Gravity.CENTER_VERTICAL);
        r.addView(U.icon(Icons.LEAF, T.accent, 22));
        LinearLayout t = U.v();
        t.addView(U.title(Txt.s("rw_harvest"), T.H3));
        t.addView(U.tv(U.plural(R.plurals.rw_wins_today, day[1]), T.SMALL, T.muted));
        r.addView(t, U.lp(0, U.WC, 12, 0, 8, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        TextView p = U.title("+" + com.cahitkarahan.thekey.ui.Fmt.num(day[0]), T.H2);
        p.setTextColor(T.accent);
        r.addView(p);
        c.addView(r);
        c.setContentDescription(Txt.s("rw_harvest") + ", " + U.plural(R.plurals.rw_points_n, day[0]));
        U.tap(c, 20, new Runnable() { @Override public void run() { com.cahitkarahan.thekey.ui.Harvest.open(a); } });
        col.addView(c, U.lp(U.MP, U.WC, 0, 18, 0, 0));
    }

    /** One quiet reminder of why, taken from a goal that has one. Changes daily. */
    private void whyLine(LinearLayout col) {
        List<Item> withWhy = new ArrayList<Item>();
        for (Item g : st.of(Item.GOAL, true)) if (g.why.trim().length() > 0) withWhy.add(g);
        if (withWhy.isEmpty()) return;
        final Item g = withWhy.get((int) ((Dates.today() / Dates.DAY) % withWhy.size()));
        LinearLayout c = U.v();
        U.pad(c, 8, 22, 8, 8);
        TextView q = U.tv("“" + g.why.trim() + "”", T.BODY, T.text);
        q.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC));
        q.setGravity(Gravity.CENTER);
        c.addView(q);
        TextView who = U.tv("↳ " + g.title, T.SMALL, T.muted);
        who.setGravity(Gravity.CENTER);
        c.addView(who, U.lp(U.MP, U.WC, 0, 6, 0, 0));
        U.tap(c, 14, new Runnable() { @Override public void run() { a.openGoal(g); } });
        col.addView(c);
    }

}
