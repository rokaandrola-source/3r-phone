package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

/**
 * His own background picture behind every one of the four looks: the page lays a scrim in the
 * theme's colour and the picture shows around the cards.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class WallShots {

    private static final int[] THEMES = {0, 1, 2, 3};
    private static final String[] NAMES = {"glass", "dark", "black", "calm"};
    private boolean withPhoto = true;

    /** With nothing chosen, every look keeps the solid page it has today. */
    @Test public void nothingChosenStaysFlat() throws Exception {
        withPhoto = false;
        for (int i = 0; i < THEMES.length; i++) {
            android.content.Context app = RuntimeEnvironment.getApplication();
            android.content.SharedPreferences sp = app.getSharedPreferences("phone", 0);
            sp.edit().clear().putString("lang", "en").putInt("theme", THEMES[i]).putInt("accent", 0)
                    .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
            app.getSharedPreferences("p", 0).edit().clear().apply();
            com.r3.common.G.invalidateWall();
            shot("none-" + NAMES[i], THEMES[i], "en", 1, 0);
        }
    }

    /** How much of the picture survives the frosted slider, in the look that shows it most. */
    @Test public void theBlurSlider() throws Exception {
        photo();
        for (int b : new int[]{0, 6, 14}) shot("blur" + b + "-glass-en", 0, "en", 1, b);
    }

    @Test public void everyLookOverHisPhoto() throws Exception {
        photo();   // his own picture, saved where the picker saves it
        for (String lang : new String[]{"en", "ar"}) {
            for (int i = 0; i < THEMES.length; i++) {
                shot(NAMES[i] + "-" + lang, THEMES[i], lang, 0);
            }
        }
    }

    /** The calls list too, so the cards over the picture can be judged. */
    @Test public void theLogOverHisPhoto() throws Exception {
        photo();
        for (String lang : new String[]{"en", "ar"}) {
            shot("log-glass-" + lang, 0, lang, 1);
            shot("log-dark-" + lang, 1, lang, 1);
        }
    }

    /** Writes the picture the picker would have written: a real photo, cropped to the screen. */
    private void photo() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        File f = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File("/tmp/photo1.jpg");
        if (sample.exists()) {
            java.nio.file.Files.copy(sample.toPath(), f.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } else {
            int id = app.getResources().getIdentifier("wall0", "drawable", "com.r3.common");
            if (id == 0) id = app.getResources().getIdentifier("wall0", "drawable", app.getPackageName());
            Bitmap src = BitmapFactory.decodeResource(app.getResources(), id);
            FileOutputStream fo = new FileOutputStream(f);
            src.compress(Bitmap.CompressFormat.JPEG, 92, fo);
            fo.close();
        }
        System.out.println("PHOTO " + f.length());
    }

    private void shot(String name, int theme, String lang, int tab) throws Exception { shot(name, theme, lang, tab, 6); }

    private void shot(String name, int theme, String lang, int tab, int blur) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        android.content.SharedPreferences sp = app.getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        if (withPhoto) app.getSharedPreferences("p", 0).edit().putInt("wall", 3).putInt("wallBlur", blur).apply();
        else app.getSharedPreferences("p", 0).edit().clear().apply();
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
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, tab);
        for (int k = 0; k < 10; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        // The window background is the picture: the phone draws it behind the whole screen.
        android.graphics.drawable.Drawable bg = decor.getBackground();
        System.out.println("BG " + name + " " + (bg == null ? "none" : bg.getClass().getSimpleName()));
        if (bg != null) { bg.setBounds(0, 0, w, h); bg.draw(cv); }
        decor.draw(cv);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "wall-" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT wall-" + name);
        ctl.close();
    }
}
