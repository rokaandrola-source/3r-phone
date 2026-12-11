package com.r3.phone;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;

/**
 * A silenced phone (Do Not Disturb, silent or vibrate) is why a second call from the same person
 * never rings. With Do Not Disturb access the app can lift that while the call rings and put the
 * phone back exactly as it was. Without the access it does nothing at all.
 */
final class Silence {

    /** "interruptionFilter,ringerMode" as the user had it. Kept in prefs so a crash cannot leave the phone un-silenced. */
    private static final String K = "silenceSaved";
    /** A call cannot ring forever: never leave the phone out of Do Not Disturb for longer than this. */
    private static final long MAX_MS = 45000L;

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Context app;
    private static final Runnable BACK = new Runnable() { @Override public void run() { restore(app); } };

    private Silence() {}

    /** Sends him to the one system screen that grants this, with the reason already on screen. */
    static void ask(android.app.Activity a) {
        try {
            // The list of apps with this access; 3R Phone is in it because it declares the permission.
            a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            android.widget.Toast.makeText(a, com.r3.common.Loc.t("Turn on 3R Phone under \"Do Not Disturb access\""), android.widget.Toast.LENGTH_LONG).show();
        } catch (Exception ignored) {}
    }

    static boolean allowed(Context c) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            return nm != null && nm.isNotificationPolicyAccessGranted();
        } catch (Exception e) { return false; }
    }

    /** True when the phone would swallow a call right now. */
    static boolean silenced(Context c) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm != null && nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL) return true;
            AudioManager am = c.getSystemService(AudioManager.class);
            return am != null && am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL;
        } catch (Exception e) { return false; }
    }

    /** Let this call be heard, remembering how the phone was set. */
    static void lift(Context c) {
        if (c == null || !allowed(c)) return;
        app = c.getApplicationContext();
        try {
            NotificationManager nm = app.getSystemService(NotificationManager.class);
            AudioManager am = app.getSystemService(AudioManager.class);
            if (nm == null) return;
            if (T.sp(app).getString(K, null) == null) {
                int f = nm.getCurrentInterruptionFilter();
                int r = am == null ? -1 : am.getRingerMode();
                T.sp(app).edit().putString(K, f + "," + r).apply();
            }
            if (nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL)
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
            if (am != null && am.getRingerMode() == AudioManager.RINGER_MODE_SILENT)
                am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
            H.removeCallbacks(BACK);
            H.postDelayed(BACK, MAX_MS);
            alarm(MAX_MS);            // the process can die before that: the phone still goes back on time
        } catch (Exception ignored) {}
    }

    private static void alarm(long inMs) {
        try {
            android.app.AlarmManager am = app.getSystemService(android.app.AlarmManager.class);
            if (am == null) return;
            am.set(android.app.AlarmManager.RTC, System.currentTimeMillis() + inMs, pi());
        } catch (Exception ignored) {}
    }

    private static android.app.PendingIntent pi() {
        android.content.Intent i = new android.content.Intent(app, AutoRedialReceiver.class)
                .setAction("com.r3.phone.SILENCE_BACK");
        return android.app.PendingIntent.getBroadcast(app, 9, i,
                android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Puts the phone back the way the user had it. Safe to call when nothing was lifted. */
    static void restore(Context c) {
        if (c != null) app = c.getApplicationContext();
        if (app == null) return;
        String saved;
        try { saved = T.sp(app).getString(K, null); } catch (Exception e) { return; }
        if (saved == null) { H.removeCallbacks(BACK); return; }
        try { T.sp(app).edit().remove(K).apply(); } catch (Exception ignored) {}
        H.removeCallbacks(BACK);
        try {
            android.app.AlarmManager am = app.getSystemService(android.app.AlarmManager.class);
            if (am != null) am.cancel(pi());
        } catch (Exception ignored) {}
        try {
            String[] p = saved.split(",");
            int f = Integer.parseInt(p[0]);
            int r = p.length > 1 ? Integer.parseInt(p[1]) : -1;
            NotificationManager nm = app.getSystemService(NotificationManager.class);
            AudioManager am = app.getSystemService(AudioManager.class);
            if (nm != null && f >= 0 && nm.getCurrentInterruptionFilter() != f) nm.setInterruptionFilter(f);
            if (am != null && r >= 0 && am.getRingerMode() != r) am.setRingerMode(r);
        } catch (Exception ignored) {}
    }
}
