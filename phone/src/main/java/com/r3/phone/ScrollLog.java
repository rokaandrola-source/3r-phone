package com.r3.phone;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * Temporary trace for the recents-list stall: every touch, scroll, state change, row bind and
 * layout that could stop the list, timed to the millisecond, kept in a capped file the person can
 * share in two taps.
 *
 * <p>Nothing here touches the disk on the thread that logs. A line is appended to a bounded queue
 * and one background thread writes the batches, so a scroll can never wait for a file write. The
 * queue is capped: if it ever fills, new lines are dropped instead of growing the app's memory.
 * The only synchronous write is {@link #share}, which the person asked for.</p>
 */
final class ScrollLog {

    private static final long MAX_BYTES = 512 * 1024;
    private static final int MAX_LINES = 4000;      // bounded: the log can never grow the app's memory
    private static final ArrayDeque<String> Q = new ArrayDeque<>();
    private static final SimpleDateFormat F = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
    private static long start = System.currentTimeMillis();
    private static File target;
    private static boolean writerUp;

    private ScrollLog() {}

    static File file(Context c) { return new File(c.getCacheDir(), "scroll-log.txt"); }

    /** One line into the queue: no disk, no view work, safe to call from the UI thread. */
    static synchronized void w(Context c, String tag, String msg) {
        if (c == null) return;
        if (target == null) {
            target = file(c);
            startWriter();
        }
        if (Q.size() >= MAX_LINES) return;
        Q.add(F.format(new Date()) + " +" + (System.currentTimeMillis() - start)
                + "ms " + tag + ' ' + msg + '\n');
    }

    private static void startWriter() {
        if (writerUp) return;
        writerUp = true;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                while (true) {
                    String block = take(200);
                    if (block != null) { write(block); continue; }
                    try { Thread.sleep(120); } catch (InterruptedException e) { return; }
                }
            }
        }, "scroll-log");
        t.setDaemon(true);
        t.start();
    }

    private static synchronized String take(int max) {
        if (Q.isEmpty()) return null;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < max && !Q.isEmpty(); i++) b.append(Q.poll());
        return b.toString();
    }

    private static void write(String block) {
        File f = target;
        if (f == null || block == null || block.isEmpty()) return;
        try {
            if (f.length() > MAX_BYTES) {
                File old = new File(f.getParentFile(), "scroll-log-old.txt");
                if (old.exists()) old.delete();
                f.renameTo(old);
            }
            FileOutputStream o = new FileOutputStream(f, true);
            o.write(block.getBytes("UTF-8"));
            o.close();
        } catch (Throwable ignored) {}
    }

    /** Two taps: the row opens a share sheet with the file attached. What is queued goes to disk first. */
    static void share(Context c) {
        if (c == null) return;
        if (target == null) target = file(c);
        String rest = take(MAX_LINES);
        if (rest != null) write(rest);
        try {
            File f = file(c);
            if (!f.exists() || f.length() == 0) {
                f.getParentFile().mkdirs();
                FileOutputStream o = new FileOutputStream(f);
                o.write("no events recorded yet\n".getBytes("UTF-8"));
                o.close();
            }
            Uri u = androidx.core.content.FileProvider.getUriForFile(c, c.getPackageName() + ".files", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.putExtra(Intent.EXTRA_SUBJECT, "3R Phone scroll log");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(Intent.createChooser(i, "Share the scroll log"));
        } catch (Throwable t) {
            CrashLog.record(c, t);
        }
    }

    static void reset() { start = System.currentTimeMillis(); }
}
