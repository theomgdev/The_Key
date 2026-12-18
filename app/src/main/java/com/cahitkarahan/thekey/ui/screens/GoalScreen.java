package com.cahitkarahan.thekey.ui.screens;

import android.view.View;

import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.U;

/** STUB: replaced by the full goal page. */
public final class GoalScreen extends Screen {
    final Item g;
    public GoalScreen(Item g) { this.g = g; }
    @Override public String title() { return g.title; }
    @Override public View build() { return U.tv("…", 15, com.cahitkarahan.thekey.ui.T.muted); }
}
