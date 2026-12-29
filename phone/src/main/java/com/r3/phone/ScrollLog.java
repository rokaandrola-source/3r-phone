package com.r3.phone;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Temporary trace for the recents-list stall: every touch, scroll, state change, row bind and
 * layout that could stop the list, timed to the millisecond, kept in a capped file the person can
 * share in two taps. Lines are buffered in memory and written in batches so the log itself cannot
 * be what stutters the list.
 */
final class ScrollLog {

    private static final long MAX_BYTES = 512 * 1024;
    private static final StringBuilder BUF = new StringBuilder();
    private static final SimpleDateFormat F = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
    private static long start = System.currentTimeMillis();

    private ScrollLog() {}

    static File file(Context c) { return new File(c.getCacheDir(), "scroll-log.txt"); }

    static synchronized void w(Context c, String tag, String msg) {
        if (c == null) return;
        BUF.append(F.format(new Date())).append(" +").append(System.currentTimeMillis() - start)
                .append("ms ").append(tag).append(' ').append(msg).append('\n');
        if (BUF.length() > 4096) flush(c);
    }

    static synchronized void flush(Context c) {
        if (c == null || BUF.length() == 0) return;
        try {
            File f = file(c);
            if (f.length() > MAX_BYTES) {
                File old = new File(c.getCacheDir(), "scroll-log-old.txt");
                if (old.exists()) old.delete();
                f.renameTo(old);
            }
            FileOutputStream o = new FileOutputStream(f, true);
            o.write(BUF.toString().getBytes("UTF-8"));
            o.close();
            BUF.setLength(0);
        } catch (Throwable ignored) {}
    }

    /** Two taps: the row opens a share sheet with the file attached. */
    static void share(Context c) {
        flush(c);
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
