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
        return T.sp(c).getBoolean("repeatCalls", false);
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

    // ---------- auto reply ----------

    static boolean replyOn(Context c) {
        return T.sp(c).getBoolean("autoReply", false);
    }

    /** Ring time in seconds, kept inside a range that makes sense. */
    static int replySeconds(Context c) {
        int v;
        try { v = T.sp(c).getInt("autoReplySec", DEFAULT_SECONDS); } catch (Exception e) { v = DEFAULT_SECONDS; }
        return v < 5 ? 5 : v > 120 ? 120 : v;
    }

    static String replyText(Context c) {
        String t;
        try { t = T.sp(c).getString("autoReplyText", ""); } catch (Exception e) { t = ""; }
        if (t == null) t = "";
        t = t.trim();
        return t.isEmpty() ? Loc.t("Sorry I can't talk right now, I'll call you back.") : t;
    }

    static boolean canReply(Context c) {
        try {
            return c.checkSelfPermission(android.Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        } catch (Exception e) { return false; }
    }

    /** Sends the one written message. True only when it actually went out. */
    static boolean sendReply(Context c, String number) {
        if (!canReply(c)) return false;
        if (G.key(number).length() < 4) return false;      // no short codes, no emergency numbers
        try {
            SmsManager sm = SmsManager.getDefault();
            if (sm == null) return false;
            sm.sendTextMessage(number, null, replyText(c), null, null);
            return true;
        } catch (Exception e) { return false; }
    }
}
