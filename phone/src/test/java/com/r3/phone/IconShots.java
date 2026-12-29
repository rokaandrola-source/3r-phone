package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;

import com.r3.common.G;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The launcher face at the sizes a home screen draws it, on a light and a dark wallpaper. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class IconShots {

    private static final int LIGHT = 0xFFEFF1EC, DARK = 0xFF14181C;

    private android.content.Context ctx() { return RuntimeEnvironment.getApplication(); }

    private Bitmap icon(int res, int px) {
        Drawable d = ctx().getResources().getDrawable(res, ctx().getTheme());
        return G.roundIcon(d, px);
    }

    private void sheet(String name, int bg, int[][] rows) throws Exception {
        int w = 0, h = 24;
        for (int[] row : rows) {
            int rw = 24;
            for (int px : row) rw += px + 24;
            w = Math.max(w, rw);
            h += row[0] + 24;
        }
        Bitmap out = Bitmap.createBitmap(w + 24, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(bg);
        int y = 24;
        for (int[] row : rows) {
            int x = 24;
            for (int px : row) {
                Bitmap b = icon(R.mipmap.ic_launcher, px);
                c.drawBitmap(b, x, y, null);
                x += px + 24;
            }
            y += row[0] + 24;
        }
        save(out, name);
    }

    private void save(Bitmap b, String name) throws Exception {
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name + " " + b.getWidth() + "x" + b.getHeight());
    }

    @Test public void theDefaultOnLight() throws Exception {
        sheet("icon-default-light", LIGHT, new int[][]{{192, 96, 72, 48}});
    }

    @Test public void theDefaultOnDark() throws Exception {
        sheet("icon-default-dark", DARK, new int[][]{{192, 96, 72, 48}});
    }

    @Test public void theFourFaces() throws Exception {
        int px = 144;
        Bitmap out = Bitmap.createBitmap(px * 4 + 24 * 5, px * 2 + 24 * 3, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(LIGHT);
        c.drawRect(0, px + 24 * 2, out.getWidth(), out.getHeight(), paint(DARK));
        int[] res = {R.mipmap.ic_launcher_1, R.mipmap.ic_launcher_2, R.mipmap.ic_launcher_3, R.mipmap.ic_launcher};
        for (int i = 0; i < res.length; i++) {
            c.drawBitmap(icon(res[i], px), 24 + i * (px + 24), 24, null);
            c.drawBitmap(icon(res[i], px), 24 + i * (px + 24), px + 24 * 2, null);
        }
        save(out, "icon-variants-light-dark");
    }

    @Test public void theThemedFace() throws Exception {
        int px = 144;
        Bitmap out = Bitmap.createBitmap(px * 2 + 24 * 3, px + 24 * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(DARK);
        c.drawRect(px + 24 * 2, 0, out.getWidth(), out.getHeight(), paint(LIGHT));
        for (int i = 0; i < 2; i++) {
            Drawable d = ctx().getResources().getDrawable(R.drawable.ic_fg_mono, ctx().getTheme());
            d.setColorFilter(new PorterDuffColorFilter(i == 0 ? 0xFFD6E3DA : 0xFF2C3A31, PorterDuff.Mode.SRC_IN));
            Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Canvas bc = new Canvas(b);
            d.setBounds(0, 0, px, px);
            d.draw(bc);
            c.drawBitmap(b, 24 + i * (px + 24), 24, null);
        }
        save(out, "icon-themed-mono");
    }

    private Paint paint(int color) { Paint p = new Paint(); p.setColor(color); return p; }
}
