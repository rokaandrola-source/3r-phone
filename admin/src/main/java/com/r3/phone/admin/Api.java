package com.r3.phone.admin;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** Talks to the 3R Apps Script endpoint. Every call is off the main thread by the caller. */
final class Api {
    static final String ENDPOINT =
            "https://script.google.com/macros/s/AKfycbyj4PaZCvHgxqYMxTrKx_5IJCxJratDA1P0_xjYrBPlCu-7qqX6K7iXfu7PfaU3wg1PBQ/exec";

    private Api() {}

    static String get(String query) {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(ENDPOINT + query).openConnection();
            h.setConnectTimeout(10000);
            h.setReadTimeout(20000);
            return read(h);
        } catch (Exception e) {
            return "{\"error\":\"net\"}";
        }
    }

    static String post(String json) {
        try {
            String url = ENDPOINT;
            byte[] payload = json.getBytes("UTF-8");
            for (int hop = 0; hop < 4; hop++) {
                HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
                h.setInstanceFollowRedirects(false);
                h.setConnectTimeout(10000);
                h.setReadTimeout(20000);
                h.setRequestMethod(hop == 0 ? "POST" : "GET");
                if (hop == 0) {
                    h.setDoOutput(true);
                    h.setRequestProperty("Content-Type", "text/plain;charset=utf-8");
                    OutputStream os = h.getOutputStream();
                    os.write(payload);
                    os.close();
                }
                int code = h.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String loc = h.getHeaderField("Location");
                    h.disconnect();
                    if (loc == null) return "{\"error\":\"redirect\"}";
                    url = new URL(new URL(url), loc).toString();
                    continue;
                }
                java.io.InputStream in = code >= 200 && code < 400 ? h.getInputStream() : h.getErrorStream();
                StringBuilder sb = new StringBuilder();
                if (in != null) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                    String l;
                    while ((l = br.readLine()) != null) sb.append(l);
                    br.close();
                }
                h.disconnect();
                return sb.toString();
            }
            return "{\"error\":\"redirect\"}";
        } catch (Exception e) {
            return "{\"error\":\"net\"}";
        }
    }

    private static String read(HttpURLConnection h) throws Exception {
        int code = h.getResponseCode();
        java.io.InputStream in = code >= 200 && code < 400 ? h.getInputStream() : h.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (in != null) {
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String l;
            while ((l = br.readLine()) != null) sb.append(l);
            br.close();
        }
        h.disconnect();
        return sb.toString();
    }

    static String stats(String key) { return get("?stats=1&key=" + enc(key)); }
    static String config() { return get("?config=1"); }
    static String supporters() { return get("?supporters=1"); }
    static String addSupporter(String name, String amount, String key) {
        return post("{\"kind\":\"add\",\"name\":\"" + esc(name) + "\",\"amount\":\"" + esc(amount) + "\",\"key\":\"" + esc(key) + "\"}");
    }
    static String removeSupporter(String name, String key) {
        return post("{\"kind\":\"remove\",\"name\":\"" + esc(name) + "\",\"key\":\"" + esc(key) + "\"}");
    }
    /** The full supporters list with numbers: admin only, behind the key. */
    static String supporterList(String key) {
        return post("{\"kind\":\"suplist\",\"key\":\"" + esc(key) + "\"}");
    }
    /** Looks a supporter up by phone number; the server canonicalises it first. */
    static String findSupporter(String phone, String key) {
        return post("{\"kind\":\"supfind\",\"phone\":\"" + esc(phone) + "\",\"key\":\"" + esc(key) + "\"}");
    }
    /** Adds an amount to the supporter who owns this number, or creates them if the number is new. */
    static String addSupporterAmount(String phone, String name, String amount, String key) {
        return post("{\"kind\":\"supadd\",\"phone\":\"" + esc(phone) + "\",\"name\":\"" + esc(name)
                + "\",\"amount\":\"" + esc(amount) + "\",\"key\":\"" + esc(key) + "\"}");
    }
    /** Attaches a number to a supporter who was entered by name only. */
    static String linkSupporterPhone(String phone, String name, String key) {
        return post("{\"kind\":\"suplink\",\"phone\":\"" + esc(phone) + "\",\"name\":\"" + esc(name)
                + "\",\"key\":\"" + esc(key) + "\"}");
    }
    /** Hides the supporter who owns this number from the phone app. */
    static String removeSupporterByPhone(String phone, String key) {
        return post("{\"kind\":\"supremove\",\"phone\":\"" + esc(phone) + "\",\"key\":\"" + esc(key) + "\"}");
    }

    /** Publishes the whole config document; null fields are left untouched by the server. */
    static String publish(String key, String announceJson, String releaseJson, String themeJson) {
        StringBuilder b = new StringBuilder("{\"kind\":\"config\",\"key\":\"" + esc(key) + "\"");
        if (announceJson != null) b.append(",\"announce\":").append(announceJson);
        if (releaseJson != null) b.append(",\"release\":").append(releaseJson);
        if (themeJson != null) b.append(",\"theme\":").append(themeJson);
        return post(b.append("}").toString());
    }

    /** Changes the admin key on the server; the old key stops working at once. */
    static String setKey(String oldKey, String newKey) {
        return post("{\"kind\":\"setkey\",\"key\":\"" + esc(oldKey) + "\",\"new\":\"" + esc(newKey) + "\"}");
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s == null ? "" : s, "UTF-8"); } catch (Exception e) { return ""; }
    }

    static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
