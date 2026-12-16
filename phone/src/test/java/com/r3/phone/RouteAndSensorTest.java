package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.telecom.CallAudioState;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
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

    /** The app must never start or stop the headset link itself: that is what made Android ask its own question. */
    @Test public void switchingNeverTouchesTheHeadsetLink() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        android.media.AudioManager am = (android.media.AudioManager) ctx.getSystemService(android.content.Context.AUDIO_SERVICE);
        AudioRoute.switchTo(ctx, android.telecom.CallAudioState.ROUTE_SPEAKER);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1500));
        assertFalse("the app must not turn the headset link on", am.isBluetoothScoOn());
    }

    /** No headset connected right now means no headset step in the button. */
    @Test public void theHeadsetStepNeedsAHeadsetThatIsThereNow() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        assertFalse(AudioRoute.btOffered(ctx, null));
    }

    /**
     * The car that vanished: the profile read needs BLUETOOTH_CONNECT, and when it is refused the
     * Telecom mask is still the platform's own answer for this call and must win.
     */
    @Test public void aRefusedBluetoothPermissionDoesNotHideAConnectedHeadset() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(android.Manifest.permission.BLUETOOTH_CONNECT);
        android.telecom.CallAudioState withHeadset = new android.telecom.CallAudioState(false,
                android.telecom.CallAudioState.ROUTE_BLUETOOTH,
                android.telecom.CallAudioState.ROUTE_EARPIECE | android.telecom.CallAudioState.ROUTE_SPEAKER
                        | android.telecom.CallAudioState.ROUTE_BLUETOOTH);
        assertTrue("a connected headset must still be offered", AudioRoute.btOffered(ctx, withHeadset));

        android.telecom.CallAudioState withoutHeadset = new android.telecom.CallAudioState(false,
                android.telecom.CallAudioState.ROUTE_EARPIECE,
                android.telecom.CallAudioState.ROUTE_EARPIECE | android.telecom.CallAudioState.ROUTE_SPEAKER);
        assertFalse("no headset in the mask and none connected: no headset step",
                AudioRoute.btOffered(ctx, withoutHeadset));
    }

    /** The permission is decided once, at first run - never in the middle of a call. */
    @Test public void theBluetoothPermissionIsAskedAtStartupOnly() {
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .denyPermissions(android.Manifest.permission.BLUETOOTH_CONNECT);
        org.robolectric.android.controller.ActivityController<com.r3.phone.DialerActivity> ctl =
                org.robolectric.Robolectric.buildActivity(com.r3.phone.DialerActivity.class).setup();
        org.robolectric.shadows.ShadowActivity.PermissionsRequest asked =
                org.robolectric.Shadows.shadowOf(ctl.get()).getLastRequestedPermission();
        assertTrue("the first-run batch must carry the Bluetooth permission",
                asked != null && java.util.Arrays.asList(asked.requestedPermissions)
                        .contains(android.Manifest.permission.BLUETOOTH_CONNECT));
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
