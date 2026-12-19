package com.cahitkarahan.thekey.ui.screens;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Ring;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.Sheet;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A calm, single-purpose focus timer. The session lives in static fields and is measured with
 * SystemClock.elapsedRealtime(), so page rebuilds, theme changes or a locked screen never lose time.
 * When it ends, the minutes go to item.spent and to a small per-day tally (for the weekly review).
 */
public final class FocusScreen extends Screen {
    private static final int IDLE = 0, RUN = 1, PAUSE = 2, DONE = 3, BREAK = 4, BREAK_OVER = 5;
    private static final long MIN = 60000L;
    private static final int[] LENGTHS = {10, 25, 45, 60};
    /** A square "stop" glyph; kept here so the shared icon set stays untouched. */
    private static final String STOP = "M7 7H17V17H7Z";
    /** Per-day focus minutes live in store meta as "fm" + yyyy-mm-dd. */
    private static final String META = "fm";
    /** The running session, so a process killed in the background does not lose it (see persist()). */
    private static final String SAVED = "focus_session";

    // ---- the one session (survives rebuilds) ----
    private static long sid;
    private static int phase = IDLE;
    private static long endAt, left, total;
    private static int lenMin, savedMin;

    private final Item it;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { @Override public void run() { update(); } };
    private TextView timeView, endsView;
    private Ring ring;
    private int ringColor;
    private boolean celebrateNext;

    private FocusScreen(Item it) { this.it = it; }

    /** Resumes the running session for the same item; anything else starts fresh. */
    public static FocusScreen forItem(Item it) {
        if (sid == 0) restore(); // a fresh process: pick up a session the system cut short
        if (sid != it.id || phase == IDLE || phase == BREAK_OVER) reset(it);
        return new FocusScreen(it);
    }

    private static void reset(Item it) {
        sid = it.id;
        phase = IDLE;
        lenMin = Math.max(1, Prefs.i(Prefs.FOCUS_MIN, 25));
        total = left = lenMin * MIN;
    }

    @Override public String title() { return U.s(R.string.fo_title); }

    /**
     * The statics die with the process, which Android may kill while the app sits in the background
     * with a timer running. Keep the session in prefs, with the end as wall time (elapsedRealtime
     * restarts after a reboot), so opening focus on the same item again resumes or finishes it.
     */
    private static void persist() {
        boolean live = phase == RUN || phase == PAUSE || phase == BREAK;
        Prefs.put(SAVED, live ? sid + "," + phase + "," + (System.currentTimeMillis() + remaining()) + "," + left + "," + total + "," + lenMin : "");
    }

    private static void restore() {
        String[] p = Prefs.s(SAVED, "").split(",");
        if (p.length != 6) return;
        try {
            long end = Long.parseLong(p[2]);
            left = Long.parseLong(p[3]);
            total = Long.parseLong(p[4]);
            lenMin = Integer.parseInt(p[5]);
            endAt = now() + Math.max(0, Math.min(total, end - System.currentTimeMillis()));
            phase = Integer.parseInt(p[1]);
            sid = Long.parseLong(p[0]);
        } catch (NumberFormatException e) { phase = IDLE; sid = 0; }
    }

    private static long now() { return SystemClock.elapsedRealtime(); }

    private static long remaining() {
        return phase == RUN || phase == BREAK ? Math.max(0, endAt - now()) : left;
    }

    // ---- page -------------------------------------------------------------------------

