package com.cahitkarahan.thekey.ui.screens;

import android.graphics.Typeface;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.cahitkarahan.thekey.App;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.sys.Alarms;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * First run: five calm steps that end with one real goal, its why, and a tiny first step that
 * becomes today's Key. No account, nothing required; Skip leaves the app empty and quiet.
 * The order follows Jim Rohn: where life should go, one clear goal, the reason, then action today.
 */
public final class Onboarding extends Screen {
    private static final int STEPS = 5, MAX_AREAS = 3;
    private static final int[] HORIZONS = {Item.H_1Y, Item.H_3Y, Item.H_5Y, Item.H_10Y};
    private static final int[] MINUTES = {2, 5, 10, 15};

    private int step;
    private boolean moved;
    private final List<String> areas = new ArrayList<String>();
    private String goal = "", why = "", first = "";
    private int horizon = Item.H_1Y, minutes = 5, detail = -1;
    private boolean remind = true, remindSet;
    private TextView next;
    private ScrollView scroller;
    private final List<EditText> fields = new ArrayList<EditText>();
    private int restoreFocus = -1;

    public Onboarding() { this(null); }

    public Onboarding(Bundle saved) {
        if (saved == null) return;
        step = saved.getInt("step");
        areas.addAll(saved.getStringArrayList("areas"));
        goal = saved.getString("goal");
        why = saved.getString("why");
        first = saved.getString("first");
        horizon = saved.getInt("horizon");
        minutes = saved.getInt("minutes");
        restoreFocus = saved.getInt("focus", -1);
        detail = saved.getInt("detail");
        remind = saved.getBoolean("remind");
        remindSet = true;
    }

