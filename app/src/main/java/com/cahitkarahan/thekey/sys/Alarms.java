package com.cahitkarahan.thekey.sys;

import android.annotation.TargetApi;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import com.cahitkarahan.thekey.App;
import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.R;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Repeat;
import com.cahitkarahan.thekey.core.Store;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reminders without the exact-alarm permission: per-item reminders for the next 36 hours,
 * a morning brief and an evening "plan tomorrow tonight" nudge. Alarms are windowed or
 * allow-while-idle, so Android may move them a few minutes to save battery.
 * Also receives boot, app update, time and time zone changes, which clear or shift alarms.
 */
public final class Alarms extends BroadcastReceiver {
    static final String PKG = "com.cahitkarahan.thekey.";
    static final String A_ITEM = PKG + "REMIND", A_MORNING = PKG + "MORNING", A_EVENING = PKG + "EVENING",
            A_DONE = PKG + "REMIND_DONE", A_TOMORROW = PKG + "REMIND_TOMORROW", A_TICK = PKG + "TICK",
            A_MIDNIGHT = PKG + "MIDNIGHT";
    /** Opens the Plan tab (MainActivity already handles this action). */
    public static final String A_PLAN = PKG + "PLAN_TOMORROW";
    static final String CHANNEL = "reminders";
    /** Notification ids of the two daily notes; item notifications use ids derived from the item id. */
    private static final int N_MORNING = 1, N_EVENING = 2;
    /** Bookkeeping in the settings file: which item alarms are set and when each daily note last went out. */
    private static final String K_IDS = "alarmIds", K_LAST_M = "alarmLastMorning", K_LAST_E = "alarmLastEvening";
    /** AlarmManager allows a few hundred alarms per app; a day and a half of reminders never needs more. */
    private static final int MAX_ITEMS = 48;
    private static final long HORIZON = 36 * Dates.HOUR;

    @Override public void onReceive(Context c, Intent i) {
        try { handle(c, i); } catch (Throwable ignored) { }
        String act = i == null ? null : i.getAction();
        // Boot, update, clock, time zone and language changes: the widget's "today" and wording may be stale too.
        if (act != null && (act.startsWith("android.") || act.equals(A_MIDNIGHT))) Widget.update(c); // also re-arms the alarms
        else schedule(c);
    }

    private static void handle(Context c, Intent i) {
        Prefs.init(c);
        String act = i == null || i.getAction() == null ? "" : i.getAction();
        if (act.equals(A_DONE) || act.equals(A_TOMORROW)) {
            long id = i.getLongExtra("id", 0);
            Store st = App.store(c);
            Item it = st.get(id);
            if (it != null && it.status == Item.OPEN) {
                if (act.equals(A_DONE)) st.complete(it, true);
                // A habit comes back on its own schedule; "Tomorrow" just clears today's nudge.
                else if (it.kind != Item.HABIT) st.postpone(it, Dates.addDays(Dates.today(), 1));
                st.changed();
                App.save(c);
            }
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(nid(id));
            Widget.update(c);
        } else if (act.equals(A_ITEM)) item(c, i.getLongExtra("id", 0));
        else if (act.equals(A_MORNING)) morning(c);
        else if (act.equals(A_EVENING)) evening(c);
    }

    // ---- scheduling ----

    /** Sets every alarm from the current data and settings, and cancels stale ones. Cheap; safe to call often. */
    public static void schedule(Context c) {
        try { doSchedule(c); } catch (Throwable ignored) { }
    }

