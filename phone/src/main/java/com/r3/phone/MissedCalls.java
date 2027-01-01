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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A call that rang and was never answered has to leave a way back.
 *
 * <p>Two paths end up here: the system's own
 * {@link TelecomManager#ACTION_SHOW_MISSED_CALLS_NOTIFICATION} broadcast, which is how Android tells
 * the default dialer to show a missed-call notification, and the in-call service itself when a
 * ringing call goes away. Both describe the same call, so the notification is keyed by the number
 * and the time the call started, and posted once.</p>
 *
 * <p>Every missed call that is still waiting is kept in one list, and the shade entry is drawn from
 * that list: the newest call is the title, the rest are lines under it, and the number on the icon's
 * badge is how many are waiting. Opening the log, calling the person back, or tapping the notice
 * takes the entry and the badge away.</p>
 */
public final class MissedCalls extends BroadcastReceiver {

    /** The same notification slot the ringing call used: it turns into this one instead of vanishing. */
    static final int NID = 77;

    /** Tapping the shade entry: the list is dealt with and the log opens. */
    static final String ACTION_CLEAR = "com.r3.phone.MISSED_CLEAR";

    /** Midnight: the entry belongs to the day it was posted on, so it is redrawn from that day only. */
    static final String ACTION_TICK = "com.r3.phone.MISSED_TICK";

    /**
     * A channel of its own, with a new id: a channel's settings belong to the system once created,
     * so an older build's channel could keep a badge or colour choice this build never made.
     */
    static final String CHANNEL = "missed_calls_v2";

    /** A repeated post for the same call is the same call, even when the two paths disagree by seconds. */
    private static final long SAME_CALL_WINDOW_MS = 60_000L;
    private static final int KEEP = 8;
    private static final int MAX = 8;

    /** The calls still waiting in the shade: number, started-at, key. Newest first. */
    private static final String STORE = "missedShade";

    private static final String[] lastKeys = new String[KEEP];
    private static int lastAt;

    @Override public void onReceive(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        Context c = ctx.getApplicationContext();
        String action = i.getAction();
        if (ACTION_TICK.equals(action)) {
            List<String[]> list = load(c);          // loading drops yesterday by itself
            save(c, list);
            show(c, list);
            return;
        }
        if (ACTION_CLEAR.equals(action)) {
            clear(c);
            try {
                c.startActivity(new Intent(c, DialerActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
            } catch (Exception ignored) {}
            return;
        }
        if (!TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION.equals(action)) return;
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
            List<String[]> list = load(c);
            String key = G.key(number) + "|" + when;
            for (Iterator<String[]> it = list.iterator(); it.hasNext(); ) {
                if (key.equals(it.next()[2])) it.remove();
            }
            list.add(0, new String[]{number, String.valueOf(when), key});
            while (list.size() > MAX) list.remove(list.size() - 1);
            save(c, list);
            show(c, list);
            armMidnight(c);
            Reminder.schedule(c, number, when);   // the nudge comes later, if nothing happens
        } catch (Exception ignored) {}
    }

    /**
     * Draws the shade entry and the badge from the calls still waiting, or takes both away when the
     * list is empty. Nothing here reads past the end of the list: one call, many, or none.
     */
    private static void show(Context c, List<String[]> list) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (list == null || list.isEmpty()) {
            nm.cancel(NID);
            return;
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                com.r3.common.Loc.t("Calls"), NotificationManager.IMPORTANCE_HIGH);
        ch.setShowBadge(true);
        ch.setDescription(com.r3.common.Loc.t("Missed calls and the reminders about them"));
        nm.createNotificationChannel(ch);
        // The old channel is no longer used by this notice. It is removed once, so a setting the
        // system kept for it cannot follow the app; a notice still live in it is not touched twice.
        try {
            android.content.SharedPreferences p = c.getSharedPreferences("missedChannels", 0);
            if (!p.getBoolean("cleaned", false)) {
                nm.deleteNotificationChannel("calls");
                p.edit().putBoolean("cleaned", true).apply();
            }
        } catch (Exception ignored) {}

        String[] newest = list.get(0);
        String number = newest[0];
        long when = parse(newest[1]);
        boolean priv = Private.anonymous(c, number);
        String name = priv ? com.r3.common.Loc.t("Private Number") : G.name(c, number);
        String title = name == null || name.isEmpty() ? (priv ? com.r3.common.Loc.t("Private Number") : number) : name;
        String text = com.r3.common.Loc.t("Missed call") + (priv ? "" : "  \u2022  " + com.r3.common.Numbers.show(number));

        Notification.InboxStyle style = new Notification.InboxStyle();
        for (String line : lines(c, list)) style.addLine(line);

        PendingIntent open = PendingIntent.getBroadcast(c, 4,
                new Intent(c, MissedCalls.class).setAction(ACTION_CLEAR)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent back = PendingIntent.getBroadcast(c, 5,
                new Intent(c, CallActionReceiver.class)
                        .setAction(GlassInCallService.ACTION_CALLBACK)
                        .putExtra("number", number)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder b = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_missed)
                .setLargeIcon(android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_stat_big))
                .setColor(0xFFFF453A)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(Notification.CATEGORY_MISSED_CALL)
                .setAutoCancel(true)
                .setShowWhen(true)
                .setWhen(when)
                .setNumber(list.size())
                .setStyle(style)
                .setContentIntent(open)
                .addAction(new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_call),
                        com.r3.common.Loc.t("Call back"), back).build())
                .addAction(new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_stat_missed),
                        com.r3.common.Loc.t("Open"), open).build());
        if (list.size() > 1) {
            b.setSubText(list.size() + " " + com.r3.common.Loc.t("missed calls"));
        }
        nm.notify(NID, b.build());
    }

    /**
     * The lines under the entry, newest first: who called and when, five at most, then a count of the
     * rest. Empty in, empty out - nothing here reads past the end of the list.
     */
    static String[] lines(Context c, List<String[]> list) {
        if (list == null || list.isEmpty()) return new String[0];
        List<String> out = new ArrayList<>();
        for (String[] e : list) {
            if (e == null || e.length < 2) continue;
            if (out.size() == 5) break;
            boolean p = Private.anonymous(c, e[0]);
            String n2 = p ? com.r3.common.Loc.t("Private Number") : G.name(c, e[0]);
            String who = n2 == null || n2.isEmpty() ? (p ? com.r3.common.Loc.t("Private Number") : com.r3.common.Numbers.show(e[0])) : n2;
            out.add(who + "  \u00b7  " + clock(c, parse(e[1])));
        }
        if (list.size() > out.size()) out.add("+" + (list.size() - out.size()));
        return out.toArray(new String[0]);
    }

    /** The log was opened: nothing in it is waiting any more, so the entry and the badge go. */
    static void clear(Context ctx) {
        if (ctx == null) return;
        try {
            Context c = ctx.getApplicationContext();
            save(c, new ArrayList<>());
            forget();
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NID);
        } catch (Exception ignored) {}
    }

    /** This number was called back: its line goes, and the entry stays only for the others. */
    static void clearFor(Context ctx, String number) {
        if (ctx == null || number == null) return;
        try {
            Context c = ctx.getApplicationContext();
            List<String[]> list = load(c);
            String key = G.key(number);
            boolean changed = false;
            for (Iterator<String[]> it = list.iterator(); it.hasNext(); ) {
                if (key.equals(G.key(it.next()[0]))) { it.remove(); changed = true; }
            }
            if (!changed) return;
            save(c, list);
            show(c, list);
        } catch (Exception ignored) {}
    }

    /** How many calls are waiting in the shade. */
    static int waiting(Context ctx) {
        if (ctx == null) return 0;
        try { return load(ctx.getApplicationContext()).size(); } catch (Exception e) { return 0; }
    }

    private static List<String[]> load(Context c) {
        List<String[]> out = new ArrayList<>();
        final long midnight = todayStart();
        String all = c.getSharedPreferences(STORE, 0).getString("list", "");
        if (all == null || all.isEmpty()) return out;
        for (String line : all.split("\n")) {
            String[] parts = line.split("\t");
            if (parts.length < 3) continue;                 // a half-written line is no line at all
            if (parse(parts[1]) < midnight) continue;       // yesterday's call is not today's notice
            out.add(new String[]{parts[0], parts[1], parts[2]});
        }
        return out;
    }

    private static void save(Context c, List<String[]> list) {
        StringBuilder b = new StringBuilder();
        for (String[] e : list) {
            if (e == null || e.length < 3) continue;
            if (b.length() > 0) b.append('\n');
            b.append(e[0]).append('\t').append(e[1]).append('\t').append(e[2]);
        }
        c.getSharedPreferences(STORE, 0).edit().putString("list", b.toString()).apply();
    }

    /** The first instant of the day on this phone: the notice counts from midnight, not from always. */
    static long todayStart() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    /** One wake at the next midnight, so a notice never carries yesterday into today. */
    private static void armMidnight(Context c) {
        try {
            android.app.AlarmManager am = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            PendingIntent pi = PendingIntent.getBroadcast(c, 6,
                    new Intent(c, MissedCalls.class).setAction(ACTION_TICK),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            long at = todayStart() + 24L * 60L * 60L * 1000L + 2_000L;
            am.setAndAllowWhileIdle(android.app.AlarmManager.RTC, at, pi);
        } catch (Exception ignored) {}
    }

    private static long parse(String s) {
        try { return Long.parseLong(s); } catch (Exception e) { return System.currentTimeMillis(); }
    }

    private static String clock(Context c, long when) {
        try { return android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date(when)); }
        catch (Exception e) { return ""; }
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

    /** Starts the repeated-call guard from nothing, after the shade has been emptied. */
    static synchronized void forget() {
        for (int i = 0; i < lastKeys.length; i++) lastKeys[i] = null;
        lastAt = 0;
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
