package com.r3.phone;

import com.r3.common.Loc;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telecom.Call;
import android.telecom.VideoProfile;

/** Answer / Decline buttons on the incoming-call notification. */
public class CallActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (i == null) return;
        // The call-back button on a missed-call notification: the call is over, so there is nothing to answer.
        if (com.r3.common.Loc.t("com.r3.phone.CALLBACK").equals(i.getAction())) {
            Dial.call(c, i.getStringExtra("number"));
            return;
        }
        Call call = GlassInCallService.current;
        if (call == null) return;
        try {
            if (com.r3.common.Loc.t("com.r3.phone.ANSWER").equals(i.getAction())) call.answer(VideoProfile.STATE_AUDIO_ONLY);
            else if (com.r3.common.Loc.t("com.r3.phone.DECLINE").equals(i.getAction())) call.reject(false, null);
            else if (com.r3.common.Loc.t("com.r3.phone.END").equals(i.getAction())) call.disconnect();
            else if (com.r3.common.Loc.t("com.r3.phone.SPEAKER").equals(i.getAction()) && GlassInCallService.inst != null) {
                android.telecom.CallAudioState as = GlassInCallService.inst.getCallAudioState();
                int cur = as == null ? android.telecom.CallAudioState.ROUTE_EARPIECE : as.getRoute();
                int next;
                if (AudioRoute.btOffered(c, as)) {
                    // Earpiece -> Speaker -> Bluetooth -> back, so the shade can reach all three with one button.
                    next = cur == android.telecom.CallAudioState.ROUTE_EARPIECE ? android.telecom.CallAudioState.ROUTE_SPEAKER
                            : cur == android.telecom.CallAudioState.ROUTE_SPEAKER ? android.telecom.CallAudioState.ROUTE_BLUETOOTH
                            : android.telecom.CallAudioState.ROUTE_EARPIECE;
                } else {
                    next = cur == android.telecom.CallAudioState.ROUTE_SPEAKER
                            ? android.telecom.CallAudioState.ROUTE_EARPIECE : android.telecom.CallAudioState.ROUTE_SPEAKER;
                }
                AudioRoute.switchTo(c, next);
            }
        } catch (Exception ignored) {}
        CallOverlay.hideIncoming(c);
    }
}
