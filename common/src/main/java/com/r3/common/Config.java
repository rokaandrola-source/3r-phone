package com.r3.common;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * The small config document every 3R app pulls on launch.
 *
 * The admin app publishes it; a phone applies it the next time the app opens. Everything here is
 * optional: a missing or broken document leaves the app exactly as it was.
 */
public final class Config {
    public interface Cb { void done(boolean changed); }

    private static final String PREFS = "config";

    public int rev;
    public String announceId, announceTitle, announceBody, announceLink;
    public String releaseVersion, releaseUrl;
    public int releaseCode;
    public String themeJson;
    public List<Supporters.Entry> supporters = new ArrayList<>();

    public static Config cached(Context c) {
        return parse(prefs(c).getString("json", ""));
    }

    /** Downloads the document, keeps it if it is newer, and calls back on a worker thread. */
    public static void refresh(Context ctx, String url, Cb cb) {
        final Context c = ctx.getApplicationContext();
        final int before = cached(c).rev;
        boolean changed = false;
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(8000);
            h.setReadTimeout(12000);
            h.setRequestProperty("Cache-Control", "no-cache");
            if (h.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = br.readLine()) != null) sb.append(l);
                br.close();
                String body = sb.toString();
                Config fresh = parse(body);
                if (fresh.rev >= before && fresh.rev > 0) {
                    prefs(c).edit().putString("json", body).apply();
                    changed = fresh.rev != before;
                }
            }
            h.disconnect();
        } catch (Exception ignored) {}
        if (cb != null) cb.done(changed);
    }

    static Config parse(String json) {
        Config cfg = new Config();
        if (json == null || json.trim().isEmpty()) return cfg;
        try {
            JSONObject o = new JSONObject(json);
            cfg.rev = o.optInt("rev", 0);
            JSONObject a = o.optJSONObject("announce");
            if (a != null) {
                cfg.announceId = a.optString("id", "");
                cfg.announceTitle = a.optString("title", "");
                cfg.announceBody = a.optString("body", "");
                cfg.announceLink = a.optString("link", "");
            }
            JSONObject r = o.optJSONObject("release");
            if (r != null) {
                cfg.releaseVersion = r.optString("version", "");
                cfg.releaseUrl = r.optString("url", "");
                cfg.releaseCode = r.optInt("code", 0);   // integer build number, never compare strings
            }
            JSONObject t = o.optJSONObject("theme");
            if (t != null) cfg.themeJson = t.toString();
            JSONArray s = o.optJSONArray("supporters");
            if (s != null) for (int i = 0; i < s.length(); i++) {
                JSONObject e = s.optJSONObject(i);
                if (e == null) continue;
                Supporters.Entry en = new Supporters.Entry();
                en.name = e.optString("name", "");
                en.amount = e.optLong("amount", 0);
                if (!en.name.isEmpty()) cfg.supporters.add(en);
            }
        } catch (Exception ignored) {
            return new Config();
        }
        return cfg;
    }

    /** The published theme, or null when there is none or it does not validate. */
    public Theme theme() {
        if (themeJson == null) return null;
        Theme t = Theme.parse(themeJson);
        return t.ok() ? t : null;
    }

    /** True only when the server names a build strictly newer than what is installed, with a download link. */
    public boolean hasRealRelease(int installedCode) {
        return releaseCode > installedCode && releaseUrl != null && !releaseUrl.isEmpty();
    }

    public boolean hasAnnounce() { return announceTitle != null && !announceTitle.isEmpty(); }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, 0);
    }
}