    private static void doSchedule(Context c) {
        Prefs.init(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        SharedPreferences p = Prefs.raw();
        Set<String> before = new HashSet<String>();
        for (String s : p.getString(K_IDS, "").split(",")) if (s.length() > 0) before.add(s);
        Set<String> now = new HashSet<String>();
        long t = Dates.now(), soonest = Long.MAX_VALUE;
        if (Prefs.remind()) {
            Store st = App.store(c);
            List<long[]> due = new ArrayList<long[]>();
            for (Item it : new ArrayList<Item>(st.items)) {
                long at = occurrence(it, t, t + HORIZON);
                if (at > 0) due.add(new long[]{at, it.id});
            }
            Collections.sort(due, new Comparator<long[]>() {
                @Override public int compare(long[] a, long[] b) { return a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0; }
            });
            for (int k = 0; k < due.size() && k < MAX_ITEMS; k++) {
                long[] d = due.get(k);
                set(am, d[0], itemIntent(c, d[1]), t);
                now.add(String.valueOf(d[1]));
                soonest = Math.min(soonest, d[0]);
            }
            long m = nextDaily(Prefs.morning(), p.getLong(K_LAST_M, 0)), e = nextDaily(Prefs.evening(), p.getLong(K_LAST_E, 0));
            set(am, m, daily(c, A_MORNING), t);
            set(am, e, daily(c, A_EVENING), t);
            soonest = Math.min(soonest, Math.min(m, e));
        } else {
            am.cancel(daily(c, A_MORNING));
            am.cancel(daily(c, A_EVENING));
        }
        // A windowed alarm waits for Doze to end, which can be hours on a phone lying still (the morning note at
        // 8:00 overnight). An allow-while-idle wake-up halfway to the next alarm reschedules everything on time,
        // so the closest one is always upgraded to allow-while-idle in the last 20 minutes. A few wake-ups a day.
        // The widget's "today" turns over at midnight. A non-waking alarm: with the screen off it simply runs
        // when the phone next wakes, which is when the widget can be seen again.
        midnight(am, Dates.addDays(Dates.today(), 1) + Dates.MIN, daily(c, A_MIDNIGHT));
        PendingIntent tick = daily(c, A_TICK);
        if (Build.VERSION.SDK_INT >= 23 && soonest != Long.MAX_VALUE && soonest - t > 20 * Dates.MIN)
            whileIdle(am, t + (soonest - t) / 2, tick);
        else am.cancel(tick);
        for (String id : before) {
            if (now.contains(id)) continue;
            try { am.cancel(itemIntent(c, Long.parseLong(id))); } catch (NumberFormatException ignored) { }
        }
        StringBuilder b = new StringBuilder();
        for (String id : now) { if (b.length() > 0) b.append(','); b.append(id); }
        p.edit().putString(K_IDS, b.toString()).apply();
    }

    /**
     * When an item wants a nudge inside (from, to]: its own reminder time, a task's due time,
     * or a timed habit's slot on a day it is scheduled and not done yet.
     */
    static long occurrence(Item it, long from, long to) {
        if (it.status != Item.OPEN || it.kind == Item.NOTE || it.kind == Item.GOAL && it.remind == 0) return 0;
        if (it.remind > from && it.remind <= to) return it.remind;
        if (!it.dueTime || it.due == 0) return 0;
        if (it.kind == Item.TASK) return it.due > from && it.due <= to ? it.due : 0;
        if (it.kind != Item.HABIT) return 0;
        int h = Dates.hour(it.due), m = Dates.minute(it.due);
        long today = Dates.today();
        for (int d = -1; d <= 2; d++) {
            long day = Dates.addDays(today, d);
            long at = Dates.atTime(day, h, m);
            if (at <= from || at > to) continue;
            if (Repeat.is(it.repeat) && !Repeat.on(it.repeat, day, it.created)) continue;
            if (it.lastDone >= day) continue; // already done that day
            return at;
        }
        return 0;
    }

    /** Next time a daily note is due: today at the hour, unless that has passed or it already went out today. */
    private static long nextDaily(int hour, long lastPosted) {
        long today = Dates.today(), at = Dates.atTime(today, hour, 0);
        if (at <= Dates.now() || lastPosted >= today) at = Dates.atTime(Dates.addDays(today, 1), hour, 0);
        return at;
    }

    /**
     * Inexact alarms only. Plain set() on 19+ may slide by up to 75% of the wait, so a far alarm gets a
     * 10 minute window instead. Close to the time, allow-while-idle (23+) keeps Doze from holding it for hours.
     * Every receive reschedules, so the daily notes keep upgrading the next reminders as they come close.
     */
    private static void set(AlarmManager am, long at, PendingIntent pi, long now) {
        if (Build.VERSION.SDK_INT >= 23 && at - now <= 20 * Dates.MIN) whileIdle(am, at, pi);
        else if (Build.VERSION.SDK_INT >= 19) window(am, at, pi);
        else am.set(AlarmManager.RTC_WAKEUP, at, pi);
    }

    @TargetApi(19)
    private static void window(AlarmManager am, long at, PendingIntent pi) {
        am.setWindow(AlarmManager.RTC_WAKEUP, at, 10 * Dates.MIN, pi);
    }

    private static void midnight(AlarmManager am, long at, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= 19) quietWindow(am, at, pi); else am.set(AlarmManager.RTC, at, pi);
    }

