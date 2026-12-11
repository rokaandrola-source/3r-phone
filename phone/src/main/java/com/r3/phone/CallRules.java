package com.r3.phone;

import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * The two optional call rules from the iPhone. Both are off until the user turns them on:
 * a second call from the same number inside three minutes is let through, and a call nobody
 * answered gets the one message the user wrote.
 */
final class CallRules {

    /** How long a missed call still counts as "they are trying again" (the iPhone uses three minutes). */
    static final int REPEAT_WINDOW_MS = 3 * 60 * 1000;
    static final int DEFAULT_SECONDS = 15;

    private static final String MISS = "missed_";

    private CallRules() {}

    // ---------- repeated calls ----------

    static boolean repeatOn(Context c) {
        return true;   // the per-contact switch decides; there is no global switch any more
    }

    /** This incoming call rang and nobody picked it up. */
    static void noteMissed(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return;
        try { T.sp(c).edit().putLong(MISS + k, System.currentTimeMillis()).apply(); } catch (Exception ignored) {}
    }

    /** The same number already tried a moment ago and got no answer. */
    static boolean isRepeat(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return false;
        long t;
        try { t = T.sp(c).getLong(MISS + k, 0L); } catch (Exception e) { return false; }
        if (t <= 0) return false;
        long age = System.currentTimeMillis() - t;
        return age >= 0 && age <= REPEAT_WINDOW_MS;
    }

    /** Counted once: the call that came through is the answer to that miss. */
    static void clearMissed(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return;
        try { T.sp(c).edit().remove(MISS + k).apply(); } catch (Exception ignored) {}
    }

    // ---------- per contact: let their second call ring ----------

    /** The switch on the contact's page: if this one calls twice, the ringer comes back. */
    static boolean ringAgain(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return false;
        try { return T.sp(c).getBoolean("ring_" + k, false); } catch (Exception e) { return false; }
    }

    static void setRingAgain(Context c, String number, boolean on) {
        String k = G.key(number);
        if (k.isEmpty()) return;
        try { T.sp(c).edit().putBoolean("ring_" + k, on).apply(); } catch (Exception ignored) {}
    }
}
