package com.r3.phone;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** The ring-again rule belongs to each contact, and a second call from the same number is recognised. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CallRulesDefaultsTest {

    @Test public void everyContactStartsWithTheSwitchOffAndKeepsItsOwn() {
        Context c = RuntimeEnvironment.getApplication();
        assertFalse("a contact starts with the switch off", CallRules.ringAgain(c, "01002846010"));
        CallRules.setRingAgain(c, "01002846010", true);
        assertTrue(CallRules.ringAgain(c, "01002846010"));
        assertTrue("the same number in another format is the same contact", CallRules.ringAgain(c, "+201002846010"));
        assertFalse("another contact is not affected", CallRules.ringAgain(c, "01122334455"));
    }

    @Test public void asecondCallFromTheSameNumberInsideThreeMinutesIsAReply() {
        Context c = RuntimeEnvironment.getApplication();
        CallRules.noteMissed(c, "01002846010");
        assertTrue(CallRules.isRepeat(c, "01002846010"));
        assertTrue(CallRules.isRepeat(c, "+201002846010"));
        assertFalse(CallRules.isRepeat(c, "01122334455"));
        CallRules.clearMissed(c, "01002846010");
        assertFalse("the miss still counts after the call came through", CallRules.isRepeat(c, "01002846010"));
    }
}