    @TargetApi(19)
    private static void quietWindow(AlarmManager am, long at, PendingIntent pi) {
        am.setWindow(AlarmManager.RTC, at, 5 * Dates.MIN, pi);
    }

    @TargetApi(23)
    private static void whileIdle(AlarmManager am, long at, PendingIntent pi) {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    // ---- pending intents ----

    /** Immutable where the platform knows the flag (23+); extras are fixed when the intent is made. */
    public static int flags() {
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) f |= immutable();
        return f;
    }

    @TargetApi(23)
    private static int immutable() { return PendingIntent.FLAG_IMMUTABLE; }

    private static PendingIntent daily(Context c, String action) {
        Intent i = new Intent(c, Alarms.class).setAction(action);
        return PendingIntent.getBroadcast(c, action.hashCode(), i, flags());
    }

    /** A per-item data URI keeps each item's PendingIntent distinct even if request codes collide. */
    private static Uri uri(long id) { return Uri.parse("thekey://item/" + id); }

    private static PendingIntent itemIntent(Context c, long id) {
        Intent i = new Intent(c, Alarms.class).setAction(A_ITEM).setData(uri(id)).putExtra("id", id);
        return PendingIntent.getBroadcast(c, (int) id, i, flags());
    }

    private static PendingIntent actionIntent(Context c, String action, long id) {
        Intent i = new Intent(c, Alarms.class).setAction(action).setData(uri(id)).putExtra("id", id);
        return PendingIntent.getBroadcast(c, (int) id, i, flags());
    }

    /** Opens the app; with an item id it opens that item, with an action it runs that action. */
    public static PendingIntent open(Context c, long id, String action) {
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (action != null) i.setAction(action);
        if (id != 0) { i.setData(uri(id)); i.putExtra("item", id); }
        int req = id != 0 ? (int) id : action != null ? action.hashCode() : 0;
        return PendingIntent.getActivity(c, req, i, flags());
    }

    private static int nid(long id) {
        int n = (int) (id ^ (id >>> 32)) & 0x3FFFFFFF;
        return n <= N_EVENING ? n + 100 : n;
    }

    // ---- notifications ----

    private static void item(Context c, long id) {
        if (!Prefs.remind() || !canNotify(c)) return;
        Store st = App.store(c);
        Item it = st.get(id);
        long t = Dates.now();
        // Still open and still due around now: it may have been moved or finished since the alarm was set.
        if (it == null || occurrence(it, t - 3 * Dates.HOUR, t + 5 * Dates.MIN) == 0) return;
        Context lc = App.localized(c);
        Item goal = st.goalOf(it);
        // Show the reason, not just the task: a visible why is what gets people moving.
        String why = it.why.length() > 0 ? it.why : goal != null ? goal.why : "";
        String text = why.length() > 0 ? lc.getString(R.string.sys_why, why)
                : lc.getString(it.kind == Item.HABIT ? R.string.sys_habit : R.string.sys_due);
        post(c, lc, nid(id), it.title, text, goal != null ? goal.title : null, open(c, id, null), id);
    }

    private static void morning(Context c) {
        SharedPreferences p = Prefs.raw();
        long today = Dates.today(), t = Dates.now();
        int h = Dates.hour(t);
        // Once a day, and only near the chosen hour: a note delivered hours late is just noise.
        if (p.getLong(K_LAST_M, 0) >= today || h < Prefs.morning() || h > Prefs.morning() + 3) return;
        if (!Prefs.remind() || !canNotify(c)) return;
        Store st = App.store(c);
        Item key = st.keyTask();
        int n = 0;
        for (Item i : st.today()) if (!(i.kind == Item.HABIT && st.doneToday(i))) n++;
        if (key == null && n == 0 && st.of(Item.GOAL, true).isEmpty()) return; // nothing worth a ping
        p.edit().putLong(K_LAST_M, t).apply();
        Context lc = App.localized(c);
        String text = key != null ? lc.getString(R.string.sys_morning_key, key.title) : lc.getString(R.string.sys_morning_nokey);
        if (n > 0) text += " " + lc.getResources().getQuantityString(R.plurals.sys_morning_count, n, n);
        post(c, lc, N_MORNING, lc.getString(R.string.sys_morning_t), text, null, open(c, 0, null), 0);
    }

