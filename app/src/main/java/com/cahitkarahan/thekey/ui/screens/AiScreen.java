package com.cahitkarahan.thekey.ui.screens;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.ai.AiCancel;
import com.cahitkarahan.thekey.ai.AiClient;
import com.cahitkarahan.thekey.ai.AiConfig;
import com.cahitkarahan.thekey.ai.AiException;
import com.cahitkarahan.thekey.ai.AiFeatures;
import com.cahitkarahan.thekey.ai.AiMessage;
import com.cahitkarahan.thekey.ai.AiProvider;
import com.cahitkarahan.thekey.ai.AiStream;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.ui.AiUi;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * "Ask AI": a chat with the user's planning partner. Without AI set up it is an inviting
 * setup page. Replies stream in; changes the assistant proposes arrive as a checklist the
 * user approves, applied through the store with Undo. The conversation lives in memory
 * (and the last 30 messages in Prefs) so leaving the page doesn't lose it.
 */
public final class AiScreen extends Screen {
    private static final String CHAT_PREF = "aiChat";
    private static final int KEEP = 30, SEND = 20;

    /** One chat turn. raw keeps the model's full text (with its actions block) for context. */
    static final class Msg {
        final String role;
        String raw = "", text = "";
        List<AiFeatures.Action> actions = new ArrayList<AiFeatures.Action>();
        boolean[] picked;
        boolean applied;
        int state;                       // 0 done, 1 streaming, 2 error, 3 stopped
        AiException err;

        Msg(String role) { this.role = role; }

        boolean user() { return AiMessage.USER.equals(role); }
    }

    private static final List<Msg> history = new ArrayList<Msg>();
    private static boolean loaded;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private String draft = "";
    private AiCancel cancel;
    private Msg streaming;
    private TextView streamView;
    private boolean alive;

    private ScrollView scroll;
    private LinearLayout list;
    private EditText input;
    private ImageView sendBtn;
    private View chips;

    @Override public String title() { return U.s(R.string.ai_title); }

    @Override public String subtitle() {
        if (!AiUi.ready()) return null;
        AiConfig c = AiUi.config();
        AiProvider p = AiProvider.byId(c.providerId);
        String model = c.model != null && c.model.length() > 0 ? c.model : p != null ? p.defaultModel : "";
        return (p != null ? p.name : "") + (model.length() > 0 ? "  \u00B7  " + model : "");
    }

    @Override public boolean isTab() { return false; }

    @Override public void headerActions(List<Object[]> out) {
        if (!AiUi.ready()) return;
        out.add(new Object[]{Icons.TRASH, U.s(R.string.ai_clear), new Runnable() { @Override public void run() { clear(); } }});
        out.add(new Object[]{Icons.SLIDERS, U.s(R.string.ai_settings), new Runnable() {
            @Override public void run() { AiUi.settingsSheet(a); }
        }});
    }

    @Override public void onShow() { alive = true; }

    @Override public void onHide() {
        alive = false;
        stop();
    }

    @Override public View build() {
        if (!loaded) { loaded = true; load(); }
        return AiUi.ready() ? chat() : setup();
    }

    // ------------------------------------------------------------------ setup page

