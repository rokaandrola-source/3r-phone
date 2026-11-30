package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Live English -> Arabic translation during a call. Listens to the microphone
 * (the other party is audible through the speaker) with the on-device speech
 * recognizer and translates finished sentences with the on-device ML Kit
 * model. Everything happens on the phone after the one-time model download.
 */
final class LiveTranslate {
    interface Cb {
        void onLine(String english, String arabic);
        void onStatus(String status);
    }

    private SpeechRecognizer sr;
    private Translator tr;
    private boolean running, modelReady, translating;
    private Activity act;
    private Cb cb;

    void start(Activity a, Cb c) {
        stop();
        act = a;
        cb = c;
        running = true;
        tr = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.ARABIC).build());
        cb.onStatus(com.r3.common.Loc.t("Downloading the translation model (needs internet once)..."));
        tr.downloadModelIfNeeded()
                .addOnSuccessListener(v -> { modelReady = true; if (running) cb.onStatus(com.r3.common.Loc.t("Listening...")); })
                .addOnFailureListener(e -> { if (running) cb.onStatus(com.r3.common.Loc.t("Could not download the translation model. Check the internet and Google Play services, then turn Translate off and on.")); });
        if (!SpeechRecognizer.isRecognitionAvailable(act)) {
            cb.onStatus(com.r3.common.Loc.t("Voice recognition is not available on this device. Install or enable the Google app, then try again."));
            return;
        }
        listen();
    }

    private void listen() {
        if (!running || act == null) return;
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(act)) {
                cb.onStatus(com.r3.common.Loc.t("Voice recognition is not available on this device. Install or enable the Google app, then try again."));
                return;
            }
            sr = SpeechRecognizer.createSpeechRecognizer(act);
            sr.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle b) {}
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float r) {}
                @Override public void onBufferReceived(byte[] b) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onEvent(int t, Bundle b) {}
                @Override public void onPartialResults(Bundle b) {}
                @Override public void onError(int e) {
                    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        if (cb != null) cb.onStatus(com.r3.common.Loc.t("Translation needs microphone permission."));
                        return;
                    }
                    if (e == SpeechRecognizer.ERROR_CLIENT) { relisten(); return; }
                    relisten();
                }
                @Override public void onResults(Bundle b) {
                    ArrayList<String> out = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (out != null && !out.isEmpty()) translate(out.get(0));
                    relisten();
                }
            });
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
            sr.startListening(i);
        } catch (Exception e) {
            if (cb != null) cb.onStatus(com.r3.common.Loc.t("Voice recognition is not available on this device. Install or enable the Google app, then try again."));
        }
    }

    private void relisten() {
        if (!running) return;
        try { if (sr != null) { sr.stopListening(); sr.destroy(); } } catch (Exception ignored) {}
        sr = null;
        act.runOnUiThread(this::listen);
    }

    private void translate(String en) {
        if (!modelReady || translating || tr == null || cb == null) return;
        translating = true;
        tr.translate(en)
                .addOnSuccessListener(ar -> { translating = false; if (running) cb.onLine(en, ar); })
                .addOnFailureListener(e -> translating = false);
    }

    void stop() {
        running = false;
        try { if (sr != null) { sr.stopListening(); sr.destroy(); } } catch (Exception ignored) {}
        sr = null;
        try { if (tr != null) tr.close(); } catch (Exception ignored) {}
        tr = null;
        act = null;
        cb = null;
        modelReady = false;
    }
}
