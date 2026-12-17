package com.r3.contacts;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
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
        new AlertDialog.Builder(a).setTitle(com.r3.common.Loc.t("Update available  •  ") + i.name)
                .setMessage(i.notes.isEmpty() ? com.r3.common.Loc.t("A new version of 3R Contacts is ready.") : i.notes)
                .setPositiveButton(com.r3.common.Loc.t("Update now"), (d, w) -> download(a, i))
                .setNegativeButton(com.r3.common.Loc.t("Later"), (d, w) -> Updater.snooze(a, i.code))
                .setCancelable(!i.mandatory)
                .show();
    }

    private static void download(Activity a, Updater.Info i) {
        if (!Updater.canInstall(a)) {
            Toast.makeText(a, com.r3.common.Loc.t("Allow install from this app, then try again"), Toast.LENGTH_LONG).show();
            try { a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.r3.common.Loc.t("package:") + a.getPackageName()))); }
            catch (Exception ignored) {}
            return;
        }
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(G.dp(a, 24), G.dp(a, 16), G.dp(a, 24), G.dp(a, 8));
        final TextView t = new TextView(a);
        t.setText(com.r3.common.Loc.t("Downloading…"));
        box.addView(t);
        final ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setIndeterminate(true);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.topMargin = G.dp(a, 10);
        box.addView(pb, plp);

        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle(com.r3.common.Loc.t("Updating 3R Contacts"))
                .setView(box)
                .setPositiveButton(com.r3.common.Loc.t("Retry"), null)
                .setNegativeButton(com.r3.common.Loc.t("Cancel"), null)
                .setCancelable(false)
                .create();
        dlg.setOnShowListener(x -> {
            Button retry = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            retry.setVisibility(View.GONE);
            retry.setOnClickListener(v -> { dlg.dismiss(); download(a, i); });
        });
        dlg.show();

        final Updater.Task task = Updater.download(a, i, (got, total, speed, eta, resumed) -> {
            String rate = speed > 0 ? "  \u2022  " + mb(speed) + " " + com.r3.common.Loc.t("MB") + "/s" : "";
            if (!dlg.isShowing()) return;
            if (total > 0) {
                int pct = (int) Math.min(100, got * 100 / total);
                pb.setIndeterminate(false);
                pb.setProgress(pct);
                t.setText(pct + "%  •  " + mb(got) + " / " + mb(total) + " " + com.r3.common.Loc.t("MB") + rate);
            } else {
                pb.setIndeterminate(true);
                t.setText(mb(got) + " " + com.r3.common.Loc.t("MB") + rate);
            }
        }, (file, err, cancelled) -> {
            if (!dlg.isShowing()) return;
            if (cancelled) { dlg.dismiss(); return; }
            if (err != null) {
                pb.setVisibility(View.GONE);
                t.setText(com.r3.common.Loc.t("Download failed") + ": " + err);
                dlg.getButton(AlertDialog.BUTTON_POSITIVE).setVisibility(View.VISIBLE);
                dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setText(com.r3.common.Loc.t("Close"));
                return;
            }
            dlg.dismiss();
            try { Updater.install(a, file); }
            catch (Exception e) { Toast.makeText(a, com.r3.common.Loc.t("Install failed: ") + e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
        // Cancel must actually stop the transfer, not just hide the dialog.
        dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> { task.cancel(); dlg.dismiss(); });
    }

    private static String mb(long bytes) {
        return String.format(java.util.Locale.US, "%.1f", bytes / 1048576.0);
    }
}