    /** Activity recreation (font, theme or process changes) must not commit a half-written goal. */
    public Bundle draft() {
        // Leave room in Android's saved state transaction even after a very large paste.
        if (goal.length() + why.length() + first.length() > 64000) return null;
        Bundle b = new Bundle();
        b.putInt("step", step);
        b.putStringArrayList("areas", new ArrayList<String>(areas));
        b.putString("goal", goal);
        b.putString("why", why);
        b.putString("first", first);
        b.putInt("horizon", horizon);
        b.putInt("minutes", minutes);
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).hasFocus()) b.putInt("focus", i);
        }
        b.putInt("detail", detail);
        b.putBoolean("remind", remind);
        return b;
    }

    @Override public String title() { return ""; }

    @Override public View build() {
        if (detail < 0) detail = Math.max(0, Math.min(2, Prefs.detail()));
        if (!remindSet) { remind = Prefs.remind(); remindSet = true; }
        fields.clear();
        LinearLayout page = U.v();
        U.pad(page, 24, 0, 24, 12);
        page.addView(top(), U.lp(U.MP, U.WC));

        LinearLayout body = U.v();
        if (step == 0) brand(body);
        else if (step == 1) areaStep(body);
        else if (step == 2) goalStep(body);
        else if (step == 3) firstStep(body);
        else feelStep(body);
        page.addView(body, U.lp(U.MP, U.WC, 0, 8, 0, 0));

        // Only the content scrolls. An unconstrained spacer can push the actions off screen.
        final int y = moved || scroller == null ? 0 : scroller.getScrollY();
        final ScrollView scroll = new StepScroll();
        scroller = scroll;
        scroll.addView(page, new FrameLayout.LayoutParams(U.MP, U.WC));
        LinearLayout root = U.v();
        root.addView(scroll, new LinearLayout.LayoutParams(U.MP, 0, 1f));
        root.addView(bottom(), U.lp(U.MP, U.WC));
        if (moved) {
            moved = false;
            U.enter(body, 0);
            scroll.post(() -> U.say(scroll, U.s(R.string.ob_progress, step + 1, STEPS)));
        } else if (restoreFocus >= 0 && restoreFocus < fields.size()) {
            // A larger font can push the active field entirely behind the still-open keyboard.
            EditText active = fields.get(restoreFocus);
            scroll.post(() -> {
                active.requestFocus();
                active.requestRectangleOnScreen(new Rect(0, 0, active.getWidth(), active.getHeight()), true);
            });
        } else if (y > 0) scroll.post(() -> scroll.scrollTo(0, y));
        restoreFocus = -1;
        return root;
    }

    /** Leave text selection, vertical scrolling and multi-touch to Android. */
    private final class StepScroll extends ScrollView {
        private float x, y;
        private boolean candidate;

        StepScroll() { super(U.ctx); }

        @Override public boolean dispatchTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                x = e.getX();
                y = e.getY();
                candidate = true;
                Rect bounds = new Rect();
                for (EditText field : fields) {
                    if (field.getGlobalVisibleRect(bounds) && bounds.contains((int) e.getRawX(), (int) e.getRawY())) {
                        candidate = false;
                    }
                }
            }
            float dx = e.getX() - x, dy = Math.abs(e.getY() - y);
            if (e.getPointerCount() > 1 || (dy > U.dp(24) && dy > Math.abs(dx))) candidate = false;
            if (action == MotionEvent.ACTION_UP && candidate && Math.abs(dx) >= U.dp(64)
                    && Math.abs(dx) > 2 * dy) {
                // Cancel a pressed tile before changing steps. Never swipe to skip or save.
                MotionEvent cancel = MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                if (dx > 0 && step > 0) go(step - 1);
                else if (dx < 0 && step < STEPS - 1 && canGoOn()) go(step + 1);
                return true;
            }
            return super.dispatchTouchEvent(e);
        }
    }

    @Override public boolean onBack() {
        if (step > 0) go(step - 1);
        else skip();
        return true;
    }

    private void go(int to) {
        U.hideKeyboard(a.overlay);
        step = to;
        moved = true;
        refresh();
    }

    // ---- frame ----

    private View top() {
        LinearLayout l = U.h();
        U.pad(l, 0, 4, 0, 4);
        LinearLayout dots = U.h();
        for (int i = 0; i < STEPS; i++) {
            View d = new View(U.ctx);
            boolean cur = i == step;
            U.bg(d, U.round(cur ? T.accent : i < step ? T.a(T.accent, 110) : T.line, 3, 0));
            dots.addView(d, U.lp(U.dp(cur ? 18 : 6), U.dp(6), 0, 0, 6, 0));
        }
        dots.setContentDescription(U.s(R.string.ob_progress, step + 1, STEPS));
        l.addView(dots, U.weight(1));
        TextView skip = U.tv(U.s(R.string.ob_skip), T.SMALL, T.muted);
        skip.setTypeface(U.medium);
        skip.setGravity(Gravity.CENTER);
        skip.setMinHeight(U.dp(48));
        U.pad(skip, 14, 0, 14, 0);
        U.tap(skip, 18, new Runnable() { @Override public void run() { skip(); } });
        l.addView(skip);
        return l;
    }

    private View bottom() {
        LinearLayout l = U.h();
        U.pad(l, 20, 8, 20, 12);
        if (step > 0) {
            l.addView(U.button(U.s(R.string.ob_back), 2, new Runnable() { @Override public void run() { go(step - 1); } }));
        }
        int label = step == 0 ? R.string.ob_begin : step == STEPS - 1 ? R.string.ob_finish : R.string.ob_next;
        next = U.button(U.s(label), 0, new Runnable() {
            @Override public void run() {
                if (!canGoOn()) return;
                if (step == STEPS - 1) finish(next); else go(step + 1);
            }
        });
        U.pad(next, 10, 10, 10, 10);
        l.addView(next, U.weight(1));
        paintNext();
        return l;
    }

    /** Each step asks for one thing; Continue waits until it is there, and says so by dimming. */
    private boolean canGoOn() {
        if (step == 1) return !areas.isEmpty();
        if (step == 2) return goal.trim().length() > 0;
        if (step == 3) return first.trim().length() > 0;
        return true;
    }

    private void paintNext() {
        if (next == null) return;
        boolean ok = canGoOn();
        next.setAlpha(ok ? 1f : 0.45f);
        next.setEnabled(ok);
    }

    private static TextView heading(String s) {
        TextView t = U.title(s, T.H1);
        t.setLineSpacing(U.dp(2), 1f);
        return t;
    }

    private static TextView lead(String s) {
        TextView t = U.tv(s, T.BODY, T.muted);
        t.setLineSpacing(U.dp(3), 1f);
        return t;
    }

    private EditText field(String hint, String value, boolean multi, final int which) {
        EditText e = U.field(hint, multi);
        fields.add(e);
        e.setText(value);
        e.setSelection(value.length());
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                if (which == 0) goal = s.toString(); else if (which == 1) why = s.toString(); else first = s.toString();
                paintNext();
            }
        });
        return e;
    }

    // ---- step 1: the brand moment ----

    private void brand(LinearLayout col) {
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout halo = new FrameLayout(U.ctx);
        U.bg(halo, U.oval(T.a(T.accent, T.dark ? 22 : 30)));
        FrameLayout inner = new FrameLayout(U.ctx);
        U.bg(inner, U.oval(T.a(T.accent, T.dark ? 30 : 40)));
        halo.addView(inner, U.flp(U.dp(112), U.dp(112), Gravity.CENTER));
        ImageView key = new ImageView(U.ctx);
        key.setImageDrawable(Icons.get(Icons.KEY, T.accent, 2.4f));
        key.setContentDescription(U.s(R.string.app_name));
        halo.addView(key, U.flp(U.dp(84), U.dp(84), Gravity.CENTER));
        col.addView(halo, U.lp(U.dp(160), U.dp(160), 0, 20, 0, 20));
        if (U.Anim.on) {
            // A key turning in a lock: one small motion, once.
            key.setRotation(-40);
            key.animate().rotation(0).setStartDelay(220).setDuration(700).setInterpolator(new OvershootInterpolator(2f)).start();
        }

        TextView name = U.label(U.s(R.string.app_name));
        name.setTextColor(T.accent);
        col.addView(name, U.lp(U.WC, U.WC));
        TextView tag = heading(U.s(R.string.ob_tagline));
        tag.setGravity(Gravity.CENTER);
        col.addView(tag, U.lp(U.WC, U.WC, 0, 10, 0, 0));
        TextView m = lead(U.s(R.string.ob_method));
        m.setGravity(Gravity.CENTER);
        col.addView(m, U.lp(U.WC, U.WC, 8, 14, 8, 0));

        LinearLayout priv = U.h();
        priv.setGravity(Gravity.CENTER);
        priv.addView(U.icon(Icons.LOCK, T.faint, 14), U.lp(U.dp(14), U.dp(14), 0, 0, 6, 0));
        priv.addView(U.tv(U.s(R.string.ob_noaccount), T.SMALL, T.faint));
        col.addView(priv, U.lp(U.WC, U.WC, 0, 26, 0, 0));
    }

    // ---- step 2: life areas ----

    private void areaStep(LinearLayout col) {
        col.addView(heading(U.s(R.string.ob_areas_t)), U.lp(U.MP, U.WC, 0, 12, 0, 0));
        col.addView(lead(U.s(R.string.ob_areas_d)), U.lp(U.MP, U.WC, 0, 8, 0, 18));
        LinearLayout row = null;
        for (int i = 0; i < Areas.KEYS.length; i++) {
            if (i % 3 == 0) {
                row = U.h();
                col.addView(row, U.lp(U.MP, U.WC, 0, 0, 0, 10));
            }
            LinearLayout.LayoutParams lp = U.weight(1);
            lp.setMargins(i % 3 == 0 ? 0 : U.dp(5), 0, i % 3 == 2 ? 0 : U.dp(5), 0);
            row.addView(areaTile(i, Fmt.areaName(Areas.KEYS[i])), lp);
        }
        TextView count = U.tv(U.s(R.string.ob_areas_count, areas.size()), T.SMALL, areas.size() == MAX_AREAS ? T.accent : T.muted);
        count.setGravity(Gravity.CENTER);
        col.addView(count, U.lp(U.MP, U.WC, 0, 6, 0, 0));
    }

    private View areaTile(int i, String name) {
        final String key = Areas.KEYS[i];
        final boolean on = areas.contains(key);
        boolean full = areas.size() >= MAX_AREAS;
        int color = Areas.COLORS[i];
        LinearLayout t = U.v();
        t.setGravity(Gravity.CENTER);
        t.setMinimumHeight(U.dp(84));
        U.pad(t, 6, 12, 6, 12);
        U.bg(t, U.round(on ? T.a(color, T.dark ? 46 : 40) : T.surface, 18, on ? color : T.line));
        TextView e = U.tv(Fmt.areaIcon(i), 26, T.text);
        e.setGravity(Gravity.CENTER);
        t.addView(e);
        TextView n = U.tv(name, T.SMALL, on ? T.text : T.muted);
        n.setTypeface(on ? U.medium : U.regular);
        n.setGravity(Gravity.CENTER);
        U.ell(n, 2);
        t.addView(n, U.lp(U.MP, U.WC, 0, 6, 0, 0));
        if (full && !on) t.setAlpha(0.45f); // three is plenty; the rest can wait
        t.setContentDescription(name);
        t.setSelected(on);
        U.tap(t, 18, new Runnable() {
            @Override public void run() {
                if (on) areas.remove(key);
                else if (areas.size() < MAX_AREAS) areas.add(key);
                else return;
                refresh();
            }
        });
        return t;
    }

    // ---- step 3: one goal and its why ----

    private void goalStep(LinearLayout col) {
        String area = areas.isEmpty() ? "" : areas.get(0);
        if (area.length() > 0) {
            TextView b = U.badge(Fmt.area(area), Areas.color(area));
            col.addView(b, U.lp(U.WC, U.WC, 0, 12, 0, 0));
        }
        col.addView(heading(U.s(R.string.ob_goal_t)), U.lp(U.MP, U.WC, 0, 10, 0, 0));
        col.addView(lead(U.s(R.string.ob_goal_d)), U.lp(U.MP, U.WC, 0, 8, 0, 16));
        EditText g = field(U.s(R.string.ob_goal_hint), goal, false, 0);
        col.addView(g, U.lp(U.MP, U.WC));

        col.addView(U.label(U.s(R.string.ob_when)), U.lp(U.MP, U.WC, 4, 18, 0, 8));
        U.Flow hs = new U.Flow();
        for (final int h : HORIZONS) {
            hs.addView(U.chip(Fmt.horizon(h), horizon == h, new Runnable() {
                @Override public void run() { horizon = h; refresh(); }
            }));
        }
        col.addView(hs);

        // The why, with Rohn's line: reasons first, then methods.
        LinearLayout q = U.h();
        View bar = new View(U.ctx);
        U.bg(bar, U.round(T.accent, 2, 0));
        q.addView(bar, U.lp(U.dp(3), U.MP));
        LinearLayout qt = U.v();
        TextView quote = U.tv(U.s(R.string.ob_why_quote), T.H3, T.text);
        quote.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        qt.addView(quote);
        TextView ex = U.tv(U.s(R.string.ob_why_explain), T.SMALL, T.muted);
        ex.setLineSpacing(U.dp(2), 1f);
        qt.addView(ex, U.lp(U.MP, U.WC, 0, 6, 0, 0));
        q.addView(qt, U.lp(0, U.WC, 14, 0, 0, 0));
        ((LinearLayout.LayoutParams) qt.getLayoutParams()).weight = 1;
        col.addView(q, U.lp(U.MP, U.WC, 0, 26, 0, 0));

        col.addView(U.label(U.s(R.string.ob_why_label)), U.lp(U.MP, U.WC, 4, 18, 0, 8));
        col.addView(field(U.s(R.string.ob_why_hint), why, true, 1), U.lp(U.MP, U.WC));
        if (moved && goal.length() == 0) focusLater(g);
    }

    /** Focus once the field is on screen; asking before it is attached does nothing on older phones. */
    private static void focusLater(final EditText e) {
        e.postDelayed(new Runnable() { @Override public void run() { if (e.getWindowToken() != null) U.showKeyboard(e); } }, 260);
    }

    // ---- step 4: a tiny first step, today ----

    private void firstStep(LinearLayout col) {
        col.addView(heading(U.s(R.string.ob_step_t)), U.lp(U.MP, U.WC, 0, 12, 0, 0));
        col.addView(lead(U.s(R.string.ob_step_d)), U.lp(U.MP, U.WC, 0, 8, 0, 14));
        if (goal.trim().length() > 0) {
            TextView b = U.badge(U.s(R.string.ob_for, goal.trim()), T.accent);
            U.ell(b, 1);
            col.addView(b, U.lp(U.WC, U.WC, 0, 0, 0, 12));
        }
        EditText f = field(U.s(R.string.ob_step_hint), first, false, 2);
        col.addView(f, U.lp(U.MP, U.WC));

        col.addView(U.label(U.s(R.string.ob_takes)), U.lp(U.MP, U.WC, 4, 18, 0, 8));
        U.Flow ms = new U.Flow();
        for (final int m : MINUTES) {
            ms.addView(U.chip(Fmt.minutes(m), minutes == m, new Runnable() {
                @Override public void run() { minutes = m; refresh(); }
            }));
        }
        col.addView(ms);

        LinearLayout k = U.h();
        U.pad(k, 14, 14, 14, 14);
        U.bg(k, U.round(T.a(T.accent, T.dark ? 26 : 30), 16, 0));
        k.addView(U.icon(Icons.KEY, T.accent, 22), U.lp(U.dp(22), U.dp(22), 0, 0, 12, 0));
        TextView kt = U.tv(U.s(R.string.ob_step_key), T.SMALL, T.text);
        kt.setLineSpacing(U.dp(2), 1f);
        k.addView(kt, U.weight(1));
        col.addView(k, U.lp(U.MP, U.WC, 0, 24, 0, 0));
        if (moved && first.length() == 0) focusLater(f);
    }

    // ---- step 5: how it should feel ----

    private void feelStep(LinearLayout col) {
        col.addView(heading(U.s(R.string.ob_feel_t)), U.lp(U.MP, U.WC, 0, 12, 0, 18));
        col.addView(modeCard(0, Icons.LEAF, U.s(R.string.ob_simple), U.s(R.string.ob_simple_d)), U.lp(U.MP, U.WC, 0, 0, 0, 10));
        col.addView(modeCard(1, Icons.PLAN, U.s(R.string.set_detail_1), U.s(R.string.set_detail_d1)), U.lp(U.MP, U.WC, 0, 0, 0, 10));
        col.addView(modeCard(2, Icons.SLIDERS, U.s(R.string.ob_expert), U.s(R.string.ob_expert_d)), U.lp(U.MP, U.WC));

        // Evening nudge: the "plan tomorrow tonight" ritual, quiet unless tomorrow is still empty.
        final SettingsScreen.Toggle t = new SettingsScreen.Toggle(U.ctx, remind);
        LinearLayout r = U.h();
        U.pad(r, 16, 14, 14, 14);
        U.bg(r, U.round(T.surface, 18, T.line));
        r.addView(U.icon(Icons.MOON, T.accent, 20), U.lp(U.dp(20), U.dp(20), 0, 0, 14, 0));
        LinearLayout tx = U.v();
        TextView a1 = U.tv(U.s(R.string.ob_remind), T.BODY, T.text);
        a1.setTypeface(U.medium);
        tx.addView(a1);
        tx.addView(U.tv(U.s(R.string.ob_remind_d, Fmt.time(Dates.atTime(Dates.today(), Prefs.evening(), 0))), T.SMALL, T.muted),
                U.lp(U.MP, U.WC, 0, 3, 0, 0));
        r.addView(tx, U.weight(1));
        r.addView(t, U.lp(U.WC, U.WC, 12, 0, 0, 0));
        r.setContentDescription(U.s(R.string.ob_remind));
        U.tap(r, 18, new Runnable() { @Override public void run() { remind = !remind; t.set(remind); } });
        // TalkBack reads the whole row as the switch, with its state.
        r.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setCheckable(true);
                info.setChecked(remind);
                info.setClassName("android.widget.Switch");
            }
        });
        col.addView(r, U.lp(U.MP, U.WC, 0, 18, 0, 0));

        LinearLayout ai = U.h();
        U.pad(ai, 4, 16, 4, 0);
        ai.addView(U.icon(Icons.SPARK, T.violet, 18), U.lp(U.dp(18), U.dp(18), 0, 0, 10, 0));
        ai.addView(U.tv(U.s(R.string.ob_ai), T.SMALL, T.muted), U.weight(1));
        col.addView(ai);
        TextView later = U.tv(U.s(R.string.ob_later), T.SMALL, T.faint);
        col.addView(later, U.lp(U.MP, U.WC, 4, 10, 0, 0));
    }

    private View modeCard(final int level, String icon, String name, String desc) {
        boolean on = detail == level;
        LinearLayout c = U.h();
        U.pad(c, 16, 16, 16, 16);
        U.bg(c, U.round(on ? T.a(T.accent, T.dark ? 28 : 30) : T.surface, 18, on ? T.accent : T.line));
        c.addView(U.icon(icon, on ? T.accent : T.muted, 24), U.lp(U.dp(24), U.dp(24), 0, 0, 14, 0));
        LinearLayout tx = U.v();
        TextView n = U.title(name, T.H3);
        tx.addView(n);
        TextView d = U.tv(desc, T.SMALL, T.muted);
        d.setLineSpacing(U.dp(2), 1f);
        tx.addView(d, U.lp(U.MP, U.WC, 0, 4, 0, 0));
        c.addView(tx, U.weight(1));
        View dot = new View(U.ctx);
        android.graphics.drawable.GradientDrawable g = U.oval(on ? T.accent : 0);
        g.setStroke(U.dp(2), on ? T.accent : T.faint);
        U.bg(dot, g);
        c.addView(dot, U.lp(U.dp(18), U.dp(18), 12, 0, 0, 0));
        c.setContentDescription(name + ". " + desc);
        c.setSelected(on);
        U.tap(c, 18, new Runnable() { @Override public void run() { detail = level; refresh(); } });
        return c;
    }

    // ---- endings ----

    private void skip() {
        U.hideKeyboard(a.overlay);
        Prefs.put(Prefs.ONBOARDED, true);
        a.pop();
    }

    private void finish(View from) {
        U.hideKeyboard(a.overlay);
        Item g = null;
        if (goal.trim().length() > 0) {
            g = new Item();
            g.kind = Item.GOAL;
            g.title = goal.trim();
            g.why = why.trim();
            g.horizon = horizon;
            g.area = areas.isEmpty() ? "" : areas.get(0);
            st.add(g);
        }
        boolean key = first.trim().length() > 0;
        if (key) {
            Item t = new Item();
            t.kind = Item.TASK;
            t.title = first.trim();
            t.key = true;
            t.due = Dates.today();
            t.minutes = minutes;
            if (g != null) { t.parent = g.id; t.area = g.area; }
            st.add(t);
        }
        // The other chosen areas are kept so the Goals page can invite a goal for each later.
        if (!areas.isEmpty()) try { st.meta.put("focusAreas", new JSONArray(areas)); } catch (Exception ignored) { }
        Prefs.put(Prefs.DETAIL, detail);
        Prefs.put(Prefs.REMIND, remind);
        Prefs.put(Prefs.ONBOARDED, true);
        if (remind) SettingsScreen.askNotifications(a);
        a.celebrate(from);
        a.showTab(0);
        st.changed();
        App.save(a);
        Alarms.schedule(a);
        a.snack(U.s(key ? R.string.ob_welcome : R.string.ob_welcome_goal), null, null);
    }
}
