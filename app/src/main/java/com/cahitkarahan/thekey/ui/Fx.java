package com.cahitkarahan.thekey.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Rewards;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.sys.Sound;
import com.cahitkarahan.thekey.ui.screens.TrophyScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The reward moments: "+10" rising from what you finished, a short banner for an achievement,
 * a door opening when a level is reached, and a light confetti for the big ones. Every one is brief,
 * passes on its own, and follows the animation, celebration and sound settings.
 */
public final class Fx {
    private Fx() {}

    /** Icon per achievement metric (Rewards.METRIC). */
    public static String icon(int k) {
        String m = Rewards.METRIC[k];
        String[][] map = {{"tasks", Icons.CHECK}, {"keys", Icons.KEY}, {"whys", Icons.WHY}, {"whos", Icons.USER}, {"ifs", Icons.LINK},
            {"plans", Icons.MOON}, {"notes", Icons.COMPASS}, {"reviews", Icons.CAL}, {"focus", Icons.TIMER}, {"streak", Icons.FIRE},
            {"comeback", Icons.REPEAT}, {"days", Icons.LEAF}, {"week", Icons.SUN}, {"sweep", Icons.STAR}, {"half", Icons.TARGET},
            {"goals", Icons.MOUNTAIN}, {"horizons", Icons.FLAG}, {"areas", Icons.GRID}, {"measured", Icons.REVIEW},
            {"obstacles", Icons.EYE}, {"fresh", Icons.SPARK}};
        for (String[] e : map) if (e[0].equals(m)) return e[1];
        return Icons.TROPHY;
    }

    public static int tierColor(int k) {
        int t = Rewards.TIER[k];
        return t == 0 ? T.accentDeep : t == 1 ? T.accent : t == 2 ? T.teal : T.violet;
    }

    /** "Door 7" with its title. */
    public static String door(int level) { return Txt.s("rw_door", level); }

    public static String rank(int level) { return Txt.arr("rw_ranks")[Rewards.rank(level)]; }

    /** A round badge for an achievement: tinted when earned, quiet with a lock when not. */
    public static View badge(int k, boolean earned, float sizeDp) {
        FrameLayout f = new FrameLayout(U.ctx);
        int col = tierColor(k);
        U.bg(f, earned ? U.round(T.a(col, T.dark ? 46 : 38), sizeDp / 2, T.a(col, 150)) : U.round(T.surface2, sizeDp / 2, T.line));
        ImageView i = new ImageView(U.ctx);
        i.setImageDrawable(Icons.get(icon(k), earned ? col : T.faint, earned ? 2.1f : 1.7f));
        int p = U.dp(sizeDp * 0.24f);
        i.setPadding(p, p, p, p);
        f.addView(i, new FrameLayout.LayoutParams(U.MP, U.MP));
        if (!earned) {
            ImageView l = new ImageView(U.ctx);
            l.setImageDrawable(Icons.get(Icons.LOCK, T.faint, 2.4f));
            U.bg(l, U.oval(T.surface));
            U.pad(l, 3);
            int s = U.dp(Math.max(16, sizeDp * 0.36f));
            f.addView(l, new FrameLayout.LayoutParams(s, s, Gravity.BOTTOM | Gravity.END));
        }
        f.setLayoutParams(new LinearLayout.LayoutParams(U.dp(sizeDp), U.dp(sizeDp)));
        return f;
    }

    // ---- what a store change earned -------------------------------------------------------

    /** Shows what a sync returned. at = where the tap was, in overlay coordinates (or null). */
    public static void show(final MainActivity a, List<Rewards.Event> ev, float[] at) {
        if (ev.isEmpty()) return;
        if (!Prefs.rewards()) { // rewards off: only the tick of something done, if sounds are on
            for (Rewards.Event e : ev) if (e.kind == Rewards.E_POINTS) { Sound.play(a, Sound.TICK); break; }
            return;
        }
        int pts = 0, level = 0;
        boolean sweep = false;
        final List<Integer> achs = new ArrayList<Integer>();
        for (Rewards.Event e : ev) {
            if (e.kind == Rewards.E_POINTS) pts += e.value;
            else if (e.kind == Rewards.E_LEVEL) level = e.value;
            else if (e.kind == Rewards.E_ACH) achs.add(e.value);
            else if (e.kind == Rewards.E_SWEEP) sweep = true;
        }
        if (pts > 0) floatPoints(a.overlay, pts, at != null ? at
                : new float[]{a.overlay.getWidth() / 2f, a.overlay.getHeight() * 0.72f});
        // One sound per moment: a door rises (played by its sheet), a sweep or an achievement chimes, a step ticks.
        if (level == 0) Sound.play(a, sweep || !achs.isEmpty() || pts >= Rewards.P_TASK + Rewards.P_KEY ? Sound.CHIME : Sound.TICK);
        // The clean sweep shows at the top, so the Undo message at the bottom stays.
        if (sweep) { achs.add(0, -1); if (level == 0) confetti(a.overlay); }
        if (level > 0) {
            final int lv = level;
            a.overlay.postDelayed(new Runnable() { @Override public void run() { levelUp(a, lv); } }, 450);
        }
        if (!achs.isEmpty()) {
            a.overlay.postDelayed(new Runnable() { @Override public void run() { banner(a, achs, 0); } }, level > 0 ? 300 : 650);
        }
    }

