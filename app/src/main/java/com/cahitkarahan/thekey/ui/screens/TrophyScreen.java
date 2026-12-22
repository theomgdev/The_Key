package com.cahitkarahan.thekey.ui.screens;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Repeat;
import com.cahitkarahan.thekey.core.Rewards;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Txt;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Fx;
import com.cahitkarahan.thekey.ui.Ring;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.Sheet;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

/**
 * The trophy room: your door (level) and how far to the next, points by day, every achievement
 * with its progress, and plainly how points are earned. Nothing here asks anything of you.
 */
public final class TrophyScreen extends Screen {
    @Override public String title() { return Txt.s("rw_title"); }

    @Override public String subtitle() {
        return Txt.s("rw_count", Rewards.earnedCount(st), Rewards.ACH.length);
    }

    @Override public void onShow() { Prefs.put(Prefs.TROPHY_SEEN, Dates.now()); }

    @Override public View build() {
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 40);
        col.addView(levelCard(), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        week(col);
        String[] groups = Txt.arr("rw_groups");
        int cols = Math.max(3, Math.min(6, (int) ((U.ctx.getResources().getDisplayMetrics().widthPixels / U.density - 32) / 104)));
        for (int gi = 0; gi < groups.length; gi++) {
            TextView h = U.label(groups[gi]);
            U.pad(h, 4, 20, 4, 8);
            col.addView(h);
            LinearLayout card = U.v();
            U.bg(card, U.round(T.surface, 18, T.line));
            U.pad(card, 6, 10, 6, 6);
            LinearLayout row = U.h();
            int n = 0;
            for (int k = 0; k < Rewards.ACH.length; k++) {
                if (Rewards.GROUP[k] != gi) continue;
                if (n % cols == 0) { row = U.h(); row.setBaselineAligned(false); card.addView(row, U.lp(U.MP, U.WC)); }
                row.addView(cell(k), new LinearLayout.LayoutParams(0, U.WC, 1f));
                n++;
            }
            while (n % cols != 0) { row.addView(new View(U.ctx), new LinearLayout.LayoutParams(0, 1, 1f)); n++; }
            col.addView(card);
        }
        how(col);
        return U.scroll(col);
    }

