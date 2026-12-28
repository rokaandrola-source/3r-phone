package com.r3.phone;

import android.content.Context;
import android.telecom.Call;
import android.telecom.CallScreeningService;

/**
 * Answers the phone system before the phone rings. A blocked number is refused; an unknown number
 * that has already rung three times today is silenced. Both switches start off, and if the person
 * never gives the app the call-screening role this service is simply never called.
 */
public class ScreenService extends CallScreeningService {

    @Override public void onScreenCall(Call.Details details) {
        boolean refuse = false, quiet = false;
        try {
            Context c = getApplicationContext();
            if (details.getCallDirection() == Call.Details.DIRECTION_INCOMING) {
                String num = details.getHandle() == null ? "" : details.getHandle().getSchemeSpecificPart();
                if (!num.isEmpty()) {
                    if (T.sp(c).getBoolean("screenBlocked", false) && Blocked.is(c, num)) {
                        refuse = true;
                        quiet = true;
                    } else if (T.sp(c).getBoolean("screenSpam", false)
                            && Blocked.spam(c, num, Blocked.recentRefused(c, num))) {
                        quiet = true;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        CallResponse.Builder b = new CallResponse.Builder();
        b.setDisallowCall(refuse);
        b.setRejectCall(refuse);
        b.setSilenceCall(quiet);
        b.setSkipCallLog(false);
        b.setSkipNotification(refuse);
        respondToCall(details, b.build());
    }
}
