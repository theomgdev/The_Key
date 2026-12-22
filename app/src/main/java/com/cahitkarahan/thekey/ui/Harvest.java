package com.cahitkarahan.thekey.ui;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Rewards;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.sys.Sound;
import com.cahitkarahan.thekey.ui.screens.TrophyScreen;

import java.util.List;

/**
 * The evening harvest (Jim Rohn: sow in spring, reap in the fall). What today's work earned, shown
 * back as a count that climbs, the list of wins, how close the next door is, and a way into
 * planning tomorrow. Opening it asks nothing and earns nothing: the points are already yours.
 */
public final class Harvest {
    private Harvest() {}

    public static void open(final MainActivity a) {
        final Sheet s = a.sheet();
        int[] day = Rewards.day(a.st, Dates.today());
        long xp = Rewards.xp(a.st);
        int lv = Rewards.levelOf(xp);
        s.body.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView h = U.label(Txt.s("rw_harvest"));
        h.setTextColor(T.accent);
        s.add(h, U.lp(U.WC, U.WC, 0, 6, 0, 0));
        final TextView big = U.title("+" + Fmt.num(day[0]), 44);
        big.setTextColor(T.accent);
        big.setGravity(Gravity.CENTER);
        s.add(big);
        TextView wins = U.tv(U.plural(R.plurals.rw_wins_today, day[1]), T.SMALL, T.muted);
        wins.setGravity(Gravity.CENTER);
        s.add(wins, U.lp(U.MP, U.WC));
        if (U.Anim.on && day[0] > 0) countUp(big, day[0]);

        // the next door
        long from = Rewards.doorAt(lv), to = Rewards.doorAt(lv + 1);
        LinearLayout lvl = U.h();
        lvl.setGravity(Gravity.CENTER_VERTICAL);
        TextView d = U.tv(Fx.door(lv) + " · " + Fx.rank(lv), T.SMALL, T.text);
        d.setTypeface(U.medium);
        lvl.addView(d, U.weight(1));
        lvl.addView(U.tv(Txt.s("rw_to_next_short", Fmt.num(to - xp)), T.SMALL, T.muted));
        s.add(lvl, U.lp(U.MP, U.WC, 0, 18, 0, 6));
        s.add(Fx.bar((float) (xp - from) / Math.max(1, to - from)), U.lp(U.MP, U.dp(8)));

        // the wins
        List<Rewards.Entry> list = Rewards.today(a.st);
        if (!list.isEmpty()) {
            LinearLayout card = U.v();
            U.bg(card, U.round(T.surface2, 16, T.line));
            U.pad(card, 12, 6, 14, 6);
            String[] src = Txt.arr("rw_sources");
            int n = 0;
            for (Rewards.Entry e : list) {
                if (n++ >= 10) {
                    TextView m = U.tv(U.s(R.string.n_more, list.size() - 10), T.SMALL, T.muted);
                    U.pad(m, 30, 6, 0, 6);
                    card.addView(m);
                    break;
                }
                Item it = e.item != 0 ? a.st.get(e.item) : null;
                LinearLayout r = U.h();
                r.setGravity(Gravity.CENTER_VERTICAL);
                U.pad(r, 0, 7, 0, 7);
                r.addView(U.icon(e.source == Rewards.S_KEY ? Icons.KEY : Icons.CHECK, e.source == Rewards.S_KEY ? T.accent : T.teal, 18));
                String what = it != null && it.title.length() > 0 ? it.title : src[Math.min(e.source, src.length - 1)];
                TextView t = U.tv(what, T.SMALL, T.text);
                U.ell(t, 2);
                r.addView(t, U.lp(0, U.WC, 12, 0, 8, 0));
                ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
                TextView p = U.tv("+" + e.points, T.SMALL, T.accent);
                p.setTypeface(U.medium);
                r.addView(p);
                card.addView(r);
            }
            s.add(card, U.lp(U.MP, U.WC, 0, 16, 0, 0));
        } else {
            TextView none = U.tv(Txt.s("rw_harvest_empty"), T.SMALL, T.muted);
            none.setGravity(Gravity.CENTER);
            s.add(none, U.lp(U.MP, U.WC, 0, 16, 0, 0));
        }

        // achievements earned today
        long today = Dates.today();
        U.Flow f = new U.Flow();
        for (int k = 0; k < Rewards.ACH.length; k++) {
            if (Rewards.earned(a.st, k) < today) continue;
            LinearLayout chip = U.h();
            chip.setGravity(Gravity.CENTER_VERTICAL);
            U.bg(chip, U.round(T.a(Fx.tierColor(k), 34), 16, 0));
            U.pad(chip, 4, 4, 12, 4);
            chip.addView(Fx.badge(k, true, 26));
            chip.addView(U.tv(Txt.arr("rw_ach_names")[k], T.SMALL, T.text), U.lp(U.WC, U.WC, 8, 0, 0, 0));
            f.addView(chip);
        }
        if (f.getChildCount() > 0) s.add(f, U.lp(U.MP, U.WC, 0, 12, 0, 0));

        String[] lines = Txt.arr("rw_harvest_lines");
        TextView q = U.tv(lines[(int) ((today / Dates.DAY) % lines.length)], T.SMALL, T.muted);
        q.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC));
        q.setGravity(Gravity.CENTER);
        s.add(q, U.lp(U.MP, U.WC, 8, 16, 8, 4));

        LinearLayout row = U.h();
        row.addView(U.button(Txt.s("rw_title"), 1, new Runnable() {
            @Override public void run() { s.dismiss(); a.push(new TrophyScreen()); }
        }), U.weight(1));
        row.addView(U.space(0), U.lp(U.dp(10), 1));
        row.addView(U.button(Txt.s("rw_plan_tomorrow"), 0, new Runnable() {
            @Override public void run() { s.dismiss(); Coach.planTomorrow(a); }
        }), U.weight(1));
        s.add(row, U.lp(U.MP, U.WC, 0, 12, 0, 0));

        U.say(big, Txt.s("rw_harvest") + ": " + U.plural(R.plurals.rw_points_n, day[0]));
        // The confetti and the chime once a day; looking again later is quiet.
        String ymd = Dates.ymd(today);
        if (day[1] > 0 && !ymd.equals(Prefs.s(Prefs.HARVEST_SEEN, ""))) {
            Prefs.put(Prefs.HARVEST_SEEN, ymd);
            Sound.play(a, Sound.RISE);
            Fx.confetti(a.overlay);
        }
    }

    private static void countUp(final TextView t, final int to) {
        final long start = System.currentTimeMillis();
        t.setText("+0");
        t.post(new Runnable() {
            @Override public void run() {
                float f = Math.min(1f, (System.currentTimeMillis() - start) / 900f);
                float e = 1 - (1 - f) * (1 - f) * (1 - f); // ease out
                t.setText("+" + Fmt.num(Math.round(to * e)));
                if (f < 1 && t.getParent() != null) t.postDelayed(this, 16);
            }
        });
    }
}
