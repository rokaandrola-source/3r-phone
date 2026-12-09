package com.r3.phone;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.telecom.Call;
import android.telecom.CallAudioState;

/**
 * Turns the screen off against the ear while a call needs it: on the call screen, in another app,
 * or with only the floating bubble showing.
 *
 * One owner, one wake lock, and every change is debounced. The audio route and the call state
 * report small flips while the screen is already off, and arming and disarming on each of those
 * flips is what made the screen flash off and on at the ear. Now the app only changes the lock
 * once the state has been quiet for a moment, so it cannot oscillate.
 */
final class Proximity {
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final long SETTLE_MS = 600;

    private static PowerManager.WakeLock lock;
    private static boolean armed = false;
    private static boolean desired = false;
    private static Context app;

    private static final Runnable APPLY = new Runnable() {
        @Override public void run() { apply(); }
    };

    private Proximity() {}

    /** Recompute what the sensor should do. The last call inside the settle window wins. */
    static synchronized void update(Context ctx, boolean keypadOpen) {
        if (ctx == null) return;
        app = ctx.getApplicationContext();
        desired = wanted(app, keypadOpen);
        H.removeCallbacks(APPLY);
        H.postDelayed(APPLY, SETTLE_MS);
    }

    /** No call left at all: let go immediately instead of waiting out the settle window. */
    static synchronized void release() {
        H.removeCallbacks(APPLY);
        desired = false;
        apply();
    }

    private static synchronized void apply() {
        if (app == null) return;
        try {
            if (lock == null) {
                PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
                if (pm == null || !pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return;
                lock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "3r:proximity");
                lock.setReferenceCounted(false);
            }
            if (desired) {
                // The system drops this lock on its own if the screen goes off another way, so re-arm
                // quietly when it is not held. This runs once per settled state change, never in a loop.
                if (!lock.isHeld()) lock.acquire();
                armed = true;
            } else if (armed || lock.isHeld()) {
                if (lock.isHeld()) lock.release();
                armed = false;
            }
        } catch (Exception ignored) {}
    }

    private static boolean wanted(Context c, boolean keypadOpen) {
        if (keypadOpen) return false;
        if (!T.sp(c).getBoolean("proximity", true)) return false;
        return nearEar() && callNeedsScreen();
    }

    /** Only against the ear: speaker and Bluetooth keep the screen on, exactly like the call screen does. */
    private static boolean nearEar() {
        GlassInCallService svc = GlassInCallService.inst;
        CallAudioState as = svc == null ? null : svc.getCallAudioState();
        if (as == null) return true;
        int route = as.getRoute();
        return route == CallAudioState.ROUTE_EARPIECE || route == CallAudioState.ROUTE_WIRED_HEADSET;
    }

    /** A call that is connected, dialling or connecting - ringing and held calls do not need the screen off. */
    private static boolean callNeedsScreen() {
        for (Call c : GlassInCallService.live()) {
            int s = c.getState();
            if (s == Call.STATE_ACTIVE || s == Call.STATE_DIALING || s == Call.STATE_CONNECTING) return true;
        }
        return false;
    }
}
