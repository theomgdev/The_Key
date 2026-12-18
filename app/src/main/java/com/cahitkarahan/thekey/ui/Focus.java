package com.cahitkarahan.thekey.ui;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.ui.screens.FocusScreen;

/** Entry point for the focus timer (one session at a time). */
public final class Focus {
    private Focus() {}

    /** Opens the focus page for an item; resumes the running session if it is for the same item. */
    public static void start(MainActivity a, Item it) {
        if (a == null || it == null) return;
        a.push(FocusScreen.forItem(it));
    }
}
