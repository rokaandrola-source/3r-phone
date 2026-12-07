package com.r3.common;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.app.PendingIntent;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * Self-updater shared by every 3R app.
 *
 * Hosting contract - one small JSON file at an https URL:
 * { "versionCode": 5, "versionName": "2027.5", "apkUrl": "https://host/3R_Phone.apk",
 *   "notes": "What's new...", "sha256": "optional hex", "mandatory": false }
 * Every installed copy that can reach the URL sees the new version.
 */
public final class Updater {
    public static class Info { public int code; public String name, url, notes, sha256; public boolean mandatory; }
    public interface CheckCb { void done(Info newer, String error); }
    public interface ProgressCb { void on(long got, long total); }   // total <= 0 when the server sends no size
    public interface DoneCb { void done(File apk, String error, boolean cancelled); }

    /** A download in flight. cancel() stops the transfer and removes the partial file. */
    public static final class Task {
        private volatile boolean cancelled;
        private volatile HttpURLConnection conn;
        public void cancel() {
            cancelled = true;
            HttpURLConnection c = conn;
            if (c != null) { try { c.disconnect(); } catch (Exception ignored) {} }
        }
        public boolean isCancelled() { return cancelled; }
    }

    private static final Handler H = new Handler(Looper.getMainLooper());

    private Updater() {}

    public static int versionCode(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return (int) (Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode);
        } catch (Exception e) { return 0; }
    }

    public static String versionName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return ""; }
    }

    public static String url(Context c, String def) { return c.getSharedPreferences("updater", 0).getString("url", def); }
    public static void setUrl(Context c, String u) { c.getSharedPreferences("updater", 0).edit().putString("url", u).apply(); }
    public static long lastCheck(Context c) { return c.getSharedPreferences("updater", 0).getLong("last", 0); }

    // Snooze: when the user taps "Later" on version X, stay quiet about X for two days, then remind again.
    private static final long SNOOZE_MS = 2L * 24 * 3600 * 1000;
    public static void snooze(Context ctx, int code) {
        ctx.getApplicationContext().getSharedPreferences("updater", 0).edit()
                .putInt("snoozeCode", code).putLong("snoozeAt", System.currentTimeMillis()).apply();
    }
    public static boolean snoozed(Context ctx, int code) {
        android.content.SharedPreferences p = ctx.getApplicationContext().getSharedPreferences("updater", 0);
        return p.getInt("snoozeCode", -1) == code && System.currentTimeMillis() - p.getLong("snoozeAt", 0) < SNOOZE_MS;
    }

    private static String get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Cache-Control", "no-cache");
        if (c.getResponseCode() != 200) throw new Exception("Server answered " + c.getResponseCode());
        BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String l;
        while ((l = br.readLine()) != null) sb.append(l);
        br.close();
        return sb.toString();
    }

    public static void check(Context ctx, String manifestUrl, CheckCb cb) {
        final Context c = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                if (manifestUrl == null || !manifestUrl.startsWith("https://")) throw new Exception("Update address is not set");
                JSONObject j = new JSONObject(get(manifestUrl));
                Info i = new Info();
                i.code = j.getInt("versionCode");
                i.name = j.optString("versionName", String.valueOf(i.code));
                i.url = j.getString("apkUrl");
                i.notes = j.optString("notes", "");
                i.sha256 = j.optString("sha256", "");
                i.mandatory = j.optBoolean("mandatory", false);
                c.getSharedPreferences("updater", 0).edit().putLong("last", System.currentTimeMillis()).apply();
                final Info res = i.code > versionCode(c) ? i : null;
                H.post(() -> cb.done(res, null));
            } catch (Exception e) {
                final String m = e.getMessage() == null ? e.toString() : e.getMessage();
                H.post(() -> cb.done(null, m));
            }
        }, "upd-check").start();
    }

    public static Task download(Context ctx, Info info, ProgressCb p, DoneCb d) {
        final Context c = ctx.getApplicationContext();
        final Task task = new Task();
        new Thread(() -> {
            File f = new File(c.getCacheDir(), "update.apk");
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(info.url).openConnection();
                task.conn = h;
                h.setConnectTimeout(15000);
                h.setReadTimeout(30000);
                if (h.getResponseCode() != 200) throw new Exception("Download failed (" + h.getResponseCode() + ")");
                long total = h.getContentLengthLong(), got = 0, lastPost = 0;
                InputStream in = h.getInputStream();
                OutputStream out = new FileOutputStream(f);
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] buf = new byte[32768];
                int n;
                boolean stopped = false;
                while ((n = in.read(buf)) > 0) {
                    if (task.cancelled) { stopped = true; break; }
                    out.write(buf, 0, n);
                    md.update(buf, 0, n);
                    got += n;
                    long now = System.currentTimeMillis();
                    if (now - lastPost > 120) {
                        lastPost = now;
                        final long g = got, t = total;
                        H.post(() -> p.on(g, t));
                    }
                }
                out.close();
                in.close();
                if (stopped) {
                    f.delete();
                    H.post(() -> d.done(null, null, true));
                    return;
                }
                final long g = got, t = total;
                H.post(() -> p.on(g, t));
                if (total > 0 && got < total) throw new Exception("Download stopped early (" + got + " of " + total + " bytes)");
                if (!info.sha256.isEmpty()) {
                    StringBuilder hex = new StringBuilder();
                    for (byte b : md.digest()) hex.append(String.format("%02x", b));
                    if (!hex.toString().equalsIgnoreCase(info.sha256.trim())) throw new Exception("File check failed (sha256)");
                }
                PackageInfo pi = c.getPackageManager().getPackageArchiveInfo(f.getPath(), 0);
                if (pi == null || !c.getPackageName().equals(pi.packageName)) throw new Exception("This file is not an update for this app");
                H.post(() -> d.done(f, null, false));
            } catch (Exception e) {
                f.delete();
                if (task.cancelled) { H.post(() -> d.done(null, null, true)); return; }
                final String m = e.getMessage() == null ? e.toString() : e.getMessage();
                H.post(() -> d.done(null, m, false));
            } finally {
                task.conn = null;
            }
        }, "upd-download").start();
        return task;
    }

    public static boolean canInstall(Context c) {
        return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
    }

    /** Installs through PackageInstaller; Android shows its normal "Update" confirmation once. */
    public static void install(Context ctx, File apk) throws Exception {
        Context c = ctx.getApplicationContext();
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int id = pi.createSession(sp);
        PackageInstaller.Session s = pi.openSession(id);
        try (OutputStream out = s.openWrite("update.apk", 0, apk.length()); InputStream in = new FileInputStream(apk)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            s.fsync(out);
        }
        Intent i = new Intent(c, InstallReceiver.class).setAction("com.r3.common.INSTALL_RESULT");
        PendingIntent pend = PendingIntent.getBroadcast(c, id, i,
                (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0) | PendingIntent.FLAG_UPDATE_CURRENT);
        s.commit(pend.getIntentSender());
        s.close();
    }
}
