package com.cahitkarahan.thekey.core;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class QuickParseTest extends ClockTestBase {
    // Now: Wednesday 2026-12-16 10:00.

    private static QuickParse.Result p(String s) { return QuickParse.parse(s); }

    @Test public void oversizedDurationsStayInTitle() {
        for (String s : Arrays.asList("oku ~2147483648dk", "read ~999999999999999999999",
                "read ~100000000h")) {
            QuickParse.Result r = p(s);
            assertEquals(0, r.minutes);
            assertEquals(s, r.title);
        }
    }

    @Test public void explicitClockBeatsCalendarDate() {
        QuickParse.Result r = p("ara saat 10.05");
        assertAt(at(2026, 12, 16, 10, 5), r);
        assertEquals("ara", r.title);
        r = p("call at 10.05 on Friday");
        assertAt(at(2026, 12, 18, 10, 5), r);
        assertEquals("call", r.title);
        assertDay(day(2027, 5, 10), p("ara 10.05"));
    }

    @Test public void invalidDatesAndHoursAreNotSilentlyRemoved() {
        for (String s : Arrays.asList("meeting 2027-02-29", "toplantı saat 27", "call at 25.05",
                "call at 12.90", "call 26pm", "meet 14:00pm")) {
            QuickParse.Result r = p(s);
            assertEquals(s, r.title);
            assertEquals(0, r.due);
        }
    }

    private void assertDay(long expectedDay, QuickParse.Result r) {
        assertEquals(Dates.ymd(expectedDay) + " vs " + Dates.ymd(r.due), expectedDay, r.due);
        assertFalse(r.dueTime);
    }

    private void assertAt(long expected, QuickParse.Result r) {
        assertEquals(Dates.ymd(expected) + " " + Dates.hm(expected) + " vs " + Dates.ymd(r.due) + " " + Dates.hm(r.due), expected, r.due);
        assertTrue(r.dueTime);
    }

    // ---- the headline examples -------------------------------------------------

    @Test
    public void englishFullExample() throws Exception {
        QuickParse.Result r = p("call mom tomorrow 6pm #family !2 ~15m");
        assertEquals("call mom", r.title);
        assertAt(at(2026, 12, 17, 18, 0), r);
        assertEquals("people", r.area);
        assertEquals(4, r.importance);
        assertEquals(15, r.minutes);
        assertTrue(r.tags.isEmpty());
        assertEquals("", r.repeat);
        assertFalse(r.key);
    }

    @Test
    public void turkishFullExample() throws Exception {
        QuickParse.Result r = p("yarın saat 18:30 annemi ara #aile");
        assertEquals("annemi ara", r.title);
        assertAt(at(2026, 12, 17, 18, 30), r);
        assertEquals("people", r.area);
        assertEquals(0, r.importance);
    }

    @Test
    public void turkishWeekdayAndBangs() throws Exception {
        QuickParse.Result r = p("rapor bitir cuma !!!");
        assertEquals("rapor bitir", r.title);
        assertEquals(5, r.importance);
        assertDay(day(2026, 12, 18), r);
    }

    @Test
    public void everyMonday() throws Exception {
        QuickParse.Result en = p("gym every monday");
        assertEquals("gym", en.title);
        assertEquals("w:1", en.repeat);
        assertDay(day(2026, 12, 21), en);
        QuickParse.Result tr = p("her pazartesi spor");
        assertEquals("spor", tr.title);
        assertEquals("w:1", tr.repeat);
        assertDay(day(2026, 12, 21), tr);
        // every Wednesday on a Wednesday starts today
        QuickParse.Result w = p("swim every wednesday");
        assertEquals("w:3", w.repeat);
        assertDay(today, w);
        QuickParse.Result sun = p("her pazar kahvaltı");
        assertEquals("w:7", sun.repeat);
        assertEquals("kahvaltı", sun.title);
        assertDay(day(2026, 12, 20), sun);
    }

    @Test
    public void everyWeekdayWithATimeKeepsTheWeekday() throws Exception {
        QuickParse.Result en = p("gym every monday 6pm");
        assertEquals("gym", en.title);
        assertEquals("w:1", en.repeat);
        assertAt(at(2026, 12, 21, 18, 0), en);
        QuickParse.Result tr = p("her cuma saat 9 ekip toplantısı");
        assertEquals("w:5", tr.repeat);
        assertAt(at(2026, 12, 18, 9, 0), tr);
        // Wednesday 10:00 now: "every wednesday 9am" already passed today, so it starts next week
        assertAt(at(2026, 12, 23, 9, 0), p("swim every wednesday 9am"));
        assertAt(at(2026, 12, 16, 18, 0), p("swim every wednesday 6pm"));
    }

    @Test
    public void everyDayKeepsNumbersInTitle() throws Exception {
        QuickParse.Result r = p("her gün 20 sayfa oku");
        assertEquals("d", r.repeat);
        assertEquals("20 sayfa oku", r.title);
        assertDay(today, r);
        QuickParse.Result e = p("read 10 pages every day");
        assertEquals("d", e.repeat);
        assertEquals("read 10 pages", e.title);
    }

    @Test
    public void numbersAloneAreNotTimes() throws Exception {
        QuickParse.Result r = p("read 20 pages");
        assertEquals("read 20 pages", r.title);
        assertEquals(0, r.due);
        assertFalse(r.dueTime);
        assertEquals(0, r.minutes);
        assertEquals("Buy 3 apples", p("Buy 3 apples").title);
        assertEquals(0, p("Buy 3 apples").due);
        assertEquals("call 5 people", p("call 5 people").title);
        assertEquals("100 push-ups", p("100 push-ups").title);
    }

    @Test
    public void numbersInsideWordsStayIntact() throws Exception {
        for (String s : new String[]{"mp3 player", "covid19 test", "room101 clean", "a1b2c3", "x~5y", "v2.0 notes", "1990s music"}) {
            QuickParse.Result r = p(s);
            assertEquals(s, r.title);
            assertEquals(s, 0, r.due);
            assertEquals(s, 0, r.minutes);
            assertEquals(s, 0, r.importance);
        }
    }

    // ---- durations ------------------------------------------------------------------

    @Test
    public void durations() throws Exception {
        assertEquals(90, p("write ~1.5h").minutes);
        assertEquals("write", p("write ~1.5h").title);
        assertEquals(90, p("yaz ~1,5sa").minutes);
        assertEquals(120, p("rapor ~2sa").minutes);
        assertEquals(120, p("rapor ~2 saat").minutes);
        assertEquals(15, p("mail ~15dk").minutes);
        assertEquals(15, p("mail ~15 dakika").minutes);
        assertEquals(45, p("walk ~45min").minutes);
        assertEquals(30, p("walk ~30").minutes);
        assertEquals(60, p("deep work ~1hr").minutes);
        assertEquals(180, p("hike ~3 hours").minutes);
    }

    // ---- relative dates ---------------------------------------------------------------

    @Test
    public void relativeDays() throws Exception {
        assertDay(today, p("pay rent today"));
        assertDay(today, p("kira öde bugün"));
        assertDay(day(2026, 12, 17), p("pay rent tomorrow"));
        assertDay(day(2026, 12, 17), p("pay rent tmrw"));
        assertDay(day(2026, 12, 18), p("dentist day after tomorrow"));
        assertDay(day(2026, 12, 18), p("dişçi öbür gün"));
        assertDay(day(2026, 12, 19), p("plan in 3 days"));
        assertDay(day(2026, 12, 17), p("plan in 1 day"));
        assertDay(day(2026, 12, 19), p("plan 3 gün sonra"));
        assertDay(day(2026, 12, 30), p("review in 2 weeks"));
        assertDay(day(2026, 12, 30), p("gözden geçir 2 hafta sonra"));
        assertEquals("plan", p("plan in 3 days").title);
        assertEquals("plan", p("plan 3 gün sonra").title);
    }

    @Test
    public void nextWeekIsNextMonday() throws Exception {
        assertDay(day(2026, 12, 21), p("haftaya sunum"));
        assertEquals("sunum", p("haftaya sunum").title);
        assertDay(day(2026, 12, 21), p("slides next week"));
        assertDay(day(2026, 12, 21), p("slides gelecek hafta"));
    }

    @Test
    public void weekendAndMonthsAndYear() throws Exception {
        assertDay(day(2026, 12, 19), p("clean garage this weekend"));
        assertDay(day(2026, 12, 19), p("garaj hafta sonu"));
        assertDay(day(2027, 1, 16), p("taxes next month"));
        assertDay(day(2027, 1, 16), p("vergi gelecek ay"));
        QuickParse.Result y = p("seneye tatil");
        assertEquals("tatil", y.title);
        assertDay(day(2027, 12, 16), y); // "seneye" = next year
    }

    @Test
    public void weekdaysNameTheNextOne() throws Exception {
        assertDay(day(2026, 12, 18), p("report friday"));
        assertDay(day(2026, 12, 18), p("report on fri"));
        assertDay(day(2026, 12, 23), p("standup wednesday")); // today is Wednesday: next week
        assertDay(day(2026, 12, 21), p("rapor pazartesiye"));
        assertDay(day(2026, 12, 19), p("market cumartesi"));
        assertDay(day(2026, 12, 20), p("aile pazar günü"));
        assertEquals("aile", p("aile pazar günü").title);
        assertDay(day(2026, 12, 22), p("toplantı salı"));
    }

    // ---- absolute dates ---------------------------------------------------------------

    @Test
    public void isoDate() throws Exception {
        QuickParse.Result r = p("party 2026-12-25");
        assertEquals("party", r.title);
        assertDay(day(2026, 12, 25), r);
        assertDay(day(2027, 3, 1), p("2027-03-01 renew passport"));
    }

    @Test
    public void dayMonthDates() throws Exception {
        assertDay(day(2026, 12, 25), p("hediye al 25.12"));
        assertEquals("hediye al", p("hediye al 25.12").title);
        assertDay(day(2026, 12, 25), p("gift 25/12"));
        assertDay(day(2027, 1, 5), p("gift 5.1"));
        assertDay(day(2027, 12, 10), p("gift 10.12"));     // past this year: next year
        assertDay(today, p("today's thing 16.12"));
        assertDay(day(2028, 6, 1), p("trip 1.6.2028"));
        assertDay(day(2027, 6, 1), p("trip 1.6.27"));
    }

    @Test
    public void invalidDayMonthIsLeftInTheTitle() throws Exception {
        QuickParse.Result r = p("toplantı 18.30");
        assertEquals("toplantı 18.30", r.title);
        assertEquals(0, r.due);
        assertEquals("version 2.0", p("version 2.0").title);
        assertEquals("score 3.45", p("score 3.45").title);
        // a number with a unit is not a date
        assertEquals(0, p("buy 1.5 kg rice").due);
        assertEquals("buy 1.5 kg rice", p("buy 1.5 kg rice").title);
        assertEquals(0, p("koş 2.5 km").due);
        assertEquals(0, p("1.5 saat ders çalış").due);
    }

    // ---- times ------------------------------------------------------------------------------

    @Test
    public void timeOnlyMeansTodayOrTomorrow() throws Exception {
        QuickParse.Result r = p("15:00 toplantı");
        assertEquals("toplantı", r.title);
        assertAt(at(2026, 12, 16, 15, 0), r);
        assertAt(at(2026, 12, 17, 7, 0), p("run 7am"));        // 7am already passed -> tomorrow
        assertAt(at(2026, 12, 17, 9, 59), p("call 9:59"));
        assertAt(at(2026, 12, 16, 10, 1), p("call 10:01"));
        assertAt(at(2026, 12, 16, 11, 0), p("run 11am"));
        assertAt(at(2026, 12, 16, 23, 0), p("sleep 11pm"));
        assertAt(at(2026, 12, 16, 12, 0), p("lunch 12pm"));
        assertAt(at(2026, 12, 17, 0, 0), p("deploy 12am"));
        assertAt(at(2026, 12, 16, 17, 30), p("gym at 5:30pm"));
        assertAt(at(2026, 12, 16, 14, 0), p("call @14"));
        assertAt(at(2026, 12, 16, 14, 0), p("ara saat 14'te"));
    }

    @Test
    public void dateAndTimeTogether() throws Exception {
        assertAt(at(2026, 12, 17, 9, 0), p("call bank tomorrow at 9"));
        assertAt(at(2026, 12, 17, 7, 0), p("koşu yarın sabah 7"));
        assertAt(at(2026, 12, 17, 19, 0), p("yemek yarın akşam 7"));
        assertAt(at(2026, 12, 18, 8, 15), p("flight friday 8:15am"));
        assertAt(at(2026, 12, 25, 20, 0), p("dinner 2026-12-25 20:00"));
        // a time on a past date given explicitly stays on that date
        assertAt(at(2026, 12, 16, 7, 0), p("run today 7am"));
    }

    @Test
    public void tonightDefaultsToEight() throws Exception {
        assertAt(at(2026, 12, 16, 20, 0), p("call dad tonight"));
        assertAt(at(2026, 12, 16, 20, 0), p("babamı ara bu akşam"));
        assertAt(at(2026, 12, 16, 21, 0), p("movie tonight 9pm"));
        // default hour does not leak into the next parse
        QuickParse.Result r = p("call tomorrow");
        assertDay(day(2026, 12, 17), r);
    }

    @Test
    public void invalidTimesAreIgnored() throws Exception {
        QuickParse.Result r = p("meet 25:00");
        assertEquals(0, r.due);
        assertFalse(r.dueTime);
    }

    @Test
    public void uppercaseTurkish() throws Exception {
        QuickParse.Result r = p("YARIN ARA");
        assertEquals("ARA", r.title);
        assertDay(day(2026, 12, 17), r);
        assertDay(day(2026, 12, 17), p("Yarın ara"));
        assertDay(today, p("BUGÜN bitir"));
        assertEquals("d", p("HER GÜN yürü").repeat);
        assertEquals("people", p("ara #AİLE").area);
        assertEquals("people", p("call #Family").area);
        assertEquals("health", p("koş #SAĞLIK").area);
    }

    // ---- repeat ---------------------------------------------------------------------------

    @Test
    public void repeatRules() throws Exception {
        assertEquals("n:3", p("water plants every 3 days").repeat);
        assertEquals("water plants", p("water plants every 3 days").title);
        assertEquals("n:2", p("çiçek sula her 2 günde").repeat);
        assertEquals("d", p("meditate daily").repeat);
        assertEquals("d", p("meditasyon günlük").repeat);
        assertEquals("wd", p("standup weekdays").repeat);
        assertEquals("wd", p("toplantı hafta içi").repeat);
        assertEquals("w:3", p("review weekly").repeat);     // today's weekday
        assertEquals("w:3", p("haftalık plan her hafta").repeat);
        assertEquals("m:16", p("pay bills monthly").repeat); // today's day of month
        assertEquals("m:16", p("fatura her ay").repeat);
        assertEquals("y", p("check-up yearly").repeat);
        assertEquals("y", p("check-up her yıl").repeat);
        // repeat without a date starts today
        assertDay(today, p("meditate daily"));
        // repeat with a time keeps the time
        assertAt(at(2026, 12, 16, 21, 0), p("journal every day 9pm"));
    }

    // ---- flags ------------------------------------------------------------------------------

    @Test
    public void importance() throws Exception {
        assertEquals(3, p("a !").importance);
        assertEquals(4, p("a !!").importance);
        assertEquals(5, p("a !!!").importance);
        assertEquals(3, p("a !1").importance);
        assertEquals(4, p("a !2").importance);
        assertEquals(5, p("a !3").importance);
        assertEquals("a", p("a !3").title);
        assertEquals(0, p("wow!").importance);
        assertEquals("wow!", p("wow!").title);
    }

    @Test
    public void keyTask() throws Exception {
        QuickParse.Result r = p("* finish deck");
        assertTrue(r.key);
        assertEquals("finish deck", r.title);
        assertTrue(p("finish deck 🔑").key);
        assertFalse(p("5*3 table").key);
    }

    @Test
    public void tagsAndAreas() throws Exception {
        QuickParse.Result r = p("plan #unknownTag");
        assertEquals("plan", r.title);
        assertEquals("", r.area);
        assertEquals(Collections.singletonList("unknownTag"), r.tags);
        QuickParse.Result two = p("budget #money #q4 #aile");
        assertEquals("budget", two.title);
        assertEquals("wealth", two.area);               // first area word wins
        assertEquals(Arrays.asList("q4", "aile"), two.tags);
        QuickParse.Result tr = p("koşu #spor #sabah_rutini");
        assertEquals("health", tr.area);
        assertEquals(Collections.singletonList("sabah_rutini"), tr.tags);
        assertEquals("C# course", p("C# course").title);
        assertEquals(Collections.singletonList("42"), p("fix bug #42").tags);
    }

    // ---- edge cases -------------------------------------------------------------------------

    @Test
    public void emptyInput() throws Exception {
        for (String s : new String[]{"", "   ", null}) {
            QuickParse.Result r = p(s);
            assertEquals("", r.title);
            assertEquals(0, r.due);
            assertEquals(0, r.importance);
            assertEquals(0, r.minutes);
            assertEquals("", r.repeat);
            assertEquals("", r.area);
            assertTrue(r.tags.isEmpty());
            assertFalse(r.key);
        }
    }

    @Test
    public void onlyKeywordsFallsBackToInputAsTitle() throws Exception {
        QuickParse.Result r = p("tomorrow");
        assertEquals("tomorrow", r.title);
        assertDay(day(2026, 12, 17), r);
    }

    @Test
    public void whitespaceIsNormalised() throws Exception {
        assertEquals("call mom now", p("  call   mom  tomorrow  now ").title);
    }

    @Test
    public void applyToItem() throws Exception {
        Item i = new Item();
        i.tags.add("Family");
        QuickParse.Result r = p("call mom tomorrow 6pm #family #family !2 ~15m *");
        r.tags.add("family");
        r.applyTo(i);
        assertEquals("call mom", i.title);
        assertEquals(at(2026, 12, 17, 18, 0), i.due);
        assertTrue(i.dueTime);
        assertEquals(4, i.importance);
        assertEquals(15, i.minutes);
        assertEquals("people", i.area);
        assertTrue(i.key);
        assertEquals(Item.TASK, i.kind);
        assertEquals(Collections.singletonList("Family"), i.tags); // no case-insensitive duplicates

        Item h = new Item();
        p("read daily").applyTo(h);
        assertEquals(Item.HABIT, h.kind);
        assertEquals("d", h.repeat);

        Item g = new Item();
        g.kind = Item.GOAL;
        g.importance = 2;
        g.due = 123;
        p("learn piano every week").applyTo(g);
        assertEquals(Item.GOAL, g.kind); // only tasks turn into habits
        assertEquals(2, g.importance);   // unset fields don't overwrite
    }

    @Test
    public void parseIsRepeatable() throws Exception {
        QuickParse.Result a = p("call mom tomorrow 6pm #family !2 ~15m");
        QuickParse.Result b = p("call mom tomorrow 6pm #family !2 ~15m");
        assertEquals(a.title, b.title);
        assertEquals(a.due, b.due);
        assertNotSame(a, b);
    }

    // ---- QA: dates that do not exist, numbers, times ------------------------------------------

    @Test
    public void impossibleDayIsNotADate() throws Exception {
        QuickParse.Result r = p("pay rent 31.04");
        assertEquals(0, r.due); // was quietly May 1st
        assertEquals("pay rent 31.04", r.title);
        r = p("dentist 31.02.2027");
        assertEquals(0, r.due);
        r = p("x 2026-13-45");
        assertEquals(0, r.due);
    }

    @Test
    public void leapDayWithoutYearFindsTheNextOne() throws Exception {
        QuickParse.Result r = p("birthday 29.02");
        assertDay(day(2028, 2, 29), r); // was March 1st
        assertEquals("birthday", r.title);
        assertDay(day(2027, 2, 28), p("x 28.02"));
        assertDay(day(2028, 2, 29), p("x 29.02.2028"));
    }

    @Test
    public void oddYearsAreNotDates() throws Exception {
        assertEquals(0, p("x 1.5.202").due);
        assertEquals(0, p("x 1.5.1500").due);
        assertDay(day(2027, 5, 1), p("x 1.5.27"));
    }

    @Test
    public void impossibleTimeStaysInTheTitle() throws Exception {
        QuickParse.Result r = p("score 25:10");
        assertEquals("score 25:10", r.title);
        assertEquals(0, r.due);
        r = p("call 9:75 tomorrow");
        assertEquals("call 9:75", r.title);
        assertDay(day(2026, 12, 17), r);
        assertAt(at(2026, 12, 17, 9, 30), p("call tomorrow 9:30"));
    }

    @Test
    public void moneyIsANumberNotADate() throws Exception {
        assertEquals(0, p("lunch 10.5 TL").due);
        assertEquals("lunch 10.5 TL", p("lunch 10.5 TL").title);
        assertEquals(0, p("pay 12.5 €").due);
        assertEquals(0, p("pay 2.5 $").due);
        assertEquals(0, p("save 1.5 dolar").due);
        assertEquals(0, p("raise 2.5 %").due);
        assertDay(day(2027, 5, 10), p("pay 10.5"));
        assertDay(day(2027, 5, 10), p("pay 10.5 tomorrowish")); // not a unit
    }

    @Test
    public void turkishCapitalsAndDotlessI() throws Exception {
        assertDay(day(2026, 12, 17), p("ARA YARIN"));
        assertEquals("ARA", p("ARA YARIN").title);
        assertDay(day(2026, 12, 17), p("ara Yarın"));
        assertEquals("wd", p("koş HAFTA İÇİ").repeat);
        assertEquals("d", p("su iç HER GÜN").repeat);
        assertEquals("health", p("koş #SAĞLIK").area);
        assertEquals("work", p("rapor #İŞ").area);
    }

    @Test
    public void emptyAndSymbolsOnly() throws Exception {
        assertEquals("", p("").title);
        assertEquals("", p("   ").title);
        assertEquals("", p(null).title);
        assertEquals("🎉🎉", p("🎉🎉").title);
        assertEquals("!", p("!").title);
        QuickParse.Result r = p("tomorrow");
        assertEquals("tomorrow", r.title); // a title is never empty
        assertDay(day(2026, 12, 17), r);
    }

    @Test
    public void shortDayNamesThatAreWords() throws Exception {
        QuickParse.Result r = p("buy sun cream");
        assertEquals("buy sun cream", r.title);
        assertEquals(0, r.due);
        assertEquals("SAT prep", p("SAT prep").title);
        assertEquals(0, p("SAT prep").due);
        assertDay(day(2026, 12, 19), p("prep on sat"));
        assertEquals("prep", p("prep on sat").title);
        assertDay(day(2026, 12, 20), p("brunch next sun"));
        assertDay(day(2026, 12, 19), p("party saturday"));
        assertDay(day(2026, 12, 18), p("gym fri"));
    }

    @Test
    public void turkishTimesWithDotsAndSuffixes() throws Exception {
        QuickParse.Result r = p("toplantı saat 10.30");
        assertEquals("toplantı", r.title); // was 10:00 with ".30" left in the title
        assertAt(at(2026, 12, 16, 10, 30), r);
        r = p("toplantı yarın 14.30");
        assertEquals("toplantı", r.title);
        assertAt(at(2026, 12, 17, 14, 30), r);
        assertAt(at(2026, 12, 16, 15, 30), p("doktor 15:30'da"));
        assertEquals("doktor", p("doktor 15:30'da").title);
        assertAt(at(2026, 12, 16, 14, 0), p("toplantı saat 14:00’te")); // typographic apostrophe
        assertAt(at(2026, 12, 16, 20, 0), p("akşam 8'de yemek"));
        assertEquals("yemek", p("akşam 8'de yemek").title);
        assertAt(at(2026, 12, 17, 7, 0), p("yarın sabah 7'de koşu"));
        assertAt(at(2026, 12, 18, 18, 0), p("cuma 18.00 maç"));
        assertAt(at(2026, 12, 16, 17, 30), p("call at 5.30pm"));
        assertEquals("call", p("call at 5.30pm").title);
        // a dotted number without a day, or with a unit, is still a number
        assertEquals("pay 12.50", p("pay 12.50").title);
        assertEquals(0, p("pay 12.50").due);
        r = p("yarın 12.50 TL öde");
        assertDay(day(2026, 12, 17), r);
        assertEquals("12.50 TL öde", r.title);
    }

    @Test
    public void pazaraIsTheMarket() throws Exception {
        assertEquals(0, p("pazara git").due);
        assertEquals("pazara git", p("pazara git").title);
        assertDay(day(2026, 12, 20), p("pazar kahvaltı"));
        assertDay(day(2026, 12, 18), p("cumaya bitir"));
    }
}
