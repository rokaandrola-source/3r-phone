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
        Call call = GlassInCallService.current;
        if (call == null || i == null) return;
        try {
            if (com.r3.common.Loc.t("com.r3.phone.ANSWER").equals(i.getAction())) call.answer(VideoProfile.STATE_AUDIO_ONLY);
            else if (com.r3.common.Loc.t("com.r3.phone.DECLINE").equals(i.getAction())) call.reject(false, null);
            else if (com.r3.common.Loc.t("com.r3.phone.END").equals(i.getAction())) call.disconnect();
            else if (com.r3.common.Loc.t("com.r3.phone.SPEAKER").equals(i.getAction()) && GlassInCallService.inst != null) {
                android.telecom.CallAudioState as = GlassInCallService.inst.getCallAudioState();
                boolean spk = as != null && as.getRoute() == android.telecom.CallAudioState.ROUTE_SPEAKER;
                GlassInCallService.inst.setAudioRoute(spk ? android.telecom.CallAudioState.ROUTE_EARPIECE : android.telecom.CallAudioState.ROUTE_SPEAKER);
            }
        } catch (Exception ignored) {}
        CallOverlay.hideIncoming(c);
    }
}
