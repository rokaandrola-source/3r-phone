package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * On-device English speech recognition (Vosk). The model downloads once from
 * alphacephei.com (about 40 MB) and after that works fully offline — no Google
 * app, no account, no region limits. Powers live call translation and
 * translating saved recordings.
 */
final class VoskEngine {
    private VoskEngine() {}

    interface StatusCb { void onStatus(String s); }
    interface LineCb { void onLine(String english, String arabic); }

    private static final String MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-en-us-0.22-lgraph.zip";
    private static final String MODEL_DIR = "vosk-model-en-us-0.22-lgraph";
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Model model;
    private static boolean working;
    private static com.google.mlkit.nl.translate.Translator tr;

    static File modelDir(Context c) { return new File(c.getFilesDir(), "vosk/" + MODEL_DIR); }

    static void dropOld(Context c) {
        try {
            File old = new File(c.getFilesDir(), "vosk/vosk-model-small-en-us-0.15");
            if (old.isDirectory()) deleteRec(old);
        } catch (Exception ignored) {}
    }
    private static void deleteRec(File f) {
        File[] k = f.listFiles();
        if (k != null) for (File x : k) deleteRec(x);
        f.delete();
    }

    static boolean isReady(Context c) {
        File d = modelDir(c);
        return d.isDirectory() && new File(d, "conf").isDirectory();
    }

    static synchronized Model model(Context c) throws Exception {
        if (model == null) {
            LibVosk.setLogLevel(LogLevel.WARNINGS);
            model = new Model(modelDir(c).getAbsolutePath());
        }
        return model;
    }

    /** Make sure the model is on the phone; onOk runs on the main thread. */
    static void ensure(Activity a, StatusCb status, Runnable onOk) {
        dropOld(a);
        if (isReady(a)) { H.post(onOk); return; }
        if (working) { post(a, status, com.r3.common.Loc.t("Preparing the voice model...")); return; }
        working = true;
        new Thread(() -> {
            try {
                File base = new File(a.getFilesDir(), "vosk");
                if (!base.exists()) base.mkdirs();
                File zip = new File(base, "model.zip");
                post(a, status, com.r3.common.Loc.t("Downloading the voice model (about 130 MB, one time only)..."));
                download(zip, (pct) -> post(a, status, com.r3.common.Loc.t("Downloading the voice model (one time only)... ") + pct + "%"));
                post(a, status, com.r3.common.Loc.t("Unpacking the voice model..."));
                unzip(zip, base);
                zip.delete();
                if (!isReady(a)) throw new IllegalStateException("model unpack failed");
                working = false;
                H.post(onOk);
            } catch (Exception e) {
                working = false;
                post(a, status, com.r3.common.Loc.t("Could not download the voice model. Check the internet, then turn Translate off and on."));
            }
        }, "r3model").start();
    }

    interface Progress { void onPct(int pct); }

