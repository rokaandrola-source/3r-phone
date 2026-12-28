package com.r3.phone;

import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The same call log in all four looks, so the difference between them is plain to see. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class ThemeQuartet {

    /** The glass page with its own wallpaper behind it, so the frosting can be judged. */
    @Test public void theGlassPageWithItsWallpaper() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                .putString("lang", "ar").putInt("theme", 0).putInt("accent", 0)
                .putBoolean("hideNumbers", true).putBoolean("mergeLog", true)
                .putBoolean(Tour.KEY_DONE, true)
                .putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        RuntimeEnvironment.getApplication().getSharedPreferences("p", 0).edit()
                .putInt("wall", 0).putInt("wallBlur", 14).apply();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS,
                android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        Robolectric.buildContentProvider(FakeContacts.class)
                .create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogDays.class).create("call_log").get();
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 8; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(bm);
        android.graphics.drawable.Drawable bg = a.getWindow().getDecorView().getBackground();
        System.out.println("WALL " + (bg == null ? "none" : bg.getClass().getSimpleName()));
        if (bg != null) { bg.setBounds(0, 0, w, h); bg.draw(cv); }
        decor.draw(cv);
        java.io.File out = new java.io.File("/tmp/study/g1-glass-wall.png");
        out.getParentFile().mkdirs();
        java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
        bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
        ctl.close();
    }

    @Test public void theLogInEveryLook() throws Exception {
        for (int theme = 0; theme <= 3; theme++) {
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                    .putString("lang", "ar").putInt("theme", theme).putInt("accent", 0)
                    .putBoolean("hideNumbers", true).putBoolean("mergeLog", true)
                    .putBoolean(Tour.KEY_DONE, true)
                    .putInt("seenVc", BuildConfig.VERSION_CODE).apply();
            org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                    android.Manifest.permission.READ_CONTACTS,
                    android.Manifest.permission.READ_PHONE_STATE,
                    android.Manifest.permission.READ_CALL_LOG);
            Robolectric.buildContentProvider(FakeContacts.class)
                    .create(android.provider.ContactsContract.AUTHORITY).get();
            Robolectric.buildContentProvider(FakeCallLogDays.class).create("call_log").get();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
            showTab.setAccessible(true);
            showTab.invoke(a, 1);
            for (int k = 0; k < 6; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels;
            int h = a.getResources().getDisplayMetrics().heightPixels;
            decor.setBackground(new android.graphics.drawable.ColorDrawable(0xFFAEB4E0));
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            decor.draw(new android.graphics.Canvas(bm));
            java.io.File out = new java.io.File("/tmp/study/f" + theme + "-look.png");
            out.getParentFile().mkdirs();
            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT " + out.getAbsolutePath());
            ctl.close();
        }
    }
}
