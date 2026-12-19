package com.cahitkarahan.thekey.ui.screens;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.*;

/** Plan search must find Turkish and English spellings of i alike, whatever the device locale. */
public class PlanSearchTest {
    private Locale saved;

    @Before public void turkish() { saved = Locale.getDefault(); Locale.setDefault(new Locale("tr", "TR")); }

    @After public void back() { Locale.setDefault(saved); }

    @Test
    public void foldsEveryI() {
        assertEquals("istanbul", PlanScreen.fold("ISTANBUL"));
        assertEquals("istanbul", PlanScreen.fold("İstanbul"));
        assertEquals("işik", PlanScreen.fold("Işık"));
        assertEquals("şeker", PlanScreen.fold("ŞEKER"));
        assertTrue(PlanScreen.fold("Call Ismail").contains(PlanScreen.fold("ismail")));
        assertTrue(PlanScreen.fold("ışık al").contains(PlanScreen.fold("IŞIK")));
    }

    @Test
    public void keepsLength() {
        // a folded string must not grow (Locale.ROOT turns İ into i plus a combining dot otherwise)
        String s = "İİİ ııı III iii 🔑";
        assertEquals(s.length(), PlanScreen.fold(s).length());
    }
}
