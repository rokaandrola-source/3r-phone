package com.r3.phone;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Local call recording. Records the microphone (the other party is heard
 * through the speaker, which the call screen turns on while recording).
 * Save location is the user's choice: private app folder, Music/3R Recordings
 * (MediaStore, Android 10+), or any folder picked with the system picker.
 * Nothing ever leaves the phone on its own; sharing is always the user's tap.
 */
final class CallRecorder {
    private CallRecorder() {}

    static final class Rec {
        String num, path, uri; long ts, dur;
        boolean isUri() { return uri != null && !uri.isEmpty(); }
    }

    interface Cb { void onFailed(String reason); }

    private static MediaRecorder rec;
    private static TextToSpeech tts;
    private static ParcelFileDescriptor pfd;
    private static File currentFile;
    private static Uri currentUri;
    private static boolean currentPending;
    private static String number = "";
    private static long startedAt;
    private static boolean active;
    private static boolean beginTried;
    private static Cb failCb;
    // WAV engine (used when the call audio helper accessibility service is on)
    private static Thread capThread;
    private static volatile boolean capRunning;
    private static volatile int lastAmp;
    private static File tempWav;
    private static boolean wavMode;
    private static final Handler H = new Handler(Looper.getMainLooper());

    static boolean isActive() { return active; }
    static long startedAt() { return startedAt; }

    // ---- save-location setting (stored in the "phone" prefs) ----
    static final int DIR_PRIVATE = 0, DIR_MUSIC = 1, DIR_PICKED = 2;

    static int dirMode(Context c) { return T.sp(c).getInt("recDirMode", DIR_MUSIC); }
    static String pickedTree(Context c) { return T.sp(c).getString("recDirUri", ""); }

    static String dirLabel(Context c) {
        int m = dirMode(c);
        if (m == DIR_PRIVATE) return com.r3.common.Loc.t("Private app folder");
        if (m == DIR_PICKED && !pickedTree(c).isEmpty()) {
            String n = treeName(c);
            return n.isEmpty() ? com.r3.common.Loc.t("Chosen folder") : n;
        }
        return "Music/3R Recordings";
    }

    private static String treeName(Context c) {
        try {
            Uri tree = Uri.parse(pickedTree(c));
            Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
            android.database.Cursor cur = c.getContentResolver().query(doc,
                    new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null);
            if (cur != null) { String n = cur.moveToFirst() ? cur.getString(0) : ""; cur.close(); return n == null ? "" : n; }
        } catch (Exception ignored) {}
        return "";
    }

    /** Start recording, optionally speaking the legal notice first. */
    static void start(final Context c, String num, boolean notice) {
        start(c, num, notice, null);
    }

