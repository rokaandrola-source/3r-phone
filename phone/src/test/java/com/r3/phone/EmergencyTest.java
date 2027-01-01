package com.r3.phone;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The burst, the words, and the WhatsApp link that carries them. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class EmergencyTest {

    private Context app() {
        Context c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en")
                .putString(Emergency.KEY_NUMBER, "01006962478")
                .putString("cardName", "Mohamed")
                .apply();
        com.r3.common.Loc.setMode(c, "en");
        return c;
    }

    @Test public void fivePressesInsideTheWindowAreOneCall() {
        Emergency.Counter c = new Emergency.Counter();
        assertFalse(c.press(1000));
        assertFalse(c.press(1500));
        assertFalse(c.press(2000));
        assertFalse(c.press(2500));
        assertTrue(c.press(3000));
        assertFalse(c.press(3200));   // the burst is spent, the next press starts a new one
    }

    @Test public void aSlowBurstNeverFires() {
        Emergency.Counter c = new Emergency.Counter();
        for (int i = 0; i < 10; i++) assertFalse(c.press(i * 2000L));
    }

    @Test public void theMessageSaysWhoWhatAndWhen() {
        Context c = app();
        String t = Emergency.text(c);
        assertTrue(t, t.startsWith("\uD83D\uDEA8"));
        assertTrue(t, t.contains("Mohamed"));
        assertTrue(t, t.contains("3R Phone"));
        assertTrue(t, t.contains("Time: "));
        // no location permission in this test, so the message carries no link line
        assertFalse(t, t.contains("Location: "));
    }

    @Test public void whatsappLinkCarriesTheLocalNumberAsInternational() {
        Context c = app();
        String url = Emergency.whatsappUrl(c);
        assertTrue(url, url.startsWith("https://wa.me/201006962478?text="));
        assertTrue(url, url.contains("%F0%9F%9A%A8"));   // the siren, encoded
    }

    @Test public void whatsappLinkIsEmptyWithoutANumber() {
        Context c = app();
        c.getSharedPreferences("phone", 0).edit().remove(Emergency.KEY_NUMBER).apply();
        assertTrue(Emergency.whatsappUrl(c).isEmpty());
    }

    @Test public void hisOwnWordsAreUsedWithTheNameFilledIn() {
        Context c = app();
        T.sp(c).edit().putString(Emergency.KEY_TEXT, "استغاثة من {name}، محتاج مساعدة").apply();
        String t = Emergency.text(c);
        assertTrue(t, t.startsWith("استغاثة من Mohamed"));
        assertFalse(t, t.contains("{name}"));
        assertFalse(t, t.contains("{time}"));
        assertTrue(t, t.contains("Time: "));      // no {time} in his words, so the hour goes at the end
    }

    @Test public void deletingThePlaceholdersPutsTheFactsAtTheEnd() {
        Context c = app();
        T.sp(c).edit().putString(Emergency.KEY_TEXT, "محتاج مساعدة دلوقتي").apply();
        String t = Emergency.text(c);
        assertTrue(t, t.startsWith("محتاج مساعدة دلوقتي"));
        assertTrue(t, t.contains("Time: "));
    }

    @Test public void theShippedWordsCarryWhoWhatAndWhen() {
        Context c = app();
        T.sp(c).edit().remove(Emergency.KEY_TEXT).apply();
        String t = Emergency.text(c);
        assertTrue(t, t.contains("Mohamed"));
        assertTrue(t, t.contains("Time: "));
        assertTrue(t, t.contains("3R Phone"));
        assertTrue(t, t.endsWith("3R Phone"));
    }
}
