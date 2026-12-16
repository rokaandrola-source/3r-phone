package com.r3.common;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;

/**
 * Anonymous usage count: one install ping and one open ping per launch.
 *
 * Nothing personal leaves the phone: no number, no contacts, no account — only a random
 * id made on this device, the app version and the kind of ping. The user can switch it off
 * in Settings ("Send anonymous usage count"), and when it is off nothing is sent.
 */
public final class Stats {
    /** Apps Script web app (doPost). Empty string turns counting off for every build. */
    public static final String ENDPOINT = "https://script.google.com/macros/s/AKfycbyj4PaZCvHgxqYMxTrKx_5IJCxJratDA1P0_xjYrBPlCu-7qqX6K7iXfu7PfaU3wg1PBQ/exec";

    private static final String PREFS = "stats";
    private static final String K_ON = "on";
    private static final String K_ID = "id";
    private static final String K_INSTALL_SENT = "installSent";

    private Stats() {}

    /** On by default; the Settings switch ("Send anonymous usage count") turns it off. */
    public static boolean enabled(Context c) {
        return c.getApplicationContext().getSharedPreferences("phone", 0).getBoolean("usageCount", true);
    }

    public static void setEnabled(Context c, boolean on) {
        c.getApplicationContext().getSharedPreferences("phone", 0).edit().putBoolean("usageCount", on).apply();
    }

    /** The random per-install id. Never derived from the phone or the user. */
    public static String id(Context c) {
        SharedPreferences p = prefs(c);
        String id = p.getString(K_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
            p.edit().putString(K_ID, id).apply();
        }
        return id;
    }

    /** Call once when the app opens. Sends the install ping the first time, then an open ping. */
    public static void ping(Context ctx, String version) {
        if (ENDPOINT == null || ENDPOINT.isEmpty() || !enabled(ctx)) return;
        final SharedPreferences p = prefs(ctx);
        final boolean install = !p.getBoolean(K_INSTALL_SENT, false);
        final String id = id(ctx);
        final String v = version == null ? "" : version;
        // The only three things that leave the phone: an anonymous id, the version, the config revision.
        final int seen = Config.cached(ctx).rev;
        new Thread(() -> {
            if (install && send("{\"kind\":\"install\",\"id\":\"" + id + "\",\"v\":\"" + v + "\"}")) {
                p.edit().putBoolean(K_INSTALL_SENT, true).apply();
            }
            send("{\"kind\":\"open\",\"id\":\"" + id + "\",\"v\":\"" + v + "\",\"seen\":" + seen + "}");
        }).start();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, 0);
    }

    private static boolean send(String body) {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(ENDPOINT).openConnection();
            h.setConnectTimeout(8000);
            h.setReadTimeout(12000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "text/plain;charset=utf-8");
            OutputStream os = h.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
            int code = h.getResponseCode();
            h.disconnect();
            return code >= 200 && code < 400;
        } catch (Exception ignored) {
            return false;
        }
    }
}
