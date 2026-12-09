package com.r3.phone;

import android.content.Context;
import android.content.SharedPreferences;
import android.telecom.DisconnectCause;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * Turns Telecom's DisconnectCause into something the user can read, and remembers it so the call
 * log can show why a call ended. Codes the platform does not report get an honest general line.
 */
final class DisconnectReasons {
    private static final String P = "endReason_";

    private DisconnectReasons() {}

    /** The main line: what happened to this call. */
    static String text(DisconnectCause dc) {
        if (dc == null) return Loc.t("Call ended");
        switch (dc.getCode()) {
            case DisconnectCause.BUSY: return Loc.t("Line busy");
            case DisconnectCause.ERROR: return Loc.t("Call failed");
            case DisconnectCause.REJECTED: return Loc.t("Call declined");
            case DisconnectCause.MISSED: return Loc.t("Missed call");
            case DisconnectCause.CANCELED: return Loc.t("Call cancelled");
            case DisconnectCause.RESTRICTED: return Loc.t("Call restricted");
            case DisconnectCause.ANSWERED_ELSEWHERE: return Loc.t("Answered on another device");
            case DisconnectCause.CALL_PULLED: return Loc.t("Moved to another device");
            case DisconnectCause.LOCAL:
            case DisconnectCause.REMOTE: return Loc.t("Call ended");
            default: return Loc.t("Call ended") + " \u2014 " + Loc.t("The network didn't say why");
        }
    }

    /** What the network itself said, when it said anything (carrier text or reason code). */
    static String detail(DisconnectCause dc) {
        if (dc == null) return "";
        try {
            CharSequence d = dc.getDescription();
            if (d != null && d.toString().trim().length() > 0) return d.toString().trim();
            String r = dc.getReason();
            return r == null ? "" : r.trim();
        } catch (Exception e) { return ""; }
    }

    /** A call that failed or was refused can be tried again; a normal goodbye cannot. */
    static boolean retryable(DisconnectCause dc) {
        if (dc == null) return false;
        int c = dc.getCode();
        return c == DisconnectCause.BUSY || c == DisconnectCause.ERROR || c == DisconnectCause.REJECTED;
    }

    /** Keeps the reason next to the call-log entry this call is about to make. */
    static void remember(Context ctx, String number, long when, DisconnectCause dc) {
        remember(ctx, number, when, text(dc));
    }

    /** Same, for something the app did itself rather than something the network said. */
    static void remember(Context ctx, String number, long when, String label) {
        try {
            String k = G.key(number);
            if (k.isEmpty() || when <= 0) return;
            SharedPreferences sp = T.sp(ctx);
            sp.edit().putString(P + k + "_" + (when / 1000), label).apply();
            prune(sp);
        } catch (Exception ignored) {}
    }

    /** The reason recorded for a call-log row, matched on the number and the time it ended. */
    static String recall(Context ctx, String number, long when) {
        try {
            String k = G.key(number);
            if (k.isEmpty() || when <= 0) return null;
            SharedPreferences sp = T.sp(ctx);
            long s = when / 1000;
            for (long d = -15; d <= 15; d++) {
                String v = sp.getString(P + k + "_" + (s + d), null);
                if (v != null) return v;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static void prune(SharedPreferences sp) {
        try {
            java.util.Map<String, ?> m = sp.getAll();
            if (m.size() < 400) return;
            long cut = System.currentTimeMillis() / 1000 - 45L * 24 * 3600;
            SharedPreferences.Editor e = sp.edit();
            for (String key : m.keySet()) {
                if (!key.startsWith(P)) continue;
                int i = key.lastIndexOf('_');
                if (i < 0) continue;
                long ts;
                try { ts = Long.parseLong(key.substring(i + 1)); } catch (Exception ex) { continue; }
                if (ts < cut) e.remove(key);
            }
            e.apply();
        } catch (Exception ignored) {}
    }
}
