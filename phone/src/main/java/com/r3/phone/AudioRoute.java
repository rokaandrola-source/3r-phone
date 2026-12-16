package com.r3.phone;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.telecom.CallAudioState;

/**
 * Moves the call audio between the phone's own earpiece, the speaker and a Bluetooth headset.
 *
 * Telecom owns the route while a call is up, so the request goes through InCallService.setAudioRoute,
 * and the communication-device API is the fallback for phones that ignore it. The app never touches
 * the headset link itself: starting or stopping Bluetooth SCO from here is what made Android pop its
 * own "Bluetooth not connected" question in the middle of a call, and Telecom routes headsets without
 * that help. Every switch is checked a moment later and the user is told when the audio did not move.
 */
final class AudioRoute {

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final int CHECK_MS = 900;
    private static final int RETRY_MS = 800;
    /** Rapid taps for the same route would just fight Telecom; the button shows the change instantly anyway. */
    static final long SAME_ROUTE_GUARD_MS = 2500;
    private static int lastRoute = -1;
    private static long lastRequestAt = 0;

    private AudioRoute() {}

    /** The next place the audio can go on one tap: earpiece -> speaker -> headset -> earpiece. */
    static int nextRoute(int current, boolean bluetoothOffered) {
        if (current == CallAudioState.ROUTE_EARPIECE) return CallAudioState.ROUTE_SPEAKER;
        if (current == CallAudioState.ROUTE_SPEAKER)
            return bluetoothOffered ? CallAudioState.ROUTE_BLUETOOTH : CallAudioState.ROUTE_EARPIECE;
        return CallAudioState.ROUTE_EARPIECE;          // from a headset or anything else, back to the earpiece
    }

    /** True when this request is worth sending: a repeat for the route already being asked for is not. */
    static boolean shouldSend(int route, int lastRoute, long sinceMs) {
        return !(route == lastRoute && sinceMs < SAME_ROUTE_GUARD_MS);
    }

    static void switchTo(Context ctx, int route) {
        long now = System.currentTimeMillis();
        if (!shouldSend(route, lastRoute, now - lastRequestAt)) return;
        lastRoute = route;
        lastRequestAt = now;
        final Context c = ctx.getApplicationContext();
        final AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        final GlassInCallService svc = GlassInCallService.inst;
        // Telecom first: it owns call audio. The headset link is its business, not ours.
        if (svc != null) {
            try { svc.setAudioRoute(route); } catch (Exception ignored) {}
        }
        H.postDelayed(() -> {
            if (routeOf(svc) == route) return;
            forceWithAudioManager(am, route);
            H.postDelayed(() -> {
                if (routeOf(GlassInCallService.inst) != route)
                    toast(c, com.r3.common.Loc.t("Couldn't switch the audio"));
            }, RETRY_MS);
        }, CHECK_MS);
    }

    /**
     * Whether the headset step should be offered. Only when a headset is connected at this moment:
     * offering it for a headset that has since gone is what made a tap ask Android to wake one up.
     */
    static boolean btOffered(Context ctx, CallAudioState as) {
        return bluetoothAvailable(ctx, as);
    }

    /** A call ended: the next call works out its own headset state, and starts with a clean switch. */
    static void forget() {
        lastRoute = -1;
        lastRequestAt = 0;
    }

    /**
     * True only when an external headset is connected right now. The Telecom route mask on its own is
     * not enough: it can keep advertising Bluetooth after the headset has gone, and the rule is that
     * the headset step exists only while a headset is really there.
     */
    static boolean bluetoothAvailable(Context ctx, CallAudioState as) {
        boolean checked = false;
        try {
            android.bluetooth.BluetoothManager bm =
                    (android.bluetooth.BluetoothManager) ctx.getSystemService(Context.BLUETOOTH_SERVICE);
            android.bluetooth.BluetoothAdapter ad = bm == null ? null : bm.getAdapter();
            if (ad != null && ad.isEnabled()) {
                checked = true;
                if (ad.getProfileConnectionState(android.bluetooth.BluetoothProfile.HEADSET)
                        == android.bluetooth.BluetoothProfile.STATE_CONNECTED) return true;
            }
        } catch (Exception ignored) {}
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                if (am != null) {
                    checked = true;
                    for (AudioDeviceInfo d : am.getAvailableCommunicationDevices())
                        if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return true;
                }
            } catch (Exception ignored) {}
        }
        // Only when neither live check could run at all: fall back to what Telecom says this call supports.
        if (!checked && as != null && (as.getSupportedRouteMask() & CallAudioState.ROUTE_BLUETOOTH) != 0) return true;
        return false;
    }

    private static int routeOf(GlassInCallService svc) {
        try {
            CallAudioState as = svc == null ? null : svc.getCallAudioState();
            return as == null ? -1 : as.getRoute();
        } catch (Exception e) {
            return -1;
        }
    }

    /** The path that still works on phones where the Telecom route request is ignored. */
    private static void forceWithAudioManager(AudioManager am, int route) {
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                AudioDeviceInfo want = deviceFor(am, route);
                if (want != null && am.setCommunicationDevice(want)) return;
            } catch (Exception ignored) {}
        }
        try {
            if (route == CallAudioState.ROUTE_SPEAKER) am.setSpeakerphoneOn(true);
            else if (route == CallAudioState.ROUTE_EARPIECE) am.setSpeakerphoneOn(false);
        } catch (Exception ignored) {}
    }

    private static AudioDeviceInfo deviceFor(AudioManager am, int route) {
        if (Build.VERSION.SDK_INT < 31) return null;
        int type;
        if (route == CallAudioState.ROUTE_SPEAKER) type = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
        else if (route == CallAudioState.ROUTE_EARPIECE) type = AudioDeviceInfo.TYPE_BUILTIN_EARPIECE;
        else if (route == CallAudioState.ROUTE_BLUETOOTH) type = AudioDeviceInfo.TYPE_BLUETOOTH_SCO;
        else return null;
        for (AudioDeviceInfo d : am.getAvailableCommunicationDevices()) if (d.getType() == type) return d;
        return null;
    }

    private static void toast(Context c, String s) {
        try { android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
    }
}
