package com.cahitkarahan.thekey.ui;

import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Prefs;

/** The shared item row: check, title, one quiet meta line, and a long-press menu. */
public final class Rows {
    private Rows() {}

    public static final int SHOW_GOAL = 1, SHOW_DUE = 2, COMPACT = 4, NO_CHECK = 8;

    public static View item(final MainActivity a, final Item it, int flags) {
        final Store st = a.st;
        boolean habit = it.kind == Item.HABIT;
        final boolean done = habit ? st.doneToday(it) : it.status == Item.DONE;
        LinearLayout row = U.h();
        row.setGravity(Gravity.CENTER_VERTICAL);
        U.pad(row, 4, (flags & COMPACT) != 0 ? 6 : 10, 8, (flags & COMPACT) != 0 ? 6 : 10);
        row.setMinimumHeight(U.dp(52));

        if ((flags & NO_CHECK) == 0 && it.kind != Item.NOTE && it.kind != Item.GOAL) {
            final ImageView check = new ImageView(U.ctx);
            int color = it.key ? T.accent : habit ? T.teal : T.muted;
            if (done) {
                check.setImageDrawable(Icons.get(Icons.CHECK, T.onAccent, 2.6f));
                U.bg(check, U.oval(habit ? T.teal : T.accent));
            } else {
                android.graphics.drawable.GradientDrawable g = U.oval(0);
                g.setStroke(U.dp(it.key ? 2.4f : 1.8f), color);
                U.bg(check, g);
            }
            U.pad(check, 5);
            FrameLayout hit = new FrameLayout(U.ctx);
            hit.setContentDescription(U.s(done ? R.string.mark_open : R.string.mark_done) + ": " + it.title);
            hit.addView(check, U.flp(U.dp(24), U.dp(24), Gravity.CENTER));
            U.tap(hit, 22, new Runnable() { @Override public void run() { a.toggleDone(it, check); } });
            row.addView(hit, U.lp(U.dp(48), U.dp(48)));
        } else if (it.kind == Item.GOAL) {
            Ring r = new Ring(U.ctx, Areas.color(it.area) != 0 ? Areas.color(it.area) : T.accent).stroke(3);
            r.set((float) st.progress(it));
            LinearLayout.LayoutParams lp = U.lp(U.dp(26), U.dp(26), 9, 0, 9, 0);
            row.addView(r, lp);
        } else {
            View dot = new View(U.ctx);
            U.bg(dot, U.oval(it.key ? T.accent : T.faint));
            row.addView(dot, U.lp(U.dp(7), U.dp(7), 18, 0, 18, 0));
        }

        LinearLayout mid = U.v();
        TextView t = U.tv(it.title, T.BODY, done || it.status != Item.OPEN ? T.muted : T.text);
        if (done && !habit) t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        if (it.kind == Item.GOAL) t.setTypeface(U.medium);
        U.ell(t, (flags & COMPACT) != 0 ? 1 : 3);
        mid.addView(t);
        CharSequence meta = meta(a, it, flags);
        if (meta.length() > 0) {
            TextView m = U.tv(meta, T.SMALL, T.muted);
            U.ell(m, 1);
            mid.addView(m, U.lp(U.MP, U.WC, 0, 2, 0, 0));
        }
        row.addView(mid, U.weight(1));

        if (it.key) row.addView(U.icon(Icons.KEY, T.accent, 20));
        int streak = habit ? Store.streakNow(it) : 0;
        if (streak > 1 && Prefs.streaks()) {
            TextView s = U.badge(streak + "", T.coral);
            s.setCompoundDrawablePadding(U.dp(2));
            row.addView(s, U.lp(U.WC, U.WC, 6, 0, 0, 0));
        }

        if (Prefs.fade()) {
            double f = Store.fade(it, Prefs.fadeDays());
            if (f > 0) row.setAlpha((float) (1 - 0.6 * f));
        }
        U.tap(row, 14, new Runnable() {
            @Override public void run() { if (it.kind == Item.GOAL) a.openGoal(it); else a.edit(it, null); }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { U.haptic(v); menu(a, it); return true; }
        });
        // TalkBack reads the row as one item, so say what the eye sees: title, Key, date, streak.
        StringBuilder cd = new StringBuilder(it.title);
        if (it.key) cd.append(". ").append(U.s(R.string.key_task));
        if (meta.length() > 0) cd.append(". ").append(meta);
        if (streak > 1 && Prefs.streaks()) cd.append(". ").append(U.plural(R.plurals.streak_a11y, streak));
        row.setContentDescription(cd);
        return row;
    }

    static CharSequence meta(MainActivity a, Item it, int flags) {
        StringBuilder b = new StringBuilder();
        if (it.kind == Item.HABIT) {
            // A habit's due holds only its time of day; the date part is when it was set.
            if (it.dueTime && it.due > 0) add(b, Fmt.time(it.due));
        } else {
            String due = Fmt.due(it);
            if (due != null && it.status == Item.OPEN) add(b, Dates.daysFromToday(it.due) < 0 ? "⚠ " + due : due);
        }
        if (it.kind == Item.HABIT && it.repeat.length() > 0) add(b, Fmt.repeat(it.repeat));
        if (it.minutes > 0) add(b, "~" + Fmt.minutes(it.minutes));
        if ((flags & SHOW_GOAL) != 0) {
            Item g = a.st.goalOf(it);
            if (g != null && g != it) add(b, "↳ " + g.title);
        }
        if (it.kind == Item.GOAL) {
            if (it.horizon > 0) add(b, Fmt.horizon(it.horizon));
            int steps = 0, open = 0;
            for (Item c : a.st.children(it.id)) { steps++; if (c.status == Item.OPEN) open++; }
            if (steps > 0) add(b, U.plural(R.plurals.steps_left, steps, open, steps));
        }
        if (it.area.length() > 0 && (flags & SHOW_GOAL) != 0 && a.st.goalOf(it) == null) add(b, Fmt.areaName(it.area));
        if (it.postponed >= 3 && it.status == Item.OPEN) add(b, U.s(R.string.moved_n, it.postponed));
        return b;
    }

