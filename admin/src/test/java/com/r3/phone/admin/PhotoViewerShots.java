package com.r3.phone.admin;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The full-screen picture viewer, drawn by its own activity. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class PhotoViewerShots {
    private static final int W = 1179, H = 2553;

    /** A stand-in for a photo the way a person's picture would look: tall, colourful, full screen. */
    private static Bitmap sample() {
        Bitmap b = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        p.setShader(new LinearGradient(0, 0, 1200, 1600,
                new int[]{Color.parseColor("#2E7D6B"), Color.parseColor("#D9C48A"), Color.parseColor("#3A3A3A")},
                null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1200, 1600, p);
        Paint t = new Paint();
        t.setColor(0xFFFFFFFF);
        t.setTextSize(64);
        t.setAntiAlias(true);
        c.drawText("صورة الشكوى", 340, 800, t);
        return b;
    }

    private static PhotoViewerActivity open(String[] pics, int at) {
        Intent i = new Intent(org.robolectric.RuntimeEnvironment.getApplication(), PhotoViewerActivity.class);
        i.putExtra("pics", pics);
        i.putExtra("index", at);
        i.putExtra("key", "x");
        return Robolectric.buildActivity(PhotoViewerActivity.class, i).setup().get();
    }

    @Test public void fullScreen() throws Exception {
        PhotoViewerActivity a = open(new String[]{"f1", "f2", "f3"}, 0);
        a.showForTest(sample());
        shoot(a, "admin-photo-viewer.png");
    }

    @Test public void onePicture() throws Exception {
        PhotoViewerActivity a = open(new String[]{"f1"}, 0);
        a.showForTest(sample());
        shoot(a, "admin-photo-viewer-one.png");
    }

    @Test public void failedPicture() throws Exception {
        PhotoViewerActivity a = open(new String[]{"f1", "f2"}, 0);
        a.showErrorForTest();
        shoot(a, "admin-photo-viewer-error.png");
    }

    private void shoot(android.app.Activity a, String name) throws Exception {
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
