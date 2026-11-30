package com.r3.phone;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Updater;

/** "Check for updates" + the automatic prompt. Optional updates can be declined; we remind again after two days. */
final class UpdateUi {
    private UpdateUi() {}

    static void check(Activity a, boolean manual) {
        if (Updater.url(a, AppInfo.UPDATE_URL).contains("example.com")) return;   // server not set up yet: stay silent
        String url = Updater.url(a, AppInfo.UPDATE_URL);
        if (manual) Toast.makeText(a, com.r3.common.Loc.t("Checking…"), Toast.LENGTH_SHORT).show();
        Updater.check(a, url, (info, err) -> {
            if (a.isFinishing()) return;
            if (err != null) { if (manual) Toast.makeText(a, com.r3.common.Loc.t("Could not check: ") + err, Toast.LENGTH_LONG).show(); return; }
            if (info == null) { if (manual) Toast.makeText(a, com.r3.common.Loc.t("You have the latest version"), Toast.LENGTH_SHORT).show(); return; }
            if (!manual && !info.mandatory && Updater.snoozed(a, info.code)) return;   // declined recently: remind after two days
            show(a, info);
        });
    }

    private static void show(Activity a, Updater.Info i) {
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle(com.r3.common.Loc.t("Update available  •  ") + i.name)
                .setMessage(i.notes.isEmpty() ? com.r3.common.Loc.t("A new version of 3R Phone is ready.") : i.notes)
                .setPositiveButton(com.r3.common.Loc.t("Update now"), (d, w) -> download(a, i))
                .setCancelable(!i.mandatory);
        if (!i.mandatory) b.setNegativeButton(com.r3.common.Loc.t("Later"), (d, w) -> Updater.snooze(a, i.code));
        b.show();
    }

    private static void download(Activity a, Updater.Info i) {
        if (!Updater.canInstall(a)) {
            Toast.makeText(a, com.r3.common.Loc.t("Allow \"Install unknown apps\" for 3R Phone, then tap Update again"), Toast.LENGTH_LONG).show();
            try { a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.r3.common.Loc.t("package:") + a.getPackageName()))); } catch (Exception ignored) {}
            return;
        }
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(G.dp(a, 24), G.dp(a, 16), G.dp(a, 24), G.dp(a, 8));
        TextView t = new TextView(a);
        t.setText(com.r3.common.Loc.t("Downloading…"));
        box.addView(t);
        ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        box.addView(pb, new LinearLayout.LayoutParams(-1, -2));
        AlertDialog dlg = new AlertDialog.Builder(a).setTitle(com.r3.common.Loc.t("Updating 3R Phone")).setView(box).setCancelable(false).show();
        Updater.download(a, i, p -> { pb.setProgress(p); t.setText(com.r3.common.Loc.t("Downloading…  ") + p + "%"); }, (file, err) -> {
            dlg.dismiss();
            if (err != null) { Toast.makeText(a, com.r3.common.Loc.t("Update failed: ") + err, Toast.LENGTH_LONG).show(); return; }
            try { Updater.install(a, file); }
            catch (Exception e) { Toast.makeText(a, com.r3.common.Loc.t("Install failed: ") + e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
}