    @Override public View build() {
        h.removeCallbacks(tick);
        persist(); // every phase change redraws the page
        LinearLayout col = U.v();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        U.pad(col, 24, 4, 24, 40);

        boolean brk = phase == BREAK || phase == BREAK_OVER;
        int color = brk ? T.teal : T.accent;
        int status = phase == RUN ? R.string.fo_running : phase == PAUSE ? R.string.fo_paused
                : brk ? R.string.fo_break : phase == DONE ? R.string.fo_done_q : R.string.fo_ready;
        TextView label = U.label(U.s(status));
        label.setTextColor(phase == RUN ? T.accent : brk ? T.teal : T.muted);
        label.setGravity(Gravity.CENTER);
        col.addView(label, U.lp(U.WC, U.WC, 0, 12, 0, 14));

        col.addView(dial(color));

        if (phase == DONE) doneCard(col);
        else if (phase == BREAK_OVER) breakOver(col);
        else {
            if (phase == IDLE) lengthChips(col);
            controls(col);
        }
        if (phase != DONE) taskBlock(col);

        if (phase == RUN || phase == BREAK) {
            keepOn(true);
            h.post(tick); // never finish inside build(): finishing saves and would redraw mid-render
        }
        if (celebrateNext && ring != null) {
            celebrateNext = false;
            final View r = ring;
            r.post(new Runnable() { @Override public void run() { a.celebrate(r); } });
        }
        return U.scroll(col);
    }

