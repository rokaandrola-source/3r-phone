package com.r3.phone;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * The app's face on the home screen. Three launcher aliases ship in the manifest, exactly one of
 * them enabled: choosing another swaps which one the launcher shows, without reinstalling.
 */
final class IconPick {

    static final String KEY = "iconPick";
    private static final String[] ALIASES = {".Icon1", ".Icon2", ".Icon3"};

    private IconPick() {}

    /** The gradient face ships as the default: it is the icon a fresh install shows. */
    static final int DEFAULT = 2;

    static int current(Context c) { return DEFAULT; }   // one face now: the old pick is not read any more

    /** Every alias now draws the same approved face. A phone that had another face chosen keeps
     *  the alias it enabled before, so put the default one back once, on the next start. */
    static void heal(Context c) {
        if (!T.sp(c).contains(KEY) && T.sp(c).getInt(KEY, DEFAULT) == DEFAULT) return;
        apply(c, DEFAULT);
        T.sp(c).edit().remove(KEY).apply();
    }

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

    /** Names of the three faces, in the order the aliases sit in the manifest. */
    private static String[] names() {
        return new String[]{Loc.t("Solid green"), Loc.t("Light"), Loc.t("Gradient")};
    }

    /** The name of the face the app is showing now, for the settings row. */
    static String currentName(Context c) { return names()[current(c)]; }

    /**
     * Shows the three faces as the launcher will draw them, big, and only swaps the icon when the
     * person taps «تم». Nothing changes on the home screen while he is still looking.
     */
    static void picker(final Activity a) {
        final Dialog d = new Dialog(a);
        View card = card(a, () -> {
            try { d.dismiss(); } catch (Exception ignored) {}
            try { a.recreate(); } catch (Exception ignored) {}
        });
        d.setContentView(card);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        try { d.show(); } catch (Exception ignored) {}
        if (w != null) {
            int width = Math.min(a.getResources().getDisplayMetrics().widthPixels - 48 * (int) G.dp(a, 1), (int) G.dp(a, 380));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    /** The picker's own card, so the same view can be drawn for a preview. */
    static View card(final Activity a, final Runnable after) {
        final int[] chosen = {current(a)};
        final int[] icons = {R.mipmap.ic_launcher_1, R.mipmap.ic_launcher_2, R.mipmap.ic_launcher_3};
        final String[] names = names();
        final int dp = (int) G.dp(a, 1);
        final int accent = T.accent(a);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20 * dp, 20 * dp, 20 * dp, 12 * dp);
        card.setBackground(G.round(a, 22 * dp, G.calm(a) ? 0xFFFFFFFF : 0xFF1B1E1C));

        TextView title = G.tv(a, "App icon", 18, 0xFFFFFFFF);
        title.setTypeface(Loc.bold());
        card.addView(title);
        TextView hint = G.tv(a, "This is how it looks on your home screen", 13, 0x99FFFFFF);
        hint.setPadding(0, 6 * dp, 0, 0);
        card.addView(hint);

        LinearLayout tiles = new LinearLayout(a);
        tiles.setGravity(Gravity.CENTER);
        tiles.setPadding(0, 18 * dp, 0, 4 * dp);
        final FrameLayout[] rings = new FrameLayout[icons.length];
        for (int i = 0; i < icons.length; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);

            FrameLayout ring = new FrameLayout(a);
            ring.setPadding(5 * dp, 5 * dp, 5 * dp, 5 * dp);
            ImageView face = new ImageView(a);
            try {
                face.setImageBitmap(G.roundIcon(a.getDrawable(icons[i]), 68 * dp));
            } catch (Exception ignored) {}
            ring.addView(face, new FrameLayout.LayoutParams(68 * dp, 68 * dp));
            col.addView(ring, new LinearLayout.LayoutParams(-2, -2));
            rings[i] = ring;

            TextView label = G.tv(a, names[i], 11, 0xCCFFFFFF);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, 8 * dp, 0, 0);
            col.addView(label);

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            tiles.addView(col, clp);
            View hit = col;
            hit.setOnClickListener(v -> {
                chosen[0] = idx;
                paint(rings, chosen[0], accent, dp);
            });
        }
        paint(rings, chosen[0], accent, dp);
        card.addView(tiles);

        LinearLayout buttons = new LinearLayout(a);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        buttons.setPadding(0, 14 * dp, 0, 0);
        TextView cancel = G.tv(a, "Cancel", 15, 0x99FFFFFF);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, 12 * dp, 0, 12 * dp);
        cancel.setOnClickListener(v -> after.run());
        buttons.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView done = G.tv(a, "Done", 15, 0xFFFFFFFF);
        done.setTextColor(0xFFFFFFFF);   // the label sits on the accent fill, so it stays white in every theme
        done.setTypeface(Loc.bold());
        done.setGravity(Gravity.CENTER);
        done.setPadding(0, 12 * dp, 0, 12 * dp);
        done.setBackground(G.round(a, 14 * dp, accent));
        done.setOnClickListener(v -> {
            apply(a, chosen[0]);
            after.run();
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, -2, 1f);
        dlp.leftMargin = 10 * dp;
        buttons.addView(done, dlp);
        card.addView(buttons);
        return card;
    }

    /** Rings the face he is looking at, so the preview shows the pick before «تم» is pressed. */
    private static void paint(FrameLayout[] rings, int chosen, int accent, int dp) {
        for (int i = 0; i < rings.length; i++) {
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            g.setColor(android.graphics.Color.TRANSPARENT);
            g.setCornerRadius(dp * 68 * 0.225f + dp * 5);
            if (i == chosen) g.setStroke(dp * 3, accent);
            else g.setStroke(Math.max(1, dp / 2), 0x22000000);   // a hairline so the light face still reads on a white card
            rings[i].setBackground(g);
        }
    }
}
