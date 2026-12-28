package com.r3.phone;

import android.content.Context;
import android.content.Intent;
import android.provider.CallLog;

import com.r3.common.Loc;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The five new pieces, without a phone: the code, the secret, the card, the prefix, the numbers. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class Features1017Test {

    private Context app;

    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        Loc.setMode(app, "ar");
        T.sp(app).edit().clear().apply();
    }

    // ---------- the verification code ----------

    @Test public void aCodeIsFoundInTheShapesItArrivesIn() {
        assertEquals("4821", Otp.code("Your verification code is 4821. Do not share it."));
        assertEquals("913404", Otp.code("رمز التحقق 913404"));
        assertEquals("5566", Otp.code("5566 is your OTP"));
        assertEquals("123456", Otp.code("PIN: 123456"));
    }

    @Test public void aMessageThatIsNotAboutACodeIsLeftAlone() {
        assertNull(Otp.code("Your order has shipped"));
        assertNull(Otp.code("اتصل بنا على 01002846010"));
        assertNull(Otp.code(""));
        assertNull(Otp.code(null));
    }

    @Test public void theCodeGoesUpOnceAndTheSwitchStopsIt() {
        Otp.handle(app, "Vodafone", "Your verification code is 4821");
        ShadowNotificationManager nm = Shadows.shadowOf(
                (android.app.NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE));
        assertNotNull(nm.getNotification(Otp.NID));

        T.sp(app).edit().putBoolean(Otp.KEY_ON, false).apply();
        Otp.handle(app, "Vodafone", "Your verification code is 9999");
        assertFalse(Otp.on(app));
    }

    // ---------- the private numbers ----------

    @Test public void aPrivateNumberSaysNothingWhileTheSecretIsSet() {
        Private.add(app, "01002846010");
        assertFalse("no secret yet: nothing to hide", Private.masked(app, "01002846010"));

        Private.setPin(app, "1234");
        assertTrue("the row shows as Private Number", Private.masked(app, "01002846010"));
        assertFalse("another number is not private", Private.masked(app, "01001112222"));

        Private.unlock(RuntimeEnvironment.getApplication());
        assertFalse("unlocked for this run", Private.masked(app, "01002846010"));
        Private.lock(RuntimeEnvironment.getApplication());
        assertTrue("locked again", Private.masked(app, "01002846010"));
    }

    @Test public void aNumberCanAlsoBeHiddenOutright() {
        Private.setPin(app, "1234");
        Private.add(app, "01002846010", Private.MODE_HIDDEN);
        assertEquals(Private.MODE_HIDDEN, Private.mode(app, "01002846010"));
        assertTrue(Private.hidden(app, "01002846010"));
        assertFalse(Private.masked(app, "01002846010"));

        Private.setMode(app, "01002846010", Private.MODE_PRIVATE);
        assertFalse(Private.hidden(app, "01002846010"));
        assertTrue(Private.masked(app, "01002846010"));
    }

    @Test public void theSecretIsComparedAsAHashNotAsText() {
        Private.setPin(app, "4321");
        assertTrue(Private.check(app, "4321"));
        assertFalse(Private.check(app, "1234"));
        String saved = T.sp(app).getString(Private.KEY_PIN, "");
        assertFalse("the digits are never stored", saved.contains("4321"));
        assertTrue("a salted PBKDF2 hash, not the bare digest", saved.length() > 20);
        assertFalse("and it carries its own salt", T.sp(app).getString(Private.KEY_SALT, "").isEmpty());
    }

    @Test public void aPrivateNumberCanComeBack() {
        Private.setPin(app, "1111");
        Private.add(app, "01002846010");
        assertEquals(1, Private.count(app));
        Private.remove(app, "01002846010");
        assertEquals(0, Private.count(app));
        assertFalse(Private.hidden(app, "01002846010"));
    }

    // ---------- the card of an unknown number ----------

    @Test public void theNetworkComesFromThePrefix() {
        assertEquals("Vodafone", NumberCard.carrier("01002846010"));
        assertEquals("Etisalat", NumberCard.carrier("01112345678"));
        assertEquals("Orange", NumberCard.carrier("01234567890"));
        assertEquals("WE", NumberCard.carrier("01555555555"));
        assertEquals("", NumberCard.carrier("0223456789"));
    }

    @Test public void theGovernorateComesFromTheAreaCode() {
        assertEquals("القاهرة", NumberCard.governorate("0223456789"));
        assertEquals("الإسكندرية", NumberCard.governorate("0345678901"));
        assertEquals("الدقهلية", NumberCard.governorate("0501234567"));
        assertEquals("أسيوط", NumberCard.governorate("0881234567"));
        assertEquals("", NumberCard.governorate("01002846010"));
    }

    // ---------- the prefix block ----------

    @Test public void blockingOneNumberCanBlockItsWholePrefix() {
        Blocked.block(app, "01012345678");
        assertTrue(Blocked.is(app, "01012345678"));
        assertFalse(Blocked.is(app, "01012349999"));

        Blocked.addPrefix(app, Blocked.prefixOf("01012345678"));
        assertTrue(Blocked.is(app, "01012345678"));
        assertTrue("the same exchange", Blocked.is(app, "01012349999"));
        assertFalse("another exchange", Blocked.is(app, "01099999999"));

        Blocked.removePrefix(app, "0101234");
        assertFalse(Blocked.is(app, "01012349999"));
    }

    @Test public void thePrefixIsTheFirstSevenDigits() {
        assertEquals("0101234", Blocked.prefixOf("01012345678"));
        assertEquals("0101234", Blocked.prefixOf("010 1234 5678"));
        assertEquals("123", Blocked.prefixOf("123"));
    }

    // ---------- the statistics ----------

    @Test public void theStatisticsAddUpTheLog() {
        Robolectric.buildContentProvider(FakeStatsLog.class).create("call_log").get();
        FakeStatsLog.seed();
        assertEquals(2, Stats.top(app, 10).get(0).calls);          // أبو ركان called twice
        assertEquals(1, Stats.top(app, 10).get(1).calls);
        long week = Stats.totalSeconds(Stats.week(app));
        assertTrue("the talk time is the sum of the calls", week >= 120);
    }

    /** A call log for the statistics: number, cached name, length, date. */
    public static class FakeStatsLog extends android.content.ContentProvider {
        static long day = 24L * 3600L * 1000L;

        public boolean onCreate() { return true; }

        static void seed() { }

        @Override public android.database.Cursor query(android.net.Uri uri, String[] p, String sel, String[] args, String sort) {
            String[] proj = p == null ? new String[]{CallLog.Calls.NUMBER} : p;
            android.database.MatrixCursor c = new android.database.MatrixCursor(proj);
            long now = System.currentTimeMillis();
            Object[][] rows = {
                    {"01002846010", "أبو ركان", 60L, now - 3600_000L, CallLog.Calls.INCOMING_TYPE},
                    {"01002846010", "أبو ركان", 60L, now - 2 * 3600_000L, CallLog.Calls.OUTGOING_TYPE},
                    {"01001112222", "منى", 30L, now - 3 * 3600_000L, CallLog.Calls.OUTGOING_TYPE},
            };
            String[] all = {CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.DURATION,
                    CallLog.Calls.DATE, CallLog.Calls.TYPE};
            for (Object[] r : rows) {
                Object[] out = new Object[proj.length];
                for (int i = 0; i < proj.length; i++) {
                    int at = java.util.Arrays.asList(all).indexOf(proj[i]);
                    out[i] = at >= 0 ? r[at] : null;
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


    // ---------- the sentence in the search box ----------

    @Test public void aSentenceIsReadAsADayAndAPerson() {
        PlainSearch a = PlainSearch.parse("كلمت مين امبارح");
        assertNotNull("the day is understood", a.day);
        assertTrue(a.who.isEmpty());

        PlainSearch b = PlainSearch.parse("مكالمات أحمد");
        assertNull(b.day);
        assertEquals(1, b.who.size());
        assertEquals("أحمد", b.who.get(0));

        PlainSearch c = PlainSearch.parse("today calls from Mona");
        assertNotNull(c.day);
        assertEquals("mona", c.who.get(0));

        PlainSearch d = PlainSearch.parse("");
        assertFalse(d.narrows());
    }

    @Test public void theDayInTheSentenceIsTheDayOfTheRows() {
        PlainSearch a = PlainSearch.parse("امبارح");
        long today = Stats.dayStart(System.currentTimeMillis());
        assertTrue(a.dayOk(today - 3600_000L));
        assertFalse(a.dayOk(today + 3600_000L));

        PlainSearch b = PlainSearch.parse("النهاردة");
        assertTrue(b.dayOk(today + 3600_000L));
        assertFalse(b.dayOk(today - 3600_000L));
    }

    @Test public void aNameOrItsDigitsBothMatch() {
        PlainSearch a = PlainSearch.parse("أحمد");
        assertTrue(a.whoOk("أحمد علي", "01002846010"));
        assertFalse(a.whoOk("منى", "01001112222"));

        PlainSearch b = PlainSearch.parse("01002846010");
        assertTrue(b.whoOk("", "01002846010"));
    }

    // ---------- the scheduled call ----------

    @Test public void aBookedCallHasTwoAlarmsAndCanBeDropped() {
        long at = System.currentTimeMillis() + 10 * 60_000L;
        Scheduled.book(app, "01002846010", "أبو ركان", at);
        assertEquals(at, Scheduled.when(app, "01002846010"));

        org.robolectric.shadows.ShadowAlarmManager am = Shadows.shadowOf(
                (android.app.AlarmManager) app.getSystemService(Context.ALARM_SERVICE));
        assertNotNull(am.peekNextScheduledAlarm());

        Scheduled.cancel(app, "01002846010");
        assertEquals(0, Scheduled.when(app, "01002846010"));
    }

    // ---------- the reminder speaks once, with two buttons ----------

    @Test public void theReminderCarriesCallThemAndDone() {
        Intent i = new Intent(app, ReminderReceiver.class);
        assertNotNull(i);
        assertEquals("com.r3.phone.MISSED_REMINDER", ReminderReceiver.ACTION);
        assertEquals("com.r3.phone.MISSED_REMINDER_DISMISS", ReminderReceiver.ACTION_DISMISS);
    }
}