    private View levelCard() {
        long xp = Rewards.xp(st);
        int lv = Rewards.levelOf(xp);
        long from = Rewards.doorAt(lv), to = Rewards.doorAt(lv + 1);
        LinearLayout c = U.v();
        U.bg(c, U.round(T.a(T.accent, T.dark ? 30 : 34), 22, T.a(T.accent, 130)));
        U.pad(c, 16, 16, 16, 14);
        LinearLayout top = U.h();
        top.setGravity(Gravity.CENTER_VERTICAL);
        Ring r = new Ring(U.ctx, T.accent).stroke(5).label(String.valueOf(lv));
        r.set((float) (xp - from) / Math.max(1, to - from));
        top.addView(r, U.lp(U.dp(76), U.dp(76)));
        LinearLayout t = U.v();
        t.addView(U.title(Fx.door(lv), T.H2));
        TextView rk = U.tv(Fx.rank(lv), T.BODY, T.accent);
        rk.setTypeface(U.medium);
        t.addView(rk);
        TextView next = U.tv(Txt.s("rw_to_next", Fmt.num(to - xp), lv + 1), T.SMALL, T.muted);
        t.addView(next, U.lp(U.MP, U.WC, 0, 4, 0, 0));
        top.addView(t, U.lp(0, U.WC, 14, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        c.addView(top);
        c.setContentDescription(Fx.door(lv) + ", " + rk.getText() + ". " + next.getText());
        LinearLayout tiles = U.h();
        tiles.setBaselineAligned(false);
        long today = Dates.today();
        int week = 0;
        for (int d = 0; d < 7; d++) week += Rewards.day(st, Dates.addDays(today, -d))[0];
        tiles.addView(tile(Fmt.num(Rewards.day(st, today)[0]), Txt.s("rw_today")), U.weight(1));
        tiles.addView(tile(Fmt.num(week), Txt.s("rw_week")), U.weight(1));
        tiles.addView(tile(Fmt.num(xp), Txt.s("rw_total")), U.weight(1));
        c.addView(tiles, U.lp(U.MP, U.WC, 0, 14, 0, 0));
        return c;
    }

    private View tile(String v, String label) {
        LinearLayout t = U.v();
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView a1 = U.title(v, T.H3);
        a1.setGravity(Gravity.CENTER);
        U.ell(a1, 1);
        t.addView(a1, U.lp(U.MP, U.WC));
        TextView l = U.tv(label, T.TINY, T.muted);
        l.setGravity(Gravity.CENTER);
        t.addView(l, U.lp(U.MP, U.WC));
        t.setContentDescription(v + " " + label);
        return t;
    }

    private void week(LinearLayout col) {
        long from = Dates.addDays(Dates.today(), -6);
        int[] v = new int[7];
        String[] labels = new String[7];
        String[] wd = U.arr(R.array.weekdays_short);
        for (int d = 0; d < 7; d++) {
            long day = Dates.addDays(from, d);
            v[d] = Rewards.day(st, day)[0];
            labels[d] = wd[Repeat.iso(day) - 1];
        }
        LinearLayout c = U.card();
        c.addView(U.label(Txt.s("rw_points_week")));
        ReviewScreen.Bars b = new ReviewScreen.Bars(U.ctx, v, labels);
        b.setContentDescription(Txt.s("rw_points_week"));
        c.addView(b, U.lp(U.MP, U.dp(104), 0, 6, 0, 0));
        col.addView(c, U.lp(U.MP, U.WC, 0, 12, 0, 0));
    }

    private View cell(final int k) {
        long when = Rewards.earned(st, k);
        boolean got = when >= 0;
        LinearLayout c = U.v();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        U.pad(c, 4, 8, 4, 8);
        c.addView(Fx.badge(k, got, 52));
        TextView n = U.tv(Txt.arr("rw_ach_names")[k], T.TINY, got ? T.text : T.muted);
        n.setTypeface(U.medium);
        n.setGravity(Gravity.CENTER);
        U.ell(n, 2);
        c.addView(n, U.lp(U.MP, U.WC, 0, 6, 0, 0));
        if (!got) {
            int[] p = Rewards.progress(st, k);
            if (p[1] > 1) {
                TextView pr = U.tv(Fmt.num(p[0]) + " / " + Fmt.num(p[1]), T.TINY, T.faint);
                pr.setGravity(Gravity.CENTER);
                c.addView(pr);
            }
        }
        c.setContentDescription(n.getText() + ", " + (got ? Txt.s("rw_earned") : Txt.s("rw_locked")));
        U.tap(c, 14, new Runnable() { @Override public void run() { detail(k); } });
        return c;
    }

    private void detail(int k) {
        final Sheet s = a.sheet();
        s.body.setGravity(Gravity.CENTER_HORIZONTAL);
        long when = Rewards.earned(st, k);
        boolean got = when >= 0;
        s.add(Fx.badge(k, got, 84), U.lp(U.dp(84), U.dp(84), 0, 8, 0, 12));
        TextView t = U.title(Txt.arr("rw_ach_names")[k], T.H2);
        t.setGravity(Gravity.CENTER);
        s.add(t);
        TextView d = U.tv(Txt.arr("rw_ach_descs")[k], T.BODY, T.muted);
        d.setGravity(Gravity.CENTER);
        s.add(d, U.lp(U.MP, U.WC, 0, 6, 0, 12));
        String status;
        if (when > 0) status = Txt.s("rw_earned_on", Fmt.day(when));
        else if (when == 0) status = Txt.s("rw_earned_before");
        else {
            int[] p = Rewards.progress(st, k);
            status = p[1] > 1 ? Txt.s("rw_so_far", Fmt.num(p[0]), Fmt.num(p[1])) : Txt.s("rw_locked");
        }
        TextView st1 = U.badge(status, got ? Fx.tierColor(k) : T.muted);
        st1.setTextSize(T.SMALL);
        s.add(st1, U.lp(U.WC, U.WC, 0, 0, 0, 12));
        s.add(U.button(U.s(R.string.close), 1, new Runnable() { @Override public void run() { s.dismiss(); } }), U.lp(U.MP, U.WC, 0, 8, 0, 0));
    }

    /** The rules, in plain sight (transparent logic is one of the app's guardrails). */
    private void how(LinearLayout col) {
        TextView h = U.label(Txt.s("rw_how"));
        U.pad(h, 4, 22, 4, 8);
        col.addView(h);
        LinearLayout c = U.card();
        TextView intro = U.tv(Txt.s("rw_how_intro"), T.SMALL, T.muted);
        c.addView(intro, U.lp(U.MP, U.WC, 0, 0, 0, 8));
        String[] what = Txt.arr("rw_how_rows");
        int[] pts = {Rewards.P_TASK, Rewards.P_GOAL_STEP, Rewards.P_KEY, Rewards.P_HABIT, Rewards.P_TENTH, Rewards.P_GOAL,
            Rewards.P_PLAN, Rewards.P_REVIEW, Rewards.P_FOCUS, Rewards.P_DETAIL, Rewards.P_NOTE, Rewards.P_SWEEP};
        for (int k = 0; k < what.length && k < pts.length; k++) {
            LinearLayout r = U.h();
            U.pad(r, 0, 6, 0, 6);
            TextView w = U.tv(what[k], T.SMALL, T.text);
            r.addView(w, U.weight(1));
            TextView p = U.tv("+" + pts[k], T.SMALL, T.accent);
            p.setTypeface(U.medium);
            r.addView(p, U.lp(U.WC, U.WC, 12, 0, 0, 0));
            c.addView(r);
        }
        TextView foot = U.tv(Txt.s("rw_how_foot"), T.SMALL, T.muted);
        c.addView(foot, U.lp(U.MP, U.WC, 0, 8, 0, 0));
        col.addView(c);
    }
}
