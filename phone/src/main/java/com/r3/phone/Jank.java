package com.r3.phone;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Choreographer;

/**
 * Frame timing for the phone itself, so "it feels heavy" can be a number without a cable.
 *
 * <p>Switched on from the settings, it watches the frames the app actually draws: how long the
 * gaps between them are, how many were longer than two screen refreshes, and the worst one. The
 * summary is written back to the settings row every second, so the phone that felt slow is the one
 * that reports it.
 */
final class Jank implements Choreographer.FrameCallback {

    static final String KEY = "jank";
    private static Jank running;

    private final Context app;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private long last;
    private long frames, janky, worst;
    private double total;
    private long touchAt;
    private long touches, worstTouch;
    private double touchTotal;

    private Jank(Context c) { this.app = c.getApplicationContext(); }

    static void start(Context c) {
        if (running != null) return;
        if (!T.sp(c).getBoolean(KEY, false)) return;
        running = new Jank(c);
        Choreographer.getInstance().postFrameCallback(running);
    }

    static void stop() { running = null; }

    /** Called on the way in with a finger: the frame that follows is the app's answer to it. */
    static void touch(long eventTimeMs) {
        if (running != null) running.touchAt = eventTimeMs;
    }

    @Override public void doFrame(long ns) {
        // switched off in the settings while it was running: stop watching, no frames to cost
        if (!T.sp(app).getBoolean(KEY, false)) { running = null; return; }
        long now = ns / 1000000L;
        if (last != 0) {
            long gap = now - last;
            if (gap > 0 && gap < 1000) {
                frames++;
                total += gap;
                if (gap > worst) worst = gap;
                if (gap > 33) janky++;      // two refreshes at 60Hz: a visible stutter
            }
        }
        if (touchAt > 0) {
            long lat = now - touchAt;
            if (lat >= 0 && lat < 2000) {
                touches++;
                touchTotal += lat;
                if (lat > worstTouch) worstTouch = lat;
            }
            touchAt = 0;
        }
        last = now;
        if (frames >= 60) report();
        Choreographer.getInstance().postFrameCallback(this);
    }

    private void report() {
        final long f = frames, j = janky, w = worst;
        final double avg = frames == 0 ? 0 : total / frames;
        final long t = touches;
        final long tw = worstTouch;
        final double ta = touches == 0 ? 0 : touchTotal / touches;
        frames = 0; janky = 0; worst = 0; total = 0;
        touches = 0; worstTouch = 0; touchTotal = 0;
        if (f == 0) return;
        String line = hz() + " · avg " + Math.round(avg) + "ms · worst " + w + "ms · " + j + " of " + f + " frames over 33ms";
        if (t > 0) line += " · touch " + Math.round(ta) + "ms (worst " + tw + "ms)";
        T.sp(app).edit().putString("jankLast", line).apply();
        android.util.Log.i("3RJank", line);
    }

    /** What the screen is running at right now, and the fastest it can do. */
    private String hz() {
        try {
            android.view.Display d = ((android.view.WindowManager) app.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();
            float now = d.getRefreshRate();
            float max = now;
            for (android.view.Display.Mode m : d.getSupportedModes()) if (m.getRefreshRate() > max) max = m.getRefreshRate();
            return Math.round(now) + "Hz" + (Math.round(max) > Math.round(now) ? " (max " + Math.round(max) + "Hz)" : "");
        } catch (Exception e) { return "Hz?"; }
    }
}
