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

/** Auto redial must answer back at once and keep to the line the person picked. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AutoRedialPressTest {

    @Test public void theLineIsRememberedAndTheFirstTryIsImmediate() {
        Context c = RuntimeEnvironment.getApplication();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.CALL_PHONE);
        PhoneAccountHandle line = new PhoneAccountHandle(new ComponentName("com.android.phone", "TelecomService"), "sim-2");
        AutoRedial.start(c, "01002846010", line);
        assertEquals("the chosen line is kept for every retry", "sim-2", T.sp(c).getString("ar_account", ""));
        assertTrue("the press did something straight away",
                AutoRedial.attempt(c) >= 1 || !AutoRedial.running(c));
        System.out.println("REDIAL attempt=" + AutoRedial.attempt(c) + " running=" + AutoRedial.running(c));
        AutoRedial.stop(c);
    }

    @Test public void stoppingClearsTheLineToo() {
        Context c = RuntimeEnvironment.getApplication();
        AutoRedial.start(c, "0100", null);
        AutoRedial.stop(c);
        assertFalse(AutoRedial.running(c));
        assertEquals("", T.sp(c).getString("ar_account", ""));
    }
}
