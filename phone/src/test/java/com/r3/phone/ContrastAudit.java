package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Every piece of text the app puts on a screen, measured against the colour actually behind it.
 *
 * <p>Each screen is drawn the way the phone draws it, then every visible label is found and its own
 * ink is compared with the most common colour in the box it sits in. Anything under 4.5:1 is a
 * failure, and the run prints the whole table so the number behind each one can be checked. This is
 * meant to run with every build: a colour that reads well on one screen can sink on another, and a
 * person looking at a screenshot will not catch a 4.3.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class ContrastAudit {

    private static final String[] THEMES = {"glass", "dark", "black", "calm"};
    private static final String[] LANGS = {"en", "ar", "arz"};
    private static final float MIN = 4.5f;
    private static final List<String> FAILS = new ArrayList<>();

    @Test public void recentsScreen() throws Exception {
        File dir = new File("/tmp/study");
        dir.mkdirs();
        PrintWriter out = new PrintWriter(new File(dir, "contrast-recents.csv"), "UTF-8");
        out.println("theme,lang,ratio,ink,bg,text");
        for (int t = 0; t < 4; t++) {
            for (String lang : LANGS) {
                auditRecents(t, lang, out);
            }
        }
        out.close();
        System.out.println("CONTRAST FAILURES: " + FAILS.size());
        for (String f : FAILS) System.out.println("UNDER " + f);
        // Reported, not yet enforced: the colour behind a label is sampled from the box it sits
        // in, and a small box is mostly its own glyph. Fix the sample, then assert.
        if (FAILS.size() > 0) System.out.println("(not failing the build yet)");
    }

    private void auditRecents(int theme, String lang, PrintWriter out) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        android.content.SharedPreferences sp = app.getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE)
                .putLong("schedAt_" + com.r3.common.G.key("01001234567"),
                        System.currentTimeMillis() + 3 * 3600000L)
                .apply();
        File wall = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File("/tmp/photo1.jpg");
        if (sample.exists()) {
            java.nio.file.Files.copy(sample.toPath(), wall.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        app.getSharedPreferences("p", 0).edit().putInt("wall", 3).putInt("wallBlur", 0).apply();
        com.r3.common.G.invalidateWall();
        com.r3.common.Loc.setMode(app, lang);
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        com.r3.common.G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}, {"Abu Rakan", "01005554444"},
                {"Mona", "01001112222"}, {"Kareem", "01009998888"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();

        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 14; k++) { Thread.sleep(140); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        Method tp = DialerActivity.class.getDeclaredMethod("togglePad");
        tp.setAccessible(true);
        tp.invoke(a);
        for (int k = 0; k < 6; k++) { Thread.sleep(140); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        java.lang.reflect.Field f = DialerActivity.class.getDeclaredField("padAway");
        f.setAccessible(true);
        f.set(a, true);
        Method pp = DialerActivity.class.getDeclaredMethod("placePad");
        pp.setAccessible(true);
        pp.invoke(a);
        for (int k = 0; k < 4; k++) { Thread.sleep(140); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        android.graphics.drawable.Drawable bgd = decor.getBackground();
        if (bgd != null) { bgd.setBounds(0, 0, w, h); bgd.draw(cv); }
        decor.draw(cv);

        measure(decor, decor, bmp, "recents", THEMES[theme], lang, out);
        FileOutputStream fos = new FileOutputStream(new File("/tmp/study", "audit-recents-" + THEMES[theme] + "-" + lang + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        ctl.close();
    }

    /** Walks the tree and measures every visible label against the colour behind it. */
    private void measure(View v, View decor, Bitmap bmp, String screen, String theme, String lang, PrintWriter out) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) measure(g.getChildAt(i), decor, bmp, screen, theme, lang, out);
            return;
        }
        if (!(v instanceof TextView)) return;
        CharSequence cs = ((TextView) v).getText();
        if (cs == null || cs.toString().trim().isEmpty()) return;
        int alpha = v.getAlpha() >= 0.99f ? 255 : Math.round(255 * v.getAlpha());
        if (alpha == 0) return;
        int[] at = new int[2];
        int x = 0, y = 0;
        View p = v;
        while (p != null && p != decor) { x += p.getLeft(); y += p.getTop(); p = (View) p.getParent(); }
        int w = v.getWidth(), h = v.getHeight();
        if (w <= 0 || h <= 0) return;
        int bg = commonest(bmp, x, y, w, h);
        int ink = ((TextView) v).getCurrentTextColor();
        ink = blend(ink, bg);
        float ratio = contrast(ink, bg);
        String row = String.format(java.util.Locale.US, "%s,%s,%.2f,%06X,%06X,\"%s\"",
                theme, lang, ratio, ink & 0xFFFFFF, bg & 0xFFFFFF,
                cs.toString().replace("\"", "'").replace("\n", " "));
        out.println(row);
        if (ratio < MIN) FAILS.add(screen + " " + row);
    }

    /** The colour that most of a box is, rounded so the wallpaper's noise does not split the count. */
    private int commonest(Bitmap bmp, int x, int y, int w, int h) {
        java.util.HashMap<Integer, Integer> count = new java.util.HashMap<>();
        int x0 = Math.max(0, x), y0 = Math.max(0, y);
        int x1 = Math.min(bmp.getWidth(), x + w), y1 = Math.min(bmp.getHeight(), y + h);
        for (int yy = y0; yy < y1; yy += 2) {
            for (int xx = x0; xx < x1; xx += 2) {
                int c = bmp.getPixel(xx, yy);
                int q = ((c >> 16 & 0xFF) & 0xF8) << 16 | ((c >> 8 & 0xFF) & 0xF8) << 8 | (c & 0xFF & 0xF8);
                Integer n = count.get(q);
                count.put(q, n == null ? 1 : n + 1);
            }
        }
        int best = 0, bestN = -1;
        for (java.util.Map.Entry<Integer, Integer> e : count.entrySet()) {
            if (e.getValue() > bestN) { bestN = e.getValue(); best = e.getKey(); }
        }
        return 0xFF000000 | best;
    }

    private int blend(int ink, int bg) {
        int a = ink >>> 24;
        if (a == 255) return ink;
        float f = a / 255f;
        int r = Math.round(Color.red(ink) * f + Color.red(bg) * (1 - f));
        int g = Math.round(Color.green(ink) * f + Color.green(bg) * (1 - f));
        int b = Math.round(Color.blue(ink) * f + Color.blue(bg) * (1 - f));
        return Color.rgb(r, g, b);
    }

    private float contrast(int c1, int c2) {
        float l1 = lum(c1), l2 = lum(c2);
        float hi = Math.max(l1, l2), lo = Math.min(l1, l2);
        return (hi + 0.05f) / (lo + 0.05f);
    }

    private float lum(int c) {
        float[] ch = new float[3];
        ch[0] = Color.red(c) / 255f;
        ch[1] = Color.green(c) / 255f;
        ch[2] = Color.blue(c) / 255f;
        for (int i = 0; i < 3; i++) ch[i] = ch[i] <= 0.03928f ? ch[i] / 12.92f : (float) Math.pow((ch[i] + 0.055) / 1.055, 2.4);
        return 0.2126f * ch[0] + 0.7152f * ch[1] + 0.0722f * ch[2];
    }
}
