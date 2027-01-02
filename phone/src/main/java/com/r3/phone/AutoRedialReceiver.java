package com.r3.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires the auto-redial timer, the Stop button on its notification, and the Do Not Disturb put-back. */
public class AutoRedialReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (c == null || i == null || i.getAction() == null) return;
        if ("com.r3.phone.SILENCE_BACK".equals(i.getAction())) Silence.restore(c);
        else if ("com.r3.phone.REDIAL_STOP".equals(i.getAction())) AutoRedial.stopAndHangUp(c);
        else AutoRedial.tick(c);
    }
}
