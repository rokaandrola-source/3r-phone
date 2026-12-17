package com.r3.phone.admin;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** The «رسائل» tab drawn at a real phone size: one complaint with a number, one suggestion already seen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class FeedbackShots {
    private static final int W = 1179, H = 2553;

    private static final String TWO = "{\"ok\":true,\"items\":["
            + "{\"id\":\"fb1\",\"type\":\"c\",\"ts\":1797507000000,"
            + "\"text\":\"النت بيقطع كل شوية والكول بيتهنج قبل ما أرد، جربت أعيد تشغيل الموبايل ونفس الحكاية.\","
            + "\"phone\":\"01009998888\",\"pic\":\"\",\"seen\":false},"
            + "{\"id\":\"fb2\",\"type\":\"s\",\"ts\":1797490000000,"
            + "\"text\":\"ياريت تضيفوا تسجيل المكالمات، ده أهم حاجة ناقصة.\",\"phone\":\"\",\"pic\":\"\",\"seen\":true},"
            + "{\"id\":\"fb3\",\"type\":\"q\",\"ts\":1797480000000,"
            + "\"text\":\"فيه صورتين مرفقين بالرسالة دي\",\"phone\":\"01001112222\","
            + "\"pics\":[\"p1\",\"p2\"],\"seen\":false}]}";

    @Test public void messagesTab() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        openMessagesTab(a);
        // the tab's own fetch has to settle first, or it overwrites what the test puts in
        Thread.sleep(2500);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        a.showFeedbackForTest(TWO);
        // then let the picture fetch fail, so the card shows what a missing picture looks like
        Thread.sleep(2500);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shoot(a, "admin-feedback-two.png");
    }

    @Test public void messagesEmpty() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.getSharedPreferences("admin", 0).edit().putString("key", "x").apply();
        openMessagesTab(a);
        a.showFeedbackForTest("{\"ok\":true,\"items\":[]}");
        shoot(a, "admin-feedback-empty.png");
    }

    /** Switches to «رسائل» the way a finger does, then lets the failed fetch settle. */
    private void openMessagesTab(MainActivity a) throws Exception {
        List<View> all = new ArrayList<>();
        collect(a.getWindow().getDecorView(), all);
        TextView target = null;
        for (View v : all) if (v instanceof TextView && "رسائل".equals(((TextView) v).getText().toString())) target = (TextView) v;
        if (target != null) target.performClick();
        Thread.sleep(600);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    }

    private static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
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
