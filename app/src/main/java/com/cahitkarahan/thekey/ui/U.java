package com.cahitkarahan.thekey.ui;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** View-building helpers. Everything is made in code so there are no layout files to ship. */
public final class U {
    private U() {}

    public static Activity ctx;
    public static float density = 1;
    public static Typeface medium, bold, regular, serif;

    public static final int MP = ViewGroup.LayoutParams.MATCH_PARENT, WC = ViewGroup.LayoutParams.WRAP_CONTENT;

    public static void init(Activity a) {
        ctx = a;
        density = a.getResources().getDisplayMetrics().density;
        regular = Typeface.create("sans-serif", Typeface.NORMAL);
        medium = Build.VERSION.SDK_INT >= 16 ? Typeface.create("sans-serif-medium", Typeface.NORMAL) : Typeface.DEFAULT_BOLD;
        bold = Typeface.create("sans-serif", Typeface.BOLD);
        serif = Typeface.create(Typeface.SERIF, Typeface.BOLD);
    }

    public static int dp(float v) { return (int) (v * density + 0.5f); }

    public static String s(int res) { return ctx.getString(res); }

    public static String s(int res, Object... args) { return ctx.getString(res, args); }

    public static String[] arr(int res) { return ctx.getResources().getStringArray(res); }

    public static String plural(int res, int n) { return ctx.getResources().getQuantityString(res, n, n); }

    /** A plural whose count is not the only argument: qty picks the form, args fill it. */
    public static String plural(int res, int qty, Object... args) { return ctx.getResources().getQuantityString(res, qty, args); }

    // ---- text ----

