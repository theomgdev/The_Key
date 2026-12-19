package com.cahitkarahan.thekey.core;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class ItemTest {

    static Item full() {
        Item i = new Item();
        i.id = 42; i.parent = 7; i.kind = Item.HABIT; i.status = Item.DONE;
        i.title = "Read “Atomic Habits” — çok güzel 🎯"; i.notes = "line1\nline2\t\"quoted\"";
        i.why = "grow"; i.who = "a reader"; i.ifThen = "after coffee, read"; i.obstacle = "phone";
        i.area = "growth"; i.list = "turnons"; i.unit = "pages"; i.repeat = "w:1,3,5"; i.partner = "Ayşe";
        i.horizon = Item.H_5Y; i.due = 1797000000000L; i.dueTime = true; i.remind = 1797000300000L;
        i.minutes = 25; i.energy = 2; i.importance = 5; i.effort = 4;
        i.target = 12.5; i.current = 3.25; i.streak = 4; i.best = 9; i.misses = 1; i.lastDone = 1796000000000L;
        i.created = 1790000000000L; i.updated = 1791000000000L; i.completed = 1792000000000L; i.touched = 1793000000000L;
        i.order = 3.5; i.key = true; i.fadeDays = 14; i.postponed = 2; i.spent = 75;
        i.tags.addAll(Arrays.asList("deep", "şehir"));
        i.setAi("smart", 7.5, "close to goal");
        i.setAi("fun", 2, "");
        return i;
    }

    static void assertSame(Item a, Item b) {
        assertEquals(a.toJson().toString(), b.toJson().toString());
        assertEquals(a.id, b.id); assertEquals(a.parent, b.parent); assertEquals(a.kind, b.kind); assertEquals(a.status, b.status);
        assertEquals(a.title, b.title); assertEquals(a.notes, b.notes); assertEquals(a.why, b.why); assertEquals(a.who, b.who);
        assertEquals(a.ifThen, b.ifThen); assertEquals(a.obstacle, b.obstacle); assertEquals(a.area, b.area);
        assertEquals(a.list, b.list); assertEquals(a.unit, b.unit); assertEquals(a.repeat, b.repeat); assertEquals(a.partner, b.partner);
        assertEquals(a.horizon, b.horizon); assertEquals(a.due, b.due); assertEquals(a.dueTime, b.dueTime); assertEquals(a.remind, b.remind);
        assertEquals(a.minutes, b.minutes); assertEquals(a.energy, b.energy); assertEquals(a.importance, b.importance); assertEquals(a.effort, b.effort);
        assertEquals(a.target, b.target, 0); assertEquals(a.current, b.current, 0);
        assertEquals(a.streak, b.streak); assertEquals(a.best, b.best); assertEquals(a.misses, b.misses); assertEquals(a.lastDone, b.lastDone);
        assertEquals(a.created, b.created); assertEquals(a.updated, b.updated); assertEquals(a.completed, b.completed); assertEquals(a.touched, b.touched);
        assertEquals(a.order, b.order, 0); assertEquals(a.key, b.key); assertEquals(a.fadeDays, b.fadeDays);
        assertEquals(a.postponed, b.postponed); assertEquals(a.spent, b.spent); assertEquals(a.tags, b.tags);
    }

    @Test
    public void defaults() throws Exception {
        Item i = new Item();
        assertEquals("", i.title);
        assertEquals("", i.why);
        assertTrue(i.isOpen());
        assertFalse(i.isGoal());
        assertFalse(i.hasDue());
        assertNull(i.ai);
        assertTrue(i.tags.isEmpty());
        assertEquals(0, i.progress(), 0);
    }

    @Test
    public void flags() throws Exception {
        Item i = new Item();
        i.kind = Item.GOAL;
        assertTrue(i.isGoal());
        i.status = Item.DONE;
        assertFalse(i.isOpen());
        i.due = 5;
        assertTrue(i.hasDue());
    }

    @Test
    public void progress() throws Exception {
        Item i = new Item();
        i.target = 10; i.current = 4;
        assertEquals(0.4, i.progress(), 1e-9);
        i.current = 15;
        assertEquals(1, i.progress(), 0);
        i.current = -3;
        assertEquals(0, i.progress(), 0);
        Item d = new Item();
        d.status = Item.DONE;
        assertEquals(1, d.progress(), 0);
    }

    @Test
    public void minimalJsonIsSmall() throws Exception {
        Item i = new Item();
        i.id = 1;
        i.title = "x";
        JSONObject o = i.toJson();
        assertEquals(3, o.length()); // id, t, cr
        assertEquals(1, o.getLong("id"));
        assertEquals("x", o.getString("t"));
        assertEquals(0, o.getLong("cr"));
        assertFalse(o.has("ai"));
        assertFalse(o.has("tags"));
        assertFalse(o.has("n"));
    }

    @Test
    public void usesShortKeys() throws Exception {
        JSONObject o = full().toJson();
        for (String k : new String[]{"id", "p", "k", "s", "t", "n", "why", "who", "if", "ob", "a", "l", "u", "r", "pt", "h", "d", "dt", "rm",
                "m", "e", "i", "ef", "tg", "c", "st", "bs", "ms", "ld", "cr", "up", "co", "to", "o", "key", "f", "pp", "sp", "ai", "tags"})
            assertTrue("missing " + k, o.has(k));
    }

    @Test
    public void jsonRoundTrip() throws Exception {
        Item a = full();
        Item b = Item.fromJson(new JSONObject(a.toJson().toString()));
        assertSame(a, b);
        assertEquals(7.5, b.aiScore("smart"), 0);
        assertEquals("close to goal", b.aiReason("smart"));
        assertEquals(2, b.aiScore("fun"), 0);
        assertEquals("", b.aiReason("fun"));
    }

    @Test
    public void fromJsonToleratesMissingAndNullFields() throws Exception {
        Item i = Item.fromJson(new JSONObject("{\"t\":null,\"n\":null,\"tags\":[\"a\",null,3],\"tg\":\"oops\",\"ai\":\"not an object\"}"));
        assertEquals("", i.title);
        assertEquals("", i.notes);
        assertEquals(0, i.target, 0);
        assertNull(i.ai);
        assertEquals(2, i.tags.size()); // the null is dropped, not kept as the tag "null"
        assertEquals("a", i.tags.get(0));
        assertEquals("3", i.tags.get(1));
        Item e = Item.fromJson(new JSONObject());
        assertEquals(0, e.id);
        assertEquals("", e.title);
        assertTrue(e.isOpen());
    }

    @Test
    public void fromJsonReplacesNaN() throws Exception {
        Item i = Item.fromJson(new JSONObject("{\"tg\":\"NaN\",\"c\":\"NaN\",\"o\":\"NaN\"}"));
        assertEquals(0, i.target, 0);
        assertEquals(0, i.current, 0);
        assertEquals(0, i.order, 0);
        assertEquals(0, i.progress(), 0);
    }

    @Test
    public void toJsonSurvivesNonFiniteNumbers() throws Exception {
        // A NaN from a bad division must not throw away the rest of the item.
        Item i = full();
        i.target = Double.NaN;
        i.current = Double.POSITIVE_INFINITY;
        i.order = Double.NEGATIVE_INFINITY;
        JSONObject o = i.toJson();
        JSONObject parsed = new JSONObject(o.toString());
        Item b = Item.fromJson(parsed);
        assertEquals(0, b.target, 0);
        assertEquals(0, b.current, 0);
        assertEquals(0, b.order, 0);
        assertEquals(i.streak, b.streak);
        assertEquals(i.created, b.created);
        assertEquals(i.tags, b.tags);
        assertTrue(b.key);
        assertEquals(7.5, b.aiScore("smart"), 0);
    }

    @Test
    public void aiCache() throws Exception {
        Item i = new Item();
        assertEquals(-1, i.aiScore("smart"), 0);
        assertEquals("", i.aiReason("smart"));
        i.setAi("smart", 8, "urgent");
        assertEquals(8, i.aiScore("smart"), 0);
        assertEquals("urgent", i.aiReason("smart"));
        assertEquals(-1, i.aiScore("other"), 0);
        i.setAi("smart", 3, null);
        assertEquals(3, i.aiScore("smart"), 0);
        assertEquals("", i.aiReason("smart"));
    }

    @Test
    public void aiCacheIsBoundedAndKeepsNewest() throws Exception {
        Item i = new Item();
        for (int k = 0; k < 30; k++) {
            i.setAi("c" + k, k, "r" + k);
            assertTrue(i.ai.length() <= 12);
            assertEquals("newest criterion must survive eviction (k=" + k + ")", k, i.aiScore("c" + k), 0);
            assertEquals("r" + k, i.aiReason("c" + k));
        }
        assertEquals(12, i.ai.length());
    }

    @Test
    public void setCopiesEverythingInPlace() throws Exception {
        Item a = full();
        Item target = new Item();
        target.title = "old";
        target.tags.add("stale");
        target.setAi("old", 1, "x");
        java.util.List<String> tagList = target.tags;
        target.set(a);
        assertSame(a, target);
        assertTrue(tagList == target.tags); // same list object, refilled
        assertEquals(-1, target.aiScore("old"), 0);
        target.setAi("smart", 1, "changed");
        assertEquals(7.5, a.aiScore("smart"), 0); // deep: the source is untouched
        target.tags.add("more");
        assertEquals(2, a.tags.size());
        target.set(target); // no-op
        assertEquals(3, target.tags.size());
        Item empty = new Item();
        target.set(empty);
        assertNull(target.ai);
        assertEquals(0, target.tags.size());
        assertEquals("", target.title);
    }

    @Test
    public void copyIsDeep() throws Exception {
        Item a = full();
        Item b = a.copy();
        assertNotSame(a, b);
        assertSame(a, b);
        b.tags.add("new");
        assertEquals(2, a.tags.size());
        b.setAi("smart", 1, "changed");
        assertEquals(7.5, a.aiScore("smart"), 0);
        assertEquals("close to goal", a.aiReason("smart"));
        b.title = "other";
        assertNotEquals(a.title, b.title);
        // empty item copies too
        Item e = new Item().copy();
        assertNull(e.ai);
        assertEquals("", e.title);
    }

    @Test
    public void hasTagIgnoresCase() throws Exception {
        Item i = new Item();
        i.tags.add("Deep");
        assertTrue(i.hasTag("deep"));
        assertTrue(i.hasTag("DEEP"));
        assertFalse(i.hasTag("dee"));
    }

    @Test
    public void tagsSerialiseInOrder() throws Exception {
        Item i = new Item();
        i.tags.addAll(Arrays.asList("b", "a", "c"));
        JSONArray t = i.toJson().getJSONArray("tags");
        assertEquals("b", t.getString(0));
        assertEquals("c", t.getString(2));
    }

    @Test
    public void constantsAreDistinct() throws Exception {
        assertEquals(4, new java.util.HashSet<Integer>(Arrays.asList(Item.TASK, Item.GOAL, Item.HABIT, Item.NOTE)).size());
        assertEquals(4, new java.util.HashSet<Integer>(Arrays.asList(Item.OPEN, Item.DONE, Item.DROPPED, Item.FADED)).size());
        assertTrue(Item.H_TODAY < Item.H_WEEK && Item.H_WEEK < Item.H_MONTH && Item.H_MONTH < Item.H_1Y
                && Item.H_1Y < Item.H_3Y && Item.H_3Y < Item.H_5Y && Item.H_5Y < Item.H_10Y && Item.H_10Y < Item.H_SOMEDAY);
    }

    @Test
    public void outOfRangeValuesFromAFileAreReset() throws Exception {
        Item i = Item.fromJson(new JSONObject("{\"id\":1,\"k\":9,\"s\":-1,\"h\":42,\"e\":7,\"i\":99,\"ef\":-2,\"m\":-5,\"f\":-1,\"sp\":-9}"));
        assertEquals(Item.TASK, i.kind);
        assertEquals(Item.OPEN, i.status);
        assertEquals(Item.H_NONE, i.horizon);
        assertEquals(0, i.energy);
        assertEquals(0, i.importance);
        assertEquals(0, i.effort);
        assertEquals(0, i.minutes);
        assertEquals(0, i.fadeDays);
        assertEquals(0, i.spent);
        Item ok = Item.fromJson(new JSONObject("{\"id\":1,\"k\":3,\"s\":3,\"h\":8,\"e\":3,\"i\":5,\"ef\":5}"));
        assertEquals(Item.NOTE, ok.kind);
        assertEquals(Item.FADED, ok.status);
        assertEquals(Item.H_SOMEDAY, ok.horizon);
        assertEquals(3, ok.energy);
        assertEquals(5, ok.importance);
        assertEquals(5, ok.effort);
    }

    @Test
    public void nullEmptyAndRepeatedTagsAreDropped() throws Exception {
        Item i = Item.fromJson(new JSONObject("{\"id\":1,\"tags\":[\"a\",null,\"\",\"A\",\" b \"]}"));
        assertEquals(Arrays.asList("a", "b"), i.tags);
    }
}
