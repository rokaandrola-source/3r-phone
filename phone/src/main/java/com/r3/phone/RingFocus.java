package com.r3.phone;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.util.Log;

/**
 * Asks for audio focus the moment a call starts ringing, so whatever is playing pauses.
 *
 * A car with music going drowns the ringtone, and Android only stops the player when someone asks
 * for the audio. The request is short and does not duck: the music stops for the ring, then comes
 * back on its own when the focus is given up at the end of the ring or when the call is answered.
 */
final class RingFocus {

    private static final String TAG = "3R RingFocus";
    private static AudioFocusRequest request;
    private static AudioManager.OnAudioFocusChangeListener listener;
    private static boolean held;

    private RingFocus() {}

    static boolean held() { return held; }

    static void take(Context ctx) {
        if (ctx == null || held) return;
        try {
            AudioManager am = (AudioManager) ctx.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            if (request == null) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                listener = change -> Log.i(TAG, "focus change: " + change);
                request = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(attrs)
                        .setWillPauseWhenDucked(false)     // pause, never duck under the music
                        .setOnAudioFocusChangeListener(listener)
                        .build();
            }
            int r = am.requestAudioFocus(request);
            held = r == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            Log.i(TAG, "ringing: asked for transient focus, result=" + r + " held=" + held);
        } catch (Exception e) {
            Log.i(TAG, "ringing: focus request failed " + e);
        }
    }

    static void drop(Context ctx) {
        if (ctx == null || !held || request == null) return;
        try {
            AudioManager am = (AudioManager) ctx.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
            if (am != null) am.abandonAudioFocusRequest(request);
            Log.i(TAG, "ringing stopped: focus given back, the player can resume");
        } catch (Exception e) {
            Log.i(TAG, "ringing stopped: focus give-back failed " + e);
        } finally {
            held = false;
        }
    }
}
