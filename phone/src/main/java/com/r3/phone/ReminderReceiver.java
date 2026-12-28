package com.r3.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The alarm that says a missed call is still not returned. */
public final class ReminderReceiver extends BroadcastReceiver {

    static final String ACTION = "com.r3.phone.MISSED_REMINDER";

    @Override public void onReceive(Context ctx, Intent i) {
        Reminder.fire(ctx, i);
    }
}
