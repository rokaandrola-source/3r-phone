package com.r3.phone;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** The last error, the version and the phone, ready to send — and a small local log that stays small. */
final class BugReport {

    private static final String FILE = "errors.log";
    private static final int MAX_BYTES = 48 * 1024;

    private BugReport() {}

    static String collect(Context c) {
        StringBuilder b = new StringBuilder();
        b.append("3R Phone ").append(BuildConfig.VERSION_NAME).append(" (").append(BuildConfig.VERSION_CODE).append(")\n");
        b.append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                .append(" · Android ").append(android.os.Build.VERSION.RELEASE).append("\n");
        b.append(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date())).append("\n\n");
        String last = read(c);
        b.append(last == null || last.trim().isEmpty() ? "no error recorded yet" : last);
        return b.toString();
    }

    private static String read(Context c) {
        String crash = text(new File(c.getFilesDir(), "last-crash.txt"));
        String log = text(new File(c.getFilesDir(), FILE));
        StringBuilder b = new StringBuilder();
        if (log != null && !log.trim().isEmpty()) b.append("recent log:\n").append(log).append('\n');
        if (crash != null && !crash.trim().isEmpty()) b.append("last crash:\n").append(crash);
        return b.toString();
    }

    private static String text(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return bo.toString("UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }

    /** Adds one line to the local log and trims it, so it can never grow without a ceiling. */
    static synchronized void note(Context c, String line) {
        try {
            File f = new File(c.getFilesDir(), FILE);
            String old = text(f);
            String stamp = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date());
            String all = stamp + "  " + line + "\n" + (old == null ? "" : old);
            if (all.length() > MAX_BYTES) all = all.substring(0, MAX_BYTES);
            FileOutputStream out = new FileOutputStream(f);
            out.write(all.getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {
        }
    }
}
