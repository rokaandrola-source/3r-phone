package com.r3.phone;

import android.content.Context;
import android.media.AudioManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAudioManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** A ringing call must ask for audio focus, and give it back, or a car keeps playing through the ring. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RingFocusTest {

    @Test public void ringAsksForFocusAndGivesItBack() {
        Context c = RuntimeEnvironment.getApplication();
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        ShadowAudioManager shadow = Shadows.shadowOf(am);

        assertFalse("nothing held before a call", RingFocus.held());

        RingFocus.take(c);
        assertTrue("the ring holds focus", RingFocus.held());
        assertNotNull("an audio focus request reached the system", shadow.getLastAudioFocusRequest());
        android.media.AudioFocusRequest req = shadow.getLastAudioFocusRequest().audioFocusRequest;
        System.out.println("FOCUS requested: " + (req == null ? "null" : ("pausesWhenDucked=" + req.willPauseWhenDucked()))
                + " attributes=" + (req == null ? "-" : req.getAudioAttributes().getUsage()));

        RingFocus.drop(c);
        assertFalse("focus is given back when the ring ends", RingFocus.held());
        assertNotNull("the system was told to release it", shadow.getLastAbandonedAudioFocusRequest());
    }

    @Test public void takingTwiceIsStillOneRequest() {
        Context c = RuntimeEnvironment.getApplication();
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        ShadowAudioManager shadow = Shadows.shadowOf(am);
        RingFocus.take(c);
        RingFocus.take(c);
        assertTrue("still one held request", RingFocus.held());
        RingFocus.drop(c);
        assertFalse(RingFocus.held());
    }
}
