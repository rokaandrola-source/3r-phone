package com.r3.phone;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.Locale;

/**
 * Local call recording. Records the microphone (the other party is heard
 * through the speaker, which the call screen turns on while recording) into
 * private app storage. Nothing ever leaves the phone: the index and the files
 * live in internal storage and the app never uploads them.
 */
final class CallRecorder {
    private CallRecorder() {}

    private static MediaRecorder rec;
    private static TextToSpeech tts;
    private static File current;
    private static String number = "";
    private static long startedAt;
    private static boolean active;
    private static final Handler H = new Handler(Looper.getMainLooper());

    static boolean isActive() { return active; }
    static long startedAt() { return startedAt; }

    /** Start recording, optionally speaking the legal notice first. */
    static void start(final Context c, String num, boolean notice) {
        stop(c, false);
        number = num == null ? "" : num;
        if (notice) speakNoticeThenStart(c);
        else begin(c);
    }

    private static void speakNoticeThenStart(final Context c) {
        try {
            tts = new TextToSpeech(c.getApplicationContext(), st -> {
                if (st != TextToSpeech.SUCCESS || tts == null) { begin(c); return; }
                boolean ar = tts.isLanguageAvailable(new Locale("ar")) >= TextToSpeech.LANG_AVAILABLE;
                String msg = ar ? "سيتم تسجيل هذه المكالمة" : "This call is being recorded";
                if (!ar) tts.setLanguage(Locale.US);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) {}
                    @Override public void onDone(String id) { H.post(() -> begin(c)); }
                    @Override public void onError(String id) { H.post(() -> begin(c)); }
                });
                tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "r3notice");
            });
            // Safety: if TTS never answers, start anyway after 3s.
            H.postDelayed(() -> { if (!active) begin(c); }, 3000);
        } catch (Exception e) { begin(c); }
    }

    @SuppressWarnings("deprecation")
    private static synchronized void begin(Context c) {
        if (active) return;
        try {
            File dir = new File(c.getFilesDir(), "recordings");
            if (!dir.exists()) dir.mkdirs();
            current = new File(dir, "rec-" + System.currentTimeMillis() + ".m4a");
            rec = new MediaRecorder();
            rec.setAudioSource(MediaRecorder.AudioSource.MIC);
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            rec.setAudioSamplingRate(44100);
            rec.setAudioEncodingBitRate(96000);
            rec.setOutputFile(current.getAbsolutePath());
            rec.prepare();
            rec.start();
            startedAt = System.currentTimeMillis();
            active = true;
        } catch (Exception e) {
            quietStop();
            current = null;
        }
    }

    /** Stop and index the recording under the current number. */
    static synchronized void stop(Context c, boolean keep) {
        File f = current;
        long dur = active ? (System.currentTimeMillis() - startedAt) / 1000 : 0;
        quietStop();
        if (f != null && keep && f.exists() && f.length() > 0) index(c, number, f.getAbsolutePath(), dur);
        else if (f != null) f.delete();
        current = null;
    }

    private static void quietStop() {
        active = false;
        try { if (rec != null) rec.stop(); } catch (Exception ignored) {}
        try { if (rec != null) rec.release(); } catch (Exception ignored) {}
        rec = null;
        try { if (tts != null) tts.shutdown(); } catch (Exception ignored) {}
        tts = null;
    }

    // ---- index (SharedPreferences, JSON per number) ----

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("recs", 0); }

    private static void index(Context c, String num, String path, long durSec) {
        try {
            SharedPreferences p = prefs(c);
            JSONObject all = new JSONObject(p.getString("all", "{}"));
            JSONArray arr = all.optJSONArray(num);
            if (arr == null) arr = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("path", path);
            o.put("ts", System.currentTimeMillis());
            o.put("dur", durSec);
            arr.put(o);
            all.put(num, arr);
            p.edit().putString("all", all.toString()).apply();
        } catch (Exception ignored) {}
    }

    /** Recordings for one number, newest last. */
    static JSONArray forNumber(Context c, String num) {
        try {
            JSONObject all = new JSONObject(prefs(c).getString("all", "{}"));
            JSONArray arr = all.optJSONArray(num == null ? "" : num);
            return arr == null ? new JSONArray() : arr;
        } catch (Exception e) { return new JSONArray(); }
    }

    static int countForNumber(Context c, String num) { return forNumber(c, num).length(); }

    /** Remove one entry and its file. */
    static void delete(Context c, String num, String path) {
        try {
            SharedPreferences p = prefs(c);
            JSONObject all = new JSONObject(p.getString("all", "{}"));
            JSONArray arr = all.optJSONArray(num);
            if (arr != null) {
                JSONArray keep = new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null && path.equals(o.optString("path"))) continue;
                    keep.put(o);
                }
                all.put(num, keep);
                p.edit().putString("all", all.toString()).apply();
            }
            new File(path).delete();
        } catch (Exception ignored) {}
    }
}
