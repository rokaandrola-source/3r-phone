package com.r3.phone;

import android.app.Activity;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;

import org.vosk.Recognizer;

/**
 * Live English -> Arabic translation during a call, fully on the phone:
 * the microphone (the other party is audible through the speaker) feeds the
 * on-device Vosk recognizer, and finished sentences are translated with the
 * on-device ML Kit model. The voice model downloads once (about 40 MB) and
 * the translation model once; after that no internet, no Google app and no
 * account is needed.
 */
final class LiveTranslate {
    interface Cb {
        void onLine(String english, String arabic);
        void onStatus(String status);
    }

    private static final int RATE = 16000;
    private float agc = 4f;
    private float hpPrevX, hpPrevY;
    private final java.util.ArrayDeque<String> queue = new java.util.ArrayDeque<>();
    private static final Handler H = new Handler(Looper.getMainLooper());

    private Thread capThread;
    private volatile boolean running;
    private boolean translating;
    private Activity act;
    private Cb cb;

    void start(Activity a, Cb c) {
        stop();
        act = a;
        cb = c;
        running = true;
        cb.onStatus(com.r3.common.Loc.t("Preparing translation..."));
        // Translation model (one-time download, small).
        VoskEngine.translator().downloadModelIfNeeded()
                .addOnFailureListener(e -> {
                    if (running && cb != null) cb.onStatus(com.r3.common.Loc.t("Could not download the translation model. Check the internet and Google Play services, then turn Translate off and on."));
                });
        // Voice model (one-time download, about 40 MB), then start listening.
        VoskEngine.ensure(a,
                s -> { if (running && cb != null) cb.onStatus(s); },
                this::listen);
    }

    private void listen() {
        if (!running || act == null) return;
        if (cb != null) cb.onStatus(com.r3.common.Loc.t("Listening..."));
        capThread = new Thread(() -> {
            Recognizer rec = null;
            AudioRecord mic = null;
            try {
                rec = new Recognizer(VoskEngine.model(act), (float) RATE);
                mic = openMic();
                if (mic == null) {
                    if (running && cb != null) cb.onStatus(com.r3.common.Loc.t("Cannot open the microphone. Close other apps that use it and try again."));
                    return;
                }
                try { if (android.media.audiofx.NoiseSuppressor.isAvailable()) android.media.audiofx.NoiseSuppressor.create(mic.getAudioSessionId()); } catch (Exception ignored) {}
                mic.startRecording();
                byte[] buf = new byte[4096];
                while (running) {
                    int n = mic.read(buf, 0, buf.length);
                    if (n <= 0) continue;
                    process(buf, n);
                    if (rec.acceptWaveForm(buf, n)) {
                        String en = VoskEngine.textOf(rec.getResult());
                        if (!en.isEmpty()) translate(en);
                    }
                }
                String en = VoskEngine.textOf(rec.getFinalResult());
                if (!en.isEmpty()) translate(en);
            } catch (Exception e) {
                if (running && cb != null) cb.onStatus(com.r3.common.Loc.t("Voice recognition failed on this device."));
            } finally {
                try { if (mic != null) { mic.stop(); mic.release(); } } catch (Exception ignored) {}
                try { if (rec != null) rec.close(); } catch (Exception ignored) {}
            }
        }, "r3vosk");
        capThread.start();
    }

    private AudioRecord openMic() {
        int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        for (int src : new int[]{MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC, MediaRecorder.AudioSource.VOICE_COMMUNICATION}) {
            try {
                AudioRecord cand = new AudioRecord(src, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 8192));
                if (cand.getState() == AudioRecord.STATE_INITIALIZED) return cand;
                cand.release();
            } catch (Exception ignored) {}
        }
        return null;
    }

    /** High-pass (120 Hz) then smooth automatic gain toward a healthy level, no hard clipping. */
    private void process(byte[] buf, int len) {
        int ns = len / 2;
        float[] x = new float[ns];
        float peak = 0;
        for (int i = 0; i < ns; i++) {
            float v = (short) ((buf[i*2] & 0xff) | (buf[i*2+1] << 8));
            float y = 0.955f * (hpPrevY + v - hpPrevX);
            hpPrevX = v; hpPrevY = y;
            x[i] = y;
            peak = Math.max(peak, Math.abs(y));
        }
        float want = peak > 30f ? Math.min(12000f / peak, 12f) : agc;
        agc += (want - agc) * (want < agc ? 0.5f : 0.1f);
        for (int i = 0; i < ns; i++) {
            int v = (int) (x[i] * agc);
            if (v > 32767) v = 32767; else if (v < -32768) v = -32768;
            buf[i*2] = (byte) (v & 0xff);
            buf[i*2+1] = (byte) ((v >> 8) & 0xff);
        }
    }

    private void translate(String en) {
        synchronized (queue) { queue.add(en); }
        pump();
    }

    private void pump() {
        final String en;
        synchronized (queue) {
            if (translating || queue.isEmpty() || cb == null) return;
            en = queue.poll();
            translating = true;
        }
        VoskEngine.translator().translate(en)
                .addOnSuccessListener(ar -> { translating = false; if (running && cb != null) cb.onLine(en, ar); pump(); })
                .addOnFailureListener(e -> { translating = false; pump(); });
    }

    void stop() {
        running = false;
        try { if (capThread != null) capThread.join(1500); } catch (Exception ignored) {}
        capThread = null;
        act = null;
        cb = null;
    }
}
