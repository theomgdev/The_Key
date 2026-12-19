package com.cahitkarahan.thekey.sys;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.cahitkarahan.thekey.core.ClockTestBase;
import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;

@RunWith(Parameterized.class)
public class AlarmsTest extends ClockTestBase {
    private static Item task(String title) {
        Item i = new Item();
        i.kind = Item.TASK;
        i.title = title;
        return i;
    }

    @Test public void untimedListNeedsNoPermission() {
        Store st = new Store(new File("unused"));
        Item a = task("a");
        a.due = today; // a day, no time
        st.items.add(a);
        Item n = new Item();
        n.kind = Item.NOTE;
        n.remind = now + Dates.HOUR;
        st.items.add(n);
        assertFalse(Alarms.wanted(st));
    }

    @Test public void timedTaskOrReminderNeedsPermission() {
        Store st = new Store(new File("unused"));
        Item a = task("call");
        a.due = now + 2 * Dates.HOUR;
        a.dueTime = true;
        st.items.add(a);
        assertTrue(Alarms.wanted(st));

        Store st2 = new Store(new File("unused"));
        Item b = task("pay");
        b.remind = now + 3 * Dates.DAY;
        st2.items.add(b);
        assertTrue(Alarms.wanted(st2));
    }

    @Test public void pastOrFinishedTimesDoNotAsk() {
        Store st = new Store(new File("unused"));
        Item a = task("old");
        a.due = now - Dates.HOUR;
        a.dueTime = true;
        st.items.add(a);
        Item b = task("done");
        b.due = now + Dates.HOUR;
        b.dueTime = true;
        b.status = Item.DONE;
        st.items.add(b);
        assertFalse(Alarms.wanted(st));
    }

    @Test public void timedHabitAsksAndRingsAtItsSlot() {
        Store st = new Store(new File("unused"));
        Item h = new Item();
        h.kind = Item.HABIT;
        h.title = "run";
        h.repeat = "d";
        h.created = today - 10 * Dates.DAY;
        h.due = at(2026, 12, 1, 7, 30); // only the time of day counts
        h.dueTime = true;
        st.items.add(h);
        assertTrue(Alarms.wanted(st));
        // 07:30 today has passed at 10:00, so the next slot is tomorrow 07:30.
        assertEquals(at(2026, 12, 17, 7, 30), Alarms.occurrence(h, now, now + 36 * Dates.HOUR));
    }

    @Test public void taskOccursOnlyInsideTheWindow() {
        Item a = task("x");
        a.due = now + 40 * Dates.HOUR;
        a.dueTime = true;
        assertEquals(0, Alarms.occurrence(a, now, now + 36 * Dates.HOUR));
        a.due = now + 5 * Dates.HOUR;
        assertEquals(a.due, Alarms.occurrence(a, now, now + 36 * Dates.HOUR));
    }
}
