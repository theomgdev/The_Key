package com.cahitkarahan.thekey.core;

import org.junit.After;
import org.junit.Before;
import org.junit.runners.Parameterized;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Shared fixture: every subclass runs once per (time zone, locale) pair with the clock frozen at
 * Wednesday 2026-12-16 10:00 local time. Istanbul has no DST, New York and Auckland do
 * (northern / southern hemisphere). The Turkish locale catches toLowerCase() surprises (I -> ı).
 */
public abstract class ClockTestBase {
    @Parameterized.Parameters(name = "{0} {1}")
    public static Collection<Object[]> zones() {
        return Arrays.asList(new Object[][]{
                {"Europe/Istanbul", "tr-TR"},
                {"America/New_York", "en-US"},
                {"Pacific/Auckland", "en-NZ"}});
    }

    @Parameterized.Parameter(0)
    public String zone;
    @Parameterized.Parameter(1)
    public String locale;

    private TimeZone savedZone;
    private Locale savedLocale;

    /** Wednesday 2026-12-16 10:00 local. */
    protected long now;
    /** 2026-12-16 00:00 local. */
    protected long today;

    @Before
    public final void freezeClock() {
        savedZone = TimeZone.getDefault();
        savedLocale = Locale.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        Locale.setDefault(Locale.forLanguageTag(locale));
        now = at(2026, 12, 16, 10, 0);
        today = day(2026, 12, 16);
        Dates.fixedNow = now;
        Score.userEnergy = 0;
    }

    @After
    public final void restoreClock() {
        Dates.fixedNow = 0;
        Score.userEnergy = 0;
        TimeZone.setDefault(savedZone);
        Locale.setDefault(savedLocale);
    }

    /** Local wall-clock time in the current default zone. Month is 1-based. */
    public static long at(int y, int m, int d, int h, int min) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, h, min, 0);
        return c.getTimeInMillis();
    }

    public static long day(int y, int m, int d) { return at(y, m, d, 0, 0); }

    protected void setNow(long t) { Dates.fixedNow = t; }
}
