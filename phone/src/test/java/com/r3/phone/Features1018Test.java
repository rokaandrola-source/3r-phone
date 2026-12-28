package com.r3.phone;

import android.content.Context;
import android.provider.CallLog;

import com.r3.common.Loc;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The pieces of 1.0.18 that can be checked without a phone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class Features1018Test {

    private Context app;

    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        Loc.setMode(app, "ar");
        T.sp(app).edit().clear().apply();
    }

    // ---------- the note after a call ----------

    @Test public void theSheetIsOffUntilTheSwitchIsTurnedOn() {
        assertFalse("a sheet must never surprise anyone", Notes.on(app));
        T.sp(app).edit().putBoolean(Notes.KEY_ON, true).apply();
        assertTrue(Notes.on(app));
    }

    @Test public void aNoteStaysOnTheNumber() {
        Notes.save(app, "01002846010", "  وعدته يبعت السعر  ");
        assertEquals("وعدته يبعت السعر", Notes.last(app, "01002846010"));
        assertTrue(Notes.lastAt(app, "01002846010") > 0);
        assertEquals("", Notes.last(app, "01099999999"));
    }

    @Test public void theNoteFollowsTheNumberNotItsSpelling() {
        Notes.save(app, "0100 284 6010", "كلمته عن العرض");
        assertEquals("كلمته عن العرض", Notes.last(app, "+201002846010"));
    }

    // ---------- keep in touch ----------

    @Test public void aPersonIsRememberedWithTheirInterval() {
        KeepInTouch.set(app, "01002846010", "أبو ركان", 2);
        assertEquals(1, KeepInTouch.numbers(app).size());
        assertEquals(2, KeepInTouch.days(app, "01002846010"));
        assertEquals("أبو ركان", KeepInTouch.name(app, "01002846010"));
        KeepInTouch.remove(app, "01002846010");
        assertEquals(0, KeepInTouch.numbers(app).size());
    }

    @Test public void someoneNeverCalledIsDue() {
        Robolectric.buildContentProvider(FakeLog.class).create("call_log").get();
        FakeLog.rows = new long[0][0];
        KeepInTouch.set(app, "01002846010", "أبو ركان", 1);
        assertEquals(1, KeepInTouch.due(app).size());
    }

    @Test public void aFreshCallIsNotDueYet() {
        Robolectric.buildContentProvider(FakeLog.class).create("call_log").get();
        long now = System.currentTimeMillis();
        FakeLog.rows = new long[][]{{now - 3600_000L}};      // called an hour ago
        KeepInTouch.set(app, "01002846010", "أبو ركان", 1);
        assertEquals("called an hour ago, so not due", 0, KeepInTouch.due(app).size());

        FakeLog.rows = new long[][]{{now - 3 * 24 * 3600_000L}};   // three days ago
        assertEquals("three days on a daily interval is due", 1, KeepInTouch.due(app).size());
    }

    @Test public void theIntervalIsWrittenInWords() {
        assertNotNull(KeepInTouch.intervalText(app, 1));
        assertTrue(KeepInTouch.intervalText(app, 7).length() > 0);
        assertTrue(KeepInTouch.intervalText(app, 5).contains("5"));
    }

    /** A call log with only the columns each question asks for. */
    public static class FakeLog extends android.content.ContentProvider {
        static long[][] rows = new long[0][0];

        public boolean onCreate() { return true; }

        @Override public android.database.Cursor query(android.net.Uri uri, String[] p, String sel, String[] args, String sort) {
            String[] proj = p == null ? new String[]{CallLog.Calls.NUMBER} : p;
            android.database.MatrixCursor c = new android.database.MatrixCursor(proj);
            long after = 0;
            if (sel != null && sel.contains(CallLog.Calls.DATE) && args != null && args.length > 0) {
                try { after = Long.parseLong(args[0]); } catch (Exception ignored) {}
            }
            for (long[] r : rows) {
                if (after > 0 && r[0] <= after) continue;
                Object[] out = new Object[proj.length];
                for (int i = 0; i < proj.length; i++) {
                    if (CallLog.Calls.DATE.equals(proj[i])) out[i] = r[0];
                    else if (CallLog.Calls.DURATION.equals(proj[i])) out[i] = r.length > 1 ? r[1] : 60L;
                    else if (CallLog.Calls.NUMBER.equals(proj[i])) out[i] = "01002846010";
                    else out[i] = null;
                }
                c.addRow(out);
            }
            return c;
        }

        @Override public android.database.Cursor query(android.net.Uri u, String[] p, android.os.Bundle b, android.os.CancellationSignal s) {
            return query(u, p, (String) null, null, (String) null);
        }

        @Override public String getType(android.net.Uri uri) { return null; }
        @Override public android.net.Uri insert(android.net.Uri uri, android.content.ContentValues v) { return uri; }
        @Override public int delete(android.net.Uri uri, String s, String[] a) { return 0; }
        @Override public int update(android.net.Uri uri, android.content.ContentValues v, String s, String[] a) { return 0; }
    }

    // ---------- the minutes of today ----------

    @Test public void theBadgeCountsTheMinutesOfTodayOnly() {
        Robolectric.buildContentProvider(FakeLog.class).create("call_log").get();
        long now = System.currentTimeMillis();
        FakeLog.rows = new long[][]{
                {now - 3600_000L, 600L},                       // today, ten minutes
                {now - 2 * 3600_000L, 300L},                   // today, five minutes
                {now - 3 * 24 * 3600_000L, 900L},              // three days ago, must not count
        };
        assertEquals(900L, Stats.todaySeconds(app));
    }

    // ---------- the five presses ----------

    @Test public void fourPressesDoNothingAndTheFifthSends() {
        Emergency.Counter c = new Emergency.Counter();
        long t = 1_000_000L;
        assertFalse(c.press(t));
        assertFalse(c.press(t + 200));
        assertFalse(c.press(t + 400));
        assertFalse(c.press(t + 600));
        assertTrue("the fifth press is the signal", c.press(t + 800));
    }

    @Test public void slowPressesAreNotABurst() {
        Emergency.Counter c = new Emergency.Counter();
        long t = 1_000_000L;
        assertFalse(c.press(t));
        assertFalse(c.press(t + 5000));      // too slow: the count starts again
        assertEquals(1, c.count());
    }

    @Test public void theMessageSaysWhatItIsAndCarriesThePlaceWhenThereIsOne() {
        String text = Emergency.text(app);
        assertTrue(text.contains("3R Phone"));
        assertEquals("no permission, no link", "", Emergency.mapLink(app));
    }

    @Test public void theEmergencySwitchIsOffAndHasNoOneUntilSet() {
        assertFalse(Emergency.on(app));
        assertEquals("", Emergency.number(app));
        Emergency.setTarget(app, "01002846010", "أبو ركان");
        assertEquals("01002846010", Emergency.number(app));
        assertEquals("أبو ركان", Emergency.name(app));
    }
}
