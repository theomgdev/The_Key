package com.cahitkarahan.thekey.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Circular progress with an optional centered label. */
public final class Ring extends View {
    private float value, shown;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG), bar = new Paint(Paint.ANTI_ALIAS_FLAG),
            txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private String label;
    private float strokeDp = 4;

    public Ring(Context c, int color) {
        super(c);
        track.setStyle(Paint.Style.STROKE);
        bar.setStyle(Paint.Style.STROKE);
        bar.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(T.line);
        bar.setColor(color);
        txt.setColor(T.text);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTypeface(U.medium);
    }

    public Ring stroke(float dp) { strokeDp = dp; return this; }

    public Ring label(String s) { label = s; invalidate(); return this; }

    public Ring set(float v) {
        value = Math.max(0, Math.min(1, v));
        if (!U.Anim.on) shown = value;
        invalidate();
        return this;
    }

    @Override protected void onDraw(Canvas c) {
        float sw = U.dp(strokeDp);
        track.setStrokeWidth(sw);
        bar.setStrokeWidth(sw);
        r.set(sw / 2, sw / 2, getWidth() - sw / 2, getHeight() - sw / 2);
        c.drawArc(r, 0, 360, false, track);
        if (shown > 0.001f) c.drawArc(r, -90, 360 * shown, false, bar);
        if (label != null) {
            txt.setTextSize(getHeight() * 0.28f);
            c.drawText(label, getWidth() / 2f, getHeight() / 2f - (txt.descent() + txt.ascent()) / 2, txt);
        }
        if (Math.abs(shown - value) > 0.002f) {
            shown += (value - shown) * 0.18f;
            postInvalidateDelayed(16);
        } else shown = value;
    }
}
