package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Draws the launcher icon the phone shows, from the real resources, at home-screen size.
 * "sage" is the background that shipped in 1.1.3; "restored" is @drawable/ic_bg as it is now.
 * Test-only: nothing here ships.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class IconShots {

    private void draw(String name, Drawable bg, int px) throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        AdaptiveIconDrawable icon = new AdaptiveIconDrawable(bg, c.getDrawable(R.drawable.ic_fg));
        Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        cv.drawColor(Color.WHITE);
        icon.setBounds(0, 0, px, px);
        icon.draw(cv);
        File out = new File("build/shots/" + name + "-" + px + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("shot: " + out.getAbsolutePath());
    }

    private GradientDrawable sage() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#FF7EA69B"));
        return g;
    }

    /** The 512x512 store listing icon: full-bleed gradient, the same white handset, no launcher mask. */
    @Test public void store() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Bitmap b = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Drawable bg = c.getDrawable(R.drawable.ic_bg);
        bg.setBounds(0, 0, 512, 512);
        bg.draw(cv);
        // The launcher mask magnifies the 108dp layer by 1.5, so the same 1.5 scale here keeps the
        // handset the size it looks on the home screen.
        Drawable fg = c.getDrawable(R.drawable.ic_fg);
        cv.save();
        cv.translate(-128, -128);
        cv.scale(1.5f, 1.5f);
        fg.setBounds(0, 0, 512, 512);
        fg.draw(cv);
        cv.restore();
        File out = new File("build/shots/store-512.png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("shot: " + out.getAbsolutePath());
    }

    @Test public void icons() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Drawable restored = c.getDrawable(R.drawable.ic_bg);
        // 48dp at xxhdpi is 144px: the size the launcher draws on the home screen.
        draw("icon-sage-now", sage(), 144);
        draw("icon-restored", restored, 144);
        draw("icon-sage-now", sage(), 512);
        draw("icon-restored", restored, 512);
    }
}
