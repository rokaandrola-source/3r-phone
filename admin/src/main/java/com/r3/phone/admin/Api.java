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
            HttpURLConnection h = (HttpURLConnection) new URL(ENDPOINT).openConnection();
            h.setConnectTimeout(10000);
            h.setReadTimeout(20000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "text/plain;charset=utf-8");
            OutputStream os = h.getOutputStream();
            os.write(json.getBytes("UTF-8"));
            os.close();
            return read(h);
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
    /** Publishes the whole config document; null fields are left untouched by the server. */
    static String publish(String key, String announceJson, String releaseJson, String themeJson) {
        StringBuilder b = new StringBuilder("{\"kind\":\"config\",\"key\":\"" + esc(key) + "\"");
        if (announceJson != null) b.append(",\"announce\":").append(announceJson);
        if (releaseJson != null) b.append(",\"release\":").append(releaseJson);
        if (themeJson != null) b.append(",\"theme\":").append(themeJson);
        return post(b.append("}").toString());
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s == null ? "" : s, "UTF-8"); } catch (Exception e) { return ""; }
    }

    static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