    /** The big ring with the time inside. Width follows the screen, up to 280dp. */
    private View dial(int color) {
        int screen = (int) (U.ctx.getResources().getDisplayMetrics().widthPixels / U.density);
        int size = Math.max(180, Math.min(280, screen - 96));
        FrameLayout f = new FrameLayout(U.ctx);
        if (ring == null || ringColor != color) {
            ring = new Ring(U.ctx, color).stroke(7);
            ringColor = color;
        } else if (ring.getParent() != null) ((ViewGroup) ring.getParent()).removeView(ring);
        ring.set(total == 0 ? 0 : remaining() / (float) total);
        f.addView(ring, new FrameLayout.LayoutParams(U.MP, U.MP));
        LinearLayout mid = U.v();
        mid.setGravity(Gravity.CENTER);
        timeView = U.tv(clock(remaining()), 0, T.text);
        // dp, not sp: at a large font scale "25:00" in sp no longer fits the fixed ring and wraps
        timeView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, (size >= 240 ? 56 : 46) * (total >= 60 * MIN ? 0.8f : 1f));
        timeView.setMaxLines(1);
        timeView.setGravity(Gravity.CENTER);
        timeView.setTypeface(Build.VERSION.SDK_INT >= 16 ? Typeface.create("sans-serif-light", Typeface.NORMAL) : U.regular);
        if (Build.VERSION.SDK_INT >= 21) tabular(timeView);
        mid.addView(timeView);
        endsView = U.tv("", T.SMALL, T.muted);
        endsView.setGravity(Gravity.CENTER);
        mid.addView(endsView);
        endsLine();
        f.addView(mid, new FrameLayout.LayoutParams(U.MP, U.MP, Gravity.CENTER));
        f.setContentDescription(clock(remaining()));
        LinearLayout.LayoutParams lp = U.lp(U.dp(size), U.dp(size), 0, 0, 0, 18);
        f.setLayoutParams(lp);
        return f;
    }

    /** Digits of equal width, so the clock does not wobble every second. */
    @TargetApi(21)
    private static void tabular(TextView t) { t.setFontFeatureSettings("tnum"); }

    private void endsLine() {
        if (endsView == null) return;
        if (phase == RUN) {
            endsView.setText(U.s(R.string.fo_ends, Fmt.time(System.currentTimeMillis() + remaining())));
            endsView.setVisibility(View.VISIBLE);
        } else if (phase == IDLE || phase == PAUSE) {
            endsView.setText(Fmt.minutes((int) Math.round(total / (double) MIN)));
            endsView.setVisibility(View.VISIBLE);
        } else endsView.setVisibility(View.GONE);
    }

    private static String clock(long ms) {
        long s = (ms + 999) / 1000;
        long hh = s / 3600, mm = (s / 60) % 60, ss = s % 60;
        String t = (mm < 10 && hh > 0 ? "0" : "") + mm + ":" + (ss < 10 ? "0" : "") + ss;
        return hh > 0 ? hh + ":" + t : t;
    }

    private void lengthChips(LinearLayout col) {
        LinearLayout r = U.h();
        r.setGravity(Gravity.CENTER);
        for (final int m : LENGTHS) {
            TextView c = U.chip(Fmt.minutes(m), m == lenMin, new Runnable() {
                @Override public void run() {
                    lenMin = m;
                    Prefs.put(Prefs.FOCUS_MIN, m);
                    total = left = m * MIN;
                    refresh();
                }
            });
            c.setSelected(m == lenMin); // TalkBack says which length is set
            r.addView(c, U.lp(U.WC, U.WC, 4, 0, 4, 0));
        }
        r.setContentDescription(U.s(R.string.fo_length));
        col.addView(r, U.lp(U.WC, U.WC, 0, 0, 0, 18));
    }

    private void controls(LinearLayout col) {
        LinearLayout r = U.h();
        r.setGravity(Gravity.CENTER);
        boolean running = phase == RUN, brk = phase == BREAK;
        // left: +5 minutes (not during a break, not before starting)
        FrameLayout l = new FrameLayout(U.ctx);
        if (running || phase == PAUSE) {
            l.addView(U.button(U.s(R.string.fo_plus5), 1, new Runnable() { @Override public void run() { plus5(); } }),
                    U.flp(U.WC, U.WC, Gravity.CENTER));
        }
        r.addView(l, U.weight(1));
        // center: the big play / pause button
        ImageView big = new ImageView(U.ctx);
        boolean showPause = running;
        big.setImageDrawable(Icons.get(brk ? Icons.NEXT : showPause ? Icons.PAUSE : Icons.PLAY, T.onAccent, 2.4f));
        U.pad(big, 22);
        U.bg(big, U.oval(brk ? T.teal : T.accent));
        U.elevate(big, 4);
        big.setContentDescription(U.s(brk ? R.string.fo_skip_break : showPause ? R.string.fo_pause
                : phase == PAUSE ? R.string.fo_resume : R.string.fo_start));
        U.tap(big, 38, new Runnable() {
            @Override public void run() {
                if (phase == BREAK) skipBreak();
                else if (phase == RUN) pause();
                else go();
            }
        });
        r.addView(big, U.lp(U.dp(76), U.dp(76)));
        // right: stop
        FrameLayout rt = new FrameLayout(U.ctx);
        if (running || phase == PAUSE) {
            ImageView stop = U.iconBtn(STOP, T.text, U.s(R.string.fo_stop), new Runnable() {
                @Override public void run() { confirmStop(); }
            });
            U.bg(stop, U.press(U.oval(T.surface2), 26));
            rt.addView(stop, U.flp(U.dp(52), U.dp(52), Gravity.CENTER));
        }
        r.addView(rt, U.weight(1));
        col.addView(r, U.lp(U.MP, U.WC, 0, 0, 0, 8));
        if (brk) {
            TextView b = U.tv(U.s(R.string.fo_break_body), T.SMALL, T.muted);
            b.setGravity(Gravity.CENTER);
            col.addView(b, U.lp(U.WC, U.WC, 0, 8, 0, 0));
        }
    }

    private void taskBlock(LinearLayout col) {
        col.addView(U.space(22));
        TextView t = U.title(it.title, T.H2);
        t.setGravity(Gravity.CENTER);
        U.ell(t, 3);
        col.addView(t);
        Item g = st.goalOf(it);
        if (g != null) {
            TextView gt = U.tv("↳ " + g.title, T.SMALL, T.muted);
            gt.setGravity(Gravity.CENTER);
            U.ell(gt, 2);
            col.addView(gt, U.lp(U.WC, U.WC, 0, 6, 0, 0));
        }
        String why = g != null && g.why.trim().length() > 0 ? g.why.trim() : it.why.trim();
        if (why.length() > 0) {
            TextView w = U.tv("“" + why + "”", T.BODY, T.text);
            w.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
            w.setGravity(Gravity.CENTER);
            U.ell(w, 4);
            w.setContentDescription(U.s(R.string.fo_why) + ": " + why);
            col.addView(w, U.lp(U.WC, U.WC, 8, 14, 8, 0));
        }
        if (it.spent > 0) {
            TextView s = U.tv(U.s(R.string.fo_spent, Fmt.minutes(it.spent)), T.SMALL, T.faint);
            s.setGravity(Gravity.CENTER);
            col.addView(s, U.lp(U.WC, U.WC, 0, 16, 0, 0));
        }
        if ((phase == IDLE || phase == RUN) && Prefs.tips()) {
            TextView tip = U.tv(U.s(R.string.fo_tip), T.SMALL, T.faint);
            tip.setGravity(Gravity.CENTER);
            col.addView(tip, U.lp(U.WC, U.WC, 0, 10, 0, 0));
        }
    }

    private void doneCard(LinearLayout col) {
        LinearLayout c = U.card();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        U.pad(c, 18, 18, 18, 18);
        TextView t = U.title(it.title, T.H3);
        t.setGravity(Gravity.CENTER);
        U.ell(t, 2);
        c.addView(t);
        TextView b = U.tv(U.s(R.string.fo_session_done, Fmt.minutes(Math.max(1, savedMin))), T.SMALL, T.muted);
        b.setGravity(Gravity.CENTER);
        c.addView(b, U.lp(U.WC, U.WC, 0, 4, 0, 14));
        final boolean already = it.kind == Item.HABIT ? st.doneToday(it) : it.status != Item.OPEN;
        if (!already) {
            final View[] from = new View[1];
            TextView done = U.button(U.s(R.string.fo_mark_done), 0, new Runnable() {
                @Override public void run() {
                    phase = IDLE;
                    a.toggleDone(it, from[0]);
                    a.pop();
                }
            });
            from[0] = done;
            c.addView(done, U.lp(U.MP, U.WC, 0, 0, 0, 8));
        }
        c.addView(U.button(U.s(R.string.fo_keep), already ? 0 : 1, new Runnable() {
            @Override public void run() { total = left = lenMin * MIN; go(); }
        }), U.lp(U.MP, U.WC, 0, 0, 0, 8));
        c.addView(U.button(U.s(R.string.fo_break5), 2, new Runnable() {
            @Override public void run() { startBreak(); }
        }), U.lp(U.MP, U.WC));
        col.addView(c, U.lp(U.MP, U.WC, 0, 4, 0, 0));
    }

    private void breakOver(LinearLayout col) {
        TextView m = U.tv(U.s(R.string.fo_break_over), T.BODY, T.text);
        m.setGravity(Gravity.CENTER);
        col.addView(m, U.lp(U.WC, U.WC, 0, 0, 0, 14));
        col.addView(U.button(U.s(R.string.fo_start), 0, new Runnable() {
            @Override public void run() { total = left = lenMin * MIN; go(); }
        }), U.lp(U.WC, U.WC));
    }

    // ---- timer --------------------------------------------------------------------------

    private void update() {
        long r = remaining();
        if (timeView != null) {
            String c = clock(r);
            timeView.setText(c);
            timeView.setContentDescription(c);
        }
        if (ring != null && total > 0) ring.set(r / (float) total);
        if (phase != RUN && phase != BREAK) return;
        if (r <= 0) { finish(); return; }
        // wake just after the next whole second
        h.postDelayed(tick, Math.max(50, r % 1000 + 20));
    }

    /** Starts or resumes the countdown. Not named run(): inside a Runnable that would call itself. */
    private void go() {
        endAt = now() + left;
        phase = RUN;
        keepOn(true);
        refresh();
    }

    private void pause() {
        left = remaining();
        phase = PAUSE;
        h.removeCallbacks(tick);
        keepOn(false);
        refresh();
    }

    private void plus5() {
        if (phase == RUN) endAt += 5 * MIN; else left += 5 * MIN;
        total += 5 * MIN;
        refresh();
    }

    private void startBreak() {
        total = 5 * MIN;
        endAt = now() + total;
        phase = BREAK;
        keepOn(true);
        refresh();
    }

    private void skipBreak() {
        h.removeCallbacks(tick);
        keepOn(false);
        phase = BREAK_OVER;
        total = left = lenMin * MIN;
        refresh();
    }

    private void finish() {
        h.removeCallbacks(tick);
        keepOn(false);
        buzz(a);
        if (phase == BREAK) {
            phase = BREAK_OVER;
            total = left = lenMin * MIN;
            refresh();
            return;
        }
        phase = DONE;
        savedMin = (int) Math.round(total / (double) MIN);
        left = 0;
        celebrateNext = true;
        addSpent(savedMin); // st.changed() redraws this page in its DONE state
    }

    private int focusedMin() { return (int) ((total - remaining()) / MIN); }

    private void confirmStop() {
        int shown = focusedMin();
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.fo_stop_q), T.H2), U.lp(U.MP, U.WC, 4, 4, 4, 14));
        s.add(U.button(shown >= 1 ? U.s(R.string.fo_stop_save, Fmt.minutes(shown)) : U.s(R.string.fo_stop), 0, new Runnable() {
            @Override public void run() {
                if (!s.isOpen()) return; // a double tap would pop the page under this one and save twice
                s.dismiss();
                // the timer may have run out (and saved its minutes) while this sheet was up
                if (phase != RUN && phase != PAUSE) return;
                int min = focusedMin(); // the timer kept running while the sheet was open
                h.removeCallbacks(tick);
                keepOn(false);
                phase = IDLE;
                persist();
                a.pop();
                if (min >= 1) {
                    addSpent(min);
                    a.snack(U.s(R.string.fo_saved, Fmt.minutes(min)), null, null);
                }
            }
        }), U.lp(U.MP, U.WC, 0, 0, 0, 8));
        s.add(U.button(U.s(R.string.fo_continue), 1, new Runnable() {
            @Override public void run() { s.dismiss(); }
        }), U.lp(U.MP, U.WC));
    }

    /** Adds focused minutes to the item and to today's tally, then saves. */
    private void addSpent(int min) {
        if (min <= 0) return;
        it.spent += min;
        st.touch(it);
        record(st, min);
        st.changed();
    }

    // ---- per-day tally ---------------------------------------------------------------------

    private static void record(Store st, int min) {
        try {
            String k = META + Dates.ymd(Dates.now());
            st.meta.put(k, st.meta.optInt(k) + min);
            // keep about two months; older days are not shown anywhere
            long cut = Dates.addDays(Dates.today(), -62);
            List<String> old = new ArrayList<String>();
            Iterator<String> keys = st.meta.keys();
            while (keys.hasNext()) {
                String x = keys.next();
                if (x.startsWith(META) && x.length() == META.length() + 10) {
                    long d = Dates.parseYmd(x.substring(META.length()));
                    if (d != 0 && d < cut) old.add(x);
                }
            }
            for (String x : old) st.meta.remove(x);
        } catch (Exception ignored) {
        }
    }

    /** Focus minutes recorded on a day (any time of that day). */
    public static int minutesOn(Store st, long day) {
        JSONObject m = st.meta;
        return m == null ? 0 : m.optInt(META + Dates.ymd(day));
    }

    // ---- lifecycle -------------------------------------------------------------------------

    @Override public boolean onBack() {
        if (phase == RUN || (phase == PAUSE && focusedMin() >= 1)) { confirmStop(); return true; }
        h.removeCallbacks(tick);
        keepOn(false);
        phase = IDLE;
        persist();
        return false;
    }

    @Override public void onShow() { keepOn(phase == RUN || phase == BREAK); }

    @Override public void onHide() {
        h.removeCallbacks(tick);
        keepOn(false);
    }

    private void keepOn(boolean on) {
        if (a == null) return;
        if (on) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** Two short pulses. Quietly does nothing without a vibrator. */
    private static void buzz(Context c) {
        try {
            Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            long[] p = {0, 160, 120, 160};
            if (Build.VERSION.SDK_INT >= 26) buzz26(v, p);
            else buzzOld(v, p);
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private static void buzzOld(Vibrator v, long[] p) { v.vibrate(p, -1); }

    @TargetApi(26)
    private static void buzz26(Vibrator v, long[] p) { v.vibrate(VibrationEffect.createWaveform(p, -1)); }
}
