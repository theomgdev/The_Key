package com.cahitkarahan.thekey.ui;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.core.Item;

/** STUB: focus timer. */
public final class Focus {
    private Focus() {}
    public static void start(MainActivity a, Item it) { a.snack(it.title, null, null); }
}
