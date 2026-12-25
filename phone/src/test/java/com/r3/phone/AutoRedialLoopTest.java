package com.r3.phone;

import android.content.ComponentName;
import android.content.Context;
import android.telecom.PhoneAccountHandle;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Auto redial repeats at once, with no cap and no timer, and stops only when told to. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AutoRedialLoopTest {

    private Context app() {
        Context c = RuntimeEnvironment.getApplication();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.CALL_PHONE);
        return c;
    }

    @Test public void itKeepsGoingPastFiftyTries() {
        Context c = app();
        PhoneAccountHandle line = new PhoneAccountHandle(new ComponentName("com.android.phone", "TelecomService"), "sim-1");
        AutoRedial.start(c, "01002846010", line);
        for (int i = 0; i < 60; i++) AutoRedial.tick(c);
        assertTrue("no cap: still trying after 60 tries", AutoRedial.running(c));
        assertTrue("the counter kept counting", AutoRedial.attempt(c) >= 60);
        System.out.println("LOOP attempt=" + AutoRedial.attempt(c) + " running=" + AutoRedial.running(c));
        AutoRedial.stop(c);
    }

    @Test public void theNextTryHappensAtOnceWhenTheCallEnds() {
        Context c = app();
        AutoRedial.start(c, "01002846111", null);
        int before = AutoRedial.attempt(c);
        AutoRedial.next(c);
        org.robolectric.shadows.ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
        assertTrue("a new try fired without any waiting", AutoRedial.attempt(c) > before);
        System.out.println("NEXT before=" + before + " after=" + AutoRedial.attempt(c));
        AutoRedial.stop(c);
    }

    @Test public void stopEndsItForGood() {
        Context c = app();
        AutoRedial.start(c, "0100", null);
        AutoRedial.stop(c);
        assertFalse(AutoRedial.running(c));
        int n = AutoRedial.attempt(c);
        AutoRedial.next(c);
        org.robolectric.shadows.ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("nothing happens after Stop", n, AutoRedial.attempt(c));
    }
}