    private static void floatPoints(final FrameLayout host, int pts, float[] at) {
        TextView t = U.tv("+" + pts, T.H3, T.accent);
        t.setTypeface(U.bold);
        U.say(host, U.plural(R.plurals.rw_points_n, pts));
        if (!U.Anim.on || host.getWidth() == 0) return;
        t.setShadowLayer(U.dp(3), 0, 0, T.a(T.bg, 200));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(U.WC, U.WC);
        host.addView(t, lp);
        t.measure(0, 0);
        t.setX(at[0] - t.getMeasuredWidth() / 2f);
        t.setY(at[1] - U.dp(28));
        final TextView v = t;
        t.animate().translationYBy(-U.dp(42)).alpha(0f).setStartDelay(220).setDuration(900)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        t.postDelayed(new Runnable() { @Override public void run() { host.removeView(v); } }, 1250);
    }

    /** One achievement at a time slides down from the top; a tap opens the trophy room. */
    private static void banner(final MainActivity a, final List<Integer> achs, final int idx) {
        if (idx >= achs.size() || a.isFinishing()) return;
        final FrameLayout host = a.overlay;
        final LinearLayout b = U.h();
        U.bg(b, U.round(T.surface2, 18, T.a(T.accent, 150)));
        U.elevate(b, 10);
        U.pad(b, 12, 10, 16, 10);
        int k = achs.get(idx);
        if (k < 0) {
            ImageView star = U.icon(Icons.STAR, T.accent, 40);
            U.bg(star, U.oval(T.a(T.accent, 40)));
            U.pad(star, 9);
            b.addView(star);
        } else b.addView(badge(k, true, 40));
        LinearLayout t = U.v();
        TextView l = U.tv(Txt.s(k < 0 ? "rw_today" : "rw_unlocked"), T.TINY, T.accent);
        l.setTypeface(U.medium);
        l.setAllCaps(true);
        t.addView(l);
        TextView n = U.title(k < 0 ? Txt.s("rw_sweep") : Txt.arr("rw_ach_names")[k], T.BODY);
        U.ell(n, 2);
        t.addView(n);
        b.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        final boolean last = idx == achs.size() - 1 || idx == 2;
        if (idx == 2 && achs.size() > 3) b.addView(U.badge("+" + (achs.size() - 3), T.accent));
        b.setContentDescription(l.getText() + ": " + n.getText());
        final Runnable hide = new Runnable() {
            @Override public void run() {
                if (b.getParent() == null) return;
                b.animate().alpha(0f).translationY(-U.dp(20)).setDuration(180).start();
                b.postDelayed(new Runnable() {
                    @Override public void run() {
                        host.removeView(b);
                        if (!last) banner(a, achs, idx + 1);
                    }
                }, 200);
            }
        };
        U.tap(b, 18, new Runnable() {
            @Override public void run() { host.removeView(b); a.push(new TrophyScreen()); }
        });
        int room = host.getWidth() - host.getPaddingLeft() - host.getPaddingRight();
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.min(room > 0 ? room - U.dp(24) : U.MP, U.dp(480)),
                U.WC, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = a.insetTop() + U.dp(10);
        host.addView(b, lp);
        if (U.Anim.on) {
            b.setAlpha(0f);
            b.setTranslationY(-U.dp(24));
            b.animate().alpha(1f).translationY(0).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
        }
        U.say(b, b.getContentDescription());
        b.postDelayed(hide, 3400);
    }

