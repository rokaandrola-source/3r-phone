package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The same screens in the three languages, drawn from the real activities: English, فصحى and مصري.
 * Test-only: nothing here ships.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class LangShots {

    private static final String[] LANGS = {"en", "ar", "arz"};

    private static void prefs(String lang) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
        // The Arabic modes need an Arabic configuration, which is what Loc.wrap gives the activity.
        RuntimeEnvironment.setQualifiers(("ar".equals(lang) || "arz".equals(lang))
                ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
    }

    @Test public void dialerThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
            save(a, "dialer-" + l);
        }
    }

    @Test public void settingsThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
            save(a, "settings-" + l);
        }
    }

    @Test public void aboutThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
            save(a, "about-" + l);
        }
    }

    @Test public void supportersThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(SupportersActivity.class).setup().get();
            save(a, "supporters-" + l);
        }
    }

    private static void save(Activity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File out = new File("/tmp/lang/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
