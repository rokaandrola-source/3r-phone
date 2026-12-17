package com.r3.common;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * A message the person wrote in «اقتراح أو شكوى», sent to the developer.
 *
 * It goes out as soon as the phone has a connection. When it does not, the message is kept on the
 * device and tried again the next time the form opens, so nothing the person wrote is lost.
 */
public final class Feedback {

    private static final String PREFS = "feedback";
    private static final String K_QUEUE = "queue";

    private Feedback() {}

    /** Keeps the message and sends it; anything unsent stays queued for the next try. */
    public static void send(Context ctx, String type, String text, String phone, String picB64) {
        Context c = ctx.getApplicationContext();
        try {
            SharedPreferences p = c.getSharedPreferences(PREFS, 0);
            JSONArray q = new JSONArray(p.getString(K_QUEUE, "[]"));
            JSONObject o = new JSONObject();
            o.put("type", type == null ? "s" : type);
            o.put("text", text == null ? "" : text);
            o.put("phone", phone == null ? "" : phone);
            if (picB64 != null && !picB64.isEmpty()) o.put("pic", picB64);
            o.put("t", System.currentTimeMillis());
            q.put(o);
            p.edit().putString(K_QUEUE, q.toString()).apply();
        } catch (Exception ignored) {}
        flush(c);
    }

    /** How many messages are still waiting. The form does not need it; the admin screen might. */
    public static int waiting(Context ctx) {
        try {
            JSONArray q = new JSONArray(ctx.getApplicationContext()
                    .getSharedPreferences(PREFS, 0).getString(K_QUEUE, "[]"));
            return q.length();
        } catch (Exception e) {
            return 0;
        }
    }

    /** Tries every message that is still waiting and keeps the ones that did not go through. */
    public static void flush(Context ctx) {
        final Context c = ctx.getApplicationContext();
        new Thread(() -> {
            SharedPreferences p = c.getSharedPreferences(PREFS, 0);
            JSONArray q;
            try {
                q = new JSONArray(p.getString(K_QUEUE, "[]"));
            } catch (Exception e) {
                return;
            }
            if (q.length() == 0) return;
            JSONArray left = new JSONArray();
            for (int i = 0; i < q.length(); i++) {
                JSONObject o = q.optJSONObject(i);
                if (o == null) continue;
                if (!post(c, o)) left.put(o);
            }
            p.edit().putString(K_QUEUE, left.toString()).apply();
        }).start();
    }

    private static boolean post(Context c, JSONObject o) {
        try {
            JSONObject b = new JSONObject();
            b.put("kind", "feedback");
            b.put("id", Stats.id(c));
            b.put("type", o.optString("type", "s"));
            b.put("text", o.optString("text", ""));
            b.put("phone", o.optString("phone", ""));
            String pic = o.optString("pic", "");
            if (!pic.isEmpty()) {
                JSONObject pj = new JSONObject();
                pj.put("mime", "image/jpeg");
                pj.put("data", pic);
                b.put("pic", pj);
            }
            byte[] body = b.toString().getBytes("UTF-8");
            HttpURLConnection h = (HttpURLConnection) new URL(Stats.ENDPOINT).openConnection();
            h.setConnectTimeout(10000);
            h.setReadTimeout(30000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "text/plain;charset=utf-8");
            OutputStream os = h.getOutputStream();
            os.write(body);
            os.close();
            int code = h.getResponseCode();
            h.disconnect();
            return code >= 200 && code < 400;
        } catch (Exception e) {
            return false;
        }
    }
}
