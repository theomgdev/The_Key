package com.cahitkarahan.thekey.ui.screens;

import android.content.Intent;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.QuickParse;
import com.cahitkarahan.thekey.ui.AiUi;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Ring;
import com.cahitkarahan.thekey.ui.Rows;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.Sheet;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import java.util.ArrayList;
import java.util.List;

/**
 * One goal, whole: how far along it is, why it matters, who it makes you, what may get in the way
 * (WOOP), and the steps. The page looks the goal up by id on every build, so an undo or an import
 * that brings back a different object still shows the live one.
 */
public final class GoalScreen extends Screen {
    private final long id;
    private Item g;
    private boolean showDone, refocus, reorder;
    /** An upward chevron; kept here so the shared icon set stays untouched. */
    private static final String UP = "M5 15L12 8L19 15";
    private String draft = "";
    private View ringView;

    public GoalScreen(Item g) { this.g = g; this.id = g.id; }

    private Item goal() {
        Item cur = st == null ? null : st.get(id);
        if (cur != null) g = cur;
        return cur;
    }

    @Override public String title() { return U.s(R.string.g_goal); }

    @Override public void headerActions(List<Object[]> out) {
        if (goal() == null) return;
        out.add(new Object[]{Icons.EDIT, U.s(R.string.g_edit), new Runnable() {
            @Override public void run() { a.edit(g, null); }
        }});
        out.add(new Object[]{Icons.MORE, U.s(R.string.g_more), new Runnable() {
            @Override public void run() { moreMenu(); }
        }});
    }

    @Override public View build() {
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 48);
        if (goal() == null) {
            // deleted from the editor or elsewhere: leave quietly
            col.post(new Runnable() { @Override public void run() { if (a.current() == GoalScreen.this) a.pop(); } });
            return U.scroll(col);
        }
        if (g.status == Item.DONE) achievedBanner(col);
        else if (g.status == Item.DROPPED) droppedBanner(col);
        hero(col);
        progress(col);
        whyCard(col);
        whoCard(col);
        woop(col);
        if (AiUi.ready() && g.status == Item.OPEN) aiCard(col);
        steps(col);
        subGoals(col);
        partner(col);

