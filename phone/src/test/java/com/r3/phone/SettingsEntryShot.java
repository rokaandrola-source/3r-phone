package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** The real Settings activity, drawn whole, so the feedback row is visible in the picture. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class SettingsEntryShot {

    @Test public void wholeSettings() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "en").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
        Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);

        List<View> all = new ArrayList<>();
        collect(decor, all);
        int y = -1;
        for (View v : all) {
            if (v instanceof TextView) {
                String t = ((TextView) v).getText().toString();
                if (t.equals("Suggestion or complaint")) {
                    int[] loc = new int[2];
                    v.getLocationInWindow(loc);
                    y = loc[1];
                    System.out.println("ROW found at y=" + y + " w=" + v.getWidth() + " h=" + v.getHeight());
                }
            }
        }
        System.out.println("ROW total=" + y);

        View scroll = null;
        for (View v : all) if (v.getClass().getName().contains("ScrollView")) { scroll = v; break; }
        View content = (scroll instanceof ViewGroup) ? ((ViewGroup) scroll).getChildAt(0) : decor;
        int cw = content.getWidth(), ch = content.getHeight();
        Bitmap bmp = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        content.draw(c);
        File f = new File("/tmp/lang/settings-entry-en.png");
        f.getParentFile().mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("SHOT " + f.getPath() + " " + cw + "x" + ch);
    }

    private static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
