package com.cahitkarahan.thekey.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Areas;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.QuickParse;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Prefs;

import java.util.Calendar;
import java.util.List;

/**
 * The add/edit sheet. Progressive disclosure: a newcomer sees a title and "when";
 * "More" opens the why, the plan and the numbers. Quick-add text like
 * "call mom tomorrow 6pm !2 ~15m #people" fills the fields as you type.
 */
public final class Editor {
    private final MainActivity a;
    private final Store st;
    private final Item orig, d;
    private final Sheet sheet;
    private EditText title;
    private TextView hint;
    private LinearLayout fields;
    private boolean more;
    /** Saved or deleted: closing the sheet then loses nothing. */
    private boolean handled;
    /** Standard detail: time, area, a goal's measure and deadline show without tapping More. */
    private final boolean std;

    private Editor(MainActivity a, Item it, Item parent, String text) {
        this.a = a;
        this.st = a.st;
        this.orig = it;
        if (it != null) d = it.copy();
        else {
            d = new Item();
            d.kind = Item.TASK;
            if (parent != null) {
                d.parent = parent.id;
                d.area = parent.area;
                if (parent.kind == Item.HABIT) d.kind = Item.TASK;
            }
        }
        std = Prefs.detail() >= 1;
        // Expert opens everything; an item that already holds text in a hidden field opens too, so nothing seems lost.
        more = Prefs.detail() >= 2 || (it != null && (it.why.length() > 0 || it.notes.length() > 0 || it.ifThen.length() > 0
                || it.who.length() > 0 || it.obstacle.length() > 0 || it.partner.length() > 0));
        sheet = a.sheet();
        final Sheet.OnClose prev = sheet.onClose;
        sheet.onClose = new Sheet.OnClose() {
            @Override public void closed() {
                if (prev != null) prev.closed();
                closedUnsaved();
            }
        };
        build(text);
    }

    /**
     * Back, a tap outside or Cancel closed the sheet without saving. A stray back press should
     * never cost what was typed, so offer the whole draft back for a few seconds.
     */
    private void closedUnsaved() {
        if (handled) return;
        final String raw = title.getText().toString().trim();
        boolean lost;
        if (orig == null) lost = raw.length() > 0 && !st.items.contains(d); // AI "break into steps" may have saved it
        else {
            Item now = d.copy();
            now.title = raw;
            lost = !now.toJson().toString().equals(orig.toJson().toString());
        }
        if (!lost) return;
        final boolean wasMore = more;
        a.snack(U.s(R.string.ed_discarded), U.s(R.string.undo), new Runnable() {
            @Override public void run() {
                Editor e = new Editor(a, orig, null, raw);
                e.d.set(d);
                e.more = wasMore;
                e.rebuildFields();
            }
        });
    }

    public static Editor open(MainActivity a, Item it, Item parent, String text) { return new Editor(a, it, parent, text); }

    /** Shows every field at once, as "More" does. */
    public Editor expanded() {
        if (!more) { more = true; syncTitle(); rebuildFields(); }
        return this;
    }

    /** Opens the editor for a new goal (used by the Goals page and onboarding). */
    public static Editor newGoal(MainActivity a, int horizon, String area) { return newGoal(a, horizon, area, null); }

    /** New goal, optionally as a sub-goal of another goal. */
    public static Editor newGoal(MainActivity a, int horizon, String area, Item parent) {
        Editor e = new Editor(a, null, parent, null);
        e.d.kind = Item.GOAL;
        e.d.horizon = horizon;
        e.d.area = area == null ? "" : area;
        e.rebuildFields();
        return e;
    }

    /** New task that becomes today's Key task. */
    public static Editor newKey(MainActivity a) {
        Editor e = new Editor(a, null, null, null);
        e.d.key = true;
        e.d.due = Dates.today();
        e.rebuildFields();
        return e;
    }

    public static Editor newOfKind(MainActivity a, int kind, String list) {
        Editor e = new Editor(a, null, null, null);
        e.d.kind = kind;
        if (list != null) e.d.list = list;
        e.rebuildFields();
        return e;
    }

