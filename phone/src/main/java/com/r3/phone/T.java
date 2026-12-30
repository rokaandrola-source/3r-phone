package com.r3.phone;

import com.r3.common.Loc;

import android.app.ActivityManager;

import android.content.Context;
import android.graphics.Color;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import com.r3.common.G;

/** Theme (glass / dark / black + accent colour) and small UI builders shared by every screen. */
public final class T {
    public interface IntCb { void on(int v); }

    /**
     * A switch drawn here rather than by the platform, so off is a quiet grey and on is the accent
     * colour in every look, on every phone, and in every render of it.
     */
    public static class Toggle extends View {
        private boolean on;
        private IntCb cb;

        public Toggle(Context c) {
            super(c);
            setLayoutParams(new LinearLayout.LayoutParams(G.dp(c, 46), G.dp(c, 26)));
        }

        public boolean isChecked() { return on; }

        /** Sets the state without telling the listener: used for the value that comes from the phone. */
        public void setChecked(boolean v) { setChecked(v, false); }

        public void setChecked(boolean v, boolean notify) {
            boolean changed = on != v;
            on = v;
            invalidate();
            if (notify && changed && cb != null) cb.on(v ? 1 : 0);
        }

        public void toggle() { setChecked(!on, true); }

        public void setOnChange(IntCb c) { cb = c; }

        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            int w = getWidth(), h = getHeight();
            float r = h / 2f;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            // An off switch has to look like a switch. The old off track sat a shade off the card,
            // so a row with its switch off looked like a row with no switch at all.
            final boolean light = G.inkPage(c);
            int track = on ? (light ? accentDeep(c) : accent(c))
                    : (light ? 0xFF8E949E : 0xFF8A929D);
            p.setColor(track);
            cv.drawRoundRect(0, 0, w, h, r, r, p);
            float inset = G.dp(c, 2);
            float d = h - inset * 2;
            float x = on ? w - inset - d : inset;
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) x = w - x - d;
            // The knob keeps a real edge on both states: white on the deep sage and on the grey,
            // dark ink on the sage track of the dark looks.
            p.setColor(on && !light ? 0xFF10231E : 0xFFFFFFFF);
            cv.drawCircle(x + d / 2f, h / 2f, d / 2f, p);
        }
    }

    // The sage green is the app's own accent and the first swatch, in every theme: the iOS blue
    // was rejected on the real phone. Blue is still here as the last choice.
    public static final int[] ACCENTS = {0xFF7EA69B, 0xFF30D158, 0xFFFF375F, 0xFFFF9F0A, 0xFFBF5AF2, 0xFF64D2FF, 0xFF0A84FF};
    /** Sage, the calm look's own accent: the last dot. */
    public static final int SAGE = 6;
    public static final String[] ACCENT_NAMES = {com.r3.common.Loc.t("Blue"), com.r3.common.Loc.t("Green"), com.r3.common.Loc.t("Pink"), com.r3.common.Loc.t("Orange"), com.r3.common.Loc.t("Purple"), com.r3.common.Loc.t("Cyan"), com.r3.common.Loc.t("Sage")};
    public static final int[] PALETTE = {0xFF6C7BD6, 0xFF8E6CD6, 0xFFD66C9E, 0xFFD6926C, 0xFF4FB3A6, 0xFF5A9BD6};

    private T() {}

    /** True on old / low-memory phones: animations are reduced to keep everything smooth. */
    public static boolean lite(Context c) {
        try { return ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).isLowRamDevice(); }
        catch (Exception e) { return false; }
    }

    public static SharedPreferences sp(Context c) { return c.getSharedPreferences("phone", 0); }
    public static int mode(Context c) { return sp(c).getInt("theme", 0); }
    public static String sig(Context c) { return mode(c) + "/" + sp(c).getInt("accent", 0); }

    public static int accent(Context c) {
        int i = sp(c).getInt("accent", 0);
        // Sage is the default everywhere, dark themes included.
        if (i == 0) return ACCENTS[0];
        return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, i))];
    }

    public static int lighten(int col, float f) {
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        r += (255 - r) * f; g += (255 - g) * f; b += (255 - b) * f;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** The chosen option in the glass segmented control: a white pill on a light grey track. */
    /** A darker cut of the accent, for small words that sit on a light page: the sage accent is a
     *  light green and reads 2.5:1 on white, which is under the 4.5:1 small text needs. */
    public static int accentDeep(Context c) {
        int a = accent(c);
        if (!G.inkPage(c)) return a;
        int r = (int) (Color.red(a) * 0.52f), g = (int) (Color.green(a) * 0.52f), b = (int) (Color.blue(a) * 0.52f);
        return Color.rgb(r, g, b);
    }

    /** The ink that belongs on an accent-filled button: the calm and glass sage is a light green,
     *  so white on it reads at 2.5:1. Dark ink there, white on the dark looks' blue. */
    public static int onAccent(Context c) {
        int a = accent(c);
        double l = 0.2126 * srgb(Color.red(a)) + 0.7152 * srgb(Color.green(a)) + 0.0722 * srgb(Color.blue(a));
        return l > 0.30 ? 0xFF10231E : 0xFFFFFFFF;   // a light accent takes dark ink, whatever the page
    }
    private static double srgb(int v) { double x = v / 255.0; return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4); }

    public static Drawable whitePill(Context c, float r) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFFFFFFFF);
        g.setCornerRadius(G.dp(c, r));
        g.setStroke(Math.max(1, G.dp(c, 1)), 0xFFE3E7EC);
        return g;
    }

    /**
     * The pill behind the chosen option in a dark look. It is one flat accent, not the gradient the
     * buttons use: the gradient painted nothing under the label on the black theme, so the dark ink
     * the light sage asks for landed on a black strip and read at 1.3:1.
     */
    public static Drawable chosenPill(Context c, float r) {
        return G.round(c, r, accent(c));
    }

    public static Drawable accentBg(Context c, float r) {
        int a = accent(c);
        // Calm and glass: one flat colour, no gradient, no light edge.
        if (mode(c) == 3 || mode(c) == 0) return G.round(c, r, a);
        return G.grad(c, r, new int[]{lighten(a, 0.28f), a}, 0x99FFFFFF);
    }

    /** True when a surface is light enough that white words on it would disappear. */
    public static boolean lightSurface(int surface) {
        int r = (surface >> 16) & 255, g = (surface >> 8) & 255, b = surface & 255;
        return (0.2126 * r + 0.7152 * g + 0.0722 * b) > 140;
    }

    /**
     * What a selection paints over the words it covers. It has to show on the field it sits on:
     * the number field of the glass look is a white pill, so the white wash it used to carry was
     * invisible there. The accent carries the selection in every look, deeper on a light field and
     * lighter on a dark one, so the same number reads as selected whichever look is on.
     */
    public static int selectionColor(Context c) {
        int a = accent(c);
        if (G.inkPage(c)) return (0x99 << 24) | (a & 0xFFFFFF);
        return (0x73 << 24) | (lighten(a, 0.45f) & 0xFFFFFF);
    }

    /** The colour a settings card actually draws, whichever look is on. */
    public static int cardSurface(Context c) {
        return mode(c) == 3 || mode(c) == 0 ? 0xFFFFFFFF : 0xFF232B3A;
    }

    /** Ink for the words on a card: taken from the card itself, never from the theme alone. */
    public static int onCard(Context c, int whiteInk) {
        if (!lightSurface(cardSurface(c))) return whiteInk;
        int a = whiteInk >>> 24;
        if (a >= 0xF0) return 0xFF1B1B1B;
        if (a >= 0x70) return 0xE01B1B1B;
        return 0x991B1B1B;
    }

    public static Drawable card(Context c, float r) {
        int m = mode(c);
        if (m == 0) return G.glass(c, r);
        if (m == 3) {   // calm: a white card on an off-white page, thin border, no translucency
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(0xFFFFFFFF);
            g.setCornerRadius(G.dp(c, r));
            g.setStroke(G.dp(c, 1), 0xFFE3E6E0);
            return g;
        }
        return G.grad(c, r, new int[]{0x2EFFFFFF, 0x14FFFFFF}, 0x33FFFFFF);
    }

    /** The page colour with no transparency: a page whose text must read over any wallpaper. */
    public static int opaquePage(Context c) {
        int m = mode(c);
        if (m == 3) return 0xFFFAFAF8;
        if (m == 0) return G.GLASS_PAGE;
        if (m == 2) return 0xFF000000;
        int a = accent(c);
        int r = (0x0B * 9 + ((a >> 16) & 255)) / 10, g = (0x10 * 9 + ((a >> 8) & 255)) / 10, b = (0x1A * 9 + (a & 255)) / 10;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static int overlay(Context c) {
        int m = mode(c);
        if (m == 3) return 0xFFFAFAF8;   // calm: an opaque off-white page, the wallpaper is not used
        if (m == 0) return G.GLASS_PAGE; // glass: the same, a near-white page
        if (m == 2) return 0xFF000000;
        int a = accent(c);
        int r = (0x0B * 9 + ((a >> 16) & 255)) / 10, g = (0x10 * 9 + ((a >> 8) & 255)) / 10, b = (0x1A * 9 + (a & 255)) / 10;
        return 0xF2000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * The colour laid on the page. With a picture behind the app the page is no longer painted
     * solid: it lays a scrim in the theme's own colour, light in the light looks and dark in the
     * dark ones, so the words keep their contrast and the picture shows around the cards.
     */
    public static int page(Context c) {
        return G.hasWall(c) ? scrim(c) : overlay(c);
    }

    /** The scrim over the picture: as opaque as the words need, as clear as the picture allows. */
    public static int scrim(Context c) {
        int m = mode(c);
        if (m == 0) return 0x80FFFFFF;   // glass: a light wash, so the frosted cards still read as glass
        if (m == 3) return 0x8CFFFFFF;   // calm: a touch more white, the calm page is the flattest of all
        if (m == 2) return 0xEE000000;   // black: the picture is only a hint
        int a = accent(c);
        int r = (0x0B * 9 + ((a >> 16) & 255)) / 10, g = (0x10 * 9 + ((a >> 8) & 255)) / 10, b = (0x1A * 9 + (a & 255)) / 10;
        return 0xDE000000 | (r << 16) | (g << 8) | b;
    }

    public static void root(Context c, View v) { v.setBackgroundColor(page(c)); }


    /** On the accent fill every mark is white: the calm look's ink mapping is skipped for these. */
    public static View onAccent(View v) {
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View ch = g.getChildAt(i);
                if (ch instanceof ImageView) ((ImageView) ch).setColorFilter(0xFFFFFFFF);
                else if (ch instanceof android.widget.TextView) ((android.widget.TextView) ch).setTextColor(0xFFFFFFFF);
                else onAccent(ch);
            }
        }
        return v;
    }

    public static ImageView icon(Context c, int res, int sizeDp, int color) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(G.fg(c, color));
        iv.setLayoutParams(new LinearLayout.LayoutParams(G.dp(c, sizeDp), G.dp(c, sizeDp)));
        return iv;
    }

    /** Round/squircle button with a vector icon centred in it. */
    public static FrameLayout badge(Context c, int res, int boxDp, int iconDp, Drawable bg, int color) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(bg);
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(G.fg(c, color));
        f.addView(iv, new FrameLayout.LayoutParams(G.dp(c, iconDp), G.dp(c, iconDp), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(G.dp(c, boxDp), G.dp(c, boxDp)));
        return f;
    }

    // ---------- settings-style builders ----------
    public static TextView section(Context c, String t) {
        String x = com.r3.common.Loc.t(t);
        // Every section heading follows the page: dark ink on the light looks, exactly like the rows.
        TextView v = G.tv(c, com.r3.common.Loc.isAr() ? x : x.toUpperCase(), 12, G.pageInk(c, 0xB3FFFFFF));
        v.setPadding(G.dp(c, 8), G.dp(c, 18), 0, G.dp(c, 6));
        return v;
    }

    public static LinearLayout group(Context c) {
        LinearLayout g = new LinearLayout(c);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setBackground(card(c, 22));
        return g;
    }

    public static void add(Context c, LinearLayout g, View v) {
        if (g.getChildCount() > 0) {
            View d = new View(c);
            d.setBackgroundColor(mode(c) == 3 ? 0x14000000 : 0x22FFFFFF);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, 1);
            dl.leftMargin = G.dp(c, 56);
            g.addView(d, dl);
        }
        g.addView(v);
    }

    public static View iconBox(Context c, int res, int color) {
        // One palette on every page: a row of iOS purples and oranges is not this app, in any look.
        color = accent(c);
        FrameLayout f = badge(c, res, 30, 18, G.round(c, 8, color), 0xFFFFFFFF);
        return f;
    }

    public static View row(Context c, int res, int color, String title, String value, Runnable r) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(G.dp(c, 14), G.dp(c, 12), G.dp(c, 14), G.dp(c, 12));
        row.addView(iconBox(c, res, color));
        // The words take their colour from the card they sit on, and the line under the title keeps
        // a share of the row instead of eating it: a long description used to squeeze the title to
        // four letters a line.
        // A description goes under the title, on the same left edge as every other row; a short
        // state ("Yes", "Allow", "Slide to answer") stays on the right where it reads as a value.
        final boolean stacked = value != null && !value.isEmpty()
                && (value.length() > 20 || title.length() > 22);
        if (stacked) {
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(G.dp(c, 14), 0, G.dp(c, 8), 0);
            TextView t = G.tv(c, title, 16, onCard(c, 0xFFFFFFFF));
            t.setMaxLines(2);
            TextView v = G.tv(c, value, 13, onCard(c, 0xCCFFFFFF));
            v.setSingleLine(true);
            v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            col.addView(t, new LinearLayout.LayoutParams(-1, -2));
            col.addView(v, new LinearLayout.LayoutParams(-1, -2));
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        } else {
            TextView t = G.tv(c, title, 16, onCard(c, 0xFFFFFFFF));
            t.setPadding(G.dp(c, 14), 0, G.dp(c, 6), 0);
            t.setMaxLines(2);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            if (value != null && !value.isEmpty()) {
                TextView v = G.tv(c, value, 14, onCard(c, 0xCCFFFFFF));
                v.setSingleLine(true);
                v.setEllipsize(android.text.TextUtils.TruncateAt.END);
                v.setMaxWidth((int) (c.getResources().getDisplayMetrics().widthPixels * 0.44f));
                row.addView(v);
            }
        }
        if (r != null) {
            row.addView(icon(c, R.drawable.ic_chevron, 20, onCard(c, 0x99FFFFFF)));
            row.setOnClickListener(v -> r.run());
        }
        return row;
    }

    public static View switchRow(Context c, int res, int color, String title, String key, boolean def) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(G.dp(c, 14), G.dp(c, 8), G.dp(c, 14), G.dp(c, 8));
        row.addView(iconBox(c, res, color));
        TextView t = G.tv(c, title, 16, onCard(c, 0xFFFFFFFF));
        t.setPadding(G.dp(c, 14), 0, G.dp(c, 6), 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        Toggle sw = new Toggle(c);
        sw.setChecked(sp(c).getBoolean(key, def));
        sw.setOnChange(v -> sp(c).edit().putBoolean(key, v == 1).apply());
        row.addView(sw);
        row.setOnClickListener(v -> sw.toggle());
        return row;
    }

    public static View segment(Context c, String title, String[] opts, int cur, IntCb cb) {
        return segment(c, title, opts, cur, cb, false);
    }

    /**
     * The width these labels need as compact pills, measured with the same text the pills will use.
     * A strip is sized from this before it is built, so a label is never cut in half on a narrow
     * screen or at a large system text size.
     */
    public static int segWidth(Context c, String[] opts, int sizeSp) {
        int w = G.dp(c, 14);                   // the track's own padding, and the hair the text needs
        for (String o : opts) {
            TextView p = G.tv(c, o, sizeSp, 0xFF000000);
            p.setSingleLine(true);
            p.setPadding(G.dp(c, 8), 0, G.dp(c, 8), 0);
            p.measure(android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED),
                    android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED));
            w += p.getMeasuredWidth();
        }
        return w;
    }

    /** As above; compact lets the labels take the width they need instead of an equal share. */
    public static View segment(Context c, String title, String[] opts, int cur, IntCb cb, boolean compact) {
        return segment(c, title, opts, cur, cb, compact, 12);
    }

    public static View segment(Context c, String title, String[] opts, int cur, IntCb cb, boolean compact, int sizeSp) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(G.dp(c, 14), G.dp(c, 10), G.dp(c, 14), G.dp(c, 12));
        if (title != null) {
            TextView t = G.tv(c, title, 15, G.pageInk(c, 0xFFFFFFFF));
            t.setPadding(0, 0, 0, G.dp(c, 8));
            box.addView(t);
        }
        LinearLayout row = new LinearLayout(c);
        row.setPadding(G.dp(c, 3), G.dp(c, 3), G.dp(c, 3), G.dp(c, 3));
        // On a light page the strip has to be lighter than the page, not darker: a dark wash under
        // dark ink is what made Missed / Incoming / Outgoing unreadable on the glass look.
        final boolean glass = G.inkPage(c);   // calm and glass are both light pages
        // Glass: a light grey track with the chosen option on a white pill, the way the reference
        // shows it, instead of an accent-filled pill.
        row.setBackground(G.round(c, 14, glass ? 0xFFEFF1F4
                : (mode(c) == 3 ? 0x11000000 : (G.inkPage(c) ? 0x40FFFFFF : 0x33000000))));
        final TextView[] pills = new TextView[opts.length];
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            TextView p = G.tv(c, opts[i], compact ? sizeSp : 13, glass ? 0xFF5B6472 : G.pageInk(c, 0xFFFFFFFF));
            if (i == cur) p.setTextColor(glass ? 0xFF1C1C1E : onAccent(c));   // the ink that reads on the accent
            p.setGravity(Gravity.CENTER);
            p.setSingleLine(true);
            p.setPadding(G.dp(c, compact ? 8 : 4), G.dp(c, compact ? 7 : 9), G.dp(c, compact ? 8 : 4), G.dp(c, compact ? 7 : 9));
            p.setEllipsize(null);
            p.setBackground(i == cur ? (glass ? whitePill(c, 11) : chosenPill(c, 11)) : null);
            p.setOnClickListener(v -> {
                for (int k = 0; k < pills.length; k++) {
                    pills[k].setBackground(k == idx ? (glass ? whitePill(c, 11) : chosenPill(c, 11)) : null);
                    pills[k].setTextColor(k == idx ? (glass ? 0xFF1C1C1E : onAccent(c))
                            : (glass ? 0xFF5B6472 : G.pageInk(c, 0xFFFFFFFF)));
                }
                cb.on(idx);
            });
            pills[i] = p;
            row.addView(p, compact ? new LinearLayout.LayoutParams(-2, -2) : new LinearLayout.LayoutParams(0, -2, 1f));
        }
        box.addView(row);
        return box;
    }
}
