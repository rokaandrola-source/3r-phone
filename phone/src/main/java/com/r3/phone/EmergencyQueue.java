package com.r3.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * A message that could not go out waits here, and leaves by itself when the phone has a network.
 *
 * <p>A phone with no signal, no SIM, or no permission to send a message is not a phone that cannot
 * ask for help: it is a phone that asks a little later. The message is kept exactly as it was
 * written, with the place it was written at, and the first moment there is a network it goes.</p>
 */
public final class EmergencyQueue extends BroadcastReceiver {

    private static final String STORE = "sosPending";

    @Override public void onReceive(Context ctx, Intent i) {
        if (ctx == null || i == null) return;
        String action = i.getAction();
        if (action == null) return;
        if (action.equals(android.net.ConnectivityManager.CONNECTIVITY_ACTION)
                || action.equals("android.intent.action.SERVICE_STATE")
                || action.equals("android.intent.action.BOOT_COMPLETED")) {
            flush(ctx.getApplicationContext());
        }
    }

    /** Keeps the message for later. Only one is kept: the newest cry is the one that matters. */
    static void hold(Context c, String to, String body) {
        if (c == null || to == null || body == null) return;
        T.sp(c).edit().putString(STORE + "To", to).putString(STORE + "Body", body).apply();
    }

    /** Tries to send what is waiting. Returns true when nothing is waiting any more. */
    static boolean flush(Context c) {
        if (c == null) return true;
        String to = T.sp(c).getString(STORE + "To", "");
        String body = T.sp(c).getString(STORE + "Body", "");
        if (to.isEmpty() || body.isEmpty()) return true;
        if (!Emergency.sendNow(c, to, body)) return false;
        T.sp(c).edit().remove(STORE + "To").remove(STORE + "Body").apply();
        return true;
    }

    /** Whether a message is still waiting. */
    static boolean waiting(Context c) {
        return c != null && !T.sp(c).getString(STORE + "To", "").isEmpty();
    }
}