    public static TextView tv(CharSequence s, float sp, int color) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(regular);
        t.setIncludeFontPadding(true);
        return t;
    }

    public static TextView title(CharSequence s, float sp) {
        TextView t = tv(s, sp, T.text);
        t.setTypeface(sp >= T.H2 ? serif : medium);
        return t;
    }

    public static TextView label(CharSequence s) {
        TextView t = tv(s, T.TINY, T.muted);
        t.setTypeface(medium);
        t.setAllCaps(true);
        if (Build.VERSION.SDK_INT >= 21) t.setLetterSpacing(0.08f);
        return t;
    }

    public static TextView ell(TextView t, int lines) {
        t.setMaxLines(lines);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    public static EditText field(String hint, boolean multi) {
        EditText e = new EditText(ctx);
        e.setHint(hint);
        e.setTextColor(T.text);
        e.setHintTextColor(T.faint);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, T.BODY);
        e.setTypeface(regular);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        bg(e, round(T.surface2, 12, T.line));
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(2);
            e.setGravity(Gravity.TOP | Gravity.START);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setSingleLine(true);
        }
        return e;
    }

    // ---- layout ----

    public static LinearLayout v() { LinearLayout l = new LinearLayout(ctx); l.setOrientation(LinearLayout.VERTICAL); return l; }

    public static LinearLayout h() {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    public static LinearLayout.LayoutParams lp(int w, int h, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    public static LinearLayout.LayoutParams weight(float w) { return new LinearLayout.LayoutParams(0, WC, w); }

    public static FrameLayout.LayoutParams flp(int w, int h, int gravity) { return new FrameLayout.LayoutParams(w, h, gravity); }

    public static View space(float dpH) {
        View s = new View(ctx);
        s.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dpH)));
        return s;
    }

    public static View grow() {
        View s = new View(ctx);
        s.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return s;
    }

    public static View divider() {
        View d = new View(ctx);
        d.setBackgroundColor(T.line);
        d.setLayoutParams(new LinearLayout.LayoutParams(MP, Math.max(1, dp(0.7f))));
        return d;
    }

    /** Wrapping row of chips (there is no flow layout on API 14). */
    public static final class Flow extends ViewGroup {
        private final int gap = U.dp(8);

        public Flow() { this(ctx); }
        public Flow(Context context) { super(context); }

        @Override protected void onMeasure(int ws, int hs) {
            int max = MeasureSpec.getSize(ws), x = 0, y = 0, line = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                v.measure(MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                if (x > 0 && x + v.getMeasuredWidth() > max) { x = 0; y += line + gap; line = 0; }
                x += v.getMeasuredWidth() + gap;
                line = Math.max(line, v.getMeasuredHeight());
            }
            setMeasuredDimension(max, y + line);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int max = r - l, x = 0, y = 0, line = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
                if (x > 0 && x + w > max) { x = 0; y += line + gap; line = 0; }
                v.layout(x, y, x + w, y + h);
                x += w + gap;
                line = Math.max(line, h);
            }
        }
    }

    public static ScrollView scroll(View child) {
        ScrollView s = new ScrollView(ctx);
        s.setFillViewport(true);
        s.setVerticalScrollBarEnabled(false);
        s.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        s.addView(child, new FrameLayout.LayoutParams(MP, WC));
        return s;
    }

    public static <V extends View> V pad(V v, float l, float t, float r, float b) {
        v.setPadding(dp(l), dp(t), dp(r), dp(b));
        return v;
    }

    public static <V extends View> V pad(V v, float all) { return pad(v, all, all, all, all); }

    // ---- drawables ----

    public static GradientDrawable round(int color, float radiusDp, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(Math.max(1, dp(1)), stroke);
        return g;
    }

    public static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    @SuppressWarnings("deprecation")
    @SuppressLint("ObsoleteSdkInt")
    public static void bg(View v, Drawable d) {
        if (Build.VERSION.SDK_INT >= 16) v.setBackground(d); else v.setBackgroundDrawable(d);
    }

    /** Touch feedback: a ripple on 21+, a pressed-state highlight before that. */
    public static Drawable press(Drawable base, float radiusDp) {
        int hl = T.a(T.text, T.dark ? 28 : 20);
        if (Build.VERSION.SDK_INT >= 21) return ripple(base, hl, radiusDp);
        StateListDrawable s = new StateListDrawable();
        Drawable over = round(hl, radiusDp, 0);
        Drawable pressed = base == null ? over : new android.graphics.drawable.LayerDrawable(new Drawable[]{base, over});
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{android.R.attr.state_focused}, pressed);
        s.addState(new int[]{}, base == null ? new ColorDrawable(0) : base);
        return s;
    }

    @TargetApi(21)
    private static Drawable ripple(Drawable base, int hl, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(hl), base, base != null ? null : round(0xFFFFFFFF, radiusDp, 0));
    }

    public static <V extends View> V tap(V v, float radiusDp, final Runnable r) {
        Drawable cur = v.getBackground();
        bg(v, press(cur, radiusDp));
        v.setClickable(true);
        v.setFocusable(true); // keyboard and D-pad reach it below Android 8 too (8+ does this by itself)
        v.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { haptic(view); r.run(); }
        });
        return v;
    }

    public static void haptic(View v) {
        if (!com.cahitkarahan.thekey.sys.Prefs.b(com.cahitkarahan.thekey.sys.Prefs.HAPTICS, true)) return;
        try { v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); } catch (Throwable ignored) { }
    }

    public static void elevate(View v, float dpz) {
        if (Build.VERSION.SDK_INT >= 21) setElevation(v, dpz);
    }

    @TargetApi(21)
    private static void setElevation(View v, float z) { v.setElevation(dp(z)); }

    // ---- small widgets ----

    public static ImageView icon(String path, int color, float sizeDp) {
        ImageView i = new ImageView(ctx);
        i.setImageDrawable(Icons.get(path, color));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return i;
    }

    /** Round icon button with a 48dp touch target (Android's accessibility minimum). */
    public static ImageView iconBtn(String path, int color, String desc, Runnable r) {
        ImageView i = new ImageView(ctx);
        i.setImageDrawable(Icons.get(path, color));
        int p = dp(13);
        i.setPadding(p, p, p, p);
        i.setContentDescription(desc);
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        tap(i, 24, r);
        return i;
    }

    /** Pill button. kind: 0 = filled accent, 1 = tonal, 2 = text only. */
    public static TextView button(String text, int kind, Runnable r) {
        TextView b = tv(text, T.BODY, kind == 0 ? T.onAccent : kind == 1 ? T.text : T.accent);
        b.setTypeface(medium);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setPadding(dp(18), dp(10), dp(18), dp(10));
        if (kind == 0) bg(b, round(T.accent, 22, 0));
        else if (kind == 1) bg(b, round(T.surface2, 22, T.line));
        tap(b, 22, r);
        return b;
    }

    /** Small selectable chip. */
    public static TextView chip(String text, boolean on, Runnable r) {
        TextView c = tv(text, T.SMALL, on ? T.onAccent : T.text);
        c.setTypeface(medium);
        c.setGravity(Gravity.CENTER);
        c.setMinHeight(dp(36));
        c.setPadding(dp(14), dp(7), dp(14), dp(7));
        bg(c, round(on ? T.accent : T.surface2, 18, on ? 0 : T.line));
        c.setSelected(on); // TalkBack says "selected"; colour alone doesn't tell
        if (r != null) tap(c, 18, r);
        return c;
    }

    public static TextView badge(String text, int color) {
        TextView c = tv(text, T.TINY, color);
        c.setTypeface(medium);
        c.setPadding(dp(8), dp(2), dp(8), dp(2));
        bg(c, round(T.a(color, 34), 10, 0));
        return c;
    }

    public static LinearLayout card() {
        LinearLayout c = v();
        bg(c, round(T.surface, 18, T.line));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        return c;
    }

    /** Has TalkBack (or another screen reader) read a short message out, when one is running. */
    @SuppressWarnings("deprecation")
    public static void say(View v, CharSequence text) {
        if (Build.VERSION.SDK_INT >= 16 && text != null) v.announceForAccessibility(text);
    }

    public static void hideKeyboard(View v) {
        try {
            InputMethodManager im = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
            im.hideSoftInputFromWindow(v.getWindowToken(), 0);
        } catch (Throwable ignored) { }
    }

    public static void showKeyboard(final View v) {
        v.requestFocus();
        v.postDelayed(new Runnable() {
            @Override public void run() {
                try {
                    InputMethodManager im = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
                    im.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
                } catch (Throwable ignored) { }
            }
        }, 120);
    }

    /** Animate a view in (fade and slight rise). Cheap enough for old phones. */
    public static void enter(View v, int delayMs) {
        if (Build.VERSION.SDK_INT < 14 || !Anim.on) return;
        v.setAlpha(0f);
        v.setTranslationY(dp(10));
        v.animate().alpha(1f).translationY(0).setStartDelay(delayMs).setDuration(220).start();
    }

    /** Global animation switch (respects the system "remove animations" setting). */
    public static final class Anim {
        public static boolean on = true;
        private Anim() {}
    }
}
