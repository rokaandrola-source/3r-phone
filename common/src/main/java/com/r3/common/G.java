package com.r3.common;

import android.app.Activity;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract;
import android.graphics.Insets;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Shared glass look + helpers for the three 3R apps. */
public final class G {
    public static final String LAUNCHER_PKG = "com.r3.ios2027";
    public static Bitmap wallBmp;
    public static long wallKey = -1;
    private static volatile Map<String, String> NAMES;

    private G() {}

    private static float dispS = -1f, textS = -1f;

    public static void resetScale() { dispS = -1f; textS = -1f; }

    private static void loadScale(Context c) {
        if (dispS < 0) {
            android.content.SharedPreferences p = c.getSharedPreferences("phone", 0);
            dispS = p.getFloat("dispScale", 1f);
            textS = p.getFloat("textScale", 1f);
        }
    }

    /** Box and spacing size chosen in Settings. 1.0 = the original design. */
    public static float uiScale(Context c) { loadScale(c); return dispS; }

    /** Text size chosen in Settings. 1.0 = the original design. */
    public static float textScale(Context c) { loadScale(c); return textS; }

    /** Suggestion for this phone: 1.0 on a 360x780 dp screen, smaller or larger on other screens. */
    public static float recommendedDisplay(Context c) {
        android.util.DisplayMetrics m = c.getResources().getDisplayMetrics();
        float s = Math.min(m.widthPixels / m.density / 360f, m.heightPixels / m.density / 780f);
        if (s < 0.95f) return 0.88f;
        if (s > 1.08f) return 1.14f;
        return 1f;
    }

    public static int dp(Context c, float v) {
        return (int) (v * uiScale(c) * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static Drawable grad(Context c, float r, int[] cols, int stroke) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, cols);
        g.setCornerRadius(dp(c, r));
        g.setStroke(dp(c, 1), stroke);
        return g;
    }
    /** A frosted white surface on the near-white glass page: white, a hairline, no colour cast. */
    /** True when the glass look (near-white page, frosted sheets) is the selected theme. */
    public static boolean glassLook(Context c) {
        try { return c.getSharedPreferences("phone", 0).getInt("theme", 0) == 0; }
        catch (Exception e) { return false; }
    }

