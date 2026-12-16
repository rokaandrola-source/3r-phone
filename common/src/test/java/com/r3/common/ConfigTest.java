package com.r3.common;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
public class ConfigTest {
    private static final String DOC = "{"
            + "\"rev\":7,\"announce\":{\"title\":\"تحديث\",\"body\":\"نزّل الجديد\",\"link\":\"https://x\"},"
            + "\"release\":{\"version\":\"1.0.1\",\"url\":\"https://x/app.apk\"},"
            + "\"theme\":{\"id\":\"calm-sage\",\"name\":\"Calm Sage\",\"version\":1,\"app\":\"phone\","
            + "\"colors\":{\"primary\":\"#8FAF9F\",\"onPrimary\":\"#FFFFFF\",\"background\":\"#FAFAF8\","
            + "\"surface\":\"#FFFFFF\",\"border\":\"#ECECE7\",\"text\":\"#1B1B1B\",\"textMuted\":\"#8A8A85\","
            + "\"accent\":\"#5E8574\",\"pillBg\":\"#EFF5F1\"}},"
            + "\"supporters\":[{\"name\":\"Ahmed\",\"amount\":250},{\"name\":\"Sara\",\"amount\":0}]}";

    @Test public void readsEverything() {
        Config c = Config.parse(DOC);
        assertEquals(7, c.rev);
        assertTrue(c.hasAnnounce());
        assertEquals("تحديث", c.announceTitle);
        assertEquals("1.0.1", c.releaseVersion);
        assertEquals(2, c.supporters.size());
        assertEquals(250, c.supporters.get(0).amount);
        assertNotNull(c.theme());
        assertEquals("calm-sage", c.theme().id);
    }

    @Test public void emptyOrBrokenGivesSafeDefaults() {
        Config a = Config.parse("");
        assertEquals(0, a.rev);
        assertFalse(a.hasAnnounce());
        assertNull(a.theme());
        Config b = Config.parse("{broken");
        assertEquals(0, b.rev);
        assertNull(b.theme());
    }

    @Test public void badThemeInsideDocIsIgnoredNotFatal() {
        Config c = Config.parse(DOC.replace("#8FAF9F", "sage"));
        assertEquals(7, c.rev);
        assertNull(c.theme());
        assertEquals("1.0.1", c.releaseVersion);
    }

    @Test public void cachedIsEmptyBeforeFirstPull() {
        Config c = Config.cached(RuntimeEnvironment.getApplication());
        assertEquals(0, c.rev);
    }
}
