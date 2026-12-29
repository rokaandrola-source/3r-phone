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
 * The note kept on a number after a call, and the reminder that goes with it.
 *
 * <p>Off until the person turns it on in Settings: the sheet never appears on its own before that.
 * A note lives on the number itself, so it comes back the next time the number is opened, and a
 * reminder is one alarm - not a repeat - carrying «اتصل» and «شيل».</p>
 */
final class Notes {

    static final String KEY_ON = "noteAfter";
    static final String ACTION_REMIND = "com.r3.phone.NOTE_REMIND";
    static final String ACTION_DROP = "com.r3.phone.NOTE_DROP";
    static final int NID = 81;

    private Notes() {}

    static boolean on(Context c) { return T.sp(c).getBoolean(KEY_ON, false); }

    static void save(Context c, String number, String text) {
        String k = G.key(number);
        if (k.isEmpty() || text == null) return;
        T.sp(c).edit().putString("note_" + k, text.trim())
                .putLong("noteAt_" + k, System.currentTimeMillis()).apply();
    }

    static String last(Context c, String number) {
        String k = G.key(number);
        return k.isEmpty() ? "" : T.sp(c).getString("note_" + k, "");
    }

    static long lastAt(Context c, String number) {
        String k = G.key(number);
        return k.isEmpty() ? 0 : T.sp(c).getLong("noteAt_" + k, 0);
    }

    /** One alarm, at the moment the person picked. */
    static void remind(Context c, String number, String name, long at) {
        if (c == null || number == null || number.trim().isEmpty() || at <= 0) return;
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire(c, number, name));
        } catch (Exception ignored) {}
    }

    static void cancel(Context c, String number) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.cancel(fire(c, number, ""));
        } catch (Exception ignored) {}
    }

    private static PendingIntent fire(Context c, String number, String name) {
        Intent i = new Intent(c, NotesReceiver.class)
                .setAction(ACTION_REMIND)
                .setData(Uri.parse("tel:" + G.key(number)))
                .putExtra("number", number)
                .putExtra("name", name);
        return PendingIntent.getBroadcast(c, G.key(number).hashCode(), i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void post(Context c, String number, String name) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel("calls", Loc.t("Calls"),
                    NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
            String who = name == null || name.trim().isEmpty() ? number : name;
            String note = last(c, number);

            PendingIntent open = PendingIntent.getActivity(c, 31,
                    new Intent(c, DialerActivity.class).setData(Uri.fromParts("tel", number, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent call = PendingIntent.getBroadcast(c, 32,
                    new Intent(c, CallActionReceiver.class).setAction(GlassInCallService.ACTION_CALLBACK)
                            .putExtra("number", number).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent drop = PendingIntent.getBroadcast(c, 33,
                    new Intent(c, NotesReceiver.class).setAction(ACTION_DROP),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            Notification n = new Notification.Builder(c, "calls")
                    .setSmallIcon(android.R.drawable.ic_menu_agenda)
                    .setColor(0xFF0A84FF)
                    .setContentTitle(who)
                    .setContentText(note.isEmpty() ? Loc.t("You asked to be reminded about this call") : note)
                    .setStyle(new Notification.BigTextStyle().bigText(note))
                    .setAutoCancel(true)
                    .setContentIntent(open)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.sym_action_call),
                            Loc.t("Call them"), call).build())
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_close_clear_cancel),
                            Loc.t("Done"), drop).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }

    static String when(long at) {
        return new SimpleDateFormat("h:mm a", com.r3.common.Loc.isAr() ? new java.util.Locale("ar", "EG") : java.util.Locale.US).format(new Date(at));
    }
}
