package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * The app lock: the phone's own fingerprint or PIN, asked once when the app comes forward, and
 * again after it has been away for a minute. Off until the person turns it on.
 */
final class AppLock {

    static final String KEY = "appLock";
    private static final long AWAY_MS = 60000;
    private static final String TAG = "applock";

    private static volatile boolean unlocked = false;
    private static volatile long leftAt = 0;

    private AppLock() {}

    static boolean on(Context c) { return T.sp(c).getBoolean(KEY, false); }

    static void set(Context c, boolean on) {
        T.sp(c).edit().putBoolean(KEY, on).apply();
        unlocked = !on;
    }

    /** Whether the lock has to be opened now. */
    static boolean needs(Context c) {
        if (!on(c)) return false;
        if (!unlocked) return true;
        return System.currentTimeMillis() - leftAt > AWAY_MS;
    }

    static void left() { leftAt = System.currentTimeMillis(); }

    /** True when the phone actually has something to unlock with. */
    static boolean possible(Context c) {
        try {
            android.app.KeyguardManager km = (android.app.KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isDeviceSecure();
        } catch (Exception e) {
            return false;
        }
    }

    /** The system's own lock screen, so the fingerprint works exactly as it does everywhere else. */
    static final int RC = 8123;

    static void ask(Activity a) {
        try {
            android.app.KeyguardManager km = (android.app.KeyguardManager) a.getSystemService(Context.KEYGUARD_SERVICE);
            if (km == null || !km.isDeviceSecure()) { unlock(a); return; }
            android.content.Intent i = km.createConfirmDeviceCredentialIntent(
                    Loc.t("Unlock 3R Phone"), Loc.t("Unlock with the fingerprint or the phone's PIN"));
            if (i == null) { unlock(a); return; }
            a.startActivityForResult(i, RC);
        } catch (Exception e) {
            unlock(a);
        }
    }

    /** Called from the activity's result: true when this was the lock answering. */
    static boolean onResult(Activity a, int rc, int resultCode) {
        if (rc != RC) return false;
        if (resultCode == Activity.RESULT_OK) unlock(a);
        return true;
    }

    private static void unlock(Activity a) {
        unlocked = true;
        FrameLayout content = a.findViewById(android.R.id.content);
        View v = content == null ? null : content.findViewWithTag(TAG);
        if (v != null) content.removeView(v);
    }

    /** Puts the veil over the dialer and asks for the phone's own lock. */
    static void veil(final Activity a) {
        FrameLayout content = a.findViewById(android.R.id.content);
        if (content == null) return;
        View old = content.findViewWithTag(TAG);
        if (!needs(a)) {
            if (old != null) content.removeView(old);
            return;
        }
        if (old != null) return;                 // already veiled and waiting
        content.addView(buildVeil(a, content), new FrameLayout.LayoutParams(-1, -1));
        ask(a);
    }

    private static View buildVeil(final Activity a, final FrameLayout content) {
        int dp = G.dp(a, 1);
        FrameLayout veil = new FrameLayout(a);
        veil.setTag(TAG);
        veil.setBackgroundColor(T.opaquePage(a));
        veil.setClickable(true);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(40 * dp, 0, 40 * dp, 0);

        FrameLayout icon = T.badge(a, R.drawable.ic_shield, 74, 36, T.accentBg(a, 37), 0xFFFFFFFF);
        col.addView(icon);
        TextView t = G.tv(a, Loc.t("3R Phone is locked"), 20, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 18 * dp, 0, 6 * dp);
        col.addView(t);
        TextView s = G.tv(a, Loc.t("Unlock with the fingerprint or the phone's PIN"), 14, 0x991B1B1B);
        s.setGravity(Gravity.CENTER);
        col.addView(s);
        TextView b = G.tv(a, Loc.t("Unlock"), 15, 0xFFFFFFFF);
        b.setTypeface(Loc.bold());
        b.setGravity(Gravity.CENTER);
        b.setPadding(30 * dp, 12 * dp, 30 * dp, 12 * dp);
        b.setBackground(T.accentBg(a, 20));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.topMargin = 22 * dp;
        b.setOnClickListener(v -> ask(a));
        col.addView(b, bl);
        veil.addView(col, new FrameLayout.LayoutParams(-1, -1));
        return veil;
    }

}
