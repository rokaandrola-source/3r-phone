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
 * Telecom owns the route while a call is up, so the request goes through InCallService.setAudioRoute.
 * The case that used to fail: a connected headset keeps the audio whatever the phone asks for until
 * its SCO link is actually closed, so the link is dropped first and the new route is asked for after
 * it has had a moment to go. Every switch is checked a moment later; when the platform ignored the
 * request the AudioManager path is tried once, and the user is told when the audio still did not move.
 */
final class AudioRoute {

    private static final Handler H = new Handler(Looper.getMainLooper());
    /** A headset link takes a moment to close; asking for the earpiece before that is what silently failed. */
    private static final int SCO_SETTLE_MS = 250;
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
        dropBluetooth(am, route);
        // A headset has to be awake before Telecom can route to it, otherwise the request is refused.
        if (route == CallAudioState.ROUTE_BLUETOOTH) liftBluetooth(am);
        H.postDelayed(() -> {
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
        }, SCO_SETTLE_MS);
    }

    /** A headset seen at any point in this call stays offered, even after its link is closed to reach the earpiece. */
    private static boolean btSeen = false;

    /** Whether the three-way choice should be offered: a headset is connected now, or was during this call. */
    static boolean btOffered(Context ctx, CallAudioState as) {
        if (!btSeen) btSeen = bluetoothAvailable(ctx, as);
        return btSeen;
    }

    /** A call ended: the next call works out its own headset state again. */
    static void forget() {
        btSeen = false;
        lastRoute = -1;
        lastRequestAt = 0;
    }

    /** True when a Bluetooth headset is actually connected to this call, so the three-way choice makes sense. */
    static boolean bluetoothAvailable(Context ctx, CallAudioState as) {
        if (as != null && (as.getSupportedRouteMask() & CallAudioState.ROUTE_BLUETOOTH) != 0) return true;
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                if (am != null)
                    for (AudioDeviceInfo d : am.getAvailableCommunicationDevices())
                        if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return true;
            } catch (Exception ignored) {}
        }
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

    /** A headset that is connected keeps the call until its SCO link is closed, so it is closed first. */
    private static void dropBluetooth(AudioManager am, int route) {
        if (am == null || route == CallAudioState.ROUTE_BLUETOOTH) return;
        try {
            if (am.isBluetoothScoOn()) am.setBluetoothScoOn(false);
            am.stopBluetoothSco();
        } catch (Exception ignored) {}
    }

    private static void liftBluetooth(AudioManager am) {
        if (am == null) return;
        try {
            am.startBluetoothSco();
            am.setBluetoothScoOn(true);
        } catch (Exception ignored) {}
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
