package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

import com.r3.common.G;
import com.r3.common.Loc;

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

/** The background page itself, so the grid can be judged before it reaches the phone. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class WallpaperPageShots {

    private static final String[] THEMES = {"glass", "dark", "black", "calm"};
    private static final String[] LANGS = {"en", "ar", "arz"};

    @Test public void thePage() throws Exception {
        for (int t = 0; t < 4; t++) {
            for (String lang : LANGS) {
                prep(t, lang);
                ActivityController<WallpaperActivity> ctl = Robolectric.buildActivity(WallpaperActivity.class).setup();
                for (int k = 0; k < 10; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
                shot(ctl.get(), "wallpage-" + THEMES[t] + "-" + lang);
                ctl.close();
            }
        }
    }

    private void prep(int theme, String lang) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        File wall = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File("/tmp/nat-lake-fog.jpg");
        if (sample.exists()) java.nio.file.Files.copy(sample.toPath(), wall.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        app.getSharedPreferences("p", 0).edit().putInt("wall", 4).putInt("wallBlur", 0).apply();
        G.invalidateWall();
        Loc.setMode(app, lang);
    }

    private void shot(Activity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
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
        FileOutputStream fo = new FileOutputStream(new File("/tmp/study/" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
        System.out.println("SHOT " + name);
    }
}