    private static void download(File out, Progress p) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(MODEL_URL).openConnection();
        con.setConnectTimeout(20000);
        con.setReadTimeout(30000);
        con.connect();
        long total = con.getContentLengthLong();
        InputStream is = con.getInputStream();
        FileOutputStream fos = new FileOutputStream(out);
        byte[] b = new byte[65536];
        long got = 0;
        int lastPct = -1;
        int n;
        while ((n = is.read(b)) > 0) {
            fos.write(b, 0, n);
            got += n;
            if (total > 0) {
                int pct = (int) (got * 100 / total);
                if (pct != lastPct) { lastPct = pct; p.onPct(pct); }
            }
        }
        fos.close();
        is.close();
        con.disconnect();
    }

    private static void unzip(File zip, File into) throws Exception {
        ZipInputStream zis = new ZipInputStream(new java.io.FileInputStream(zip));
        ZipEntry e;
        byte[] b = new byte[65536];
        while ((e = zis.getNextEntry()) != null) {
            File f = new File(into, e.getName());
            if (e.isDirectory()) { f.mkdirs(); continue; }
            File parent = f.getParentFile();
            if (parent != null) parent.mkdirs();
            FileOutputStream fos = new FileOutputStream(f);
            int n;
            while ((n = zis.read(b)) > 0) fos.write(b, 0, n);
            fos.close();
            zis.closeEntry();
        }
        zis.close();
    }

    private static void post(Activity a, StatusCb cb, String s) {
        H.post(() -> { try { cb.onStatus(s); } catch (Exception ignored) {} });
    }

    /** Shared on-device EN->AR translator. */
    static synchronized com.google.mlkit.nl.translate.Translator translator() {
        if (tr == null) {
            tr = com.google.mlkit.nl.translate.Translation.getClient(
                    new com.google.mlkit.nl.translate.TranslatorOptions.Builder()
                            .setSourceLanguage(com.google.mlkit.nl.translate.TranslateLanguage.ENGLISH)
                            .setTargetLanguage(com.google.mlkit.nl.translate.TranslateLanguage.ARABIC).build());
        }
        return tr;
    }

    static String textOf(String json) {
        try { return new JSONObject(json).optString("text", "").trim(); } catch (Exception e) { return ""; }
    }

    // ---------------- translate a saved recording ----------------

    static volatile boolean fileJobRunning;

    /** Recognize + translate one of our WAV recordings; lines stream to cb on the main thread. */
    static void translateWav(Activity a, CallRecorder.Rec r, StatusCb status, LineCb lines, Runnable done) {
        if (fileJobRunning) { post(a, status, com.r3.common.Loc.t("Another translation is already running.")); return; }
        fileJobRunning = true;
        new Thread(() -> {
            try {
                InputStream is = r.isUri()
                        ? a.getContentResolver().openInputStream(Uri.parse(r.uri))
                        : new java.io.FileInputStream(r.path);
                if (is == null) throw new IllegalStateException("cannot open");
                byte[] head = new byte[44];
                int got = 0;
                while (got < 44) { int n = is.read(head, got, 44 - got); if (n <= 0) break; got += n; }
                if (got < 44 || head[0] != 'R') {
                    is.close();
                    post(a, status, com.r3.common.Loc.t("Only recordings made with the call audio helper can be translated."));
                    fileJobRunning = false;
                    H.post(done);
                    return;
                }
                int rate = (head[24] & 0xff) | ((head[25] & 0xff) << 8) | ((head[26] & 0xff) << 16);
                Recognizer rec = new Recognizer(model(a), 16000.0f);
                post(a, status, com.r3.common.Loc.t("Listening to the recording..."));
                byte[] buf = new byte[17640]; // 0.2s at 44.1kHz mono 16-bit
                int n;
                while ((n = is.read(buf)) > 0 && fileJobRunning) {
                    byte[] ds = downsample(buf, n, rate);
                    if (ds.length == 0) continue;
                    if (rec.acceptWaveForm(ds, ds.length)) {
                        String en = textOf(rec.getResult());
                        if (!en.isEmpty()) emit(a, lines, en);
                    }
                }
                is.close();
                String en = textOf(rec.getFinalResult());
                if (!en.isEmpty() && fileJobRunning) emit(a, lines, en);
                rec.close();
                fileJobRunning = false;
                H.post(done);
            } catch (Exception e) {
                fileJobRunning = false;
                post(a, status, com.r3.common.Loc.t("Translation of this recording failed."));
                H.post(done);
            }
        }, "r3rectr").start();
    }

    private static void emit(Activity a, LineCb lines, String en) {
        translator().translate(en)
                .addOnSuccessListener(ar -> H.post(() -> { try { lines.onLine(en, ar); } catch (Exception ignored) {} }))
                .addOnFailureListener(e -> H.post(() -> { try { lines.onLine(en, ""); } catch (Exception ignored) {} }));
    }

    /** PCM16 mono resample down to 16 kHz, averaging each window (acts as a low-pass, avoids aliasing). */
    static byte[] downsample(byte[] in, int len, int rate) {
        if (rate <= 16000) {
            byte[] out = new byte[len];
            System.arraycopy(in, 0, out, 0, len);
            return out;
        }
        int inSamples = len / 2;
        double step = rate / 16000.0;
        int outSamples = (int) (inSamples / step);
        byte[] out = new byte[outSamples * 2];
        for (int i = 0; i < outSamples; i++) {
            int a = (int) (i * step), b = Math.min(inSamples, Math.max(a + 1, (int) ((i + 1) * step)));
            long sum = 0;
            for (int j = a; j < b; j++) sum += (short) ((in[j*2] & 0xff) | (in[j*2+1] << 8));
            int v = (int) (sum / (b - a));
            out[i*2] = (byte) (v & 0xff);
            out[i*2+1] = (byte) ((v >> 8) & 0xff);
        }
        return out;
    }
}
