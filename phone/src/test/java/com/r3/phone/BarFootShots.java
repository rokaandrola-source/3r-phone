package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;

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
 * The bottom of the screen with the navigation inset in it: the bar's own surface has to run to the
 * last pixel, so nothing of the picture shows under the gesture bar or under the three buttons.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class BarFootShots {

    /** 33dp of gesture bar, and the taller 48dp inset of the three buttons, at 2x. */
    private static final int GESTURE = 66;
    private static final int THREE = 96;

    /** The pad up and the pad away, in the look that has a pad surface. */
    @Test public void thePadUpAndAway() throws Exception {
        shot("padup-glass-en", 0, "en", GESTURE, 0, false);
        shot("padaway-glass-en", 0, "en", GESTURE, 0, true);
        shot("padup-glass-ar", 0, "ar", GESTURE, 0, false);
        shot("padaway-glass-ar", 0, "ar", GESTURE, 0, true);
        shot("padup-glass-three-en", 0, "en", THREE, 0, false);
        shot("padaway-glass-three-en", 0, "en", THREE, 0, true);
        shot("padup-dark-en", 1, "en", GESTURE, 0, false);
        shot("padaway-dark-en", 1, "en", GESTURE, 0, true);
        shot("padup-black-en", 2, "en", GESTURE, 0, false);
        shot("padup-calm-en", 3, "en", GESTURE, 0, false);
    }

    /** The keypad page in every look, and the settings page, with the inset laid on. */
    @Test public void theKeypadPage() throws Exception {
        String[] names = {"glass", "dark", "black", "calm"};
        for (int i = 0; i < 4; i++) {
            shot("pad-" + names[i] + "-en", i, "en", GESTURE, 0);
            shot("pad-" + names[i] + "-ar", i, "ar", GESTURE, 0);
        }
        shot("pad-glass-three-en", 0, "en", THREE, 0);
        shot("pad-dark-three-en", 1, "en", THREE, 0);
    }

    @Test public void theSettingsPage() throws Exception {
        settingsShot("settings-glass-en", 0, "en", GESTURE);
        settingsShot("settings-dark-en", 1, "en", THREE);
    }

    @Test public void theBottomOfTheScreen() throws Exception {
        for (int theme : new int[]{0, 1}) {
            for (int inset : new int[]{GESTURE, THREE}) {
                shot((theme == 0 ? "glass" : "dark") + "-" + (inset == GESTURE ? "gesture" : "three") + "-en",
                        theme, "en", inset, 1);
            }
        }
        shot("glass-gesture-ar", 0, "ar", GESTURE, 0);
        shot("glass-three-ar", 0, "ar", THREE, 0);
    }

    private void settingsShot(String name, int theme, String lang, int bottom) throws Exception {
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
        ActivityController<PhoneSettingsActivity> ctl = Robolectric.buildActivity(PhoneSettingsActivity.class).setup();
        PhoneSettingsActivity a = ctl.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        android.view.ViewGroup content = a.findViewById(android.R.id.content);
        View page = content.getChildAt(0);
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, 60, 0, bottom))
                .build();
        page.dispatchApplyWindowInsets(ins);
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
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "foot-" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT foot-" + name);
        ctl.close();
    }

    private void shot(String name, int theme, String lang, int bottom, int tab) throws Exception { shot(name, theme, lang, bottom, tab, false); }

    private void shot(String name, int theme, String lang, int bottom, int tab, boolean padAway) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        android.content.SharedPreferences sp = app.getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        // His own picture, sharp, exactly as the slider now starts.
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
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, tab);
        for (int k = 0; k < 8; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        if (padAway) {
            java.lang.reflect.Method tp = DialerActivity.class.getDeclaredMethod("togglePad");
            tp.setAccessible(true);
            tp.invoke(a);
            for (int k = 0; k < 6; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            // The animator needs a clock the harness does not run: put the sheet where the animation ends.
            java.lang.reflect.Field f = DialerActivity.class.getDeclaredField("padAway");
            f.setAccessible(true);
            f.set(a, true);
            java.lang.reflect.Method pp = DialerActivity.class.getDeclaredMethod("placePad");
            pp.setAccessible(true);
            pp.invoke(a);
            for (int k = 0; k < 4; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        }

        // The navigation inset the phone reports, laid on the page exactly as the phone lays it.
        android.view.ViewGroup content = a.findViewById(android.R.id.content);
        View page = content.getChildAt(0);
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, 60, 0, bottom))
                .build();
        page.dispatchApplyWindowInsets(ins);

        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        // The strip's height is settled during that pass, so the phone lays out once more; do the same.
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        android.graphics.drawable.Drawable bg = decor.getBackground();
        if (bg != null) { bg.setBounds(0, 0, w, h); bg.draw(cv); }
        decor.draw(cv);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "foot-" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT foot-" + name);
        ctl.close();
    }
}
