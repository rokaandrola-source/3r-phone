package com.r3.common;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * Once-a-day background update reminder. A daily inexact alarm asks the app's
 * update feed (the same small update.json the in-app updater uses) whether a
 * newer version exists, and if so posts one notification. It repeats every day
 * until the user updates. Tapping it opens the app. Nothing is sent anywhere
 * except the plain GET of the feed.
 */
public final class UpdateReminder extends BroadcastReceiver {
    private static final String ACT = "com.r3.common.UPDATE_REMINDER";
    private static final String PREFS = "r3_update_reminder";
    private static final String CHANNEL = "r3_updates";

    /** Call on every app start; safe to call repeatedly. */
    public static void schedule(Context c, String feedUrl, String appLabel) {
        Context a = c.getApplicationContext();
        a.getSharedPreferences(PREFS, 0).edit().putString("feed", feedUrl).putString("label", appLabel).apply();
        PendingIntent exists = pi(a, PendingIntent.FLAG_NO_CREATE);
        if (exists != null) return;
        AlarmManager am = (AlarmManager) a.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long first = System.currentTimeMillis() + 3L * 3600 * 1000;
        am.setInexactRepeating(AlarmManager.RTC, first, AlarmManager.INTERVAL_DAY, pi(a, 0));
    }

    private static PendingIntent pi(Context a, int extra) {
        Intent i = new Intent(a, UpdateReminder.class).setAction(ACT).setPackage(a.getPackageName());
        return PendingIntent.getBroadcast(a, 7741, i, extra | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onReceive(Context ctx, Intent intent) {
        final Context a = ctx.getApplicationContext();
        String act = intent == null ? null : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(act) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(act)) {
            SharedPreferences p = a.getSharedPreferences(PREFS, 0);
            String feed = p.getString("feed", "");
            if (!feed.isEmpty()) schedule(a, feed, p.getString("label", ""));
            return;
        }
        final PendingResult pr = goAsync();
        new Thread(() -> {
            try { check(a); } catch (Exception ignored) {} finally { pr.finish(); }
        }, "r3-upd-reminder").start();
    }

    private static void check(Context a) throws Exception {
        SharedPreferences p = a.getSharedPreferences(PREFS, 0);
        String feed = p.getString("feed", "");
        if (!feed.startsWith("https://")) return;
        HttpURLConnection con = (HttpURLConnection) new URL(feed).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(15000);
        con.setRequestProperty("Cache-Control", "no-cache");
        if (con.getResponseCode() != 200) return;
        BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String l;
        while ((l = br.readLine()) != null) sb.append(l);
        br.close();
        JSONObject j = new JSONObject(sb.toString());
        int code = j.getInt("versionCode");
        String name = j.optString("versionName", String.valueOf(code));
        @SuppressWarnings("deprecation")
        int mine = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
        if (code <= mine) return;
        notifyUser(a, p.getString("label", "App"), name);
    }

    private static void notifyUser(Context a, String label, String ver) {
        NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Updates", NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent open = a.getPackageManager().getLaunchIntentForPackage(a.getPackageName());
        PendingIntent tap = open == null ? null
                : PendingIntent.getActivity(a, 7742, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        boolean ar = "ar".equals(Locale.getDefault().getLanguage());
        String title = ar ? "يتوفر تحديث جديد" : "Update available";
        String text = ar ? (label + " " + ver + " جاهز. افتح التطبيق للتحديث.")
                         : (label + " " + ver + " is ready. Open the app to update.");
        android.app.Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26
                ? new android.app.Notification.Builder(a, CHANNEL) : new android.app.Notification.Builder(a);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(title).setContentText(text)
                .setAutoCancel(true);
        if (tap != null) b.setContentIntent(tap);
        try { nm.notify(7743, b.build()); } catch (Exception ignored) {}
    }
}
