package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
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
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowNotificationManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The missed-call reminder: fifteen minutes unless changed, silent once the call is returned. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReminderTest {

    /** A call log the reminder can be asked about: only the rows the query asks for come back. */
    public static class FakeLog extends ContentProvider {
        static long[][] rows = new long[0][0];      // {type, date}
        static String number = "";

        public boolean onCreate() { return true; }

        @Override public Cursor query(Uri uri, String[] p, String selection, String[] args, String sort) {
            MatrixCursor c = new MatrixCursor(new String[]{CallLog.Calls.TYPE});
            String wantNumber = args != null && args.length > 0 ? args[0] : number;
            long after = args != null && args.length > 1 ? Long.parseLong(args[1]) : 0;
            if (wantNumber != null && wantNumber.equals(number)) {
                for (long[] r : rows) if (r[1] > after) c.addRow(new Object[]{(int) r[0]});
            }
            return c;
        }

        @Override public Cursor query(Uri u, String[] p, android.os.Bundle b, android.os.CancellationSignal s) {
            return query(u, p, (String) null, null, (String) null);
        }

        @Override public String getType(Uri uri) { return null; }
        @Override public Uri insert(Uri uri, ContentValues v) { return uri; }
        @Override public int delete(Uri uri, String s, String[] a) { return 0; }
        @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
    }

    private Context app;

    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        Loc.setMode(app, "ar");
        Robolectric.buildContentProvider(FakeLog.class).create("call_log").get();
        FakeLog.rows = new long[0][0];
        FakeLog.number = "";
    }

    @Test public void fifteenMinutesAndOnUnlessChanged() {
        assertTrue(Reminder.on(app));
        assertEquals(15, Reminder.minutes(app));
        Reminder.setMinutes(app, 30);
        assertEquals(30, Reminder.minutes(app));
    }

    @Test public void theSwitchOffSetsNoAlarmAtAll() {
        T.sp(app).edit().putBoolean(Reminder.KEY_ON, false).apply();
        Reminder.schedule(app, "01002846010", System.currentTimeMillis());
        ShadowAlarmManager am = Shadows.shadowOf((android.app.AlarmManager) app.getSystemService(Context.ALARM_SERVICE));
        assertNull(am.peekNextScheduledAlarm());
    }

    @Test public void theAlarmIsTheWaitThePersonChose() {
        long now = System.currentTimeMillis();
        Reminder.setMinutes(app, 30);
        Reminder.schedule(app, "01002846010", now);
        ShadowAlarmManager am = Shadows.shadowOf((android.app.AlarmManager) app.getSystemService(Context.ALARM_SERVICE));
        ShadowAlarmManager.ScheduledAlarm a = am.peekNextScheduledAlarm();
        assertNotNull(a);
        assertEquals(now + 30 * 60_000L, a.triggerAtTime);
    }

    @Test public void anUnansweredCallComesBackAsANudge() {
        FakeLog.number = "01002846010";
        FakeLog.rows = new long[][]{{CallLog.Calls.MISSED_TYPE, System.currentTimeMillis() - 60_000L}};
        Intent i = new Intent(app, ReminderReceiver.class)
                .putExtra("number", "01002846010")
                .putExtra("from", System.currentTimeMillis() - 16 * 60_000L);
        Reminder.fire(app, i);
        ShadowNotificationManager nm = Shadows.shadowOf(
                (android.app.NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE));
        assertNotNull(nm.getNotification(Reminder.NID));
    }

    @Test public void callingBackSilencesTheNudge() {
        FakeLog.number = "01002846010";
        FakeLog.rows = new long[][]{
                {CallLog.Calls.MISSED_TYPE, System.currentTimeMillis() - 16 * 60_000L},
                {CallLog.Calls.OUTGOING_TYPE, System.currentTimeMillis() - 5 * 60_000L}};
        Intent i = new Intent(app, ReminderReceiver.class)
                .putExtra("number", "01002846010")
                .putExtra("from", System.currentTimeMillis() - 16 * 60_000L);
        Reminder.fire(app, i);
        ShadowNotificationManager nm = Shadows.shadowOf(
                (android.app.NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE));
        assertNull(nm.getNotification(Reminder.NID));
    }

    @Test public void turningItOffAfterTheCallStopsTheNudge() {
        FakeLog.number = "01002846010";
        FakeLog.rows = new long[][]{{CallLog.Calls.MISSED_TYPE, System.currentTimeMillis() - 60_000L}};
        Intent i = new Intent(app, ReminderReceiver.class)
                .putExtra("number", "01002846010")
                .putExtra("from", System.currentTimeMillis() - 16 * 60_000L);
        Reminder.schedule(app, "01002846010", System.currentTimeMillis());
        T.sp(app).edit().putBoolean(Reminder.KEY_ON, false).apply();
        Reminder.fire(app, i);
        ShadowNotificationManager nm = Shadows.shadowOf(
                (android.app.NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE));
        assertNull(nm.getNotification(Reminder.NID));
        assertFalse(Reminder.on(app));
    }
}
