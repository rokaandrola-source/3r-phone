package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/** The real settings screen after the reorganisation: seven sections, drawn whole. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class SettingsShots2 {

    @Test public void theSettingsScreen() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                .putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        PhoneSettingsActivity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();

        ScrollView sv = find(a.getWindow().getDecorView(), ScrollView.class);
        if (sv == null) throw new AssertionError("no scroll view");
        View box = sv.getChildAt(0);
        // drawn on its own page, so the picture starts with the page colour and not with a hole
        android.widget.FrameLayout page = new android.widget.FrameLayout(a);
        page.setBackgroundColor(T.overlay(a));
        sv.removeView(box);
        page.addView(box, new android.widget.FrameLayout.LayoutParams(-1, -2));

        int w = G.dp(a, 411);
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = page.getMeasuredHeight();
        page.layout(0, 0, w, h);

        float scale = 2f;
        Bitmap bmp = Bitmap.createBitmap((int) (w * scale), (int) (h * scale), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.scale(scale, scale);
        page.draw(canvas);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "51-settings-real.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
        System.out.println("SETTINGS_H=" + h + " W=" + w);
    }

    private <T> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T r = find(g.getChildAt(i), type);
                if (r != null) return r;
            }
        }
        return null;
    }
}
