package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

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
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * The number field with a selection on it. A long press starts the framework's selection and its
 * toolbar, but the field painted that selection white on a white pill, so nothing showed on the
 * digits. These renders say what the selection actually paints, over the whole number and over part
 * of it, in every look.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class SelectionShots {

    private static final String NUMBER = "+201069777767";

    @Test public void theSelectionOnTheNumber() throws Exception {
        shot("sel-glass-all-en", 0, "en", 0, NUMBER.length());
        shot("sel-glass-part-en", 0, "en", 3, 8);
        shot("sel-glass-all-ar", 0, "ar", 0, NUMBER.length());
        shot("sel-dark-all-en", 1, "en", 0, NUMBER.length());
        shot("sel-black-all-en", 2, "en", 0, NUMBER.length());
        shot("sel-calm-all-en", 3, "en", 0, NUMBER.length());
    }

    /** The minutes counter beside the support star: a day of short calls, and a day with no calls. */
    @Test public void theMinutesBadge() throws Exception {
        badge("badge-short-glass-en", 0, "en", new long[]{45});
        badge("badge-short-glass-ar", 0, "ar", new long[]{45});
        badge("badge-full-glass-en", 0, "en", new long[]{132, 47});
        badge("badge-short-dark-en", 1, "en", new long[]{45});
        badge("badge-short-black-en", 2, "en", new long[]{45});
        badge("badge-short-calm-en", 3, "en", new long[]{45});
        badge("badge-none-glass-en", 0, "en", new long[]{});
    }

    private void badge(String name, int theme, String lang, long[] today) throws Exception {
        FakeCallLogToday.TODAY = today;
        android.content.Context app = RuntimeEnvironment.getApplication();
        android.content.SharedPreferences sp = app.getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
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
        FakeContacts.LIST = new String[][]{{"My Bro", "01002846010"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogToday.class).create("call_log").get();

        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        for (int k = 0; k < 8; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        Method um = DialerActivity.class.getDeclaredMethod("updateMinutes");
        um.setAccessible(true);
        um.invoke(a);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);

        Field bf = DialerActivity.class.getDeclaredField("minutesBadge");
        bf.setAccessible(true);
        View badge = (View) bf.get(a);
        Field tf = DialerActivity.class.getDeclaredField("minutesText");
        tf.setAccessible(true);
        android.widget.TextView mt = (android.widget.TextView) tf.get(a);
        int[] loc = new int[2];
        badge.getLocationInWindow(loc);
        System.out.println("BADGE " + name + " vis=" + (badge.getVisibility() == View.VISIBLE)
                + " text=\"" + mt.getText() + "\" box=[" + loc[0] + "," + loc[1] + " " + badge.getWidth() + "x" + badge.getHeight() + "]");

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        android.graphics.drawable.Drawable bg = decor.getBackground();
        if (bg != null) { bg.setBounds(0, 0, w, h); bg.draw(cv); }
        decor.draw(cv);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        Bitmap head = Bitmap.createBitmap(bmp, 0, 0, w, Math.min(h, 240));
        FileOutputStream fos2 = new FileOutputStream(new File(dir, "crop-" + name + ".png"));
        head.compress(Bitmap.CompressFormat.PNG, 100, fos2);
        fos2.close();
        System.out.println("SHOT " + name);
        ctl.close();
    }

    private void shot(String name, int theme, String lang, int selStart, int selEnd) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        android.content.SharedPreferences sp = app.getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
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
        FakeContacts.LIST = new String[][]{{"Abu Rakan", "01002846010"}, {"Mona", "01001112222"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogDays.class).create("call_log").get();

        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 0);
        for (int k = 0; k < 8; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        Field df = DialerActivity.class.getDeclaredField("display");
        df.setAccessible(true);
        android.widget.EditText display = (android.widget.EditText) df.get(a);
        display.setText(NUMBER);
        // The long press focuses the field before it selects; without focus the framework paints no
        // selection at all (probed in SelectionPaintProbe), so the render has to focus it too.
        display.requestFocus();
        display.setSelection(selStart, selEnd);
        Method place = DialerActivity.class.getDeclaredMethod("placePad");
        place.setAccessible(true);
        place.invoke(a);
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        display.setSelection(selStart, selEnd);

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
        android.graphics.drawable.Drawable bg = decor.getBackground();
        if (bg != null) { bg.setBounds(0, 0, w, h); bg.draw(cv); }
        decor.draw(cv);

        int[] loc = new int[2];
        display.getLocationInWindow(loc);
        int top = loc[1], bottom = top + display.getHeight();
        int left = loc[0], right = left + display.getWidth();
        System.out.println("MEASURE " + name + " highlight=" + String.format("%08X", display.getHighlightColor())
                + " field=[" + left + "," + top + " " + right + "x" + bottom + "]"
                + " sel=" + display.getSelectionStart() + ".." + display.getSelectionEnd());

        // The middle band of the field, away from the pill's rounded edges: what is under the digits.
        StringBuilder sb = new StringBuilder();
        int y = top + display.getHeight() / 2;
        java.util.TreeMap<Integer, Integer> counts = new java.util.TreeMap<>();
        int minLum = 999, maxLum = -1;
        for (int x = left + 40; x < right - 40; x += 3) {
            int p = bmp.getPixel(x, y);
            int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
            int lum = (r + g + b) / 3;
            minLum = Math.min(minLum, lum);
            maxLum = Math.max(maxLum, lum);
            int key = (r / 8) * 1024 + (g / 8) * 32 + (b / 8);
            counts.merge(key, 1, Integer::sum);
        }
        int bestKey = -1, bestN = -1;
        for (java.util.Map.Entry<Integer, Integer> e : counts.entrySet()) {
            if (e.getValue() > bestN) { bestN = e.getValue(); bestKey = e.getKey(); }
        }
        int br = (bestKey / 1024) * 8 + 4, bg2 = ((bestKey / 32) % 32) * 8 + 4, bb = (bestKey % 32) * 8 + 4;
        System.out.println("BAND " + name + " common=" + String.format("#%02X%02X%02X", br, bg2, bb)
                + " share=" + bestN + "/" + counts.values().stream().mapToInt(Integer::intValue).sum()
                + " lum " + minLum + ".." + maxLum);
        // A clean strip of the field just above the digits' baseline, and just below the top edge.
        int y2 = top + 8;
        StringBuilder sb2 = new StringBuilder();
        for (int x = left + 60; x < right - 60; x += 60) {
            int p = bmp.getPixel(x, y2);
            sb2.append(String.format("#%06X ", p & 0xFFFFFF));
        }
        System.out.println("STRIP " + name + " " + sb2);

        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "sel-" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        // A close crop of the field, so the wash on the digits can be seen on its own.
        int cx = Math.max(0, left - 10), cy = Math.max(0, top - 10);
        int cw = Math.min(w - cx, display.getWidth() + 20), chh = Math.min(h - cy, display.getHeight() + 20);
        Bitmap crop = Bitmap.createBitmap(bmp, cx, cy, cw, chh);
        FileOutputStream fos2 = new FileOutputStream(new File(dir, "crop-sel-" + name + ".png"));
        crop.compress(Bitmap.CompressFormat.PNG, 100, fos2);
        fos2.close();
        System.out.println("SHOT sel-" + name + " crop crop-sel-" + name);
        ctl.close();
    }
}