    private void build(String text) {
        LinearLayout top = U.h();
        TextView head = U.title(U.s(orig == null ? R.string.new_item : R.string.edit_item), T.H3);
        top.addView(head, U.weight(1));
        if (orig != null) top.addView(U.iconBtn(Icons.TRASH, T.coral, U.s(R.string.delete), new Runnable() {
            @Override public void run() { if (!sheet.isOpen()) return; handled = true; sheet.dismiss(); a.delete(orig); }
        }));
        sheet.add(top);

        title = U.field(U.s(R.string.title_hint), true);
        title.setTextSize(T.H3);
        title.setTypeface(U.medium);
        title.setMinLines(1);
        title.setMaxLines(4);
        title.setImeOptions(EditorInfo.IME_ACTION_DONE);
        title.setRawInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setText(text != null ? text : d.title);
        title.setSelection(title.getText().length());
        title.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (id == EditorInfo.IME_ACTION_DONE || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER)) { save(); return true; }
                return false;
            }
        });
        sheet.add(title, U.lp(U.MP, U.WC, 0, 10, 0, 4));
        hint = U.tv("", T.SMALL, T.teal);
        hint.setVisibility(View.GONE);
        sheet.add(hint, U.lp(U.MP, U.WC, 4, 2, 4, 2));
        if (orig == null) {
            title.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
                @Override public void afterTextChanged(Editable s) { preview(); }
            });
            U.showKeyboard(title);
        }

        fields = U.v();
        sheet.add(fields);
        rebuildFields();

        LinearLayout bottom = U.h();
        bottom.addView(U.button(U.s(R.string.cancel), 2, new Runnable() { @Override public void run() { sheet.dismiss(); } }));
        bottom.addView(U.grow());
        bottom.addView(U.button(U.s(R.string.save), 0, new Runnable() { @Override public void run() { save(); } }));
        sheet.add(bottom, U.lp(U.MP, U.WC, 0, 14, 0, 0));
        preview();
    }

    private void preview() {
        if (orig != null) return;
        String s = title.getText().toString();
        QuickParse.Result r = QuickParse.parse(s);
        StringBuilder b = new StringBuilder();
        if (r.due != 0) b.append(Fmt.day(r.due)).append(r.dueTime ? " " + Fmt.time(r.due) : "").append("  ");
        if (r.repeat.length() > 0) b.append("↻ ").append(Fmt.repeat(r.repeat)).append("  ");
        if (r.importance > 0) b.append(stars(r.importance)).append("  ");
        if (r.minutes > 0) b.append("~").append(Fmt.minutes(r.minutes)).append("  ");
        if (r.area.length() > 0) b.append(Fmt.area(r.area)).append("  ");
        if (r.key) b.append("🔑  ");
        for (String t : r.tags) b.append('#').append(t).append("  ");
        if (b.length() > 0) {
            hint.setText(U.s(R.string.understood, b.toString().trim()));
            hint.setVisibility(View.VISIBLE);
        } else hint.setVisibility(View.GONE);
    }

    private static String stars(int imp) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Math.max(1, imp - 2); i++) b.append('!');
        return b.toString();
    }

    void rebuildFields() {
        fields.removeAllViews();
        // kind
        String[] kinds = U.arr(R.array.kinds);
        LinearLayout kr = chipsRow();
        for (int k = 0; k < 4; k++) {
            final int kk = k;
            kr.addView(chip(kinds[k], d.kind == k, new Runnable() {
                @Override public void run() {
                    // a pinned note is not today's Key, and a Key task is not a pinned note
                    if ((d.kind == Item.NOTE) != (kk == Item.NOTE)) d.key = false;
                    d.kind = kk;
                    if (kk == Item.HABIT && d.repeat.length() == 0) d.repeat = "d";
                    if (kk != Item.HABIT && kk != Item.TASK) d.repeat = "";
                    rebuildFields();
                }
            }), chipLp());
        }
        fields.addView(scrollRow(kr), U.lp(U.MP, U.WC, 0, 8, 0, 0));

        if (d.kind == Item.GOAL) goalFields();
        else if (d.kind == Item.HABIT) habitFields();
        else if (d.kind == Item.TASK) taskFields();
        else noteFields();

        View ai = AiUi.editorActions(a, d, new Runnable() {
            @Override public void run() { if (!title.getText().toString().equals(d.title)) title.setText(d.title); rebuildFields(); }
        });
        if (ai != null) fields.addView(ai, U.lp(U.MP, U.WC, 0, 12, 0, 0));

        if (!more) {
            TextView m = U.tv(U.s(R.string.more_options), T.SMALL, T.accent);
            m.setTypeface(U.medium);
            U.pad(m, 4, 12, 4, 6);
            U.tap(m, 10, new Runnable() { @Override public void run() { more = true; syncTitle(); rebuildFields(); } });
            fields.addView(m);
        }
    }

    private void syncTitle() { d.title = title.getText().toString(); }

    // ---- per kind ----

    private void taskFields() {
        whenRow();
        LinearLayout r = chipsRow();
        r.addView(chip("🔑 " + U.s(R.string.key_task), d.key, new Runnable() {
            @Override public void run() { d.key = !d.key; if (d.key && d.due == 0) d.due = Dates.today(); rebuildFields(); }
        }), chipLp());
        r.addView(chip(d.parent != 0 && st.get(d.parent) != null ? "↳ " + st.get(d.parent).title : U.s(R.string.link_goal), d.parent != 0, new Runnable() {
            @Override public void run() { pickGoal(); }
        }), chipLp());
        fields.addView(scrollRow(r), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        if (!more && !std) return;
        minutesRow();
        if (more) {
            importanceRow();
            energyRow();
        }
        areaRow();
        if (!more) return;
        text(R.string.f_ifthen, R.string.f_ifthen_hint, 0);
        text(R.string.f_notes, R.string.f_notes_hint, 1);
        if (Prefs.fade()) fadeRow();
    }

    private void habitFields() {
        repeatRow();
        LinearLayout r = chipsRow();
        r.addView(chip(d.parent != 0 && st.get(d.parent) != null ? "↳ " + st.get(d.parent).title : U.s(R.string.link_goal), d.parent != 0, new Runnable() {
            @Override public void run() { pickGoal(); }
        }), chipLp());
        r.addView(chip(d.dueTime ? "⏰ " + Fmt.time(d.due) : U.s(R.string.set_time), d.dueTime, new Runnable() {
            @Override public void run() { pickTime(); }
        }), chipLp());
        fields.addView(scrollRow(r), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        if (!more && !std) return;
        minutesRow();
        areaRow();
        if (!more) return;
        text(R.string.f_ifthen, R.string.f_ifthen_habit_hint, 0);
        text(R.string.f_identity, R.string.f_identity_hint, 4);
        text(R.string.f_notes, R.string.f_notes_hint, 1);
    }

    private void goalFields() {
        horizonRow();
        areaRow();
        text(R.string.f_why, R.string.f_why_hint, 2);
        if (!more && !std) return;
        measureRow();
        whenRow();
        if (!more) return;
        text(R.string.f_who, R.string.f_who_hint, 4);
        text(R.string.f_obstacle, R.string.f_obstacle_hint, 3);
        text(R.string.f_ifthen, R.string.f_ifthen_goal_hint, 0);
        importanceRow();
        text(R.string.f_partner, R.string.f_partner_hint, 5);
        text(R.string.f_notes, R.string.f_notes_hint, 1);
    }

    private void noteFields() {
        text(R.string.f_notes, R.string.f_notes_hint, 1);
        if (!more) return;
        areaRow();
    }

    // ---- rows ----

    private void whenRow() {
        fields.addView(U.label(U.s(R.string.f_when)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        final long today = Dates.today();
        long[] days = {0, today, Dates.addDays(today, 1), Dates.nextWeekday(7, true), Dates.nextWeekday(2, false)};
        int[] names = {R.string.someday, R.string.today, R.string.tomorrow, R.string.weekend, R.string.next_week};
        for (int i = 0; i < days.length; i++) {
            final long day = days[i];
            boolean on = day == 0 ? d.due == 0 : d.due != 0 && Dates.startOfDay(d.due) == day;
            r.addView(chip(U.s(names[i]), on, new Runnable() {
                @Override public void run() { setDay(day); rebuildFields(); }
            }), chipLp());
        }
        boolean custom = d.due != 0 && !isPreset(d.due, days);
        r.addView(chip(custom ? "📅 " + Fmt.day(d.due) : "📅 " + U.s(R.string.pick_date), custom, new Runnable() {
            @Override public void run() { pickDate(); }
        }), chipLp());
        if (d.due != 0) r.addView(chip(d.dueTime ? "⏰ " + Fmt.time(d.due) : U.s(R.string.set_time), d.dueTime, new Runnable() {
            @Override public void run() { pickTime(); }
        }), chipLp());
        fields.addView(scrollRow(r));
    }

    private static boolean isPreset(long due, long[] days) {
        long sd = Dates.startOfDay(due);
        for (long x : days) if (x != 0 && x == sd) return true;
        return false;
    }

    private void setDay(long day) {
        if (day == 0) { d.due = 0; d.dueTime = false; return; }
        d.due = d.dueTime ? Dates.atTime(day, Dates.hour(d.due), Dates.minute(d.due)) : day;
    }

    private void horizonRow() {
        fields.addView(U.label(U.s(R.string.f_horizon)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        int[] hs = {Item.H_MONTH, Item.H_1Y, Item.H_3Y, Item.H_5Y, Item.H_10Y, Item.H_SOMEDAY};
        for (final int h : hs) r.addView(chip(Fmt.horizon(h), d.horizon == h, new Runnable() {
            @Override public void run() { d.horizon = d.horizon == h ? 0 : h; rebuildFields(); }
        }), chipLp());
        fields.addView(scrollRow(r));
    }

    private void areaRow() {
        fields.addView(U.label(U.s(R.string.f_area)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        for (final String k : Areas.KEYS) r.addView(chip(Fmt.area(k), k.equals(d.area), new Runnable() {
            @Override public void run() { d.area = k.equals(d.area) ? "" : k; rebuildFields(); }
        }), chipLp());
        fields.addView(scrollRow(r));
    }

    private void repeatRow() {
        fields.addView(U.label(U.s(R.string.f_repeat)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        String[] rules = {"d", "wd", "n:2", "w:" + Repeat1.iso(Dates.today())};
        int[] names = {R.string.rep_daily, R.string.rep_weekdays, R.string.rep_every_other, R.string.rep_weekly};
        for (int i = 0; i < rules.length; i++) {
            final String rule = rules[i];
            r.addView(chip(U.s(names[i]), d.repeat.equals(rule), new Runnable() {
                @Override public void run() { d.repeat = rule; rebuildFields(); }
            }), chipLp());
        }
        fields.addView(scrollRow(r));
        // weekday toggles for custom rules
        LinearLayout days = U.h();
        String[] dn = U.arr(R.array.weekdays_short);
        final boolean[] on = new boolean[8];
        if (d.repeat.startsWith("w:")) for (String p : d.repeat.substring(2).split(",")) {
            try { on[Integer.parseInt(p.trim())] = true; } catch (Exception ignored) { }
        } else if (d.repeat.equals("d")) { for (int i = 1; i <= 7; i++) on[i] = true; }
        else if (d.repeat.equals("wd")) { for (int i = 1; i <= 5; i++) on[i] = true; }
        for (int i = 1; i <= 7; i++) {
            final int di = i;
            TextView c = chip(dn[i - 1], on[i], new Runnable() {
                @Override public void run() {
                    on[di] = !on[di];
                    StringBuilder b = new StringBuilder();
                    int n = 0;
                    for (int k = 1; k <= 7; k++) if (on[k]) { if (b.length() > 0) b.append(','); b.append(k); n++; }
                    d.repeat = n == 0 ? "d" : n == 7 ? "d" : b.toString().equals("1,2,3,4,5") ? "wd" : "w:" + b;
                    rebuildFields();
                }
            });
            c.setPadding(0, U.dp(7), 0, U.dp(7));
            LinearLayout.LayoutParams lp = U.weight(1);
            lp.setMargins(U.dp(2), U.dp(6), U.dp(2), 0);
            days.addView(c, lp);
        }
        fields.addView(days);
    }

    private void minutesRow() {
        fields.addView(U.label(U.s(R.string.f_minutes)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        int[] ms = {5, 15, 30, 60, 120, 240};
        for (final int m : ms) r.addView(chip(Fmt.minutes(m), d.minutes == m, new Runnable() {
            @Override public void run() { d.minutes = d.minutes == m ? 0 : m; rebuildFields(); }
        }), chipLp());
        fields.addView(scrollRow(r));
    }

    private void importanceRow() {
        fields.addView(U.label(U.s(R.string.f_importance)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        String[] n = U.arr(R.array.importance);
        for (int i = 1; i <= 5; i++) {
            final int v = i;
            r.addView(chip(n[i - 1], d.importance == v, new Runnable() {
                @Override public void run() { d.importance = d.importance == v ? 0 : v; rebuildFields(); }
            }), chipLp());
        }
        fields.addView(scrollRow(r));
    }

    private void energyRow() {
        fields.addView(U.label(U.s(R.string.f_energy)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        String[] n = U.arr(R.array.energy);
        for (int i = 1; i <= 3; i++) {
            final int v = i;
            r.addView(chip(n[i - 1], d.energy == v, new Runnable() {
                @Override public void run() { d.energy = d.energy == v ? 0 : v; rebuildFields(); }
            }), chipLp());
        }
        fields.addView(scrollRow(r));
    }

    private void fadeRow() {
        fields.addView(U.label(U.s(R.string.f_fade)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = chipsRow();
        int[] ds = {0, 3, 7, 14, 30};
        for (final int x : ds) r.addView(chip(x == 0 ? U.s(R.string.fade_default, Prefs.fadeDays()) : U.s(R.string.n_days, x),
                d.fadeDays == x, new Runnable() {
            @Override public void run() { d.fadeDays = x; rebuildFields(); }
        }), chipLp());
        fields.addView(scrollRow(r));
    }

    private void measureRow() {
        fields.addView(U.label(U.s(R.string.f_measure)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        LinearLayout r = U.h();
        final EditText cur = num(d.current, U.s(R.string.f_current));
        final EditText tgt = num(d.target, U.s(R.string.f_target));
        final EditText unit = U.field(U.s(R.string.f_unit), false);
        unit.setText(d.unit);
        TextWatcher w = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                d.current = parse(cur); d.target = parse(tgt); d.unit = unit.getText().toString().trim();
            }
        };
        cur.addTextChangedListener(w); tgt.addTextChangedListener(w); unit.addTextChangedListener(w);
        r.addView(cur, U.weight(1));
        TextView sl = U.tv("/", T.H3, T.muted);
        U.pad(sl, 6, 0, 6, 0);
        r.addView(sl);
        r.addView(tgt, U.weight(1));
        LinearLayout.LayoutParams ul = U.weight(1.2f);
        ul.leftMargin = U.dp(8);
        r.addView(unit, ul);
        fields.addView(r);
    }

    private EditText num(double v, String hintText) {
        EditText e = U.field(hintText, false);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (v != 0) e.setText(Fmt.num(v));
        return e;
    }

    private static double parse(EditText e) {
        try {
            double v = Double.parseDouble(e.getText().toString().replace(',', '.').trim());
            return Double.isNaN(v) || Double.isInfinite(v) ? 0 : v; // "NaN" and 1e999 parse too
        } catch (Exception x) { return 0; }
    }

    /** Text field bound to a string property. which: 0 ifThen, 1 notes, 2 why, 3 obstacle, 4 who, 5 partner. */
    private void text(int label, int hintRes, final int which) {
        fields.addView(U.label(U.s(label)), U.lp(U.MP, U.WC, 4, 14, 0, 6));
        final EditText e = U.field(U.s(hintRes), true);
        e.setText(get(which));
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { set(which, s.toString()); }
        });
        fields.addView(e);
    }

    private String get(int w) {
        switch (w) { case 0: return d.ifThen; case 1: return d.notes; case 2: return d.why; case 3: return d.obstacle; case 4: return d.who; default: return d.partner; }
    }

    private void set(int w, String v) {
        switch (w) { case 0: d.ifThen = v; break; case 1: d.notes = v; break; case 2: d.why = v; break; case 3: d.obstacle = v; break; case 4: d.who = v; break; default: d.partner = v; }
    }

    // ---- pickers ----

    private int dialogTheme() {
        if (Build.VERSION.SDK_INT >= 21) return T.dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert;
        return T.dark ? android.R.style.Theme_Holo_Dialog : android.R.style.Theme_Holo_Light_Dialog;
    }

    private void pickDate() {
        syncTitle();
        Calendar c = Dates.cal(d.due != 0 ? d.due : Dates.now());
        DatePickerDialog p = new DatePickerDialog(a, dialogTheme(), new DatePickerDialog.OnDateSetListener() {
            @Override public void onDateSet(DatePicker v, int y, int m, int day) {
                Calendar k = Dates.cal(Dates.now());
                k.set(y, m, day, 0, 0, 0);
                k.set(Calendar.MILLISECOND, 0);
                setDay(k.getTimeInMillis());
                rebuildFields();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        p.show();
    }

    private void pickTime() {
        syncTitle();
        long base = d.due != 0 ? d.due : Dates.today();
        int h = d.dueTime ? Dates.hour(base) : 9, m = d.dueTime ? Dates.minute(base) : 0;
        new TimePickerDialog(a, dialogTheme(), new TimePickerDialog.OnTimeSetListener() {
            @Override public void onTimeSet(TimePicker v, int hh, int mm) {
                long day = d.due != 0 ? Dates.startOfDay(d.due) : Dates.today();
                d.due = Dates.atTime(day, hh, mm);
                d.dueTime = true;
                rebuildFields();
            }
        }, h, m, android.text.format.DateFormat.is24HourFormat(a)).show();
    }

    private void pickGoal() {
        syncTitle();
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.link_goal), T.H3), U.lp(U.MP, U.WC, 4, 4, 4, 8));
        s.add(Rows.action(Icons.CLOSE, U.s(R.string.no_goal), new Runnable() {
            @Override public void run() { d.parent = 0; s.dismiss(); rebuildFields(); }
        }));
        List<Item> goals = st.of(Item.GOAL, true);
        for (final Item g : goals) {
            if (orig != null && g.id == orig.id) continue;
            View v = Rows.action(Icons.TARGET, g.title + (g.why.length() > 0 ? "\n" + g.why : ""), new Runnable() {
                @Override public void run() { d.parent = g.id; if (d.area.length() == 0) d.area = g.area; s.dismiss(); rebuildFields(); }
            });
            s.add(v);
        }
        if (goals.isEmpty()) s.add(U.tv(U.s(R.string.no_goals_yet), T.SMALL, T.muted), U.lp(U.MP, U.WC, 6, 6, 6, 6));
    }

    // ---- layout bits ----

    /** A chip that also tells TalkBack whether it is the chosen one (kind, day, area...). */
    private static TextView chip(String text, boolean on, Runnable r) {
        TextView c = U.chip(text, on, r);
        c.setSelected(on);
        return c;
    }

    private LinearLayout chipsRow() { return U.h(); }

    private LinearLayout.LayoutParams chipLp() { return U.lp(U.WC, U.WC, 0, 0, 8, 0); }

    private View scrollRow(LinearLayout r) {
        HorizontalScrollView h = new HorizontalScrollView(a);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(r);
        return h;
    }

    // ---- save ----

    private void save() {
        if (handled || !sheet.isOpen()) return; // a double tap on Save
        String raw = title.getText().toString().trim();
        if (raw.length() == 0) { title.setError(U.s(R.string.title_needed)); return; }
        if (orig == null) {
            QuickParse.Result r = QuickParse.parse(raw);
            r.applyTo(d);
            if (d.title.length() == 0) d.title = raw;
        } else d.title = raw;
        if (d.kind == Item.HABIT && d.repeat.length() == 0) d.repeat = "d";
        if (d.kind != Item.HABIT && d.kind != Item.TASK) d.repeat = "";
        if (d.kind == Item.TASK && d.repeat.length() > 0) d.kind = Item.HABIT;
        if (d.kind == Item.HABIT && d.due != 0 && !d.dueTime) d.due = 0;
        // a note lives on a compass list; without one it would be saved where no page shows it
        if (d.kind == Item.NOTE && d.list.length() == 0) d.list = com.cahitkarahan.thekey.ui.screens.CompassScreen.listFor(st);
        handled = true;
        if (orig == null) {
            if (st.items.contains(d)) st.touch(d); else st.add(d); // AI "break into steps" may have saved it already
            sheet.dismiss();
            a.snack(U.s(R.string.added, Fmt.kind(d.kind).toLowerCase(java.util.Locale.getDefault())), d.kind == Item.GOAL ? U.s(R.string.add_step) : null,
                    d.kind == Item.GOAL ? new Runnable() { @Override public void run() { a.edit(null, d); } } : null);
        } else {
            // Edit in place: screens, the focus timer and undo snapshots keep pointing at the same item.
            orig.set(d);
            if (st.items.contains(orig)) st.touch(orig); else st.add(orig);
            sheet.dismiss();
        }
        st.changed();
        com.cahitkarahan.thekey.sys.Alarms.schedule(a);
    }

    /** Small alias so this file doesn't need the core Repeat import name clash. */
    private static final class Repeat1 {
        static int iso(long t) { return com.cahitkarahan.thekey.core.Repeat.iso(t); }
    }

}
