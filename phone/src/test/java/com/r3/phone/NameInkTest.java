package com.r3.phone;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** The caller's name has to be readable on the light calm page, not white on white. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class NameInkTest {

    private Context theme(int t) {
        Context c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("phone", 0).edit().putInt("theme", t).apply();
        return c;
    }

    @Test public void calmNameIsDarkInkNotWhite() {
        int ink = DialerActivity.nameInk(theme(3), false);
        assertNotEquals(0xFFFFFFFF, ink);
        int r = (ink >> 16) & 255, g = (ink >> 8) & 255, b = ink & 255;
        assertTrue("calm name ink must be dark, was " + Integer.toHexString(ink), r < 90 && g < 90 && b < 90);
    }

    @Test public void darkThemesKeepWhite() {
        for (int t : new int[]{0, 1, 2}) {
            assertEquals(0xFFFFFFFF, DialerActivity.nameInk(theme(t), false));
        }
    }

    @Test public void missedRedReadsOnTheLightPage() {
        int calm = DialerActivity.nameInk(theme(3), true);
        int dark = DialerActivity.nameInk(theme(0), true);
        assertNotEquals(calm, dark);
        int r = (calm >> 16) & 255, g = (calm >> 8) & 255, b = calm & 255;
        assertTrue("calm missed red must be deep enough on white", g < 120 && b < 120 && r > 120);
    }
}
