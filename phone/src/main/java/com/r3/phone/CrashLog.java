package com.r3.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Last-resort crash record. The app has no cable and no logcat access when it dies on someone's
 * phone, so an uncaught exception is written to files/last-crash.txt and posted as a notification
 * (the notification text is the exception and the top frames, which can be read off the screen).
 */
final class CrashLog {

    private static final String CHANNEL = "crash";
    private static volatile boolean installed;

    private CrashLog() {}

    static void install(final Context c) {
        if (installed) return;
        installed = true;
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try { record(c, e); } catch (Throwable ignored) {}
            if (prev != null) prev.uncaughtException(t, e);
        });
    }

    static void record(Context c, Throwable e) {
        String stack = Log.getStackTraceString(e);
        String text = e.toString() + "\n" + stack;
        try {
            FileOutputStream fos = new FileOutputStream(new File(c.getFilesDir(), "last-crash.txt"));
            fos.write(text.getBytes("UTF-8"));
            fos.close();
        } catch (Throwable ignored) {}
        Log.e("3R", "uncaught", e);
        BugReport.note(c, e.toString());
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Crash log", NotificationManager.IMPORTANCE_HIGH));
            }
            Intent open = new Intent(c, DialerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, 0, open,
                    Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_stat_missed)
                    .setColor(0xFFFF453A)
                    .setContentTitle("3R Phone crashed")
                    .setContentText(e.toString())
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(1, b.build());
        } catch (Throwable ignored) {}
    }
}
