package com.r3.contacts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;
import com.r3.common.Updater;

import java.io.File;

/** Language, software update and about. */
public class SettingsActivity extends Activity {

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Loc.wrap(base)); }
    /** 0 English, 1 فصحى, 2 مصري - the order of the language row. */
    private static int langIndex(String mode) {
        return "ar".equals(mode) ? 1 : "arz".equals(mode) ? 2 : 0;
    }

    private int dp(float v) { return G.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(40));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, sv);
        setContentView(root);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, com.r3.common.Loc.t("Settings"), 22, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t);
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));

        box.addView(T.section(this, com.r3.common.Loc.t("Appearance")));
        LinearLayout ap = T.group(this);
        final android.content.SharedPreferences scalePrefs = getSharedPreferences("phone", 0);
        T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Display size"),
                new String[]{com.r3.common.Loc.t("Small"), com.r3.common.Loc.t("Default"), com.r3.common.Loc.t("Large")},
                scaleIndex(com.r3.common.G.uiScale(this)), v -> {
                    scalePrefs.edit().putFloat("dispScale", v == 0 ? 0.88f : v == 2 ? 1.14f : 1f).apply();
                    com.r3.common.G.resetScale();
                    recreate();
                }));
        T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Text size"),
                new String[]{com.r3.common.Loc.t("Small"), com.r3.common.Loc.t("Default"), com.r3.common.Loc.t("Large"), com.r3.common.Loc.t("Extra large")},
                textIndex(com.r3.common.G.textScale(this)), v -> {
                    scalePrefs.edit().putFloat("textScale", new float[]{0.9f, 1f, 1.15f, 1.3f}[v]).apply();
                    com.r3.common.G.resetScale();
                    recreate();
                }));
        final float recDisp = com.r3.common.G.recommendedDisplay(this);
        T.add(this, ap, T.row(this, R.drawable.ic_info, 0xFF30D158, com.r3.common.Loc.t("Recommended for this phone"),
                com.r3.common.Loc.t("Tap to apply"), () -> {
                    scalePrefs.edit().putFloat("dispScale", recDisp).putFloat("textScale", 1f).apply();
                    com.r3.common.G.resetScale();
                    recreate();
                }));
        // Three languages, always in this order: English, فصحى, مصري.
        T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Language"), new String[]{com.r3.common.Loc.t("English"), com.r3.common.Loc.t("\u0627\u0644\u0639\u0631\u0628\u064a\u0629"), com.r3.common.Loc.t("\u0645\u0635\u0631\u064a")},
                langIndex(Loc.mode()), v -> {
                    Loc.setMode(this, new String[]{"en", "ar", "arz"}[v]);
                    startActivity(new Intent(this, ContactsActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }));
        T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Theme"), new String[]{com.r3.common.Loc.t("Glass"), com.r3.common.Loc.t("Dark"), com.r3.common.Loc.t("Black")},
                getSharedPreferences("phone", 0).getInt("theme", 0), v -> {
                    getSharedPreferences("phone", 0).edit().putInt("theme", v).apply();
                    recreate();
                }));
        T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Background"),
                new String[]{com.r3.common.Loc.t("Glass Blue"), com.r3.common.Loc.t("Violet"), com.r3.common.Loc.t("Aurora"), com.r3.common.Loc.t("My photo")},
                Math.max(0, getSharedPreferences("p", 0).getInt("wall", 0)), v -> {
                    if (v == 3 && !new java.io.File(getFilesDir(), "wall.jpg").exists()) { pickBackground(); return; }
                    getSharedPreferences("p", 0).edit().putInt("wall", v).apply();
                    com.r3.common.G.invalidateWall();
                    recreate();
                }));
        T.add(this, ap, T.row(this, R.drawable.ic_image, 0xFF5E5CE6, com.r3.common.Loc.t("Choose my own background photo"), "",
                () -> pickBackground()));
        LinearLayout blurBox = new LinearLayout(this);
        blurBox.setOrientation(LinearLayout.VERTICAL);
        blurBox.setPadding(dp(14), dp(10), dp(14), dp(12));
        TextView blurT = G.tv(this, com.r3.common.Loc.t("Background blur: ") + getSharedPreferences("p", 0).getInt("wallBlur", 0), 15, 0xFFFFFFFF);
        blurBox.addView(blurT);
        android.widget.SeekBar blur = new android.widget.SeekBar(this);
        blur.setMax(25);
        blur.setProgress(getSharedPreferences("p", 0).getInt("wallBlur", 0));
        blur.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar s, int v, boolean user) { blurT.setText(com.r3.common.Loc.t("Background blur: ") + v); }
            public void onStartTrackingTouch(android.widget.SeekBar s) {}
            public void onStopTrackingTouch(android.widget.SeekBar s) {
                getSharedPreferences("p", 0).edit().putInt("wallBlur", s.getProgress()).apply();
                com.r3.common.G.invalidateWall();
                recreate();
            }
        });
        blurBox.addView(blur);
        T.add(this, ap, blurBox);
        LinearLayout accBox = new LinearLayout(this);
        accBox.setOrientation(LinearLayout.VERTICAL);
        accBox.setPadding(dp(14), dp(10), dp(14), dp(12));
        accBox.addView(G.tv(this, com.r3.common.Loc.t("Accent colour"), 15, 0xFFFFFFFF));
        LinearLayout dots = new LinearLayout(this);
        dots.setPadding(0, dp(10), 0, 0);
        int curAcc = getSharedPreferences("phone", 0).getInt("accent", 0);
        for (int i = 0; i < T.ACCENTS.length; i++) {
            final int idx = i;
            View dot = T.badge(this, i == curAcc ? R.drawable.ic_check : R.drawable.ic_info, 40, i == curAcc ? 22 : 1,
                    G.circle(T.ACCENTS[i]), 0xFFFFFFFF);
            ((LinearLayout.LayoutParams) dot.getLayoutParams()).rightMargin = dp(12);
            dot.setOnClickListener(v -> { getSharedPreferences("phone", 0).edit().putInt("accent", idx).apply(); recreate(); });
            dots.addView(dot);
        }
        accBox.addView(dots);
        T.add(this, ap, accBox);
        box.addView(ap);

        box.addView(T.section(this, com.r3.common.Loc.t("Display")));
        LinearLayout dg = T.group(this);
        android.content.SharedPreferences cp = getSharedPreferences("contacts", 0);
        T.add(this, dg, T.segment(this, com.r3.common.Loc.t("Sort order"),
                new String[]{com.r3.common.Loc.t("First name"), com.r3.common.Loc.t("Last name")},
                cp.getBoolean("sortLast", false) ? 1 : 0, v -> cp.edit().putBoolean("sortLast", v == 1).apply()));
        T.add(this, dg, T.segment(this, com.r3.common.Loc.t("Name order"),
                new String[]{com.r3.common.Loc.t("First Last"), com.r3.common.Loc.t("Last First")},
                cp.getBoolean("nameLast", false) ? 1 : 0, v -> cp.edit().putBoolean("nameLast", v == 1).apply()));
        box.addView(dg);

        box.addView(T.section(this, com.r3.common.Loc.t("Contacts")));
        LinearLayout cg = T.group(this);
        T.add(this, cg, T.row(this, R.drawable.ic_download, 0xFF0A84FF, com.r3.common.Loc.t("Import & export"),
                com.r3.common.Loc.t("vCard and CSV"),
                () -> startActivity(new Intent(this, TransferActivity.class))));
        T.add(this, cg, T.row(this, R.drawable.ic_copy, 0xFFFF375F, com.r3.common.Loc.t("Merge duplicate contacts"),
                com.r3.common.Loc.t("Same name becomes one contact"),
                () -> startActivity(new Intent(this, DuplicatesActivity.class))));
        box.addView(cg);

        box.addView(T.section(this, com.r3.common.Loc.t("Support the Developer")));
        LinearLayout sup = T.group(this);
        T.add(this, sup, T.row(this, R.drawable.ic_heart, 0xFFFF4D8D, com.r3.common.Loc.t("Support the Developer"),
                com.r3.common.Loc.t("Keep the app free"), () -> SupportUi.showSupport(this)));
        T.add(this, sup, T.row(this, R.drawable.ic_star, 0xFFFFB300, com.r3.common.Loc.t("Top Supporters"),
                com.r3.common.Loc.t("The people keeping it going"), () -> SupportUi.showSupporters(this)));
        box.addView(sup);

        box.addView(T.section(this, com.r3.common.Loc.t("Software")));
        LinearLayout sg = T.group(this);
        T.add(this, sg, T.row(this, R.drawable.ic_download, 0xFF30D158, com.r3.common.Loc.t("Check for updates"),
                "v" + Updater.versionName(this), this::checkUpdate));
        box.addView(sg);

        box.addView(T.section(this, com.r3.common.Loc.t("About")));
        LinearLayout ab = T.group(this);
        TextView about = G.tv(this, com.r3.common.Loc.t("3R Contacts works with 3R Phone on the same contacts. Anything you import, edit or delete here shows up in 3R Phone right away."),
                14, 0xE6FFFFFF);
        about.setPadding(dp(16), dp(14), dp(16), dp(6));
        ab.addView(about);
        TextView dev = G.tv(this, AppInfo.DEV_NAME + com.r3.common.Loc.t("  \u2022  \u00A9 ") + AppInfo.YEAR, 12, 0x99FFFFFF);
        dev.setPadding(dp(16), 0, dp(16), dp(14));
        ab.addView(dev);
        box.addView(ab);
    }

    private static int scaleIndex(float s) { return s < 0.95f ? 0 : s > 1.08f ? 2 : 1; }

    private static int textIndex(float t) { return t < 0.95f ? 0 : t < 1.05f ? 1 : t < 1.22f ? 2 : 3; }

    private void pickBackground() {
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 32);
    }

    @Override
    protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc != 32 || res != RESULT_OK || d == null || d.getData() == null) return;
        try {
            int W = getResources().getDisplayMetrics().widthPixels, H = getResources().getDisplayMetrics().heightPixels;
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            java.io.InputStream in = getContentResolver().openInputStream(d.getData());
            android.graphics.BitmapFactory.decodeStream(in, null, o);
            in.close();
            o.inSampleSize = Math.max(1, Math.min(o.outWidth / W, o.outHeight / H));
            o.inJustDecodeBounds = false;
            in = getContentResolver().openInputStream(d.getData());
            android.graphics.Bitmap src = android.graphics.BitmapFactory.decodeStream(in, null, o);
            in.close();
            float sc = Math.max(W / (float) src.getWidth(), H / (float) src.getHeight());
            android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(src,
                    Math.round(src.getWidth() * sc), Math.round(src.getHeight() * sc), true);
            android.graphics.Bitmap out = android.graphics.Bitmap.createBitmap(scaled,
                    (scaled.getWidth() - W) / 2, (scaled.getHeight() - H) / 2, W, H);
            java.io.FileOutputStream fo = new java.io.FileOutputStream(new java.io.File(getFilesDir(), "wall.jpg"));
            out.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, fo);
            fo.close();
            getSharedPreferences("p", 0).edit().putInt("wall", 3).apply();
            com.r3.common.G.invalidateWall();
            recreate();
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("Could not load the photo"), Toast.LENGTH_SHORT).show();
        }
    }

    private void checkUpdate() { UpdateUi.check(this, true); }
}
