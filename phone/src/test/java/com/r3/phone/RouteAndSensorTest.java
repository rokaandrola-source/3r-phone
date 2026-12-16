package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.telecom.CallAudioState;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The two rules behind the ear sensor and the audio button. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class RouteAndSensorTest {

    @Test public void theScreenGoesOffOnlyAgainstTheEarOnALiveCall() {
        assertTrue(Proximity.wanted(false, true, true, true));
        assertFalse("keypad open means the screen is needed", Proximity.wanted(true, true, true, true));
        assertFalse("the user turned the sensor off", Proximity.wanted(false, false, true, true));
        assertFalse("speaker or a headset keeps the screen on", Proximity.wanted(false, true, false, true));
        assertFalse("a ringing or held call does not need the screen off", Proximity.wanted(false, true, true, false));
    }

    @Test public void oneTapMovesTheAudioToTheNextPlace() {
        assertEquals(CallAudioState.ROUTE_SPEAKER, AudioRoute.nextRoute(CallAudioState.ROUTE_EARPIECE, false));
        assertEquals(CallAudioState.ROUTE_SPEAKER, AudioRoute.nextRoute(CallAudioState.ROUTE_EARPIECE, true));
        assertEquals("with a headset connected the speaker step goes to the headset",
                CallAudioState.ROUTE_BLUETOOTH, AudioRoute.nextRoute(CallAudioState.ROUTE_SPEAKER, true));
        assertEquals("without one it comes back to the earpiece",
                CallAudioState.ROUTE_EARPIECE, AudioRoute.nextRoute(CallAudioState.ROUTE_SPEAKER, false));
        assertEquals(CallAudioState.ROUTE_EARPIECE, AudioRoute.nextRoute(CallAudioState.ROUTE_BLUETOOTH, true));
        assertEquals(CallAudioState.ROUTE_EARPIECE, AudioRoute.nextRoute(CallAudioState.ROUTE_WIRED_HEADSET, false));
    }
}
