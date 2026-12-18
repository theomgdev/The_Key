package com.cahitkarahan.thekey.ui;

import android.view.View;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.core.Item;

import java.util.List;

/** STUB: the AI glue the screens call. Every method is safe to call when AI is off. */
public final class AiUi {
    private AiUi() {}

    /** True when the user turned AI on and a provider with a key (or a local server) is set. */
    public static boolean ready() { return false; }

    /** Buttons inside the editor (make SMART, break down, estimate). Null when AI is off. */
    public static View editorActions(MainActivity a, Item draft, Runnable rebind) { return null; }

    /**
     * Scores items by a free-text criterion ("prestige", "fun", "return on effort"...).
     * Stores results with item.setAi(criterion, score, reason), then runs done on the UI thread.
     */
    public static void sortBy(MainActivity a, List<Item> items, String criterion, Runnable done) { if (done != null) done.run(); }

    /** "What should I do now?" sheet. */
    public static void whatNow(MainActivity a) { }

    /** AI section for the Settings page (provider, key, model, test). */
    public static View settingsSection(MainActivity a) { return null; }
}