    /** A new door: the key turns, the door title shows, a little confetti. */
    public static void levelUp(final MainActivity a, int level) {
        if (a.isFinishing()) return;
        final Sheet s = a.sheet();
        s.body.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout disc = new FrameLayout(U.ctx);
        U.bg(disc, U.oval(T.a(T.accent, T.dark ? 40 : 34)));
        ImageView key = new ImageView(U.ctx);
        key.setImageDrawable(Icons.get(Icons.KEY, T.accent, 2.2f));
        U.pad(key, 18);
        disc.addView(key, new FrameLayout.LayoutParams(U.MP, U.MP));
        s.add(disc, U.lp(U.dp(92), U.dp(92), 0, 8, 0, 10));
        if (U.Anim.on) {
            key.setRotation(-90);
            key.animate().rotation(0).setStartDelay(150).setDuration(700)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
        }
        TextView t = U.title(Txt.s("rw_door_open", level), T.H1);
        t.setGravity(Gravity.CENTER);
        s.add(t);
        TextView r = U.tv(rank(level), T.BODY, T.accent);
        r.setTypeface(U.medium);
        r.setGravity(Gravity.CENTER);
        s.add(r, U.lp(U.MP, U.WC, 0, 4, 0, 0));
        String[] lines = Txt.arr("rw_door_lines");
        TextView q = U.tv(lines[level % lines.length], T.SMALL, T.muted);
        q.setGravity(Gravity.CENTER);
        s.add(q, U.lp(U.MP, U.WC, 8, 12, 8, 16));
        LinearLayout row = U.h();
        row.addView(U.button(Txt.s("rw_see"), 1, new Runnable() {
            @Override public void run() { s.dismiss(); a.push(new TrophyScreen()); }
        }), U.weight(1));
        row.addView(U.space(0), U.lp(U.dp(10), 1));
        row.addView(U.button(Txt.s("rw_onward"), 0, new Runnable() { @Override public void run() { s.dismiss(); } }), U.weight(1));
        s.add(row, U.lp(U.MP, U.WC));
        U.say(t, t.getText() + ". " + r.getText());
        Sound.play(a, Sound.RISE);
        confetti(a.overlay);
    }

    // ---- confetti --------------------------------------------------------------------------

    /** Light confetti falling from the top for a second and a half. */
    public static void confetti(FrameLayout host) {
        if (!U.Anim.on || !Prefs.celebrate()) return;
        host.addView(new Confetti(host.getContext()), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    static final class Confetti extends View {
        private static final int N = 46;
        private final float[] x = new float[N], y = new float[N], vx = new float[N], vy = new float[N], rot = new float[N], vr = new float[N];
        private final int[] col = new int[N];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long start;
        private boolean placed;

        Confetti(Context c) {
            super(c);
            setClickable(false);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth();
            if (!placed && w > 0) {
                placed = true;
                start = System.currentTimeMillis();
                Random r = new Random();
                int[] palette = {T.accent, T.teal, T.text, T.sky, T.accentDeep, T.coral};
                for (int i = 0; i < N; i++) {
                    x[i] = r.nextFloat() * w;
                    y[i] = -U.dp(10 + r.nextFloat() * 120);
                    vx[i] = U.dp(r.nextFloat() * 1.6f - 0.8f);
                    vy[i] = U.dp(2.2f + r.nextFloat() * 2.4f);
                    rot[i] = r.nextFloat() * 180;
                    vr[i] = r.nextFloat() * 10 - 5;
                    col[i] = palette[i % palette.length];
                }
            }
            long t = System.currentTimeMillis() - start;
            float life = 1f - Math.max(0, t - 900) / 700f;
            if (life <= 0) {
                post(new Runnable() { @Override public void run() { if (getParent() != null) ((ViewGroup) getParent()).removeView(Confetti.this); } });
                return;
            }
            float pw = U.dp(4), ph = U.dp(8);
            for (int i = 0; i < N; i++) {
                x[i] += vx[i] + (float) Math.sin((t + i * 90) / 260.0) * U.dp(0.6f);
                y[i] += vy[i];
                rot[i] += vr[i];
                p.setColor(T.a(col[i], (int) (230 * life)));
                c.save();
                c.rotate(rot[i], x[i], y[i]);
                c.drawRect(x[i] - pw / 2, y[i] - ph / 2, x[i] + pw / 2, y[i] + ph / 2, p);
                c.restore();
            }
            postInvalidateDelayed(16);
        }
    }

    /** A slim rounded progress bar (0..1). */
    public static android.widget.ProgressBar bar(float v) {
        android.widget.ProgressBar p = new android.widget.ProgressBar(U.ctx, null, android.R.attr.progressBarStyleHorizontal);
        p.setMax(1000);
        p.setProgress(Math.round(Math.max(0, Math.min(1, v)) * 1000));
        android.graphics.drawable.ClipDrawable clip = new android.graphics.drawable.ClipDrawable(U.round(T.accent, 4, 0), Gravity.START,
                android.graphics.drawable.ClipDrawable.HORIZONTAL);
        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{U.round(T.line, 4, 0), clip});
        ld.setId(0, android.R.id.background);
        ld.setId(1, android.R.id.progress);
        p.setProgressDrawable(ld);
        return p;
    }
}
