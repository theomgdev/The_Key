package com.cahitkarahan.thekey.ui.screens;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Coach;
import com.cahitkarahan.thekey.ui.Editor;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Rows;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;

/**
 * Jim Rohn's weekly review as six short steps: celebrate, clear, check goals, choose focus,
 * reflect, done. One step per page so it never feels like homework.
 */
public final class WeeklyReview extends Screen {
    private static final int STEPS = 6, MAX_FOCUS = 3, LIST_CAP = 12;
    private static final String JOURNAL = "journal";
    private static final int[] TITLES = {R.string.rv_s1_title, R.string.rv_s2_title, R.string.rv_s3_title,
            R.string.rv_s4_title, R.string.rv_s5_title, R.string.rv_s6_title};
    private static final int[] QUESTIONS = {R.string.rv_q1, R.string.rv_q2, R.string.rv_q3};

    private int step;
    private boolean stepChanged, celebrated, journalSaved;
    private final String[] answers = {"", "", ""};
    private final HashSet<Long> kept = new HashSet<Long>();
    private ScrollView scroller;

    @Override public String title() { return U.s(R.string.rv_flow_title); }

    @Override public String subtitle() { return U.s(R.string.rv_step, step + 1, STEPS); }

    @Override public boolean onBack() {
        if (step > 0 && step < STEPS - 1) { go(step - 1); return true; }
        return false;
    }

    private void go(int s) {
        step = Math.max(0, Math.min(STEPS - 1, s));
        stepChanged = true;
        refresh();
    }

