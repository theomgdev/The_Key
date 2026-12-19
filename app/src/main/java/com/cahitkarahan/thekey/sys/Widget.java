package com.cahitkarahan.thekey.sys;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.view.View;
import android.widget.RemoteViews;

import com.cahitkarahan.thekey.App;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;

import java.util.List;

/**
 * Home screen widget: today's Key, the next few things and a quiet done count.
 * Plain TextViews in a LinearLayout so it renders the same from Android 4.0 on.
 */
public final class Widget extends AppWidgetProvider {
    private static final int LINES = 4;

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        try { render(c, m, ids); } catch (Throwable ignored) { }
    }

    /**
     * Refreshes every widget on the home screen. MainActivity calls this after each save, so it also
     * re-arms reminders: that keeps alarms in step with edits without another hook in the activity.
     */
    public static void update(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            if (m != null) {
                int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
                if (ids != null && ids.length > 0) render(c, m, ids);
            }
        } catch (Throwable ignored) { }
        Alarms.schedule(c);
    }

    private static void render(Context c, AppWidgetManager m, int[] ids) {
        Prefs.init(c);
        Context lc = App.localized(c);
        Store st = App.store(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.w_label, lc.getString(R.string.sys_w_title));

        Item key = st.keyTask(), doneKey = null;
        // Once today's Key is done the widget says so, instead of asking to pick one again.
        if (key != null && key.kind == Item.HABIT && st.doneToday(key)) { doneKey = key; key = null; }
        if (key == null && doneKey == null) for (Item i : st.doneOn(Dates.today())) if (i.key) { doneKey = i; break; }
        int text = c.getResources().getColor(R.color.w_text), muted = c.getResources().getColor(R.color.w_muted);
        if (doneKey != null) {
            v.setTextViewText(R.id.w_key, "✓ " + doneKey.title);
            v.setTextColor(R.id.w_key, muted);
            v.setOnClickPendingIntent(R.id.w_key, Alarms.open(c, 0, null));
        } else if (key != null) {
            v.setTextViewText(R.id.w_key, key.title);
            v.setTextColor(R.id.w_key, text);
            v.setOnClickPendingIntent(R.id.w_key, Alarms.open(c, key.id, null));
        } else {
            v.setTextViewText(R.id.w_key, lc.getString(R.string.sys_w_pick));
            v.setTextColor(R.id.w_key, muted);
            v.setOnClickPendingIntent(R.id.w_key, Alarms.open(c, 0, null));
        }

        // The next few open things for today, in the app's own order; habits already done drop out.
        List<Item> today = st.today();
        StringBuilder b = new StringBuilder();
        int shown = 0, more = 0;
        for (Item i : today) {
            if (i == key || i.kind == Item.HABIT && st.doneToday(i)) continue;
            if (shown < LINES) {
                if (b.length() > 0) b.append('\n');
                b.append("○ ").append(i.title);
                shown++;
            } else more++;
        }
        if (more > 0) b.append('\n').append(lc.getResources().getQuantityString(R.plurals.sys_w_more, more, more));
        if (shown == 0) b.append(lc.getString(R.string.sys_w_clear));
        v.setTextViewText(R.id.w_rest, b.toString());

        int done = st.doneOn(Dates.today()).size();
        if (done > 0) {
            v.setTextViewText(R.id.w_done, lc.getResources().getQuantityString(R.plurals.sys_w_done, done, done));
            v.setViewVisibility(R.id.w_done, View.VISIBLE);
        } else v.setViewVisibility(R.id.w_done, View.GONE);

        v.setOnClickPendingIntent(R.id.w_root, Alarms.open(c, 0, null));
        m.updateAppWidget(ids, v);
    }
}
