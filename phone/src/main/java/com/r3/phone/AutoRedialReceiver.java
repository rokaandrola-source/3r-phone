package com.r3.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires the auto-redial timer, and the Stop button on its notification. */
public class AutoRedialReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (c == null || i == null || i.getAction() == null) return;
        if ("com.r3.phone.REDIAL_STOP".equals(i.getAction())) AutoRedial.stop(c);
        else AutoRedial.tick(c);
    }
}
