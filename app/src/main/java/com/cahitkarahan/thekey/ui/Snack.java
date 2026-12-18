package com.cahitkarahan.thekey.ui;

import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One-line message with an optional action (usually Undo). */
public final class Snack {
    private Snack() {}

    private static LinearLayout current;

    public static void show(final FrameLayout host, String text, String action, final Runnable onAction, int bottomPx) {
        if (current != null) host.removeView(current);
        final LinearLayout bar = U.h();
        current = bar;
        U.bg(bar, U.round(T.dark ? 0xFFECE7DD : 0xFF1D1B17, 14, 0));
        U.pad(bar, 16, 4, 6, 4);
        U.elevate(bar, 8);
        bar.setMinimumHeight(U.dp(48));
        TextView t = U.tv(text, T.SMALL, T.dark ? 0xFF14110A : 0xFFF6F1E7);
        bar.addView(t, U.weight(1));
        final Runnable hide = new Runnable() {
            @Override public void run() {
                if (bar.getParent() == null) return;
                bar.animate().alpha(0f).setDuration(150).start();
                bar.postDelayed(new Runnable() { @Override public void run() { host.removeView(bar); } }, 160);
                if (current == bar) current = null;
            }
        };
        if (action != null) {
            TextView b = U.tv(action, T.SMALL, T.dark ? T.accentDeep : 0xFFE0B04A);
            b.setTypeface(U.medium);
            b.setAllCaps(true);
            b.setGravity(Gravity.CENTER);
            U.pad(b, 12, 12, 12, 12);
            U.tap(b, 10, new Runnable() {
                @Override public void run() { if (onAction != null) onAction.run(); hide.run(); }
            });
            bar.addView(b);
        }
        int w = Math.min(host.getWidth() > 0 ? host.getWidth() - U.dp(24) : U.MP, U.dp(560));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, U.WC, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = bottomPx + U.dp(12);
        host.addView(bar, lp);
        U.enter(bar, 0);
        bar.postDelayed(hide, action != null ? 5000 : 2600);
    }
}
