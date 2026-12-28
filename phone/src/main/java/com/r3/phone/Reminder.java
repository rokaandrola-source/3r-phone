package com.r3.phone;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CallLog;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * A call that was never answered comes back once, after a wait the person chooses.
 *
 * <p>The reminder is an alarm, not a poll: when the missed-call notification goes up, an alarm is
 * set for "now + the minutes in settings". When it fires the call log is asked one question - did
 * anything happen with this number since the call - and the nudge is posted only if nothing did.
 * Turning the switch off leaves the alarm behind without effect, because the alarm asks the switch
 * again when it fires.</p>
 */
final class Reminder {

    static final String KEY_ON = "remindOn";
    static final String KEY_MIN = "remindMin";
    static final int DEFAULT_MIN = 15;
    static final int[] CHOICES = {5, 10, 15, 30, 60};

    /** Its own slot: the missed-call notification stays where it is, and this one is the nudge. */
    static final int NID = 78;

    private Reminder() {}

    private static SharedPreferences sp(Context c) { return T.sp(c); }

    static boolean on(Context c) { return sp(c).getBoolean(KEY_ON, true); }

    static int minutes(Context c) {
        int m = sp(c).getInt(KEY_MIN, DEFAULT_MIN);
        return m < 1 ? DEFAULT_MIN : m;
    }

    static void setMinutes(Context c, int m) { sp(c).edit().putInt(KEY_MIN, m).apply(); }

    /** Arms the reminder for one missed call. Nothing happens when the switch is off. */
    static void schedule(Context c, String number, long startedAt) {
        if (c == null || number == null || number.trim().isEmpty() || !on(c)) return;
        long from = startedAt > 0 ? startedAt : System.currentTimeMillis();
        long at = from + minutes(c) * 60_000L;
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm(c, number, from));
        } catch (Exception ignored) {}
    }

    /** The call was returned: no nudge is needed any more. */
    static void cancel(Context c, String number) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.cancel(alarm(c, number, 0));
        } catch (Exception ignored) {}
    }

    private static PendingIntent alarm(Context c, String number, long from) {
        String key = G.key(number);
        Intent i = new Intent(c, ReminderReceiver.class)
                .setAction(ReminderReceiver.ACTION)
                .setData(Uri.parse("tel:" + key))
                .putExtra("number", number)
                .putExtra("from", from);
        int code = key == null ? 0 : key.hashCode();
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Called by the alarm: post the nudge unless the number was called or rang again since. */
    static void fire(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        final Context c = ctx.getApplicationContext();
        if (!on(c)) return;
        String number = i.getStringExtra("number");
        long from = i.getLongExtra("from", 0);
        if (number == null || number.trim().isEmpty()) return;
        if (handled(c, number, from)) return;
        post(c, number);
    }

    /** True when something happened with this number after the missed call started. */
    static boolean handled(Context c, String number, long from) {
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.TYPE},
                    CallLog.Calls.NUMBER + "=? AND " + CallLog.Calls.DATE + ">?",
                    new String[]{number, String.valueOf(from)},
                    CallLog.Calls.DATE + " DESC");
            while (cur != null && cur.moveToNext()) {
                int type = cur.getInt(0);
                if (type == CallLog.Calls.OUTGOING_TYPE) return true;   // called back
                if (type == CallLog.Calls.INCOMING_TYPE) return true;   // rang again, and was answered
            }
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return false;
    }

    /** «تمام»: the person has seen it and does not want it again. */
    private static PendingIntent done(Context c) {
        return PendingIntent.getBroadcast(c, 12,
                new Intent(c, ReminderReceiver.class).setAction(ReminderReceiver.ACTION_DISMISS),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static void post(Context c, String number) {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            android.app.NotificationChannel ch = new android.app.NotificationChannel("calls",
                    Loc.t("Calls"), android.app.NotificationManager.IMPORTANCE_HIGH);
            ch.setShowBadge(true);
            nm.createNotificationChannel(ch);

            String name = G.name(c, number);
            String who = name == null || name.trim().isEmpty() ? number : name;
            PendingIntent open = PendingIntent.getActivity(c, 6,
                    new Intent(c, DialerActivity.class).setData(Uri.fromParts("tel", number, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent back = PendingIntent.getBroadcast(c, 7,
                    new Intent(c, CallActionReceiver.class)
                            .setAction(GlassInCallService.ACTION_CALLBACK)
                            .putExtra("number", number)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            android.app.Notification n = new android.app.Notification.Builder(c, "calls")
                    .setSmallIcon(android.R.drawable.sym_action_call)
                    .setColor(0xFFFF453A)
                    .setContentTitle(who)
                    .setContentText(Loc.t("Still not called back") + "  \u2022  " + number)
                    .setCategory(android.app.Notification.CATEGORY_MISSED_CALL)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(true)
                    .setContentIntent(open)
                    .addAction(new android.app.Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.sym_action_call),
                            Loc.t("Call them"), back).build())
                    .addAction(new android.app.Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_close_clear_cancel),
                            Loc.t("Done"), done(c)).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }
}
