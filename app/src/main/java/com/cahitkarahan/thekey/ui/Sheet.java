package com.cahitkarahan.thekey.ui;

import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Bottom sheet drawn in the activity's overlay layer. Works the same from API 14 to 36. */
public final class Sheet {
    public interface OnClose { void closed(); }

    public final FrameLayout root;
    public final LinearLayout panel, body;
    public final ScrollView scroll;
    public OnClose onClose;
    private final FrameLayout host;
    private boolean closing;

    private Sheet(FrameLayout host) {
        this.host = host;
        // While the close animation runs, the sheet swallows every touch so a second tap on a
        // button (Delete, Replace, a menu action) can't run its action twice.
        root = new FrameLayout(U.ctx) {
            @Override public boolean onInterceptTouchEvent(MotionEvent e) { return closing || super.onInterceptTouchEvent(e); }
            @Override public boolean onTouchEvent(MotionEvent e) { return closing || super.onTouchEvent(e); }
        };
        View scrim = new View(U.ctx);
        scrim.setBackgroundColor(T.scrim);
        scrim.setContentDescription(U.s(com.cahitkarahan.thekey.R.string.close));
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dismiss(); }
        });
        root.addView(scrim, new FrameLayout.LayoutParams(U.MP, U.MP));

        panel = U.v();
        U.bg(panel, topRound());
        panel.setClickable(true);
        U.elevate(panel, 16);
        View grip = new View(U.ctx);
        U.bg(grip, U.round(T.line, 3, 0));
        LinearLayout.LayoutParams gp = U.lp(U.dp(36), U.dp(5));
        gp.gravity = Gravity.CENTER_HORIZONTAL;
        gp.setMargins(0, U.dp(10), 0, U.dp(4));
        panel.addView(grip, gp);
        body = U.v();
        U.pad(body, 20, 6, 20, 24);
        scroll = U.scroll(body);
        panel.addView(scroll, U.lp(U.MP, U.WC));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width(), U.WC, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = U.dp(56);
        root.addView(panel, lp);
        dragToClose();
    }

    /** Full width on phones, a centred 600dp card on tablets and in landscape (inside any side insets). */
    @SuppressWarnings("deprecation")
    private int width() {
        int screenW = host.getWidth() > 0 ? host.getWidth() - host.getPaddingLeft() - host.getPaddingRight()
                : U.ctx instanceof android.app.Activity
                ? ((android.app.Activity) U.ctx).getWindowManager().getDefaultDisplay().getWidth()
                : U.ctx.getResources().getDisplayMetrics().widthPixels;
        return Math.min(screenW, U.dp(600));
    }

    /** After a rotation or a window resize, fit the open sheet to the new width. */
    public void fit() {
        ViewGroup.LayoutParams lp = panel.getLayoutParams();
        if (lp == null) return;
        lp.width = width();
        panel.setLayoutParams(lp);
    }

    private android.graphics.drawable.GradientDrawable topRound() {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(T.surface);
        float r = U.dp(24);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return g;
    }

    private void dragToClose() {
        panel.setOnTouchListener(new View.OnTouchListener() {
            float y0; boolean drag;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: y0 = e.getRawY(); drag = e.getY() < U.dp(32); return drag;
                    case MotionEvent.ACTION_MOVE:
                        if (drag) panel.setTranslationY(Math.max(0, e.getRawY() - y0));
                        return drag;
                    case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                        if (!drag) return false;
                        if (panel.getTranslationY() > panel.getHeight() / 4f) dismiss();
                        else panel.animate().translationY(0).setDuration(160).start();
                        return true;
                    default: return false;
                }
            }
        });
    }

    /** Opens a sheet over the overlay layer. */
    public static Sheet show(FrameLayout host) {
        Sheet s = new Sheet(host);
        host.addView(s.root, new FrameLayout.LayoutParams(U.MP, U.MP));
        if (U.Anim.on) {
            s.root.getChildAt(0).setAlpha(0f);
            s.root.getChildAt(0).animate().alpha(1f).setDuration(180).start();
            s.panel.setTranslationY(U.dp(400));
            s.panel.animate().translationY(0).setDuration(240)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
        }
        return s;
    }

    public Sheet add(View v) { body.addView(v); return this; }

    public Sheet add(View v, LinearLayout.LayoutParams lp) { body.addView(v, lp); return this; }

    public boolean isOpen() { return root.getParent() != null && !closing; }

    public void dismiss() {
        if (closing) return;
        closing = true;
        U.hideKeyboard(root);
        Runnable done = new Runnable() {
            @Override public void run() {
                host.removeView(root);
                if (onClose != null) onClose.closed();
            }
        };
        if (U.Anim.on && Build.VERSION.SDK_INT >= 16) {
            root.getChildAt(0).animate().alpha(0f).setDuration(160).start();
            panel.animate().translationY(panel.getHeight()).setDuration(180).withEndAction(done).start();
        } else done.run();
    }
}
