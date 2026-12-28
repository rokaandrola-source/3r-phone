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
        for (int t : new int[]{1, 2}) {
            assertEquals(0xFFFFFFFF, DialerActivity.nameInk(theme(t), false));
        }
    }

    @Test public void theGlassPageGetsDarkInkToo() {
        int ink = DialerActivity.nameInk(theme(0), false);
        int r = (ink >> 16) & 255, g = (ink >> 8) & 255, b = ink & 255;
        assertTrue("the glass page is light, so its names must be dark, was " + Integer.toHexString(ink),
                r < 90 && g < 90 && b < 90);
        assertEquals("and the dark looks keep their white", 0xFFFFFFFF, DialerActivity.nameInk(theme(1), false));
    }

    @Test public void missedRedReadsOnALightPage() {
        int calm = DialerActivity.nameInk(theme(3), true);
        int glass = DialerActivity.nameInk(theme(0), true);
        int dark = DialerActivity.nameInk(theme(2), true);
        // The glass page is a light wallpaper under translucent cards, so it needs the same deep red.
        assertEquals("glass and calm share the deep red", calm, glass);
        assertNotEquals("the dark page keeps the bright red", calm, dark);
        int r = (calm >> 16) & 255, g = (calm >> 8) & 255, b = calm & 255;
        assertTrue("the missed red must be deep enough on a light page", g < 120 && b < 120 && r > 120);
    }

    /** WCAG contrast of an ink over the light wallpaper he photographed (about #AEB4E0). */
    private static double contrastOver(int ink, int alpha, int bg) {
        int r = ((ink >> 16) & 255) * alpha / 255 + ((bg >> 16) & 255) * (255 - alpha) / 255;
        int g = ((ink >> 8) & 255) * alpha / 255 + ((bg >> 8) & 255) * (255 - alpha) / 255;
        int b = (ink & 255) * alpha / 255 + (bg & 255) * (255 - alpha) / 255;
        return (lum(bg) + 0.05) / (lum((r << 16) | (g << 8) | b) + 0.05);
    }

    private static double lum(int c) {
        double[] v = {((c >> 16) & 255) / 255.0, ((c >> 8) & 255) / 255.0, (c & 255) / 255.0};
        for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    @Test public void everyWordOnTheLightPageReachesFourAndAHalf() {
        Context c = theme(0);
        int wallpaper = 0xAEB4E0;
        int name = DialerActivity.nameInk(c, false);
        int sub = RowSkin.subInk(c, false, false);
        int label = RowSkin.labelInk(c, false, false);
        double nameC = contrastOver(name & 0xFFFFFF, (name >>> 24), wallpaper);
        double subC = contrastOver(sub & 0xFFFFFF, (sub >>> 24), wallpaper);
        double labelC = contrastOver(label & 0xFFFFFF, (label >>> 24), wallpaper);
        System.out.println("CONTRAST name=" + round(nameC) + " sub=" + round(subC) + " label=" + round(labelC));
        assertTrue("the name reaches 4.5:1, was " + round(nameC), nameC >= 4.5);
        assertTrue("the number and the time reach 4.5:1, was " + round(subC), subC >= 4.5);
        assertTrue("the small labels reach 4.5:1, was " + round(labelC), labelC >= 4.5);
    }

    private static double round(double v) { return Math.round(v * 10) / 10.0; }

    @Test public void aMissedVipKeepsTheGoldRowAndTheMissedBadge() {
        Context c = theme(0);
        c.getSharedPreferences("phone", 0).edit().putString("vip", "015599581").apply();
        assertEquals("the VIP row stays gold even with a missed call",
                Vip.card(c, 20).getClass(), RowSkin.card(c, true, true, 20).getClass());
        assertEquals("a missed row that is not a VIP takes the red card",
                RowSkin.missedCard(c, 20).getClass(), RowSkin.card(c, false, true, 20).getClass());
    }
}
