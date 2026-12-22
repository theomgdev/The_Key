package com.cahitkarahan.thekey.ui.screens;

import android.animation.ValueAnimator;
import android.annotation.TargetApi;
import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

import com.cahitkarahan.thekey.App;
import com.cahitkarahan.thekey.BuildConfig;
import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Alarms;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.sys.Secrets;
import com.cahitkarahan.thekey.sys.Widget;
import com.cahitkarahan.thekey.ui.Txt;
import com.cahitkarahan.thekey.ui.AiUi;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.Sheet;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Settings: grouped cards of plain rows (title, one line of why, control on the right).
 * Every switch explains itself, so the page doubles as a short guide to how the app thinks.
 */
public final class SettingsScreen extends Screen {
    /** Request codes; MainActivity forwards results to {@link #onResult} and {@link #onPermission}. */
    public static final int REQ_EXPORT = 7101, REQ_IMPORT = 7102, REQ_NOTIF = 7103;
    private static final String REPO = "https://github.com/theomgdev/The_Key",
            SITE = "https://thekey.cahitkarahan.com/";
    private static final String BACKUP_PREFIX = "thekey-backup-";
    /** A shield with a check, for the privacy row (kept here: Icons.java is shared). */
    private static final String SHIELD = "M12 3L19.5 6V11.5C19.5 16 16.3 19.6 12 21C7.7 19.6 4.5 16 4.5 11.5V6ZM9 12L11.2 14.2L15.2 10";

    interface Flip { boolean on(boolean v); }

    interface Pick { void pick(int i); }

    @Override public String title() { return U.s(R.string.set_title); }

    @Override public String subtitle() { return U.s(R.string.set_sub); }

