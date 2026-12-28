package com.r3.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The alarm that says a missed call is still not returned. */
public final class ReminderReceiver extends BroadcastReceiver {

    static final String ACTION = "com.r3.phone.MISSED_REMINDER";
    static final String ACTION_DISMISS = "com.r3.phone.MISSED_REMINDER_DISMISS";

    @Override public void onReceive(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        if (ACTION_DISMISS.equals(i.getAction())) {
            try {
                android.app.NotificationManager nm =
                        (android.app.NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) nm.cancel(Reminder.NID);
            } catch (Exception ignored) {}
            return;
        }
        Reminder.fire(ctx, i);
    }
}
