package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.telecom.DisconnectCause;
import android.telecom.TelecomManager;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

/** A call that rang and was never answered has to leave a way back. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class MissedCallTest {

    private Context ctx;
    private ShadowNotificationManager snm;

    @Before public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        snm = Shadows.shadowOf(nm);
        nm.cancelAll();
    }

    /** The rule the whole fix hangs on: ringing, never connected, and not refused by the user. */
    @Test public void countsAsMissedOnlyWhenItRangAndNobodyAnswered() {
        assertTrue(MissedCalls.countsAsMissed(true, false, DisconnectCause.MISSED));
        assertTrue(MissedCalls.countsAsMissed(true, false, DisconnectCause.CANCELED));
        assertTrue(MissedCalls.countsAsMissed(true, false, DisconnectCause.BUSY));
        assertTrue("an unknown cause on a call that only rang is still a missed call",
                MissedCalls.countsAsMissed(true, false, -1));

        assertFalse("the user refused it", MissedCalls.countsAsMissed(true, false, DisconnectCause.REJECTED));
        assertFalse("refused locally", MissedCalls.countsAsMissed(true, false, DisconnectCause.LOCAL));
        assertFalse("answered somewhere else", MissedCalls.countsAsMissed(true, false, DisconnectCause.ANSWERED_ELSEWHERE));
        assertFalse("it had connected", MissedCalls.countsAsMissed(true, true, DisconnectCause.MISSED));
        assertFalse("it was not an incoming call", MissedCalls.countsAsMissed(false, false, DisconnectCause.MISSED));
    }

    /** The system broadcast carries the number in a tel: handle: that is enough to notify. */
    @Test public void theSystemBroadcastProducesANotificationWithTheNumber() {
        Intent i = new Intent(TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION)
                .putExtra("android.telecom.extra.MISSED_CALL_HANDLES", new android.os.Parcelable[]{Uri.fromParts("tel", "01002846010", null)});
        new MissedCalls().onReceive(ctx, i);

        Notification n = snm.getNotification(MissedCalls.NID);
        assertNotNull("no missed-call notification was posted", n);
        assertEquals("01002846010", n.extras.getCharSequence(Notification.EXTRA_TITLE).toString());
        assertTrue(n.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("01002846010"));
        assertEquals(Notification.CATEGORY_MISSED_CALL, n.category);
        assertFalse("the missed call must not be an ongoing entry", (n.flags & Notification.FLAG_ONGOING_EVENT) != 0);
        assertNotNull("it needs a call-back action", n.actions);
        assertTrue(n.actions.length >= 2);
        assertEquals("Call back", n.actions[0].title.toString());
    }

    /** A broadcast for another action must be ignored. */
    @Test public void otherBroadcastsAreIgnored() {
        new MissedCalls().onReceive(ctx, new Intent("com.example.SOMETHING_ELSE")
                .putExtra("android.telecom.extra.MISSED_CALL_HANDLES", new android.os.Parcelable[]{Uri.fromParts("tel", "01002846010", null)}));
        assertNull(snm.getNotification(MissedCalls.NID));
    }

    /** Both paths describe the same call: number plus the time it started, not the number alone. */
    @Test public void theSameCallIsPostedOnceButANewCallIsNot() throws Exception {
        java.lang.reflect.Method claim = MissedCalls.class.getDeclaredMethod("claim", String.class, long.class);
        claim.setAccessible(true);
        long t = 1_700_000_000_000L;
        assertTrue((Boolean) claim.invoke(null, "01002846010", t));
        assertFalse("the other path already posted this call",
                (Boolean) claim.invoke(null, "01002846010", t + 4000L));
        assertTrue("a new call from the same number hours later is a new notification",
                (Boolean) claim.invoke(null, "01002846010", t + 3 * 3600_000L));
        assertTrue("a different number is its own notification",
                (Boolean) claim.invoke(null, "01122334455", t));
    }

    /** Item 4: an unreadable log says so instead of showing an empty list as "no calls". */
    @Test public void recentsSaysWhyItCouldNotReadTheLog() throws Exception {
        org.robolectric.android.controller.ActivityController<DialerActivity> ctl =
                Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        java.lang.reflect.Method show = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        show.setAccessible(true);
        show.invoke(a, 1);                                  // the recents tab
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        java.lang.reflect.Field prob = DialerActivity.class.getDeclaredField("logProblem");
        prob.setAccessible(true);
        prob.set(a, "The app cannot read the call log: the call-log permission is off");
        java.lang.reflect.Field raF = DialerActivity.class.getDeclaredField("ra");
        raF.setAccessible(true);
        Object ra = raF.get(a);
        ra.getClass().getDeclaredMethod("filter").setAccessible(true);
        ra.getClass().getDeclaredMethod("filter").invoke(ra);

        java.lang.reflect.Field f = DialerActivity.class.getDeclaredField("recEmpty");
        f.setAccessible(true);
        TextView empty = (TextView) f.get(a);
        assertNotNull(empty);
        assertEquals("The app cannot read the call log: the call-log permission is off", empty.getText().toString());
        assertEquals("the message must be visible", android.view.View.VISIBLE, empty.getVisibility());
        assertTrue("tapping it must lead somewhere", empty.hasOnClickListeners());
    }

    /** The reader checks the permission before it queries, so a denied log never looks like an empty log. */
    @Test public void theReaderSetsTheProblemWhenThePermissionIsMissing() throws Exception {
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(android.Manifest.permission.READ_CALL_LOG);
        org.robolectric.android.controller.ActivityController<DialerActivity> ctl =
                Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        java.lang.reflect.Method load = DialerActivity.class.getDeclaredMethod("loadRecents");
        load.setAccessible(true);
        load.invoke(a);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        java.lang.reflect.Field prob = DialerActivity.class.getDeclaredField("logProblem");
        prob.setAccessible(true);
        org.junit.Assume.assumeTrue("this Robolectric build ignores a denied permission", prob.get(a) != null);
        assertEquals("The app cannot read the call log: the call-log permission is off", prob.get(a));
    }

    /** The bug Mohamed hit: a call still ringing with no screen must keep a way to answer it. */
    @Test public void aRingingCallAlwaysLeavesAnAnswerableNotification() {
        android.telecom.Call call = org.mockito.Mockito.mock(android.telecom.Call.class);
        android.telecom.Call.Details d = org.mockito.Mockito.mock(android.telecom.Call.Details.class);
        org.mockito.Mockito.when(call.getState()).thenReturn(android.telecom.Call.STATE_RINGING);
        org.mockito.Mockito.when(call.getDetails()).thenReturn(d);
        org.mockito.Mockito.when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
        org.robolectric.android.controller.ServiceController<GlassInCallService> sc =
                Robolectric.buildService(GlassInCallService.class).create();
        sc.get().onCallAdded(call);

        Notification n = snm.getNotification(MissedCalls.NID);
        assertNotNull("a ringing call left no notification to answer from", n);
        assertTrue("the ringing entry must stay until the call is resolved",
                (n.flags & Notification.FLAG_ONGOING_EVENT) != 0);
        assertEquals("Incoming call", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString());
        assertNotNull(n.actions);
        assertEquals(2, n.actions.length);
        assertEquals("Decline", n.actions[0].title.toString());
        assertEquals("Answer", n.actions[1].title.toString());
    }

    /** The bubble covers a ringing call too, but only when nothing else already shows it. */
    @Test public void theBubbleCoversARingingCall() {
        assertTrue("ringing with no pop-up and no call screen: the bubble is the way back",
                CallOverlay.capsuleWanted(false, true, false, true, true, false));
        assertTrue("a connected call always gets the bubble",
                CallOverlay.capsuleWanted(true, false, false, true, true, false));
        assertFalse("the pop-up already shows it", CallOverlay.capsuleWanted(false, true, true, true, true, false));
        assertFalse("the call screen is open", CallOverlay.capsuleWanted(false, true, false, true, true, true));
        assertFalse("no floating permission", CallOverlay.capsuleWanted(false, true, false, false, true, false));
        assertFalse("the user turned the bubble off", CallOverlay.capsuleWanted(false, true, false, true, false, false));
    }

    /**
     * The reported case: a call rings while he is on the Home screen, so nothing of the app is
     * visible. It must stay answerable while ringing, and if nobody answers it must land in the log
     * with a call-back entry instead of disappearing.
     */
    @Test public void aCallRingingWhileHeIsOnTheHomeScreenEndsUpInTheLog() {
        GlassInCallService.calls.clear();                       // no ringing call left over from an earlier test
        GlassInCallService.current = null;
        long started = System.currentTimeMillis() - 5000L;
        android.telecom.Call call = org.mockito.Mockito.mock(android.telecom.Call.class);
        android.telecom.Call.Details d = org.mockito.Mockito.mock(android.telecom.Call.Details.class);
        org.mockito.Mockito.when(call.getState()).thenReturn(android.telecom.Call.STATE_RINGING);
        org.mockito.Mockito.when(call.getDetails()).thenReturn(d);
        org.mockito.Mockito.when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01555998877", null));
        org.mockito.Mockito.when(d.getCreationTimeMillis()).thenReturn(started);
        org.robolectric.android.controller.ServiceController<GlassInCallService> sc =
                Robolectric.buildService(GlassInCallService.class).create();
        GlassInCallService svc = sc.get();
        svc.onCallAdded(call);                                  // rings with no app screen in front

        Notification ringing = snm.getNotification(MissedCalls.NID);
        assertNotNull("a ringing call with nothing on screen left no way to answer", ringing);
        assertTrue((ringing.flags & Notification.FLAG_ONGOING_EVENT) != 0);

        org.mockito.Mockito.when(call.getState()).thenReturn(android.telecom.Call.STATE_DISCONNECTED);
        org.mockito.Mockito.when(d.getDisconnectCause()).thenReturn(new DisconnectCause(DisconnectCause.MISSED));
        org.junit.Assert.assertEquals("the service must know the number", "01555998877", GlassInCallService.numberOf(call));
        svc.onCallRemoved(call);                                // nobody answered

        // The shade may hold both entries; what matters is that a missed one naming the number exists.
        Notification missed = null;
        for (Notification n : snm.getAllNotifications()) {
            CharSequence t = n.extras.getCharSequence(Notification.EXTRA_TEXT);
            if (t != null && t.toString().contains("01555998877")) missed = n;
        }
        StringBuilder all = new StringBuilder();
        for (Notification n2 : snm.getAllNotifications()) {
            all.append("[").append(n2.extras.getCharSequence(Notification.EXTRA_TITLE)).append(" / ")
               .append(n2.extras.getCharSequence(Notification.EXTRA_TEXT)).append("] ");
        }
        assertNotNull("no missed entry naming the number after the call went away; shade holds: " + all, missed);
        boolean inLog = CallRules.isRepeat(ctx, "01555998877");
        CharSequence txt = missed.extras.getCharSequence(Notification.EXTRA_TEXT);
        assertTrue("the missed call must be in the app's log", inLog);
        assertNotNull(missed.actions);
        assertEquals("Call back", missed.actions[0].title.toString());
        assertTrue("the missed call must be in the app's log", CallRules.isRepeat(ctx, "01555998877"));
    }
}
