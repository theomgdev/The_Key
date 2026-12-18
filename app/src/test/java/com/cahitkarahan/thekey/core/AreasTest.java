package com.cahitkarahan.thekey.core;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.HashSet;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class AreasTest extends ClockTestBase {

    @Test
    public void tablesHaveSameLength() throws Exception {
        assertEquals(Areas.KEYS.length, Areas.COLORS.length);
        assertEquals(Areas.KEYS.length, Areas.EMOJI.length);
        HashSet<String> keys = new HashSet<String>();
        for (String k : Areas.KEYS) assertTrue("duplicate " + k, keys.add(k));
    }

    @Test
    public void index() throws Exception {
        for (int i = 0; i < Areas.KEYS.length; i++) assertEquals(i, Areas.index(Areas.KEYS[i]));
        assertEquals(-1, Areas.index(null));
        assertEquals(-1, Areas.index(""));
        assertEquals(-1, Areas.index("Health")); // keys are exact
    }

    @Test
    public void color() throws Exception {
        assertEquals(Areas.COLORS[0], Areas.color("health"));
        assertEquals(0xFF8E9AAF, Areas.color("nope"));
        assertEquals(0xFF8E9AAF, Areas.color(null));
        for (int c : Areas.COLORS) assertEquals(0xFF, (c >>> 24) & 0xFF); // opaque
    }

    @Test
    public void keysMapToThemselves() throws Exception {
        for (String k : Areas.KEYS) assertEquals(k, Areas.fromWord(k));
    }

    @Test
    public void englishAndTurkishWords() throws Exception {
        assertEquals("health", Areas.fromWord("gym"));
        assertEquals("health", Areas.fromWord("spor"));
        assertEquals("health", Areas.fromWord("sağlık"));
        assertEquals("health", Areas.fromWord("saglik"));
        assertEquals("wealth", Areas.fromWord("money"));
        assertEquals("wealth", Areas.fromWord("yatırım"));
        assertEquals("things", Areas.fromWord("ev"));
        assertEquals("skills", Areas.fromWord("kod"));
        assertEquals("people", Areas.fromWord("family"));
        assertEquals("people", Areas.fromWord("aile"));
        assertEquals("people", Areas.fromWord("arkadaş"));
        assertEquals("growth", Areas.fromWord("okuma"));
        assertEquals("work", Areas.fromWord("iş"));
        assertEquals("work", Areas.fromWord("career"));
        assertEquals("giving", Areas.fromWord("bağış"));
        assertEquals("joy", Areas.fromWord("travel"));
        assertEquals("joy", Areas.fromWord("hobi"));
    }

    @Test
    public void caseInsensitiveInAnyLocale() throws Exception {
        assertEquals("people", Areas.fromWord("Family"));
        assertEquals("people", Areas.fromWord("FAMILY"));
        assertEquals("health", Areas.fromWord("FITNESS"));   // 'I' must not become 'ı' in a Turkish locale
        assertEquals("wealth", Areas.fromWord("INVEST"));
        assertEquals("health", Areas.fromWord("SAĞLIK"));    // 'I' must become 'ı' for Turkish words
        assertEquals("work", Areas.fromWord("İŞ"));
        assertEquals("work", Areas.fromWord("İş"));
        assertEquals("people", Areas.fromWord("AİLE"));
        assertEquals("people", Areas.fromWord("İLİŞKİ"));
    }

    @Test
    public void unknownWords() throws Exception {
        assertEquals("", Areas.fromWord(null));
        assertEquals("", Areas.fromWord(""));
        assertEquals("", Areas.fromWord("unknownTag"));
        assertEquals("", Areas.fromWord("gymnastics"));
    }
}
