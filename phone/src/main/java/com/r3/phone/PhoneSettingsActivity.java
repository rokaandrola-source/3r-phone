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

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class PhoneSettingsActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }


    private SharedPreferences sp, gp;
    private LinearLayout box;
    private ScrollView scroller;
    /** Where the page was before a rebuild or a recreate: choosing something must not move it. */
    private int keepScroll = -1;
    private boolean askedSos;
    /** Which category this page shows; null means the top page of categories. */
    private String group;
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
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, group == null ? com.r3.common.Loc.t("Phone settings") : com.r3.common.Loc.t(title(group)), 20, G.pageInk(this, 0xFFFFFFFF));
        t.setTypeface(com.r3.common.Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), 0, dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        scroller = sv;
        setContentView(root);
        group = getIntent().getStringExtra("group");
        if (b != null) keepScroll = b.getInt("scrollY", 0);
        build();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("scrollY", scroller == null ? 0 : scroller.getScrollY());
    }

    @Override protected void onResume() { super.onResume(); build(); syncEmergency(); Tour.attach(this, Tour.SETTINGS); }

    /** The listener only runs while the switch is on: turning it on starts it, off stops it. */
    private void syncEmergency() {
        if (!Emergency.on(this)) { EmergencyService.stop(this); return; }
        // The switch is the moment the person asks for this: the two permissions it needs are asked
        // here, once, and the service only starts when they are actually there.
        java.util.List<String> need = new java.util.ArrayList<>();
        if (checkSelfPermission(android.Manifest.permission.SEND_SMS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            need.add(android.Manifest.permission.SEND_SMS);
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            need.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
        if (!need.isEmpty()) {
            if (!askedSos) { askedSos = true; requestPermissions(need.toArray(new String[0]), 63); }
            return;
        }
        EmergencyService.start(this);
    }

    @Override protected void onPause() { Tour.detach(this); super.onPause(); }

    /** A section heading the tour can find by name, without matching the rendered text. */
    private View sec(String label) {
        View v = T.section(this, com.r3.common.Loc.t(label));
        v.setTag("tour:sec:" + label);
        return v;
    }

    /** The fingerprint lock: the switch only stays on when the phone can actually open it. */
    private View lockRow() {
        final T.Toggle sw = new T.Toggle(this);
        sw.setChecked(AppLock.on(this));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(8), dp(14), dp(8));
        View icon = T.badge(this, R.drawable.ic_shield, 30, 18, G.round(this, 8, T.accent(this)), G.pageInk(this, 0xFFFFFFFF));
        row.addView(icon);
        TextView t = G.tv(this, com.r3.common.Loc.t("Lock the app with the fingerprint"), 16, G.pageInk(this, 0xFFFFFFFF));
        t.setPadding(dp(14), 0, dp(6), 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(sw);
        sw.setOnChange(v -> {
            if (v == 1 && !AppLock.possible(this)) {
                sw.setChecked(false);
                Toast.makeText(this, com.r3.common.Loc.t("Set a fingerprint or a PIN on the phone first"),
                        Toast.LENGTH_LONG).show();
                return;
            }
            AppLock.set(this, v == 1);
        });
        row.setOnClickListener(v -> sw.toggle());
        return row;
    }


    /** The category this page is showing, by name. */
    private static String title(String key) {
        switch (key) {
            case "look": return "Appearance & look";
            case "calls": return "Calls & answering";
            case "dialer": return "Dialer & log";
            case "block": return "Nuisance calls";
            case "privacy": return "Privacy & lock";
            case "sos": return "Emergency";
            case "tools": return "Tools & backup";
            default: return "About & help";
        }
    }

    private boolean in(String g) { return g.equals(group); }

    /**
     * The top page: one row per category. Every row opens this same screen with the category named,
     * so a detail page is the same code with a smaller list, and nothing lives in two places.
     */
    private void buildTop() {
        LinearLayout card = T.group(this);
        cat(card, "look", R.drawable.ic_palette, T.ACCENTS[0], "Appearance & look", "Theme, background, text size, language");
        cat(card, "calls", R.drawable.ic_call, T.ACCENTS[0], "Calls & answering", "Answering, call screen, photos, reminders");
        cat(card, "dialer", R.drawable.ic_dialpad, T.ACCENTS[0], "Dialer & log", "Opening tab, taps, swipes, speed dial");
        cat(card, "block", R.drawable.ic_block, T.ACCENTS[0], "Blocking & spam", "Blocking, silencing, verification codes");
        cat(card, "privacy", R.drawable.ic_shield, T.ACCENTS[0], "Privacy & lock", "App lock, private contacts");
        cat(card, "sos", R.drawable.ic_alarm, T.ACCENTS[0], "Emergency", "Contact, five presses, numbers");
        cat(card, "tools", R.drawable.ic_heart, T.ACCENTS[0], "Tools & backup", "Card, cleanup, backup, Excel");
        cat(card, "help", R.drawable.ic_info, T.ACCENTS[0], "About & help", "Suggestion, support, updates");
        box.addView(card);
    }

    /**
     * One category: the title on its own line and the description under it, both starting at the
     * same left edge as every other row. Side by side, each description started wherever its title
     * ended, so the column never lined up and long ones were cut mid-word.
     */
    private void cat(LinearLayout card, String key, int icon, int color, String title, String sub) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.addView(T.iconBox(this, icon, color));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), 0, dp(8), 0);
        TextView t = G.tv(this, com.r3.common.Loc.t(title), 16, T.onCard(this, 0xFFFFFFFF));
        t.setMaxLines(2);
        TextView d = G.tv(this, com.r3.common.Loc.t(sub), 13, T.onCard(this, 0xCCFFFFFF));
        d.setSingleLine(true);
        d.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(t, new LinearLayout.LayoutParams(-1, -2));
        col.addView(d, new LinearLayout.LayoutParams(-1, -2));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        row.addView(T.icon(this, R.drawable.ic_chevron, 20, T.onCard(this, 0x99FFFFFF)));
        row.setOnClickListener(v -> startActivity(new Intent(this, PhoneSettingsActivity.class).putExtra("group", key)));
        T.add(this, card, row);
    }

    private void build() {
        // Choosing something rebuilds this page (and the appearance rows recreate it). Either way the
        // person stays where they were: the scroll is taken before and put back after the new rows land.
        final int keep = keepScroll >= 0 ? keepScroll : (scroller == null ? 0 : scroller.getScrollY());
        keepScroll = -1;
        box.removeAllViews();

        if (group == null) { buildTop(); return; }

        if (in("calls")) {
            box.addView(sec("Calls"));
            LinearLayout cs = T.group(this);
            T.add(this, cs, T.row(this, R.drawable.ic_call, G.callGreen(this), com.r3.common.Loc.t("Answer style"),
                    AnswerPick.currentName(this), () -> AnswerPick.picker(this)));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_person, T.accent(this), com.r3.common.Loc.t("Contact photo on incoming calls"), "photoIn", true));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_person, T.accent(this), com.r3.common.Loc.t("Contact photo on outgoing calls"), "photoOut", true));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_palette, T.accent(this), com.r3.common.Loc.t("Blur the photo"), "photoBlur", false));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_ring, T.accent(this), com.r3.common.Loc.t("Vibrate when the call connects"), "vibConnect", true));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_call, G.callGreen(this), com.r3.common.Loc.t("Turn screen off at your ear"), "proximity", true));
            LinearLayout ic = cs;   // the same card: one Calls section, not four
            T.add(this, ic, T.segment(this, com.r3.common.Loc.t("Incoming call style"), new String[]{com.r3.common.Loc.t("Auto"), com.r3.common.Loc.t("Pop-up"), com.r3.common.Loc.t("Full screen")}, sp.getInt("inStyle", 0),
                    v -> sp.edit().putInt("inStyle", v).apply()));
            T.add(this, ic, T.segment(this, com.r3.common.Loc.t("Floating answer buttons (hold to move them)"), new String[]{com.r3.common.Loc.t("Off"), com.r3.common.Loc.t("Right"), com.r3.common.Loc.t("Left")}, sp.getInt("thumb", 0),
                    v -> sp.edit().putInt("thumb", v).apply()));
            T.add(this, ic, T.switchRow(this, R.drawable.ic_call, G.callGreen(this), com.r3.common.Loc.t("Floating call bubble (tap to return)"), "capsule", true));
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
            T.add(this, ic, T.row(this, R.drawable.ic_info, T.accent(this), com.r3.common.Loc.t("Display over other apps"), canDraw ? com.r3.common.Loc.t("Allowed") : com.r3.common.Loc.t("Allow"), askOverlay));
            // The ringer can only come back on a silent phone with this access, so it is asked for plainly,
            // right beside the other incoming-call switches it belongs to.
            if (!Silence.allowed(this)) {
                T.add(this, ic, T.row(this, R.drawable.ic_moon, T.accent(this),
                        com.r3.common.Loc.t("Let the ringer work when someone calls twice"),
                        com.r3.common.Loc.t("Needed to bring the ringer back on a silent phone"), () -> Silence.ask(this)));
            }

            T.add(this, cs, T.row(this, R.drawable.ic_call, G.callGreen(this), com.r3.common.Loc.t("Call screen"),
                    com.r3.common.Loc.t("Buttons, order and the photo"), () -> startActivity(new Intent(this, CallScreenActivity.class))));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_sim, 0xFF8E8E93, com.r3.common.Loc.t("Hide phone numbers"), "hideNumbers", false));
            // The line a call used is part of the row now, on every screen: there is nothing to switch off.
            T.add(this, cs, T.switchRow(this, R.drawable.ic_missed, 0xFFFF453A,
                    com.r3.common.Loc.t("Remind me about a missed call"), Reminder.KEY_ON, true));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_edit, T.accent(this),
                    com.r3.common.Loc.t("Note after a call"), Notes.KEY_ON, false));
            T.add(this, cs, T.switchRow(this, R.drawable.ic_bluetooth, T.accent(this),
                    com.r3.common.Loc.t("Send the call to the car"), EarSwitch.KEY_ON, true));
            T.add(this, cs, T.row(this, R.drawable.ic_person_add, T.accent(this), com.r3.common.Loc.t("Keep in touch"),
                    KeepInTouch.numbers(this).size() + com.r3.common.Loc.t(" people"),
                    () -> startActivity(new Intent(this, KeepInTouchActivity.class))));
            T.add(this, cs, T.row(this, R.drawable.ic_info, T.accent(this), com.r3.common.Loc.t("Call statistics"),
                    com.r3.common.Loc.t("Who you talk to most, and the last seven days"), () -> startActivity(new Intent(this, StatsActivity.class))));
            T.add(this, cs, T.row(this, R.drawable.ic_missed, 0xFFFF453A, com.r3.common.Loc.t("How long after"),
                    Reminder.minutes(this) + " " + com.r3.common.Loc.t("min"), this::remindMinutes));
            box.addView(cs);
        }

        if (in("dialer")) {
            box.addView(sec("Dialing"));
            LinearLayout dl = T.group(this);
        
            T.add(this, dl, T.segment(this, com.r3.common.Loc.t("Open the app on"), new String[]{com.r3.common.Loc.t("Recents"), com.r3.common.Loc.t("Keypad"), com.r3.common.Loc.t("Contacts")}, sp.getInt("startTab", 0),
                    v -> sp.edit().putInt("startTab", v).putBoolean("startTabSet", true).apply()));
            T.add(this, dl, T.segment(this, com.r3.common.Loc.t("Tapping a person"), new String[]{com.r3.common.Loc.t("Opens profile"), com.r3.common.Loc.t("Calls")}, sp.getInt("tapAction", 0),
                    v -> sp.edit().putInt("tapAction", v).apply()));
            T.add(this, dl, T.segment(this, com.r3.common.Loc.t("Swipe a name to the right"), new String[]{com.r3.common.Loc.t("Calls"), com.r3.common.Loc.t("Messages")}, sp.getInt("swipeRight", 0),
                    v -> sp.edit().putInt("swipeRight", v).apply()));
            T.add(this, dl, T.switchRow(this, R.drawable.ic_history, T.accent(this), com.r3.common.Loc.t("Merge repeated numbers (per day)"), "mergeLog", true));
            T.add(this, dl, T.switchRow(this, R.drawable.ic_sim, T.accent(this), com.r3.common.Loc.t("Ask which SIM for every call"), "askSim", false));
            T.add(this, dl, T.row(this, R.drawable.ic_dialpad, 0xFF8E8E93, com.r3.common.Loc.t("Speed dial (hold keys 1-9)"), speedCount() + com.r3.common.Loc.t(" set"), this::speedDialMenu));

            box.addView(dl);
        }

        if (in("look")) {
            box.addView(sec("Appearance"));
            LinearLayout ap = T.group(this);
            final android.content.SharedPreferences scalePrefs = getSharedPreferences("phone", 0);
            T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Theme"), new String[]{com.r3.common.Loc.t("Glass"), com.r3.common.Loc.t("Dark"), com.r3.common.Loc.t("Black"), com.r3.common.Loc.t("Calm")}, sp.getInt("theme", 0), v -> {
                // The calm look starts on sage, the accent the admin app uses; a colour he picked himself is kept.
                if (v == 3 && sp.getInt("accent", 0) == 0) sp.edit().putInt("accent", T.SAGE);
                sp.edit().putInt("theme", v).apply();
                recreate();
            }));
            // Every background lives on one page now: the eight photographs that ship with the
            // app, a picture from the person's own gallery, the painted looks, and none.
            // Frame timing for whoever is chasing a stutter: on, it writes what the app's frames
            // really cost, and the line under it is the last thing it measured.
            T.add(this, ap, T.switchRow(this, R.drawable.ic_gear, T.accent(this),
                    com.r3.common.Loc.t("Frame timing (diagnostics)"), Jank.KEY, false));
            String jankLast = sp.getString("jankLast", "");
            if (sp.getBoolean(Jank.KEY, false)) {
                TextView jl = G.tv(this, jankLast.isEmpty() ? com.r3.common.Loc.t("Collecting frames\u2026") : jankLast, 12, G.pageInk(this, 0x99F2F4F8));
                jl.setPadding(dp(16), 0, dp(16), dp(10));
                ap.addView(jl);
            }
            T.add(this, ap, T.row(this, R.drawable.ic_image, T.accent(this), com.r3.common.Loc.t("Background"),
                    com.r3.common.Loc.t("Photos, your own picture, or none"),
                    () -> startActivityForResult(new android.content.Intent(this, WallpaperActivity.class), 43)));
            LinearLayout bl = new LinearLayout(this);
            bl.setOrientation(LinearLayout.VERTICAL);
            bl.setPadding(dp(14), dp(10), dp(14), dp(12));
            TextView bt = G.tv(this, com.r3.common.Loc.t("Background blur: ") + gp.getInt("wallBlur", 0), 15, G.pageInk(this, 0xFFFFFFFF));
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
            // No "App icon" row: there is one flat icon now, so a picker would be a dead choice.
            LinearLayout colors = new LinearLayout(this);
            colors.setOrientation(LinearLayout.VERTICAL);
            colors.setPadding(dp(14), dp(10), dp(14), dp(12));
            colors.addView(G.tv(this, com.r3.common.Loc.t("Accent colour"), 15, G.pageInk(this, 0xFFFFFFFF)));
            LinearLayout dots = new LinearLayout(this);
            dots.setPadding(0, dp(10), 0, 0);
            int cur = sp.getInt("accent", 0);
            // The glass and calm pages draw sage whatever is stored: the tick has to agree with them.
            if ((T.mode(this) == 0 || T.mode(this) == 3) && cur == 0) cur = T.SAGE;
            for (int i = 0; i < T.ACCENTS.length; i++) {
                final int idx = i;
                View c = T.badge(this, i == cur ? R.drawable.ic_check : R.drawable.ic_info, 34, i == cur ? 19 : 1, G.circle(T.ACCENTS[i]), G.pageInk(this, 0xFFFFFFFF));
                ((LinearLayout.LayoutParams) c.getLayoutParams()).rightMargin = dp(8);
                c.setOnClickListener(v -> { sp.edit().putInt("accent", idx).apply(); recreate(); });
                dots.addView(c);
            }
            // Seven dots no longer fit one line on a narrow phone: the row scrolls instead of clipping.
            android.widget.HorizontalScrollView dotScroll = new android.widget.HorizontalScrollView(this);
            dotScroll.setHorizontalScrollBarEnabled(false);
            dots.setPadding(0, dp(10), dp(14), 0);
            dotScroll.addView(dots);
            colors.addView(dotScroll);
            T.add(this, ap, colors);
            T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Text size"),
                    new String[]{com.r3.common.Loc.t("Small"), com.r3.common.Loc.t("Default"), com.r3.common.Loc.t("Large"), com.r3.common.Loc.t("Extra large")},
                    textIndex(com.r3.common.G.textScale(this)), v -> {
                        scalePrefs.edit().putFloat("textScale", new float[]{0.9f, 1f, 1.15f, 1.3f}[v]).apply();
                        com.r3.common.G.resetScale();
                        recreate();
                    }));
            T.add(this, ap, T.segment(this, com.r3.common.Loc.t("Display size"),
                    new String[]{com.r3.common.Loc.t("Small"), com.r3.common.Loc.t("Default"), com.r3.common.Loc.t("Large")},
                    scaleIndex(com.r3.common.G.uiScale(this)), v -> {
                        scalePrefs.edit().putFloat("dispScale", v == 0 ? 0.88f : v == 2 ? 1.14f : 1f).apply();
                        com.r3.common.G.resetScale();
                        recreate();
                    }));
            final float recDisp = com.r3.common.G.recommendedDisplay(this);
            T.add(this, ap, T.row(this, R.drawable.ic_info, G.callGreen(this), com.r3.common.Loc.t("Recommended for this phone"),
                    com.r3.common.Loc.t("Tap to apply"), () -> {
                        scalePrefs.edit().putFloat("dispScale", recDisp).putFloat("textScale", 1f).apply();
                        com.r3.common.G.resetScale();
                        recreate();
                    }));
            // Three languages, always in this order: English, فصحى, مصري.
            T.add(this, ap, T.segment(this, "Language", new String[]{"English", "\u0627\u0644\u0639\u0631\u0628\u064a\u0629", "\u0645\u0635\u0631\u064a"},
                    langIndex(com.r3.common.Loc.mode()), v -> {
                        com.r3.common.Loc.setMode(this, new String[]{"en", "ar", "arz"}[v]);
                        startActivity(new Intent(this, DialerActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                    }));
            box.addView(ap);
        }

        if (in("block")) {
            box.addView(sec("Nuisance calls"));
            LinearLayout nc = T.group(this);
            boolean role = hasScreeningRole();
            if (!role) {
                T.add(this, nc, T.row(this, R.drawable.ic_block, 0xFFFF453A,
                        com.r3.common.Loc.t("Allow call screening"),
                        com.r3.common.Loc.t("Needed before blocking"), this::askScreeningRole));
            }
            T.add(this, nc, T.switchRow(this, R.drawable.ic_block, 0xFFFF453A,
                    com.r3.common.Loc.t("Block the numbers in my list"), "screenBlocked", false));
            T.add(this, nc, T.switchRow(this, R.drawable.ic_info, T.accent(this),
                    com.r3.common.Loc.t("Silence unknown numbers that keep calling"), "screenSpam", false));
            T.add(this, nc, T.switchRow(this, R.drawable.ic_info, T.accent(this),
                    com.r3.common.Loc.t("Read verification codes"), Otp.KEY_ON, true));
            T.add(this, nc, T.row(this, R.drawable.ic_delete, 0xFF8E8E93, com.r3.common.Loc.t("Blocked numbers"),
                    Blocked.count(this) + com.r3.common.Loc.t(" blocked"), () -> startActivity(new Intent(this, BlockedActivity.class))));
            box.addView(nc);
        }

        if (in("privacy")) {
            box.addView(sec("Privacy and security"));
            LinearLayout pv = T.group(this);
            T.add(this, pv, lockRow());
            T.add(this, pv, T.row(this, R.drawable.ic_info, T.accent(this), com.r3.common.Loc.t("Private contacts"),
                    com.r3.common.Loc.t("Private list") + "  \u00b7  " + Private.count(this), () -> startActivity(new Intent(this, PrivateActivity.class))));
            box.addView(pv);
        }

        if (in("sos")) {
            box.addView(sec("Emergency"));
            LinearLayout em = T.group(this);
            T.add(this, em, T.row(this, R.drawable.ic_call, 0xFFFF453A, com.r3.common.Loc.t("Emergency contact"),
                    Emergency.number(this).isEmpty() ? com.r3.common.Loc.t("Not set")
                            : (Emergency.name(this).isEmpty() ? Emergency.number(this) : Emergency.name(this)),
                    this::pickEmergency));
            T.add(this, em, T.switchRow(this, R.drawable.ic_alarm, 0xFFFF453A,
                    com.r3.common.Loc.t("Five presses of a volume key"), Emergency.KEY_ON, false));
            T.add(this, em, T.row(this, R.drawable.ic_alarm, 0xFFFF453A,
                    com.r3.common.Loc.t("Send an SOS now"),
                    com.r3.common.Loc.t("One press sends your place"), this::sendSos));
            T.add(this, em, T.row(this, R.drawable.ic_note, 0xFFFF453A,
                    com.r3.common.Loc.t("Emergency message text"),
                    com.r3.common.Loc.t("{location} and {time} are filled in by themselves"), this::editSosText));
            T.add(this, em, T.row(this, R.drawable.ic_shield, 0xFFFF453A, com.r3.common.Loc.t("Emergency numbers"),
                    com.r3.common.Loc.t("One tap each"), () -> startActivity(new Intent(this, EmergencyNumbersActivity.class))));
            box.addView(em);
        }

        if (in("tools")) {
            box.addView(sec("Backup and tools"));
            LinearLayout bp = T.group(this);
            T.add(this, bp, T.row(this, R.drawable.ic_heart, 0xFFFF4D8D, com.r3.common.Loc.t("Relations & effects"), com.r3.common.Loc.t("Hearts, frames, colours"),
                    () -> startActivity(new Intent(this, RelationsActivity.class))));
            T.add(this, bp, T.row(this, R.drawable.ic_person, 0xFF4E9E6A, com.r3.common.Loc.t("My card"),
                    com.r3.common.Loc.t("Your number as a square"), () -> startActivity(new Intent(this, MyCardActivity.class))));
            T.add(this, bp, T.row(this, R.drawable.ic_people, T.accent(this), com.r3.common.Loc.t("Contact cleanup"),
                    com.r3.common.Loc.t("Duplicates and empty names"), () -> startActivity(new Intent(this, CleanupActivity.class))));

            T.add(this, bp, T.row(this, R.drawable.ic_download, T.accent(this), com.r3.common.Loc.t("Save my settings to a file"),
                    com.r3.common.Loc.t("The look and blocked numbers"), () -> Backup.export(this)));
            T.add(this, bp, T.row(this, R.drawable.ic_copy, T.accent(this), com.r3.common.Loc.t("Restore settings from a file"),
                    com.r3.common.Loc.t("From a file, on any phone"), () -> Backup.restore(this)));
            T.add(this, bp, T.row(this, R.drawable.ic_download, T.accent(this), com.r3.common.Loc.t("Export names and calls to Excel"),
                    com.r3.common.Loc.t("One Excel file"), () -> Export.start(this)));
            T.add(this, bp, T.row(this, R.drawable.ic_info, T.accent(this), com.r3.common.Loc.t("Something went wrong?"),
                    com.r3.common.Loc.t("Send the last error with one tap"), this::showBugReport));
            box.addView(bp);
        }

        if (in("help")) {
            box.addView(sec("About the app"));
            LinearLayout ag = T.group(this);
            boolean def = isDefault();
            Runnable ask = def ? null : new Runnable() { @Override public void run() { askDefault(); } };
            T.add(this, ag, T.row(this, R.drawable.ic_call, G.callGreen(this), com.r3.common.Loc.t("Default Phone app"), def ? com.r3.common.Loc.t("Yes") : com.r3.common.Loc.t("Set now"), ask));
            T.add(this, ag, T.switchRow(this, R.drawable.ic_info, 0xFF8E8E93, com.r3.common.Loc.t("Send anonymous usage count"), "usageCount", true));
            // The feedback form had no way in from Settings: the screen existed but nothing opened it.
            T.add(this, ag, T.row(this, R.drawable.ic_info, T.accent(this), com.r3.common.Loc.t("Tour the app again"),
                    com.r3.common.Loc.t("Every screen, step by step"), () -> {
                        Tour.start(this);
                        Intent ti = new Intent(this, DialerActivity.class);
                        ti.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        startActivity(ti);
                    }));
            T.add(this, ag, T.row(this, R.drawable.ic_mail, 0xFFFF9500, com.r3.common.Loc.t("Suggestion or complaint"),
                    com.r3.common.Loc.t("Tell us what you think"), () -> startActivity(new Intent(this, FeedbackActivity.class))));

            LinearLayout sg = ag;
            T.add(this, sg, T.row(this, R.drawable.ic_heart, 0xFFFF4D8D, com.r3.common.Loc.t("Support the Developer"), com.r3.common.Loc.t("Keep the app free"),
                    () -> SupportUi.showSupport(this)));
            T.add(this, sg, T.row(this, R.drawable.ic_star, 0xFFFFB300, com.r3.common.Loc.t("Top Supporters"), com.r3.common.Loc.t("The people keeping it going"),
                    () -> SupportUi.showSupporters(this)));

            LinearLayout ab = ag;
            T.add(this, ab, T.row(this, R.drawable.ic_info, T.accent(this), com.r3.common.Loc.t("About & developer"), "", () -> startActivity(new Intent(this, AboutActivity.class))));
            if (!BuildConfig.STORE_BUILD)   // the store version updates through the store only
                T.add(this, ab, T.row(this, R.drawable.ic_download, G.callGreen(this), com.r3.common.Loc.t("Check for updates"),
                    "v" + Edition.versionName(this), () -> Edition.openUpdateScreen(this)));

            box.addView(ag);
        }

        // put the page back where it was, once the new rows have been laid out
        if (keep > 0 && scroller != null) {
            final int y = keep;
            scroller.post(() -> scroller.scrollTo(0, y));
            box.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override public void onLayoutChange(View v, int l, int t, int r, int bb, int ol, int ot, int or, int ob) {
                    v.removeOnLayoutChangeListener(this);
                    scroller.scrollTo(0, y);
                }
            });
        }
    }

    /** A switch that redraws the page when it changes, so the rows it unlocks appear straight away. */
    private View switchAndRebuild(int icon, int color, String title, String key, boolean def) {
        View row = T.switchRow(this, icon, color, title, key, def);
        if (row instanceof LinearLayout) {
            LinearLayout ll = (LinearLayout) row;
            for (int i = 0; i < ll.getChildCount(); i++) {
                View ch = ll.getChildAt(i);
                if (ch instanceof android.widget.Switch) {
                    ((android.widget.Switch) ch).setOnCheckedChangeListener((b, on) -> {
                        T.sp(this).edit().putBoolean(key, on).apply();
                        build();
                    });
                }
            }
        }
        return row;
    }

    @Override
    public void onRequestPermissionsResult(int rc, String[] perms, int[] res) {
        super.onRequestPermissionsResult(rc, perms, res);
        if (rc == 41) build();
    }

    private void openContacts() {
        Intent i = getPackageManager().getLaunchIntentForPackage("com.r3.contacts");
        if (i != null) startActivity(i);
        else Toast.makeText(this, com.r3.common.Loc.t("3R Contacts is not installed"), Toast.LENGTH_SHORT).show();
    }

    /** 0 English, 1 فصحى, 2 مصري - the order of the language row. */
    private static int langIndex(String mode) {
        return "ar".equals(mode) ? 1 : "arz".equals(mode) ? 2 : 0;
    }

    private static int scaleIndex(float s) { return s < 0.95f ? 0 : s > 1.08f ? 2 : 1; }

    private static int textIndex(float t) { return t < 0.95f ? 0 : t < 1.05f ? 1 : t < 1.22f ? 2 : 3; }

    private void pickPhoto() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(com.r3.common.Loc.t("image/*")), 31);
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("No photo picker"), Toast.LENGTH_SHORT).show(); }
    }

    @Override
    protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc == Backup.EXPORT || rc == Backup.IMPORT) { Backup.onResult(this, rc, res, d); return; }
        if (rc == Export.REQUEST) { Export.onResult(this, rc, res, d); return; }
        if (rc == 43) { recreate(); return; }
        if (rc == 62) { emergencyPicked(rc, res, d); return; }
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

    private boolean isDefault() {
        try { return getPackageName().equals(getSystemService(TelecomManager.class).getDefaultDialerPackage()); }
        catch (Exception e) { return false; }
    }

    private void askDefault() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 29) startActivityForResult(getSystemService(RoleManager.class).createRequestRoleIntent(RoleManager.ROLE_DIALER), 5);
            else startActivityForResult(new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName()), 5);
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Unavailable"), Toast.LENGTH_SHORT).show(); }
    }

    /** True when Android has given this app the call-screening role; without it nothing is filtered. */
    private boolean hasScreeningRole() {
        if (android.os.Build.VERSION.SDK_INT < 29) return false;
        try {
            android.app.role.RoleManager rm = getSystemService(android.app.role.RoleManager.class);
            return rm != null && rm.isRoleHeld(android.app.role.RoleManager.ROLE_CALL_SCREENING);
        } catch (Throwable t) {
            return false;
        }
    }

    private void askScreeningRole() {
        if (android.os.Build.VERSION.SDK_INT < 29) return;
        try {
            android.app.role.RoleManager rm = getSystemService(android.app.role.RoleManager.class);
            if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_CALL_SCREENING)) {
                startActivityForResult(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_CALL_SCREENING), 43);
            }
        } catch (Throwable ignored) {}
    }

    /** The last error, the version and the phone, ready to send or copy. */
    /** Who the five presses write to. */
    /**
     * The words of the message, written by the person. {location} and {time} are filled in by the
     * app; if he deletes them they are added at the end, so nothing the message needs goes missing.
     */
    private void editSosText() {
        try {
            final android.widget.EditText in = new android.widget.EditText(this);
            in.setText(Emergency.template(this));
            in.setMinLines(4);
            in.setMaxLines(9);
            in.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
            in.setPadding(dp(16), dp(12), dp(16), dp(12));
            new android.app.AlertDialog.Builder(this)
                    .setTitle(com.r3.common.Loc.t("Emergency message text"))
                    .setMessage(com.r3.common.Loc.t("{location} and {time} are filled in by themselves"))
                    .setView(in)
                    .setPositiveButton(com.r3.common.Loc.t("Save"), (d, w) -> {
                        T.sp(this).edit().putString(Emergency.KEY_TEXT, in.getText().toString().trim()).apply();
                        build();
                    })
                    .setNegativeButton(com.r3.common.Loc.t("Cancel"), null)
                    .show();
        } catch (Exception ignored) {}
    }

    /** The big button in Settings: the same message the five presses send, one press away. */
    private void sendSos() {
        boolean went = Emergency.send(this);
        Toast.makeText(this, went ? com.r3.common.Loc.t("The SOS is sent")
                : com.r3.common.Loc.t("The SOS is waiting for a network"), Toast.LENGTH_LONG).show();
    }

    private void pickEmergency() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_PICK,
                    android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI), 62);
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("No contacts on this phone"), Toast.LENGTH_SHORT).show();
        }
    }

    private void emergencyPicked(int rc, int res, Intent d) {
        if (rc != 62 || res != RESULT_OK || d == null || d.getData() == null) return;
        android.database.Cursor c = null;
        try {
            c = getContentResolver().query(d.getData(), new String[]{
                    android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER,
                    android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                Emergency.setTarget(this, c.getString(0), c.getString(1));
                recreate();
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
    }

    /** Five minutes, or an hour: the wait before a missed call comes back as a nudge. */
    private void remindMinutes() {
        final int[] choices = Reminder.CHOICES;
        String[] labels = new String[choices.length];
        for (int i = 0; i < choices.length; i++) labels[i] = choices[i] + " " + com.r3.common.Loc.t("min");
        new android.app.AlertDialog.Builder(this)
                .setTitle(com.r3.common.Loc.t("How long after"))
                .setItems(labels, (d, w) -> { Reminder.setMinutes(this, choices[w]); recreate(); })
                .setNegativeButton(com.r3.common.Loc.t("Close"), null)
                .show();
    }

    private void showBugReport() {
        String text = BugReport.collect(this);
        new android.app.AlertDialog.Builder(this)
                .setTitle(com.r3.common.Loc.t("Something went wrong?"))
                .setMessage(text)
                .setPositiveButton(com.r3.common.Loc.t("Send"), (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_SUBJECT, "3R Phone " + BuildConfig.VERSION_NAME)
                            .putExtra(Intent.EXTRA_TEXT, text);
                    try { startActivity(Intent.createChooser(i, com.r3.common.Loc.t("Send"))); }
                    catch (Exception ignored) {}
                })
                .setNeutralButton(com.r3.common.Loc.t("Copy"), (d, w) -> {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("3R Phone", text));
                    android.widget.Toast.makeText(this, com.r3.common.Loc.t("Copied"), android.widget.Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(com.r3.common.Loc.t("Close"), null)
                .show();
    }

}
