package com.cahitkarahan.thekey.ui.screens;

import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.Editor;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Rows;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.Sheet;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Compass: the inner map that 1.x kept as plain lists. What energises me, what drains me, the
 * principles I choose, plus any list a person makes (imported 1.x lists are just custom lists).
 */
public final class CompassScreen extends Screen {
    private static final String ON = "turnons", OFF = "turnoffs", RULES = "rules";
    private static final String[] DEFAULTS = {ON, OFF, RULES};
    private static final String[] DEFAULT_EMOJI = {"🔥", "🌧️", "🧭"};
    private static final String[] EMOJI_CHOICES = {"📌", "💡", "❤️", "🎯", "📚", "🌿", "✨", "🙏", "🎵", "🍀", "🏔️", "🛠️"};
    private static final String PREF_SEL = "g_compass_list";

    /** A long list (an imported 1.x list can hold hundreds) shows this many until "show more". */
    private static final int CAP = 60;

    private String draft = "";
    private boolean refocus, showAll;

    @Override public String title() { return U.s(R.string.g_compass_title); }

    @Override public String subtitle() { return U.s(R.string.g_compass_sub); }

    @Override public boolean isTab() { return true; }

    @Override public boolean fab() { return true; }

    @Override public void onFab() { Editor.newOfKind(a, Item.NOTE, sel()); }

    @Override public void headerActions(List<Object[]> out) {
        if (isDefault(sel())) return;
        out.add(new Object[]{Icons.MORE, U.s(R.string.g_list_options), new Runnable() {
            @Override public void run() { listMenu(); }
        }});
    }

