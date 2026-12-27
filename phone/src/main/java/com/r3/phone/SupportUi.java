package com.r3.phone;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Supporters;

import java.util.List;

/** Support the Developer + Top Supporters. Ways to help, and the people who did. */
final class SupportUi {
    private SupportUi() {}

    private static int dp(Activity a, float v) { return G.dp(a, v); }

    /** The support card: how to send support (InstaPay / Vodafone Cash), with copy buttons. */
    static void showSupport(Activity a) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 20), dp(a, 10), dp(a, 20), dp(a, 4));

        TextView intro = G.tv(a, com.r3.common.Loc.t("The app is free - your support keeps it going."), 14, 0xFFDDDDDD);
        box.addView(intro, new LinearLayout.LayoutParams(-1, -2));

        boolean any = false;
        if (!AppInfo.SUPPORT_INSTAPAY.isEmpty()) { any = true; box.addView(method(a, "InstaPay", AppInfo.SUPPORT_INSTAPAY)); }
        if (!AppInfo.SUPPORT_VODAFONE_CASH.isEmpty()) { any = true; box.addView(method(a, com.r3.common.Loc.t("Vodafone Cash"), AppInfo.SUPPORT_VODAFONE_CASH)); }
        if (!any) {
            TextView soon = G.tv(a, com.r3.common.Loc.t("Support methods will be announced soon."), 14, 0xFFBBBBBB);
            soon.setPadding(0, dp(a, 12), 0, 0);
            box.addView(soon, new LinearLayout.LayoutParams(-1, -2));
        }

        if (!AppInfo.DEV_PHONE_INTL.isEmpty()) {
            TextView note = G.tv(a, com.r3.common.Loc.t("After transferring, send a screenshot on WhatsApp to appear in Top Supporters (or stay a kind stranger)."), 12, 0xFFAAAAAA);
            note.setPadding(0, dp(a, 12), 0, 0);
            box.addView(note, new LinearLayout.LayoutParams(-1, -2));
            TextView wa = G.tv(a, com.r3.common.Loc.t("WhatsApp the developer"), 15, 0xFFFFFFFF);
            wa.setGravity(Gravity.CENTER);
            wa.setTypeface(Typeface.DEFAULT_BOLD);
            wa.setPadding(0, dp(a, 12), 0, dp(a, 12));
            wa.setBackground(G.round(a, 16, 0xFF25D366));
            wa.setOnClickListener(v -> {
                try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(com.r3.common.Loc.t("https://wa.me/") + AppInfo.DEV_PHONE_INTL))); }
                catch (Exception ignored) {}
            });
            LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, -2);
            wl.topMargin = dp(a, 12);
            box.addView(wa, wl);
        }

        new AlertDialog.Builder(a).setTitle(com.r3.common.Loc.t("Support the Developer")).setView(box)
                .setPositiveButton(com.r3.common.Loc.t("Close"), null).show();
    }

    private static View method(Activity a, String label, String value) {
        LinearLayout m = new LinearLayout(a);
        m.setGravity(Gravity.CENTER_VERTICAL);
        m.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
        m.setBackground(G.round(a, 14, 0x22FFFFFF));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(G.tv(a, label, 12, 0xFFAAAAAA));
        TextView val = G.tv(a, value, 16, 0xFFFFFFFF);
        val.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(val);
        m.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView copy = G.tv(a, com.r3.common.Loc.t("Copy"), 13, 0xFF7DB2FF);
        copy.setPadding(dp(a, 8), 0, 0, 0);
        m.addView(copy);
        m.setOnClickListener(v -> {
            ((ClipboardManager) a.getSystemService(Activity.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(label, value));
            Toast.makeText(a, com.r3.common.Loc.t("Copied"), Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(a, 10);
        m.setLayoutParams(lp);
        return m;
    }

    /** The supporters list, freshest copy we can get (cached first, refreshed from the release page). */
    static void showSupporters(Activity a) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 20), dp(a, 6), dp(a, 20), dp(a, 4));
        TextView empty = G.tv(a, com.r3.common.Loc.t("Loading…"), 14, 0xFFBBBBBB);
        empty.setPadding(0, dp(a, 12), 0, dp(a, 12));
        box.addView(empty);
        AlertDialog dlg = new AlertDialog.Builder(a).setTitle(com.r3.common.Loc.t("Top Supporters")).setView(new ScrollView(a) {{ addView(box); }})
                .setPositiveButton(com.r3.common.Loc.t("Close"), null).show();
        Supporters.load(a, AppInfo.SUPPORTERS_URL, (list, ok) -> {
            if (!dlg.isShowing()) return;
            if (!ok) {
                box.removeAllViews();
                TextView err = G.tv(a, com.r3.common.Loc.t("No connection - check your internet and try again"), 14, 0xFFBBBBBB);
                err.setPadding(0, dp(a, 12), 0, dp(a, 12));
                box.addView(err);
                return;
            }
            fill(a, box, list);
        });
    }

    private static void fill(Activity a, LinearLayout box, List<Supporters.Entry> list) {
        box.removeAllViews();
        if (list.isEmpty()) {
            TextView none = G.tv(a, com.r3.common.Loc.t("No supporters yet - be the first!"), 14, 0xFFBBBBBB);
            none.setPadding(0, dp(a, 12), 0, dp(a, 12));
            box.addView(none);
            return;
        }
        String[] medals = {"🥇", "🥈", "🥉"};
        int i = 0;
        for (Supporters.Entry e : list) {
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(a, 8), 0, dp(a, 8));
            TextView rank = G.tv(a, i < 3 ? medals[i] : (i + 1) + ".", 15, 0xFFFFFFFF);
            rank.setMinWidth(dp(a, 34));
            row.addView(rank);
            TextView name = G.tv(a, e.name, 15, 0xFFFFFFFF);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(G.tv(a, e.amount + " " + com.r3.common.Loc.t("EGP"), 14, 0xFF7DB2FF));
            box.addView(row, new LinearLayout.LayoutParams(-1, -2));
            i++;
        }
    }
}
