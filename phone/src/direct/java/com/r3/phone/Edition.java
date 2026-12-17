package com.r3.phone;

import android.app.Activity;
import android.content.Context;

import com.r3.common.Updater;

/** The handout build: the self-updater is part of the app. */
final class Edition {
    private Edition() {}

    static void checkUpdate(Activity a, boolean manual) { UpdateUi.check(a, manual); }

    static boolean autoCheckDue(Context c) { return System.currentTimeMillis() - Updater.lastCheck(c) > 12 * 3600 * 1000L; }

    static String versionName(Context c) { return Updater.versionName(c); }

    static void openUpdateScreen(Activity a) { UpdateUi.check(a, true); }

    /** The hidden developer setting: which address the updater reads. */
    static void editUpdateUrl(Activity a) {
        android.widget.EditText et = com.r3.common.Loc.edit(a);
        et.setText(Updater.url(a, AppInfo.UPDATE_URL));
        et.setSingleLine(true);
        new android.app.AlertDialog.Builder(a)
                .setTitle(com.r3.common.Loc.t("Update address (https)")).setView(et)
                .setPositiveButton(com.r3.common.Loc.t("Save"), (d, w) -> Updater.setUrl(a, et.getText().toString().trim()))
                .setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
    }
}
