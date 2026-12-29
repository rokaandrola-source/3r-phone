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
 * Temporary trace for the recents-list jump. The older trace recorded what happened around a stop;
 * this one records what happens inside it, without costing a frame itself:
 *
 * <ul>
 *   <li>STALL + STACK - a single watchdog thread notices the UI thread has stopped answering its
 *       heartbeat and prints the main thread's own stack, so the line that held it is named
 *       instead of guessed. One report per stall, then it stays quiet.</li>
 *   <li>FRAME - frames the choreographer skips while a gesture is in flight. The callback only
 *       exists while a finger is down or a fling is running, so the app is never kept awake by
 *       this trace.</li>
 *   <li>TOUCH - per event: how late it was handled and where the list sits. The event is left to
 *       the list exactly as before: nothing here consumes or replays a gesture.</li>
 *   <li>FLING - where a fling starts, a sample every 120 ms, and how many rows it covered.</li>
 *   <li>DATA - every rebuild of the list with the four call sites that asked for it.</li>
 * </ul>
 *
 * <p>Everything is written through {@link ScrollLog}, which queues the line and writes it on a
 * background thread: no line in here touches the disk on the UI thread.</p>
 */
final class ScrollWatch {

    private static final long STALL_MS = 400;

    private static volatile long beat;
    private static long lastFrame, flingStart, lastSample, frameUntil;
    private static boolean flinging, started, frameOn;
    private static Context app;

    private ScrollWatch() {}

    /** Once per process: heartbeat, gesture-gated frame watch and the stall watchdog. */
    static void start(Context c) {
        if (started) return;
        started = true;
        app = c.getApplicationContext();
        beat = SystemClock.uptimeMillis();

        final Handler h = new Handler(Looper.getMainLooper());
        h.post(new Runnable() {
            @Override public void run() {
                beat = SystemClock.uptimeMillis();
                h.postDelayed(this, 100);
            }
        });

        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                long quietUntil = 0;
                while (true) {
                    try { Thread.sleep(150); } catch (InterruptedException e) { return; }
                    long now = SystemClock.uptimeMillis();
                    long gap = now - beat;
                    if (gap <= STALL_MS || now < quietUntil) continue;
                    quietUntil = now + 3000;   // one report per stall, then silence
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

    /** The list's place on the page: which row is first, and where its top edge sits. */
    static String pos(ListView l) {
        int first = l.getFirstVisiblePosition();
        android.view.View c0 = l.getChildAt(0);
        return first + "@" + (c0 == null ? 0 : c0.getTop());
    }

    /**
     * What the list itself sees. The gesture is never taken, replayed or consumed here: the event
     * goes to the list exactly as it always did, and this only records what it looked like.
     */
    static void touch(final ListView list, final Context c) {
        list.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) frameWatch(true);
            ScrollLog.w(c, "TOUCH", "a=" + a + " late=" + (SystemClock.uptimeMillis() - e.getEventTime())
                    + "ms pos=" + pos(list));
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) frameWatch(false);
            return false;
        });
    }

    /** Fling bookkeeping: when it starts, where it is going, and how far it went. */
    static void state(Context c, ListView l, int state) {
        if (state == 2) {
            flinging = true;
            flingStart = l.getFirstVisiblePosition();
            lastSample = SystemClock.uptimeMillis();
            frameWatch(true);
            ScrollLog.w(c, "FLING", "start pos=" + pos(l));
        } else if (flinging) {
            flinging = false;
            ScrollLog.w(c, "FLING", "end pos=" + pos(l) + " rows=" + (l.getFirstVisiblePosition() - flingStart));
        }
        if (state == 0) frameWatch(false);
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

    /**
     * The frame callback exists only while something is actually moving. Once the gesture has
     * ended it stops for good, so this trace never keeps the app asking for frames.
     */
    private static void frameWatch(boolean on) {
        if (on) {
            frameUntil = SystemClock.uptimeMillis() + 4000;   // a fling can outlast the finger
            if (frameOn) return;
            frameOn = true;
            lastFrame = 0;
            Choreographer.getInstance().postFrameCallback(FRAME);
        } else {
            frameUntil = Math.min(frameUntil, SystemClock.uptimeMillis() + 600);
        }
    }

    private static final Choreographer.FrameCallback FRAME = new Choreographer.FrameCallback() {
        @Override public void doFrame(long ns) {
            long ms = ns / 1000000L;
            if (lastFrame != 0 && ms - lastFrame > 80) {
                ScrollLog.w(app, "FRAME", "gap=" + (ms - lastFrame) + "ms");
            }
            lastFrame = ms;
            if (!flinging && SystemClock.uptimeMillis() > frameUntil) { frameOn = false; return; }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };
}
