package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** Does an Arabic name in the bold face paint at all, and what does each face paint? */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class ArabicBoldProbe {

    @Test public void theFaces() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putInt("theme", 0).apply();
        Loc.setMode(app, "ar");
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();

        String who = "عبد العزيز محمد";
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0xFF1B264E);

        TextView v1 = G.tv(a, who, 17, 0xFFFFFFFF);
        v1.setTypeface(Loc.bold());
        v1.setTextColor(0xFFFFFFFF);
        TextView v2 = new TextView(a);
        v2.setText(who);
        v2.setTextSize(17);
        v2.setTypeface(Loc.bold());
        v2.setTextColor(0xFFFFFFFF);
        TextView v3 = G.tv(a, who, 17, 0xFFFFFFFF);
        v3.setTextColor(0xFFFFFFFF);
        TextView v4 = G.tv(a, who, 17, 0xFFFFFFFF);
        v4.setTypeface(Loc.bold());
        v4.setTextColor(0xFFFFFFFF);
        v4.setSingleLine(true);
        TextView v5 = G.tv(a, who, 17, 0xFFFFFFFF);
        v5.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        v5.setTextColor(0xFFFFFFFF);
        TextView[] all = {v1, v2, v3, v4, v5};
        String[] names = {"gtv-bold-white", "raw-bold-white", "gtv-regular-white", "gtv-bold-white-single", "systembold-white"};
        for (TextView v : all) col.addView(v);

        int w = 800, h = 400;
        col.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
        col.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        col.draw(new Canvas(bmp));
        for (int i = 0; i < all.length; i++) {
            int top = all[i].getTop(), bot = all[i].getBottom();
            int light = 0, dark = 0;
            for (int y = Math.max(0, top); y < Math.min(h, bot); y++)
                for (int x = 0; x < w; x++) {
                    int p = bmp.getPixel(x, y);
                    int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
                    if (r > 200 && g > 200 && b > 200) light++;
                    if (r < 60 && g < 60 && b < 60) dark++;
                }
            System.out.println("FACE " + names[i] + " box=" + all[i].getWidth() + "x" + (bot - top)
                    + " light=" + light + " dark=" + dark);
        }
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "face-probe.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT face-probe");
    }
}
