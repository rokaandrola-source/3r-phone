package com.r3.phone;

import android.app.AlarmManager;
import android.os.Build;
import android.telecom.TelecomManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.r3.common.Loc;

/**
 * Keeps trying a number that was busy or failed: a fixed gap between tries, a hard cap on how many
 * tries, a counter the user can see, and a Stop button. The call service cancels it the moment the
 * other side answers or the user dials something else.
 */
final class AutoRedial {
    static final int INTERVAL_SEC = 30;      // gap between tries
    static final int MAX_ATTEMPTS = 5;       // never turns into network spam
    private static final int NID = 79;
    private static final String TICK = "com.r3.phone.REDIAL_TICK", STOP = "com.r3.phone.REDIAL_STOP";

    private AutoRedial() {}

    static boolean running(Context c) { return !number(c).isEmpty(); }

    static String number(Context c) { return T.sp(c).getString("ar_number", ""); }

    static int attempt(Context c) { return T.sp(c).getInt("ar_attempt", 0); }

    static void start(Context c, String number) { start(c, number, null); }

    /**
     * Starts the loop on one line. The line is remembered so no retry ever has to ask again: a
     * retry that asks is a retry the person cannot see, and the chooser showed up minutes later.
     */
    static void start(Context c, String number, android.telecom.PhoneAccountHandle line) {
        if (number == null || number.trim().isEmpty()) return;
        T.sp(c).edit().putString("ar_number", number).putInt("ar_attempt", 0)
                .putString("ar_account", line == null ? "" : line.getId()).apply();
        tick(c);                       // the first try is immediate, so the press answers back
    }

    private static android.telecom.PhoneAccountHandle line(Context c) {
        String id = T.sp(c).getString("ar_account", "");
        if (id == null || id.isEmpty()) return null;
        try {
            android.telecom.TelecomManager tm = (android.telecom.TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            for (android.telecom.PhoneAccountHandle h : tm.getCallCapablePhoneAccounts())
                if (id.equals(h.getId())) return h;
        } catch (Exception ignored) {}
        return null;
    }

    static void stop(Context c) {
        T.sp(c).edit().remove("ar_number").remove("ar_attempt").remove("ar_account").apply();
        cancelAlarm(c);
        try { ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NID); } catch (Exception ignored) {}
    }

    /** The alarm fired: try once, then either queue the next try or give up at the cap. */
    static void tick(Context c) {
        String num = number(c);
        if (num.isEmpty()) { stop(c); return; }
        // Never dial on top of a call that is still up: the previous try may still be ringing.
        if (inCall(c)) { schedule(c); notifyState(c); return; }
        int n = attempt(c) + 1;
        T.sp(c).edit().putInt("ar_attempt", n).apply();
        boolean placed = Dial.placeOn(c, num, line(c));
        if (!placed || n >= MAX_ATTEMPTS) {
            stop(c);
            notifyEnded(c, n);
            return;
        }
        schedule(c);
        notifyState(c);
    }

    private static boolean inCall(Context c) {
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (tm == null) return false;
            return Build.VERSION.SDK_INT >= 31 ? tm.isInCall() : tm.isInManagedCall();
        } catch (Exception e) { return false; }
    }

    private static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + INTERVAL_SEC * 1000L,
                    pi(c, 1, TICK));
        } catch (Exception ignored) {}
    }

    private static void cancelAlarm(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pi(c, 1, TICK));
        } catch (Exception ignored) {}
    }

    private static PendingIntent pi(Context c, int req, String action) {
        Intent i = new Intent(c, AutoRedialReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Says plainly that the app is trying again by itself, which try it is on, and how to stop it. */
    private static void notifyState(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("redial", Loc.t("Auto redial"), NotificationManager.IMPORTANCE_LOW));
            int n = attempt(c);
            Notification.Builder b = new Notification.Builder(c, "redial")
                    .setSmallIcon(android.R.drawable.stat_notify_sync)
                    .setContentTitle(Loc.t("Auto redial") + "  " + number(c))
                    .setContentText(String.format(Loc.t("Attempt %d of %d"), Math.max(1, n), MAX_ATTEMPTS)
                            + "  \u2022  " + String.format(Loc.t("Next try in %d s"), INTERVAL_SEC))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_close_clear_cancel),
                            Loc.t("Stop"), pi(c, 2, STOP)).build());
            nm.notify(NID, b.build());
        } catch (Exception ignored) {}
    }

    private static void notifyEnded(Context c, int tries) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("redial", Loc.t("Auto redial"), NotificationManager.IMPORTANCE_LOW));
            Notification.Builder b = new Notification.Builder(c, "redial")
                    .setSmallIcon(android.R.drawable.stat_notify_sync)
                    .setContentTitle(Loc.t("Auto redial stopped"))
                    .setContentText(String.format(Loc.t("%d tries, no answer"), tries))
                    .setAutoCancel(true);
            nm.notify(NID + 1, b.build());
        } catch (Exception ignored) {}
    }
}
