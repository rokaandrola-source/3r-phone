package com.r3.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.provider.CallLog;
import android.telecom.TelecomManager;

import com.r3.common.G;

/**
 * A call that rang and was never answered has to leave a way back.
 *
 * <p>Two paths end up here: the system's own
 * {@link TelecomManager#ACTION_SHOW_MISSED_CALLS_NOTIFICATION} broadcast, which is how Android tells
 * the default dialer to show a missed-call notification, and the in-call service itself when a
 * ringing call goes away. Both describe the same call, so the notification is keyed by the number
 * and the time the call started, and posted once.</p>
 */
public final class MissedCalls extends BroadcastReceiver {

    /** The same notification slot the ringing call used: it turns into this one instead of vanishing. */
    static final int NID = 77;

    /** A repeated post for the same call is the same call, even when the two paths disagree by seconds. */
    private static final long SAME_CALL_WINDOW_MS = 60_000L;
    private static final int KEEP = 8;
    private static final String[] lastKeys = new String[KEEP];
    private static int lastAt;

    @Override public void onReceive(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        if (!TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION.equals(i.getAction())) return;
        Context c = ctx.getApplicationContext();
        String num = numberFrom(i.getExtras());
        long when = 0;
        if (num.isEmpty()) {
            String[] latest = latestMissed(c);
            num = latest[0];
            when = Long.parseLong(latest[1]);
        }
        if (!num.isEmpty()) post(c, num, when);
    }

    /**
     * Puts the missed call in the shade with the number and a direct call-back button.
     * {@code startedAt} is the moment the call started ringing; 0 means "just now".
     */
    static void post(Context ctx, String number, long startedAt) {
        if (number == null || number.trim().isEmpty()) return;
        final Context c = ctx.getApplicationContext();
        long when = startedAt > 0 ? startedAt : System.currentTimeMillis();
        if (!claim(number, when)) return;                  // the other path already posted this call
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel("calls",
                    com.r3.common.Loc.t("Calls"), NotificationManager.IMPORTANCE_HIGH);
            ch.setShowBadge(true);
            nm.createNotificationChannel(ch);

            // A private number never names itself, not even in the missed-call notice.
            boolean priv = Private.anonymous(c, number);
            String name = priv ? com.r3.common.Loc.t("Private Number") : G.name(c, number);
            PendingIntent open = PendingIntent.getActivity(c, 4,
                    new Intent(c, DialerActivity.class).setData(Uri.fromParts("tel", number, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent back = PendingIntent.getBroadcast(c, 5,
                    new Intent(c, CallActionReceiver.class)
                            .setAction(GlassInCallService.ACTION_CALLBACK)
                            .putExtra("number", number)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            Notification n = new Notification.Builder(c, "calls")
                    .setSmallIcon(android.R.drawable.sym_action_call)
                    .setColor(0xFFFF453A)
                    .setContentTitle(name == null || name.isEmpty() ? (priv ? com.r3.common.Loc.t("Private Number") : number) : name)
                    .setContentText(com.r3.common.Loc.t("Missed call") + (priv ? "" : "  \u2022  " + number))
                    .setCategory(Notification.CATEGORY_MISSED_CALL)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(true)
                    .setWhen(when)
                    .setContentIntent(open)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.sym_action_call),
                            com.r3.common.Loc.t("Call back"), back).build())
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_view),
                            com.r3.common.Loc.t("Open"), open).build())
                    .build();
            nm.notify(NID, n);
            Reminder.schedule(c, number, when);   // the nudge comes later, if nothing happens
        } catch (Exception ignored) {}
    }

    /**
     * Whether a call that just left the list is a missed call. It has to have come in ringing, never
     * have connected, and not have been refused by the user or picked up somewhere else.
     */
    static boolean countsAsMissed(boolean wasIncoming, boolean wasReal, int disconnectCause) {
        if (!wasIncoming || wasReal) return false;
        return disconnectCause != android.telecom.DisconnectCause.REJECTED
                && disconnectCause != android.telecom.DisconnectCause.LOCAL
                && disconnectCause != android.telecom.DisconnectCause.ANSWERED_ELSEWHERE;
    }

    /** True the first time this call is posted; false when the other path got there first. */
    private static synchronized boolean claim(String number, long when) {
        String key = G.key(number) + "|" + when;
        for (String k : lastKeys) {
            if (k == null) continue;
            int bar = k.lastIndexOf('|');
            if (bar < 0) continue;
            if (!k.substring(0, bar).equals(G.key(number))) continue;
            long t;
            try { t = Long.parseLong(k.substring(bar + 1)); } catch (Exception e) { continue; }
            if (Math.abs(t - when) <= SAME_CALL_WINDOW_MS) return false;
        }
        lastKeys[lastAt % KEEP] = key;
        lastAt++;
        return true;
    }

    /** The newest missed call in the system log: {number, date}. Empty strings when there is none. */
    private static String[] latestMissed(Context c) {
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.NUMBER, CallLog.Calls.DATE},
                    CallLog.Calls.TYPE + "=" + CallLog.Calls.MISSED_TYPE + " AND " + CallLog.Calls.DATE + ">?",
                    new String[]{String.valueOf(System.currentTimeMillis() - 10 * 60_000L)},
                    CallLog.Calls.DATE + " DESC");
            if (cur != null && cur.moveToFirst()) {
                String num = cur.getString(0) == null ? "" : cur.getString(0);
                return new String[]{num, String.valueOf(cur.getLong(1))};
            }
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return new String[]{"", "0"};
    }

    /** The broadcast does not always carry the number, and its extras have changed across versions. */
    private static String numberFrom(Bundle b) {
        if (b == null) return "";
        for (String k : b.keySet()) {
            String s = tel(b.get(k));
            if (!s.isEmpty()) return s;
        }
        return "";
    }

    private static String tel(Object v) {
        if (v instanceof Uri) {
            Uri u = (Uri) v;
            return "tel".equals(u.getScheme()) && u.getSchemeSpecificPart() != null ? u.getSchemeSpecificPart() : "";
        }
        if (v instanceof String) {
            String s = (String) v;
            if (s.startsWith("tel:")) return s.substring(4);
            return "";
        }
        if (v instanceof Parcelable[]) {
            for (Parcelable p : (Parcelable[]) v) {
                String s = tel(p);
                if (!s.isEmpty()) return s;
            }
        }
        return "";
    }
}
