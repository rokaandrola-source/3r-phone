package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageInfo;

/** The store build: nothing here can check for, download or install an update. */
final class Edition {
    private Edition() {}

    static void checkUpdate(Activity a, boolean manual) { }

    static boolean autoCheckDue(Context c) { return false; }

    static String versionName(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return p.versionName == null ? "" : p.versionName;
        } catch (Exception e) { return ""; }
    }

    static void openUpdateScreen(Activity a) { }

    static void editUpdateUrl(Activity a) { }
}