        TextView since = U.tv(U.s(R.string.g_started, Fmt.day(g.created)), T.TINY, T.faint);
        since.setGravity(Gravity.CENTER);
        col.addView(since, U.lp(U.MP, U.WC, 0, 28, 0, 0));
        return U.scroll(col);
    }

    // ---- top ----

    private void achievedBanner(LinearLayout col) {
        LinearLayout c = U.card();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        U.bg(c, U.round(T.a(T.accent, T.dark ? 40 : 46), 18, T.a(T.accent, 150)));
        c.addView(U.icon(Icons.STAR, T.accent, 30));
        TextView t = U.title(U.s(R.string.g_achieved_title), T.H2);
        t.setGravity(Gravity.CENTER);
        c.addView(t, U.lp(U.WC, U.WC, 0, 8, 0, 2));
        TextView b = U.tv(g.completed > 0 ? U.s(R.string.g_achieved_on, Fmt.longDate(g.completed)) : U.s(R.string.g_achieved_body),
                T.SMALL, T.muted);
        b.setGravity(Gravity.CENTER);
        c.addView(b);
        col.addView(c, U.lp(U.MP, U.WC, 0, 8, 0, 8));
    }

    private void droppedBanner(LinearLayout col) {
        LinearLayout c = U.card();
        LinearLayout r = U.h();
        r.addView(U.tv(U.s(R.string.g_dropped_banner), T.SMALL, T.muted), U.weight(1));
        r.addView(U.button(U.s(R.string.g_bring_back), 2, new Runnable() { @Override public void run() { reopen(); } }));
        c.addView(r);
        col.addView(c, U.lp(U.MP, U.WC, 0, 8, 0, 8));
    }

    private void hero(LinearLayout col) {
        LinearLayout badges = U.h();
        if (g.horizon > 0) badges.addView(U.badge(g.horizon == Item.H_SOMEDAY ? Fmt.horizon(g.horizon)
                : g.horizon <= Item.H_MONTH ? U.s(R.string.g_this_month) : Fmt.horizon(g.horizon), T.accent), U.lp(U.WC, U.WC, 0, 0, 6, 0));
        if (Areas.index(g.area) >= 0) badges.addView(U.badge(Fmt.area(g.area), Areas.color(g.area)), U.lp(U.WC, U.WC, 0, 0, 6, 0));
        if (g.due > 0 && g.status == Item.OPEN) {
            boolean late = Dates.daysFromToday(g.due) < 0;
            badges.addView(U.badge(U.s(R.string.g_by_date, Fmt.day(g.due)), late ? T.coral : T.muted));
        }
        if (badges.getChildCount() > 0) col.addView(badges, U.lp(U.MP, U.WC, 4, 8, 0, 0));
        TextView t = U.title(g.title, T.H1);
        t.setLineSpacing(0, 1.1f);
        col.addView(t, U.lp(U.MP, U.WC, 4, 10, 4, 4));
    }

    private void progress(LinearLayout col) {
        double p = st.progress(g);
        int color = p >= 0.7 ? T.teal : Areas.index(g.area) >= 0 ? Areas.color(g.area) : T.accent;
        LinearLayout c = U.card();
        LinearLayout r = U.h();
        Ring ring = new Ring(U.ctx, color).stroke(7).label(Fmt.pct(p));
        ring.set((float) p);
        ringView = ring;
        r.addView(ring, U.lp(U.dp(96), U.dp(96)));

        LinearLayout side = U.v();
        if (g.target > 0) {
            TextView big = U.title(Fmt.num(g.current) + " / " + Fmt.num(g.target), T.H2);
            side.addView(big);
            if (g.unit.length() > 0) side.addView(U.tv(g.unit, T.SMALL, T.muted));
            if (g.status == Item.OPEN) {
                final double step = step(g.target);
                LinearLayout btns = U.h();
                btns.addView(stepBtn("−" + Fmt.num(step), -step));
                btns.addView(stepBtn("+" + Fmt.num(step), step), U.lp(U.WC, U.WC, 8, 0, 0, 0));
                TextView log = U.tv(U.s(R.string.g_log), T.SMALL, T.accent);
                log.setTypeface(U.medium);
                log.setMinHeight(U.dp(44));
                log.setGravity(Gravity.CENTER);
                U.pad(log, 10, 0, 6, 0);
                U.tap(log, 12, new Runnable() { @Override public void run() { logSheet(); } });
                btns.addView(log);
                side.addView(btns, U.lp(U.MP, U.WC, 0, 8, 0, 0));
            }
        } else {
            int[] n = stepCounts();
            side.addView(U.title(n[0] == 0 ? U.s(R.string.g_no_steps_title) : U.plural(R.plurals.g_steps_done, n[0], n[1], n[0]), T.H3));
            side.addView(U.tv(U.s(n[0] == 0 ? R.string.g_no_steps_body : R.string.g_steps_measure), T.SMALL, T.muted),
                    U.lp(U.MP, U.WC, 0, 4, 0, 0));
        }
        r.addView(side, U.lp(0, U.WC, 16, 0, 0, 0));
        ((LinearLayout.LayoutParams) side.getLayoutParams()).weight = 1;
        c.addView(r);

        if (g.status == Item.OPEN && p >= 1) {
            // everything is done: invite the moment instead of marking it silently
            c.addView(U.tv(U.s(g.target > 0 ? R.string.g_target_hit : R.string.g_all_done), T.SMALL, T.teal), U.lp(U.MP, U.WC, 0, 12, 0, 6));
            c.addView(U.button(U.s(R.string.g_mark_achieved), 0, new Runnable() { @Override public void run() { achieve(); } }),
                    U.lp(U.MP, U.WC));
        } else if (g.status == Item.OPEN && p >= 0.7) {
            // goal-gradient: effort rises as the finish line comes into view, so show it
            LinearLayout tip = U.h();
            tip.addView(U.icon(Icons.FLAG, T.teal, 16));
            tip.addView(U.tv(U.s(R.string.g_almost), T.SMALL, T.teal), U.lp(0, U.WC, 8, 0, 0, 0));
            ((LinearLayout.LayoutParams) tip.getChildAt(1).getLayoutParams()).weight = 1;
            c.addView(tip, U.lp(U.MP, U.WC, 0, 12, 0, 0));
        }
        col.addView(c, U.lp(U.MP, U.WC, 0, 12, 0, 0));
    }

    /** A step size that feels natural for the target: 1 for 20 pages, 100 for 5000 euros. */
    private static double step(double target) {
        if (target <= 30) return 1;
        double p = Math.pow(10, Math.floor(Math.log10(target)) - 1);
        return Math.max(1, p);
    }

    private View stepBtn(String text, final double delta) {
        TextView b = U.tv(text, T.BODY, T.text);
        b.setTypeface(U.medium);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(U.dp(44));
        b.setMinWidth(U.dp(52));
        U.pad(b, 12, 0, 12, 0);
        U.bg(b, U.round(T.surface2, 22, T.line));
        U.tap(b, 22, new Runnable() { @Override public void run() { setCurrent(g.current + delta); } });
        b.setContentDescription(text + " " + g.unit);
        return b;
    }

    private void setCurrent(double v) {
        boolean wasBelow = g.current < g.target;
        g.current = Math.max(0, v);
        st.touch(g);
        boolean hit = wasBelow && g.current >= g.target && g.status == Item.OPEN;
        // celebrate from the ring on screen now: the rebuild below replaces it with an unlaid view
        if (hit && ringView != null) a.celebrate(ringView);
        st.changed();
        if (hit) {
            a.snack(U.s(R.string.g_target_hit), U.s(R.string.g_mark_achieved_short), new Runnable() {
                @Override public void run() { achieve(); }
            });
        }
    }

    private void logSheet() {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.g_log_title), T.H2));
        s.add(U.tv(U.s(R.string.g_log_now, Fmt.num(g.current) + " / " + Fmt.num(g.target) + (g.unit.length() > 0 ? " " + g.unit : "")),
                T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 12));
        final boolean[] add = {true};
        final LinearLayout modes = U.h();
        final EditText f = U.field(U.s(R.string.g_log_add_hint), false);
        f.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        final Runnable[] paint = new Runnable[1];
        paint[0] = new Runnable() {
            @Override public void run() {
                modes.removeAllViews();
                modes.addView(U.chip(U.s(R.string.g_log_add), add[0], new Runnable() {
                    @Override public void run() { add[0] = true; f.setHint(U.s(R.string.g_log_add_hint)); paint[0].run(); }
                }));
                modes.addView(U.chip(U.s(R.string.g_log_set), !add[0], new Runnable() {
                    @Override public void run() { add[0] = false; f.setHint(U.s(R.string.g_log_set_hint)); paint[0].run(); }
                }), U.lp(U.WC, U.WC, 8, 0, 0, 0));
            }
        };
        paint[0].run();
        s.add(modes);
        s.add(f, U.lp(U.MP, U.WC, 0, 12, 0, 0));
        final Runnable save = new Runnable() {
            @Override public void run() {
                if (!s.isOpen()) return; // a double tap on Save would log the amount twice
                double v;
                try { v = Double.parseDouble(f.getText().toString().trim().replace(',', '.')); }
                catch (NumberFormatException e) { v = Double.NaN; }
                // "NaN", "Infinity" and 1e999 parse too, and would show as NaN% everywhere
                if (Double.isNaN(v) || Double.isInfinite(v)) { f.setError(U.s(R.string.g_log_bad)); return; }
                s.dismiss();
                setCurrent(add[0] ? g.current + v : v);
            }
        };
        f.setImeOptions(EditorInfo.IME_ACTION_DONE);
        f.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int aid, KeyEvent e) { save.run(); return true; }
        });
        LinearLayout bottom = U.h();
        bottom.addView(U.grow());
        bottom.addView(U.button(U.s(R.string.g_save), 0, save));
        s.add(bottom, U.lp(U.MP, U.WC, 0, 14, 0, 0));
        U.showKeyboard(f);
    }

    // ---- why, who, woop ----

    private Runnable editGoal() { return new Runnable() { @Override public void run() { a.edit(g, null); } }; }

    /** Who and WOOP live under the editor's "More": open it there, or the tapped field is not on screen. */
    private Runnable editGoalAll() {
        return new Runnable() { @Override public void run() { com.cahitkarahan.thekey.ui.Editor.open(a, g, null, null).expanded(); } };
    }

    private static Typeface serifItalic() { return Typeface.create(Typeface.SERIF, Typeface.ITALIC); }

    /** Rohn: reasons come first. The why gets the most room on the page. */
    private void whyCard(LinearLayout col) {
        LinearLayout c = U.card();
        boolean has = g.why.trim().length() > 0;
        U.bg(c, has ? U.round(T.a(T.accent, T.dark ? 24 : 30), 18, T.a(T.accent, 100)) : U.round(T.surface, 18, T.line));
        LinearLayout top = U.h();
        top.addView(U.icon(Icons.WHY, T.accent, 16));
        TextView l = U.label(U.s(R.string.g_why));
        l.setTextColor(T.accent);
        top.addView(l, U.lp(U.WC, U.WC, 6, 0, 0, 0));
        c.addView(top);
        if (has) {
            TextView w = U.tv(g.why.trim(), T.H3, T.text);
            w.setTypeface(serifItalic());
            w.setLineSpacing(0, 1.15f);
            c.addView(w, U.lp(U.MP, U.WC, 0, 8, 0, 2));
        } else {
            c.addView(prompt(U.s(R.string.g_why_prompt)), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        }
        U.tap(c, 18, editGoal());
        col.addView(c, U.lp(U.MP, U.WC, 0, 12, 0, 0));
    }

    private void whoCard(LinearLayout col) {
        LinearLayout c = U.card();
        LinearLayout top = U.h();
        top.addView(U.icon(Icons.USER, T.muted, 16));
        top.addView(U.label(U.s(R.string.g_who)), U.lp(U.WC, U.WC, 6, 0, 0, 0));
        c.addView(top);
        if (g.who.trim().length() > 0) {
            TextView w = U.tv(g.who.trim(), T.BODY, T.text);
            w.setTypeface(serifItalic());
            c.addView(w, U.lp(U.MP, U.WC, 0, 8, 0, 0));
        } else c.addView(prompt(U.s(R.string.g_who_prompt)), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        U.tap(c, 18, editGoalAll());
        col.addView(c, U.lp(U.MP, U.WC, 0, 10, 0, 0));
    }

    /**
     * WOOP (wish, outcome, obstacle, plan). Mental contrasting only helps with the plan, so a
     * newcomer sees one gentle line until they name an obstacle; then the full card appears.
     */
    private void woop(LinearLayout col) {
        if (g.status != Item.OPEN && g.obstacle.length() == 0 && g.ifThen.length() == 0) return;
        LinearLayout c = U.card();
        if (g.obstacle.trim().length() == 0 && g.ifThen.trim().length() == 0) {
            LinearLayout r = U.h();
            r.addView(U.icon(Icons.FLAG, T.muted, 20));
            LinearLayout t = U.v();
            t.addView(U.tv(U.s(R.string.g_woop_cta), T.BODY, T.text));
            t.addView(U.tv(U.s(R.string.g_woop_cta_body), T.SMALL, T.muted));
            r.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            r.addView(U.icon(Icons.NEXT, T.faint, 16));
            c.addView(r);
        } else {
            c.addView(U.label(U.s(R.string.g_woop)));
            String[] names = U.arr(R.array.g_woop_parts);
            String[] vals = {g.title, g.why.trim(), g.obstacle.trim(), g.ifThen.trim()};
            int[] prompts = {0, R.string.g_woop_outcome_prompt, R.string.g_woop_obstacle_prompt, R.string.g_woop_plan_prompt};
            for (int i = 0; i < 4; i++) {
                LinearLayout r = U.h();
                r.setGravity(Gravity.TOP);
                TextView letter = U.tv(names[i].substring(0, 1), T.SMALL, i == 3 ? T.onAccent : T.text);
                letter.setTypeface(U.medium);
                letter.setGravity(Gravity.CENTER);
                U.bg(letter, U.oval(i == 3 ? T.accent : T.surface2));
                r.addView(letter, U.lp(U.dp(26), U.dp(26)));
                LinearLayout t = U.v();
                t.addView(U.label(names[i]));
                boolean empty = vals[i].length() == 0;
                TextView v = U.tv(empty ? U.s(prompts[i]) : vals[i], T.SMALL, empty ? T.faint : T.text);
                if (empty) v.setTypeface(serifItalic());
                U.ell(v, i == 0 ? 2 : 3);
                t.addView(v, U.lp(U.MP, U.WC, 0, 2, 0, 0));
                r.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
                ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
                c.addView(r, U.lp(U.MP, U.WC, 0, 12, 0, 0));
            }
        }
        U.tap(c, 18, editGoalAll());
        col.addView(c, U.lp(U.MP, U.WC, 0, 10, 0, 0));
    }

    private TextView prompt(String s) {
        TextView t = U.tv(s, T.BODY, T.muted);
        t.setTypeface(serifItalic());
        return t;
    }

    private void aiCard(LinearLayout col) {
        LinearLayout c = U.card();
        U.bg(c, U.round(T.a(T.violet, 26), 18, T.a(T.violet, 90)));
        LinearLayout r = U.h();
        r.addView(U.icon(Icons.SPARK, T.violet, 22));
        LinearLayout t = U.v();
        t.addView(U.tv(U.s(R.string.g_ai_title), T.BODY, T.text));
        t.addView(U.tv(U.s(R.string.g_ai_body), T.SMALL, T.muted));
        r.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        r.addView(U.icon(Icons.NEXT, T.violet, 16));
        c.addView(r);
        U.tap(c, 18, editGoal());
        col.addView(c, U.lp(U.MP, U.WC, 0, 10, 0, 0));
    }

    // ---- steps ----

    /** [total, done] over tasks and habits under this goal, dropped ones left out. */
    private int[] stepCounts() {
        int n = 0, d = 0;
        for (Item c : st.children(g.id)) {
            if (c.kind == Item.GOAL || c.kind == Item.NOTE || c.status == Item.DROPPED) continue;
            n++;
            if (c.status == Item.DONE) d++;
        }
        return new int[]{n, d};
    }

    private void steps(LinearLayout col) {
        List<Item> open = new ArrayList<Item>(), done = new ArrayList<Item>();
        for (Item c : st.children(g.id)) {
            if (c.kind == Item.GOAL || c.kind == Item.NOTE) continue;
            if (c.status == Item.OPEN) open.add(c); else done.add(c);
        }
        col.addView(Rows.section(U.s(R.string.g_steps), g.status == Item.OPEN ? U.s(R.string.g_add_details) : null, new Runnable() {
            @Override public void run() { a.edit(null, g); }
        }));
        if (g.status == Item.OPEN) addField(col);
        if (open.size() < 2) reorder = false;
        if (!open.isEmpty()) {
            LinearLayout list = list();
            for (int k = 0; k < open.size(); k++) list.addView(reorder ? moveRow(open, k) : Rows.item(a, open.get(k), 0));
            col.addView(list, U.lp(U.MP, U.WC, 0, 8, 0, 0));
            // the first open step is the goal's "next step" everywhere, so its order is the person's to choose
            if (open.size() >= 2 && g.status == Item.OPEN) {
                TextView m = U.tv(U.s(reorder ? R.string.g_reorder_done : R.string.g_reorder), T.SMALL, T.accent);
                m.setTypeface(U.medium);
                m.setMinHeight(U.dp(44));
                m.setGravity(Gravity.CENTER_VERTICAL);
                U.pad(m, 8, 0, 8, 0);
                U.tap(m, 10, new Runnable() { @Override public void run() { reorder = !reorder; refresh(); } });
                col.addView(m);
            }
        } else if (g.status == Item.OPEN) {
            TextView tip = U.tv(U.s(done.isEmpty() ? R.string.g_first_step_tip : R.string.g_next_step_tip), T.SMALL, T.muted);
            U.pad(tip, 6, 10, 6, 0);
            col.addView(tip);
        }
        if (!done.isEmpty()) {
            col.addView(Rows.section(U.s(R.string.g_done_n, done.size()), U.s(showDone ? R.string.g_hide : R.string.g_show), new Runnable() {
                @Override public void run() { showDone = !showDone; refresh(); }
            }));
            if (showDone) {
                LinearLayout list = list();
                for (Item c : done) list.addView(Rows.item(a, c, Rows.COMPACT));
                col.addView(list);
            }
        }
    }

    /** Same quick add as Today, but every step lands under this goal and in its area. */
    private void addField(LinearLayout col) {
        LinearLayout bar = U.h();
        U.bg(bar, U.round(T.surface2, 16, T.line));
        U.pad(bar, 14, 2, 4, 2);
        final EditText e = new EditText(U.ctx);
        e.setHint(U.s(R.string.g_step_hint));
        e.setHintTextColor(T.faint);
        e.setTextColor(T.text);
        e.setTextSize(T.BODY);
        e.setSingleLine(true);
        e.setBackgroundColor(0);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        e.setText(draft);
        e.setSelection(draft.length());
        e.setPadding(0, U.dp(12), 0, U.dp(12));
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { draft = s.toString(); }
        });
        final Runnable add = new Runnable() {
            @Override public void run() {
                String s = e.getText().toString().trim();
                if (s.length() == 0) { a.edit(null, g); return; }
                final Item it = new Item();
                it.kind = Item.TASK;
                QuickParse.parse(s).applyTo(it);
                if (it.title.length() == 0) it.title = s;
                it.parent = g.id;
                if (it.area.length() == 0) it.area = g.area;
                st.add(it);
                draft = "";
                refocus = true;
                st.changed();
                a.snack(U.s(R.string.g_step_added), U.s(R.string.g_edit), new Runnable() {
                    @Override public void run() { a.edit(it, null); }
                });
            }
        };
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int aid, KeyEvent ev) {
                if (aid == EditorInfo.IME_ACTION_DONE || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_DOWN)) {
                    // Done on an empty field just closes the keyboard; the + button opens the full editor
                    if (e.getText().toString().trim().length() == 0) U.hideKeyboard(e); else add.run();
                    return true;
                }
                return false;
            }
        });
        bar.addView(e, U.weight(1));
        if (refocus) { refocus = false; U.showKeyboard(e); }
        bar.addView(U.iconBtn(Icons.PLUS, T.accent, U.s(R.string.g_add_step), add));
        col.addView(bar, U.lp(U.MP, U.WC, 0, 4, 0, 0));
    }

    /** A step row with up and down buttons, shown while reordering. */
    private View moveRow(final List<Item> open, final int k) {
        Item c = open.get(k);
        LinearLayout r = U.h();
        r.addView(Rows.item(a, c, Rows.COMPACT), U.weight(1));
        View up = U.iconBtn(UP, T.text, U.s(R.string.g_move_up) + ": " + c.title, new Runnable() {
            @Override public void run() { move(open, k, k - 1); }
        });
        View down = U.iconBtn(Icons.DOWN, T.text, U.s(R.string.g_move_down) + ": " + c.title, new Runnable() {
            @Override public void run() { move(open, k, k + 1); }
        });
        if (k == 0) up.setVisibility(View.INVISIBLE);
        if (k == open.size() - 1) down.setVisibility(View.INVISIBLE);
        r.addView(up);
        r.addView(down);
        return r;
    }

    /** Moves one open step; the open steps get fresh, distinct orders (imported ones may share one). */
    private void move(List<Item> open, int from, int to) {
        if (to < 0 || to >= open.size()) return;
        List<Item> l = new ArrayList<Item>(open);
        l.add(to, l.remove(from));
        double base = Double.MAX_VALUE;
        for (Item c : l) base = Math.min(base, c.order);
        for (int k = 0; k < l.size(); k++) { l.get(k).order = base + k * 0.001; st.touch(l.get(k)); }
        st.changed();
    }

    private void subGoals(LinearLayout col) {
        List<Item> subs = new ArrayList<Item>();
        for (Item c : st.children(g.id)) if (c.kind == Item.GOAL && c.status != Item.DROPPED) subs.add(c);
        if (subs.isEmpty()) return;
        col.addView(Rows.section(U.s(R.string.g_sub_goals), null, null));
        LinearLayout list = list();
        for (Item c : subs) list.addView(Rows.item(a, c, Rows.COMPACT));
        col.addView(list);
    }

    private LinearLayout list() {
        LinearLayout c = U.v();
        U.bg(c, U.round(T.surface, 18, T.line));
        U.pad(c, 2, 2, 2, 2);
        return c;
    }

    // ---- accountability ----

    private void partner(LinearLayout col) {
        if (g.partner.trim().length() == 0 || g.status == Item.DROPPED) return;
        LinearLayout c = U.card();
        LinearLayout r = U.h();
        r.addView(U.icon(Icons.SEND, T.sky, 20));
        TextView t = U.tv(U.s(R.string.g_tell, g.partner.trim()), T.BODY, T.text);
        r.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        r.addView(U.icon(Icons.NEXT, T.faint, 16));
        c.addView(r);
        U.tap(c, 18, new Runnable() { @Override public void run() { share(); } });
        col.addView(c, U.lp(U.MP, U.WC, 0, 18, 0, 0));
    }

    /** Opens the system share sheet with a short progress note; the person picks who and sends. */
    private void share() {
        StringBuilder b = new StringBuilder();
        b.append(g.title).append('\n');
        if (g.status == Item.DONE) b.append(U.s(R.string.g_share_done));
        else b.append(U.s(R.string.g_share_pct, Fmt.pct(st.progress(g))));
        if (g.target > 0) b.append(" (").append(Fmt.num(g.current)).append(" / ").append(Fmt.num(g.target))
                .append(g.unit.length() > 0 ? " " + g.unit : "").append(')');
        for (Item c : st.children(g.id)) {
            if (c.status == Item.OPEN && (c.kind == Item.TASK || c.kind == Item.HABIT)) {
                b.append('\n').append(U.s(R.string.g_share_next, c.title));
                break;
            }
        }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, b.toString());
        try { a.startActivity(Intent.createChooser(i, U.s(R.string.g_share))); } catch (Exception ignored) { }
    }

    // ---- actions ----

    private void moreMenu() {
        final Sheet s = a.sheet();
        TextView head = U.title(g.title, T.H3);
        U.ell(head, 2);
        s.add(head, U.lp(U.MP, U.WC, 4, 4, 4, 10));
        if (g.status == Item.OPEN) {
            s.add(Rows.action(Icons.STAR, U.s(R.string.g_mark_achieved), new Runnable() {
                @Override public void run() { if (!s.isOpen()) return; s.dismiss(); achieve(); }
            }));
            s.add(Rows.action(Icons.PLUS, U.s(R.string.g_add_step), new Runnable() {
                @Override public void run() { if (!s.isOpen()) return; s.dismiss(); a.edit(null, g); }
            }));
        } else {
            s.add(Rows.action(Icons.UNDO, U.s(R.string.g_reopen), new Runnable() {
                @Override public void run() { if (!s.isOpen()) return; s.dismiss(); reopen(); }
            }));
        }
        s.add(Rows.action(Icons.SEND, U.s(R.string.g_share), new Runnable() {
            @Override public void run() { if (!s.isOpen()) return; s.dismiss(); share(); }
        }));
        if (g.status == Item.OPEN) {
            s.add(Rows.action(Icons.CLOSE, U.s(R.string.g_drop), new Runnable() {
                @Override public void run() { if (!s.isOpen()) return; s.dismiss(); drop(); }
            }));
        }
        s.add(Rows.action(Icons.TRASH, U.s(R.string.g_delete), new Runnable() {
            // guarded: a second tap would delete again and pop the page under this one too
            @Override public void run() { if (!s.isOpen()) return; s.dismiss(); a.delete(g); a.pop(); }
        }));
    }

    private void achieve() {
        final Item it = g;
        if (ringView != null) a.celebrate(ringView);
        st.complete(it, true);
        st.changed();
        a.snack(U.s(R.string.g_achieved_snack), U.s(R.string.g_undo), new Runnable() {
            @Override public void run() { st.complete(it, false); st.changed(); }
        });
    }

    /** Letting go is a real decision; it leaves the list quietly and can be undone. */
    private void drop() {
        final Item it = g;
        it.status = Item.DROPPED;
        it.completed = Dates.now();
        st.touch(it);
        st.changed();
        a.pop();
        a.snack(U.s(R.string.g_dropped), U.s(R.string.g_undo), new Runnable() {
            @Override public void run() { it.status = Item.OPEN; it.completed = 0; st.touch(it); st.changed(); }
        });
    }

    private void reopen() {
        g.status = Item.OPEN;
        g.completed = 0;
        st.touch(g);
        st.changed();
    }
}
