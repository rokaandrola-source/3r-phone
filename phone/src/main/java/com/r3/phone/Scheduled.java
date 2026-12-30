package com.r3.phone;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.r3.common.G;
import com.r3.common.Loc;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * A call the person sets for later: one minute before, a notification with «اتصل» and «شيل», and at
 * the minute itself the phone places the call and the app's own call screen comes up.
 *
 * <p>Two alarms, both keyed by the number so a second call for the same person replaces the first.
 * Nothing is kept in a database: the alarm carries the number, and the settings row reads the next
 * one back out of the alarm manager.</p>
 */
final class Scheduled {

    static final String ACTION_SOON = "com.r3.phone.SCHEDULED_SOON";
    static final String ACTION_NOW = "com.r3.phone.SCHEDULED_NOW";
    static final String ACTION_DROP = "com.r3.phone.SCHEDULED_DROP";
    static final int NID = 80;

    private Scheduled() {}

    /** Books a call. {@code at} is the moment the call should be placed. */
    static void book(Context c, String number, String name, long at) {
        if (c == null || number == null || number.trim().isEmpty()) return;
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire(c, ACTION_NOW, number, name));
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Math.max(System.currentTimeMillis() + 1000, at - 60_000L),
                    fire(c, ACTION_SOON, number, name));
            T.sp(c).edit().putLong("schedAt_" + G.key(number), at).apply();
        } catch (Exception ignored) {}
    }

    static void cancel(Context c, String number) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.cancel(fire(c, ACTION_NOW, number, ""));
            am.cancel(fire(c, ACTION_SOON, number, ""));
            T.sp(c).edit().remove("schedAt_" + G.key(number)).apply();
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NID);
        } catch (Exception ignored) {}
    }

    static long when(Context c, String number) { return T.sp(c).getLong("schedAt_" + G.key(number), 0); }

    private static PendingIntent fire(Context c, String action, String number, String name) {
        Intent i = new Intent(c, ScheduledReceiver.class)
                .setAction(action)
                .setData(Uri.parse("tel:" + G.key(number) + "/" + action))
                .putExtra("number", number)
                .putExtra("name", name);
        return PendingIntent.getBroadcast(c, G.key(number).hashCode() + action.hashCode(), i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** The minute-before nudge: call now, or drop it. */
    static void soon(Context c, String number, String name) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel("calls", Loc.t("Calls"),
                    NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);

            PendingIntent now = PendingIntent.getBroadcast(c, 21,
                    new Intent(c, ScheduledReceiver.class).setAction(ACTION_NOW)
                            .putExtra("number", number).putExtra("name", name),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent drop = PendingIntent.getBroadcast(c, 22,
                    new Intent(c, ScheduledReceiver.class).setAction(ACTION_DROP)
                            .putExtra("number", number),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            String who = name == null || name.trim().isEmpty() ? number : name;
            Notification n = new Notification.Builder(c, "calls")
                    .setSmallIcon(android.R.drawable.sym_action_call)
                    .setColor(0xFF0A84FF)
                    .setContentTitle(Loc.t("A call in a minute") + ": " + who)
                    .setContentText(number)
                    .setAutoCancel(true)
                    .setContentIntent(now)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.sym_action_call),
                            Loc.t("Call now"), now).build())
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_close_clear_cancel),
                            Loc.t("Drop it"), drop).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }

    /** The moment itself: place the call. */
    static void now(Context c, String number) {
        if (c == null || number == null || number.trim().isEmpty()) return;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NID);
            T.sp(c).edit().remove("schedAt_" + G.key(number)).apply();
            Dial.call(c, number);
        } catch (Exception ignored) {}
    }

    /** Just the day, for the line above a time picker: "Wed 31 Dec". */
    static String describeDay(long at) {
        return new SimpleDateFormat("EEE d MMM", com.r3.common.Loc.isAr() ? new java.util.Locale("ar", "EG") : java.util.Locale.US).format(new Date(at));
    }

    static String describe(long at) {
        return new SimpleDateFormat("EEE d MMM · h:mm a", com.r3.common.Loc.isAr() ? new java.util.Locale("ar", "EG") : java.util.Locale.US).format(new Date(at));
    }
}
