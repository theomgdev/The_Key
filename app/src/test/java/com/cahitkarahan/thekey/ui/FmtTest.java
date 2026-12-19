package com.cahitkarahan.thekey.ui;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Test;

import java.util.Locale;

public class FmtTest {
    private final Locale saved = Locale.getDefault();

    @After public void restore() { Locale.setDefault(saved); }

    @Test public void percentSignGoesFirstInTurkish() {
        Locale.setDefault(new Locale("tr"));
        assertEquals("%50", Fmt.pct(0.5));
        assertEquals("%0", Fmt.pct(0));
        assertEquals("%100", Fmt.pct(1));
    }

    @Test public void percentSignGoesLastInEnglish() {
        Locale.setDefault(Locale.US);
        assertEquals("50%", Fmt.pct(0.5));
        assertEquals("67%", Fmt.pct(2 / 3.0));
    }

    @Test public void turkishRegionVariantCountsToo() {
        Locale.setDefault(new Locale("tr", "TR"));
        assertEquals("%25", Fmt.pct(0.25));
    }
}
