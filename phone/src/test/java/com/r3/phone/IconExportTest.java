package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** Writes the launcher icon out as a PNG, so the same mark can be used outside the app. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class IconExportTest {

    @Test public void iconPng() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Drawable d = c.getDrawable(R.mipmap.ic_launcher);
        if (d == null) d = c.getDrawable(R.drawable.ic_fg);
        for (int size : new int[]{512, 1024}) {
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            d.setBounds(0, 0, size, size);
            d.draw(cv);
            File out = new File("/tmp/tour/icon-" + size + ".png");
            out.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
        }
    }
}
