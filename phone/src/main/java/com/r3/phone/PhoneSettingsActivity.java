package com.r3.phone;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Updater;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class PhoneSettingsActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }


    private SharedPreferences sp, gp;
    private LinearLayout box;
    private int dp(float v) { return G.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        sp = T.sp(this);
        gp = getSharedPreferences("p", 0);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(4));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, com.r3.common.Loc.t("Phone settings"), 24, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t);
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), 0, dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        build();
    }

    @Override protected void onResume() { super.onResume(); build(); }

    private void build() {
        box.removeAllViews();

        // ---- Appearance ----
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
        T.add(this, ap, T.segment(this, "Language", new String[]{"English", "\u0627\u0644\u0639\u0631\u0628\u064a\u0629"},
                com.r3.common.Loc.isAr() ? 1 : 0, v -> {
                    sp.edit().putString("lang", v == 1 ? "ar" : "en").apply();
                    com.r3.common.Loc.init(this);
                    startActivity(new Intent(this, DialerActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }));
        T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Theme"), new String[]{com.r3.common.Loc.t("Glass"), com.r3.common.Loc.t("Dark"), com.r3.common.Loc.t("Black")}, sp.getInt("theme", 0), v -> {
            sp.edit().putInt("theme", v).apply();
            recreate();
        }));
        T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Background"), new String[]{com.r3.common.Loc.t("Glass Blue"), com.r3.common.Loc.t("Violet"), com.r3.common.Loc.t("Aurora"), com.r3.common.Loc.t("My photo")},
                Math.max(0, gp.getInt("wall", 0)), v -> {
                    if (v == 3 && !new File(getFilesDir(), com.r3.common.Loc.t("wall.jpg")).exists()) { pickPhoto(); return; }
                    gp.edit().putInt("wall", v).apply();
                    G.invalidateWall();
                    recreate();
                }));
        T.add(this, ap, T.row(this, R.drawable.ic_image, 0xFF5E5CE6, com.r3.common.Loc.t("Choose my own background photo"), "", this::pickPhoto));
        LinearLayout bl = new LinearLayout(this);
        bl.setOrientation(LinearLayout.VERTICAL);
        bl.setPadding(dp(14), dp(10), dp(14), dp(12));
        TextView bt = G.tv(this, com.r3.common.Loc.t("Background blur: ") + gp.getInt("wallBlur", 0), 15, 0xFFFFFFFF);
        bl.addView(bt);
        SeekBar sb = new SeekBar(this);
        sb.setMax(25);
        sb.setProgress(gp.getInt("wallBlur", 0));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { bt.setText(com.r3.common.Loc.t("Background blur: ") + v); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {
                gp.edit().putInt("wallBlur", s.getProgress()).apply();
                G.invalidateWall();
                recreate();
            }
        });
        bl.addView(sb);
        T.add(this, ap, bl);
        LinearLayout colors = new LinearLayout(this);
        colors.setOrientation(LinearLayout.VERTICAL);
        colors.setPadding(dp(14), dp(10), dp(14), dp(12));
        colors.addView(G.tv(this, com.r3.common.Loc.t("Accent colour"), 15, 0xFFFFFFFF));
        LinearLayout dots = new LinearLayout(this);
        dots.setPadding(0, dp(10), 0, 0);
        int cur = sp.getInt("accent", 0);
        for (int i = 0; i < T.ACCENTS.length; i++) {
            final int idx = i;
            View c = T.badge(this, i == cur ? R.drawable.ic_check : R.drawable.ic_info, 40, i == cur ? 22 : 1, G.circle(T.ACCENTS[i]), 0xFFFFFFFF);
            ((LinearLayout.LayoutParams) c.getLayoutParams()).rightMargin = dp(12);
            c.setOnClickListener(v -> { sp.edit().putInt("accent", idx).apply(); recreate(); });
            dots.addView(c);
        }
        colors.addView(dots);
        T.add(this, ap, colors);
        box.addView(ap);

        // ---- Relations ----
        box.addView(T.section(this, com.r3.common.Loc.t("People")));
        LinearLayout rg = T.group(this);
        T.add(this, rg, T.row(this, R.drawable.ic_heart, 0xFFFF4D8D, com.r3.common.Loc.t("Relations & effects"), com.r3.common.Loc.t("Hearts, frames, colours"),
                () -> startActivity(new Intent(this, RelationsActivity.class))));
        box.addView(rg);

        // ---- Call screen ----
        box.addView(T.section(this, com.r3.common.Loc.t("Call screen")));
        LinearLayout cs = T.group(this);
        T.add(this, cs, T.switchRow(this, R.drawable.ic_person, 0xFF5E5CE6, com.r3.common.Loc.t("Contact photo on incoming calls"), "photoIn", true));
        T.add(this, cs, T.switchRow(this, R.drawable.ic_person, 0xFF5E5CE6, com.r3.common.Loc.t("Contact photo on outgoing calls"), "photoOut", true));
        T.add(this, cs, T.switchRow(this, R.drawable.ic_palette, 0xFFBF5AF2, com.r3.common.Loc.t("Blur the photo"), "photoBlur", false));
        T.add(this, cs, T.switchRow(this, R.drawable.ic_ring, 0xFFFF9F0A, com.r3.common.Loc.t("Vibrate when the call connects"), "vibConnect", true));
        T.add(this, cs, T.switchRow(this, R.drawable.ic_call, 0xFF30D158, com.r3.common.Loc.t("Turn screen off at your ear"), "proximity", true));
        box.addView(cs);

        // ---- Call recording & translation ----
        box.addView(T.section(this, com.r3.common.Loc.t("Call recording & translation")));
        LinearLayout rc = T.group(this);
        boolean recOn = sp.getBoolean("callRec", false);
        T.add(this, rc, T.row(this, R.drawable.ic_record, 0xFFFF375F, com.r3.common.Loc.t("Record calls"), recOn ? com.r3.common.Loc.t("On") : com.r3.common.Loc.t("Off"), () -> {
            if (sp.getBoolean("callRec", false)) { sp.edit().putBoolean("callRec", false).apply(); build(); return; }
            if (sp.getBoolean("callRecConfirmed", false)) { sp.edit().putBoolean("callRec", true).apply(); build(); return; }
            new AlertDialog.Builder(this)
                    .setTitle(com.r3.common.Loc.t("Call recording"))
                    .setMessage(com.r3.common.Loc.t("Recording is a trust: never use it to harm anyone. You are responsible for your recordings before God and the law. Recordings stay on your phone; the app never shares them."))
                    .setPositiveButton(com.r3.common.Loc.t("I understand, enable"), (d, w) -> {
                        sp.edit().putBoolean("callRec", true).putBoolean("callRecConfirmed", true).apply();
                        build();
                    })
                    .setNegativeButton(com.r3.common.Loc.t("Cancel"), null)
                    .show();
        }));
        if (recOn) {
            boolean helperOn = RecHelperService.isEnabled(this);
            T.add(this, rc, T.row(this, R.drawable.ic_mic, 0xFF30D158, com.r3.common.Loc.t("Call audio helper"),
                    helperOn ? com.r3.common.Loc.t("On") : com.r3.common.Loc.t("Off — many phones need it"), this::helperDialog));
            T.add(this, rc, T.switchRow(this, R.drawable.ic_volume, 0xFFFF9F0A, com.r3.common.Loc.t("Play a notice to the other party"), "recNotice", true));
            T.add(this, rc, T.switchRow(this, R.drawable.ic_translate, 0xFF0A84FF, com.r3.common.Loc.t("Live translation on the call screen"), "liveTranslate", true));
            T.add(this, rc, T.row(this, R.drawable.ic_dialpad, 0xFF5E5CE6, com.r3.common.Loc.t("In-call buttons"), com.r3.common.Loc.t("Arrange & hide"), this::editInCallButtons));
            T.add(this, rc, T.row(this, R.drawable.ic_record, 0xFFFF375F, com.r3.common.Loc.t("All recordings"), "",
                    () -> startActivity(new Intent(this, RecordingsActivity.class))));
            T.add(this, rc, T.row(this, R.drawable.ic_download, 0xFF30D158, com.r3.common.Loc.t("Save recordings to"), CallRecorder.dirLabel(this), this::pickRecDir));
            TextView resp = G.tv(this, com.r3.common.Loc.t("Recording is a trust: never use it to harm anyone. You are responsible for your recordings before God and the law. Recordings stay on your phone; the app never shares them."), 13, 0xFFFFCC66);
            resp.setPadding(dp(16), dp(10), dp(16), dp(12));
            rc.addView(resp);
        }
        box.addView(rc);

        // ---- Incoming calls ----
        box.addView(T.section(this, com.r3.common.Loc.t("Incoming calls & capsule")));
        LinearLayout ic = T.group(this);
        T.add(this, ic, T.segment(this, com.r3.common.Loc.t("Incoming call style"), new String[]{com.r3.common.Loc.t("Auto"), com.r3.common.Loc.t("Pop-up"), com.r3.common.Loc.t("Full screen")}, sp.getInt("inStyle", 0),
                v -> sp.edit().putInt("inStyle", v).apply()));
        T.add(this, ic, T.segment(this, com.r3.common.Loc.t("Floating answer buttons (hold to move them)"), new String[]{com.r3.common.Loc.t("Off"), com.r3.common.Loc.t("Right"), com.r3.common.Loc.t("Left")}, sp.getInt("thumb", 0),
                v -> sp.edit().putInt("thumb", v).apply()));
        T.add(this, ic, T.switchRow(this, R.drawable.ic_call, 0xFF30D158, com.r3.common.Loc.t("Floating call bubble (tap to return)"), "capsule", true));
        boolean canDraw = CallOverlay.canDraw(this);
        Runnable askOverlay = canDraw ? null : () -> {
            // Sideloaded apps hit Android's "Restricted settings": the overlay
            // toggle stays blocked until the user removes the restriction from
            // App info. Guide them instead of sending them to a blocked toggle.
            new AlertDialog.Builder(this)
                    .setTitle(com.r3.common.Loc.t("One step first"))
                    .setMessage(com.r3.common.Loc.t("If the allow switch is blocked (Restricted setting): open App info, tap 'Remove restriction' (or the top-right menu, then 'Allow restricted settings'), then come back here and allow."))
                    .setPositiveButton(com.r3.common.Loc.t("Open App info"), (d, w) -> {
                        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
                        catch (Exception ignored) {}
                    })
                    .setNeutralButton(com.r3.common.Loc.t("Continue to the switch"), (d, w) -> {
                        try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); }
                        catch (Exception ignored) {}
                    })
                    .setNegativeButton(com.r3.common.Loc.t("Cancel"), null)
                    .show();
        };
        T.add(this, ic, T.row(this, R.drawable.ic_info, 0xFF5E5CE6, com.r3.common.Loc.t("Display over other apps"), canDraw ? com.r3.common.Loc.t("Allowed") : com.r3.common.Loc.t("Allow"), askOverlay));
        box.addView(ic);

        // ---- Dialing ----
        box.addView(T.section(this, com.r3.common.Loc.t("Dialing")));
        LinearLayout dl = T.group(this);
        T.add(this, dl, T.segment(this, com.r3.common.Loc.t("Open the app on"), new String[]{com.r3.common.Loc.t("Recents"), com.r3.common.Loc.t("Keypad"), com.r3.common.Loc.t("Contacts")}, sp.getInt("startTab", 0),
                v -> sp.edit().putInt("startTab", v).apply()));
        T.add(this, dl, T.segment(this, com.r3.common.Loc.t("Tapping a person"), new String[]{com.r3.common.Loc.t("Opens profile"), com.r3.common.Loc.t("Calls")}, sp.getInt("tapAction", 0),
                v -> sp.edit().putInt("tapAction", v).apply()));
        T.add(this, dl, T.segment(this, com.r3.common.Loc.t("Swipe a name to the right"), new String[]{com.r3.common.Loc.t("Calls"), com.r3.common.Loc.t("Messages")}, sp.getInt("swipeRight", 0),
                v -> sp.edit().putInt("swipeRight", v).apply()));
        T.add(this, dl, T.switchRow(this, R.drawable.ic_history, 0xFF5E5CE6, com.r3.common.Loc.t("Merge repeated numbers (per day)"), "mergeLog", true));
        T.add(this, dl, T.switchRow(this, R.drawable.ic_sim, 0xFF0A84FF, com.r3.common.Loc.t("Ask which SIM for every call"), "askSim", false));
        T.add(this, dl, T.row(this, R.drawable.ic_dialpad, 0xFF8E8E93, com.r3.common.Loc.t("Speed dial (hold keys 1-9)"), speedCount() + com.r3.common.Loc.t(" set"), this::speedDialMenu));
        box.addView(dl);

        // ---- App ----
        box.addView(T.section(this, com.r3.common.Loc.t("App")));
        LinearLayout ag = T.group(this);
        boolean def = isDefault();
        Runnable ask = def ? null : new Runnable() { @Override public void run() { askDefault(); } };
        T.add(this, ag, T.row(this, R.drawable.ic_call, 0xFF30D158, com.r3.common.Loc.t("Default Phone app"), def ? com.r3.common.Loc.t("Yes") : com.r3.common.Loc.t("Set now"), ask));
        box.addView(ag);

        // ---- Support ----
        box.addView(T.section(this, com.r3.common.Loc.t("Support the Developer")));
        LinearLayout sg = T.group(this);
        T.add(this, sg, T.row(this, R.drawable.ic_heart, 0xFFFF4D8D, com.r3.common.Loc.t("Support the Developer"), com.r3.common.Loc.t("Keep the app free"),
                () -> SupportUi.showSupport(this)));
        T.add(this, sg, T.row(this, R.drawable.ic_star, 0xFFFFB300, com.r3.common.Loc.t("Top Supporters"), com.r3.common.Loc.t("The people keeping it going"),
                () -> SupportUi.showSupporters(this)));
        box.addView(sg);

        box.addView(T.section(this, com.r3.common.Loc.t("About")));
        LinearLayout ab = T.group(this);
        T.add(this, ab, T.row(this, R.drawable.ic_info, 0xFF0A84FF, com.r3.common.Loc.t("About & developer"), "", () -> startActivity(new Intent(this, AboutActivity.class))));
        T.add(this, ab, T.row(this, R.drawable.ic_download, 0xFF30D158, com.r3.common.Loc.t("Check for updates"),
                "v" + Updater.versionName(this), () -> UpdateUi.check(this, true)));
        if (Build.VERSION.SDK_INT >= 34) {
            android.app.NotificationManager nm = getSystemService(android.app.NotificationManager.class);
            if (!nm.canUseFullScreenIntent()) {
                T.add(this, ab, T.row(this, R.drawable.ic_call, 0xFFFF9F0A, com.r3.common.Loc.t("Allow full-screen incoming calls"), com.r3.common.Loc.t("Allow"), () -> {
                    try { startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse(com.r3.common.Loc.t("package:") + getPackageName()))); }
                    catch (Exception ignored) {}
                }));
            }
        }
        box.addView(ab);
    }

    private void openContacts() {
        Intent i = getPackageManager().getLaunchIntentForPackage("com.r3.contacts");
        if (i != null) startActivity(i);
        else Toast.makeText(this, com.r3.common.Loc.t("3R Contacts is not installed"), Toast.LENGTH_SHORT).show();
    }

    private static int scaleIndex(float s) { return s < 0.95f ? 0 : s > 1.08f ? 2 : 1; }

    private static int textIndex(float t) { return t < 0.95f ? 0 : t < 1.05f ? 1 : t < 1.22f ? 2 : 3; }

    private void pickPhoto() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(com.r3.common.Loc.t("image/*")), 31);
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("No photo picker"), Toast.LENGTH_SHORT).show(); }
    }

    /** Folder choices for recordings: private, Music, or a picked folder. */
    private void helperDialog() {
        if (RecHelperService.isEnabled(this)) {
            new AlertDialog.Builder(this)
                    .setTitle(com.r3.common.Loc.t("Call audio helper"))
                    .setMessage(com.r3.common.Loc.t("The helper is on. Recording and translation can hear the call. To turn it off, open Accessibility settings and switch off the 3R call audio helper."))
                    .setPositiveButton(com.r3.common.Loc.t("Open Accessibility settings"), (d, w) ->
                            startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                    .setNegativeButton(com.r3.common.Loc.t("Close"), null)
                    .show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(com.r3.common.Loc.t("Call audio helper"))
                .setMessage(com.r3.common.Loc.t("Android only lets an app hear the microphone during a call when its accessibility helper is on. Turn on the 3R call audio helper so recording and translation can hear the call. The helper reads nothing on your screen and collects no data."))
                .setPositiveButton(com.r3.common.Loc.t("Turn it on"), (d, w) ->
                        startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton(com.r3.common.Loc.t("Not now"), null)
                .show();
    }

    private void pickRecDir() {
        String[] opts = {
                com.r3.common.Loc.t("Music / 3R Recordings (recommended)"),
                com.r3.common.Loc.t("Private app folder"),
                com.r3.common.Loc.t("Choose a folder...")
        };
        new AlertDialog.Builder(this)
                .setTitle(com.r3.common.Loc.t("Save recordings to"))
                .setItems(opts, (d, w) -> {
                    if (w == 0) { sp.edit().putInt("recDirMode", 1).apply(); build(); }
                    else if (w == 1) { sp.edit().putInt("recDirMode", 0).apply(); build(); }
                    else {
                        try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 41); }
                        catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Unavailable"), Toast.LENGTH_SHORT).show(); }
                    }
                })
                .show();
    }

    @Override
    protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc == 41 && res == RESULT_OK && d != null && d.getData() != null) {
            try {
                getContentResolver().takePersistableUriPermission(d.getData(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                sp.edit().putInt("recDirMode", 2).putString("recDirUri", d.getData().toString()).apply();
            } catch (Exception e) {
                Toast.makeText(this, com.r3.common.Loc.t("Could not use this folder"), Toast.LENGTH_SHORT).show();
            }
            build();
            return;
        }
        if (rc != 31 || res != RESULT_OK || d == null || d.getData() == null) return;
        try {
            int W = getResources().getDisplayMetrics().widthPixels, H = getResources().getDisplayMetrics().heightPixels;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = getContentResolver().openInputStream(d.getData());
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            o.inSampleSize = Math.max(1, Math.min(o.outWidth / W, o.outHeight / H));
            o.inJustDecodeBounds = false;
            in = getContentResolver().openInputStream(d.getData());
            Bitmap src = BitmapFactory.decodeStream(in, null, o);
            in.close();
            float sc = Math.max(W / (float) src.getWidth(), H / (float) src.getHeight());
            Bitmap scaled = Bitmap.createScaledBitmap(src, Math.round(src.getWidth() * sc), Math.round(src.getHeight() * sc), true);
            Bitmap out = Bitmap.createBitmap(scaled, (scaled.getWidth() - W) / 2, (scaled.getHeight() - H) / 2, W, H);
            FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), com.r3.common.Loc.t("wall.jpg")));
            out.compress(Bitmap.CompressFormat.JPEG, 90, fo);
            fo.close();
            gp.edit().putInt("wall", 3).apply();
            G.invalidateWall();
            recreate();
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("Could not load the photo"), Toast.LENGTH_SHORT).show();
        }
    }

    private int speedCount() {
        int n = 0;
        for (int i = 1; i <= 9; i++) if (!sp.getString("speed_" + i, "").isEmpty()) n++;
        return n;
    }

    private void speedDialMenu() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 9; i++) { String n = sp.getString("speed_" + i, ""); if (!n.isEmpty()) sb.append(i).append("  \u2192  ").append(n).append('\n'); }
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Speed dial"))
                .setMessage(sb.length() == 0 ? com.r3.common.Loc.t("Nothing assigned yet. Hold a key (1-9) on the keypad to assign a contact.") : sb.toString())
                .setPositiveButton(com.r3.common.Loc.t("Close"), null)
                .setNegativeButton(com.r3.common.Loc.t("Clear all"), (d, w) -> {
                    SharedPreferences.Editor e = sp.edit();
                    for (int i = 1; i <= 9; i++) e.remove("speed_" + i);
                    e.apply();
                    build();
                }).show();
    }

    // ---- in-call buttons editor ----
    private static final String[] BTN_IDS = {"mute", "speaker", "keypad", "hold", "merge", "addcall", "notes", "bt", "record", "translate"};
    private static final String[] BTN_LABELS = {"Mute", "Speaker", "Keypad", "Hold", "Merge", "Add call", "Notes", "Bluetooth / Message", "Record", "Translate"};
    private static final String BTN_DEFAULT = "mute,speaker,keypad,hold,merge,addcall,notes,bt,record,translate";

    private void editInCallButtons() {
        java.util.List<String> order = new java.util.ArrayList<>();
        for (String id : sp.getString("inCallBtns", BTN_DEFAULT).split(",")) {
            id = id.trim();
            if (labelFor(id) != null && !order.contains(id)) order.add(id);
        }
        java.util.Set<String> off = new java.util.HashSet<>(java.util.Arrays.asList(sp.getString("inCallBtnOff", "").split(",")));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(8), dp(16), 0);
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(com.r3.common.Loc.t("In-call buttons"))
                .setView(list)
                .setPositiveButton(com.r3.common.Loc.t("Done"), null)
                .setNeutralButton(com.r3.common.Loc.t("Reset"), (d, w) -> {
                    sp.edit().putString("inCallBtns", BTN_DEFAULT).putString("inCallBtnOff", "").apply();
                })
                .create();

        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            list.removeAllViews();
            for (int i = 0; i < order.size(); i++) {
                final String id = order.get(i);
                LinearLayout r = new LinearLayout(this);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, dp(4), 0, dp(4));
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText(com.r3.common.Loc.t(labelFor(id)));
                cb.setTextColor(0xFFFFFFFF);
                cb.setChecked(!off.contains(id));
                cb.setOnCheckedChangeListener((b, on) -> {
                    if (on) off.remove(id); else off.add(id);
                    saveBtnOrder(order, off);
                });
                r.addView(cb, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView up = G.tv(this, "\u25B2", 18, 0xFFFFFFFF);
                up.setPadding(dp(12), dp(6), dp(12), dp(6));
                TextView dn = G.tv(this, "\u25BC", 18, 0xFFFFFFFF);
                dn.setPadding(dp(12), dp(6), dp(12), dp(6));
                final int idx = i;
                up.setOnClickListener(v -> {
                    if (idx <= 0) return;
                    order.add(idx - 1, order.remove(idx));
                    saveBtnOrder(order, off);
                    refresh[0].run();
                });
                dn.setOnClickListener(v -> {
                    if (idx >= order.size() - 1) return;
                    order.add(idx + 1, order.remove(idx));
                    saveBtnOrder(order, off);
                    refresh[0].run();
                });
                r.addView(up);
                r.addView(dn);
                list.addView(r);
            }
        };
        refresh[0].run();
        dlg.show();
    }

    private void saveBtnOrder(java.util.List<String> order, java.util.Set<String> off) {
        StringBuilder sb = new StringBuilder(), so = new StringBuilder();
        for (String id : order) { if (sb.length() > 0) sb.append(','); sb.append(id); }
        for (String id : off) { if (id.isEmpty()) continue; if (so.length() > 0) so.append(','); so.append(id); }
        sp.edit().putString("inCallBtns", sb.toString()).putString("inCallBtnOff", so.toString()).apply();
    }

    private String labelFor(String id) {
        for (int i = 0; i < BTN_IDS.length; i++) if (BTN_IDS[i].equals(id)) return BTN_LABELS[i];
        return null;
    }

    private boolean isDefault() {
        try { return getPackageName().equals(getSystemService(TelecomManager.class).getDefaultDialerPackage()); }
        catch (Exception e) { return false; }
    }

    private void askDefault() {
        try {
            if (Build.VERSION.SDK_INT >= 29) startActivityForResult(getSystemService(RoleManager.class).createRequestRoleIntent(RoleManager.ROLE_DIALER), 5);
            else startActivityForResult(new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName()), 5);
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Unavailable"), Toast.LENGTH_SHORT).show(); }
    }
}
