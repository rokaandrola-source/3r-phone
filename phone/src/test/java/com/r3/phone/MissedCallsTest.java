package com.r3.phone;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotification;
import org.robolectric.shadows.ShadowNotificationManager;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

/** The missed-call entry: none, one, or several, and it goes away when the log is opened. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class MissedCallsTest {

    private Context app;

    @Before public void prep() throws Exception {
        app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en").putInt("theme", 0).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        app.getSharedPreferences("missedShade", 0).edit().clear().apply();
        MissedCalls.forget();
        new File(app.getFilesDir(), "wall.jpg").delete();
        app.getSharedPreferences("p", 0).edit().putInt("wall", 0).apply();
        com.r3.common.G.invalidateWall();
        com.r3.common.Loc.setMode(app, "en");
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.WRITE_CONTACTS);
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}};
        FakeContacts.FIRST = null;
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
    }

    private ShadowNotificationManager nm() {
        return shadowOf((NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE));
    }

    private Notification only() {
        assertEquals("expected exactly one entry in the shade", 1, nm().size());
        return nm().getAllNotifications().get(0);
    }

    @Test public void nothingWaitingMeansNoEntry() {
        MissedCalls.clear(app);
        assertEquals(0, nm().size());
        assertEquals(0, MissedCalls.waiting(app));
    }

    @Test public void oneCallShowsNameNumberAndTime() {
        MissedCalls.post(app, "01000000001", System.currentTimeMillis());
        Notification n = only();
        ShadowNotification sn = shadowOf(n);
        assertEquals(1, n.number);
        assertEquals("Mama", String.valueOf(sn.getContentTitle()));
        assertTrue("the line does not say it was a missed call", String.valueOf(sn.getContentText()).contains("Missed call"));
        assertTrue("the number is not on the line", String.valueOf(sn.getContentText()).contains("01000000001"));
        assertEquals("the small icon is not the dedicated red one", R.drawable.ic_stat_missed, n.icon);
        assertTrue("the small icon is the launcher icon", n.icon != R.mipmap.ic_launcher
                && n.icon != R.mipmap.ic_launcher_1 && n.icon != R.mipmap.ic_launcher_2
                && n.icon != R.mipmap.ic_launcher_3);
        assertEquals("the notification colour is not the app red", 0xFFFF453A, n.color);
        assertTrue("the notification is not a missed call", Notification.CATEGORY_MISSED_CALL.equals(n.category));
        assertEquals(1, MissedCalls.waiting(app));
    }

    @Test public void strangerShowsTheNumberItself() {
        MissedCalls.post(app, "01099999999", System.currentTimeMillis());
        ShadowNotification sn = shadowOf(only());
        assertEquals("01099999999", String.valueOf(sn.getContentTitle()));
    }

    @Test public void threeCallsCountOnTheBadge() {
        long now = System.currentTimeMillis();
        MissedCalls.post(app, "01000000001", now - 120_000L);
        MissedCalls.post(app, "01099999999", now - 60_000L);
        MissedCalls.post(app, "01011112222", now);
        Notification n = only();                      // one entry, three calls waiting
        ShadowNotification sn = shadowOf(n);
        assertEquals(3, n.number);
        assertEquals(3, MissedCalls.waiting(app));

        String[] l = MissedCalls.lines(app, java.util.Arrays.asList(
                new String[]{"01000000001", String.valueOf(now - 120_000L), "a"},
                new String[]{"01099999999", String.valueOf(now - 60_000L), "b"},
                new String[]{"01011112222", String.valueOf(now), "c"}));
        assertEquals(3, l.length);
        assertTrue("the newest call is not in the list", l[2].contains("01011112222"));
        assertTrue("a saved name is not used", l[0].contains("Mama"));
    }

    @Test public void callingBackClearsOnlyThatNumber() {
        long now = System.currentTimeMillis();
        MissedCalls.post(app, "01000000001", now - 60_000L);
        MissedCalls.post(app, "01099999999", now);
        assertEquals(2, MissedCalls.waiting(app));
        MissedCalls.clearFor(app, "01099999999");
        assertEquals(1, MissedCalls.waiting(app));
        assertEquals(1, only().number);
        assertEquals("Mama", String.valueOf(shadowOf(only()).getContentTitle()));
    }

    @Test public void openingTheLogTakesItAway() {
        MissedCalls.post(app, "01099999999", System.currentTimeMillis());
        assertEquals(1, nm().size());
        MissedCalls.clear(app);
        assertEquals(0, nm().size());
        assertEquals(0, MissedCalls.waiting(app));
    }

    @Test public void tappingTheEntryClearsAndOpensTheApp() {
        MissedCalls.post(app, "01099999999", System.currentTimeMillis());
        new MissedCalls().onReceive(app, new Intent(MissedCalls.ACTION_CLEAR).setClass(app, MissedCalls.class));
        assertEquals(0, nm().size());
        assertEquals(0, MissedCalls.waiting(app));
        Intent next = shadowOf((android.app.Application) app).getNextStartedActivity();
        assertNotNull("tapping the entry did not open the app", next);
        assertEquals(DialerActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test public void aRepeatedPostForTheSameCallIsOneLine() {
        long when = System.currentTimeMillis();
        MissedCalls.post(app, "01099999999", when);
        MissedCalls.post(app, "01099999999", when + 2_000L);
        assertEquals(1, MissedCalls.waiting(app));
        assertEquals(1, only().number);
    }

    @Test public void yesterdaysCallIsNotInTodaysNotice() {
        long now = System.currentTimeMillis();
        MissedCalls.post(app, "01000000001", MissedCalls.todayStart() - 3 * 60 * 60_000L);  // last night
        MissedCalls.post(app, "01099999999", now);                                          // today
        assertEquals("yesterday's call is counted today", 1, MissedCalls.waiting(app));
        assertEquals(1, only().number);
        assertEquals("01099999999", String.valueOf(shadowOf(only()).getContentTitle()));
    }

    @Test public void anEntryFromYesterdayIsDroppedWhenTheListIsRead() {
        long lastNight = MissedCalls.todayStart() - 2 * 60 * 60_000L;
        app.getSharedPreferences("missedShade", 0).edit()
                .putString("list", "01000000001\t" + lastNight + "\told|" + lastNight).apply();
        assertEquals("a stale entry survived", 0, MissedCalls.waiting(app));
        MissedCalls.post(app, "01099999999", System.currentTimeMillis());
        assertEquals(1, MissedCalls.waiting(app));
        assertEquals(1, only().number);
    }
}