    @Override public View build() {
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 32);
        col.addView(dots(), U.lp(U.MP, U.WC, 0, 6, 0, 16));
        TextView h = U.title(U.s(TITLES[step]), T.H1);
        col.addView(h);
        switch (step) {
            case 0: celebrate(col); break;
            case 1: clear(col); break;
            case 2: goals(col); break;
            case 3: focus(col); break;
            case 4: reflect(col); break;
            default: finished(col, h); break;
        }
        nav(col);
        return keepScroll(col);
    }

    /** Keeps the scroll while things change inside a step, starts at the top on a new step. */
    private View keepScroll(View col) {
        int y = scroller != null && !stepChanged ? scroller.getScrollY() : 0;
        stepChanged = false;
        final ScrollView s = U.scroll(col);
        scroller = s;
        if (y > 0) {
            final int yy = y;
            s.post(new Runnable() { @Override public void run() { s.scrollTo(0, yy); } });
        }
        FrameLayout f = new FrameLayout(U.ctx);
        f.addView(s, new FrameLayout.LayoutParams(U.MP, U.MP));
        return f;
    }

    private View dots() {
        LinearLayout r = U.h();
        for (int k = 0; k < STEPS; k++) {
            View d = new View(U.ctx);
            U.bg(d, U.round(k <= step ? T.accent : T.line, 3, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, U.dp(5), 1f);
            lp.setMargins(k == 0 ? 0 : U.dp(3), 0, k == STEPS - 1 ? 0 : U.dp(3), 0);
            r.addView(d, lp);
        }
        r.setContentDescription(U.s(R.string.rv_step, step + 1, STEPS));
        return r;
    }

    private void nav(LinearLayout col) {
        col.addView(U.space(24));
        LinearLayout r = U.h();
        if (step > 0 && step < STEPS - 1) {
            r.addView(U.button(U.s(R.string.rv_prev), 2, new Runnable() { @Override public void run() { go(step - 1); } }));
        }
        r.addView(U.grow());
        if (step < STEPS - 1) {
            r.addView(U.button(U.s(step == STEPS - 2 ? R.string.rv_finish : R.string.rv_next), 0, new Runnable() {
                @Override public void run() {
                    if (step == STEPS - 2) saveJournal();
                    if (step + 1 == STEPS - 1) Prefs.put(Prefs.WEEK_REVIEWED, Dates.now());
                    go(step + 1);
                }
            }));
        } else {
            r.addView(U.button(U.s(R.string.done), 0, new Runnable() { @Override public void run() { a.pop(); } }));
        }
        col.addView(r, U.lp(U.MP, U.WC));
    }

    private TextView body(String s) {
        TextView t = U.tv(s, T.BODY, T.muted);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    private LinearLayout card() {
        LinearLayout c = U.v();
        U.bg(c, U.round(T.surface, 18, T.line));
        U.pad(c, 2, 2, 2, 2);
        return c;
    }

    // ---- 1. celebrate ----------------------------------------------------------------

    private void celebrate(LinearLayout col) {
        long today = Dates.today();
        List<Item> wins = new ArrayList<Item>();
        for (int d = 0; d < 7; d++) wins.addAll(st.doneOn(Dates.addDays(today, -d)));
        if (wins.isEmpty()) {
            col.addView(body(U.s(R.string.rv_s1_none)), U.lp(U.MP, U.WC, 0, 8, 0, 0));
            return;
        }
        col.addView(body(U.plural(R.plurals.rv_s1_body, wins.size())), U.lp(U.MP, U.WC, 0, 8, 0, 14));
        LinearLayout card = card();
        int n = 0;
        for (Item i : wins) {
            if (n++ >= LIST_CAP) break;
            card.addView(Rows.item(a, i, Rows.COMPACT | Rows.NO_CHECK));
        }
        col.addView(card);
        if (wins.size() > LIST_CAP) {
            TextView m = U.tv(U.s(R.string.pl_q_more, wins.size() - LIST_CAP), T.SMALL, T.muted);
            U.pad(m, 8, 8, 8, 0);
            col.addView(m);
        }
        if (!Prefs.tips()) return;
        TextView tip = U.tv(U.s(R.string.rv_s1_tip), T.SMALL, T.faint);
        U.pad(tip, 4, 14, 4, 0);
        col.addView(tip);
    }

    // ---- 2. clear carried over --------------------------------------------------------

    private void clear(LinearLayout col) {
        List<Item> over = new ArrayList<Item>();
        long today = Dates.today();
        for (Item i : st.openTasks()) if (i.due > 0 && Dates.startOfDay(i.due) < today) over.add(i);
        if (over.isEmpty()) {
            col.addView(body(U.s(R.string.rv_s2_none)), U.lp(U.MP, U.WC, 0, 8, 0, 0));
            return;
        }
        col.addView(body(U.plural(R.plurals.rv_s2_body, over.size())), U.lp(U.MP, U.WC, 0, 8, 0, 14));
        LinearLayout card = card();
        int n = 0;
        for (Item i : over) {
            if (n++ >= LIST_CAP) break;
            card.addView(Rows.item(a, i, Rows.COMPACT | Rows.SHOW_GOAL));
        }
        col.addView(card);
        col.addView(U.button(U.s(R.string.rv_s2_btn), 1, new Runnable() {
            @Override public void run() { Coach.freshStart(a); }
        }), U.lp(U.MP, U.WC, 0, 14, 0, 0));
    }

    // ---- 3. check each goal --------------------------------------------------------------

    private void goals(LinearLayout col) {
        List<Item> goals = st.of(Item.GOAL, true);
        if (goals.isEmpty()) {
            col.addView(body(U.s(R.string.rv_s3_none)), U.lp(U.MP, U.WC, 0, 8, 0, 12));
            col.addView(U.button(U.s(R.string.rv_add_goal), 1, new Runnable() {
                @Override public void run() { Editor.newGoal(a, Item.H_1Y, ""); }
            }));
            return;
        }
        col.addView(body(U.s(R.string.rv_s3_body)), U.lp(U.MP, U.WC, 0, 8, 0, 10));
        long now = Dates.now();
        for (final Item g : goals) {
            LinearLayout c = U.v();
            U.bg(c, U.round(T.surface, 18, kept.contains(g.id) ? T.a(T.teal, 140) : T.line));
            U.pad(c, 2, 2, 10, 10);
            c.addView(Rows.item(a, g, Rows.COMPACT));
            int idle = (int) ((now - Math.max(g.touched, g.created)) / Dates.DAY);
            if (idle >= 14) {
                TextView w = U.tv(U.s(R.string.rv_still, idle), T.SMALL, T.coral);
                U.pad(w, 52, 0, 8, 6);
                c.addView(w);
            }
            LinearLayout chips = U.h();
            U.pad(chips, 50, 0, 0, 0);
            chips.addView(U.chip(U.s(R.string.rv_keep), kept.contains(g.id), new Runnable() {
                @Override public void run() {
                    if (!kept.remove(g.id)) kept.add(g.id);
                    refresh();
                }
            }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
            chips.addView(U.chip(U.s(R.string.rv_adjust), false, new Runnable() {
                @Override public void run() { a.edit(g, null); }
            }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
            chips.addView(U.chip(U.s(R.string.rv_drop), false, new Runnable() {
                @Override public void run() {
                    g.status = Item.DROPPED;
                    g.completed = Dates.now();
                    st.touch(g);
                    st.changed();
                    a.snack(U.s(R.string.rv_goal_dropped), U.s(R.string.undo), new Runnable() {
                        @Override public void run() { g.status = Item.OPEN; g.completed = 0; st.changed(); }
                    });
                }
            }));
            c.addView(chips);
            col.addView(c, U.lp(U.MP, U.WC, 0, 0, 0, 10));
        }
    }

    // ---- 4. choose next week's focus ----------------------------------------------------

    private int focusCount() {
        int n = 0;
        for (Item g : st.of(Item.GOAL, true)) if (g.key) n++;
        return n;
    }

    private void focus(LinearLayout col) {
        List<Item> goals = st.of(Item.GOAL, true);
        col.addView(body(U.s(R.string.rv_s4_body)), U.lp(U.MP, U.WC, 0, 8, 0, 6));
        if (goals.isEmpty()) {
            col.addView(body(U.s(R.string.rv_s3_none)), U.lp(U.MP, U.WC, 0, 8, 0, 0));
            return;
        }
        int chosen = focusCount();
        TextView count = U.tv(U.s(R.string.rv_s4_count, chosen, MAX_FOCUS), T.SMALL, chosen > 0 ? T.accent : T.faint);
        count.setTypeface(U.medium);
        U.pad(count, 4, 0, 4, 10);
        col.addView(count);
        LinearLayout card = card();
        for (final Item g : goals) {
            LinearLayout r = U.h();
            r.setMinimumHeight(U.dp(56));
            U.pad(r, 6, 6, 14, 6);
            ImageView star = new ImageView(U.ctx);
            star.setImageDrawable(g.key ? Icons.fill(Icons.STAR, T.accent) : Icons.get(Icons.STAR, T.faint));
            U.pad(star, 10);
            r.addView(star, U.lp(U.dp(44), U.dp(44)));
            LinearLayout mid = U.v();
            TextView t = U.tv(g.title, T.BODY, g.key ? T.text : T.muted);
            if (g.key) t.setTypeface(U.medium);
            U.ell(t, 2);
            mid.addView(t);
            String meta = (g.horizon > 0 ? Fmt.horizon(g.horizon) + "  ·  " : "") + Fmt.pct(st.progress(g));
            mid.addView(U.tv(meta, T.SMALL, T.faint));
            r.addView(mid, U.lp(0, U.WC, 6, 0, 0, 0));
            ((LinearLayout.LayoutParams) mid.getLayoutParams()).weight = 1;
            U.tap(r, 14, new Runnable() {
                @Override public void run() {
                    if (!g.key && focusCount() >= MAX_FOCUS) { a.snack(U.s(R.string.rv_s4_max), null, null); return; }
                    g.key = !g.key; // goals keep their own highlight; Store only clears task/habit keys
                    st.touch(g);
                    st.changed();
                }
            });
            r.setContentDescription(g.title);
            r.setSelected(g.key);
            card.addView(r);
        }
        col.addView(card);
    }

    // ---- 5. reflect --------------------------------------------------------------------------

    private void reflect(LinearLayout col) {
        col.addView(body(U.s(R.string.rv_s5_body)), U.lp(U.MP, U.WC, 0, 8, 0, 6));
        for (int k = 0; k < QUESTIONS.length; k++) {
            final int idx = k;
            TextView q = U.tv(U.s(QUESTIONS[k]), T.BODY, T.text);
            q.setTypeface(U.medium);
            col.addView(q, U.lp(U.MP, U.WC, 4, 14, 4, 6));
            EditText e = U.field("", true);
            e.setMinLines(3);
            e.setText(answers[k]);
            e.setContentDescription(U.s(QUESTIONS[k]));
            e.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
                @Override public void afterTextChanged(Editable s) { answers[idx] = s.toString(); journalSaved = false; }
            });
            col.addView(e, U.lp(U.MP, U.WC));
        }
    }

    /** Saves the answers as one note in the Journal list. Empty answers are left out. */
    private void saveJournal() {
        if (journalSaved) return;
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < QUESTIONS.length; k++) {
            String ans = answers[k].trim();
            if (ans.length() == 0) continue;
            if (b.length() > 0) b.append("\n\n");
            b.append(U.s(QUESTIONS[k])).append('\n').append(ans);
        }
        if (b.length() == 0) return;
        st.ensureList(JOURNAL, U.s(R.string.rv_journal_list), "📓");
        Item n = new Item();
        n.kind = Item.NOTE;
        n.list = JOURNAL;
        n.title = U.s(R.string.rv_journal_title, DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(Dates.now())));
        n.notes = b.toString();
        st.add(n);
        journalSaved = true;
        st.changed();
        a.snack(U.s(R.string.rv_saved_journal), null, null);
    }

    // ---- 6. done ------------------------------------------------------------------------------

    private void finished(LinearLayout col, final TextView title) {
        col.addView(body(U.s(R.string.rv_s6_body)), U.lp(U.MP, U.WC, 0, 8, 0, 16));
        List<Item> focus = new ArrayList<Item>();
        for (Item g : st.of(Item.GOAL, true)) if (g.key) focus.add(g);
        if (!focus.isEmpty()) {
            col.addView(Rows.section(U.s(R.string.rv_s6_focus), null, null));
            LinearLayout card = card();
            for (Item g : focus) card.addView(Rows.item(a, g, Rows.COMPACT));
            col.addView(card);
        }
        if (!celebrated) {
            celebrated = true;
            title.post(new Runnable() { @Override public void run() { a.celebrate(title); } });
        }
        title.setGravity(Gravity.START);
    }
}
