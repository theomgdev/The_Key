package com.cahitkarahan.thekey.core;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.Calendar;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class DatesTest extends ClockTestBase {

    @Test
    public void nowUsesFixedClock() throws Exception {
        assertEquals(now, Dates.now());
        Dates.fixedNow = 0;
        long before = System.currentTimeMillis();
        long n = Dates.now();
        assertTrue(n >= before && n <= System.currentTimeMillis());
    }

    @Test
    public void todayAndStartOfDay() throws Exception {
        assertEquals(today, Dates.today());
        assertEquals(today, Dates.startOfDay(now));
        assertEquals(today, Dates.startOfDay(today));
        assertEquals(today, Dates.startOfDay(at(2026, 12, 16, 23, 59)));
        Calendar c = Dates.cal(Dates.startOfDay(now));
        assertEquals(0, c.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, c.get(Calendar.MINUTE));
        assertEquals(0, c.get(Calendar.SECOND));
        assertEquals(0, c.get(Calendar.MILLISECOND));
    }

    @Test
    public void addDaysKeepsLocalMidnightAllYear() throws Exception {
        // Walks every day of two years: each step must be exactly one calendar day, even over DST changes.
        long d = day(2026, 1, 1);
        for (int i = 0; i < 730; i++) {
            long n = Dates.addDays(d, 1);
            assertEquals("step " + i + " " + Dates.ymd(d), 1, Dates.daysBetween(d, n));
            assertEquals(n, Dates.startOfDay(n));
            assertEquals(0, Dates.hour(n));
            d = n;
        }
        assertEquals("2028-01-01", Dates.ymd(d));
        assertEquals(730, Dates.daysBetween(day(2026, 1, 1), d));
        assertEquals(-730, Dates.daysBetween(d, day(2026, 1, 1)));
    }

    @Test
    public void dstTransitionsNewYorkAndAuckland() throws Exception {
        // US spring forward 2026-03-08, fall back 2026-11-01; NZ forward 2026-09-27, back 2026-04-05.
        assertEquals(1, Dates.daysBetween(day(2026, 3, 7), day(2026, 3, 8)));
        assertEquals(1, Dates.daysBetween(day(2026, 3, 8), day(2026, 3, 9)));
        assertEquals(2, Dates.daysBetween(day(2026, 10, 31), day(2026, 11, 2)));
        assertEquals(2, Dates.daysBetween(day(2026, 9, 26), day(2026, 9, 28)));
        assertEquals(1, Dates.daysBetween(day(2026, 4, 4), day(2026, 4, 5)));
        assertEquals(day(2026, 3, 9), Dates.addDays(day(2026, 3, 7), 2));
        assertEquals(day(2026, 11, 2), Dates.addDays(day(2026, 10, 31), 2));
        // times late in the day don't round to the next day
        assertEquals(1, Dates.daysBetween(at(2026, 3, 7, 23, 30), at(2026, 3, 8, 0, 30)));
        assertEquals(0, Dates.daysBetween(at(2026, 11, 1, 0, 10), at(2026, 11, 1, 23, 50)));
        // atTime on a DST day gives the asked wall-clock time
        long t = Dates.atTime(day(2026, 3, 8), 18, 30);
        assertEquals(18, Dates.hour(t));
        assertEquals(30, Dates.minute(t));
    }

    @Test
    public void addDaysAcrossYearAndNegative() throws Exception {
        assertEquals(day(2027, 1, 2), Dates.addDays(day(2026, 12, 31), 2));
        assertEquals(day(2026, 12, 31), Dates.addDays(day(2027, 1, 1), -1));
        assertEquals(today, Dates.addDays(today, 0));
        // keeps time of day
        assertEquals(at(2026, 12, 17, 10, 0), Dates.addDays(now, 1));
    }

    @Test
    public void addMonthsClampsToMonthEnd() throws Exception {
        assertEquals(day(2027, 2, 28), Dates.addMonths(day(2027, 1, 31), 1));
        assertEquals(day(2028, 2, 29), Dates.addMonths(day(2028, 1, 31), 1));
        assertEquals(day(2027, 12, 16), Dates.addMonths(today, 12));
        assertEquals(day(2026, 11, 16), Dates.addMonths(today, -1));
    }

    @Test
    public void daysFromToday() throws Exception {
        assertEquals(0, Dates.daysFromToday(now));
        assertEquals(0, Dates.daysFromToday(at(2026, 12, 16, 23, 59)));
        assertEquals(0, Dates.daysFromToday(today));
        assertEquals(1, Dates.daysFromToday(at(2026, 12, 17, 0, 1)));
        assertEquals(-1, Dates.daysFromToday(at(2026, 12, 15, 23, 59)));
        assertEquals(16, Dates.daysFromToday(day(2027, 1, 1)));
    }

    @Test
    public void weekdays() throws Exception {
        assertEquals(Calendar.WEDNESDAY, Dates.dayOfWeek(now));
        assertEquals(Calendar.SUNDAY, Dates.dayOfWeek(day(2026, 12, 20)));
        assertEquals(today, Dates.nextWeekday(Calendar.WEDNESDAY, true));
        assertEquals(day(2026, 12, 23), Dates.nextWeekday(Calendar.WEDNESDAY, false));
        assertEquals(day(2026, 12, 18), Dates.nextWeekday(Calendar.FRIDAY, false));
        assertEquals(day(2026, 12, 18), Dates.nextWeekday(Calendar.FRIDAY, true));
        assertEquals(day(2026, 12, 21), Dates.nextWeekday(Calendar.MONDAY, false));
        assertEquals(day(2026, 12, 20), Dates.nextWeekday(Calendar.SUNDAY, true));
    }

    @Test
    public void weekStartIsMonday() throws Exception {
        long mon = day(2026, 12, 14);
        assertEquals(mon, Dates.weekStart(now));
        assertEquals(mon, Dates.weekStart(mon));
        assertEquals(mon, Dates.weekStart(at(2026, 12, 20, 23, 0))); // Sunday belongs to the week before
        assertEquals(day(2026, 12, 21), Dates.weekStart(day(2026, 12, 21)));
        // a week containing a DST switch
        assertEquals(day(2026, 3, 2), Dates.weekStart(day(2026, 3, 8)));
        assertEquals(day(2026, 3, 9), Dates.weekStart(day(2026, 3, 10)));
    }

    @Test
    public void freshStart() throws Exception {
        assertFalse(Dates.isFreshStart(now));
        assertTrue(Dates.isFreshStart(day(2026, 12, 14))); // Monday
        assertTrue(Dates.isFreshStart(day(2027, 1, 1)));   // 1st of month (Friday)
        assertFalse(Dates.isFreshStart(day(2026, 12, 20)));
    }

    @Test
    public void formatting() throws Exception {
        assertEquals("10:00", Dates.hm(now));
        assertEquals("09:05", Dates.hm(at(2026, 1, 2, 9, 5)));
        assertEquals("00:00", Dates.hm(today));
        assertEquals("23:59", Dates.hm(at(2026, 1, 2, 23, 59)));
        assertEquals("2026-12-16", Dates.ymd(now));
        assertEquals("2027-01-05", Dates.ymd(day(2027, 1, 5)));
        assertEquals(10, Dates.hour(now));
        assertEquals(0, Dates.minute(now));
    }

    @Test
    public void atTime() throws Exception {
        assertEquals(at(2026, 12, 16, 18, 30), Dates.atTime(now, 18, 30));
        assertEquals(at(2026, 12, 16, 0, 0), Dates.atTime(at(2026, 12, 16, 22, 0), 0, 0));
    }

    @Test
    public void parseYmd() throws Exception {
        assertEquals(day(2026, 12, 25), Dates.parseYmd("2026-12-25"));
        assertEquals(day(2026, 12, 25), Dates.parseYmd("  2026-12-25 "));
        assertEquals(at(2026, 12, 25, 14, 30), Dates.parseYmd("2026-12-25T14:30"));
        assertEquals(at(2026, 12, 25, 14, 30), Dates.parseYmd("2026-12-25 14:30:59"));
        assertEquals(day(2026, 12, 25), Dates.parseYmd("2026-12-25T1")); // too short for a time
        assertEquals(0, Dates.parseYmd(""));
        assertEquals(0, Dates.parseYmd("garbage"));
        assertEquals(0, Dates.parseYmd("2026/12/xx"));
        assertEquals(0, Dates.parseYmd(null));
        // ymd and parseYmd round trip
        assertEquals(today, Dates.parseYmd(Dates.ymd(now)));
    }

    @Test
    public void constants() throws Exception {
        assertEquals(60000L, Dates.MIN);
        assertEquals(3600000L, Dates.HOUR);
        assertEquals(86400000L, Dates.DAY);
    }

    @Test
    public void parseYmdRejectsDaysThatDoNotExist() throws Exception {
        assertEquals(0, Dates.parseYmd("2026-02-31")); // lenient Calendar made this March 3rd
        assertEquals(0, Dates.parseYmd("2026-02-29"));
        assertEquals(day(2028, 2, 29), Dates.parseYmd("2028-02-29"));
        assertEquals(0, Dates.parseYmd("2026-13-01"));
        assertEquals(0, Dates.parseYmd("2026-00-10"));
        assertEquals(0, Dates.parseYmd("2026-04-31"));
        assertEquals(day(2026, 4, 30), Dates.parseYmd("2026-04-30"));
        assertEquals(day(2026, 12, 25), Dates.parseYmd("2026-12-25T25:99")); // bad time: the day still counts
    }
}
