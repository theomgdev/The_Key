package com.cahitkarahan.thekey.ai;

import com.cahitkarahan.thekey.core.Dates;
import com.cahitkarahan.thekey.core.Item;
import com.cahitkarahan.thekey.core.Store;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.*;

/** Parsing is where real models get creative: fences, prose, strings for numbers, invented ids. */
public class AiFeaturesTest {
    private Store st;
    private Locale saved;

    @Before public void setUp() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, 11, 16, 10, 0, 0);
        Dates.fixedNow = c.getTimeInMillis();
        saved = Locale.getDefault();
        st = new Store(new File(System.getProperty("java.io.tmpdir"), "aifeat-" + System.nanoTime()));
    }

    @After public void tearDown() {
        Dates.fixedNow = 0;
        Locale.setDefault(saved);
    }

    private Item add(int kind, String title) {
        Item i = new Item();
        i.kind = kind;
        i.title = title;
        return st.add(i);
    }

    // ---------------------------------------------------------------- smartify

    @Test public void smartFromFencedJsonWithProse() {
        String r = "Sure! Here you go:\n```json\n{\"title\":\"Run 5 km three times a week until March\",\"target\":\"36\","
                + "\"unit\":\"runs\",\"due\":\"2027-03-31\",\"why\":\"\",\"explain\":\"Added a number and a date.\"}\n```\nGood luck!";
        AiFeatures.Smart s = AiFeatures.parseSmart(r);
        assertNotNull(s);
        assertEquals("Run 5 km three times a week until March", s.title);
        assertEquals(36, s.target, 1e-9);
        assertEquals("runs", s.unit);
        assertEquals("2027-03-31", s.due);
        assertEquals("", s.why);
        assertEquals("Added a number and a date.", s.explain);
    }

    @Test public void smartDropsPastDueBadTargetAndNulls() {
        AiFeatures.Smart s = AiFeatures.parseSmart("{\"title\":\"  \\\"Read 12 books\\\" \",\"target\":null,\"unit\":\"books\","
                + "\"due\":\"2020-01-01\",\"why\":null}");
        assertNotNull(s);
        assertEquals("Read 12 books", s.title);
        assertEquals(0, s.target, 0);
        assertEquals("", s.unit);                 // no unit without a target
        assertEquals("", s.due);
        assertEquals("", s.why);
    }

    @Test public void smartMalformedOrMissingTitleIsNull() {
        assertNull(AiFeatures.parseSmart("I think you should run more."));
        assertNull(AiFeatures.parseSmart("{\"title\": \"unterminated"));
        assertNull(AiFeatures.parseSmart("{\"explain\":\"no title\"}"));
        assertNull(AiFeatures.parseSmart(null));
    }

    @Test public void smartPromptNamesLanguageAndContext() {
        Locale.setDefault(new Locale("tr", "TR"));
        Item g = add(Item.GOAL, "Get fit");
        g.why = "To play with my kids";
        Item t = add(Item.TASK, "run");
        t.parent = g.id;
        List<AiMessage> m = AiFeatures.smartifyPrompt(t, g);
        assertEquals(2, m.size());
        assertTrue(m.get(0).text.contains("Turkish"));
        assertTrue(m.get(0).text.contains("2026-12-16"));
        assertTrue(m.get(1).text.contains("Get fit"));
        assertTrue(m.get(1).text.contains("play with my kids"));
    }

    // ---------------------------------------------------------------- breakdown

    @Test public void stepsFromObjectArrayOfStringsAndDuplicates() {
        List<AiFeatures.Step> s = AiFeatures.parseSteps("{\"steps\":[{\"title\":\"Open the doc\",\"minutes\":\"2 min\"},"
                + "{\"title\":\"Write the outline\",\"minutes\":25},\"Send it to Ali\",{\"title\":\"open the doc\"},{\"minutes\":5},"
                + "{\"title\":\"Huge\",\"minutes\":100000}]}");
        assertEquals(4, s.size());
        assertEquals("Open the doc", s.get(0).title);
        assertEquals(2, s.get(0).minutes);
        assertEquals("Send it to Ali", s.get(2).title);
        assertEquals(0, s.get(2).minutes);
        assertEquals(480, s.get(3).minutes);
    }

    @Test public void stepsTopLevelArrayCappedAtEight() {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < 12; i++) b.append(i > 0 ? "," : "").append("{\"title\":\"Step ").append(i).append("\",\"minutes\":5}");
        b.append("]");
        assertEquals(8, AiFeatures.parseSteps(b.toString()).size());
        assertTrue(AiFeatures.parseSteps("no json here").isEmpty());
        assertTrue(AiFeatures.parseSteps("{\"plan\":\"later\"}").isEmpty());
        assertEquals(1, AiFeatures.parseSteps("{\"next\":[\"Just one\"]}").size()); // any array key
    }

    // ---------------------------------------------------------------- estimate

    @Test public void estimateClampsAndReadsReasonsObject() {
        AiFeatures.Estimate e = AiFeatures.parseEstimate("```\n{\"minutes\":\"about 45\",\"energy\":7,\"importance\":\"4/5\","
                + "\"reasons\":{\"minutes\":\"Draft plus edit.\",\"importance\":\"Moves your career goal.\"}}\n```");
        assertNotNull(e);
        assertEquals(45, e.minutes);
        assertEquals(3, e.energy);
        assertEquals(4, e.importance);
        assertTrue(e.reason.contains("Draft plus edit."));
    }

    @Test public void estimateNothingUsableIsNull() {
        assertNull(AiFeatures.parseEstimate("{\"reason\":\"hard to say\"}"));
        assertNull(AiFeatures.parseEstimate("{\"minutes\":\"unknown\"}"));
        AiFeatures.Estimate e = AiFeatures.parseEstimate("{\"importance\":5}");
        assertNotNull(e);
        assertEquals(0, e.minutes);
        assertEquals(5, e.importance);
    }

    // ---------------------------------------------------------------- categorize

    @Test public void areasMapAndArrayFormsKeepKnownIdsAndAreas() {
        Item a = add(Item.TASK, "Gym"), b = add(Item.TASK, "Pay rent"), c = add(Item.TASK, "Call mom");
        List<Item> asked = Arrays.asList(a, b, c);
        Map<Long, String> m = AiFeatures.parseAreas("{\"areas\":{\"" + a.id + "\":\"Health\",\"" + b.id + "\":\"money\","
                + "\"999\":\"work\",\"" + c.id + "\":\"cooking\"}}", asked);
        assertEquals("health", m.get(a.id));
        assertEquals("wealth", m.get(b.id));       // a word maps to its area
        assertNull(m.get(c.id));                    // unknown area dropped
        assertFalse(m.containsKey(999L));           // invented id dropped
        Map<Long, String> m2 = AiFeatures.parseAreas("[{\"id\":\"" + c.id + "\",\"area\":\"people\"}]", asked);
        assertEquals("people", m2.get(c.id));
    }

    // ---------------------------------------------------------------- scores

    @Test public void scoresListFormClampsAndCuts() {
        Item a = add(Item.TASK, "A"), b = add(Item.TASK, "B");
        List<AiFeatures.Scored> s = AiFeatures.parseScores("{\"scores\":[{\"id\":" + a.id + ",\"score\":150,\"reason\":\""
                + "This reason is far too long to fit on a single line of the sort menu, really\"},"
                + "{\"id\":\"" + b.id + "\",\"score\":\"42\"},{\"id\":4242,\"score\":90},{\"id\":" + a.id + ",\"score\":1}]}",
                Arrays.asList(a, b));
        assertEquals(2, s.size());
        assertEquals(100, s.get(0).score);
        assertTrue(s.get(0).reason.length() <= 60);
        assertEquals(42, s.get(1).score);
        assertEquals("", s.get(1).reason);
    }

    @Test public void scoresMapFormAndMissingScore() {
        Item a = add(Item.TASK, "A"), b = add(Item.TASK, "B");
        List<AiFeatures.Scored> s = AiFeatures.parseScores("{\"" + a.id + "\":77,\"" + b.id + "\":{\"score\":12.6,\"reason\":\"meh\"}}",
                Arrays.asList(a, b));
        assertEquals(2, s.size());
        assertTrue(AiFeatures.parseScores("[{\"id\":" + a.id + ",\"reason\":\"no score\"}]", Arrays.asList(a)).isEmpty());
        assertTrue(AiFeatures.parseScores("garbage", Arrays.asList(a)).isEmpty());
    }

    @Test public void scorePromptsBatchByForty() {
        List<Item> many = new ArrayList<Item>();
        for (int i = 0; i < 95; i++) many.add(add(Item.TASK, "T" + i));
        List<List<AiMessage>> p = AiFeatures.scorePrompts(many, "fun", st, false);
        assertEquals(3, p.size());
        assertTrue(p.get(0).get(0).text.contains("\"fun\""));
    }

    // ---------------------------------------------------------------- what now

    @Test public void pickMustBeACandidate() {
        Item a = add(Item.TASK, "A"), b = add(Item.TASK, "B");
        List<Item> c = AiFeatures.candidates(st, null);
        assertEquals(2, c.size());
        AiFeatures.Pick p = AiFeatures.parsePick("I pick this: {\"id\":\"" + b.id + "\",\"reason\":\"Quick win.\"}", c);
        assertNotNull(p);
        assertEquals(b.id, p.id);
        assertEquals("Quick win.", p.reason);
        assertNull(AiFeatures.parsePick("{\"id\":31337}", c));
        assertNull(AiFeatures.parsePick("{\"reason\":\"none\"}", c));
        assertEquals(1, AiFeatures.candidates(st, new java.util.HashSet<Long>(Arrays.asList(a.id))).size());
    }

    // ---------------------------------------------------------------- chat

    @Test public void replySplitsTextAndActions() {
        Item t = add(Item.TASK, "Old");
        String full = "Here is a plan.\n\n" + AiFeatures.ACTIONS_FENCE + "\n{\"actions\":["
                + "{\"op\":\"add\",\"ref\":\"g1\",\"fields\":{\"title\":\"Learn Spanish\",\"kind\":\"goal\"}},"
                + "{\"op\":\"Create\",\"title\":\"Download an app\",\"parent\":\"g1\"},"
                + "{\"op\":\"update\",\"id\":\"" + t.id + "\",\"fields\":{\"importance\":4}},"
                + "{\"op\":\"explode\",\"id\":1},{\"op\":\"delete\"},{\"op\":\"add\",\"fields\":{}}]}\n```";
        AiFeatures.Reply r = AiFeatures.parseReply(full);
        assertEquals("Here is a plan.", r.text);
        assertEquals(3, r.actions.size());
        assertEquals("add", r.actions.get(0).op);
        assertEquals("g1", r.actions.get(0).ref);
        assertEquals("add", r.actions.get(1).op);                       // synonym + flattened fields
        assertEquals("Download an app", r.actions.get(1).fields.optString("title"));
        assertEquals(t.id, r.actions.get(2).id);
    }

    @Test public void replyWithoutBlockOrBrokenBlock() {
        assertEquals("Just talk.", AiFeatures.parseReply("Just talk.\n").text);
        assertTrue(AiFeatures.parseReply("Just talk.").actions.isEmpty());
        AiFeatures.Reply r = AiFeatures.parseReply("Text\n```actions\n{\"actions\":[{\"op\":\"add\",");
        assertEquals("Text", r.text);
        assertTrue(r.actions.isEmpty());
        AiFeatures.Reply j = AiFeatures.parseReply("Ok\n```json\n{\"actions\":[{\"op\":\"complete\",\"id\":5}]}\n```");
        assertEquals("Ok", j.text);
        assertEquals(1, j.actions.size());
        AiFeatures.Reply w = AiFeatures.parseReply("{\"reply\":\"Done!\",\"actions\":[{\"op\":\"complete\",\"id\":5}]}");
        assertEquals("Done!", w.text);
        assertEquals(1, w.actions.size());
        assertEquals("", AiFeatures.parseReply(null).text);
    }

    @Test public void visibleTextHidesBlockWhileStreaming() {
        assertEquals("Hello", AiFeatures.visibleText("Hello\n``"));
        assertEquals("Hello", AiFeatures.visibleText("Hello\n```act"));
        assertEquals("Hello", AiFeatures.visibleText("Hello\n```actions\n{\"actions\":["));
        assertEquals("Use `x` here", AiFeatures.visibleText("Use `x` here"));
    }

    @Test public void applyFieldsValidatesEverything() {
        Item g = add(Item.GOAL, "Goal");
        Item t = add(Item.TASK, "Task");
        Map<String, Long> refs = new HashMap<String, Long>();
        refs.put("g1", g.id);
        JSONObject f = new JSONObject();
        try {
            f.put("title", "  New   title ").put("due", "2026-12-20").put("minutes", "30m").put("importance", 9)
                    .put("energy", 2).put("area", "Sağlık").put("horizon", "week").put("parent", "g1")
                    .put("repeat", "every day").put("key", true).put("kind", "spaceship");
        } catch (Exception e) { throw new RuntimeException(e); }
        assertTrue(AiFeatures.applyFields(t, f, st, refs));
        assertEquals("New title", t.title);
        assertEquals(Dates.parseYmd("2026-12-20"), t.due);
        assertEquals(30, t.minutes);
        assertEquals(0, t.importance);              // 9 is out of range
        assertEquals(2, t.energy);
        assertEquals("health", t.area);
        assertEquals(Item.H_WEEK, t.horizon);
        assertEquals(g.id, t.parent);
        assertEquals("", t.repeat);                 // invalid rule ignored
        assertTrue(t.key);
        assertEquals(Item.TASK, t.kind);
    }

    @Test public void applyFieldsParentRulesAndClearingDue() throws Exception {
        Item t = add(Item.TASK, "Task");
        t.due = Dates.today();
        assertFalse(AiFeatures.applyFields(t, new JSONObject().put("parent", "g9"), st, null)); // unknown ref
        assertFalse(AiFeatures.applyFields(t, new JSONObject().put("parent", 4242), st, null)); // unknown id
        assertFalse(AiFeatures.applyFields(t, new JSONObject().put("parent", t.id), st, null)); // itself
        assertTrue(AiFeatures.applyFields(t, new JSONObject().put("due", ""), st, null));
        assertEquals(0, t.due);
        assertTrue(AiFeatures.applyFields(t, new JSONObject().put("repeat", "w:1,3,5"), st, null));
        assertEquals(Item.HABIT, t.kind);
        assertFalse(AiFeatures.applyFields(t, null, st, null));
    }

    @Test public void chatSystemIsBoundedAndShareLessHidesWhy() {
        Item g = add(Item.GOAL, "Run a marathon");
        g.why = "SECRET-WHY";
        for (int i = 0; i < 150; i++) add(Item.TASK, "Task " + i);
        String full = AiFeatures.chatSystem(st, false), less = AiFeatures.chatSystem(st, true);
        assertTrue(full.contains("SECRET-WHY"));
        assertFalse(less.contains("SECRET-WHY"));
        assertTrue(full.contains("more not shown"));
        int lines = 0;
        for (String l : full.split("\n")) if (l.startsWith("- ")) lines++;
        assertTrue(lines <= AiFeatures.MAX_SNAPSHOT);
    }

    @Test public void cutNeverSplitsAnEmoji() {
        String s = "Run 5k \uD83C\uDFC3\uD83C\uDFC3 every day";       // two runner emoji (surrogate pairs)
        for (int max = 2; max < s.length(); max++) {
            String c = AiFeatures.cut(s, max);
            assertTrue(c.length() <= max);
            for (int i = 0; i < c.length(); i++) {
                char ch = c.charAt(i);
                if (Character.isHighSurrogate(ch)) assertTrue(c, i + 1 < c.length() && Character.isLowSurrogate(c.charAt(i + 1)));
                if (Character.isLowSurrogate(ch)) assertTrue(c, i > 0 && Character.isHighSurrogate(c.charAt(i - 1)));
            }
        }
        assertEquals(s, AiFeatures.cut(s, s.length()));
    }

    @Test public void rtrimIsLinearOnLongWhitespace() {
        StringBuilder b = new StringBuilder("a");
        for (int k = 0; k < 200000; k++) b.append(" \n");
        b.append("b  \n\t");
        long t0 = System.nanoTime();
        String r = AiFeatures.rtrim(b.toString());
        org.junit.Assert.assertTrue(r.endsWith("b"));
        org.junit.Assert.assertTrue((System.nanoTime() - t0) < 1_000_000_000L);
        org.junit.Assert.assertEquals("", AiFeatures.rtrim(" \n "));
        org.junit.Assert.assertEquals("x", AiFeatures.rtrim("x"));
    }
}
