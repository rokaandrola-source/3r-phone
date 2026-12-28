package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The VIP mark: what it stores, and what a name comes back as. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class VipTest {

    @Test public void aMarkedNumberIsVipAndOthersAreNot() {
        Context c = RuntimeEnvironment.getApplication();
        T.sp(c).edit().clear().apply();
        assertFalse(Vip.has(c, "+201006962478"));
        Vip.set(c, "+201006962478", true);
        assertTrue(Vip.has(c, "+201006962478"));
        assertEquals(1, Vip.count(c));
        assertFalse(Vip.has(c, "+201111111111"));
        // the same number written another way is still the same person
        assertTrue(Vip.has(c, "0100 696 2478"));
    }

    @Test public void theMarkComesOffAgain() {
        Context c = RuntimeEnvironment.getApplication();
        T.sp(c).edit().clear().apply();
        Vip.set(c, "+201006962478", true);
        Vip.set(c, "+201111111111", true);
        assertEquals(2, Vip.count(c));
        Vip.set(c, "+201006962478", false);
        assertFalse(Vip.has(c, "+201006962478"));
        assertTrue(Vip.has(c, "+201111111111"));
    }

    @Test public void aPlainNumberKeepsItsName() {
        Context c = RuntimeEnvironment.getApplication();
        T.sp(c).edit().clear().apply();
        assertEquals("سارة", Vip.name(c, "سارة", "+201006962478", false).toString());
    }
}
