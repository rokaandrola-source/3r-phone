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
@Config(sdk = 34, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class AdminShots {
    private static final int W = 1179, H = 2553;

    @Test public void settings() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        a.showSettingsForTest();
        shoot(a, "admin-settings.png");
    }

    /** What the dashboard shows right after the counting fix: counters cleared, one device pinging. */
    @Test public void dashboardFresh() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        a.showStatsForTest("{\"installs\":0,\"activeToday\":0,\"active7\":0,\"opensToday\":0,\"opensAll\":0,"
                + "\"versions\":{},\"newest\":\"\",\"onNewest\":0,\"behind\":0,\"configRev\":12,"
                + "\"configDelivered\":{}}");
        shoot(a, "admin-dashboard-fresh.png");
    }

    /** Same screen once devices report: one device on 1.1.3, nothing behind. */
    @Test public void dashboardOneDevice() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        a.showStatsForTest("{\"installs\":1,\"activeToday\":1,\"active7\":1,\"opensToday\":4,\"opensAll\":9,"
                + "\"versions\":{\"1.1.3\":1},\"newest\":\"1.1.3\",\"onNewest\":1,\"behind\":0,"
                + "\"configRev\":12,\"configDelivered\":{}}");
        shoot(a, "admin-dashboard-one.png");
    }

    /** Supporters with numbers: totals add up per number, and the list stays admin-only. */
    @Test public void supporters() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        a.showSupportersForTest("{\"ok\":true,\"supporters\":["
                + "{\"name\":\"أحمد س.\",\"amount\":5000,\"phone\":\"01009998888\",\"active\":true},"
                + "{\"name\":\"منى\",\"amount\":500,\"phone\":\"01001112222\",\"active\":true},"
                + "{\"name\":\"فاعل خير\",\"amount\":150,\"phone\":\"\",\"active\":true}]}");
        shoot(a, "admin-supporters.png");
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