    private static void evening(Context c) {
        SharedPreferences p = Prefs.raw();
        long today = Dates.today(), t = Dates.now();
        int h = Dates.hour(t);
        if (p.getLong(K_LAST_E, 0) >= today || h < Prefs.evening() || h > Prefs.evening() + 2) return;
        if (!Prefs.remind() || !canNotify(c)) return;
        Store st = App.store(c);
        if (st.items.isEmpty() || hasTomorrowKey(st)) return; // already planned: stay quiet
        p.edit().putLong(K_LAST_E, t).apply();
        Context lc = App.localized(c);
        post(c, lc, N_EVENING, lc.getString(R.string.sys_evening_t), lc.getString(R.string.sys_evening_b), null,
                open(c, 0, A_PLAN), 0);
    }

    static boolean hasTomorrowKey(Store st) {
        long tomorrow = Dates.addDays(Dates.today(), 1);
        for (Item i : st.items)
            if (i.key && i.status == Item.OPEN && i.due > 0 && Dates.startOfDay(i.due) == tomorrow) return true;
        return false;
    }

    /** Whether anything open has a time to be reminded at (Android 13+ asks for permission only then). */
    public static boolean wanted(Store st) {
        long t = Dates.now();
        for (Item it : st.items) {
            if (it.status != Item.OPEN || it.kind == Item.NOTE) continue;
            if (it.remind > t || it.dueTime && it.due > 0 && (it.kind == Item.HABIT || it.due > t && it.kind == Item.TASK)) return true;
        }
        return false;
    }

    /** Whether the system lets this app show a notification right now (the app's own switch aside). */
    public static boolean canNotify(Context c) {
        if (Build.VERSION.SDK_INT >= 33 && !granted33(c)) return false;
        if (Build.VERSION.SDK_INT >= 24) return enabled24(c);
        return true;
    }

    @TargetApi(33)
    private static boolean granted33(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    @TargetApi(24)
    private static boolean enabled24(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm == null || nm.areNotificationsEnabled();
    }

    /** Clears every notification this app shows (used by Erase everything). */
    public static void clearAll(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancelAll();
        Prefs.raw().edit().remove(K_LAST_M).remove(K_LAST_E).apply();
    }

    @SuppressWarnings("deprecation")
    private static void post(Context c, Context lc, int id, String title, String text, String sub, PendingIntent content, long itemId) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) b = builder26(c, lc, nm);
        else {
            b = new Notification.Builder(c);
            b.setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_LIGHTS);
        }
        b.setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(content)
                .setAutoCancel(true)
                .setWhen(Dates.now());
        Notification n = Build.VERSION.SDK_INT >= 16 ? rich(c, lc, b, text, sub, itemId) : b.getNotification();
        try { nm.notify(id, n); } catch (SecurityException ignored) { } // permission revoked in the meantime
    }

    @TargetApi(26)
    private static Notification.Builder builder26(Context c, Context lc, NotificationManager nm) {
        // Created every time: for an existing channel this only renames it, so it follows a language change.
        NotificationChannel ch = new NotificationChannel(CHANNEL, lc.getString(R.string.sys_channel),
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription(lc.getString(R.string.sys_channel_d));
        nm.createNotificationChannel(ch);
        return new Notification.Builder(c, CHANNEL);
    }

    @TargetApi(16)
    @SuppressWarnings("deprecation")
    private static Notification rich(Context c, Context lc, Notification.Builder b, String text, String sub, long itemId) {
        b.setStyle(new Notification.BigTextStyle().bigText(text));
        if (sub != null && sub.length() > 0) b.setSubText(sub);
        if (itemId != 0) {
            b.addAction(R.drawable.ic_stat, lc.getString(R.string.sys_done), actionIntent(c, A_DONE, itemId));
            b.addAction(R.drawable.ic_stat, lc.getString(R.string.sys_tomorrow), actionIntent(c, A_TOMORROW, itemId));
        }
        if (Build.VERSION.SDK_INT >= 21) lollipop(c, b);
        return b.build();
    }

    @TargetApi(21)
    @SuppressWarnings("deprecation")
    private static void lollipop(Context c, Notification.Builder b) {
        b.setColor(c.getResources().getColor(R.color.brass));
        b.setCategory("reminder"); // Notification.CATEGORY_REMINDER, a constant only from API 23
    }
}
