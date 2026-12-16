package com.r3.common;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
public class ThemeTest {
    private static final String GOOD = "{"
            + "\"format\":\"3rtheme\",\"version\":1,\"id\":\"calm-sage\",\"name\":\"Calm Sage\",\"app\":\"phone\","
            + "\"colors\":{\"primary\":\"#8FAF9F\",\"onPrimary\":\"#FFFFFF\",\"background\":\"#FAFAF8\","
            + "\"surface\":\"#FFFFFF\",\"border\":\"#ECECE7\",\"text\":\"#1B1B1B\",\"textMuted\":\"#8A8A85\","
            + "\"accent\":\"#5E8574\",\"pillBg\":\"#EFF5F1\"},"
            + "\"shape\":{\"cardRadius\":28,\"innerRadius\":20,\"borderWidth\":2,\"dashedBorders\":true},"
            + "\"fonts\":{\"family\":\"Tajawal\",\"regular\":\"Tajawal-Regular.ttf\",\"bold\":\"Tajawal-Bold.ttf\"}}";

    @Test public void goodPackageLoads() {
        Theme t = Theme.parse(GOOD);
        assertTrue(t.ok());
        assertEquals("calm-sage", t.id);
        assertEquals(0xFF8FAF9F, t.primary);
        assertEquals(28, t.cardRadius);
    }

    @Test public void emptyIsRefused() {
        assertFalse(Theme.parse("").ok());
        assertFalse(Theme.parse(null).ok());
    }

    @Test public void brokenJsonIsRefused() {
        Theme t = Theme.parse("{nope");
        assertFalse(t.ok());
        assertNotNull(t.error);
    }

    @Test public void missingColorIsRefused() {
        Theme t = Theme.parse(GOOD.replace("\"border\":\"#ECECE7\",", ""));
        assertFalse(t.ok());
        assertTrue(t.error.contains("border"));
    }

    @Test public void badColorIsRefused() {
        assertFalse(Theme.parse(GOOD.replace("#8FAF9F", "sage")).ok());
        assertFalse(Theme.parse(GOOD.replace("#8FAF9F", "#8FAF9")).ok());
    }

    @Test public void wrongAppIsRefused() {
        assertFalse(Theme.parse(GOOD.replace("\"app\":\"phone\"", "\"app\":\"admin\"")).ok());
    }

    @Test public void radiusOutOfRangeIsRefused() {
        assertFalse(Theme.parse(GOOD.replace("\"cardRadius\":28", "\"cardRadius\":80")).ok());
    }

    @Test public void unknownFontIsRefused() {
        assertFalse(Theme.parse(GOOD.replace("\"family\":\"Tajawal\"", "\"family\":\"Cairo\"")).ok());
    }

    @Test public void tooBigIsRefused() {
        StringBuilder sb = new StringBuilder(GOOD);
        while (sb.length() < 9000) sb.append(' ');
        assertFalse(Theme.parse(sb.toString()).ok());
    }

    @Test public void unknownKeysAreIgnored() {
        Theme t = Theme.parse(GOOD.replace("\"app\":\"phone\"", "\"app\":\"phone\",\"future\":{\"x\":1}"));
        assertTrue(t.ok());
    }
}
