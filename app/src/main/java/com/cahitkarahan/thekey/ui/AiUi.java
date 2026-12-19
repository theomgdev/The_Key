package com.cahitkarahan.thekey.ui;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.ai.AiCancel;
import com.cahitkarahan.thekey.ai.AiClient;
import com.cahitkarahan.thekey.ai.AiConfig;
import com.cahitkarahan.thekey.ai.AiException;
import com.cahitkarahan.thekey.ai.AiFeatures;
import com.cahitkarahan.thekey.ai.AiMessage;
import com.cahitkarahan.thekey.ai.AiProvider;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.QuickParse;
import com.cahitkarahan.thekey.core.Score;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.sys.Secrets;
import com.cahitkarahan.thekey.ui.screens.AiScreen;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The AI glue the screens call. AI is optional and bring-your-own-key: requests go straight
 * from the phone to the provider the user picked. Every method is safe to call when AI is off.
 * Network work runs on a plain thread and results come back on the main looper, guarded
 * against the page being gone; nothing changes the user's data without their tap.
 */
public final class AiUi {
    private AiUi() {}

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // ------------------------------------------------------------------ config

    /** The saved provider settings with its key from {@link Secrets}. Never null. */
    public static AiConfig config() {
        AiConfig c = null;
        try {
            String s = Prefs.s(Prefs.AI_CONFIG, null);
            if (s != null) c = AiConfig.fromJson(new JSONObject(s));
        } catch (Exception ignored) { }
        if (c == null || c.providerId == null) c = AiConfig.forProvider(AiProvider.byId("openai"));
        c.apiKey = Secrets.get(keyName(c.providerId));
        return c;
    }

    static void saveConfig(AiConfig c) { Prefs.put(Prefs.AI_CONFIG, c.toJson().toString()); }

    static String keyName(String providerId) { return "key." + providerId; }

    /** True when the user turned AI on and a provider with a key (or a local server) is set. */
    public static boolean ready() {
        try {
            if (!Prefs.aiOn()) return false;
            AiConfig c = config();
            AiProvider p = AiProvider.byId(c.providerId);
            String base = c.baseUrl != null && c.baseUrl.trim().length() > 0 ? c.baseUrl : p != null ? p.baseUrl : "";
            String model = c.model != null && c.model.trim().length() > 0 ? c.model : p != null ? p.defaultModel : "";
            boolean needsKey = p == null || p.needsKey;
            return base.trim().length() > 0 && model.trim().length() > 0 && (!needsKey || c.apiKey.length() > 0);
        } catch (Throwable t) {
            return false;
        }
    }

    /** "Share less with AI": titles only. */
    public static boolean shareLess() { return Prefs.b(Prefs.AI_CONTEXT, false); }

    /** Name of the chosen provider, for "your data goes to ...". */
    public static String providerName() {
        AiProvider p = AiProvider.byId(config().providerId);
        return p != null ? p.name : U.s(R.string.ai_your_provider);
    }

    // ------------------------------------------------------------------ background work

    public interface Job<T> { T run(AiCancel cancel) throws AiException; }

    public interface Done<T> {
        void ok(T value);
        void fail(AiException e);
    }

    /** Whether the page that asked is still there to show the answer. */
    public interface Alive { boolean alive(); }

