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

    private Jank(Context c) { this.app = c.getApplicationContext(); }

    static void start(Context c) {
        if (running != null) return;
        if (!T.sp(c).getBoolean(KEY, false)) return;
        running = new Jank(c);
        Choreographer.getInstance().postFrameCallback(running);
    }

    static void stop() { running = null; }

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
        last = now;
        if (frames >= 60) report();
        Choreographer.getInstance().postFrameCallback(this);
    }

    private void report() {
        final long f = frames, j = janky, w = worst;
        final double avg = frames == 0 ? 0 : total / frames;
        frames = 0; janky = 0; worst = 0; total = 0;
        if (f == 0) return;
        String line = "avg " + Math.round(avg) + "ms · worst " + w + "ms · " + j + " of " + f + " frames over 33ms";
        T.sp(app).edit().putString("jankLast", line).apply();
        android.util.Log.i("3RJank", line);
    }
}
