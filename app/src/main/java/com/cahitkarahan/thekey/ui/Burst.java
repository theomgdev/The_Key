package com.cahitkarahan.thekey.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.Random;

/** A short, quiet burst of brass sparks when something meaningful gets done. */
public final class Burst extends View {
    private static final int N = 22;
    private final float[] x = new float[N], y = new float[N], vx = new float[N], vy = new float[N];
    private final int[] col = new int[N];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long start;

    private Burst(Context c, float cx, float cy) {
        super(c);
        Random r = new Random();
        int[] palette = {T.accent, T.teal, T.text, T.accentDeep};
        for (int i = 0; i < N; i++) {
            x[i] = cx; y[i] = cy;
            double ang = r.nextDouble() * Math.PI * 2;
            float sp = U.dp(2 + r.nextFloat() * 5);
            vx[i] = (float) Math.cos(ang) * sp;
            vy[i] = (float) Math.sin(ang) * sp - U.dp(2);
            col[i] = palette[i % palette.length];
        }
        start = System.currentTimeMillis();
    }

    public static void at(FrameLayout host, View from) {
        if (!U.Anim.on) return;
        int[] a = new int[2], h = new int[2];
        from.getLocationInWindow(a);
        host.getLocationInWindow(h);
        // The burst is laid out inside the host's padding (insets), so measure from there.
        final Burst b = new Burst(host.getContext(), a[0] - h[0] - host.getPaddingLeft() + from.getWidth() / 2f,
                a[1] - h[1] - host.getPaddingTop() + from.getHeight() / 2f);
        host.addView(b, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    @Override protected void onDraw(Canvas c) {
        long t = System.currentTimeMillis() - start;
        float life = 1f - t / 700f;
        if (life <= 0) {
            post(new Runnable() { @Override public void run() { if (getParent() != null) ((ViewGroup) getParent()).removeView(Burst.this); } });
            return;
        }
        for (int i = 0; i < N; i++) {
            x[i] += vx[i]; y[i] += vy[i]; vy[i] += U.dp(0.25f); vx[i] *= 0.97f;
            p.setColor(T.a(col[i], (int) (255 * life)));
            c.drawCircle(x[i], y[i], U.dp(2.2f) * (0.5f + life / 2), p);
        }
        postInvalidateDelayed(16);
    }
}
