package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.graphics.Color;
import android.os.Build;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;

import java.security.MessageDigest;

/**
 * The app refuses to run when the package it was started from is not the one we signed.
 *
 * A changed APK either keeps our signature, which Android rejects at install time, or is signed
 * again with another key, which is what this check catches. It is not a lock on the code: it makes a
 * repackaged copy useless rather than impossible. A debug build skips the check, so the JVM tests and
 * a local install keep working.
 */
final class Guard {

    /** SHA-256 of the certificate every 3R Phone build is signed with. */
    private static final String CERT = "21dc73a45f6d8737aff3425b82c52a92677c4be8f6d0fb1d2ff0ad565665a9b6";

    private Guard() {}

    static boolean ok(Context c) {
        if (BuildConfig.DEBUG) return true;
        try {
            PackageManager pm = c.getPackageManager();
            Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                SigningInfo si = pi.signingInfo;
                if (si == null) return false;
                sigs = si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
            } else {
                sigs = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
            }
            if (sigs == null || sigs.length == 0) return false;
            for (Signature s : sigs) {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] h = md.digest(s.toByteArray());
                StringBuilder b = new StringBuilder(h.length * 2);
                for (byte x : h) {
                    b.append(Character.forDigit((x >> 4) & 0xF, 16)).append(Character.forDigit(x & 0xF, 16));
                }
                if (CERT.equals(b.toString())) return true;
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** The whole screen: a copy that was not ours says so and stops. */
    static void refuse(Activity a) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setBackgroundColor(0xFFFAFAF8);
        col.setPadding(G.dp(a, 28), G.dp(a, 28), G.dp(a, 28), G.dp(a, 28));

        TextView t = new TextView(a);
        t.setText("3R Phone");
        t.setTextSize(22);
        t.setTextColor(0xFF16181C);
        t.setGravity(Gravity.CENTER);
        col.addView(t);

        TextView why = new TextView(a);
        why.setText("هذه النسخة معدّلة ولم تُنشر من المطوّر.\nنزّل النسخة الرسمية من 3R Phone.\n\n"
                + "This copy was modified and was not published by the developer.\n"
                + "Install the official 3R Phone instead.");
        why.setTextSize(14);
        why.setTextColor(0xFF5A5F66);
        why.setGravity(Gravity.CENTER);
        why.setPadding(0, G.dp(a, 14), 0, 0);
        col.addView(why);

        a.setContentView(col);
    }
}
