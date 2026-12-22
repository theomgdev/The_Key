package com.cahitkarahan.thekey;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Rewards;
import com.cahitkarahan.thekey.core.Score;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Alarms;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.sys.Widget;
import com.cahitkarahan.thekey.ui.Txt;
import com.cahitkarahan.thekey.ui.Burst;
import com.cahitkarahan.thekey.ui.Coach;
import com.cahitkarahan.thekey.ui.Fmt;
import com.cahitkarahan.thekey.ui.Editor;
import com.cahitkarahan.thekey.ui.Fx;
import com.cahitkarahan.thekey.ui.Icons;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.Sheet;
import com.cahitkarahan.thekey.ui.Snack;
import com.cahitkarahan.thekey.ui.T;
import com.cahitkarahan.thekey.ui.U;
import com.cahitkarahan.thekey.ui.screens.AiScreen;
import com.cahitkarahan.thekey.ui.screens.CompassScreen;
import com.cahitkarahan.thekey.ui.screens.GoalScreen;
import com.cahitkarahan.thekey.ui.screens.GoalsScreen;
import com.cahitkarahan.thekey.ui.screens.Onboarding;
import com.cahitkarahan.thekey.ui.screens.PlanScreen;
import com.cahitkarahan.thekey.ui.screens.ReviewScreen;
import com.cahitkarahan.thekey.ui.screens.SettingsScreen;
import com.cahitkarahan.thekey.ui.screens.TodayScreen;
import com.cahitkarahan.thekey.ui.screens.TrophyScreen;

import java.util.ArrayList;
import java.util.List;