    /**
     * Runs job on a plain thread and posts the outcome to the main thread, unless it was
     * cancelled or the page is gone. A cancelled job reports nothing.
     */
    public static <T> AiCancel bg(final Job<T> job, final Done<T> done, final Alive alive) {
        final AiCancel cancel = new AiCancel();
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                T v = null;
                AiException err = null;
                try {
                    v = job.run(cancel);
                } catch (AiException e) {
                    err = e;
                } catch (Throwable e) {                  // a parser surprise must never crash the app
                    err = unexpected();
                }
                final T value = v;
                final AiException error = err;
                MAIN.post(new Runnable() {
                    @Override public void run() {
                        if (cancel.cancelled || (alive != null && !alive.alive())) return;
                        if (error != null) {
                            if (error.httpCode != AiException.CANCELLED) done.fail(error);
                        } else done.ok(value);
                    }
                });
            }
        }, "ai");
        t.setDaemon(true);
        t.start();
        return cancel;
    }

    /** Plain chat call with JSON wanted: the common case for the small features. */
    static Job<String> ask(final List<AiMessage> msgs, final int maxTokens) {
        final AiConfig c = config();
        if (maxTokens > 0) c.maxTokens = maxTokens;
        return new Job<String>() {
            @Override public String run(AiCancel cancel) throws AiException {
                return AiClient.chat(c, msgs, true, null, cancel);
            }
        };
    }

    static AiException unexpected() {
        return new AiException(AiException.BAD_RESPONSE, AiException.headline(AiException.BAD_RESPONSE), null);
    }

    // ------------------------------------------------------------------ errors

    /** One friendly, localized line for a failure. */
    public static String error(AiException e) {
        int c = e.httpCode;
        int res;
        switch (c) {
            case AiException.NETWORK: res = R.string.ai_err_network; break;
            case AiException.TIMEOUT: case 408: case 504: res = R.string.ai_err_timeout; break;
            case AiException.NO_KEY: res = R.string.ai_err_no_key; break;
            case AiException.NO_MODEL: res = R.string.ai_err_no_model; break;
            case AiException.BLOCKED: res = R.string.ai_err_blocked; break;
            case AiException.BAD_RESPONSE: res = R.string.ai_err_unexpected; break;
            case AiException.BAD_URL: res = R.string.ai_err_url; break;
            case AiException.CUT_OFF: res = R.string.ai_err_cut; break;
            case 400: case 422: res = R.string.ai_err_rejected; break;
            case 401: res = R.string.ai_err_key; break;
            case 402: case 429: res = R.string.ai_err_credit; break;
            case 403: res = R.string.ai_err_denied; break;
            case 404: res = R.string.ai_err_not_found; break;
            default: res = c >= 500 ? R.string.ai_err_busy : 0;
        }
        return res != 0 ? U.s(res) : U.s(R.string.ai_err_generic, String.valueOf(c));
    }

    /** Error box with the provider's own words (small), "Check settings" and an optional retry. */
    public static View errorView(final MainActivity a, AiException e, final Runnable retry) {
        LinearLayout l = U.v();
        U.pad(l, 12, 10, 12, 0);
        U.bg(l, U.round(T.a(T.coral, T.dark ? 26 : 18), 14, 0));
        l.addView(U.tv(error(e), T.SMALL, T.coral));
        if (e.detail != null && e.detail.length() > 0) l.addView(U.ell(U.tv(e.detail, T.TINY, T.muted), 2), U.lp(U.MP, U.WC, 0, 2, 0, 0));
        LinearLayout row = U.h();
        row.addView(link(U.s(R.string.ai_check_settings), T.coral, new Runnable() {
            @Override public void run() { settingsSheet(a); }
        }));
        if (retry != null) row.addView(link(U.s(R.string.ai_retry), T.coral, retry));
        l.addView(row, U.lp(U.WC, U.WC, -8, 0, 0, 0));
        return l;
    }

    static TextView link(String text, int color, Runnable r) {
        TextView b = U.tv(text, T.SMALL, color);
        b.setTypeface(U.medium);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinHeight(U.dp(44));
        U.pad(b, 8, 0, 8, 0);
        U.tap(b, 10, r);
        return b;
    }

    /** AI settings in a sheet (used from error lines and the chat header). */
    public static void settingsSheet(final MainActivity a) {
        Sheet s = a.sheet();
        s.add(settingsSection(a));
        // The page below may show the provider or model, or need AI that was just turned off.
        final Sheet.OnClose prev = s.onClose;
        s.onClose = new Sheet.OnClose() {
            @Override public void closed() {
                if (prev != null) prev.closed();
                a.refresh(a.current());
            }
        };
    }

    // ------------------------------------------------------------------ small views

    /** Violet chip: the AI color marks every AI action. */
    public static TextView aiChip(String text, Runnable r) {
        TextView c = U.chip(text, false, null);
        c.setTextColor(T.violet);
        U.bg(c, U.round(T.a(T.violet, T.dark ? 30 : 22), 18, T.a(T.violet, 110)));
        if (r != null) U.tap(c, 18, r);
        return c;
    }

    /** Small spinner, a line and an optional stop link. */
    public static View thinking(String text, Runnable stop) {
        LinearLayout l = U.h();
        U.pad(l, 4, 6, 0, 6);
        l.setMinimumHeight(U.dp(44));
        l.addView(spinner(T.violet), U.lp(U.dp(18), U.dp(18)));
        TextView t = U.tv(text, T.SMALL, T.muted);
        l.addView(t, U.lp(0, U.WC, 10, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        if (stop != null) l.addView(link(U.s(R.string.ai_stop), T.violet, stop));
        return l;
    }

    public static ProgressBar spinner(int color) {
        ProgressBar p = new ProgressBar(U.ctx, null, android.R.attr.progressBarStyleSmall);
        p.setIndeterminate(true);
        if (Build.VERSION.SDK_INT >= 21) tint(p, color);
        return p;
    }

    @TargetApi(21)
    private static void tint(ProgressBar p, int color) { p.setIndeterminateTintList(ColorStateList.valueOf(color)); }

    static TextView sparkTitle(String text) {
        TextView t = U.tv("\u2726 " + text, T.SMALL, T.violet);
        t.setTypeface(U.medium);
        return t;
    }

    static View hscroll(View v) {
        HorizontalScrollView h = new HorizontalScrollView(U.ctx);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(v);
        return h;
    }

    /** Checkbox row with a 44dp target; the box takes the AI color. */
    public static CheckBox check(String text, boolean on, CompoundButton.OnCheckedChangeListener l) {
        CheckBox b = new CheckBox(U.ctx);
        b.setText(text);
        b.setTextColor(T.text);
        b.setTextSize(T.BODY);
        b.setChecked(on);
        b.setMinHeight(U.dp(44));
        if (Build.VERSION.SDK_INT >= 21) tintBox(b);
        b.setOnCheckedChangeListener(l);
        return b;
    }

    @TargetApi(21)
    private static void tintBox(CheckBox b) {
        b.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{T.violet, T.muted}));
    }

    // ------------------------------------------------------------------ editor actions

    /** Per-draft state, so a result survives the editor rebuilding its fields. */
    private static final class Session {
        MainActivity a;
        Item d;
        Runnable rebind;
        LinearLayout root, result;
        AiCancel cancel;
        int state;                          // 0 idle, 1 working, 2 preview, 3 error
        String working = "";
        Object preview;                     // Smart, List<Step> or Estimate
        boolean[] picked;
        AiException err;
        Runnable retry;
    }

    private static final Map<Item, Session> SESSIONS = new WeakHashMap<Item, Session>();

    /** Buttons inside the editor (make SMART, break down, estimate). Null when AI is off. */
    public static View editorActions(final MainActivity a, final Item draft, Runnable rebind) {
        if (draft == null || draft.kind == Item.NOTE || !ready()) return null;
        Session s = SESSIONS.get(draft);
        if (s == null) { s = new Session(); SESSIONS.put(draft, s); }
        final Session ss = s;
        s.a = a; s.d = draft; s.rebind = rebind;
        LinearLayout box = U.v();
        U.pad(box, 12, 10, 12, 4);
        U.bg(box, U.round(T.a(T.violet, T.dark ? 14 : 10), 18, T.a(T.violet, 50)));
        box.addView(sparkTitle(U.s(R.string.ai_editor_title)));
        LinearLayout row = U.h();
        U.pad(row, 0, 8, 0, 6);
        LinearLayout.LayoutParams clp = U.lp(U.WC, U.WC, 0, 0, 8, 0);
        row.addView(aiChip(U.s(R.string.ai_make_smart), new Runnable() {
            @Override public void run() { smartify(ss); }
        }), clp);
        // Steps make sense for goals and for tasks too big to start in one go.
        boolean big = draft.kind == Item.GOAL || draft.kind == Item.TASK && (draft.minutes >= 45 || draft.effort >= 4
                || draft.target > 0 || draft.id != 0 && !a.st.children(draft.id).isEmpty());
        if (big) row.addView(aiChip(U.s(R.string.ai_break_down), new Runnable() {
            @Override public void run() { breakdown(ss); }
        }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
        if (draft.kind != Item.GOAL) row.addView(aiChip(U.s(R.string.ai_estimate), new Runnable() {
            @Override public void run() { estimate(ss); }
        }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
        box.addView(hscroll(row));
        s.result = U.v();
        box.addView(s.result);
        s.root = box;
        render(s);
        return box;
    }

    /** The editor's title field: the first EditText directly inside the sheet body. */
    private static EditText titleField(View from) {
        ViewParent p = from.getParent();
        while (p instanceof View) {
            View v = (View) p;
            if (v.getParent() instanceof ScrollView && v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) if (g.getChildAt(i) instanceof EditText) return (EditText) g.getChildAt(i);
                return null;
            }
            p = v.getParent();
        }
        return null;
    }

    /** The overlay layer of the sheet a view lives in (to know when the sheet closes). */
    private static View sheetRoot(MainActivity a, View from) {
        View v = from;
        while (v != null && v.getParent() != a.overlay) {
            ViewParent p = v.getParent();
            v = p instanceof View ? (View) p : null;
        }
        return v;
    }

    /**
     * Pulls what the user typed into the draft. A new item's quick-add words ("tomorrow !2")
     * become fields now, exactly as saving would do, so the AI and the result agree.
     */
    private static boolean syncDraft(Session s) {
        EditText t = s.root == null ? null : titleField(s.root);
        if (t != null) {
            String raw = t.getText().toString().trim();
            if (raw.length() > 0) {
                if (s.d.id == 0) {
                    QuickParse.parse(raw).applyTo(s.d);
                    if (s.d.title.length() == 0) s.d.title = raw;
                } else s.d.title = raw;
            }
        }
        if (s.d.title.trim().length() == 0) {
            if (t != null) t.setError(U.s(R.string.ai_need_title));
            return false;
        }
        return true;
    }

    private static Item goalFor(Session s) { return s.d.kind == Item.GOAL ? null : s.a.st.goalOf(s.d); }

    private static void start(final Session s, String working, final Job<Object> job, Runnable retry) {
        if (s.cancel != null) s.cancel.cancel();
        s.state = 1;
        s.working = working;
        s.retry = retry;
        render(s);
        s.cancel = bg(job, new Done<Object>() {
            @Override public void ok(Object v) { s.cancel = null; s.state = 2; s.preview = v; s.picked = null; render(s); }
            @Override public void fail(AiException e) { s.cancel = null; s.state = 3; s.err = e; render(s); }
        }, new Alive() {
            @Override public boolean alive() { return s.root != null && s.root.getWindowToken() != null; }
        });
    }

    private static void smartify(final Session s) {
        if (!syncDraft(s)) return;
        final Job<String> q = ask(AiFeatures.smartifyPrompt(s.d, goalFor(s)), 800);
        start(s, U.s(R.string.ai_working_smart), new Job<Object>() {
            @Override public Object run(AiCancel c) throws AiException {
                AiFeatures.Smart r = AiFeatures.parseSmart(q.run(c));
                if (r == null) throw unexpected();
                return r;
            }
        }, new Runnable() { @Override public void run() { smartify(s); } });
    }

    private static void breakdown(final Session s) {
        if (!syncDraft(s)) return;
        final Job<String> q = ask(AiFeatures.breakdownPrompt(s.d, goalFor(s), s.d.id != 0 ? s.a.st.children(s.d.id) : null), 1200);
        start(s, U.s(R.string.ai_working_steps), new Job<Object>() {
            @Override public Object run(AiCancel c) throws AiException {
                List<AiFeatures.Step> r = AiFeatures.parseSteps(q.run(c));
                if (r.isEmpty()) throw unexpected();
                return r;
            }
        }, new Runnable() { @Override public void run() { breakdown(s); } });
    }

    private static void estimate(final Session s) {
        if (!syncDraft(s)) return;
        final Job<String> q = ask(AiFeatures.estimatePrompt(s.d, goalFor(s)), 600);
        start(s, U.s(R.string.ai_working_estimate), new Job<Object>() {
            @Override public Object run(AiCancel c) throws AiException {
                AiFeatures.Estimate r = AiFeatures.parseEstimate(q.run(c));
                if (r == null) throw unexpected();
                return r;
            }
        }, new Runnable() { @Override public void run() { estimate(s); } });
    }

    private static void dismiss(Session s) {
        if (s.cancel != null) s.cancel.cancel();
        s.cancel = null;
        s.state = 0;
        s.preview = null;
        s.picked = null;
        render(s);
    }

    @SuppressWarnings("unchecked")
    private static void render(final Session s) {
        LinearLayout r = s.result;
        if (r == null) return;
        r.removeAllViews();
        if (s.state == 1) {
            r.addView(thinking(s.working, new Runnable() { @Override public void run() { dismiss(s); } }));
        } else if (s.state == 3 && s.err != null) {
            r.addView(errorView(s.a, s.err, s.retry), U.lp(U.MP, U.WC, 0, 4, 0, 8));
        } else if (s.state == 2 && s.preview instanceof AiFeatures.Smart) {
            smartCard(s, (AiFeatures.Smart) s.preview);
        } else if (s.state == 2 && s.preview instanceof AiFeatures.Estimate) {
            estimateCard(s, (AiFeatures.Estimate) s.preview);
        } else if (s.state == 2 && s.preview instanceof List) {
            stepsCard(s, (List<AiFeatures.Step>) s.preview);
        }
    }

    private static LinearLayout previewCard(Session s) {
        LinearLayout c = U.v();
        U.bg(c, U.round(T.surface, 14, T.a(T.violet, 70)));
        U.pad(c, 14, 12, 14, 0);
        s.result.addView(c, U.lp(U.MP, U.WC, 0, 2, 0, 8));
        U.enter(c, 0);
        return c;
    }

    private static void buttons(LinearLayout c, final Session s, String applyText, Runnable apply) {
        LinearLayout b = U.h();
        b.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        b.addView(link(U.s(R.string.ai_dismiss), T.muted, new Runnable() { @Override public void run() { dismiss(s); } }));
        b.addView(link(applyText, T.violet, apply));
        c.addView(b, U.lp(U.MP, U.WC, 0, 2, -6, 0));
    }

    private static void smartCard(final Session s, final AiFeatures.Smart r) {
        LinearLayout c = previewCard(s);
        c.addView(U.title(r.title, T.H3));
        StringBuilder meta = new StringBuilder();
        if (r.target > 0 && s.d.kind != Item.HABIT) meta.append(U.s(R.string.ai_target, Fmt.num(r.target), r.unit).trim());
        if (r.due.length() > 0 && s.d.kind != Item.HABIT)
            meta.append(meta.length() > 0 ? "  \u00B7  " : "").append(U.s(R.string.ai_by, Fmt.day(Dates.parseYmd(r.due))));
        if (meta.length() > 0) c.addView(U.tv(meta.toString(), T.SMALL, T.teal), U.lp(U.MP, U.WC, 0, 6, 0, 0));
        if (r.why.length() > 0 && s.d.why.length() == 0)
            c.addView(U.tv(U.s(R.string.ai_why_line, r.why), T.SMALL, T.text), U.lp(U.MP, U.WC, 0, 6, 0, 0));
        if (r.explain.length() > 0) c.addView(U.tv(r.explain, T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 6, 0, 0));
        buttons(c, s, U.s(R.string.ai_apply), new Runnable() {
            @Override public void run() {
                syncDraft(s);
                Item d = s.d;
                d.title = r.title;
                if (r.target > 0 && d.kind != Item.HABIT) { d.target = r.target; d.unit = r.unit; }
                long due = r.due.length() > 0 ? Dates.parseYmd(r.due) : 0;
                if (due > 0 && d.kind != Item.HABIT) { d.due = Dates.startOfDay(due); d.dueTime = false; }
                if (r.why.length() > 0 && d.why.length() == 0) d.why = r.why;
                finish(s, U.s(R.string.ai_applied_smart));
            }
        });
    }

    private static void estimateCard(final Session s, final AiFeatures.Estimate r) {
        LinearLayout c = previewCard(s);
        LinearLayout row = U.h();
        String[] en = U.arr(R.array.energy);
        if (r.minutes > 0) row.addView(stat(Fmt.minutes(r.minutes), U.s(R.string.ai_time)), U.weight(1));
        if (r.energy > 0) row.addView(stat(en[Math.min(r.energy, en.length) - 1], U.s(R.string.ai_energy)), U.weight(1));
        if (r.importance > 0) row.addView(stat(r.importance + "/5", U.s(R.string.ai_importance)), U.weight(1));
        c.addView(row);
        if (r.reason.length() > 0) c.addView(U.tv(r.reason, T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 8, 0, 0));
        buttons(c, s, U.s(R.string.ai_apply), new Runnable() {
            @Override public void run() {
                syncDraft(s);
                if (r.minutes > 0) s.d.minutes = r.minutes;
                if (r.energy > 0) s.d.energy = r.energy;
                if (r.importance > 0) s.d.importance = r.importance;
                finish(s, U.s(R.string.ai_applied_estimate));
            }
        });
    }

    private static View stat(String value, String label) {
        LinearLayout l = U.v();
        l.addView(U.ell(U.title(value, T.H3), 1));
        l.addView(U.label(label), U.lp(U.MP, U.WC, 0, 2, 0, 0));
        return l;
    }

    private static void stepsCard(final Session s, final List<AiFeatures.Step> steps) {
        LinearLayout c = previewCard(s);
        c.addView(U.label(U.s(R.string.ai_steps_title)), U.lp(U.MP, U.WC, 0, 0, 0, 4));
        if (s.picked == null || s.picked.length != steps.size()) {
            s.picked = new boolean[steps.size()];
            for (int i = 0; i < s.picked.length; i++) s.picked[i] = true;
        }
        for (int i = 0; i < steps.size(); i++) {
            final int k = i;
            AiFeatures.Step st = steps.get(i);
            String line = st.title + (st.minutes > 0 ? "  \u00B7  " + Fmt.minutes(st.minutes) : "");
            c.addView(check(line, s.picked[i], new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton b, boolean on) { s.picked[k] = on; }
            }));
        }
        if (s.d.id == 0) c.addView(U.tv(U.s(R.string.ai_steps_saves), T.TINY, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 0));
        buttons(c, s, U.s(R.string.ai_add_steps), new Runnable() {
            @Override public void run() { addSteps(s, steps); }
        });
    }

    private static void addSteps(final Session s, List<AiFeatures.Step> steps) {
        final MainActivity a = s.a;
        final Store st = a.st;
        syncDraft(s);
        final Item d = s.d;
        // A new item is saved first so its steps have a parent; the editor's own Save then keeps it once.
        if (d.id == 0) {
            if (d.kind == Item.HABIT) d.kind = Item.TASK;
            st.add(d);
            watchDuplicate(a, d, sheetRoot(a, s.root));
        }
        final List<Item> added = new ArrayList<Item>();
        double base = Dates.now() / 1000.0;
        int n = 0;
        for (int i = 0; i < steps.size(); i++) {
            if (s.picked != null && i < s.picked.length && !s.picked[i]) continue;
            AiFeatures.Step x = steps.get(i);
            Item c = new Item();
            c.kind = Item.TASK;
            c.title = x.title;
            c.minutes = x.minutes;
            c.parent = d.id;
            c.area = d.area;
            c.order = base + (n++) * 0.01;          // keep the AI's order
            st.add(c);
            added.add(c);
        }
        s.state = 0;
        s.preview = null;
        s.picked = null;
        render(s);
        st.changed();
        if (added.isEmpty()) return;
        a.snack(U.plural(R.plurals.ai_steps_added, added.size()), U.s(R.string.undo), new Runnable() {
            @Override public void run() {
                st.items.removeAll(added);
                st.changed();
            }
        });
    }

    /**
     * Editor.save() adds a new draft again even when we already saved it for its steps;
     * drop that second copy. Stops watching once the editor sheet is gone.
     */
    private static void watchDuplicate(final MainActivity a, final Item d, final View sheet) {
        a.st.listen(new Store.Listener() {
            @Override public void onStoreChanged() {
                Store st = a.st;
                int first = st.items.indexOf(d), last = st.items.lastIndexOf(d);
                if (first >= 0 && first != last) {
                    st.items.remove(last);
                    st.unlisten(this);
                    st.changed();
                } else if (sheet == null || sheet.getParent() == null) st.unlisten(this);
            }
        });
    }

    private static void finish(Session s, String msg) {
        s.state = 0;
        s.preview = null;
        if (s.rebind != null) s.rebind.run();
        else render(s);
        s.a.snack(msg, null, null);
    }

    // ------------------------------------------------------------------ sort by a criterion

    /**
     * Scores items by a free-text criterion ("prestige", "fun", "return on effort"...).
     * Stores results with item.setAi(criterion, score, reason), then runs done on the UI thread.
     * Scores are 0..100 and cached on the items, so only unscored items cost a request.
     */
    public static void sortBy(final MainActivity a, List<Item> items, final String criterion, final Runnable done) {
        if (criterion == null || criterion.trim().length() == 0 || items == null) { if (done != null) done.run(); return; }
        if (!ready()) {
            a.snack(U.s(R.string.ai_setup_first), U.s(R.string.ai_set_up), new Runnable() {
                @Override public void run() { a.push(new AiScreen()); }
            });
            if (done != null) done.run();
            return;
        }
        final List<Item> todo = new ArrayList<Item>();
        for (Item it : items) if (it.aiScore(criterion) < 0) todo.add(it);
        if (todo.isEmpty()) { if (done != null) done.run(); return; }
        final List<List<AiMessage>> prompts = AiFeatures.scorePrompts(todo, criterion, a.st, shareLess());
        final AiConfig c = config();
        c.maxTokens = 4000;
        a.snack(U.s(R.string.ai_sorting, criterion.trim()), null, null);
        bg(new Job<List<AiFeatures.Scored>>() {
            @Override public List<AiFeatures.Scored> run(AiCancel cancel) throws AiException {
                List<AiFeatures.Scored> all = new ArrayList<AiFeatures.Scored>();
                AiException last = null;
                for (int i = 0; i < prompts.size(); i++) {
                    List<Item> batch = todo.subList(i * AiFeatures.SCORE_BATCH, Math.min(todo.size(), (i + 1) * AiFeatures.SCORE_BATCH));
                    try {
                        all.addAll(AiFeatures.parseScores(AiClient.chat(c, prompts.get(i), true, null, cancel), batch));
                    } catch (AiException e) {
                        if (e.httpCode == AiException.CANCELLED || i == 0) throw e;
                        last = e;                    // keep what earlier batches gave
                    }
                }
                if (all.isEmpty()) throw last != null ? last : unexpected();
                return all;
            }
        }, new Done<List<AiFeatures.Scored>>() {
            @Override public void ok(List<AiFeatures.Scored> v) {
                for (AiFeatures.Scored x : v) {
                    Item it = a.st.get(x.id);
                    if (it != null) it.setAi(criterion, x.score, x.reason);
                }
                a.st.changed();
                if (done != null) done.run();
            }
            @Override public void fail(AiException e) {
                a.snack(error(e), U.s(R.string.ai_settings), new Runnable() {
                    @Override public void run() { settingsSheet(a); }
                });
                if (done != null) done.run();
            }
        }, new Alive() { @Override public boolean alive() { return !a.isFinishing(); } });
    }

    /** Puts items in life areas, with Undo. Optional helper for list pages. */
    public static void categorize(final MainActivity a, List<Item> items, final Runnable done) {
        if (!ready() || items == null || items.isEmpty()) { if (done != null) done.run(); return; }
        final List<Item> asked = new ArrayList<Item>(items.size() > 60 ? items.subList(0, 60) : items);
        final Job<String> q = ask(AiFeatures.categorizePrompt(asked, shareLess()), 2000);
        a.snack(U.s(R.string.ai_categorizing), null, null);
        bg(new Job<Map<Long, String>>() {
            @Override public Map<Long, String> run(AiCancel c) throws AiException {
                Map<Long, String> m = AiFeatures.parseAreas(q.run(c), asked);
                if (m.isEmpty()) throw unexpected();
                return m;
            }
        }, new Done<Map<Long, String>>() {
            @Override public void ok(Map<Long, String> m) {
                final List<Item> changed = new ArrayList<Item>();
                final List<String> old = new ArrayList<String>();
                for (Map.Entry<Long, String> e : m.entrySet()) {
                    Item it = a.st.get(e.getKey());
                    if (it == null || e.getValue().equals(it.area)) continue;
                    changed.add(it);
                    old.add(it.area);
                    it.area = e.getValue();
                    a.st.touch(it);
                }
                a.st.changed();
                if (done != null) done.run();
                a.snack(U.plural(R.plurals.ai_sorted_areas, changed.size()), U.s(R.string.undo), new Runnable() {
                    @Override public void run() {
                        for (int i = 0; i < changed.size(); i++) changed.get(i).area = old.get(i);
                        a.st.changed();
                    }
                });
            }
            @Override public void fail(AiException e) {
                a.snack(error(e), null, null);
                if (done != null) done.run();
            }
        }, new Alive() { @Override public boolean alive() { return !a.isFinishing(); } });
    }

    // ------------------------------------------------------------------ what now

    /** "What should I do now?" sheet. Without AI set up it opens the setup page. */
    public static void whatNow(MainActivity a) {
        if (!ready()) { a.push(new AiScreen()); return; }
        new WhatNow(a);
    }

    private static final class WhatNow {
        final MainActivity a;
        final Sheet sheet;
        final LinearLayout energyRow, timeRow, result;
        final Set<Long> seen = new HashSet<Long>();
        int energy, minutes = 30;
        AiCancel cancel;
        boolean open = true;

        WhatNow(MainActivity a) {
            this.a = a;
            energy = Score.userEnergy > 0 ? Score.userEnergy : 2;
            sheet = a.sheet();
            final Sheet.OnClose prev = sheet.onClose;      // keep the activity's own bookkeeping
            sheet.onClose = new Sheet.OnClose() {
                @Override public void closed() {
                    open = false;
                    if (cancel != null) cancel.cancel();
                    if (prev != null) prev.closed();
                }
            };
            sheet.add(sparkTitle(U.s(R.string.ai_title)));
            sheet.add(U.title(U.s(R.string.ai_now_title), T.H2), U.lp(U.MP, U.WC, 0, 4, 0, 0));
            sheet.add(U.tv(U.s(R.string.ai_now_explain), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 4));
            sheet.add(U.label(U.s(R.string.ai_now_energy)), U.lp(U.MP, U.WC, 0, 14, 0, 6));
            energyRow = U.h();
            sheet.add(hscroll(energyRow));
            sheet.add(U.label(U.s(R.string.ai_now_time)), U.lp(U.MP, U.WC, 0, 14, 0, 6));
            timeRow = U.h();
            sheet.add(hscroll(timeRow));
            result = U.v();
            sheet.add(result, U.lp(U.MP, U.WC, 0, 18, 0, 0));
            chips();
            idle();
        }

        void chips() {
            energyRow.removeAllViews();
            String[] e = {U.s(R.string.ai_energy_low), U.s(R.string.ai_energy_mid), U.s(R.string.ai_energy_high)};
            for (int i = 0; i < 3; i++) {
                final int v = i + 1;
                energyRow.addView(U.chip(e[i], energy == v, new Runnable() {
                    @Override public void run() { energy = v; chips(); }
                }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
            }
            timeRow.removeAllViews();
            int[] mins = {15, 30, 60, 120};
            for (final int m : mins) {
                timeRow.addView(U.chip(Fmt.minutes(m), minutes == m, new Runnable() {
                    @Override public void run() { minutes = m; chips(); }
                }), U.lp(U.WC, U.WC, 0, 0, 8, 0));
            }
        }

        void idle() {
            result.removeAllViews();
            result.addView(violetButton(U.s(R.string.ai_now_pick), new Runnable() { @Override public void run() { ask(); } }),
                    U.lp(U.MP, U.WC));
        }

        void ask() {
            final List<Item> cands = AiFeatures.candidates(a.st, seen);
            result.removeAllViews();
            if (cands.isEmpty()) {
                result.addView(Rows.empty(Icons.LEAF, U.s(seen.isEmpty() ? R.string.ai_now_empty : R.string.ai_now_no_more),
                        U.s(R.string.add), new Runnable() { @Override public void run() { sheet.dismiss(); a.edit(null, null); } }));
                return;
            }
            Score.userEnergy = energy;
            Prefs.put(Prefs.ENERGY, energy);
            result.addView(thinking(U.s(R.string.ai_now_thinking), new Runnable() {
                @Override public void run() { if (cancel != null) cancel.cancel(); idle(); }
            }));
            final Job<String> q = AiUi.ask(AiFeatures.whatNowPrompt(cands, a.st, energy, minutes, shareLess()), 600);
            cancel = bg(new Job<AiFeatures.Pick>() {
                @Override public AiFeatures.Pick run(AiCancel c) throws AiException {
                    AiFeatures.Pick p = AiFeatures.parsePick(q.run(c), cands);
                    if (p == null) throw unexpected();
                    return p;
                }
            }, new Done<AiFeatures.Pick>() {
                @Override public void ok(AiFeatures.Pick p) { cancel = null; show(p); }
                @Override public void fail(AiException e) {
                    cancel = null;
                    result.removeAllViews();
                    result.addView(errorView(a, e, new Runnable() { @Override public void run() { ask(); } }));
                }
            }, new Alive() { @Override public boolean alive() { return open; } });
        }

        void show(AiFeatures.Pick p) {
            final Item it = a.st.get(p.id);
            if (it == null) { idle(); return; }
            seen.add(it.id);
            result.removeAllViews();
            LinearLayout c = U.card();
            U.bg(c, U.round(T.surface2, 18, T.a(T.violet, 90)));
            c.addView(U.label(U.s(R.string.ai_now_do_this)));
            c.addView(U.title(it.title, T.H2), U.lp(U.MP, U.WC, 0, 6, 0, 0));
            Item g = a.st.goalOf(it);
            StringBuilder meta = new StringBuilder();
            if (it.minutes > 0) meta.append("~").append(Fmt.minutes(it.minutes));
            if (g != null) meta.append(meta.length() > 0 ? "  \u00B7  " : "").append("\u21B3 ").append(g.title);
            if (meta.length() > 0) c.addView(U.ell(U.tv(meta.toString(), T.SMALL, T.muted), 2), U.lp(U.MP, U.WC, 0, 4, 0, 0));
            if (p.reason.length() > 0) c.addView(U.tv(p.reason, T.BODY, T.text), U.lp(U.MP, U.WC, 0, 10, 0, 0));
            result.addView(c);
            U.enter(c, 0);
            result.addView(U.button(U.s(R.string.ai_now_focus), 0, new Runnable() {
                @Override public void run() { sheet.dismiss(); Focus.start(a, it); }
            }), U.lp(U.MP, U.WC, 0, 12, 0, 0));
            LinearLayout row = U.h();
            if (!it.key && it.kind != Item.GOAL) {
                row.addView(U.button(U.s(R.string.ai_now_key), 1, new Runnable() {
                    @Override public void run() {
                        it.key = true;
                        if (it.due == 0 || Dates.startOfDay(it.due) > Dates.today()) it.due = Dates.today();
                        a.st.touch(it);
                        a.st.changed();
                        sheet.dismiss();
                        a.snack(U.s(R.string.ai_now_key_done), null, null);
                    }
                }), U.weight(1));
                row.addView(new View(U.ctx), U.lp(U.dp(8), 1));
            }
            row.addView(U.button(U.s(R.string.ai_now_another), 1, new Runnable() { @Override public void run() { ask(); } }), U.weight(1));
            result.addView(row, U.lp(U.MP, U.WC, 0, 8, 0, 0));
        }
    }

    /** Filled pill in the AI color. */
    public static TextView violetButton(String text, Runnable r) {
        TextView b = U.button(text, 0, r);
        U.bg(b, U.press(U.round(T.violet, 22, 0), 22));
        b.setTextColor(T.dark ? 0xFF15121F : 0xFFFFFFFF);
        return b;
    }

    // ------------------------------------------------------------------ settings

    /** AI section for the Settings page (provider, key, model, test). */
    public static View settingsSection(MainActivity a) { return settingsSection(a, null); }

    /** Same, telling onChange when readiness may have changed (switch, key, provider, test). */
    public static View settingsSection(MainActivity a, Runnable onChange) { return new Settings(a, onChange).root; }

    private static final class Settings {
        final MainActivity a;
        final Runnable onChange;
        final LinearLayout root = U.v(), body = U.v();
        AiConfig cfg = config();
        List<String> models;
        String modelsFor, pendingKey, pendingFor;
        AiCancel loading, testing;
        /** Saves a typed key for the provider it was typed for, even if the provider changed meanwhile. */
        final Runnable saveKey = new Runnable() {
            @Override public void run() {
                if (pendingFor == null) return;
                Secrets.set(keyName(pendingFor), pendingKey);
                pendingFor = null;
                changed();
            }
        };

        /** A key pasted a moment ago must be on disk before Test, Load models or a provider switch read it. */
        void flushKey() {
            MAIN.removeCallbacks(saveKey);
            saveKey.run();
        }

        Settings(MainActivity a, Runnable onChange) {
            this.a = a;
            this.onChange = onChange;
            LinearLayout head = U.card();
            LinearLayout r = U.h();
            r.setMinimumHeight(U.dp(48));
            r.addView(U.icon(Icons.SPARK, T.violet, 26));
            LinearLayout tt = U.v();
            tt.addView(U.title(U.s(R.string.ai_settings_title), T.H3));
            tt.addView(U.tv(U.s(R.string.ai_settings_sub), T.SMALL, T.muted));
            r.addView(tt, U.lp(0, U.WC, 12, 0, 8, 0));
            ((LinearLayout.LayoutParams) tt.getLayoutParams()).weight = 1;
            final Switch sw = new Switch(U.ctx);
            sw.setChecked(Prefs.aiOn());
            sw.setContentDescription(U.s(R.string.ai_settings_title));
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                    Prefs.put(Prefs.AI_ON, on);
                    if (on && Prefs.s(Prefs.AI_CONFIG, null) == null) saveConfig(cfg);
                    render();
                    changed();
                }
            });
            r.addView(sw);
            U.tap(r, 12, new Runnable() { @Override public void run() { sw.toggle(); } });
            head.addView(r);
            root.addView(head);
            root.addView(body);
            render();
        }

        void changed() { if (onChange != null) onChange.run(); }

        void render() {
            body.removeAllViews();
            AiProvider p = AiProvider.byId(cfg.providerId);
            if (!Prefs.aiOn()) {
                body.addView(privacy(p), U.lp(U.MP, U.WC, 4, 12, 4, 0));
                return;
            }
            LinearLayout c = U.card();
            // provider
            c.addView(U.label(U.s(R.string.ai_provider)));
            LinearLayout pr = U.h();
            U.pad(pr, 0, 4, 0, 4);
            pr.setMinimumHeight(U.dp(48));
            pr.addView(U.title(p != null ? p.name : String.valueOf(cfg.providerId), T.H3), U.weight(1));
            pr.addView(U.icon(Icons.DOWN, T.muted, 20));
            pr.setContentDescription(U.s(R.string.ai_provider));
            U.tap(pr, 12, new Runnable() { @Override public void run() { pickProvider(); } });
            c.addView(pr);
            c.addView(U.tv(hint(p), T.SMALL, T.muted));
            if (!com.cahitkarahan.thekey.ai.Tls12.supported())
                c.addView(U.tv(U.s(R.string.ai_old_android), T.SMALL, T.coral), U.lp(U.MP, U.WC, 0, 6, 0, 0));

            // key
            boolean needsKey = p == null || p.needsKey;
            c.addView(U.label(U.s(needsKey ? R.string.ai_key : R.string.ai_key_optional)), U.lp(U.MP, U.WC, 0, 16, 0, 6));
            LinearLayout kr = U.h();
            final EditText key = U.field(U.s(R.string.ai_key_hint), false);
            final int hidden = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
            key.setInputType(hidden);
            key.setTypeface(U.regular);
            key.setText(Secrets.get(keyName(cfg.providerId)));
            key.addTextChangedListener(new Watch() {
                @Override public void afterTextChanged(Editable e) {
                    pendingKey = e.toString();
                    pendingFor = cfg.providerId;
                    // don't encrypt on every keystroke; the main handler still runs if the view goes away
                    MAIN.removeCallbacks(saveKey);
                    MAIN.postDelayed(saveKey, 350);
                }
            });
            kr.addView(key, U.weight(1));
            final ImageView[] eye = new ImageView[1];
            eye[0] = U.iconBtn(Icons.EYE, T.muted, U.s(R.string.ai_show_key), new Runnable() {
                @Override public void run() {
                    boolean show = key.getInputType() == hidden;
                    key.setInputType(show ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : hidden);
                    key.setTypeface(U.regular);
                    key.setSelection(key.getText().length());
                    eye[0].setImageDrawable(Icons.get(Icons.EYE, show ? T.violet : T.muted));
                    eye[0].setContentDescription(U.s(show ? R.string.ai_hide_key : R.string.ai_show_key));
                }
            });
            kr.addView(eye[0], U.lp(U.dp(44), U.dp(44), 4, 0, 0, 0));
            c.addView(kr);
            LinearLayout note = U.h();
            note.addView(U.icon(Icons.LOCK, T.teal, 14));
            note.addView(U.tv(U.s(R.string.ai_key_local), T.TINY, T.teal), U.lp(U.WC, U.WC, 6, 0, 0, 0));
            c.addView(note, U.lp(U.MP, U.WC, 2, 6, 0, 0));

            // base URL: local servers and custom endpoints only
            if (p == null || !p.needsKey) {
                c.addView(U.label(U.s(R.string.ai_base_url)), U.lp(U.MP, U.WC, 0, 16, 0, 6));
                EditText base = U.field(p != null && p.baseUrl.length() > 0 ? p.baseUrl : "https://\u2026/v1", false);
                base.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
                base.setText(cfg.baseUrl == null ? "" : cfg.baseUrl);
                final TextView warn = U.tv("", T.SMALL, T.coral);
                urlHint(warn, cfg.baseUrl);
                base.addTextChangedListener(new Watch() {
                    @Override public void afterTextChanged(Editable e) {
                        cfg.baseUrl = e.toString().trim();
                        saveConfig(cfg);
                        urlHint(warn, cfg.baseUrl);
                        changed();
                    }
                });
                c.addView(base);
                c.addView(warn, U.lp(U.MP, U.WC, 2, 6, 0, 0));
            }

            // model
            c.addView(U.label(U.s(R.string.ai_model)), U.lp(U.MP, U.WC, 0, 16, 0, 6));
            final EditText model = U.field(p != null && p.defaultModel.length() > 0 ? p.defaultModel : U.s(R.string.ai_model_hint), false);
            model.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            model.setText(cfg.model == null ? "" : cfg.model);
            model.addTextChangedListener(new Watch() {
                @Override public void afterTextChanged(Editable e) { cfg.model = e.toString().trim(); saveConfig(cfg); changed(); }
            });
            c.addView(model);
            final LinearLayout modelBox = U.v();
            c.addView(link(U.s(R.string.ai_load_models), T.violet, new Runnable() {
                @Override public void run() { loadModels(modelBox, model); }
            }), U.lp(U.WC, U.WC, -8, 2, 0, 0));
            c.addView(modelBox);
            if (models != null && cfg.providerId.equals(modelsFor)) showModels(modelBox, model);

            // test
            final LinearLayout testBox = U.v();
            c.addView(U.button(U.s(R.string.ai_test), 1, new Runnable() {
                @Override public void run() { test(testBox); }
            }), U.lp(U.MP, U.WC, 0, 12, 0, 0));
            c.addView(testBox);
            body.addView(c, U.lp(U.MP, U.WC, 0, 12, 0, 0));

            // share less
            LinearLayout sl = U.card();
            LinearLayout sr = U.h();
            LinearLayout st = U.v();
            st.addView(U.tv(U.s(R.string.ai_share_less), T.BODY, T.text));
            st.addView(U.tv(U.s(R.string.ai_share_less_sub), T.SMALL, T.muted));
            sr.addView(st, U.weight(1));
            final Switch sw = new Switch(U.ctx);
            sw.setChecked(shareLess());
            sw.setContentDescription(U.s(R.string.ai_share_less));
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton b, boolean on) { Prefs.put(Prefs.AI_CONTEXT, on); }
            });
            sr.addView(sw, U.lp(U.WC, U.WC, 8, 0, 0, 0));
            U.tap(sr, 12, new Runnable() { @Override public void run() { sw.toggle(); } });
            sl.addView(sr);
            body.addView(sl, U.lp(U.MP, U.WC, 0, 12, 0, 0));
            body.addView(privacy(p), U.lp(U.MP, U.WC, 4, 12, 4, 0));
        }

        /** Says when the typed address can't work, or would send the key over plain http to the internet. */
        void urlHint(TextView w, String url) {
            int pr = AiClient.urlProblem(url);
            w.setText(pr == AiClient.URL_INVALID ? U.s(R.string.ai_url_invalid) : pr == AiClient.URL_CLEARTEXT ? U.s(R.string.ai_url_cleartext) : "");
            w.setVisibility(pr == 0 ? View.GONE : View.VISIBLE);
        }

        String hint(AiProvider p) {
            if (p == null) return "";
            if ("ollama".equals(p.id) || "lmstudio".equals(p.id)) return U.s(R.string.ai_hint_local);
            if ("custom".equals(p.id)) return U.s(R.string.ai_hint_custom);
            return U.s(R.string.ai_hint_key, p.keyHint);
        }

        View privacy(AiProvider p) {
            LinearLayout l = U.h();
            l.setGravity(Gravity.TOP);
            l.addView(U.icon(Icons.LOCK, T.muted, 16), U.lp(U.dp(16), U.dp(16), 0, 2, 0, 0));
            String name = p != null ? p.name : U.s(R.string.ai_your_provider);
            TextView t = U.tv(U.s(R.string.ai_privacy, name), T.SMALL, T.muted);
            l.addView(t, U.lp(0, U.WC, 10, 0, 0, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            return l;
        }

        void pickProvider() {
            final Sheet s = a.sheet();
            s.add(U.title(U.s(R.string.ai_provider), T.H2));
            s.add(U.tv(U.s(R.string.ai_provider_explain), T.SMALL, T.muted), U.lp(U.MP, U.WC, 0, 4, 0, 8));
            for (final AiProvider p : AiProvider.all()) {
                LinearLayout row = U.v();
                U.pad(row, 6, 10, 6, 10);
                row.setMinimumHeight(U.dp(48));
                boolean on = p.id.equals(cfg.providerId);
                TextView n = U.tv((on ? "\u2713  " : "") + p.name, T.BODY, on ? T.violet : T.text);
                n.setTypeface(on ? U.medium : U.regular);
                row.addView(n);
                boolean hasKey = Secrets.get(keyName(p.id)).length() > 0;
                String sub = !p.needsKey ? U.s(R.string.ai_no_key_needed) : hasKey ? U.s(R.string.ai_key_saved) : "";
                if (sub.length() > 0) row.addView(U.tv(sub, T.TINY, hasKey ? T.teal : T.muted));
                U.tap(row, 12, new Runnable() {
                    @Override public void run() {
                        s.dismiss();
                        if (p.id.equals(cfg.providerId)) return;
                        flushKey();
                        cfg = AiConfig.forProvider(p);
                        cfg.apiKey = Secrets.get(keyName(p.id));
                        saveConfig(cfg);
                        models = null;
                        render();
                        changed();
                    }
                });
                s.add(row);
            }
        }

        void loadModels(final LinearLayout box, final EditText model) {
            if (loading != null) loading.cancel();
            flushKey();
            box.removeAllViews();
            box.addView(thinking(U.s(R.string.ai_loading_models), null));
            final AiConfig c = config();
            final String forId = c.providerId;
            loading = bg(new Job<List<String>>() {
                @Override public List<String> run(AiCancel cancel) throws AiException { return AiClient.listModels(c); }
            }, new Done<List<String>>() {
                @Override public void ok(List<String> v) {
                    loading = null;
                    models = chatModels(v);
                    modelsFor = forId;
                    showModels(box, model);
                }
                @Override public void fail(AiException e) {
                    loading = null;
                    box.removeAllViews();
                    box.addView(errorLine(e), U.lp(U.MP, U.WC, 0, 4, 0, 0));
                }
            }, aliveView(box));
        }

        void showModels(final LinearLayout box, final EditText model) {
            box.removeAllViews();
            if (models == null || models.isEmpty()) {
                box.addView(U.tv(U.s(R.string.ai_no_models), T.SMALL, T.muted));
                return;
            }
            Flow f = new Flow(U.ctx);
            String cur = model.getText().toString().trim();
            int shown = 0;
            for (final String m : models) {
                if (shown++ >= 60) break;
                f.addView(U.chip(m, m.equals(cur), new Runnable() {
                    @Override public void run() { model.setText(m); showModels(box, model); }
                }));
            }
            box.addView(f, U.lp(U.MP, U.WC, 0, 4, 0, 4));
            if (models.size() > 60) box.addView(U.tv(U.s(R.string.ai_more_models, models.size() - 60), T.TINY, T.muted));
        }

        void test(final LinearLayout box) {
            if (testing != null) testing.cancel();
            flushKey();
            box.removeAllViews();
            box.addView(thinking(U.s(R.string.ai_testing), null));
            final AiConfig c = config();
            final List<AiMessage> m = new ArrayList<AiMessage>();
            m.add(new AiMessage(AiMessage.SYSTEM, "Reply with the single word OK."));
            m.add(new AiMessage(AiMessage.USER, "ping"));
            testing = bg(new Job<String>() {
                @Override public String run(AiCancel cancel) throws AiException { return AiClient.chat(c, m, false, null, cancel); }
            }, new Done<String>() {
                @Override public void ok(String v) {
                    testing = null;
                    box.removeAllViews();
                    AiProvider p = AiProvider.byId(c.providerId);
                    String model = c.model != null && c.model.length() > 0 ? c.model : p != null ? p.defaultModel : "";
                    LinearLayout l = U.h();
                    l.addView(U.icon(Icons.CHECK, T.teal, 18));
                    TextView t = U.tv(U.s(R.string.ai_test_ok, model), T.SMALL, T.teal);
                    l.addView(t, U.lp(0, U.WC, 8, 0, 0, 0));
                    ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
                    box.addView(l, U.lp(U.MP, U.WC, 4, 10, 0, 0));
                    changed();
                }
                @Override public void fail(AiException e) {
                    testing = null;
                    box.removeAllViews();
                    box.addView(errorLine(e), U.lp(U.MP, U.WC, 0, 8, 0, 0));
                }
            }, aliveView(box));
        }

        View errorLine(AiException e) {
            LinearLayout l = U.v();
            l.addView(U.tv(error(e), T.SMALL, T.coral));
            if (e.detail != null && e.detail.length() > 0) l.addView(U.ell(U.tv(e.detail, T.TINY, T.muted), 3));
            return l;
        }
    }

    private static Alive aliveView(final View v) {
        return new Alive() { @Override public boolean alive() { return v.getWindowToken() != null; } };
    }

    /** Hides embedding, audio, image and moderation models: only chat models make sense here. */
    static List<String> chatModels(List<String> all) {
        List<String> out = new ArrayList<String>();
        String[] skip = {"embed", "whisper", "tts", "dall-e", "image", "moderation", "audio", "transcribe",
                "realtime", "babbage", "davinci", "rerank", "guard", "imagen", "veo", "speech", "sora"};
        for (String m : all) {
            String l = m.toLowerCase(Locale.ROOT);
            boolean bad = false;
            for (String s : skip) if (l.contains(s)) { bad = true; break; }
            if (!bad) out.add(m);
        }
        return out;
    }

    /** TextWatcher with only afterTextChanged to fill in. */
    abstract static class Watch implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
    }

    /** Wrapping row of chips (there is no flow layout on API 14). */
    static final class Flow extends ViewGroup {
        private final int gap = U.dp(8);

        Flow(Context c) { super(c); }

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
}
