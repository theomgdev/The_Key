package com.cahitkarahan.thekey;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;

import com.cahitkarahan.thekey.ai.Tls12;
import com.cahitkarahan.thekey.core.Store;
import com.cahitkarahan.thekey.sys.Prefs;
import com.cahitkarahan.thekey.sys.Secrets;

import java.util.Locale;

/** Process-wide singletons: the store and settings. */
public final class App extends Application {
    private static Store store;
    private static App self;

    @Override public void onCreate() {
        super.onCreate();
        self = this;
        Prefs.init(this);
        Secrets.init(this);
        Tls12.install();
    }

    public static App get() { return self; }

    /** Loads the store lazily, so receivers and the widget can use it too. */
    public static synchronized Store store(Context c) {
        if (store == null) {
            store = new Store(c.getApplicationContext().getFilesDir());
            store.load();
        }
        return store;
    }

    public static void save(Context c) {
        try { store(c).save(); } catch (Exception ignored) { }
    }

    /** Wraps a context with the language picked in Settings ("" means follow the system). */
    @SuppressWarnings("deprecation")
    public static Context localized(Context base) {
        Prefs.init(base);
        String lang = Prefs.s(Prefs.LANG, "");
        if (lang.length() == 0) return base;
        Locale loc = new Locale(lang);
        Locale.setDefault(loc);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        if (Build.VERSION.SDK_INT >= 17) {
            cfg.setLocale(loc);
            return base.createConfigurationContext(cfg);
        }
        cfg.locale = loc;
        base.getResources().updateConfiguration(cfg, base.getResources().getDisplayMetrics());
        return base;
    }
}
