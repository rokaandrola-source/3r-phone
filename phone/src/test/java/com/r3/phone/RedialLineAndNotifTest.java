package com.r3.phone;

import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.SharedPreferences;
import android.telecom.PhoneAccountHandle;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

/**
 * The two things that were wrong on the phone: a redial that asked for a line on every try, and a
 * notification that could stay behind after the loop had ended.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RedialLineAndNotifTest {

    private Application app() {
        Application a = RuntimeEnvironment.getApplication();
        shadowOf(a).grantPermissions(android.Manifest.permission.CALL_PHONE);
        return a;
    }
    private SharedPreferences sp() { return T.sp(app()); }

    /** The line a call ran on is kept, and found back by the loop that has to continue on it. */
    @Test public void theLineOfTheCallIsRemembered() {
        PhoneAccountHandle line = new PhoneAccountHandle(
                new android.content.ComponentName("com.android.phone", "TelecomService"), "SIM2");
        android.telecom.TelecomManager tm = app().getSystemService(android.telecom.TelecomManager.class);
        android.telecom.PhoneAccount acc = android.telecom.PhoneAccount.builder(line, "SIM 2").setCapabilities(
                android.telecom.PhoneAccount.CAPABILITY_CALL_PROVIDER).build();
        tm.registerPhoneAccount(acc);

        android.telecom.Call call = org.mockito.Mockito.mock(android.telecom.Call.class);
        android.telecom.Call.Details det = org.mockito.Mockito.mock(android.telecom.Call.Details.class);
        org.mockito.Mockito.when(call.getDetails()).thenReturn(det);
        org.mockito.Mockito.when(det.getAccountHandle()).thenReturn(line);

        Dial.remember(app(), call);
        assertEquals("SIM2", sp().getString("last_acc_id", ""));
        // Robolectric's TelecomManager lists no call-capable accounts, so the lookup back into a
        // PhoneAccountHandle can only be exercised on a phone; what is stored is checked here.
        assertEquals("com.android.phone/TelecomService".replace('/', '.'),
                sp().getString("last_acc_comp", "").replace('/', '.'));
    }

    @Test public void aNotificationFromAFinishedLoopIsCleared() {
        NotificationManager nm = app().getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("redial", "redial", NotificationManager.IMPORTANCE_LOW));
        nm.notify(79, new Notification.Builder(app(), "redial").setSmallIcon(android.R.drawable.stat_notify_sync).build());
        assertFalse("the notification is there to begin with", shadowOf(nm).getAllNotifications().isEmpty());
        AutoRedial.stop(app());          // the loop is not running: nothing of it may stay
        assertTrue("the notification goes with it", shadowOf(nm).getAllNotifications().isEmpty());
    }

    @Test public void stopFromTheNotificationEndsTheLoop() {
        AutoRedial.start(app(), "01000000000", new PhoneAccountHandle(
                new android.content.ComponentName("com.android.phone", "TelecomService"), "SIM1"));
        assertTrue(AutoRedial.running(app()));
        new AutoRedialReceiver().onReceive(app(), new android.content.Intent("com.r3.phone.REDIAL_STOP"));
        assertFalse(AutoRedial.running(app()));
        assertEquals("", sp().getString("ar_number", ""));
    }
}