    /** Start recording; cb is told on the main thread if it cannot start. */
    static void start(final Context c, String num, boolean notice, Cb cb) {
        stop(c, false);
        number = num == null ? "" : num;
        beginTried = false;
        failCb = cb;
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
            H.postDelayed(() -> { if (!active && !beginTried) begin(c); }, 3000);
        } catch (Exception e) { begin(c); }
    }

    private static synchronized void begin(Context c) {
        if (active || beginTried) return;
        beginTried = true;
        String fail = null;
        if (RecHelperService.isEnabled(c)) {
            // With the helper on, Android lets the app keep hearing the mic
            // during the call. Raw capture + software gain picks up both sides
            // (the other party comes through the speaker).
            try {
                beginWav(c);
                return;
            } catch (Exception e) {
                fail = String.valueOf(e.getMessage());
                cleanupWav();
            }
        }
        try {
            openOutput(c);
        } catch (Exception e) {
            fail = String.valueOf(e.getMessage());
        }
        if (fail == null) {
            // VOICE_COMMUNICATION can carry both sides of the call on devices
            // that let the default phone app hear call audio; fall back to the
            // plain microphone, which hears the other party via the speaker.
            for (int src : new int[]{MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.MIC}) {
                try {
                    startRecorder(src);
                    return;
                } catch (Exception e) {
                    fail = String.valueOf(e.getMessage());
                    try { if (rec != null) rec.release(); } catch (Exception ignored) {}
                    rec = null;
                }
            }
        }
        try { if (pfd != null) pfd.close(); } catch (Exception ignored) {}
        pfd = null;
        if (currentFile != null) currentFile.delete();
        if (currentUri != null) try { c.getContentResolver().delete(currentUri, null, null); } catch (Exception ignored) {}
        currentFile = null;
        currentUri = null;
        currentPending = false;
        final String f = fail;
        H.post(() -> { if (failCb != null) failCb.onFailed(f == null ? "start failed" : f); });
    }

    private static void openOutput(Context c) throws Exception {
        String name = "rec-" + System.currentTimeMillis() + ".m4a";
        int mode = dirMode(c);
        if (mode == DIR_MUSIC && Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Audio.Media.DISPLAY_NAME, name);
            v.put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4");
            v.put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/3R Recordings");
            v.put(MediaStore.Audio.Media.IS_PENDING, 1);
            currentUri = c.getContentResolver().insert(
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            if (currentUri == null) throw new IllegalStateException("mediastore insert failed");
            currentPending = true;
            pfd = c.getContentResolver().openFileDescriptor(currentUri, "w");
        } else if (mode == DIR_PICKED && !pickedTree(c).isEmpty()) {
            Uri tree = Uri.parse(pickedTree(c));
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
            currentUri = DocumentsContract.createDocument(c.getContentResolver(), parent, "audio/mp4",
                    "rec-" + System.currentTimeMillis());
            if (currentUri == null) throw new IllegalStateException("saf create failed");
            pfd = c.getContentResolver().openFileDescriptor(currentUri, "w");
        } else {
            File dir = new File(c.getFilesDir(), "recordings");
            if (!dir.exists()) dir.mkdirs();
            currentFile = new File(dir, name);
        }
    }

    @SuppressWarnings("deprecation")
    private static void startRecorder(int audioSource) throws Exception {
        rec = new MediaRecorder();
        rec.setAudioSource(audioSource);
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        rec.setAudioSamplingRate(44100);
        rec.setAudioEncodingBitRate(96000);
        if (currentFile != null) rec.setOutputFile(currentFile.getAbsolutePath());
        else rec.setOutputFile(pfd.getFileDescriptor());
        rec.prepare();
        rec.start();
        startedAt = System.currentTimeMillis();
        active = true;
    }

    /** Live input level while recording; 0 means nothing is reaching the mic. */
    static int maxAmplitude() {
        if (wavMode) return lastAmp;
        try { return active && rec != null ? rec.getMaxAmplitude() : 0; } catch (Exception e) { return 0; }
    }

    // ---------------- WAV engine (call audio helper on) ----------------

    private static final int WAV_RATE = 44100;
    private static final float GAIN = 3.0f;

    private static void beginWav(Context c) throws Exception {
        int min = AudioRecord.getMinBufferSize(WAV_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        int bufBytes = Math.max(min, 16384);
        AudioRecord ar = null;
        for (int src : new int[]{MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC, MediaRecorder.AudioSource.VOICE_COMMUNICATION}) {
            try {
                AudioRecord cand = new AudioRecord(src, WAV_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufBytes);
                if (cand.getState() == AudioRecord.STATE_INITIALIZED) { ar = cand; break; }
                cand.release();
            } catch (Exception ignored) {}
        }
        if (ar == null) throw new IllegalStateException("no usable audio source");
        File dir = new File(c.getCacheDir(), "recordings");
        if (!dir.exists()) dir.mkdirs();
        tempWav = new File(dir, "cap-" + System.currentTimeMillis() + ".wav");
        final AudioRecord mic = ar;
        final File out = tempWav;
        capRunning = true;
        capThread = new Thread(() -> captureLoop(mic, out), "r3cap");
        capThread.start();
        startedAt = System.currentTimeMillis();
        active = true;
        wavMode = true;
    }

    private static void captureLoop(AudioRecord mic, File out) {
        try {
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(new byte[44]); // header patched on stop
            short[] buf = new short[4096];
            mic.startRecording();
            while (capRunning) {
                int n = mic.read(buf, 0, buf.length);
                if (n <= 0) continue;
                int peak = 0;
                byte[] bytes = new byte[n * 2];
                for (int i = 0; i < n; i++) {
                    int v = (int) (buf[i] * GAIN);
                    if (v > 32767) v = 32767; else if (v < -32768) v = -32768;
                    int a = v < 0 ? -v : v;
                    if (a > peak) peak = a;
                    bytes[i * 2] = (byte) (v & 0xff);
                    bytes[i * 2 + 1] = (byte) ((v >> 8) & 0xff);
                }
                lastAmp = peak;
                fos.write(bytes);
            }
            try { mic.stop(); } catch (Exception ignored) {}
            mic.release();
            fos.close();
            patchWavHeader(out);
        } catch (Exception ignored) {
            try { mic.release(); } catch (Exception ignored2) {}
        }
    }

    private static void patchWavHeader(File f) {
        try {
            long dataLen = f.length() - 44;
            if (dataLen < 0) return;
            RandomAccessFile raf = new RandomAccessFile(f, "rw");
            byte[] h = new byte[44];
            h[0]='R'; h[1]='I'; h[2]='F'; h[3]='F';
            putLe(h, 4, (int) (36 + dataLen));
            h[8]='W'; h[9]='A'; h[10]='V'; h[11]='E';
            h[12]='f'; h[13]='m'; h[14]='t'; h[15]=' ';
            putLe(h, 16, 16);            // PCM chunk size
            h[20]=1; h[21]=0;            // PCM format
            h[22]=1; h[23]=0;            // mono
            putLe(h, 24, WAV_RATE);
            putLe(h, 28, WAV_RATE * 2);  // byte rate
            h[32]=2; h[33]=0;            // block align
            h[34]=16; h[35]=0;           // bits
            h[36]='d'; h[37]='a'; h[38]='t'; h[39]='a';
            putLe(h, 40, (int) dataLen);
            raf.seek(0);
            raf.write(h);
            raf.close();
        } catch (Exception ignored) {}
    }

    private static void putLe(byte[] b, int off, int v) {
        b[off] = (byte) (v & 0xff);
        b[off+1] = (byte) ((v >> 8) & 0xff);
        b[off+2] = (byte) ((v >> 16) & 0xff);
        b[off+3] = (byte) ((v >> 24) & 0xff);
    }

    private static void cleanupWav() {
        capRunning = false;
        try { if (capThread != null) capThread.join(1500); } catch (Exception ignored) {}
        capThread = null;
        if (tempWav != null) tempWav.delete();
        tempWav = null;
        wavMode = false;
    }

    /** Join the capture thread and hand back the finished wav file. */
    private static File finishWav() {
        capRunning = false;
        try { if (capThread != null) capThread.join(2500); } catch (Exception ignored) {}
        capThread = null;
        File f = tempWav;
        tempWav = null;
        wavMode = false;
        return f;
    }

    /** Move the finished wav into the user's chosen save location; optionally index it. */
    private static void saveWav(Context c, File wav, long durSec, String suffix, boolean doIndex) {
        long now = System.currentTimeMillis();
        String name = "rec-" + now + suffix + ".wav";
        int mode = dirMode(c);
        boolean ok = false;
        String path = "", uri = "";
        if (mode == DIR_MUSIC && Build.VERSION.SDK_INT >= 29) {
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Audio.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav");
                v.put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/3R Recordings");
                v.put(MediaStore.Audio.Media.IS_PENDING, 1);
                Uri u = c.getContentResolver().insert(
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
                if (u != null) {
                    OutputStream os = c.getContentResolver().openOutputStream(u, "w");
                    copy(wav, os);
                    ContentValues done = new ContentValues();
                    done.put(MediaStore.Audio.Media.IS_PENDING, 0);
                    c.getContentResolver().update(u, done, null, null);
                    uri = u.toString();
                    ok = true;
                }
            } catch (Exception ignored) {}
        } else if (mode == DIR_PICKED && !pickedTree(c).isEmpty()) {
            try {
                Uri tree = Uri.parse(pickedTree(c));
                Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
                Uri u = DocumentsContract.createDocument(c.getContentResolver(), parent, "audio/wav",
                        "rec-" + now + suffix);
                if (u != null) {
                    OutputStream os = c.getContentResolver().openOutputStream(u, "w");
                    copy(wav, os);
                    uri = u.toString();
                    ok = true;
                }
            } catch (Exception ignored) {}
        } else {
            try {
                File dir = new File(c.getFilesDir(), "recordings");
                if (!dir.exists()) dir.mkdirs();
                File dst = new File(dir, name);
                copyTo(wav, dst);
                path = dst.getAbsolutePath();
                ok = true;
            } catch (Exception ignored) {}
        }
        if (ok && doIndex) index(c, number, path, uri, durSec);
    }

    // ---------------- post-recording cleanup ----------------

    /**
     * High-pass filter (removes hum and rumble), adaptive noise gate (quiets
     * the hiss between sentences), gentle compression (evens loud and quiet
     * voices) and loudness normalization with peak limiting. Returns the
     * cleaned wav file, or null if processing failed.
     */
    private static File enhanceCopy(Context c, File wav) {
        try {
            java.io.FileInputStream fis = new java.io.FileInputStream(wav);
            byte[] all = new byte[(int) wav.length()];
            int got = 0;
            while (got < all.length) { int n = fis.read(all, got, all.length - got); if (n <= 0) break; got += n; }
            fis.close();
            if (got <= 44) return null;
            int samples = (got - 44) / 2;
            float[] x = new float[samples];
            for (int i = 0; i < samples; i++) {
                x[i] = (short) ((all[44 + i*2] & 0xff) | (all[45 + i*2] << 8));
            }
            float[] y = enhance(x);
            File dir = new File(c.getCacheDir(), "recordings");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "proc-" + System.currentTimeMillis() + ".wav");
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(new byte[44]);
            byte[] b = new byte[y.length * 2];
            for (int i = 0; i < y.length; i++) {
                int v = (int) y[i];
                if (v > 32767) v = 32767; else if (v < -32768) v = -32768;
                b[i*2] = (byte) (v & 0xff);
                b[i*2+1] = (byte) ((v >> 8) & 0xff);
            }
            fos.write(b);
            fos.close();
            patchWavHeader(out);
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    static float[] enhance(float[] x) {
        int n = x.length;
        if (n == 0) return x;
        // 1. high-pass at 90 Hz: kills hum, rumble and handling noise
        double rc = 1.0 / (2 * Math.PI * 90.0);
        double dt = 1.0 / WAV_RATE;
        double a = rc / (rc + dt);
        float[] y = new float[n];
        float prevX = 0, prevY = 0;
        for (int i = 0; i < n; i++) {
            float xi = x[i];
            y[i] = (float) (a * (prevY + xi - prevX));
            prevX = xi; prevY = y[i];
        }
        // 2. estimate the noise floor from 20 ms window RMS values (20th percentile)
        int win = WAV_RATE / 50;
        int nw = Math.max(1, n / win);
        float[] rms = new float[nw];
        for (int w = 0; w < nw; w++) {
            double s2 = 0;
            int end = Math.min((w + 1) * win, n);
            for (int i = w * win; i < end; i++) s2 += y[i] * y[i];
            rms[w] = (float) Math.sqrt(s2 / Math.max(1, end - w * win));
        }
        java.util.Arrays.sort(rms);
        float floor = rms[Math.min(nw - 1, nw / 5)];
        float gate = Math.max(floor * 1.8f, 60f);
        // 3. gate + gentle 3:1 compression above -9 dBFS, smoothed
        float env = 0, g = 1f;
        float thr = 12000f;
        for (int i = 0; i < n; i++) {
            float ax = Math.abs(y[i]);
            env = Math.max(ax, env * 0.9995f);
            float target = env < gate ? 0.15f : 1f;
            if (env > thr) target *= (float) (thr * Math.pow(env / thr, 1.0 / 3.0) / env);
            g += (target - g) * (target < g ? 0.01f : 0.0005f);
            y[i] *= g;
        }
        // 4. loudness normalization toward -17 dBFS RMS, gain capped at 12 dB
        double s2 = 0;
        for (float v : y) s2 += v * v;
        float rmsAll = (float) Math.sqrt(s2 / n);
        if (rmsAll > 1f) {
            float gain = Math.min(4600f / rmsAll, 4f);
            float peak = 0;
            for (float v : y) peak = Math.max(peak, Math.abs(v));
            if (peak * gain > 31000f) gain = 31000f / peak;
            for (int i = 0; i < n; i++) y[i] *= gain;
        }
        return y;
    }

    private static void copy(File in, OutputStream os) throws Exception {
        if (os == null) throw new IllegalStateException("no output stream");
        InputStream is = new java.io.FileInputStream(in);
        byte[] b = new byte[16384];
        int n;
        while ((n = is.read(b)) > 0) os.write(b, 0, n);
        is.close();
        os.close();
    }

    private static void copyTo(File in, File dst) throws Exception {
        copy(in, new FileOutputStream(dst));
    }

    /** Stop and index the recording under the current number. */
    static synchronized void stop(Context c, boolean keep) {
        if (wavMode) {
            long dur = active ? (System.currentTimeMillis() - startedAt) / 1000 : 0;
            active = false;
            try { if (tts != null) tts.shutdown(); } catch (Exception ignored) {}
            tts = null;
            File wav = finishWav();
            boolean ok = wav != null && wav.exists() && wav.length() > 44;
            if (keep && ok) {
                File clean = enhanceCopy(c, wav);
                if (clean != null) {
                    saveWav(c, clean, dur, "", true);       // cleaned version is what he sees
                    saveWav(c, wav, dur, "-orig", false);    // untouched original kept alongside
                    clean.delete();
                } else {
                    saveWav(c, wav, dur, "", true);
                }
            }
            if (wav != null) wav.delete();
            return;
        }
        File f = currentFile;
        Uri u = currentUri;
        boolean pending = currentPending;
        long dur = active ? (System.currentTimeMillis() - startedAt) / 1000 : 0;
        quietStop(c);
        boolean ok = f != null && f.exists() && f.length() > 0;
        if (u != null && pending) {
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Audio.Media.IS_PENDING, 0);
                c.getContentResolver().update(u, v, null, null);
                ok = true;
            } catch (Exception e) { ok = false; }
        } else if (u != null) ok = true;
        if (keep && ok) index(c, number, f == null ? "" : f.getAbsolutePath(), u == null ? "" : u.toString(), dur);
        else {
            if (f != null) f.delete();
            if (u != null) try { c.getContentResolver().delete(u, null, null); } catch (Exception ignored) {}
        }
        currentFile = null;
        currentUri = null;
        currentPending = false;
    }

    private static void quietStop(Context c) {
        active = false;
        try { if (rec != null) rec.stop(); } catch (Exception ignored) {}
        try { if (rec != null) rec.release(); } catch (Exception ignored) {}
        rec = null;
        try { if (pfd != null) pfd.close(); } catch (Exception ignored) {}
        pfd = null;
        try { if (tts != null) tts.shutdown(); } catch (Exception ignored) {}
        tts = null;
    }

    // ---- index (SharedPreferences, JSON per number) ----

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("recs", 0); }

    private static void index(Context c, String num, String path, String uri, long durSec) {
        try {
            SharedPreferences p = prefs(c);
            JSONObject all = new JSONObject(p.getString("all", "{}"));
            JSONArray arr = all.optJSONArray(num);
            if (arr == null) arr = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("path", path);
            o.put("uri", uri);
            o.put("ts", System.currentTimeMillis());
            o.put("dur", durSec);
            arr.put(o);
            all.put(num, arr);
            p.edit().putString("all", all.toString()).apply();
        } catch (Exception ignored) {}
    }

    /** Every recording, newest first. */
    static List<Rec> all(Context c) {
        List<Rec> out = new ArrayList<>();
        try {
            JSONObject all = new JSONObject(prefs(c).getString("all", "{}"));
            Iterator<String> it = all.keys();
            while (it.hasNext()) {
                String num = it.next();
                JSONArray arr = all.optJSONArray(num);
                if (arr == null) continue;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    Rec r = new Rec();
                    r.num = num;
                    r.path = o.optString("path");
                    r.uri = o.optString("uri");
                    r.ts = o.optLong("ts");
                    r.dur = o.optLong("dur");
                    out.add(r);
                }
            }
        } catch (Exception ignored) {}
        out.sort((a, b) -> Long.compare(b.ts, a.ts));
        return out;
    }

    /** Recordings for one number, oldest first. */
    static JSONArray forNumber(Context c, String num) {
        try {
            JSONObject all = new JSONObject(prefs(c).getString("all", "{}"));
            JSONArray arr = all.optJSONArray(num == null ? "" : num);
            return arr == null ? new JSONArray() : arr;
        } catch (Exception e) { return new JSONArray(); }
    }

    /** Remove one entry and its file/document. */
    static void delete(Context c, Rec r) {
        try {
            SharedPreferences p = prefs(c);
            JSONObject all = new JSONObject(p.getString("all", "{}"));
            JSONArray arr = all.optJSONArray(r.num);
            if (arr != null) {
                JSONArray keepA = new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null && o.optLong("ts") == r.ts
                            && o.optString("path").equals(r.path) && o.optString("uri").equals(r.uri)) continue;
                    keepA.put(o);
                }
                all.put(r.num, keepA);
                p.edit().putString("all", all.toString()).apply();
            }
            if (r.isUri()) { try { c.getContentResolver().delete(Uri.parse(r.uri), null, null); } catch (Exception ignored) {} }
            else if (r.path != null && !r.path.isEmpty()) new File(r.path).delete();
        } catch (Exception ignored) {}
    }

    /** Old signature used by the profile page. */
    static void delete(Context c, String num, String path) {
        Rec r = new Rec();
        r.num = num;
        r.path = path == null ? "" : path;
        r.uri = "";
        r.ts = -1;
        deleteMatching(c, r);
    }

    private static void deleteMatching(Context c, Rec r) {
        try {
            SharedPreferences p = prefs(c);
            JSONObject all = new JSONObject(p.getString("all", "{}"));
            JSONArray arr = all.optJSONArray(r.num);
            if (arr != null) {
                JSONArray keepA = new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null && o.optString("path").equals(r.path)) {
                        new File(o.optString("path")).delete();
                        continue;
                    }
                    keepA.put(o);
                }
                all.put(r.num, keepA);
                p.edit().putString("all", all.toString()).apply();
            }
        } catch (Exception ignored) {}
    }

    static ContentResolver resolver(Context c) { return c.getContentResolver(); }
}
