package com.cahitkarahan.thekey.ui.screens;

import android.view.View;

import com.cahitkarahan.thekey.ui.Screen;
import com.cahitkarahan.thekey.ui.U;

/** STUB: replaced by the full page. */
public final class SettingsScreen extends Screen {
    @Override public String title() { return "SettingsScreen"; }
    @Override public boolean isTab() { return false; }
    @Override public View build() { return U.tv("…", 15, com.cahitkarahan.thekey.ui.T.muted); }
}
