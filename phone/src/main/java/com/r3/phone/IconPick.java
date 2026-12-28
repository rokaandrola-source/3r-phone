package com.r3.phone;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/**
 * The app's face on the home screen. Three launcher aliases ship in the manifest, exactly one of
 * them enabled: choosing another swaps which one the launcher shows, without reinstalling.
 */
final class IconPick {

    static final String KEY = "iconPick";
    private static final String[] ALIASES = {".Icon1", ".Icon2", ".Icon3"};

    private IconPick() {}

    static int current(Context c) { return T.sp(c).getInt(KEY, 0); }

    static void apply(Context c, int index) {
        if (index < 0 || index >= ALIASES.length) return;
        PackageManager pm = c.getPackageManager();
        for (int i = 0; i < ALIASES.length; i++) {
            try {
                pm.setComponentEnabledSetting(
                        new ComponentName(c.getPackageName(), c.getPackageName() + ALIASES[i]),
                        i == index ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP);
            } catch (Exception ignored) {}
        }
        T.sp(c).edit().putInt(KEY, index).apply();
    }
}
