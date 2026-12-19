package com.cahitkarahan.thekey.ui;

import android.view.View;

import com.cahitkarahan.thekey.MainActivity;
import com.cahitkarahan.thekey.core.Store;

/**
 * A page. Pages rebuild their whole view on every refresh: lists here are short (a person's
 * goals and tasks), and rebuilding keeps the code small and the state obviously right.
 */
public abstract class Screen {
    /** Scroll position kept while another page is on top of this one. */
    public int scrollY;

    public MainActivity a;
    public Store st;

    /** Header title. */
    public abstract String title();

    /** Builds the page body. Called again after every data change while visible. */
    public abstract View build();

    /** Optional subtitle under the title (date, counts...). */
    public String subtitle() { return null; }

    /** Tab pages show the bottom bar; pushed pages show a back arrow instead. */
    public boolean isTab() { return false; }

    /** Whether the add button floats over this page. */
    public boolean fab() { return false; }

    /** What the add button does on this page. */
    public void onFab() { a.edit(null, null); }

    /** Extra header buttons (icon path + action pairs). */
    public void headerActions(java.util.List<Object[]> out) { }

    /** Return true if the page handled back itself. */
    public boolean onBack() { return false; }

    public void onShow() { }

    public void onHide() { }

    public final void refresh() { if (a != null) a.refresh(this); }
}
