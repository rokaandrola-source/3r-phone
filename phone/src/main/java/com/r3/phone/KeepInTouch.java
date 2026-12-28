package com.r3.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CallLog;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.List;

/**
 * «كلم فلان»: a person, and how often the phone should remind about them.
 *
 * <p>The last call to the number comes from the call log, so nothing has to be kept in step: when
 * the gap since that call is longer than the interval, the person is due. One notification a day at
 * most for each person, and its button dials them straight away. With more than one due, one
 * notification carries the list and the tap asks which of them first.</p>
 */
final class KeepInTouch {

    static final String PREFIX = "keep_";
    static final String NAME = "keepName_";
    static final int NID = 82;
    static final int[] DAYS = {1, 2, 3, 7, 14, 30};

    private KeepInTouch() {}

    static List<String> numbers(Context c) {
        List<String> out = new ArrayList<>();
        for (String k : T.sp(c).getAll().keySet()) {
            if (!k.startsWith(PREFIX)) continue;
            Object v = T.sp(c).getAll().get(k);
            if (v instanceof Integer) out.add(k.substring(PREFIX.length()));
        }
        return out;
    }

    static int days(Context c, String number) {
        return T.sp(c).getInt(PREFIX + G.key(number), 0);
    }

    static String name(Context c, String number) {
        String saved = T.sp(c).getString(NAME + G.key(number), "");
        if (saved != null && !saved.trim().isEmpty()) return saved;
        String n = G.name(c, number);
        return n == null ? "" : n;
    }

    static void set(Context c, String number, String name, int everyDays) {
        String k = G.key(number);
        if (k.isEmpty() || everyDays < 1) return;
        T.sp(c).edit().putInt(PREFIX + k, everyDays)
                .putString(NAME + k, name == null ? "" : name).apply();
    }

    static void remove(Context c, String number) {
        String k = G.key(number);
        T.sp(c).edit().remove(PREFIX + k).remove(NAME + k).remove("keepDone_" + k).apply();
    }

    /** When this number was last called, from the log; 0 when it never was. */
    static long lastCall(Context c, String number) {
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.DATE}, CallLog.Calls.NUMBER + "=?",
                    new String[]{number}, CallLog.Calls.DATE + " DESC");
            if (cur != null && cur.moveToFirst()) return cur.getLong(0);
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return 0;
    }

    /** The people whose gap is longer than what they asked for. */
    static List<String> due(Context c) {
        List<String> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (String number : numbers(c)) {
            int every = days(c, number);
            if (every < 1) continue;
            long last = lastCall(c, number);
            if (last == 0 || now - last >= every * 24L * 3600L * 1000L) out.add(number);
        }
        return out;
    }

    /** Once a day: say who is waiting. */
    static void check(Context c) {
        if (c == null) return;
        long today = Stats.dayStart(System.currentTimeMillis());
        List<String> todo = new ArrayList<>();
        for (String number : due(c)) {
            if (T.sp(c).getLong("keepDone_" + G.key(number), 0) >= today) continue;
            todo.add(number);
        }
        if (todo.isEmpty()) return;
        for (String number : todo) {
            T.sp(c).edit().putLong("keepDone_" + G.key(number), today).apply();
        }
        post(c, todo);
    }

    private static void post(Context c, List<String> numbers) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel("calls", Loc.t("Calls"),
                    NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);

            String title;
            String text;
            PendingIntent action;
            if (numbers.size() == 1) {
                String number = numbers.get(0);
                String name = name(c, number);
                title = name.isEmpty() ? number : name;
                text = Loc.t("You asked to call") + " · " + Loc.t("every") + " " + days(c, number) + " " + Loc.t("days");
                action = PendingIntent.getBroadcast(c, 41,
                        new Intent(c, CallActionReceiver.class).setAction(GlassInCallService.ACTION_CALLBACK)
                                .putExtra("number", number).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            } else {
                StringBuilder names = new StringBuilder();
                for (String number : numbers) {
                    if (names.length() > 0) names.append(" · ");
                    String name = name(c, number);
                    names.append(name.isEmpty() ? number : name);
                }
                title = numbers.size() + " " + Loc.t("waiting for your call");
                text = names.toString();
                action = PendingIntent.getActivity(c, 42,
                        new Intent(c, DialerActivity.class).putExtra("dueCalls", true)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            }

            Notification n = new Notification.Builder(c, "calls")
                    .setSmallIcon(android.R.drawable.sym_action_call)
                    .setColor(0xFF0A84FF)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setAutoCancel(true)
                    .setContentIntent(action)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.sym_action_call),
                            Loc.t("Call them"), action).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }

    /** The chooser when more than one person is due: who first? */
    static void choose(android.app.Activity a) {
        final List<String> list = due(a);
        if (list.isEmpty()) return;
        final String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            String number = list.get(i);
            String name = name(a, number);
            labels[i] = (name.isEmpty() ? number : name + " · " + number);
        }
        new android.app.AlertDialog.Builder(a)
                .setTitle(Loc.t("Who do you want to call?"))
                .setItems(labels, (d, w) -> {
                    Dial.call(a, list.get(w));
                    try {
                        NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
                        if (nm != null) nm.cancel(NID);
                    } catch (Exception ignored) {}
                })
                .setNegativeButton(Loc.t("Close"), null)
                .show();
    }

    static String intervalText(Context c, int days) {
        if (days == 1) return Loc.t("Every day");
        if (days == 2) return Loc.t("Every two days");
        if (days == 7) return Loc.t("Every week");
        if (days == 30) return Loc.t("Every month");
        return Loc.t("Every") + " " + days + " " + Loc.t("days");
    }

    static Uri phoneUri() { return CallLog.Calls.CONTENT_URI; }
}
