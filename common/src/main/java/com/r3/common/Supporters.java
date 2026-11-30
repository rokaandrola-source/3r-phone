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
    public interface Cb { void done(List<Entry> list); }

    private static final Handler H = new Handler(Looper.getMainLooper());

    private Supporters() {}

    /** The last list we managed to download (empty until the first successful fetch). */
    public static List<Entry> cached(Context ctx) {
        return parse(ctx.getApplicationContext().getSharedPreferences("supporters", 0).getString("json", ""));
    }

    /** Downloads the list and caches it; the callback always runs on the main thread. */
    public static void load(Context ctx, String url, Cb cb) {
        final Context c = ctx.getApplicationContext();
        List<Entry> cache = cached(c);
        if (!cache.isEmpty()) H.post(() -> cb.done(cache));
        new Thread(() -> {
            List<Entry> fresh = null;
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
                h.setConnectTimeout(10000);
                h.setReadTimeout(15000);
                h.setRequestProperty("Cache-Control", "no-cache");
                if (h.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(h.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String l;
                    while ((l = br.readLine()) != null) sb.append(l);
                    br.close();
                    fresh = parse(sb.toString());
                    c.getSharedPreferences("supporters", 0).edit().putString("json", sb.toString()).apply();
                }
            } catch (Exception ignored) {}
            final List<Entry> res = fresh;
            H.post(() -> { if (res != null) cb.done(res); });
        }, "supporters").start();
    }

    private static List<Entry> parse(String json) {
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