    @Override public View build() {
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 40);
        look(col);
        day(col);
        psychology(col);
        reminders(col);
        ai(col);
        data(col);
        about(col);
        return U.scroll(col);
    }

    // ---- sections ----

    private void look(LinearLayout col) {
        LinearLayout card = group(col, R.string.set_sec_look);
        LinearLayout tiles = U.h();
        int[] modes = {T.MODE_SYSTEM, T.MODE_DARK, T.MODE_LIGHT, T.MODE_AMOLED};
        int[] names = {R.string.set_theme_system, R.string.set_theme_dark, R.string.set_theme_light, R.string.set_theme_amoled};
        for (int k = 0; k < 4; k++) {
            final int mode = modes[k];
            LinearLayout.LayoutParams lp = U.weight(1);
            lp.setMargins(k == 0 ? 0 : U.dp(4), 0, k == 3 ? 0 : U.dp(4), 0);
            tiles.addView(themeTile(mode, U.s(names[k]), Prefs.theme() == mode, new Runnable() {
                @Override public void run() {
                    if (Prefs.theme() == mode) return;
                    Prefs.put(Prefs.THEME, mode);
                    a.restart(0, true);
                }
            }), lp);
        }
        add(card, block(Icons.MOON, T.accent, U.s(R.string.set_theme), U.s(R.string.set_theme_hint), tiles, 14));

        if (Build.VERSION.SDK_INT >= 31) {
            add(card, toggleRow(Icons.LEAF, T.accent, U.s(R.string.set_you), U.s(R.string.set_you_d),
                    Prefs.b(Prefs.MATERIAL_YOU, false), new Flip() {
                        @Override public boolean on(boolean v) {
                            Prefs.put(Prefs.MATERIAL_YOU, v);
                            later(new Runnable() { @Override public void run() { a.restart(0, true); } });
                            return true;
                        }
                    }));
        }

        final String[] langs = {"", "en", "tr"};
        String cur = Prefs.s(Prefs.LANG, "");
        int sel = 0;
        for (int k = 0; k < langs.length; k++) if (langs[k].equals(cur)) sel = k;
        // Language names stay in their own language so anyone can find theirs.
        String[] labels = {U.s(R.string.set_lang_system), "English", "Türkçe"};
        final int was = sel;
        add(card, block(Icons.GLOBE, T.accent, U.s(R.string.set_lang), U.s(R.string.set_lang_d), chips(labels, sel, new Pick() {
            @Override public void pick(int i) {
                if (i == was) return;
                Prefs.put(Prefs.LANG, langs[i]);
                if (langs[i].length() == 0) resetLocale();
                a.restart(0, true);
            }
        })));
    }

    private void day(LinearLayout col) {
        LinearLayout card = group(col, R.string.set_sec_day);
        final int[] limits = {3, 5, 7, 10};
        String[] ll = new String[limits.length];
        int sel = 1;
        for (int k = 0; k < limits.length; k++) { ll[k] = String.valueOf(limits[k]); if (limits[k] == Prefs.todayLimit()) sel = k; }
        add(card, block(Icons.PLAN, T.accent, U.s(R.string.set_limit), U.s(R.string.set_limit_d), chips(ll, sel, new Pick() {
            @Override public void pick(int i) { Prefs.put(Prefs.TODAY_LIMIT, limits[i]); refresh(); }
        })));
        add(card, timeRow(Icons.SUN, U.s(R.string.set_morning), U.s(R.string.set_morning_d), Prefs.MORNING, Prefs.morning()));
        add(card, timeRow(Icons.MOON, U.s(R.string.set_evening), U.s(R.string.set_evening_d), Prefs.EVENING, Prefs.evening()));

        String[] dl = {U.s(R.string.set_detail_0), U.s(R.string.set_detail_1), U.s(R.string.set_detail_2)};
        int[] dd = {R.string.set_detail_d0, R.string.set_detail_d1, R.string.set_detail_d2};
        int detail = Math.max(0, Math.min(2, Prefs.detail()));
        add(card, block(Icons.SLIDERS, T.accent, U.s(R.string.set_detail), U.s(dd[detail]), chips(dl, detail, new Pick() {
            @Override public void pick(int i) { Prefs.put(Prefs.DETAIL, i); refresh(); }
        })));
        add(card, toggleRow(Icons.BOLT, T.accent, U.s(R.string.set_haptics), U.s(R.string.set_haptics_d),
                Prefs.b(Prefs.HAPTICS, true), pref(Prefs.HAPTICS)));
    }

    private void psychology(LinearLayout col) {
        LinearLayout card = group(col, R.string.set_sec_psy);
        TextView intro = U.tv(U.s(R.string.set_psy_intro), T.SMALL, T.muted);
        U.pad(intro, 16, 14, 16, 4);
        card.addView(intro);
        add(card, toggleRow(Icons.FIRE, T.teal, U.s(R.string.set_streaks), U.s(R.string.set_streaks_d),
                Prefs.streaks(), pref(Prefs.STREAKS)));
        add(card, toggleRow(Icons.STAR, T.teal, U.s(R.string.set_celebrate), U.s(R.string.set_celebrate_d),
                Prefs.celebrate(), pref(Prefs.CELEBRATE)));
        add(card, toggleRow(Icons.TROPHY, T.teal, Txt.s("set_rewards"), Txt.s("set_rewards_d"),
                Prefs.rewards(), pref(Prefs.REWARDS)));
        add(card, toggleRow(Icons.BELL, T.teal, Txt.s("set_sounds"), Txt.s("set_sounds_d"),
                Prefs.sounds(), pref(Prefs.SOUNDS)));

        final boolean fade = Prefs.fade();
        add(card, toggleRow(Icons.GHOST, T.teal, U.s(R.string.set_fade), U.plural(R.plurals.set_fade_desc, Prefs.fadeDays()),
                fade, new Flip() {
                    @Override public boolean on(boolean v) {
                        Prefs.put(Prefs.FADE, v);
                        if (v) freshClock();
                        later(new Runnable() { @Override public void run() { refresh(); } });
                        return true;
                    }
                }));
        if (fade) {
            final int[] days = {3, 7, 14, 30};
            String[] dl = new String[days.length];
            int sel = -1;
            for (int k = 0; k < days.length; k++) { dl[k] = U.plural(R.plurals.set_days_n, days[k]); if (days[k] == Prefs.fadeDays()) sel = k; }
            add(card, block(Icons.CLOCK, T.teal, U.s(R.string.set_fade_days), null, chips(dl, sel, new Pick() {
                @Override public void pick(int i) { Prefs.put(Prefs.FADE_DAYS, days[i]); refresh(); }
            })));
            add(card, toggleRow(Icons.TRASH, T.coral, U.s(R.string.set_vanish), U.s(R.string.set_vanish_d), Prefs.vanish(), new Flip() {
                @Override public boolean on(boolean v) {
                    if (!v) { Prefs.put(Prefs.VANISH, false); return true; }
                    confirmVanish();
                    return false; // moves only after the warning is accepted
                }
            }));
        }
        add(card, toggleRow(Icons.LEAF, T.teal, U.s(R.string.set_tips), U.s(R.string.set_tips_d),
                Prefs.tips(), pref(Prefs.TIPS)));
    }

    private void reminders(LinearLayout col) {
        LinearLayout card = group(col, R.string.set_sec_remind);
        final boolean on = Prefs.remind();
        add(card, toggleRow(Icons.BELL, T.accent, U.s(R.string.set_remind), U.s(R.string.set_remind_d), on, new Flip() {
            @Override public boolean on(boolean v) {
                Prefs.put(Prefs.REMIND, v);
                if (v) askNotifications(a);
                Alarms.schedule(a);
                later(new Runnable() { @Override public void run() { refresh(); } });
                return true;
            }
        }));
        if (on && !Alarms.canNotify(a)) {
            LinearLayout warn = U.h();
            U.pad(warn, 16, 12, 12, 12);
            warn.addView(U.icon(Icons.BELL, T.coral, 18), U.lp(U.dp(18), U.dp(18), 0, 0, 12, 0));
            warn.addView(U.tv(U.s(R.string.set_remind_blocked), T.SMALL, T.coral), U.weight(1));
            warn.addView(U.button(U.s(R.string.set_remind_open), 2, new Runnable() {
                // Android 13+: the system's own Allow dialog is one tap, as long as it was never answered.
                @Override public void run() {
                    if (Build.VERSION.SDK_INT >= 33 && !Prefs.b(NOTIF_ASKED, false)) askNotifications(a);
                    else openNotificationSettings();
                }
            }));
            U.bg(warn, U.round(T.a(T.coral, 24), 14, 0));
            LinearLayout.LayoutParams lp = U.lp(U.MP, U.WC, 12, 0, 12, 12);
            card.addView(warn, lp);
        }
        if (on) {
            TextView note = U.tv(U.s(R.string.set_remind_battery), T.SMALL, T.faint);
            U.pad(note, 16, 0, 16, 14);
            card.addView(note);
        }
    }

    private void ai(LinearLayout col) {
        View section = AiUi.settingsSection(a);
        if (section != null) {
            col.addView(sectionLabel(R.string.set_sec_ai));
            col.addView(section, U.lp(U.MP, U.WC));
            return;
        }
        LinearLayout card = group(col, R.string.set_sec_ai);
        add(card, row(Icons.SPARK, T.violet, U.s(R.string.set_ai_row), U.s(R.string.set_ai_row_d), chevron(), new Runnable() {
            @Override public void run() { a.push(new AiScreen()); }
        }));
    }

    private void data(LinearLayout col) {
        LinearLayout card = group(col, R.string.set_sec_data);
        add(card, row(Icons.UPLOAD, T.accent, U.s(R.string.set_export), U.s(R.string.set_export_d), chevron(), new Runnable() {
            @Override public void run() { exportBackup(); }
        }));
        add(card, row(Icons.DOWNLOAD, T.accent, U.s(R.string.set_import), U.s(R.string.set_import_d), chevron(), new Runnable() {
            @Override public void run() { importBackup(); }
        }));
        add(card, row(Icons.UNDO, T.accent, U.s(R.string.set_restore), U.s(R.string.set_restore_d), chevron(), new Runnable() {
            @Override public void run() { dailyBackups(); }
        }));
        add(card, row(Icons.BOX, T.accent, U.s(R.string.set_legacy), U.s(R.string.set_legacy_d), chevron(), new Runnable() {
            @Override public void run() { importLegacy(); }
        }));
        add(card, row(Icons.TRASH, T.coral, U.s(R.string.set_erase), U.s(R.string.set_erase_d), null, new Runnable() {
            @Override public void run() { erase1(); }
        }));
    }

    private void about(LinearLayout col) {
        LinearLayout card = group(col, R.string.set_sec_about);
        add(card, row(Icons.KEY, T.accent, U.s(R.string.set_version, BuildConfig.VERSION_NAME), U.s(R.string.set_license) + ". "
                + U.s(R.string.set_license_d), null, null));
        add(card, row(SHIELD, T.teal, U.s(R.string.set_privacy), U.s(R.string.set_privacy_d), null, null));
        add(card, row(Icons.PLAY, T.accent, U.s(R.string.set_replay), U.s(R.string.set_replay_d), chevron(), new Runnable() {
            @Override public void run() { a.push(new Onboarding()); }
        }));
        add(card, row(Icons.LINK, T.accent, U.s(R.string.set_github), "github.com/theomgdev/The_Key", chevron(), link(REPO)));
        add(card, row(Icons.GLOBE, T.accent, U.s(R.string.set_site), "thekey.cahitkarahan.com", chevron(), link(SITE)));
        add(card, row(Icons.FLAG, T.accent, U.s(R.string.set_bug), U.s(R.string.set_bug_d), chevron(), link(REPO + "/issues/new/choose")));

        TextView quote = U.tv(U.s(R.string.set_footer), T.SMALL, T.faint);
        quote.setGravity(Gravity.CENTER);
        quote.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC));
        col.addView(quote, U.lp(U.MP, U.WC, 24, 28, 24, 8));
    }

    // ---- row building ----

    private static TextView sectionLabel(int res) {
        TextView l = U.label(U.s(res));
        U.pad(l, 6, 22, 0, 8);
        return l;
    }

    /** A section: small caps label, then a rounded card that rows go into. */
    private static LinearLayout group(LinearLayout col, int label) {
        col.addView(sectionLabel(label));
        LinearLayout card = U.v();
        U.bg(card, U.round(T.surface, 18, T.line));
        col.addView(card, U.lp(U.MP, U.WC));
        return card;
    }

    /** Adds a row with an inset hairline above it (none for the first row). */
    private static void add(LinearLayout card, View row) {
        if (card.getChildCount() > 0) {
            View d = U.divider();
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) d.getLayoutParams();
            lp.leftMargin = U.dp(64);
            card.addView(d, lp);
        }
        card.addView(row, U.lp(U.MP, U.WC));
    }

    private static View iconChip(String icon, int color) {
        android.widget.ImageView i = new android.widget.ImageView(U.ctx);
        i.setImageDrawable(Icons.get(icon, color, 1.9f));
        U.pad(i, 7);
        U.bg(i, U.round(T.a(color, T.dark ? 30 : 26), 11, 0));
        return i;
    }

    private static LinearLayout texts(String title, String desc, int titleColor) {
        LinearLayout t = U.v();
        TextView a = U.tv(title, T.BODY, titleColor);
        a.setTypeface(U.medium);
        t.addView(a);
        if (desc != null && desc.length() > 0) {
            TextView b = U.tv(desc, T.SMALL, T.muted);
            b.setLineSpacing(U.dp(2), 1f);
            t.addView(b, U.lp(U.MP, U.WC, 0, 3, 0, 0));
        }
        return t;
    }

    /** Icon, title, one-line description and an optional control on the right. Tappable when r is set. */
    private static LinearLayout row(String icon, int color, String title, String desc, View right, Runnable r) {
        LinearLayout row = U.h();
        row.setGravity(Gravity.CENTER_VERTICAL);
        U.pad(row, 14, 12, 14, 12);
        row.setMinimumHeight(U.dp(60));
        row.addView(iconChip(icon, color), U.lp(U.dp(34), U.dp(34), 0, 0, 16, 0));
        row.addView(texts(title, desc, color == T.coral ? T.coral : T.text), U.weight(1));
        if (right != null) row.addView(right, U.lp(U.WC, U.WC, 12, 0, 0, 0));
        if (r != null) U.tap(row, 18, r);
        return row;
    }

    /** A row with its control underneath (chips, theme tiles). */
    private static LinearLayout block(String icon, int color, String title, String desc, View below) {
        return block(icon, color, title, desc, below, 64);
    }

    /** indent: 64 lines the control up with the row text; 14 gives wide controls (theme tiles) the full card. */
    private static LinearLayout block(String icon, int color, String title, String desc, View below, int indent) {
        LinearLayout b = U.v();
        U.pad(b, 0, 0, 0, 14);
        LinearLayout top = row(icon, color, title, desc, null, null);
        b.addView(top);
        b.addView(below, U.lp(U.MP, U.WC, indent, 0, 14, 0));
        return b;
    }

    private static View chevron() { return U.icon(Icons.NEXT, T.faint, 18); }

    private View toggleRow(String icon, int color, String title, String desc, boolean on, final Flip f) {
        final Toggle t = new Toggle(U.ctx, on);
        final LinearLayout row = row(icon, color, title, desc, t, null);
        U.tap(row, 18, new Runnable() {
            @Override public void run() { if (f.on(!t.on)) t.set(!t.on); }
        });
        // Read as a switch by screen readers: the whole row is the control.
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setCheckable(true);
                info.setChecked(t.on);
                info.setClassName("android.widget.Switch");
            }
        });
        return row;
    }

    private static Flip pref(final String key) {
        return new Flip() { @Override public boolean on(boolean v) { Prefs.put(key, v); return true; } };
    }

    /** Selectable chips in a row that scrolls sideways on narrow phones instead of wrapping awkwardly. */
    private static View chips(String[] labels, int selected, final Pick p) {
        LinearLayout l = U.h();
        for (int k = 0; k < labels.length; k++) {
            final int i = k;
            l.addView(U.chip(labels[k], k == selected, new Runnable() { @Override public void run() { p.pick(i); } }),
                    U.lp(U.WC, U.WC, 0, 0, 8, 0));
        }
        HorizontalScrollView h = new HorizontalScrollView(U.ctx);
        h.setHorizontalScrollBarEnabled(false);
        h.setOverScrollMode(View.OVER_SCROLL_NEVER);
        h.addView(l);
        return h;
    }

    private View timeRow(String icon, String title, String desc, final String key, final int hour) {
        TextView v = U.badge(Fmt.time(Dates.atTime(Dates.today(), hour, 0)), T.accent);
        v.setTextSize(T.SMALL);
        U.pad(v, 10, 5, 10, 5);
        return row(icon, T.accent, title, desc, v, new Runnable() {
            @Override public void run() {
                new TimePickerDialog(a, dialogTheme(), new TimePickerDialog.OnTimeSetListener() {
                    @Override public void onTimeSet(TimePicker p, int h, int m) {
                        // Daily notes are on the hour; nearest hour keeps "21:40" from silently becoming 21:00.
                        Prefs.put(key, (h + (m >= 30 ? 1 : 0)) % 24);
                        Alarms.schedule(a);
                        refresh();
                    }
                }, hour, 0, android.text.format.DateFormat.is24HourFormat(a)).show();
            }
        });
    }

    private static int dialogTheme() {
        if (Build.VERSION.SDK_INT >= 21) return T.dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert;
        return T.dark ? android.R.style.Theme_Holo_Dialog : android.R.style.Theme_Holo_Light_Dialog;
    }

    /** Lets a switch finish its little slide before the page rebuilds. */
    private void later(Runnable r) {
        View v = a.overlay;
        if (v != null) v.postDelayed(r, U.Anim.on ? 200 : 0); else r.run();
    }

    // ---- theme tiles ----

    private static View themeTile(int mode, String name, boolean on, Runnable r) {
        LinearLayout t = U.v();
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        U.pad(t, 4, 8, 4, 8);
        Swatch s = new Swatch(U.ctx, mode, on);
        t.addView(s, U.lp(U.MP, U.dp(52)));
        TextView l = U.tv(name, T.TINY, on ? T.text : T.muted);
        l.setTypeface(on ? U.medium : U.regular);
        l.setGravity(Gravity.CENTER);
        U.ell(l, 2);
        t.addView(l, U.lp(U.MP, U.WC, 0, 6, 0, 0));
        t.setContentDescription(name);
        t.setSelected(on);
        U.tap(t, 14, r);
        return t;
    }

    /** A tiny picture of a theme: its background, two text lines and the brass dot. */
    private static final class Swatch extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final int mode;
        private final boolean on;

        Swatch(Context c, int mode, boolean on) { super(c); this.mode = mode; this.on = on; }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), rad = U.dp(12), in = U.dp(on ? 3 : 1);
            r.set(in, in, w - in, h - in);
            int dark = mode == T.MODE_AMOLED ? 0xFF000000 : 0xFF0E1116, light = 0xFFF6F1E7;
            boolean isLight = mode == T.MODE_LIGHT;
            p.setStyle(Paint.Style.FILL);
            p.setColor(isLight ? light : dark);
            c.drawRoundRect(r, rad, rad, p);
            if (mode == T.MODE_SYSTEM) {
                // Half and half: follows the phone's own light or dark setting. clipRect, not clipPath,
                // because clipPath is not supported on hardware-accelerated canvases before API 18.
                c.save();
                c.clipRect(w / 2f, 0, w, h);
                p.setColor(light);
                c.drawRoundRect(r, rad, rad, p);
                c.restore();
            }
            float x = r.left + U.dp(10), y = r.top + U.dp(14);
            p.setColor(isLight ? 0xFFB7862B : 0xFFE0B04A);
            c.drawCircle(x + U.dp(3), y, U.dp(3.5f), p);
            p.setColor(isLight ? 0x551D1B17 : 0x66ECE7DD);
            if (mode == T.MODE_SYSTEM) p.setColor(0x669AA3AE);
            float lh = U.dp(3);
            r.set(x, y + U.dp(9), Math.min(r.right - U.dp(10), x + U.dp(34)), y + U.dp(9) + lh);
            c.drawRoundRect(r, lh, lh, p);
            r.set(x, y + U.dp(17), Math.min(getWidth() - in - U.dp(10), x + U.dp(22)), y + U.dp(17) + lh);
            c.drawRoundRect(r, lh, lh, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(on ? U.dp(2) : Math.max(1, U.dp(1)));
            p.setColor(on ? T.accent : T.line);
            float o = on ? U.dp(1) : U.dp(0.5f);
            r.set(o, o, w - o, h - o);
            c.drawRoundRect(r, rad + in - o, rad + in - o, p);
        }
    }

    // ---- the switch ----

    /** A small pill switch drawn by hand: framework Switch looks different on every Android version. */
    static final class Toggle extends View {
        boolean on;
        private float f;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        Toggle(Context c, boolean on) {
            super(c);
            this.on = on;
            f = on ? 1 : 0;
        }

        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(U.dp(46), U.dp(28)); }

        void set(boolean v) {
            on = v;
            if (!U.Anim.on) { f = v ? 1 : 0; invalidate(); return; }
            ValueAnimator an = ValueAnimator.ofFloat(f, v ? 1 : 0);
            an.setDuration(180);
            an.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator x) { f = (Float) x.getAnimatedValue(); invalidate(); }
            });
            an.start();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), pad = U.dp(1), rad = (h - 2 * pad) / 2f;
            r.set(pad, pad, w - pad, h - pad);
            p.setStyle(Paint.Style.FILL);
            p.setColor(T.mix(T.dark ? T.line : T.surface2, T.accent, f));
            c.drawRoundRect(r, rad, rad, p);
            if (f < 1) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1, U.dp(1)));
                p.setColor(T.a(T.line, (int) (255 * (1 - f))));
                c.drawRoundRect(r, rad, rad, p);
                p.setStyle(Paint.Style.FILL);
            }
            float tr = rad - U.dp(3.5f), cx = pad + rad + (w - 2 * pad - 2 * rad) * f;
            p.setColor(T.mix(T.muted, T.onAccent, f));
            c.drawCircle(cx, h / 2f, tr, p);
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setCheckable(true);
            info.setChecked(on);
        }
    }

    // ---- actions: look and psychology ----

    /** Back to the phone's language: the old Locale default would otherwise linger until the process dies. */
    @SuppressWarnings("deprecation")
    private static void resetLocale() {
        try {
            Locale sys = Resources.getSystem().getConfiguration().locale;
            Locale.setDefault(sys);
            // Below 4.2 the chosen language was written into the shared Resources (App.localized); undo that too.
            if (Build.VERSION.SDK_INT < 17) {
                Resources r = U.ctx.getApplicationContext().getResources();
                android.content.res.Configuration c = new android.content.res.Configuration(r.getConfiguration());
                c.locale = sys;
                r.updateConfiguration(c, r.getDisplayMetrics());
            }
        } catch (Throwable ignored) { }
    }

    /** Turning fading on starts every open task's clock now, so nothing old vanishes the next morning. */
    private void freshClock() {
        long now = Dates.now();
        for (Item i : st.items) if (i.status == Item.OPEN && i.kind == Item.TASK) i.touched = now;
        App.save(a);
    }

    private void confirmVanish() {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.set_vanish_t), T.H2));
        s.add(U.tv(U.s(R.string.set_vanish_b), T.BODY, T.muted), U.lp(U.MP, U.WC, 0, 8, 0, 18));
        s.add(buttons(U.s(R.string.set_cancel), new Runnable() { @Override public void run() { s.dismiss(); } },
                U.s(R.string.set_vanish_ok), T.coral, new Runnable() {
                    @Override public void run() { if (!s.isOpen()) return; Prefs.put(Prefs.VANISH, true); s.dismiss(); refresh(); }
                }));
    }

    /** Cancel on the left, the act on the right; destructive acts in coral. */
    private static View buttons(String no, Runnable onNo, String yes, int color, Runnable onYes) {
        LinearLayout l = U.h();
        l.addView(U.button(no, 1, onNo), U.weight(1));
        TextView y = U.button(yes, 0, onYes);
        if (color != T.accent) {
            U.bg(y, U.round(color, 22, 0));
            U.tap(y, 22, onYes);
            y.setTextColor(0xFFFFFFFF);
        }
        LinearLayout.LayoutParams lp = U.weight(1);
        lp.leftMargin = U.dp(10);
        l.addView(y, lp);
        return l;
    }

    // ---- reminders ----

    /** Android 13+ asks before an app may notify. Called when reminders are switched on. */
    public static void askNotifications(Activity a) {
        if (Build.VERSION.SDK_INT >= 33 && !Alarms.canNotify(a)) { Prefs.put(NOTIF_ASKED, true); request33(a); }
    }

    /** Once the user has answered the dialog, asking again shows nothing: then only system settings help. */
    private static final String NOTIF_ASKED = "notifAsked";

    @TargetApi(33)
    private static void request33(Activity a) {
        try { a.requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF); } catch (Throwable ignored) { }
    }

    /** Forwarded from MainActivity.onRequestPermissionsResult. */
    public static void onPermission(MainActivity a, int req, String[] perms, int[] results) {
        if (req != REQ_NOTIF) return;
        Alarms.schedule(a);
        a.refresh(a.current());
    }

    private void openNotificationSettings() {
        Intent i;
        if (Build.VERSION.SDK_INT >= 26) i = notif26();
        else i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", a.getPackageName(), null));
        try { a.startActivity(i); } catch (Throwable t) { a.snack(U.s(R.string.set_no_app), null, null); }
    }

    @TargetApi(26)
    private Intent notif26() {
        return new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
    }

    // ---- data: export and import ----

    private void exportBackup() {
        if (Build.VERSION.SDK_INT >= 19 && createDocument()) return;
        File dir = a.getExternalFilesDir(null);
        // Lower case on purpose: the 1.x importer skips files starting with "thekey", so a backup is never re-read as a list.
        String name = BACKUP_PREFIX + Dates.ymd(Dates.now()) + ".json";
        try {
            // Android 4.0-4.3 needs a storage permission for this folder, and some phones have no card at all:
            // then the backup goes out through the share sheet (mail it to yourself, save it to Drive...).
            if (dir == null) throw new Exception("no storage");
            File f = new File(dir, name);
            write(new FileOutputStream(f), st);
            a.snack(U.s(R.string.set_export_path, f.getAbsolutePath()), null, null);
        } catch (Throwable t) {
            if (!shareBackup(name)) a.snack(U.s(R.string.set_export_fail), null, null);
        }
    }

    private boolean shareBackup(String name) {
        try {
            String json = st.toJson().toString();
            if (json.length() > 300000) return false;   // an Intent extra this big would fail to cross processes
            Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, name).putExtra(Intent.EXTRA_TEXT, json);
            a.startActivity(Intent.createChooser(i, U.s(R.string.set_export)));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    @TargetApi(19)
    private boolean createDocument() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, "TheKey-backup-" + Dates.ymd(Dates.now()) + ".json");
        try { a.startActivityForResult(i, REQ_EXPORT); return true; } catch (Throwable t) { return false; }
    }

    private void importBackup() {
        Intent i;
        if (Build.VERSION.SDK_INT >= 19) i = openDocument();
        else {
            i = new Intent(Intent.ACTION_GET_CONTENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
        }
        try { a.startActivityForResult(i, REQ_IMPORT); }
        catch (Throwable t) {
            // No picker (some old phones): fall back to the newest backup exported to the app folder.
            File f = newestExport(a);
            if (f == null) { a.snack(U.s(R.string.set_no_picker), null, null); return; }
            try { confirmReplace(a, new JSONObject(Store.read(f)), false); }
            catch (Throwable e) { a.snack(U.s(R.string.set_import_bad), null, null); }
        }
    }

    @TargetApi(19)
    private static Intent openDocument() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        // Many file managers report .json as text or octet-stream, so accept any file and validate it ourselves.
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/*", "application/octet-stream"});
        return i;
    }

    private static File newestExport(Activity a) {
        File dir = a.getExternalFilesDir(null);
        File[] fs = dir == null ? null : dir.listFiles();
        File best = null;
        if (fs != null) for (File f : fs)
            if (f.getName().startsWith(BACKUP_PREFIX) && (best == null || f.getName().compareTo(best.getName()) > 0)) best = f;
        return best;
    }

    private static void write(OutputStream out, Store st) throws Exception {
        try { out.write(st.toJson().toString().getBytes("UTF-8")); out.flush(); }
        finally { out.close(); }
    }

    /** Forwarded from MainActivity.onActivityResult. */
    public static void onResult(MainActivity a, int req, int res, Intent data) {
        if (req != REQ_EXPORT && req != REQ_IMPORT) return;
        if (res != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (req == REQ_EXPORT) {
            try {
                // "wt" truncates when the picker hands back an existing, longer file; not every provider knows it.
                OutputStream out;
                try { out = a.getContentResolver().openOutputStream(uri, "wt"); }
                catch (Throwable t) { out = a.getContentResolver().openOutputStream(uri); }
                if (out == null) throw new Exception("no stream");
                write(out, a.st);
                a.snack(U.s(R.string.set_export_done), null, null);
            } catch (Throwable t) {
                a.snack(U.s(R.string.set_export_fail), null, null);
            }
            return;
        }
        try {
            InputStream in = a.getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception("no stream");
            confirmReplace(a, new JSONObject(Store.read(in)), false);
        } catch (Throwable t) {
            a.snack(U.s(R.string.set_import_bad), null, null);
        }
    }

    /** Validates a backup, then asks before replacing everything. The current data is copied first. */
    static void confirmReplace(final MainActivity a, final JSONObject o, boolean pre) {
        JSONArray items = o.optJSONArray("items");
        String app = o.optString("app", "thekey");
        int n = 0;
        if (items != null) for (int i = 0; i < items.length(); i++) if (items.optJSONObject(i) != null) n++;
        // Items that aren't objects are skipped on import, so they must not count (or pass) here either.
        if (items == null || !"thekey".equals(app) || n == 0 && items.length() > 0) { a.snack(U.s(R.string.set_import_bad), null, null); return; }
        if (Store.check(o) == 2) { a.snack(U.s(R.string.set_import_newer), null, null); return; }
        long saved = o.optLong("saved", 0);
        String when = saved > 0 ? DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(saved)) : "?";
        if (pre) when += ", " + U.s(R.string.set_restore_pre);
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.set_replace_t), T.H2));
        s.add(U.tv(U.s(R.string.set_replace_b, when, U.plural(R.plurals.set_items_n, n),
                U.plural(R.plurals.set_items_n, a.st.items.size())), T.BODY, T.muted), U.lp(U.MP, U.WC, 0, 8, 0, 18));
        s.add(buttons(U.s(R.string.set_cancel), new Runnable() { @Override public void run() { s.dismiss(); } },
                U.s(R.string.set_replace_ok), T.coral, new Runnable() {
                    // A second tap during the closing slide would import twice and overwrite the pre-import copy.
                    @Override public void run() { if (!s.isOpen()) return; s.dismiss(); replace(a, o); }
                }));
    }

    private static void replace(final MainActivity a, JSONObject o) {
        final Store st = a.st;
        final JSONObject before = st.toJson();
        keepPreImport(st, before);
        st.fromJson(o);
        if (Prefs.fade()) {
            // An older backup's tasks would all look untouched for weeks and fade (or vanish) at once.
            long now = Dates.now();
            for (Item i : st.items) if (i.status == Item.OPEN && i.kind == Item.TASK) i.touched = now;
        }
        st.changed();
        App.save(a);
        Alarms.schedule(a);
        a.snack(U.s(R.string.set_replaced), U.s(R.string.set_undo), new Runnable() {
            @Override public void run() { st.fromJson(before); st.changed(); App.save(a); Alarms.schedule(a); }
        });
    }

    /** One extra file next to the daily backups, so an import can always be walked back later too. */
    private static void keepPreImport(Store st, JSONObject before) {
        try {
            st.save(); // also makes today's daily backup if there is none yet
            File dir = new File(st.file().getParentFile(), "backups");
            dir.mkdirs();
            File pre = new File(dir, "thekey-" + Dates.ymd(Dates.now()) + "-pre.json");
            if (pre.exists()) return; // a second import today keeps the copy of the data from before the first
            FileOutputStream out = new FileOutputStream(pre);
            try { out.write(before.toString().getBytes("UTF-8")); } finally { out.close(); }
        } catch (Throwable ignored) { }
    }

    private void dailyBackups() {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.set_restore), T.H2));
        s.add(U.tv(U.s(R.string.set_restore_d), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 10));
        File[] b = st.backups();
        if (b.length == 0) {
            s.add(U.tv(U.s(R.string.set_restore_none), T.BODY, T.muted), U.lp(U.MP, U.WC, 0, 8, 0, 8));
            return;
        }
        for (int k = b.length - 1; k >= 0; k--) {
            final File f = b[k];
            String name = f.getName();
            final boolean pre = name.endsWith("-pre.json");
            long day = name.length() >= 17 ? Dates.parseYmd(name.substring(7)) : 0;
            String title = day > 0 ? Fmt.day(day) : name;
            int n = -1;
            try { JSONArray a2 = new JSONObject(Store.read(f)).optJSONArray("items"); n = a2 == null ? -1 : a2.length(); }
            catch (Throwable ignored) { }
            String desc = (n >= 0 ? U.plural(R.plurals.set_items_n, n) : "") + (pre ? " · " + U.s(R.string.set_restore_pre) : "");
            s.add(row(pre ? Icons.UNDO : Icons.CAL, T.accent, title, desc, chevron(), new Runnable() {
                @Override public void run() {
                    if (!s.isOpen()) return;
                    s.dismiss();
                    try { confirmReplace(a, new JSONObject(Store.read(f)), pre); }
                    catch (Throwable t) { a.snack(U.s(R.string.set_import_bad), null, null); }
                }
            }), U.lp(U.MP, U.WC));
        }
    }

    private void importLegacy() {
        File dir = a.getExternalFilesDir(null);
        int n = 0;
        try { n = dir == null ? 0 : st.importLegacy(dir); } catch (Throwable ignored) { }
        if (n > 0) {
            Prefs.put(Prefs.ONBOARDED, true);
            st.changed();
            App.save(a);
            a.snack(U.plural(R.plurals.set_legacy_done, n), null, null);
            return;
        }
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.set_legacy), T.H2));
        TextView t = U.tv(U.s(R.string.set_legacy_none, dir == null ? "Android/data/" + a.getPackageName() + "/files"
                : dir.getAbsolutePath()), T.BODY, T.muted);
        t.setTextIsSelectable(true);
        s.add(t, U.lp(U.MP, U.WC, 0, 8, 0, 8));
    }

    // ---- erase ----

    private void erase1() {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.set_erase_t1), T.H2));
        s.add(U.tv(U.s(R.string.set_erase_b1), T.BODY, T.muted), U.lp(U.MP, U.WC, 0, 8, 0, 18));
        s.add(buttons(U.s(R.string.set_cancel), new Runnable() { @Override public void run() { s.dismiss(); } },
                U.s(R.string.set_erase_next), T.coral, new Runnable() {
                    @Override public void run() { if (!s.isOpen()) return; s.dismiss(); erase2(); }
                }));
    }

    private void erase2() {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.set_erase_t2), T.H2));
        s.add(U.tv(U.s(R.string.set_erase_b2), T.BODY, T.coral), U.lp(U.MP, U.WC, 0, 8, 0, 18));
        s.add(buttons(U.s(R.string.set_cancel), new Runnable() { @Override public void run() { s.dismiss(); } },
                U.s(R.string.set_erase_ok), T.coral, new Runnable() {
                    @Override public void run() { if (!s.isOpen()) return; s.dismiss(); eraseAll(); }
                }));
    }

    @android.annotation.SuppressLint("ApplySharedPref") // must be on disk before the restart
    private void eraseAll() {
        st.fromJson(new JSONObject());
        Alarms.schedule(a); // with no items left this cancels every item alarm it set before
        for (File f : st.backups()) f.delete();
        Secrets.clearAll();
        AiScreen.forget(); // the chat lives in memory too; it would come back and be saved again
        Alarms.clearAll(a);
        Prefs.raw().edit().clear().commit();
        // Without this the first-run importer would pull old 1.x files back in on the next start.
        Prefs.put(Prefs.LEGACY_DONE, true);
        resetLocale();
        App.save(a);
        Alarms.schedule(a);
        Widget.update(a);
        a.restart(0); // empty and not onboarded: the introduction greets a fresh start
    }

    // ---- links ----

    private Runnable link(final String url) {
        return new Runnable() {
            @Override public void run() {
                try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Throwable t) { a.snack(U.s(R.string.set_no_app), null, null); }
            }
        };
    }
}
