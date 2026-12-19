package com.cahitkarahan.thekey.core;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class RepeatTest extends ClockTestBase {
    // Week of 2026-12-14: Mon 14, Tue 15, Wed 16, Thu 17, Fri 18, Sat 19, Sun 20.

    @Test
    public void isRule() throws Exception {
        assertFalse(Repeat.is(null));
        assertFalse(Repeat.is(""));
        assertTrue(Repeat.is("d"));
        assertFalse(Repeat.on("", today, 0));
        assertFalse(Repeat.on(null, today, 0));
        assertFalse(Repeat.on("bogus", today, 0));
    }

    @Test
    public void isoWeekday() throws Exception {
        assertEquals(1, Repeat.iso(day(2026, 12, 14)));
        assertEquals(3, Repeat.iso(now));
        assertEquals(6, Repeat.iso(day(2026, 12, 19)));
        assertEquals(7, Repeat.iso(day(2026, 12, 20)));
    }

    @Test
    public void daily() throws Exception {
        for (int i = 0; i < 10; i++) assertTrue(Repeat.on("d", Dates.addDays(today, i), 0));
        assertEquals(day(2026, 12, 17), Repeat.next("d", now, 0));
        assertEquals(day(2027, 1, 1), Repeat.next("d", at(2026, 12, 31, 23, 0), 0));
        assertEquals(7, Repeat.countBetween("d", day(2026, 12, 1), day(2026, 12, 8), 0));
        assertEquals(0, Repeat.countBetween("d", today, today, 0));
        // across DST (US March, NZ September)
        assertEquals(14, Repeat.countBetween("d", day(2026, 3, 1), day(2026, 3, 15), 0));
        assertEquals(14, Repeat.countBetween("d", day(2026, 9, 20), day(2026, 10, 4), 0));
        assertEquals(day(2026, 3, 9), Repeat.next("d", day(2026, 3, 8), 0));
        assertEquals(day(2026, 11, 2), Repeat.next("d", at(2026, 11, 1, 23, 30), 0));
    }

    @Test
    public void weekdaysRule() throws Exception {
        assertTrue(Repeat.on("wd", day(2026, 12, 14), 0));
        assertTrue(Repeat.on("wd", day(2026, 12, 18), 0));
        assertFalse(Repeat.on("wd", day(2026, 12, 19), 0));
        assertFalse(Repeat.on("wd", day(2026, 12, 20), 0));
        assertEquals(day(2026, 12, 21), Repeat.next("wd", day(2026, 12, 18), 0));
        assertEquals(day(2026, 12, 21), Repeat.next("wd", day(2026, 12, 19), 0));
        assertEquals(day(2026, 12, 17), Repeat.next("wd", now, 0));
        assertEquals(5, Repeat.countBetween("wd", day(2026, 12, 14), day(2026, 12, 21), 0));
        assertEquals(10, Repeat.countBetween("wd", day(2026, 12, 14), day(2026, 12, 28), 0));
    }

    @Test
    public void specificWeekdays() throws Exception {
        String r = "w:1,3,5";
        assertTrue(Repeat.on(r, day(2026, 12, 14), 0));
        assertFalse(Repeat.on(r, day(2026, 12, 15), 0));
        assertTrue(Repeat.on(r, day(2026, 12, 16), 0));
        assertFalse(Repeat.on(r, day(2026, 12, 17), 0));
        assertTrue(Repeat.on(r, day(2026, 12, 18), 0));
        assertFalse(Repeat.on(r, day(2026, 12, 19), 0));
        assertFalse(Repeat.on(r, day(2026, 12, 20), 0));
        assertEquals(day(2026, 12, 18), Repeat.next(r, now, 0));
        assertEquals(day(2026, 12, 21), Repeat.next(r, day(2026, 12, 18), 0));
        assertEquals(3, Repeat.countBetween(r, day(2026, 12, 14), day(2026, 12, 21), 0));
        assertEquals(12, Repeat.countBetween(r, day(2026, 3, 2), day(2026, 3, 30), 0));
        assertTrue(Repeat.on("w:7", day(2026, 12, 20), 0));
        assertFalse(Repeat.on("w:7", day(2026, 12, 19), 0));
        assertEquals(day(2026, 12, 20), Repeat.next("w:7", now, 0));
        assertEquals(day(2026, 12, 23), Repeat.next("w:3", now, 0)); // strictly after today
    }

    @Test
    public void everyNDaysFromAnchor() throws Exception {
        long anchor = at(2026, 12, 1, 9, 30); // time of day of the anchor must not matter
        assertTrue(Repeat.on("n:3", day(2026, 12, 1), anchor));
        assertFalse(Repeat.on("n:3", day(2026, 12, 2), anchor));
        assertFalse(Repeat.on("n:3", day(2026, 12, 3), anchor));
        assertTrue(Repeat.on("n:3", day(2026, 12, 4), anchor));
        assertTrue(Repeat.on("n:3", day(2026, 12, 16), anchor));
        assertFalse(Repeat.on("n:3", day(2026, 11, 28), anchor)); // before the anchor
        assertEquals(day(2026, 12, 7), Repeat.next("n:3", day(2026, 12, 5), anchor));
        assertEquals(day(2026, 12, 19), Repeat.next("n:3", now, anchor));
        assertEquals(5, Repeat.countBetween("n:3", day(2026, 12, 1), day(2026, 12, 16), anchor));
        // across DST: anchor before the switch
        long a2 = day(2026, 3, 1);
        assertTrue(Repeat.on("n:7", day(2026, 3, 15), a2));
        assertTrue(Repeat.on("n:7", day(2026, 11, 8), a2)); // 252 days later
        // no anchor: the day itself is the anchor
        assertTrue(Repeat.on("n:3", day(2026, 12, 2), 0));
        // bad numbers fall back to every day
        assertTrue(Repeat.on("n:0", day(2026, 12, 2), anchor));
        assertTrue(Repeat.on("n:x", day(2026, 12, 2), anchor));
    }

    @Test
    public void monthlyClampsToLastDay() throws Exception {
        assertTrue(Repeat.on("m:15", day(2026, 12, 15), 0));
        assertFalse(Repeat.on("m:15", day(2026, 12, 16), 0));
        assertTrue(Repeat.on("m:31", day(2027, 1, 31), 0));
        assertFalse(Repeat.on("m:31", day(2027, 1, 30), 0));
        assertTrue(Repeat.on("m:31", day(2027, 2, 28), 0));
        assertFalse(Repeat.on("m:31", day(2027, 2, 27), 0));
        assertTrue(Repeat.on("m:31", day(2028, 2, 29), 0));
        assertFalse(Repeat.on("m:31", day(2028, 2, 28), 0));
        assertTrue(Repeat.on("m:31", day(2027, 4, 30), 0));
        assertTrue(Repeat.on("m:30", day(2027, 2, 28), 0));
        assertEquals(day(2027, 2, 28), Repeat.next("m:31", day(2027, 2, 1), 0));
        assertEquals(day(2027, 3, 31), Repeat.next("m:31", day(2027, 2, 28), 0));
        assertEquals(day(2027, 1, 15), Repeat.next("m:15", now, 0));
        assertEquals(12, Repeat.countBetween("m:31", day(2027, 1, 1), day(2028, 1, 1), 0));
    }

    @Test
    public void yearly() throws Exception {
        long anchor = day(2020, 3, 5);
        assertTrue(Repeat.on("y", day(2027, 3, 5), anchor));
        assertFalse(Repeat.on("y", day(2027, 3, 6), anchor));
        assertFalse(Repeat.on("y", day(2027, 4, 5), anchor));
        assertFalse(Repeat.on("y", day(2027, 3, 5), 0)); // needs an anchor
        assertEquals(day(2027, 3, 5), Repeat.next("y", now, anchor));
        assertEquals(1, Repeat.countBetween("y", day(2027, 1, 1), day(2027, 12, 31), anchor));
    }

    @Test
    public void nextWithNoMatchFallsBackToTomorrow() throws Exception {
        assertEquals(day(2026, 12, 17), Repeat.next("", now, 0));
        assertEquals(day(2026, 12, 17), Repeat.next("y", now, 0));
    }

    @Test
    public void yearlyOnLeapDayComesEveryYear() throws Exception {
        long born = at(2024, 2, 29, 9, 0);
        assertTrue(Repeat.on("y", day(2028, 2, 29), born));
        assertFalse(Repeat.on("y", day(2028, 2, 28), born));
        assertTrue("Feb 28 in a common year", Repeat.on("y", day(2027, 2, 28), born));
        assertFalse(Repeat.on("y", day(2027, 3, 1), born));
        // next() used to give up after 400 days and return tomorrow
        assertEquals(day(2027, 2, 28), Repeat.next("y", now, born));
        assertEquals(day(2028, 2, 29), Repeat.next("y", day(2027, 3, 1), born));
        assertEquals(1, Repeat.countBetween("y", day(2027, 1, 1), day(2028, 1, 1), born));
    }

    @Test
    public void monthlyOnBadDayNumber() throws Exception {
        // "m:0" or "m:-3" from a hand-edited file: day 1, never "no day at all"
        assertTrue(Repeat.on("m:0", day(2026, 12, 1), 0));
        assertTrue(Repeat.on("m:-3", day(2027, 1, 1), 0));
        assertEquals(day(2027, 1, 1), Repeat.next("m:0", now, 0));
        // Jan 31 monthly: Feb 28, Mar 31, Apr 30
        assertEquals(day(2027, 2, 28), Repeat.next("m:31", day(2027, 1, 31), 0));
        assertEquals(day(2027, 3, 31), Repeat.next("m:31", day(2027, 2, 28), 0));
        assertEquals(day(2027, 4, 30), Repeat.next("m:31", day(2027, 3, 31), 0));
        assertEquals(day(2028, 2, 29), Repeat.next("m:30", day(2028, 1, 30), 0));
    }
}
