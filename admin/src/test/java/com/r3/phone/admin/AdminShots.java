package com.r3.phone.admin;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** Renders the dashboard at a real phone size so the layout can be checked before shipping. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-xxhdpi")
public class AdminShots {
    private static final int W = 1179, H = 2553;

    @Test public void settings() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        a.showSettingsForTest();
        shoot(a, "admin-settings.png");
    }

    @Test public void dashboard() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        a.showStatsForTest("{\"installs\":1284,\"activeToday\":312,\"active7\":704,\"opensAll\":9470,"
                + "\"versions\":{\"1.0.0\":1102,\"0.9.4\":182}}");
        shoot(a, "admin-dashboard.png");
    }

    private void shoot(MainActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File out = new File("build/shots/" + name);
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("shot: " + out.getAbsolutePath());
    }
}
