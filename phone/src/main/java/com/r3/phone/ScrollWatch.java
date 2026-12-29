package com.r3.phone;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.widget.ListView;

import java.util.Map;

/**
 * Temporary, per-frame trace for the recents-list jump. The previous trace recorded what happened
 * around the stall; this one records what happens inside it:
 *
 * <ul>
 *   <li>STALL + STACK - a watchdog thread notices the UI thread has stopped answering its 50 ms
 *       heartbeat for a quarter of a second and prints the main thread's own stack, so the line
 *       that held it is named instead of guessed.</li>
 *   <li>FRAME - every frame the choreographer skips for more than 80 ms, so a freeze shows up even
 *       when the finger is still and no touch event arrives.</li>
 *   <li>TOUCH - per event: how late it was handled ("late"), the list's real offset ("off"), the
 *       first visible row and its top, and whether the list itself consumed the event
 *       ("used") - a finger that keeps moving while "off" does not is a blocked thread, not a
 *       list that ignores the gesture.</li>
 *   <li>FLING - the offset when a fling starts, sampled every 120 ms, and the distance it covered
 *       when it ends: a single run-away fling and a stall look the same on video, and this tells
 *       them apart.</li>
 *   <li>DATA - every rebuild of the list with the four call sites that asked for it.</li>
 * </ul>
 */
final class ScrollWatch {

    private static final long STALL_MS = 250;

    private static volatile long beat;
    private static long lastFrame, flingStart, lastSample;
    private static boolean flinging, started;
    private static Context app;

    private ScrollWatch() {}

    /** Once per process: heartbeat, frame watch and the stall watchdog. */
    static void start(Context c) {
        if (started) return;
        started = true;
        app = c.getApplicationContext();
        beat = SystemClock.uptimeMillis();

        final Handler h = new Handler(Looper.getMainLooper());
        h.post(new Runnable() {
            @Override public void run() {
                beat = SystemClock.uptimeMillis();
                h.postDelayed(this, 50);
            }
        });

        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            @Override public void doFrame(long ns) {
                long ms = ns / 1000000L;
                if (lastFrame != 0 && ms - lastFrame > 80) {
                    ScrollLog.w(app, "FRAME", "gap=" + (ms - lastFrame) + "ms");
                }
                lastFrame = ms;
                Choreographer.getInstance().postFrameCallback(this);
            }
        });

        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                long quietUntil = 0;
                while (true) {
                    try { Thread.sleep(80); } catch (InterruptedException e) { return; }
                    long now = SystemClock.uptimeMillis();
                    long gap = now - beat;
                    if (gap <= STALL_MS || now < quietUntil) continue;
                    quietUntil = now + 2000;   // one report per stall
                    ScrollLog.w(app, "STALL", "ui thread silent " + gap + "ms");
                    Map<Thread, StackTraceElement[]> all = Thread.getAllStackTraces();
                    StackTraceElement[] st = all.get(Looper.getMainLooper().getThread());
                    if (st == null) continue;
                    StringBuilder b = new StringBuilder();
                    int n = 0;
                    for (StackTraceElement el : st) {
                        String cn = el.getClassName();
                        if (cn.startsWith("android.os.Looper") || cn.startsWith("android.os.Handler")
                                || cn.startsWith("com.android.internal.os") || cn.startsWith("java.lang.")
                                || cn.startsWith("android.view.Choreographer")) continue;
                        if (n++ >= 14) break;
                        b.append(" | ").append(cn.startsWith("com.r3.") ? cn.substring(7) : cn)
                                .append('.').append(el.getMethodName()).append(':').append(el.getLineNumber());
                    }
                    ScrollLog.w(app, "STACK", b.toString());
                }
            }
        }, "scroll-watch");
        t.setDaemon(true);
        t.start();
    }

    /**
     * What the list itself sees. A MOVE is handed to the list here so its answer is on record; the
     * other actions are left to the normal path untouched, so the gesture behaves exactly as it did.
     */
    static void touch(final ListView list, final Context c) {
        list.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            long late = SystemClock.uptimeMillis() - e.getEventTime();
            boolean used = false;
            if (a == MotionEvent.ACTION_MOVE) used = v.onTouchEvent(e);
            ScrollLog.w(c, "TOUCH", "a=" + a + " late=" + late + "ms pos=" + pos(list)
                    + (a == MotionEvent.ACTION_MOVE ? " used=" + used : ""));
            return a == MotionEvent.ACTION_MOVE && used;
        });
    }

    /** The list's place on the page: which row is first, and where its top edge sits. */
    static String pos(ListView l) {
        int first = l.getFirstVisiblePosition();
        android.view.View c0 = l.getChildAt(0);
        return first + "@" + (c0 == null ? 0 : c0.getTop());
    }

    /** Fling bookkeeping: when it starts, where it is going, and how far it went. */
    static void state(Context c, ListView l, int state) {
        if (state == 2) {
            flinging = true;
            flingStart = l.getFirstVisiblePosition();
            lastSample = SystemClock.uptimeMillis();
            ScrollLog.w(c, "FLING", "start pos=" + pos(l));
        } else if (flinging) {
            flinging = false;
            ScrollLog.w(c, "FLING", "end pos=" + pos(l) + " rows=" + (l.getFirstVisiblePosition() - flingStart));
        }
    }

    static void tick(Context c, ListView l) {
        if (!flinging) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastSample < 120) return;
        lastSample = now;
        ScrollLog.w(c, "FLING", "pos=" + pos(l) + " rows+" + (l.getFirstVisiblePosition() - flingStart));
    }

    /** Who asked for the list to be rebuilt, with the four frames above the call. */
    static void dataChange(Context c, String why) {
        StringBuilder b = new StringBuilder(why);
        int n = 0;
        for (StackTraceElement el : new Throwable().getStackTrace()) {
            if (el.getClassName().equals(ScrollWatch.class.getName())) continue;
            if (n++ >= 4) break;
            String cn = el.getClassName();
            b.append(" <- ").append(cn.startsWith("com.r3.phone.") ? cn.substring(13) : cn)
                    .append('.').append(el.getMethodName()).append(':').append(el.getLineNumber());
        }
        ScrollLog.w(c, "DATA", b.toString());
    }
}
