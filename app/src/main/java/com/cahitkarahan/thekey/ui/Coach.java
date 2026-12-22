package com.cahitkarahan.thekey.ui;

import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Rewards;
import com.cahitkarahan.thekey.core.Score;
import com.cahitkarahan.thekey.core.Store;

import java.util.ArrayList;
import java.util.List;

/**
 * Small guided moments built on behaviour research: pick one Key task, plan tomorrow tonight,
 * a guilt-free fresh start for what carried over, and "what's in the way?" after repeated postponing.
 */
public final class Coach {
    private Coach() {}

    /** Choose today's Key task from the best candidates (smart order). */
    public static void pickKey(final MainActivity a) {
        final Store st = a.st;
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.key_pick_title), T.H2));
        s.add(U.tv(U.s(R.string.key_pick_explain), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 10));
        List<Item> c = st.openTasks();
        for (Item h : st.of(Item.HABIT, true)) if (st.isToday(h) && !st.doneToday(h)) c.add(h);
        Score.sort(c, Score.SMART, false, st.lookup);
        int n = 0;
        for (final Item it : c) {
            if (n++ >= 8) break;
            Item g = st.goalOf(it);
            String line = it.title + (g != null && g != it ? "\n↳ " + g.title : "");
            s.add(Rows.action(Icons.KEY, line, new Runnable() {
                @Override public void run() {
                    it.key = true;
                    if (it.kind == Item.TASK && (it.due == 0 || Dates.startOfDay(it.due) > Dates.today())) it.due = Dates.today();
                    st.touch(it); st.changed(); s.dismiss();
                }
            }));
        }
        s.add(U.button(U.s(R.string.key_new), 1, new Runnable() {
            @Override public void run() {
                s.dismiss();
                Editor.newKey(a);
            }
        }), U.lp(U.MP, U.WC, 0, 12, 0, 0));
    }

    /** Evening ritual (Jim Rohn: plan tomorrow tonight). Move tasks to tomorrow and set its Key. */
    public static void planTomorrow(final MainActivity a) {
        final Store st = a.st;
        final Sheet s = a.sheet();
        final long tomorrow = Dates.addDays(Dates.today(), 1);
        s.add(U.title(U.s(R.string.plan_tomorrow_title), T.H2));
        s.add(U.tv(U.s(R.string.plan_tomorrow_explain), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 10));
        final LinearLayout list = U.v();
        s.add(list);
        final Runnable[] fill = new Runnable[1];
        fill[0] = new Runnable() {
            @Override public void run() {
                list.removeAllViews();
                List<Item> c = st.openTasks();
                Score.sort(c, Score.SMART, false, st.lookup);
                int n = 0;
                for (final Item it : c) {
                    if (n++ >= 14) break;
                    final boolean on = it.due > 0 && Dates.startOfDay(it.due) == tomorrow;
                    LinearLayout r = U.h();
                    U.pad(r, 4, 8, 4, 8);
                    TextView t = U.tv(it.title, T.BODY, T.text);
                    U.ell(t, 2);
                    r.addView(t, U.weight(1));
                    r.addView(U.chip(U.s(on ? R.string.tomorrow : R.string.add_to_tomorrow), on, new Runnable() {
                        @Override public void run() {
                            if (on) { it.due = 0; it.dueTime = false; if (it.key) it.key = false; }
                            else st.postpone(it, tomorrow);
                            if (!on) it.postponed = Math.max(0, it.postponed - 1);
                            st.touch(it); st.changed(); fill[0].run();
                        }
                    }), U.lp(U.WC, U.WC, 8, 0, 0, 0));
                    if (on) r.addView(U.iconBtn(Icons.KEY, it.key ? T.accent : T.faint, U.s(R.string.make_key), new Runnable() {
                        @Override public void run() { it.key = !it.key; st.touch(it); st.changed(); fill[0].run(); }
                    }));
                    list.addView(r);
                }
                if (n == 0) list.addView(U.tv(U.s(R.string.nothing_open), T.SMALL, T.muted));
            }
        };
        fill[0].run();
        s.add(U.button(U.s(R.string.done), 0, new Runnable() {
            @Override public void run() { s.dismiss(); a.snack(U.s(R.string.tomorrow_ready), null, null); }
        }), U.lp(U.MP, U.WC, 0, 14, 0, 0));
    }

    /** Overdue items: move them all to today, spread them out, or let them go. No guilt. */
    public static void freshStart(final MainActivity a) {
        final Store st = a.st;
        final List<Item> overdue = new ArrayList<Item>();
        long today = Dates.today();
        for (Item i : st.openTasks()) if (i.due > 0 && Dates.startOfDay(i.due) < today) overdue.add(i);
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.fresh_start), T.H2));
        s.add(U.tv(U.plural(R.plurals.fresh_start_explain, overdue.size()), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 10));
        s.add(Rows.action(Icons.SUN, U.s(R.string.fs_today), new Runnable() {
            @Override public void run() {
                for (Item i : overdue) st.postpone(i, Dates.today());
                Rewards.freshStart(st); st.changed(); s.dismiss();
            }
        }));
        s.add(Rows.action(Icons.CAL, U.s(R.string.fs_spread), new Runnable() {
            @Override public void run() {
                Score.sort(overdue, Score.SMART, false, st.lookup);
                for (int k = 0; k < overdue.size(); k++) st.postpone(overdue.get(k), Dates.addDays(Dates.today(), k / 3));
                Rewards.freshStart(st); st.changed(); s.dismiss();
            }
        }));
        s.add(Rows.action(Icons.BOX, U.s(R.string.fs_someday), new Runnable() {
            @Override public void run() {
                for (Item i : overdue) { i.due = 0; i.dueTime = false; i.horizon = Item.H_SOMEDAY; st.touch(i); }
                Rewards.freshStart(st); st.changed(); s.dismiss();
            }
        }));
        s.add(Rows.action(Icons.LEAF, U.s(R.string.fs_let_go), new Runnable() {
            @Override public void run() {
                final List<Item> dropped = new ArrayList<Item>(overdue);
                for (Item i : dropped) { i.status = Item.DROPPED; i.completed = Dates.now(); st.touch(i); }
                Rewards.freshStart(st); st.changed(); s.dismiss();
                a.snack(U.s(R.string.let_go_done, dropped.size()), U.s(R.string.undo), new Runnable() {
                    @Override public void run() { for (Item i : dropped) { i.status = Item.OPEN; i.completed = 0; } st.changed(); }
                });
            }
        }));
    }

    /** After the third postponement: name the obstacle and pick a way through it (WOOP). */
    public static void inTheWay(final MainActivity a, final Item it) {
        final Store st = a.st;
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.in_the_way_title), T.H2));
        s.add(U.tv(U.s(R.string.in_the_way_body, it.title, it.postponed), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 10));
        s.add(Rows.action(Icons.BOX, U.s(R.string.itw_big), new Runnable() {
            @Override public void run() {
                s.dismiss();
                if (it.kind == Item.TASK) { it.kind = Item.GOAL; it.horizon = Item.H_MONTH; st.touch(it); st.changed(); a.openGoal(it); }
            }
        }));
        s.add(Rows.action(Icons.CLOCK, U.s(R.string.itw_when), new Runnable() {
            @Override public void run() { s.dismiss(); a.edit(it, null); }
        }));
        s.add(Rows.action(Icons.BOLT, U.s(R.string.itw_small), new Runnable() {
            @Override public void run() {
                s.dismiss();
                it.title = U.s(R.string.first_step_prefix, it.title);
                it.minutes = 5;
                st.postpone(it, Dates.today());
                it.postponed = 0;
                st.changed();
                a.snack(U.s(R.string.two_minute_tip), null, null);
            }
        }));
        s.add(Rows.action(Icons.LEAF, U.s(R.string.itw_drop), new Runnable() {
            @Override public void run() {
                s.dismiss();
                it.status = Item.DROPPED;
                it.completed = Dates.now();
                st.touch(it);
                st.changed();
                a.snack(U.s(R.string.dropped_ok), U.s(R.string.undo), new Runnable() {
                    @Override public void run() { it.status = Item.OPEN; it.completed = 0; st.changed(); }
                });
            }
        }));
    }

}
