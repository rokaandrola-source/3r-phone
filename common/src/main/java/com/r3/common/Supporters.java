package com.r3.common;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Top Supporters, shared by every 3R app.
 *
 * One small JSON file next to update.json on the release page:
 * { "supporters": [ {"name": "Ahmed S.", "amount": 250}, {"name": "فاعل خير", "amount": 100} ] }
 * Only a display name and an amount — never a phone number or an email.
 * Editing that file updates the list in every installed app, no app update needed.
 */
public final class Supporters {
    public static class Entry { public String name; public long amount; }
    /** ok is false when nothing could be fetched and there is no cached list to fall back on. */
    public interface Cb { void done(List<Entry> list, boolean ok); }

    private static final Handler H = new Handler(Looper.getMainLooper());

    private Supporters() {}

    /** The last list we managed to download (empty until the first successful fetch). */
    public static List<Entry> cached(Context ctx) {
        return parseJson(ctx.getApplicationContext().getSharedPreferences("supporters", 0).getString("json", ""));
    }

    /** The list bundled in the APK: the seed used until the first successful fetch. */
    public static List<Entry> seed(Context ctx) {
        try {
            java.io.InputStream in = ctx.getAssets().open("supporters.json");
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return parseJson(bo.toString("UTF-8"));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** Downloads the list and caches it; the callback always runs on the main thread. */
    public static void load(Context ctx, String url, Cb cb) {
        final Context c = ctx.getApplicationContext();
        final List<Entry> cache = cached(c);
        if (!cache.isEmpty()) H.post(() -> cb.done(cache, true));
        new Thread(() -> {
            String body = fetch(url, 0);
            final List<Entry> fresh = body == null ? null : parseJson(body);
            // An empty list is an answer, not a failure: the page has nobody to show yet, and that
            // must not read as "the list could not be loaded".
            final boolean valid = fresh != null && body.contains("\"supporters\"");
            if (valid) c.getSharedPreferences("supporters", 0).edit().putString("json", body).apply();
            final List<Entry> out = valid ? fresh : cache;
            final boolean ok = valid || !cache.isEmpty();
            H.post(() -> cb.done(out, ok));
        }, "supporters").start();
    }

    /** GET with manual redirect handling, so a Google-hosted endpoint works on every Android version. */
    private static String fetch(String url, int depth) {
        if (depth > 3) return null;
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(10000);
            h.setReadTimeout(15000);
            h.setInstanceFollowRedirects(true);
            h.setRequestProperty("Cache-Control", "no-cache");
            int code = h.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = h.getHeaderField("Location");
                h.disconnect();
                return loc == null ? null : fetch(loc, depth + 1);
            }
            if (code != 200) { h.disconnect(); return null; }
            BufferedReader br = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String l;
            while ((l = br.readLine()) != null) sb.append(l);
            br.close();
            h.disconnect();
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static List<Entry> parseJson(String json) {
        List<Entry> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONObject(json).getJSONArray("supporters");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Entry e = new Entry();
                e.name = o.optString("name", "").trim();
                e.amount = o.optLong("amount", 0);
                if (!e.name.isEmpty()) out.add(e);
            }
            Collections.sort(out, (a, b) -> Long.compare(b.amount, a.amount));
        } catch (Exception ignored) {}
        return out;
    }
}
