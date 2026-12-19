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
        U.ell(t, 3); // a very long title must not grow the bar over the page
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
            // Deeper brass on the light bar of the dark theme: the usual brass-deep is too faint there to read.
            TextView b = U.tv(action, T.SMALL, T.dark ? 0xFF7A5A14 : 0xFFE0B04A);
            b.setTypeface(U.medium);
            b.setAllCaps(true);
            b.setGravity(Gravity.CENTER);
            U.pad(b, 12, 12, 12, 12);
            b.setMinHeight(U.dp(48));
            b.setMinWidth(U.dp(48));
            U.tap(b, 10, new Runnable() {
                @Override public void run() {
                    if (current != bar) return; // already fading out: a second tap must not undo twice
                    if (onAction != null) onAction.run();
                    hide.run();
                }
            });
            bar.addView(b);
        }
        int room = host.getWidth() - host.getPaddingLeft() - host.getPaddingRight();
        int w = Math.min(room > 0 ? room - U.dp(24) : U.MP, U.dp(560));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, U.WC, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = bottomPx + U.dp(12);
        host.addView(bar, lp);
        U.enter(bar, 0);
        U.say(bar, text);
        bar.postDelayed(hide, timeout(action != null ? 5000 : 2600, action != null));
    }

    /** People who need more time (Android 10+ accessibility setting) get the time they asked for. */
    private static int timeout(int ms, boolean controls) {
        if (android.os.Build.VERSION.SDK_INT < 29) return ms;
        try {
            android.view.accessibility.AccessibilityManager am = (android.view.accessibility.AccessibilityManager)
                    U.ctx.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE);
            return am == null ? ms : recommended(am, ms, controls);
        } catch (Throwable t) { return ms; }
    }

    @android.annotation.TargetApi(29)
    private static int recommended(android.view.accessibility.AccessibilityManager am, int ms, boolean controls) {
        return am.getRecommendedTimeoutMillis(ms, android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT
                | (controls ? android.view.accessibility.AccessibilityManager.FLAG_CONTENT_CONTROLS : 0));
    }
}
