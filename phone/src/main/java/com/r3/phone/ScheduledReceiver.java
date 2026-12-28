package com.r3.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The two moments of a scheduled call: a minute before, and the minute itself. */
public final class ScheduledReceiver extends BroadcastReceiver {

    @Override public void onReceive(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        Context c = ctx.getApplicationContext();
        String number = i.getStringExtra("number");
        String name = i.getStringExtra("name");
        String action = i.getAction();
        if (action == null) return;
        switch (action) {
            case Scheduled.ACTION_SOON:
                Scheduled.soon(c, number, name);
                break;
            case Scheduled.ACTION_NOW:
                Scheduled.now(c, number);
                break;
            case Scheduled.ACTION_DROP:
                Scheduled.cancel(c, number);
                break;
            default:
                break;
        }
    }
}