    private View setup() {
        list = null;
        sendBtn = null;
        LinearLayout col = U.v();
        U.pad(col, 16, 8, 16, 40);

        LinearLayout hero = U.v();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView spark = U.icon(Icons.SPARK, T.violet, 34);
        U.pad(spark, 14);
        U.bg(spark, U.oval(T.a(T.violet, T.dark ? 40 : 30)));
        hero.addView(spark, U.lp(U.dp(64), U.dp(64)));
        TextView h = U.title(U.s(R.string.ai_setup_title), T.H2);
        h.setGravity(Gravity.CENTER);
        hero.addView(h, U.lp(U.MP, U.WC, 0, 14, 0, 0));
        TextView b = U.tv(U.s(R.string.ai_setup_body), T.BODY, T.muted);
        b.setGravity(Gravity.CENTER);
        hero.addView(b, U.lp(U.MP, U.WC, 8, 8, 8, 0));
        col.addView(hero, U.lp(U.MP, U.WC, 0, 8, 0, 18));

        LinearLayout ex = U.card();
        ex.addView(U.label(U.s(R.string.ai_setup_can)));
        String[] icons = {Icons.TARGET, Icons.PLAN, Icons.BOLT, Icons.SORT, Icons.REVIEW};
        String[] lines = U.arr(R.array.ai_examples);
        for (int i = 0; i < lines.length && i < icons.length; i++) {
            LinearLayout r = U.h();
            U.pad(r, 0, 10, 0, 0);
            r.addView(U.icon(icons[i], T.violet, 20));
            TextView t = U.tv(lines[i], T.BODY, T.text);
            r.addView(t, U.lp(0, U.WC, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            ex.addView(r);
        }
        col.addView(ex);
        col.addView(U.tv(U.s(R.string.ai_setup_byok), T.SMALL, T.muted), U.lp(U.MP, U.WC, 4, 14, 4, 4));

        final TextView cta = AiUi.violetButton(U.s(R.string.ai_start), new Runnable() {
            @Override public void run() { if (AiUi.ready()) a.refresh(AiScreen.this); }
        });
        final TextView ctaHint = U.tv("", T.SMALL, T.muted);
        ctaHint.setGravity(Gravity.CENTER);
        Runnable sync = new Runnable() {
            @Override public void run() {
                boolean ok = AiUi.ready();
                cta.setEnabled(ok);
                cta.setAlpha(ok ? 1f : 0.45f);
                ctaHint.setText(U.s(ok ? R.string.ai_start_ready : R.string.ai_start_hint));
            }
        };
        col.addView(AiUi.settingsSection(a, sync), U.lp(U.MP, U.WC, 0, 4, 0, 0));
        col.addView(cta, U.lp(U.MP, U.WC, 0, 18, 0, 0));
        col.addView(ctaHint, U.lp(U.MP, U.WC, 0, 8, 0, 0));
        sync.run();
        return U.scroll(col);
    }

    // ------------------------------------------------------------------ chat page

    private View chat() {
        LinearLayout root = U.v();
        list = U.v();
        U.pad(list, 16, 8, 16, 16);
        scroll = U.scroll(list);
        root.addView(scroll, new LinearLayout.LayoutParams(U.MP, 0, 1f));
        chips = suggestions();
        root.addView(chips, U.lp(U.MP, U.WC));
        root.addView(U.divider());
        root.addView(bar(), U.lp(U.MP, U.WC));
        renderList();
        syncBar();
        return root;
    }

    private View suggestions() {
        LinearLayout r = U.h();
        U.pad(r, 16, 6, 8, 8);
        for (final String s : U.arr(R.array.ai_suggestions)) {
            r.addView(AiUi.aiChip(s, new Runnable() { @Override public void run() { send(s); } }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
        }
        HorizontalScrollView h = new HorizontalScrollView(U.ctx);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(r);
        return h;
    }

    /** Input bar pinned under the list; the activity pads the page above the keyboard. */
    private View bar() {
        LinearLayout bar = U.h();
        bar.setBackgroundColor(T.surface);
        U.pad(bar, 12, 8, 6, 8);
        bar.setGravity(Gravity.BOTTOM);
        input = U.field(U.s(R.string.ai_input_hint), true);
        input.setMinLines(1);
        input.setMaxLines(5);
        U.bg(input, U.round(T.surface2, 22, T.line));
        U.pad(input, 16, 10, 16, 10);
        input.setText(draft);
        input.setSelection(draft.length());
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void onTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void afterTextChanged(Editable e) { draft = e.toString(); syncBar(); }
        });
        bar.addView(input, U.weight(1));
        sendBtn = U.iconBtn(Icons.SEND, T.violet, U.s(R.string.ai_send), new Runnable() {
            @Override public void run() {
                if (cancel != null) { stop(); return; }
                String t = draft.trim();
                if (t.length() > 0) send(t);
            }
        });
        bar.addView(sendBtn, U.lp(U.dp(48), U.dp(48), 4, 0, 0, 0));
        return bar;
    }

    private void syncBar() {
        if (sendBtn == null) return;
        boolean busy = cancel != null;
        sendBtn.setImageDrawable(Icons.get(busy ? Icons.CLOSE : Icons.SEND, busy ? T.coral : T.violet));
        sendBtn.setContentDescription(U.s(busy ? R.string.ai_stop : R.string.ai_send));
        sendBtn.setAlpha(busy || draft.trim().length() > 0 ? 1f : 0.4f);
        if (chips != null) chips.setVisibility(!busy && draft.trim().length() == 0 ? View.VISIBLE : View.GONE);
    }

    private void renderList() {
        if (list == null) return;
        list.removeAllViews();
        streamView = null;
        if (history.isEmpty()) list.addView(welcome());
        for (int i = 0; i < history.size(); i++) list.addView(bubble(history.get(i), i == history.size() - 1));
        toBottom();
    }

    private void toBottom() {
        if (scroll == null) return;
        final ScrollView s = scroll;
        s.post(new Runnable() { @Override public void run() { s.fullScroll(View.FOCUS_DOWN); } });
    }

    private View welcome() {
        LinearLayout l = U.v();
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        U.pad(l, 16, 40, 16, 16);
        ImageView spark = U.icon(Icons.SPARK, T.violet, 30);
        U.pad(spark, 12);
        U.bg(spark, U.oval(T.a(T.violet, T.dark ? 40 : 30)));
        l.addView(spark, U.lp(U.dp(56), U.dp(56)));
        TextView h = U.title(U.s(R.string.ai_welcome), T.H2);
        h.setGravity(Gravity.CENTER);
        l.addView(h, U.lp(U.MP, U.WC, 0, 14, 0, 0));
        TextView b = U.tv(U.s(R.string.ai_welcome_body, AiUi.providerName()), T.SMALL, T.muted);
        b.setGravity(Gravity.CENTER);
        l.addView(b, U.lp(U.MP, U.WC, 0, 6, 0, 0));
        return l;
    }

    private int maxBubble() { return (int) (U.ctx.getResources().getDisplayMetrics().widthPixels * 0.82f); }

    private View bubble(final Msg m, boolean last) {
        LinearLayout row = U.v();
        row.setGravity(m.user() ? Gravity.END : Gravity.START);
        U.pad(row, 0, 6, 0, 6);
        if (m.user()) {
            TextView t = U.tv(m.text, T.BODY, T.text);
            t.setMaxWidth(maxBubble());
            t.setTextIsSelectable(true);
            U.pad(t, 14, 10, 14, 10);
            U.bg(t, bubbleBg(true));
            row.addView(t, U.lp(U.WC, U.WC));
            return row;
        }
        LinearLayout b = U.v();
        U.pad(b, 14, 10, 14, 10);
        U.bg(b, bubbleBg(false));
        row.addView(b, U.lp(U.WC, U.WC));
        String text = m.state == 1 ? AiFeatures.visibleText(m.raw) : m.text;
        if (m.state == 1 && text.length() == 0) {
            b.addView(AiUi.thinking(U.s(R.string.ai_thinking), null));
            streamView = U.tv("", T.BODY, T.text);       // placeholder until the first words arrive
            streamView.setVisibility(View.GONE);
            b.addView(streamView);
        } else if (text.length() > 0) {
            TextView t = U.tv(format(text), T.BODY, T.text);
            t.setMaxWidth(maxBubble());
            t.setTextIsSelectable(m.state != 1);
            t.setLineSpacing(U.dp(2), 1f);
            b.addView(t);
            if (m.state == 1) streamView = t;
        }
        if (m.state == 3) b.addView(U.tv(U.s(R.string.ai_stopped), T.TINY, T.muted), U.lp(U.WC, U.WC, 0, 4, 0, 0));
        if (m.state == 2 && m.err != null) {
            if (text.length() == 0) b.setVisibility(View.GONE);
            row.addView(AiUi.errorView(a, m.err, last ? new Runnable() { @Override public void run() { retry(); } } : null),
                    U.lp(U.MP, U.WC, 0, 6, 0, 0));
        }
        View card = m.state == 0 && !m.actions.isEmpty() ? actionsCard(m) : null;
        if (card != null) row.addView(card, U.lp(U.MP, U.WC, 0, 8, 0, 0));
        return row;
    }

    /** Round bubbles with one tight corner toward the speaker; the user's in the AI color. */
    private static GradientDrawable bubbleBg(boolean user) {
        GradientDrawable g = user ? U.round(T.a(T.violet, T.dark ? 56 : 40), 18, 0) : U.round(T.surface, 18, T.line);
        float r = U.dp(18), t = U.dp(6);
        g.setCornerRadii(user ? new float[]{r, r, r, r, t, t, r, r} : new float[]{t, t, r, r, r, r, r, r});
        return g;
    }

    /** Light markdown: **bold**, "- " bullets, "# " headings as bold lines. */
    static CharSequence format(String s) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        String[] lines = s.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i], trimmed = l.trim();
            boolean head = false;
            if (trimmed.startsWith("#")) { l = trimmed.replaceFirst("^#+\\s*", ""); head = true; }
            else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) l = "\u2022 " + trimmed.substring(2);
            int start = out.length(), k = 0;
            while (k < l.length()) {
                int bo = l.indexOf("**", k);
                int bc = bo < 0 ? -1 : l.indexOf("**", bo + 2);
                if (bo < 0 || bc < 0) { out.append(l.substring(k)); break; }
                out.append(l.substring(k, bo));
                int bs = out.length();
                out.append(l.substring(bo + 2, bc));
                out.setSpan(new StyleSpan(Typeface.BOLD), bs, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                k = bc + 2;
            }
            if (head && out.length() > start) out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (i < lines.length - 1) out.append('\n');
        }
        return out;
    }

    // ------------------------------------------------------------------ proposed changes

    /** The proposal as a checklist; null when nothing in it still applies (an old proposal after the data moved on). */
    private View actionsCard(final Msg m) {
        LinearLayout c = U.v();
        int shown = 0;
        U.pad(c, 14, 12, 14, 12);
        U.bg(c, U.round(T.a(T.violet, T.dark ? 18 : 12), 18, T.a(T.violet, 90)));
        LinearLayout head = U.h();
        head.addView(U.icon(m.applied ? Icons.CHECK : Icons.SPARK, m.applied ? T.teal : T.violet, 18));
        TextView l = U.label(U.s(m.applied ? R.string.ai_changes_applied : R.string.ai_changes));
        head.addView(l, U.lp(0, U.WC, 8, 0, 0, 0));
        ((LinearLayout.LayoutParams) l.getLayoutParams()).weight = 1;
        c.addView(head);
        Map<String, String> refs = new HashMap<String, String>();
        if (m.picked == null || m.picked.length != m.actions.size()) {
            m.picked = new boolean[m.actions.size()];
            for (int i = 0; i < m.picked.length; i++) m.picked[i] = true;
        }
        for (int i = 0; i < m.actions.size(); i++) {
            final int k = i;
            String d = describe(m.actions.get(i), st, refs);
            if (d == null) continue;
            shown++;
            if (m.applied) {
                TextView t = U.tv((m.picked[i] ? "\u2713  " : "\u2013  ") + d, T.SMALL, m.picked[i] ? T.text : T.faint);
                c.addView(t, U.lp(U.MP, U.WC, 0, 8, 0, 0));
            } else {
                c.addView(AiUi.check(d, m.picked[i], new CompoundButton.OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(CompoundButton b, boolean on) { m.picked[k] = on; }
                }), U.lp(U.MP, U.WC, 0, 4, 0, 0));
            }
        }
        if (shown == 0 && !m.applied) return null;
        if (!m.applied) c.addView(AiUi.violetButton(U.s(R.string.ai_apply_selected), new Runnable() {
            @Override public void run() { apply(m); }
        }), U.lp(U.MP, U.WC, 0, 10, 0, 0));
        return c;
    }

    /** A proposed change in plain words, or null when it no longer makes sense (item gone, no change). */
    static String describe(AiFeatures.Action x, Store st, Map<String, String> refs) {
        JSONObject f = x.fields;
        if (AiFeatures.OP_ADD.equals(x.op)) {
            Item n = new Item();
            n.kind = Item.TASK;
            AiFeatures.applyFields(n, f, st, null);
            if (n.title.length() == 0) return null;
            if (x.ref.length() > 0) refs.put(x.ref, n.title);
            StringBuilder b = new StringBuilder(U.s(R.string.ai_act_add, Fmt.kind(n.kind).toLowerCase(java.util.Locale.getDefault()), n.title));
            List<String> extra = new ArrayList<String>();
            if (n.due > 0) extra.add(Fmt.day(n.due));
            else if (n.horizon > 0) extra.add(Fmt.horizon(n.horizon));
            if (n.minutes > 0) extra.add(Fmt.minutes(n.minutes));
            if (n.repeat.length() > 0) extra.add(Fmt.repeat(n.repeat));
            Object p = f.opt("parent");
            String parent = p instanceof String && refs.containsKey(((String) p).trim()) ? refs.get(((String) p).trim())
                    : n.parent != 0 && st.get(n.parent) != null ? st.get(n.parent).title : null;
            if (parent != null) extra.add(U.s(R.string.ai_under, parent));
            if (n.key) extra.add(U.s(R.string.key_task));
            return join(b, extra);
        }
        Item it = st.get(x.id);
        if (it == null) return null;
        if (AiFeatures.OP_COMPLETE.equals(x.op))
            return it.status == Item.OPEN && !(it.kind == Item.HABIT && st.doneToday(it)) ? U.s(R.string.ai_act_done, it.title) : null;
        if (AiFeatures.OP_DELETE.equals(x.op)) {
            int kids = 0;
            for (Item c : st.items) if (c.parent == it.id) kids++;
            return kids > 0 ? U.plural(R.plurals.ai_act_delete_all, kids, it.title, kids) : U.s(R.string.ai_act_delete, it.title);
        }
        // update / move: say exactly what differs
        Item c = it.copy();
        if (!AiFeatures.applyFields(c, f, st, null)) return null;
        List<String> ch = new ArrayList<String>();
        String[] energy = U.arr(R.array.energy);
        if (!c.title.equals(it.title)) ch.add(U.s(R.string.ai_ch_title, c.title));
        if (c.due != it.due) ch.add(c.due == 0 ? U.s(R.string.ai_ch_no_date) : U.s(R.string.ai_ch_due, Fmt.day(c.due)));
        if (c.horizon != it.horizon) ch.add(Fmt.horizon(c.horizon));
        if (c.minutes != it.minutes) ch.add(Fmt.minutes(c.minutes));
        if (c.importance != it.importance) ch.add(U.s(R.string.ai_ch_importance, c.importance));
        if (c.energy != it.energy) ch.add(U.s(R.string.ai_ch_energy, energy[Math.max(1, Math.min(c.energy, energy.length)) - 1]));
        if (!c.area.equals(it.area)) ch.add(Fmt.area(c.area));
        if (c.parent != it.parent) ch.add(c.parent == 0 || st.get(c.parent) == null ? U.s(R.string.ai_ch_no_goal)
                : U.s(R.string.ai_under, st.get(c.parent).title));
        if (!c.why.equals(it.why)) ch.add(U.s(R.string.ai_ch_why));
        if (!c.repeat.equals(it.repeat)) ch.add(c.repeat.length() == 0 ? U.s(R.string.ai_ch_no_repeat) : Fmt.repeat(c.repeat));
        if (c.key != it.key) ch.add(U.s(c.key ? R.string.ai_ch_key : R.string.ai_ch_not_key));
        if (c.kind != it.kind) ch.add(Fmt.kind(c.kind));
        if (c.target != it.target || !c.unit.equals(it.unit)) ch.add(U.s(R.string.ai_target, Fmt.num(c.target), c.unit).trim());
        if (ch.isEmpty()) return null;
        StringBuilder b = new StringBuilder(U.s(AiFeatures.OP_MOVE.equals(x.op) ? R.string.ai_act_move : R.string.ai_act_update, it.title));
        return join(b, ch);
    }

    private static String join(StringBuilder b, List<String> parts) {
        for (int i = 0; i < parts.size(); i++) b.append(i == 0 ? ": " : ", ").append(parts.get(i));
        return b.toString();
    }

    /** Applies the ticked changes in order, then offers Undo that restores every touched item. */
    private void apply(final Msg m) {
        final List<Item> added = new ArrayList<Item>(), removed = new ArrayList<Item>();
        final Map<Long, Item> before = new HashMap<Long, Item>();
        Map<String, Long> refs = new HashMap<String, Long>();
        // Only what the checklist showed: a change that no longer makes sense (done already, item gone)
        // has no row, so it must not run unseen.
        boolean[] shown = new boolean[m.actions.size()];
        Map<String, String> names = new HashMap<String, String>();
        for (int i = 0; i < shown.length; i++) shown[i] = describe(m.actions.get(i), st, names) != null;
        int n = 0;
        for (int i = 0; i < m.actions.size(); i++) {
            if (!shown[i] || m.picked != null && i < m.picked.length && !m.picked[i]) continue;
            AiFeatures.Action x = m.actions.get(i);
            if (AiFeatures.OP_ADD.equals(x.op)) {
                Item it = new Item();
                it.kind = Item.TASK;
                AiFeatures.applyFields(it, x.fields, st, refs);
                if (it.title.length() == 0) continue;
                if (it.kind == Item.HABIT && it.repeat.length() == 0) it.repeat = "d";
                if (it.kind != Item.HABIT && it.kind != Item.TASK) it.repeat = "";
                Item parent = st.get(it.parent);
                if (parent != null && it.area.length() == 0) it.area = parent.area;
                st.add(it);
                if (x.ref.length() > 0) refs.put(x.ref, it.id);
                added.add(it);
                n++;
                continue;
            }
            Item it = st.get(x.id);
            if (it == null) continue;
            if (!before.containsKey(it.id) && !added.contains(it)) before.put(it.id, it.copy());
            if (AiFeatures.OP_DELETE.equals(x.op)) {
                removed.addAll(st.remove(it));
                n++;
            } else if (AiFeatures.OP_COMPLETE.equals(x.op)) {
                st.complete(it, true);
                n++;
            } else if (AiFeatures.applyFields(it, x.fields, st, refs)) {
                st.touch(it);
                n++;
            }
        }
        m.applied = true;
        save();
        st.changed();          // re-renders this page too
        if (n == 0) return;
        if (sendBtn != null) a.celebrate(sendBtn);
        a.snack(U.plural(R.plurals.ai_changes_made, n), U.s(R.string.undo), new Runnable() {
            @Override public void run() {
                st.items.removeAll(added);
                st.restore(removed);
                for (Map.Entry<Long, Item> e : before.entrySet()) {
                    for (int i = 0; i < st.items.size(); i++) {
                        if (st.items.get(i).id == e.getKey()) { st.items.set(i, e.getValue()); break; }
                    }
                }
                m.applied = false;
                save();
                st.changed();
            }
        });
    }

    // ------------------------------------------------------------------ talking

    private void send(String text) {
        if (cancel != null || !AiUi.ready()) return;
        Msg u = new Msg(AiMessage.USER);
        u.text = u.raw = text;
        history.add(u);
        Msg m = new Msg(AiMessage.ASSISTANT);
        m.state = 1;
        history.add(m);
        draft = "";
        if (input != null) input.setText("");
        ask(m);
    }

    private void retry() {
        if (cancel != null || history.isEmpty()) return;
        Msg last = history.get(history.size() - 1);
        if (last.user()) return;
        last.state = 1;
        last.raw = "";
        last.text = "";
        last.err = null;
        ask(last);
    }

    private void ask(final Msg m) {
        streaming = m;
        final List<AiMessage> msgs = new ArrayList<AiMessage>();
        msgs.add(new AiMessage(AiMessage.SYSTEM, AiFeatures.chatSystem(st, AiUi.shareLess())));
        List<AiMessage> turns = new ArrayList<AiMessage>();
        for (Msg h : history) {
            if (h == m || h.state == 1 || h.raw.length() == 0) continue;
            turns.add(new AiMessage(h.role, h.raw));
        }
        // the conversation must start with the user (Anthropic and Gemini insist)
        int from = Math.max(0, turns.size() - SEND);
        while (from < turns.size() && !AiMessage.USER.equals(turns.get(from).role)) from++;
        msgs.addAll(turns.subList(from, turns.size()));
        final AiConfig c = AiUi.config();
        c.maxTokens = 2500;
        cancel = AiUi.bg(new AiUi.Job<String>() {
            @Override public String run(AiCancel x) throws AiException {
                return AiClient.chat(c, msgs, false, new AiStream() {
                    @Override public void onDelta(final String chunk) {
                        ui.post(new Runnable() {
                            @Override public void run() {
                                if (m.state != 1) return;
                                m.raw += chunk;
                                streamed(m);
                            }
                        });
                    }
                }, x);
            }
        }, new AiUi.Done<String>() {
            @Override public void ok(String full) {
                cancel = null;
                streaming = null;
                m.raw = full;
                AiFeatures.Reply r = AiFeatures.parseReply(full);
                m.text = r.text;
                m.actions = valid(r.actions);
                m.state = 0;
                if (m.text.length() == 0 && m.actions.isEmpty()) {
                    m.state = 2;
                    m.err = new AiException(AiException.BAD_RESPONSE, AiException.headline(AiException.BAD_RESPONSE), null);
                }
                save();
                renderList();
                syncBar();
            }
            @Override public void fail(AiException e) {
                cancel = null;
                streaming = null;
                m.text = AiFeatures.visibleText(m.raw);
                m.state = 2;
                m.err = e;
                renderList();
                syncBar();
            }
        }, new AiUi.Alive() { @Override public boolean alive() { return alive; } });
        renderList();
        syncBar();
    }

    /** Keeps only changes that still describe something real. */
    private List<AiFeatures.Action> valid(List<AiFeatures.Action> in) {
        List<AiFeatures.Action> out = new ArrayList<AiFeatures.Action>();
        Map<String, String> refs = new HashMap<String, String>();
        for (AiFeatures.Action x : in) if (describe(x, st, refs) != null) out.add(x);
        return out;
    }

    /** A streamed piece arrived: update the bubble in place, no page rebuild. */
    private void streamed(Msg m) {
        String t = AiFeatures.visibleText(m.raw);
        if (t.length() == 0) return;
        if (streamView == null || streamView.getVisibility() != View.VISIBLE) { renderList(); return; }
        boolean atEnd = scroll != null && scroll.getChildCount() > 0
                && scroll.getScrollY() + scroll.getHeight() >= scroll.getChildAt(0).getHeight() - U.dp(80);
        streamView.setText(format(t));
        if (atEnd) toBottom();
    }

    private void stop() {
        if (cancel == null) return;
        cancel.cancel();
        cancel = null;
        if (streaming != null) {
            streaming.text = AiFeatures.visibleText(streaming.raw);
            streaming.state = 3;                       // pieces still queued on the main thread are ignored now
            if (streaming.text.length() == 0) history.remove(streaming);   // nothing said yet: drop the empty bubble
            streaming = null;
        }
        save();
        renderList();
        syncBar();
    }

    private void clear() {
        if (history.isEmpty()) return;
        stop();
        final List<Msg> old = new ArrayList<Msg>(history);
        history.clear();
        save();
        renderList();
        a.snack(U.s(R.string.ai_cleared), U.s(R.string.undo), new Runnable() {
            @Override public void run() {
                history.clear();
                history.addAll(old);
                save();
                renderList();
            }
        });
    }

    // ------------------------------------------------------------------ memory

    private static void save() {
        try {
            JSONArray arr = new JSONArray();
            int from = Math.max(0, history.size() - KEEP);
            for (int i = from; i < history.size(); i++) {
                Msg m = history.get(i);
                if (m.state == 1 || m.raw.length() == 0) continue;
                JSONObject o = new JSONObject().put("r", m.role).put("t", m.raw);
                if (m.applied) o.put("a", true);
                if (m.state == 3) o.put("s", 3);
                arr.put(o);
            }
            Prefs.put(CHAT_PREF, arr.toString());
        } catch (Exception ignored) { }
    }

    private static void load() {
        history.clear();
        try {
            JSONArray arr = new JSONArray(Prefs.s(CHAT_PREF, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Msg m = new Msg(o.optString("r", AiMessage.USER));
                m.raw = o.optString("t", "");
                if (m.user()) m.text = m.raw;
                else {
                    AiFeatures.Reply r = AiFeatures.parseReply(m.raw);
                    m.text = r.text;
                    m.actions = r.actions;
                }
                m.applied = o.optBoolean("a");
                m.state = o.optInt("s", 0) == 3 ? 3 : 0;
                history.add(m);
            }
        } catch (Exception ignored) { }
    }

    /** Forgets the conversation (for a "clear all data" action in Settings). */
    public static void forget() {
        history.clear();
        loaded = true;
        Prefs.put(CHAT_PREF, "[]");
    }
}
