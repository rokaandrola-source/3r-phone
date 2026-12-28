package com.r3.phone;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.telecom.CallAudioState;

/**
 * The car takes the call, and the ear takes it back while the phone is up.
 *
 * <p>Two things, both only while a call is up: when a call starts on a phone that is linked to a car
 * kit the audio goes to the kit without a tap, and while that call is running the proximity sensor
 * moves the sound to the earpiece when the phone comes to the ear and back to the kit when it moves
 * away. The switch is in Settings; with it off nothing here runs.</p>
 */
final class EarSwitch implements SensorEventListener {

    static final String KEY_ON = "carAuto";

    private static EarSwitch live;
    private static boolean sentToCar;

    private final SensorManager sm;
    private final Sensor sensor;
    private final Context app;

    private EarSwitch(Context c) {
        app = c.getApplicationContext();
        sm = (SensorManager) app.getSystemService(Context.SENSOR_SERVICE);
        sensor = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_PROXIMITY);
    }

    static boolean on(Context c) { return T.sp(c).getBoolean(KEY_ON, true); }

    /** Called when a call goes up: hand the audio to the car if one is linked. */
    static void callStarted(Context c, CallAudioState state) {
        if (c == null || !on(c)) return;
        if (!AudioRoute.btOffered(c, state)) return;
        if (state != null && state.getRoute() == CallAudioState.ROUTE_BLUETOOTH) { sentToCar = true; return; }
        AudioRoute.switchTo(c, CallAudioState.ROUTE_BLUETOOTH);
        sentToCar = true;
    }

    /** Starts watching the ear for the length of the call. */
    static void watch(Context c) {
        if (c == null || !on(c)) return;
        stop();
        EarSwitch e = new EarSwitch(c);
        if (e.sm == null || e.sensor == null) return;
        try {
            e.sm.registerListener(e, e.sensor, SensorManager.SENSOR_DELAY_NORMAL);
            live = e;
        } catch (Exception ignored) {}
    }

    static void stop() {
        if (live == null) return;
        try { live.sm.unregisterListener(live); } catch (Exception ignored) {}
        live = null;
        sentToCar = false;
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (e == null || e.values == null || e.values.length == 0) return;
        boolean near = e.values[0] < (e.sensor == null ? 5f : Math.max(1f, e.sensor.getMaximumRange() / 2f));
        GlassInCallService svc = GlassInCallService.inst;
        if (svc == null) return;
        CallAudioState state = null;
        try { state = svc.getCallAudioState(); } catch (Exception ignored) {}
        if (near) {
            // At the ear: the earpiece, whatever the car was doing.
            if (state == null || state.getRoute() != CallAudioState.ROUTE_EARPIECE) {
                AudioRoute.switchTo(app, CallAudioState.ROUTE_EARPIECE);
            }
        } else if (sentToCar && AudioRoute.btOffered(app, state)) {
            // Away again: back to the car kit, but only for a call that started there.
            AudioRoute.switchTo(app, CallAudioState.ROUTE_BLUETOOTH);
        }
    }

    @Override public void onAccuracyChanged(Sensor s, int accuracy) { }
}