    public static Drawable glass(Context c, float r) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xF2FFFFFF);
        g.setCornerRadius(dp(c, r));
        g.setStroke(Math.max(1, dp(c, 1)), 0xFFE7EAEF);
        return g;
    }
    public static Drawable dglass(Context c, float r) { return grad(c, r, new int[]{0x8A3A4A8C, 0x782A3A78}, 0x44FFFFFF); }
    public static Drawable blue(Context c, float r) { return calm(c) ? round(c, r, 0xFF0A7AFF) : grad(c, r, new int[]{0xEE4DA3FF, 0xEE0A7AFF}, 0x99FFFFFF); }
    /** The call green: the bright one in the dark themes, a deeper sage in the calm theme. */
    /**
     * The green of the launcher icon itself, taken from the icon's own asset: its background runs
     * #7BEF9A to #1FAF4B, its commonest pixel is #38C060, and the mean of all its green pixels is
     * this #4CCD71. The answer circle of an incoming call wears this green, not the paler sage of
     * the keypad's call button.
     */
    public static final int LAUNCHER_GREEN = 0xFF4CCD71;

    public static int callGreen(Context c) { return 0xFF7EA69B; }   // one sage green in every theme: the iOS green is out

    public static Drawable green(Context c, float r) { return round(c, r, 0xFF7EA69B); }   // flat sage, no gradient
    public static Drawable red(Context c, float r) { return calm(c) ? round(c, r, 0xFFFF3B30) : grad(c, r, new int[]{0xEEFF7A70, 0xEEFF3B30}, 0x99FFFFFF); }

    public static Drawable circle(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    public static Drawable round(Context c, float r, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(c, r));
        g.setColor(color);
        return g;
    }

    /** True when the calm (light) look is the selected theme in the phone app. */
    public static boolean calm(Context c) {
        try { return c.getSharedPreferences("phone", 0).getInt("theme", 0) == 3; }
        catch (Exception e) { return false; }
    }

    /** True when the page behind the text is light: the calm page, or the glass wallpaper look. */
    public static boolean inkPage(Context c) {
        try {
            int m = c.getSharedPreferences("phone", 0).getInt("theme", 0);
            return m == 3 || m == 0;
        } catch (Exception e) { return false; }
    }

    /**
     * Text and icon colour for the active look: light foregrounds flip to ink on every light page,
     * which now means the calm theme and the glass look alike.
     */
    public static int fg(Context c, int color) {
        if (!inkPage(c)) return color;
        return inkOn(color);
    }

    /**
     * The same rule, but for a page whose surface is light in the glass look too: there the white
     * ink measured about 1.5:1 against the wallpaper, so every word on it has to be dark.
     */
    public static int pageInk(Context c, int color) {
        if (!inkPage(c)) return color;
        return inkOn(color);
    }

    private static int inkOn(int color) {
        int a = color >>> 24, r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
        if (r < 200 || g < 200 || b < 200) {
            // Accents and coloured icons keep their colour; a dark ink that was written faint gets
            // enough weight to read on a light page.
            if (a >= 0x70 && a < 0xE0) return 0xE0000000 | (color & 0x00FFFFFF);
            return color;
        }
        int ink = 0x1B1B1B;
        if (a >= 0xF0) return 0xFF000000 | ink;
        if (a >= 0x70) return 0xE0000000 | ink;   // a quiet line still has to reach 4.5:1 on a light page
        return (a << 24) | ink;
    }

    public static TextView tv(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(Loc.t(s));
        t.setTextSize(sp * textScale(c));
        t.setTextColor(fg(c, color));
        t.setTypeface(Loc.regular());
        return t;
    }

    public static void clipRoundDp(View v, float radiusDp) {
        final int r = dp(v.getContext(), radiusDp);
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), r); }
        });
    }

    public static void clipCircle(View v) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View x, Outline o) { o.setOval(0, 0, x.getWidth(), x.getHeight()); }
        });
    }

    // ---------- wallpaper (shared through the launcher's provider) ----------
    public static void invalidateWall() { wallKey = -1; wallIdCache = -2; }

    private static Bitmap decode(InputStream in) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 2;
        // A picture behind a scrim does not need a byte per channel: half the memory, and no
        // visible difference at the size it is drawn.
        o.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeStream(in, null, o);
    }

    /** A picture decoded for the screen it is drawn on, not at the size it was stored. */
    private static Bitmap decodeFitted(android.content.res.Resources res, int resId) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(res, resId, bounds);
        int target = Math.max(360, res.getDisplayMetrics().widthPixels / 2);
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= target) sample *= 2;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        o.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeResource(res, resId, o);
    }

    private static Bitmap loadWall(Context c, int id, boolean local) {
        if (id == 3) {
            try {
                File f = new File(c.getFilesDir(), "wall.jpg");
                InputStream in = f.exists() ? new java.io.FileInputStream(f)
                        : (local ? null : c.getContentResolver().openInputStream(Uri.parse("content://" + LAUNCHER_PKG + ".wall/img")));
                if (in != null) {
                    Bitmap b = decode(in);
                    in.close();
                    if (b != null) return b;
                }
            } catch (Exception ignored) {}
            id = 0;
        }
        if (id >= 4) {
            // 4..11 are the bundled photographs. A package that does not carry them (the contacts
            // app reads this id from the launcher) falls back to the first painted background.
            int rid = c.getResources().getIdentifier("wall_nat" + (id - 3), "drawable", c.getPackageName());
            if (rid != 0) return decodeFitted(c.getResources(), rid);
            id = 0;
        }
        int[] res = {R.drawable.wall0, R.drawable.wall1, R.drawable.wall2};
        return decodeFitted(c.getResources(), res[id]);
    }

    /** Cheap, good-looking blur: shrink, three box-blur passes, scale back up. radius 0-25. */
    public static Bitmap blur(Bitmap src, int radius) {
        if (radius <= 0) return src;
        int w = src.getWidth(), h = src.getHeight();
        int sw = Math.max(8, w / 6), sh = Math.max(8, h / 6);
        Bitmap small = Bitmap.createScaledBitmap(src, sw, sh, true);
        int[] px = new int[sw * sh], tmp = new int[sw * sh];
        small.getPixels(px, 0, sw, 0, 0, sw, sh);
        int r = Math.max(1, radius / 2 + 1);
        for (int i = 0; i < 3; i++) {
            boxPass(px, tmp, sw, sh, r, true);
            boxPass(tmp, px, sw, sh, r, false);
        }
        Bitmap out = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, sw, 0, 0, sw, sh);
        return Bitmap.createScaledBitmap(out, w, h, true);
    }

    private static void boxPass(int[] in, int[] out, int w, int h, int r, boolean horizontal) {
        int len = horizontal ? w : h, lines = horizontal ? h : w;
        int div = r * 2 + 1;
        for (int line = 0; line < lines; line++) {
            int sr = 0, sg = 0, sb = 0;
            for (int k = -r; k <= r; k++) {
                int p = in[idx(line, Math.max(0, Math.min(len - 1, k)), w, horizontal)];
                sr += (p >> 16) & 255; sg += (p >> 8) & 255; sb += p & 255;
            }
            for (int x = 0; x < len; x++) {
                out[idx(line, x, w, horizontal)] = 0xFF000000 | ((sr / div) << 16) | ((sg / div) << 8) | (sb / div);
                int add = in[idx(line, Math.min(len - 1, x + r + 1), w, horizontal)];
                int rem = in[idx(line, Math.max(0, x - r), w, horizontal)];
                sr += ((add >> 16) & 255) - ((rem >> 16) & 255);
                sg += ((add >> 8) & 255) - ((rem >> 8) & 255);
                sb += (add & 255) - (rem & 255);
            }
        }
    }

    private static int idx(int line, int pos, int w, boolean horizontal) { return horizontal ? line * w + pos : pos * w + line; }

    /** The near-white page the glass look is built on: light frosted white, no wallpaper. */
    public static final int GLASS_PAGE = 0xFFF7F8FA;

    /** -2 means "not looked up yet"; -1 means no background was chosen at all. */
    private static int wallIdCache = -2;

    /**
     * The background picture in force, or -1 when nobody has chosen one: the picker in the phone
     * app writes it, and the other apps of ours read it from the launcher's provider.
     */
    public static int wallId(Context c) {
        if (wallIdCache != -2) return wallIdCache;
        int id = -1;
        android.content.SharedPreferences sp = c.getSharedPreferences("p", 0);
        int chosen = sp.getInt("wall", -1);
        if (c.getPackageName().equals(LAUNCHER_PKG)) {
            id = sp.getInt("wall", 0);
        } else if (chosen >= 0 && chosen <= 11) {
            id = chosen;
        } else {
            Cursor cur = null;
            try {
                cur = c.getContentResolver().query(Uri.parse("content://" + LAUNCHER_PKG + ".wall/wall"), null, null, null, null);
                if (cur != null && cur.moveToFirst()) id = cur.getInt(0);
            } catch (Exception ignored) {
            } finally { if (cur != null) cur.close(); }
        }
        if (id < 0 || id > 11) id = -1;
        wallIdCache = id;
        return id;
    }

    /** True when there is a picture behind the app, so the page has to leave room for it. */
    public static boolean hasWall(Context c) { return wallId(c) >= 0; }

    /**
     * The picture behind every look. The page colour is not painted solid over it any more: the
     * page lays a scrim in the theme's own colour (light looks get a light one, dark looks a dark
     * one) so the words keep their contrast while the picture shows around the cards.
     */
    public static void wall(Activity a) {
        int id = wallId(a);
        if (id < 0) {
            // Nothing chosen: the glass look keeps its near-white page, and the other looks paint
            // their own page on the root view exactly as they always did.
            if (glassLook(a)) a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(GLASS_PAGE));
            return;
        }
        boolean local = a.getPackageName().equals(LAUNCHER_PKG);
        android.content.SharedPreferences sp = a.getSharedPreferences("p", 0);
        long ver = 0;
        // Frosted by default: a sharp wallpaper behind translucent cards reads as a flat colour,
        // not as glass. The slider in the settings moves it either way.
        int blur = sp.getInt("wallBlur", 0);
        if (id == 3) ver = new File(a.getFilesDir(), "wall.jpg").lastModified();
        long key = id * 1000003L + ver + blur * 7919L;
        if (wallBmp == null || wallKey != key) {
            Bitmap b = loadWall(a, id, local);
            wallBmp = (b == null || blur <= 0) ? b : blur(b, blur);
            wallKey = key;
        }
        if (wallBmp != null) {
            // The picture is a view of its own with a hardware layer, so the phone uploads it once
            // and every frame after that is one blit. As a window background the whole bitmap was
            // redrawn into the frame every time anything on the screen moved.
            android.view.ViewGroup decor = (android.view.ViewGroup) a.getWindow().getDecorView();
            android.widget.ImageView pic = decor.findViewWithTag("3r:wall");
            if (pic == null) {
                pic = new android.widget.ImageView(a);
                pic.setTag("3r:wall");
                pic.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                pic.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                pic.setLayoutParams(new android.view.ViewGroup.LayoutParams(-1, -1));
                decor.addView(pic, 0);
                pic.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null);
            }
            pic.setImageBitmap(wallBmp);
            // the window paints a flat colour under it: no second copy of the picture per frame
            a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(
                    glassLook(a) ? GLASS_PAGE : 0xFF000000));
        } else if (glassLook(a)) {
            a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(GLASS_PAGE));
        }
    }

    public static void style(Activity a) {
        Window w = a.getWindow();
        w.setStatusBarColor(0);
        w.setNavigationBarColor(0);
        if (Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
        bars(a);
        wall(a);
    }

    /** True when the page behind the bars is light, so the bar icons must be dark. */
    public static boolean lightPage(Context c) {
        // The calm page and the glass page are both light; 1 dark and 2 black paint white ink.
        int m = c.getSharedPreferences("phone", 0).getInt("theme", 0);
        return m == 3 || m == 0;
    }

    /**
     * Status and navigation bar icons in the colour that can actually be seen: dark icons on the
     * calm light page, white icons on glass, dark and black. Without this the bar is transparent
     * and the system draws white icons on a white page.
     */
    public static void bars(Activity a) {
        Window w = a.getWindow();
        // Touching the decor first: getInsetsController() needs it to exist.
        View decor = w.getDecorView();
        boolean darkIcons = lightPage(a);
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                WindowInsetsController c = w.getInsetsController();
                if (c != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    c.setSystemBarsAppearance(darkIcons ? mask : 0, mask);
                }
            } catch (Throwable ignored) {}
        }
        // The older flags are still honoured, and they are what the render harness can read back.
        int f = decor.getSystemUiVisibility();
        if (darkIcons) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        else f &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        decor.setSystemUiVisibility(f);
    }

    /** Told the inset the phone reports, so a surface can be sized to it. */
    public interface InsetsCb { void on(int top, int bottom); }

    @SuppressWarnings("deprecation")
    public static void insets(View root, View content) { insets(root, content, null); }

    @SuppressWarnings("deprecation")
    public static void insets(View root, View content, InsetsCb cb) {
        // The app's own language decides which way the screen reads: an Arabic page runs right to
        // left even on a phone set to English, and an English page runs left to right on an Arabic
        // phone. Without this the rows flipped but the words did not.
        root.setLayoutDirection(Loc.isAr() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setOnApplyWindowInsetsListener((v, i) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                // The deprecated getters report nothing once the window is drawn edge to edge.
                Insets b = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = b.top;
                bottom = b.bottom;
            } else {
                top = i.getSystemWindowInsetTop();
                bottom = i.getSystemWindowInsetBottom();
            }
            content.setPadding(0, top, 0, bottom);
            if (cb != null) cb.on(top, bottom);
            return i;
        });
    }

    // ---------- icons ----------
    public static Bitmap roundIcon(Drawable d, int px) {
        Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Path p = new Path();
        float r = px * 0.225f;
        p.addRoundRect(new RectF(0, 0, px, px), r, r, Path.Direction.CW);
        c.clipPath(p);
        try {
            if (Build.VERSION.SDK_INT >= 26 && d instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable ad = (AdaptiveIconDrawable) d;
                int o = (int) (px * 0.17f);
                Drawable bg = ad.getBackground(), fg = ad.getForeground();
                if (bg != null) { bg.setBounds(-o, -o, px + o, px + o); bg.draw(c); }
                if (fg != null) { fg.setBounds(-o, -o, px + o, px + o); fg.draw(c); }
            } else {
                d.setBounds(0, 0, px, px);
                d.draw(c);
            }
        } catch (Exception ignored) {}
        return b;
    }

    public static Bitmap emojiIcon(String emoji, int top, int bottom, int px) {
        Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, px, top, bottom, Shader.TileMode.CLAMP));
        float r = px * 0.225f;
        c.drawRoundRect(new RectF(0, 0, px, px), r, r, p);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTextAlign(Paint.Align.CENTER);
        t.setTextSize(px * 0.52f);
        c.drawText(emoji, px / 2f, px * 0.5f + px * 0.18f, t);
        return b;
    }

    // ---------- contacts (one query, then in-memory) ----------
    public static String key(String n) {
        if (n == null) return "";
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < n.length(); i++) { char ch = n.charAt(i); if (ch >= '0' && ch <= '9') d.append(ch); }
        return d.length() > 9 ? d.substring(d.length() - 9) : d.toString();
    }

    public static void resetNames() { NAMES = null; }

    private static synchronized Map<String, String> buildNames(Context c) {
        if (NAMES != null) return NAMES;
        Map<String, String> m = new HashMap<>();
        if (c.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return m;
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null, null);
            while (cur != null && cur.moveToNext()) {
                String k = key(cur.getString(1));
                if (!k.isEmpty() && !m.containsKey(k)) m.put(k, cur.getString(0));
            }
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        NAMES = m;
        return m;
    }

    /** Call from a background thread the first time (loads the whole address book once). */
    public static String name(Context c, String number) {
        if (number == null || number.isEmpty()) return "";
        String r = buildNames(c).get(key(number));
        return r == null ? "" : r;
    }
}