    private static void add(StringBuilder b, String s) {
        if (s == null || s.length() == 0) return;
        if (b.length() > 0) b.append("  ·  ");
        b.append(s);
    }

    /** Long-press menu with the moves people make most. */
    public static void menu(final MainActivity a, final Item it) {
        final Sheet s = a.sheet();
        TextView head = U.title(it.title, T.H3);
        U.ell(head, 2);
        s.add(head, U.lp(U.MP, U.WC, 4, 4, 4, 10));
        final Store st = a.st;
        if (it.kind == Item.TASK) {
            // Moving a day only makes sense for tasks: a habit's day comes from its repeat.
            s.add(action(Icons.SUN, U.s(R.string.do_today), new Runnable() {
                @Override public void run() { st.postpone(it, Dates.today()); it.postponed = Math.max(0, it.postponed - 1); st.changed(); s.dismiss(); }
            }));
            s.add(action(Icons.NEXT, U.s(R.string.do_tomorrow), new Runnable() {
                @Override public void run() {
                    st.postpone(it, Dates.addDays(Dates.today(), 1)); st.changed(); s.dismiss();
                    if (it.postponed >= 3) Coach.inTheWay(a, it);
                }
            }));
            s.add(action(Icons.CAL, U.s(R.string.do_next_week), new Runnable() {
                @Override public void run() {
                    st.postpone(it, Dates.nextWeekday(2, false)); st.changed(); s.dismiss();
                    if (it.postponed >= 3) Coach.inTheWay(a, it);
                }
            }));
        }
        if (it.kind == Item.TASK || it.kind == Item.HABIT) {
            s.add(action(Icons.KEY, U.s(it.key ? R.string.unmake_key : R.string.make_key), new Runnable() {
                @Override public void run() {
                    it.key = !it.key;
                    // "Make it the Key" means today's Key; keep the time of day if it had one.
                    if (it.key && it.kind == Item.TASK && (it.due == 0 || Dates.startOfDay(it.due) > Dates.today())) {
                        it.due = it.due == 0 || !it.dueTime ? Dates.today() : Dates.today() + (it.due - Dates.startOfDay(it.due));
                    }
                    st.touch(it); st.changed(); s.dismiss();
                }
            }));
            s.add(action(Icons.TIMER, U.s(R.string.focus_on_this), new Runnable() {
                @Override public void run() { s.dismiss(); Focus.start(a, it); }
            }));
        }
        if (it.kind == Item.GOAL) {
            s.add(action(Icons.PLUS, U.s(R.string.add_step), new Runnable() {
                @Override public void run() { s.dismiss(); a.edit(null, it); }
            }));
        }
        s.add(action(Icons.EDIT, U.s(R.string.edit), new Runnable() {
            @Override public void run() { s.dismiss(); a.edit(it, null); }
        }));
        if (it.status != Item.OPEN && it.kind != Item.HABIT) {
            s.add(action(Icons.UNDO, U.s(R.string.reopen), new Runnable() {
                @Override public void run() { st.complete(it, false); it.status = Item.OPEN; st.changed(); s.dismiss(); }
            }));
        }
        s.add(action(Icons.TRASH, U.s(R.string.delete), new Runnable() {
            @Override public void run() { s.dismiss(); a.delete(it); }
        }), U.lp(U.MP, U.WC));
    }

    public static View action(String icon, String text, Runnable r) {
        LinearLayout l = U.h();
        U.pad(l, 6, 12, 6, 12);
        l.addView(U.icon(icon, icon.equals(Icons.TRASH) ? T.coral : T.text, 22));
        TextView t = U.tv(text, T.BODY, icon.equals(Icons.TRASH) ? T.coral : T.text);
        l.addView(t, U.lp(0, U.WC, 16, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        U.tap(l, 12, r);
        return l;
    }

    /** Section header with an optional trailing action. */
    public static View section(String text, String action, Runnable r) {
        LinearLayout l = U.h();
        U.pad(l, 4, 18, 0, 4);
        l.addView(U.label(text), U.weight(1));
        if (action != null) {
            TextView b = U.tv(action, T.SMALL, T.accent);
            b.setTypeface(U.medium);
            U.pad(b, 10, 6, 10, 6);
            U.tap(b, 12, r);
            l.addView(b);
        }
        return l;
    }

    /** Gentle empty state: an icon, one line, one action. */
    public static View empty(String icon, String text, String action, Runnable r) {
        LinearLayout l = U.v();
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        U.pad(l, 24, 28, 24, 28);
        ImageView i = U.icon(icon, T.faint, 40);
        l.addView(i);
        TextView t = U.tv(text, T.BODY, T.muted);
        t.setGravity(Gravity.CENTER);
        l.addView(t, U.lp(U.WC, U.WC, 0, 12, 0, 14));
        if (action != null) l.addView(U.button(action, 1, r));
        return l;
    }
}
