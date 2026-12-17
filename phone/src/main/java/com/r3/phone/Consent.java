package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * The one thing the app does that a person would not expect: «رن تاني» brings the ringer back
 * for a second call from a chosen contact, even when the phone is silent or on Do Not Disturb.
 * Nothing is switched on until it has been said plainly, once, and the switch stays off unless
 * the person turns it on for that number.
 */
final class Consent {

    private static final String KEY = "ringConsent";

    private Consent() {}

    static boolean ringGiven(Context c) {
        try { return c.getSharedPreferences("phone", 0).getBoolean(KEY, false); }
        catch (Exception e) { return false; }
    }

    private static void give(Context c) {
        SharedPreferences p = c.getSharedPreferences("phone", 0);
        p.edit().putBoolean(KEY, true).apply();
    }

    /** Asks once. onAgree runs only when the person says yes in words; onCancel when they say no. */
    static void askRing(final Activity a, final Runnable onAgree, final Runnable onCancel) {
        if (ringGiven(a)) { onAgree.run(); return; }
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(Loc.t("The ringer works even when the phone is silent"))
                .setMessage(Loc.t("«Ring again» brings the ringer back when the same number calls a second time - even if the phone is on silent or on Do Not Disturb, for up to 45 seconds. It is off unless you turn it on, and you turn it on for each number yourself."))
                .setNegativeButton(Loc.t("Cancel"), (x, w) -> { if (onCancel != null) onCancel.run(); })
                .setPositiveButton(Loc.t("I agree, turn it on"), (x, w) -> { give(a); onAgree.run(); })
                .setCancelable(false)
                .create();
        d.show();
        // The cancel button is the neutral one on purpose: nothing is pre-chosen and nothing is ticked.
        try {
            android.widget.Button b = d.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (b != null) b.setTextColor(0xFF8A8A85);
        } catch (Exception ignored) {}
    }

    /** The short line that sits under the per-contact switch. */
    static String warningLine() {
        return Loc.t("Rings even on silent or Do Not Disturb, for up to 45 seconds. Off unless you turn it on.");
    }

    static int muted(Context c) { return G.fg(c, 0xB3FFFFFF); }
}