    @Override public View build() {
        for (int i = 0; i < DEFAULTS.length; i++) st.ensureList(DEFAULTS[i], "", DEFAULT_EMOJI[i]);
        final String key = sel();
        LinearLayout col = U.v();
        U.pad(col, 16, 4, 16, 96);

        principle(col);
        col.addView(chips(key), U.lp(U.MP, U.WC, -16, 10, -16, 0));

        int d = indexOf(DEFAULTS, key);
        if (d >= 0) {
            TextView intro = U.tv(U.arr(R.array.g_list_intro)[d], T.SMALL, T.muted);
            U.pad(intro, 4, 10, 4, 0);
            col.addView(intro);
        }
        addField(col, key);

        List<Item> notes = st.listItems(key);
        if (notes.isEmpty()) {
            String example = d >= 0 ? U.arr(R.array.g_list_empty)[d] : U.s(R.string.g_list_empty_custom);
            col.addView(Rows.empty(d == 0 ? Icons.BOLT : d == 1 ? Icons.MOON : d == 2 ? Icons.COMPASS : Icons.LEAF, example, U.s(R.string.g_add_first),
                    new Runnable() { @Override public void run() { onFab(); } }));
        } else {
            LinearLayout list = U.v();
            U.bg(list, U.round(T.surface, 18, T.line));
            U.pad(list, 2, 2, 2, 2);
            int shown = 0;
            for (final Item n : notes) {
                if (!showAll && shown++ >= CAP) break;
                View row = Rows.item(a, n, 0);
                // notes get their own menu: pin, move between lists, edit, delete
                row.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) { U.haptic(v); noteMenu(n); return true; }
                });
                list.addView(row);
            }
            col.addView(list, U.lp(U.MP, U.WC, 0, 10, 0, 0));
            if (notes.size() > CAP) {
                TextView m = U.tv(showAll ? U.s(R.string.show_less) : U.s(R.string.n_more, notes.size() - CAP), T.SMALL, T.accent);
                m.setTypeface(U.medium);
                m.setMinHeight(U.dp(44));
                m.setGravity(Gravity.CENTER_VERTICAL);
                U.pad(m, 8, 0, 8, 0);
                U.tap(m, 10, new Runnable() { @Override public void run() { showAll = !showAll; refresh(); } });
                col.addView(m);
            }
            TextView tip = U.tv(U.s(R.string.g_pin_tip), T.TINY, T.faint);
            tip.setGravity(Gravity.CENTER);
            col.addView(tip, U.lp(U.MP, U.WC, 0, 10, 0, 0));
        }
        return U.scroll(col);
    }

    // ---- lists ----

    private String sel() { return listFor(st); }

    /** The list on screen in Compass, where a note made elsewhere (the editor's Note kind) goes. */
    public static String listFor(com.cahitkarahan.thekey.core.Store st) {
        String k = Prefs.s(PREF_SEL, ON);
        for (int i = 0; i < st.lists.length(); i++) {
            JSONObject o = st.lists.optJSONObject(i);
            if (o != null && k.equals(o.optString("k"))) return k;
        }
        return ON;
    }

    private void select(String k) { Prefs.put(PREF_SEL, k); draft = ""; showAll = false; refresh(); }

    private static boolean isDefault(String k) { return indexOf(DEFAULTS, k) >= 0; }

    private static int indexOf(String[] a, String k) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(k)) return i;
        return -1;
    }

    private JSONObject list(String k) {
        for (int i = 0; i < st.lists.length(); i++) {
            JSONObject o = st.lists.optJSONObject(i);
            if (o != null && k.equals(o.optString("k"))) return o;
        }
        return null;
    }

    /** Default lists show their localized name unless the person renamed them. */
    private String name(JSONObject o) {
        String k = o.optString("k"), n = o.optString("n", "");
        int d = indexOf(DEFAULTS, k);
        if (n.length() == 0 && d >= 0) return U.arr(R.array.g_list_names)[d];
        return n.length() > 0 ? n : k;
    }

    private View chips(final String cur) {
        HorizontalScrollView hs = new HorizontalScrollView(U.ctx);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = U.h();
        U.pad(row, 16, 0, 16, 0);
        for (int i = 0; i < st.lists.length(); i++) {
            JSONObject o = st.lists.optJSONObject(i);
            if (o == null) continue;
            final String k = o.optString("k");
            int n = st.listItems(k).size();
            String label = o.optString("e", "") + "  " + name(o) + (n > 0 ? "  " + n : "");
            row.addView(U.chip(label.trim(), k.equals(cur), new Runnable() {
                @Override public void run() { if (!k.equals(cur)) select(k); }
            }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
        }
        TextView add = U.chip("+  " + U.s(R.string.g_new_list), false, new Runnable() {
            @Override public void run() { listSheet(null); }
        });
        add.setTextColor(T.accent);
        row.addView(add);
        hs.addView(row);
        return hs;
    }

    /** One of the person's own principles each day; repetition is how a rule becomes a habit. */
    private void principle(LinearLayout col) {
        List<Item> rules = st.listItems(RULES);
        if (rules.isEmpty()) return;
        Item r = rules.get((int) ((Dates.today() / Dates.DAY) % rules.size()));
        LinearLayout c = U.card();
        U.bg(c, U.round(T.a(T.accent, T.dark ? 22 : 28), 18, T.a(T.accent, 90)));
        LinearLayout top = U.h();
        top.addView(U.icon(Icons.COMPASS, T.accent, 16));
        TextView l = U.label(U.s(R.string.g_principle_today));
        l.setTextColor(T.accent);
        top.addView(l, U.lp(U.WC, U.WC, 6, 0, 0, 0));
        c.addView(top);
        TextView q = U.tv(r.title, T.H3, T.text);
        q.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        q.setLineSpacing(0, 1.15f);
        c.addView(q, U.lp(U.MP, U.WC, 0, 8, 0, 2));
        U.tap(c, 18, new Runnable() { @Override public void run() { if (!RULES.equals(sel())) select(RULES); } });
        col.addView(c, U.lp(U.MP, U.WC, 0, 8, 0, 0));
    }

    /** Fast capture: a note is one line, so no dates or tags are parsed here. */
    private void addField(LinearLayout col, final String key) {
        LinearLayout bar = U.h();
        U.bg(bar, U.round(T.surface2, 16, T.line));
        U.pad(bar, 14, 2, 4, 2);
        final EditText e = new EditText(U.ctx);
        JSONObject o = list(key);
        e.setHint(U.s(R.string.g_note_hint, o == null ? "" : name(o)));
        e.setHintTextColor(T.faint);
        e.setTextColor(T.text);
        e.setTextSize(T.BODY);
        e.setSingleLine(true);
        e.setBackgroundColor(0);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        e.setText(draft);
        e.setSelection(draft.length());
        e.setPadding(0, U.dp(12), 0, U.dp(12));
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { draft = s.toString(); }
        });
        final Runnable add = new Runnable() {
            @Override public void run() {
                String s = e.getText().toString().trim();
                if (s.length() == 0) { onFab(); return; }
                Item it = new Item();
                it.kind = Item.NOTE;
                it.list = key;
                it.title = s;
                st.add(it);
                draft = "";
                refocus = true;
                st.changed();
            }
        };
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) {
                if (id == EditorInfo.IME_ACTION_DONE || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_DOWN)) {
                    // Done on an empty field just closes the keyboard; the + button opens the full editor
                    if (e.getText().toString().trim().length() == 0) U.hideKeyboard(e); else add.run();
                    return true;
                }
                return false;
            }
        });
        bar.addView(e, U.weight(1));
        if (refocus) { refocus = false; U.showKeyboard(e); }
        bar.addView(U.iconBtn(Icons.PLUS, T.accent, U.s(R.string.g_add_note), add));
        col.addView(bar, U.lp(U.MP, U.WC, 0, 12, 0, 0));
    }

    // ---- sheets ----

    private void noteMenu(final Item n) {
        final Sheet s = a.sheet();
        TextView head = U.title(n.title, T.H3);
        U.ell(head, 2);
        s.add(head, U.lp(U.MP, U.WC, 4, 4, 4, 10));
        s.add(Rows.action(Icons.KEY, U.s(n.key ? R.string.g_unpin : R.string.g_pin), new Runnable() {
            @Override public void run() { if (!s.isOpen()) return; n.key = !n.key; st.touch(n); st.changed(); s.dismiss(); }
        }));
        if (st.lists.length() > 1) {
            s.add(Rows.action(Icons.NEXT, U.s(R.string.g_move_to), new Runnable() {
                @Override public void run() { if (!s.isOpen()) return; s.dismiss(); moveSheet(n); }
            }));
        }
        s.add(Rows.action(Icons.EDIT, U.s(R.string.g_edit), new Runnable() {
            @Override public void run() { if (!s.isOpen()) return; s.dismiss(); a.edit(n, null); }
        }));
        s.add(Rows.action(Icons.TRASH, U.s(R.string.g_delete), new Runnable() {
            @Override public void run() { if (!s.isOpen()) return; s.dismiss(); a.delete(n); }
        }));
    }

    private void moveSheet(final Item n) {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.g_move_to), T.H3), U.lp(U.MP, U.WC, 4, 4, 4, 10));
        for (int i = 0; i < st.lists.length(); i++) {
            JSONObject o = st.lists.optJSONObject(i);
            if (o == null) continue;
            final String k = o.optString("k");
            if (k.equals(n.list)) continue;
            final String nm = name(o);
            TextView row = U.tv(o.optString("e", "") + "   " + nm, T.BODY, T.text);
            row.setMinHeight(U.dp(48));
            row.setGravity(Gravity.CENTER_VERTICAL);
            U.pad(row, 8, 0, 8, 0);
            U.tap(row, 12, new Runnable() {
                @Override public void run() {
                    if (!s.isOpen()) return; // a second tap would make Undo "move" it back to the same list
                    final String from = n.list;
                    n.list = k;
                    st.touch(n);
                    st.changed();
                    s.dismiss();
                    a.snack(U.s(R.string.g_moved_to, nm), U.s(R.string.g_undo), new Runnable() {
                        @Override public void run() { n.list = from; st.touch(n); st.changed(); }
                    });
                }
            });
            s.add(row);
        }
    }

    /** New list (o == null) or rename an existing one: an emoji and a name. */
    private void listSheet(final JSONObject o) {
        final Sheet s = a.sheet();
        s.add(U.title(U.s(o == null ? R.string.g_new_list : R.string.g_rename_list), T.H2));
        if (o == null) s.add(U.tv(U.s(R.string.g_new_list_body), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 0));
        final String[] emoji = {o == null ? EMOJI_CHOICES[0] : o.optString("e", EMOJI_CHOICES[0])};
        final LinearLayout grid = U.h();
        final Runnable[] paint = new Runnable[1];
        paint[0] = new Runnable() {
            @Override public void run() {
                grid.removeAllViews();
                for (final String e : EMOJI_CHOICES) {
                    TextView t = U.tv(e, T.H3, T.text);
                    t.setGravity(Gravity.CENTER);
                    if (e.equals(emoji[0])) U.bg(t, U.round(T.a(T.accent, 60), 12, T.accent));
                    t.setContentDescription(e);
                    U.tap(t, 12, new Runnable() { @Override public void run() { emoji[0] = e; paint[0].run(); } });
                    grid.addView(t, U.lp(U.dp(44), U.dp(44), 0, 0, 4, 0));
                }
            }
        };
        paint[0].run();
        HorizontalScrollView hs = new HorizontalScrollView(U.ctx);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(grid);
        s.add(hs, U.lp(U.MP, U.WC, 0, 14, 0, 0));
        final EditText f = U.field(U.s(R.string.g_list_name_hint), false);
        if (o != null) f.setText(name(o));
        s.add(f, U.lp(U.MP, U.WC, 0, 12, 0, 0));
        final Runnable save = new Runnable() {
            @Override public void run() {
                if (!s.isOpen()) return; // a double tap on Create made two lists
                String nm = f.getText().toString().trim();
                if (nm.length() == 0) { f.setError(U.s(R.string.g_list_name_needed)); return; }
                s.dismiss();
                if (o == null) {
                    String k = "u" + Dates.now();
                    st.ensureList(k, nm, emoji[0]);
                    Prefs.put(PREF_SEL, k);
                } else {
                    try { o.put("n", nm); o.put("e", emoji[0]); } catch (Exception ignored) { }
                }
                st.changed();
            }
        };
        f.setImeOptions(EditorInfo.IME_ACTION_DONE);
        f.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent e) { save.run(); return true; }
        });
        LinearLayout bottom = U.h();
        bottom.addView(U.button(U.s(R.string.g_cancel), 2, new Runnable() { @Override public void run() { s.dismiss(); } }));
        bottom.addView(U.grow());
        bottom.addView(U.button(U.s(o == null ? R.string.g_create : R.string.g_save), 0, save));
        s.add(bottom, U.lp(U.MP, U.WC, 0, 14, 0, 0));
        if (o == null) U.showKeyboard(f);
    }

    private void listMenu() {
        final JSONObject o = list(sel());
        if (o == null) return;
        final Sheet s = a.sheet();
        TextView head = U.title(o.optString("e", "") + "  " + name(o), T.H3);
        s.add(head, U.lp(U.MP, U.WC, 4, 4, 4, 10));
        s.add(Rows.action(Icons.EDIT, U.s(R.string.g_rename_list), new Runnable() {
            @Override public void run() { if (!s.isOpen()) return; s.dismiss(); listSheet(o); }
        }));
        s.add(Rows.action(Icons.TRASH, U.s(R.string.g_delete_list), new Runnable() {
            @Override public void run() { if (!s.isOpen()) return; s.dismiss(); confirmDelete(o); }
        }));
    }

    private void confirmDelete(final JSONObject o) {
        final String k = o.optString("k");
        final int n = st.listItems(k).size();
        final Sheet s = a.sheet();
        s.add(U.title(U.s(R.string.g_delete_list_q, name(o)), T.H3));
        s.add(U.tv(n == 0 ? U.s(R.string.g_delete_list_empty) : U.plural(R.plurals.g_delete_list_notes, n), T.SMALL, T.muted),
                U.lp(U.MP, U.WC, 0, 6, 0, 0));
        LinearLayout bottom = U.h();
        bottom.addView(U.button(U.s(R.string.g_cancel), 2, new Runnable() { @Override public void run() { s.dismiss(); } }));
        bottom.addView(U.grow());
        TextView del = U.button(U.s(R.string.g_delete), 0, new Runnable() {
            @Override public void run() { if (!s.isOpen()) return; s.dismiss(); deleteList(o); }
        });
        U.bg(del, U.press(U.round(T.coral, 22, 0), 22));
        del.setTextColor(0xFFFFFFFF);
        bottom.addView(del);
        s.add(bottom, U.lp(U.MP, U.WC, 0, 16, 0, 0));
    }

    /** Removes the list and its notes; undo puts both back where they were. */
    private void deleteList(final JSONObject o) {
        final String k = o.optString("k");
        final List<Item> gone = new ArrayList<Item>();
        for (Item it : st.listItems(k)) gone.addAll(st.remove(it));
        final JSONArray before = st.lists;
        JSONArray after = new JSONArray(); // JSONArray.remove is API 19, so copy instead
        for (int i = 0; i < before.length(); i++) {
            JSONObject x = before.optJSONObject(i);
            if (x != null && x != o) after.put(x);
        }
        st.lists = after;
        Prefs.put(PREF_SEL, ON);
        st.changed();
        a.snack(U.s(R.string.g_list_deleted), U.s(R.string.g_undo), new Runnable() {
            @Override public void run() {
                st.lists = before;
                st.restore(gone);
                Prefs.put(PREF_SEL, k);
                st.changed();
            }
        });
    }
}
