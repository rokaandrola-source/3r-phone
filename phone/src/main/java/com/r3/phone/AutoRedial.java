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
    /** The only pause: long enough for Telecom to let go of the call that just ended. */
    static final int GAP_MS = 350;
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
        // The line the call started from: the tries all continue on it, with no chooser in between.
        if (line == null) line = Dial.lastLine(c);
        T.sp(c).edit().putString("ar_number", number).putInt("ar_attempt", 0)
                .putString("ar_account", line == null ? "" : line.getId()).apply();
        tick(c);                       // the first try is immediate, so the press answers back
    }

    private static android.telecom.PhoneAccountHandle line(Context c) {
        String id = T.sp(c).getString("ar_account", "");
        if (id == null || id.isEmpty()) return Dial.lastLine(c);
        try {
            android.telecom.TelecomManager tm = (android.telecom.TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            for (android.telecom.PhoneAccountHandle h : tm.getCallCapablePhoneAccounts())
                if (id.equals(h.getId())) return h;
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * Nothing of a finished redial may stay in the shade: called when the app comes back up and when a
     * call ends, so a notification from a loop that is no longer running is cleared at once.
     */
    static void sweep(Context c) {
        if (running(c)) return;
        try { ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NID); } catch (Exception ignored) {}
    }

    static void stop(Context c) {
        T.sp(c).edit().remove("ar_number").remove("ar_attempt").remove("ar_account").apply();
        cancelAlarm(c);
        try { ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NID); } catch (Exception ignored) {}
    }

    /**
     * Whether a call that just ended is a reason to try again. The person ending it himself is not:
     * his press is the end of the loop, and nothing dials after it.
     */
    static boolean retryAfter(int cause) {
        return cause != android.telecom.DisconnectCause.LOCAL
                && cause != android.telecom.DisconnectCause.CANCELED;
    }

    /**
     * The Stop on the notification: the loop ends and the try that is still ringing is hung up too,
     * so nothing of the redial keeps going after the press.
     */
    static void stopAndHangUp(Context c) {
        String num = number(c);
        stop(c);
        try {
            if (num == null || num.isEmpty()) return;
            for (android.telecom.Call call : GlassInCallService.live()) {
                if (num.equals(GlassInCallService.numberOf(call))) {
                    try { call.disconnect(); } catch (Throwable ignored) {}
                    break;
                }
            }
        } catch (Throwable ignored) {}
    }

    /** Places one try right now. There is no waiting and no cap: it repeats until it is stopped. */
    static void tick(Context c) {
        String num = number(c);
        if (num.isEmpty()) { stop(c); return; }
        // Never dial on top of a call that is still up: the previous try may still be ringing.
        if (inCall(c)) { notifyState(c); return; }
        int n = attempt(c) + 1;
        T.sp(c).edit().putInt("ar_attempt", n).apply();
        boolean placed = Dial.placeOn(c, num, line(c));
        if (!placed) {                       // no permission, or the line is gone
            stop(c);
            notifyEnded(c, n);
            return;
        }
        notifyState(c);
    }

    /**
     * The call that just ended was one of our tries: go again at once. The small gap only exists so
     * Telecom has released the previous call; anything longer is the waiting Mohamed does not want.
     */
    static void next(Context c) {
        if (!running(c)) return;
        final Context app = c.getApplicationContext();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> tick(app), GAP_MS);
    }

    private static boolean inCall(Context c) {
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (tm == null) return false;
            return Build.VERSION.SDK_INT >= 31 ? tm.isInCall() : tm.isInManagedCall();
        } catch (Exception e) { return false; }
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
                    .setSmallIcon(R.drawable.ic_stat_missed)
                    .setColor(0xFFFF453A)
                    .setContentTitle(Loc.t("Auto redial") + "  " + number(c))
                    .setContentText(String.format(Loc.t("Attempt %d"), Math.max(1, n)))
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
                    .setSmallIcon(R.drawable.ic_stat_missed)
                    .setColor(0xFFFF453A)
                    .setContentTitle(Loc.t("Auto redial stopped"))
                    .setContentText(String.format(Loc.t("%d tries, no answer"), tries))
                    .setAutoCancel(true);
            nm.notify(NID + 1, b.build());
        } catch (Exception ignored) {}
    }
}
