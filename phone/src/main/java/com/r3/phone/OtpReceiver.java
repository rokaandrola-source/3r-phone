package com.r3.phone;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The text that carries a verification code, and the button that closes it. */
public final class OtpReceiver extends BroadcastReceiver {

    static final String ACTION_DISMISS = "com.r3.phone.OTP_DISMISS";

    @Override public void onReceive(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        Context c = ctx.getApplicationContext();
        if (ACTION_DISMISS.equals(i.getAction())) {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) nm.cancel(Otp.NID);
            } catch (Exception ignored) {}
            return;
        }
        if (!"android.provider.Telephony.SMS_RECEIVED".equals(i.getAction())) return;
        Otp.handle(c, Otp.senderOf(i), Otp.bodyOf(i));
    }
}
