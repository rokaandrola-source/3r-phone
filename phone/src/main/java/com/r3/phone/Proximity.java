package com.r3.phone;

import android.content.Context;
import android.os.PowerManager;
import android.telecom.Call;
import android.telecom.CallAudioState;

/**
 * Turns the screen off against the ear for as long as a call needs it: on the call screen, in
 * another app, or with only the floating bubble showing. It lives in the call service so it no
 * longer depends on the call screen being open.
 */
final class Proximity {
    private static PowerManager.WakeLock lock;

    private Proximity() {}

    static synchronized void update(Context ctx, boolean keypadOpen) {
        if (ctx == null) return;
        try {
            Context c = ctx.getApplicationContext();
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (pm == null || !pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return;
            boolean want = T.sp(c).getBoolean("proximity", true) && !keypadOpen && nearEar() && callNeedsScreen();
            if (want && lock == null) {
                lock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, com.r3.common.Loc.t("3r:proximity"));
                lock.setReferenceCounted(false);
                lock.acquire(4 * 60 * 60 * 1000L);
            } else if (!want && lock != null) {
                if (lock.isHeld()) lock.release();
                lock = null;
            }
        } catch (Exception ignored) {}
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

    /** Called when the last call goes away, so the sensor never stays armed with no call. */
    static synchronized void release() {
        try { if (lock != null && lock.isHeld()) lock.release(); } catch (Exception ignored) {}
        lock = null;
    }
}