/** The one activity. Builds the shell (header, page area, bottom bar, overlay) in code. */
public final class MainActivity extends Activity implements Store.Listener {
    public Store st;
    public FrameLayout overlay;
    private FrameLayout page;
    private LinearLayout header, nav, col;
    private TextView titleView, subView;
    private LinearLayout actions;
    private ImageView backBtn, fabView;
    private final Screen[] tabs = new Screen[5];
    private int tab;
    private final List<Screen> stack = new ArrayList<Screen>();
    private final List<Sheet> sheets = new ArrayList<Sheet>();
    private int insetTop, insetBottom;
    private Configuration lastConfig;
    private boolean saveQueued, restartPending, shown, resumed;
    /** Where the last celebrated tap was (overlay coordinates), for the points that rise from it. */
    private float[] tapAt;
    /** Rolls the pages over to the new day when midnight passes with the app open. */
    private final Runnable midnight = new Runnable() {
        @Override public void run() { Prefs.put(Prefs.LAST_OPEN, Dates.now()); newDay(); nextMidnight(); }
    };

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(App.localized(base)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        setIntent(safe(getIntent()));
        if (BuildConfig.DEBUG && debugPrefs(getIntent())) return;
        T.apply(this, Prefs.theme(), Prefs.b(Prefs.MATERIAL_YOU, false));
        if (Build.VERSION.SDK_INT >= 31) nightMode31(Prefs.theme());
        U.init(this);
        lastConfig = new Configuration(getResources().getConfiguration());
        U.Anim.on = animationsOn();
        st = App.store(this);
        firstRunImports();
        if (Prefs.fade()) st.applyFading(Prefs.fadeDays(), Prefs.vanish());
        st.tidyKeys();
        Score.userEnergy = Prefs.i(Prefs.ENERGY, 0);
        buildShell();
        st.listen(this);
        tabs[0] = new TodayScreen();
        tabs[1] = new GoalsScreen();
        tabs[2] = new PlanScreen();
        tabs[3] = new CompassScreen();
        tabs[4] = new ReviewScreen();
        // After process death, and when reopened from Recents, the system hands back the original
        // intent: a share, a notification tap or a "reopen Settings" was already handled then.
        boolean fresh = b == null && (getIntent().getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0;
        // A restart (theme, language, system change) passes the tab it came from in the intent.
        int start = b != null ? b.getInt("tab", 0) : getIntent().getIntExtra("tab", 0);
        showTab(start >= 0 && start < tabs.length ? start : 0);
        // The first run with rewards credits what was already done, quietly, and says so once.
        boolean credit = !st.meta.has("rw");
        rewards();
        if (credit && Rewards.xp(st) > 0 && Prefs.rewards() && b == null) {
            snack(Txt.s("rw_credited", Fmt.num(Rewards.xp(st))), Txt.s("rw_see"), new Runnable() {
                @Override public void run() { push(new TrophyScreen()); }
            });
        }
        if (st.recovered != 0) {
            // Tell the person once; the store object outlives this activity.
            snack(getString(st.recovered == 1 ? R.string.data_restored : R.string.data_unreadable), null, null);
            st.recovered = 0;
        }
        boolean firstRun = !Prefs.b(Prefs.ONBOARDED, false) && st.items.isEmpty();
        Bundle intro = b == null ? null : b.getBundle("intro");
        if (!firstRun && (b != null ? b.getBoolean("settings") : fresh && getIntent().getBooleanExtra("settings", false))) {
            getIntent().removeExtra("settings");
            push(new SettingsScreen());
        }
        if (firstRun || intro != null) push(new Onboarding(intro));
        if (BuildConfig.DEBUG && b == null) debugScreen(getIntent());
        if (fresh) handleIntent(getIntent());
        Alarms.schedule(this);
        if (Build.VERSION.SDK_INT >= 33) registerBack();
    }

    // ---- shell ----

    private void buildShell() {
        Window w = getWindow();
        w.getDecorView().setBackgroundColor(T.bg);
        edgeToEdge(w);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(T.bg);
        col = U.v();
        root.addView(col, new FrameLayout.LayoutParams(U.MP, U.MP));

        header = U.h();
        U.pad(header, 8, 8, 8, 4);
        backBtn = U.iconBtn(Icons.BACK, T.text, getString(R.string.back), new Runnable() {
            @Override public void run() { onBackPressed(); }
        });
        header.addView(backBtn);
        LinearLayout titles = U.v();
        titleView = U.title("", T.H1);
        U.ell(titleView, 1);
        subView = U.tv("", T.SMALL, T.muted);
        U.ell(subView, 1);
        titles.addView(titleView);
        titles.addView(subView);
        header.addView(titles, U.lp(0, U.WC, 8, 0, 0, 0));
        ((LinearLayout.LayoutParams) titles.getLayoutParams()).weight = 1;
        actions = U.h();
        header.addView(actions);
        col.addView(header, U.lp(U.MP, U.WC));

        page = new FrameLayout(this);
        col.addView(page, new LinearLayout.LayoutParams(U.MP, 0, 1f));

        nav = U.h();
        nav.setBackgroundColor(T.surface);
        U.pad(nav, 4, 4, 4, 4);
        col.addView(U.divider());
        col.addView(nav, U.lp(U.MP, U.WC));
        String[] icons = {Icons.SUN, Icons.MOUNTAIN, Icons.PLAN, Icons.COMPASS, Icons.REVIEW};
        int[] labels = {R.string.tab_today, R.string.tab_goals, R.string.tab_plan, R.string.tab_compass, R.string.tab_review};
        for (int i = 0; i < 5; i++) nav.addView(navItem(i, icons[i], getString(labels[i])), U.weight(1));
        // With the keyboard up the page is lifted by the keyboard minus the bar's height, and the bar shrinks
        // when it drops the system-bar padding: measure again once its new height is known.
        nav.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (b - t != ob - ot) padPage();
            }
        });

        fabView = new ImageView(this);
        fabView.setImageDrawable(Icons.get(Icons.PLUS, T.onAccent, 2.4f));
        U.pad(fabView, 16);
        U.bg(fabView, U.oval(T.accent));
        U.elevate(fabView, 6);
        fabView.setContentDescription(getString(R.string.add));
        U.tap(fabView, 28, new Runnable() { @Override public void run() { current().onFab(); } });
        FrameLayout.LayoutParams fp = U.flp(U.dp(58), U.dp(58), Gravity.BOTTOM | Gravity.END);
        fp.setMargins(0, 0, U.dp(18), U.dp(18));
        page.addView(fabView, fp);

        overlay = new FrameLayout(this);
        root.addView(overlay, new FrameLayout.LayoutParams(U.MP, U.MP));
        // Rotation, split screen and foldables: open sheets take the new width once it is known.
        overlay.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (r - l != or - ol) for (Sheet s : sheets) s.fit();
            }
        });
        setContentView(root);
        applyInsets(root, col);
    }

    /**
     * Tells Android 12+ which theme the app shows, so the launch splash (drawn from the window background
     * before any code runs) is dark for a dark choice and light for a light one instead of flashing the
     * system's. A change arrives as a uiMode change, which only rebuilds when the theme follows the system.
     */
    @TargetApi(31)
    private void nightMode31(int mode) {
        try {
            android.app.UiModeManager um = (android.app.UiModeManager) getSystemService(UI_MODE_SERVICE);
            if (um != null) um.setApplicationNightMode(mode == T.MODE_SYSTEM ? android.app.UiModeManager.MODE_NIGHT_AUTO
                    : mode == T.MODE_LIGHT ? android.app.UiModeManager.MODE_NIGHT_NO : android.app.UiModeManager.MODE_NIGHT_YES);
        } catch (Throwable ignored) { }
    }

    private View navItem(final int i, String icon, String label) {
        LinearLayout it = U.v();
        it.setGravity(Gravity.CENTER);
        U.pad(it, 0, 6, 0, 6);
        ImageView ic = new ImageView(this);
        ic.setImageDrawable(Icons.get(icon, T.muted));
        U.pad(ic, 4, 3, 4, 3);
        it.addView(ic, U.lp(U.dp(52), U.dp(30)));
        TextView t = U.tv(label, T.TINY, T.muted);
        t.setTypeface(U.medium);
        t.setGravity(Gravity.CENTER);
        U.ell(t, 1);
        it.addView(t, U.lp(U.MP, U.WC));
        it.setContentDescription(label);
        U.tap(it, 16, new Runnable() { @Override public void run() { if (tab == i && stack.isEmpty()) scrollTop(); else showTab(i); } });
        return it;
    }

    private void paintNav() {
        for (int i = 0; i < nav.getChildCount(); i++) {
            LinearLayout it = (LinearLayout) nav.getChildAt(i);
            boolean on = i == tab;
            ImageView ic = (ImageView) it.getChildAt(0);
            String[] icons = {Icons.SUN, Icons.MOUNTAIN, Icons.PLAN, Icons.COMPASS, Icons.REVIEW};
            ic.setImageDrawable(Icons.get(icons[i], on ? T.accent : T.muted, on ? 2.2f : 1.8f));
            U.bg(ic, on ? U.round(T.a(T.accent, 36), 15, 0) : null);
            ((TextView) it.getChildAt(1)).setTextColor(on ? T.text : T.muted);
            it.setSelected(on);
        }
    }

    @SuppressWarnings("deprecation")
    private void edgeToEdge(Window w) {
        if (Build.VERSION.SDK_INT < 21) return;
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (!T.dark && Build.VERSION.SDK_INT >= 23) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (!T.dark && Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        w.getDecorView().setSystemUiVisibility(flags);
        bars(w);
        if (Build.VERSION.SDK_INT >= 30) appearance30(w);
    }

    /** 11+: the same dark-or-light bar icons through the current API, which 15+ edge-to-edge goes by. */
    @TargetApi(30)
    private void appearance30(Window w) {
        try {
            int both = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            android.view.WindowInsetsController c = w.getInsetsController();
            if (c != null) c.setSystemBarsAppearance(T.dark ? 0 : both, both);
        } catch (Throwable ignored) { }
    }

    @TargetApi(21)
    @SuppressWarnings("deprecation")
    private void bars(Window w) {
        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        // Dark status icons exist only from 6.0; before that a light page gets a scrim so the white ones stay readable.
        w.setStatusBarColor(!T.dark && Build.VERSION.SDK_INT < 23 ? 0x66000000 : 0);
        w.setNavigationBarColor(Build.VERSION.SDK_INT >= 26 || T.dark ? 0 : 0x66000000);
    }

    private void applyInsets(final View root, final View col) {
        if (Build.VERSION.SDK_INT < 21) return;
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override @TargetApi(21) @SuppressWarnings("deprecation")
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                insetTop = in.getSystemWindowInsetTop();
                insetBottom = in.getSystemWindowInsetBottom();
                col.setPadding(in.getSystemWindowInsetLeft(), insetTop, in.getSystemWindowInsetRight(), 0);
                // Sheets and messages keep clear of a side navigation bar or a camera cutout in landscape.
                overlay.setPadding(in.getSystemWindowInsetLeft(), 0, in.getSystemWindowInsetRight(), 0);
                boolean ime = insetBottom > U.dp(120);
                nav.setPadding(U.dp(4), U.dp(4), U.dp(4), U.dp(4) + (ime ? 0 : insetBottom));
                padPage();
                for (Sheet s : sheets) s.panel.setPadding(0, 0, 0, insetBottom);
                return in;
            }
        });
        root.requestApplyInsets();
    }

    private void padPage() {
        boolean ime = insetBottom > U.dp(120), tabs = nav.getVisibility() == View.VISIBLE;
        int b = tabs ? (ime ? Math.max(0, insetBottom - nav.getHeight()) : 0) : insetBottom;
        page.setPadding(0, 0, 0, b);
    }

    // ---- navigation ----

    public Screen current() { return stack.isEmpty() ? tabs[tab] : stack.get(stack.size() - 1); }

    public void showTab(int i) {
        if (current() != null) current().onHide();
        // A tapped tab keeps TalkBack's focus and is read out; leaving a pushed page removes what had focus.
        boolean say = !stack.isEmpty();
        stack.clear();
        tab = i;
        paintNav();
        show(tabs[i], say);
    }

    public void push(Screen s) {
        View v = page.getChildAt(0);
        current().scrollY = v instanceof ScrollView ? v.getScrollY() : 0; // restored on the way back
        current().onHide();
        stack.add(s);
        show(s, true);
    }

    public void pop() {
        if (stack.isEmpty()) return;
        stack.remove(stack.size() - 1).onHide();
        final Screen back = current();
        show(back, true);
        final View v = page.getChildAt(0);
        if (back.scrollY > 0 && v instanceof ScrollView) {
            v.post(new Runnable() { @Override public void run() { v.scrollTo(0, back.scrollY); } });
        }
    }

    private void show(Screen s, boolean say) {
        s.a = this;
        s.st = st;
        boolean isTab = stack.isEmpty();
        header.setVisibility(s instanceof Onboarding ? View.GONE : View.VISIBLE);
        nav.setVisibility(isTab ? View.VISIBLE : View.GONE);
        backBtn.setVisibility(isTab ? View.GONE : View.VISIBLE);
        header.setPadding(U.dp(isTab ? 16 : 4), U.dp(8), U.dp(8), U.dp(4));
        padPage();
        render(s, false);
        s.onShow();
        // A new page replaces the old views, so TalkBack would be left on nothing: say where we are.
        if (say && shown) U.say(titleView, s.title());
        shown = true;
    }

    public void refresh(Screen s) { if (s == current()) render(s, true); }

    private void render(Screen s, boolean keepScroll) {
        int y = 0;
        View old = page.getChildCount() > 1 ? page.getChildAt(0) : null;
        if (keepScroll && old instanceof ScrollView) y = old.getScrollY();
        if (old != null) page.removeView(old);
        titleView.setText(s.title());
        String sub = s.subtitle();
        subView.setText(sub == null ? "" : sub);
        subView.setVisibility(sub == null ? View.GONE : View.VISIBLE);
        actions.removeAllViews();
        List<Object[]> acts = new ArrayList<Object[]>();
        s.headerActions(acts);
        if (s.isTab()) {
            if (Prefs.rewards()) acts.add(new Object[]{Icons.TROPHY, Txt.s("rw_title"), new Runnable() {
                @Override public void run() { push(new TrophyScreen()); }
            }});
            acts.add(new Object[]{Icons.SPARK, getString(R.string.ai_title), new Runnable() {
                @Override public void run() { push(new AiScreen()); }
            }});
            acts.add(new Object[]{Icons.SLIDERS, getString(R.string.settings), new Runnable() {
                @Override public void run() { push(new SettingsScreen()); }
            }});
        }
        for (Object[] a : acts) {
            // The trophy glows brass while an achievement waits to be seen.
            int color = a[0] == Icons.SPARK ? T.violet
                    : a[0] == Icons.TROPHY && Rewards.lastEarned(st) > Prefs.l(Prefs.TROPHY_SEEN, 0) ? T.accent : T.text;
            actions.addView(U.iconBtn((String) a[0], color, (String) a[1], (Runnable) a[2]));
        }
        View body = s.build();
        page.addView(body, 0, new FrameLayout.LayoutParams(U.MP, U.MP));
        if (keepScroll && body instanceof ScrollView && y > 0) {
            final View bb = body;
            final int yy = y;
            body.post(new Runnable() { @Override public void run() { bb.scrollTo(0, yy); } });
        } else if (!keepScroll) U.enter(body, 0);
        fabView.setVisibility(s.fab() ? View.VISIBLE : View.GONE);
    }

    private void scrollTop() {
        View v = page.getChildAt(0);
        if (v instanceof ScrollView) ((ScrollView) v).smoothScrollTo(0, 0);
    }

    // ---- sheets, editor, feedback ----

    public Sheet sheet() {
        final Sheet s = Sheet.show(overlay);
        s.panel.setPadding(0, 0, 0, insetBottom);
        sheets.add(s);
        modal();
        final Sheet.OnClose prev = s.onClose;
        s.onClose = new Sheet.OnClose() {
            @Override public void closed() {
                sheets.remove(s);
                modal();
                if (prev != null) prev.closed();
                if (restartPending && sheets.isEmpty()) { restartPending = false; recreate(); }
            }
        };
        return s;
    }

    /** Only the top sheet is there for TalkBack; the page and any sheet under it are hidden, as they are to the eye. */
    private void modal() {
        if (Build.VERSION.SDK_INT < 19) return;
        int n = sheets.size();
        hide19(col, n > 0);
        for (int k = 0; k < n; k++) hide19(sheets.get(k).root, k < n - 1);
    }

    @TargetApi(19)
    private static void hide19(View v, boolean hide) {
        v.setImportantForAccessibility(hide ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    /** Opens the editor for an item (null = new). parent links a new task to a goal. */
    public void edit(Item it, Item parent) { Editor.open(this, it, parent, null); }

    public void snack(String text, String action, Runnable onAction) {
        // Above the bottom bar, or above the keyboard / system bar when one of those is higher.
        boolean bar = nav.getVisibility() == View.VISIBLE && insetBottom <= U.dp(120);
        Snack.show(overlay, text, action, onAction, bar ? nav.getHeight() : insetBottom);
    }

    public void celebrate(View from) {
        int[] w = new int[2], h = new int[2];
        from.getLocationInWindow(w);
        overlay.getLocationInWindow(h);
        tapAt = new float[]{w[0] - h[0] + from.getWidth() / 2f, w[1] - h[1] + from.getHeight() / 2f};
        if (Prefs.celebrate()) Burst.at(overlay, from);
    }

    /** Brings points and achievements up to date and shows what was just earned. */
    public void rewards() {
        List<Rewards.Event> ev = Rewards.sync(st, Prefs.l(Prefs.WEEK_REVIEWED, 0));
        Fx.show(this, ev, tapAt);
        tapAt = null;
    }

    public int insetTop() { return insetTop; }

    /** Toggles an item done with undo and a small celebration. */
    public void toggleDone(final Item it, View from) {
        final boolean done = it.status != Item.DONE && !(it.kind == Item.HABIT && st.doneToday(it));
        final boolean wasKey = it.key; // complete() clears the flag on tasks
        st.complete(it, done);
        if (done) {
            celebrate(from);
            String msg = wasKey ? getString(R.string.done_key) : it.kind == Item.HABIT && it.streak > 1 && Prefs.streaks()
                    ? getString(R.string.done_streak, it.streak) : getString(R.string.done_one);
            snack(msg, getString(R.string.undo), new Runnable() {
                @Override public void run() {
                    st.complete(it, false);
                    if (wasKey) it.key = true;
                    st.changed();
                }
            });
        }
        st.changed();
    }

    public void delete(final Item it) {
        final List<Item> gone = st.remove(it);
        st.changed();
        snack(getString(R.string.deleted, gone.size()), getString(R.string.undo), new Runnable() {
            @Override public void run() { st.restore(gone); st.changed(); }
        });
    }

    @Override public void onStoreChanged() {
        rewards();
        refresh(current());
        if (!saveQueued) {
            saveQueued = true;
            page.postDelayed(new Runnable() {
                @Override public void run() { saveQueued = false; App.save(MainActivity.this); Widget.update(MainActivity.this); askToNotify(); }
            }, 400);
        }
    }

    /**
     * Android 13+ shows no notification until the person allows it, and reminders are on by default, so a
     * reminder would silently never come. Ask once, at the moment it makes sense: the first time something
     * has a time. A "no" stays a no; Settings then shows how to turn notifications on.
     */
    private void askToNotify() {
        if (Build.VERSION.SDK_INT < 33 || !resumed || isFinishing() || !Prefs.remind() || Prefs.b("notifAsked", false) || Alarms.canNotify(this)
                || !Alarms.wanted(st)) return;
        Prefs.put("notifAsked", true);
        SettingsScreen.askNotifications(this);
    }

    /** Rebuilds everything after a theme or language change. */
    public void restart(int toTab) { restart(toTab, false); }

    /** Same, and reopens Settings on top when the change came from there. */
    public void restart(int toTab, boolean settings) {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("tab", toTab);
        i.putExtra("settings", settings);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        finish();
        overridePendingTransition(0, 0);
        startActivity(i);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    public void openGoal(Item g) { push(new GoalScreen(g)); }

    // ---- lifecycle ----

    // Below Android 13 back arrives here; from 13 on registerBack() handles it (no AndroidX by design).
    @Override @SuppressWarnings("deprecation") @SuppressLint("GestureBackNavigation")
    public void onBackPressed() { if (!handleBack()) super.onBackPressed(); }

    /** Closes the top sheet, pops a page or returns to Today. False when there is nothing left to close. */
    private boolean handleBack() {
        // Skip a sheet that is already sliding away, so a quick second back press closes the next thing.
        for (int k = sheets.size() - 1; k >= 0; k--) if (sheets.get(k).isOpen()) { sheets.get(k).dismiss(); return true; }
        if (current().onBack()) return true;
        if (!stack.isEmpty()) { pop(); return true; }
        if (tab != 0) { showTab(0); return true; }
        return false;
    }

    /** Android 13+ routes back through OnBackInvokedDispatcher (predictive back). */
    @TargetApi(33)
    private void registerBack() {
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            new android.window.OnBackInvokedCallback() {
                @Override public void onBackInvoked() { if (!handleBack()) moveTaskToBack(true); }
            });
    }

    @Override public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_N && e.isCtrlPressed()) { edit(null, null); return true; }
        return super.onKeyDown(code, e);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        SettingsScreen.onResult(this, req, res, data);
    }

    // No super call: Activity's version is empty and is API 23 (lint NewApi at minSdk 14).
    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        SettingsScreen.onPermission(this, req, perms, results);
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); i = safe(i); setIntent(i); handleIntent(i); }

    /** Another app can start this exported activity with extras we cannot unpack; drop them instead of crashing. */
    private static Intent safe(Intent i) {
        try {
            if (i != null) i.hasExtra("item");
            return i;
        } catch (Throwable t) { return new Intent(); }
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        U.Anim.on = animationsOn(); // the system switch may have changed while we were away
        long last = Prefs.l(Prefs.LAST_OPEN, 0);
        Prefs.put(Prefs.LAST_OPEN, Dates.now());
        if (last != 0 && Dates.startOfDay(last) != Dates.today()) newDay();
        if (st != null && shown) rewards(); // a task finished from a notification while we were away
        nextMidnight();
        // Notifications may have been allowed in system settings while we were away.
        if (current() instanceof SettingsScreen) refresh(current());
    }

    private void newDay() {
        if (Prefs.fade()) st.applyFading(Prefs.fadeDays(), Prefs.vanish());
        st.tidyKeys();
        refresh(current());
    }

    private void nextMidnight() {
        page.removeCallbacks(midnight);
        page.postDelayed(midnight, Dates.addDays(Dates.today(), 1) - Dates.now() + 1000);
    }

    /**
     * The manifest keeps the activity alive through rotations and system changes so the screen
     * stack and an open editor survive. Changes that alter colours, text size or density need a
     * fresh start; a new window size only needs the current screen laid out again.
     */
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        // Below 4.2 the app language lives in the shared Resources, which a system change resets.
        if (Build.VERSION.SDK_INT < 17 && Prefs.s(Prefs.LANG, "").length() > 0) App.localized(getBaseContext());
        Configuration old = lastConfig;
        lastConfig = new Configuration(c);
        if (old == null || st == null) return;
        boolean night = (old.uiMode & Configuration.UI_MODE_NIGHT_MASK) != (c.uiMode & Configuration.UI_MODE_NIGHT_MASK);
        boolean looks = old.fontScale != c.fontScale || densityChanged(old, c)
                || (night && Prefs.theme() == T.MODE_SYSTEM)
                || (Prefs.s(Prefs.LANG, "").length() == 0 && old.locale != null && !old.locale.equals(c.locale));
        if (looks) {
            App.save(this);
            // An open sheet may be the editor with typed text: rebuild once it closes, not under the user's fingers.
            // recreate() keeps the task (a fresh start from the background may be refused) and saves the tab.
            if (sheets.isEmpty()) recreate(); else restartPending = true;
            return;
        }
        if (old.orientation != c.orientation || old.screenWidthDp != c.screenWidthDp || old.screenHeightDp != c.screenHeightDp) {
            render(current(), true);
        }
    }

    private static boolean densityChanged(Configuration a, Configuration b) {
        return Build.VERSION.SDK_INT >= 17 && densityDpi17(a) != densityDpi17(b);
    }

    @TargetApi(17)
    private static int densityDpi17(Configuration c) { return c.densityDpi; }

    @Override protected void onPause() { super.onPause(); resumed = false; page.removeCallbacks(midnight); App.save(this); Widget.update(this); }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
        out.putBoolean("settings", stack.size() > 0 && stack.get(0) instanceof SettingsScreen);
        if (current() instanceof Onboarding) out.putBundle("intro", ((Onboarding) current()).draft());
    }

    @Override protected void onDestroy() {
        if (st != null) {
            st.unlisten(this);
            // The page on top was never told it went away: a running focus timer kept ticking into the old
            // views (and kept this activity alive) after a rebuild, and an AI request kept running.
            Screen cur = current();
            if (cur != null) cur.onHide();
        }
        super.onDestroy();
    }

    private void handleIntent(Intent i) {
        if (i == null) return;
        if (Intent.ACTION_SEND.equals(i.getAction())) {
            // Some apps send styled text, and browsers put the page title in the subject and only the link in the text.
            CharSequence cs = i.getCharSequenceExtra(Intent.EXTRA_TEXT), sub = i.getCharSequenceExtra(Intent.EXTRA_SUBJECT);
            String text = cs == null ? "" : cs.toString().trim(), subject = sub == null ? "" : sub.toString().trim();
            if (subject.length() > 0 && !text.contains(subject) && text.indexOf(' ') < 0) text = (subject + " " + text).trim();
            if (text.length() > 0) Editor.open(this, null, null, text);
        } else if ("com.cahitkarahan.thekey.ADD".equals(i.getAction())) {
            edit(null, null);
        } else if ("com.cahitkarahan.thekey.PLAN".equals(i.getAction())) {
            showTab(2);
        } else if ("com.cahitkarahan.thekey.PLAN_TOMORROW".equals(i.getAction())) {
            showTab(0);
            Coach.planTomorrow(this);
        } else if (i.hasExtra("item")) {
            Item it = st.get(i.getLongExtra("item", 0));
            if (it != null && it.kind == Item.GOAL) openGoal(it);
            else if (it != null) edit(it, null);
        }
        i.setAction(null);
        i.removeExtra("item");
    }

    private void firstRunImports() {
        if (Prefs.b(Prefs.LEGACY_DONE, false)) return;
        try {
            java.io.File dir = getExternalFilesDir(null);
            if (dir == null) return; // storage not mounted yet: try again on the next start
            Prefs.put(Prefs.LEGACY_DONE, true);
            if (st.importLegacy(dir) > 0) { Prefs.put(Prefs.ONBOARDED, true); App.save(this); }
        } catch (Throwable ignored) { }
    }

    @SuppressWarnings("deprecation")
    private boolean animationsOn() {
        try {
            float s = Build.VERSION.SDK_INT >= 17
                    ? Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
                    : Settings.System.getFloat(getContentResolver(), "animator_duration_scale", 1f);
            return s > 0f;
        } catch (Throwable t) { return true; }
    }

    // ---- debug-only hooks for screenshots (ignored in release builds) ----

    private boolean debugPrefs(Intent i) {
        if (i == null || !i.hasExtra("tk_screen") && !i.hasExtra("tk_theme") && !i.hasExtra("tk_lang")) return false;
        String theme = i.getStringExtra("tk_theme"), lang = i.getStringExtra("tk_lang");
        if (theme != null) Prefs.put(Prefs.THEME, "light".equals(theme) ? T.MODE_LIGHT : T.MODE_DARK);
        if (lang != null && !lang.equals(Prefs.s(Prefs.LANG, ""))) {
            Prefs.put(Prefs.LANG, lang);
            Intent again = new Intent(i);
            finish();
            startActivity(again);
            return true;
        }
        return false;
    }

    private void debugScreen(Intent i) {
        if (i == null) return;
        if (i.getBooleanExtra("tk_demo", false)) {
            try {
                // Credit the demo week afresh and quietly: the old ledger must go before the demo's own
                // change runs a sync, or every demo item would count as newly earned (and open a door).
                st.meta.remove("rw");
                Class.forName("com.cahitkarahan.thekey.Demo").getMethod("seed", Store.class).invoke(null, st);
                Prefs.put(Prefs.ONBOARDED, true);
                Rewards.sync(st, Prefs.l(Prefs.WEEK_REVIEWED, 0));
                App.save(this);
            } catch (Throwable ignored) { }
        }
        String scr = i.getStringExtra("tk_screen");
        if (scr == null) return;
        String[] t = {"today", "goals", "tasks", "compass", "review"};
        for (int k = 0; k < t.length; k++) if (t[k].equals(scr)) showTab(k);
        if ("matrix".equals(scr)) { Prefs.put(Prefs.PLAN_VIEW, "matrix"); showTab(2); }
        if ("ai".equals(scr)) push(new AiScreen());
        if ("settings".equals(scr)) push(new SettingsScreen());
        if ("onboarding".equals(scr)) push(new Onboarding());
        if ("add".equals(scr)) edit(null, null);
        if ("trophies".equals(scr)) push(new TrophyScreen());
        if ("harvest".equals(scr)) com.cahitkarahan.thekey.ui.Harvest.open(this);
        if ("goal".equals(scr)) {
            for (Item g : st.of(Item.GOAL, true)) { openGoal(g); break; }
        }
        i.removeExtra("tk_screen");
        i.removeExtra("tk_demo");
    }

}
