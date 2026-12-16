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
 * The proximity wake lock is a switch, not a loop: while it is armed the system itself blanks the
 * screen when the phone comes near the ear and lights it again when it moves away. Touching the
 * lock again while it is already armed - even just to "make sure" - is what makes the screen flash
 * on and off at the ear, because a proximity lock is re-evaluated on every acquire. So this class
 * only acts when the answer actually changes, and never faster than {@link #MIN_TOGGLE_MS}.
 */
final class Proximity {
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final long SETTLE_MS = 600;
    /** The screen must never be flipped by us more often than this, whatever the call reports. */
    private static final long MIN_TOGGLE_MS = 2500;
    private static long lastToggleAt = 0;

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
        desired = wanted(keypadOpen, T.sp(app).getBoolean("proximity", true), nearEar(), callNeedsScreen());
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
        if (desired == armed) return;                 // already in the state we want: never touch the lock again
        long now = System.currentTimeMillis();
        if (lastToggleAt > 0 && now - lastToggleAt < MIN_TOGGLE_MS) {
            H.removeCallbacks(APPLY);
            H.postDelayed(APPLY, MIN_TOGGLE_MS - (now - lastToggleAt));
            return;
        }
        try {
            if (lock == null) {
                PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
                if (pm == null || !pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return;
                lock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "3r:proximity");
                lock.setReferenceCounted(false);
            }
            if (desired) {
                // Armed once per change of mind. The system keeps this lock for as long as the call
                // lasts and blanks the screen against the ear by itself; re-acquiring it here on every
                // refresh is exactly what used to make the screen blink.
                if (!lock.isHeld()) lock.acquire();
                armed = true;
                lastToggleAt = now;
            } else if (armed || lock.isHeld()) {
                if (lock.isHeld()) lock.release();
                armed = false;
                lastToggleAt = now;
            }
        } catch (Exception ignored) {}
    }

    /** The whole rule in one place: screen off against the ear only for a live call on the earpiece. */
    static boolean wanted(boolean keypadOpen, boolean settingOn, boolean nearEar, boolean callNeedsScreen) {
        return !keypadOpen && settingOn && nearEar && callNeedsScreen;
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
