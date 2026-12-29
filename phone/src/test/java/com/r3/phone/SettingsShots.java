package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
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

/** The grouped settings page, drawn by the activity that ships. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SettingsShots {

    private void boot(String lang, int theme) throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), lang);
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG);
        com.r3.common.G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
    }

    private void shot(String group, String name) throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), PhoneSettingsActivity.class);
        if (group != null) i.putExtra("group", group);
        ActivityController<PhoneSettingsActivity> c = Robolectric.buildActivity(PhoneSettingsActivity.class, i).setup();
        Activity a = c.get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
        c.close();
    }

    @Test public void theTopGlass() throws Exception { boot("ar", 0); shot(null, "set-top-glass-ar"); }
    @Test public void theTopDark() throws Exception { boot("ar", 1); shot(null, "set-top-dark-ar"); }
    @Test public void theCallsGlass() throws Exception { boot("ar", 0); shot("calls", "set-calls-glass-ar"); }
    @Test public void theCallsDark() throws Exception { boot("ar", 1); shot("calls", "set-calls-dark-ar"); }
    @Test public void theLookGlass() throws Exception { boot("ar", 0); shot("look", "set-look-glass-ar"); }
}
