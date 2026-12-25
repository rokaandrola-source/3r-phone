package com.r3.phone;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The redial press has to be dealt with before the screen closes, and the line chooser only when it is needed. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RedialPressTest {

    @Test public void chooserOnlyWhenTwoLinesAndTheSettingIsOn() {
        assertTrue(Dial.needsChoice(true, 2));
        assertFalse("one line never needs a chooser", Dial.needsChoice(true, 1));
        assertFalse("the setting off means no chooser", Dial.needsChoice(false, 2));
    }

    @Test public void followUpRunsExactlyOnce() {
        AtomicInteger n = new AtomicInteger();
        Runnable once = Dial.once(n::incrementAndGet);
        once.run();
        once.run();
        assertEquals("the screen must not be finished twice", 1, n.get());
    }

    @Test public void pressingRedialPlacesTheCallBeforeTheScreenCloses() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putBoolean("askSim", true).apply();
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.CALL_PHONE);
        AtomicInteger done = new AtomicInteger();
        // no call-capable accounts registered: the press places the call and reports back at once
        Dial.call(a, "01002846010", done::incrementAndGet);
        assertEquals("the press went through", 1, done.get());
        assertFalse("no chooser was left hanging", Dial.chooserShowing());
    }
}
