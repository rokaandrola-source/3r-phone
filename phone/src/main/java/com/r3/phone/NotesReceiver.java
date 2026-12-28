package com.r3.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The reminder that comes back at the time the person picked, and the button that closes it. */
public final class NotesReceiver extends BroadcastReceiver {

    @Override public void onReceive(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        Context c = ctx.getApplicationContext();
        String action = i.getAction();
        if (Notes.ACTION_DROP.equals(action)) {
            try {
                android.app.NotificationManager nm =
                        (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) nm.cancel(Notes.NID);
            } catch (Exception ignored) {}
            return;
        }
        Notes.post(c, i.getStringExtra("number"), i.getStringExtra("name"));
    }
}
