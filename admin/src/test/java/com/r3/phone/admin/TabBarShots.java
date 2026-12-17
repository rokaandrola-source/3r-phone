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

/** The new bottom bar, once per tab, so the active state can be checked on all four. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class TabBarShots {
    private static final int W = 1179, H = 2553;

    private static final String STATS = "{\"installs\":4,\"activeToday\":3,\"active7\":4,\"opensToday\":19,"
            + "\"opensAll\":120,\"versions\":{\"1.0.2\":2,\"1.0.3\":2},\"newest\":\"1.0.3\",\"onNewest\":2,"
            + "\"behind\":2,\"configRev\":15,\"configDelivered\":{\"0\":4,\"15\":2}}";

    private static final String SUPP = "{\"ok\":true,\"supporters\":["
            + "{\"name\":\"أحمد س.\",\"amount\":5000,\"phone\":\"01009998888\",\"active\":true},"
            + "{\"name\":\"منى\",\"amount\":500,\"phone\":\"01001112222\",\"active\":true},"
            + "{\"name\":\"فاعل خير\",\"amount\":150,\"phone\":\"\",\"active\":true}]}";

    private static final String MSGS = "{\"ok\":true,\"items\":["
            + "{\"id\":\"fb1\",\"type\":\"c\",\"ts\":1797507000000,"
            + "\"text\":\"النت بيقطع كل شوية والكول بيتهنج قبل ما أرد.\",\"phone\":\"01009998888\",\"seen\":false},"
            + "{\"id\":\"fb2\",\"type\":\"s\",\"ts\":1797490000000,"
            + "\"text\":\"ياريت تضيفوا تسجيل المكالمات.\",\"phone\":\"\",\"seen\":true}]}";

    @Test public void fourTabs() throws Exception {
        for (int i = 0; i < 4; i++) {
            MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
            a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
            a.barForTest(i);
            if (i == 0) a.showStatsForTest(STATS);
            else if (i == 1) a.publishForTest();
            else if (i == 2) a.showSupportersForTest(SUPP);
            else a.showFeedbackForTest(MSGS);
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            shoot(a, "tabbar-" + i + ".png");
        }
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
