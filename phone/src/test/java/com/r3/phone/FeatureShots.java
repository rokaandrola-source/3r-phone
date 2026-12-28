package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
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

/** The new settings sections, and the blocked-numbers screen, drawn from the real activities. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class FeatureShots {

    private static void lay(Activity a, View decor) {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private static ScrollView scroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView s = scroll(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    private static void save(Activity a, View decor, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(a.getResources().getDisplayMetrics().widthPixels,
                a.getResources().getDisplayMetrics().heightPixels, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File out = new File("/tmp/study/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    private static void prefs(String lang) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), lang);
    }

    @Test public void theNewSettingsSections() throws Exception {
        prefs("ar");
        Blocked.block(RuntimeEnvironment.getApplication(), "01012345678");
        Blocked.block(RuntimeEnvironment.getApplication(), "01198765432");
        Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        ScrollView sv = scroll(decor);
        if (sv != null && sv.getChildCount() > 0) {
            View page = sv.getChildAt(0);
            sv.scrollTo(0, Math.max(0, page.getHeight() - sv.getHeight() - G.dp(a, 340)));
        }
        ShadowLooper.idleMainLooper();
        lay(a, decor);
        save(a, decor, "21-settings-new");
    }

    @Test public void theBlockedScreen() throws Exception {
        prefs("ar");
        Blocked.block(RuntimeEnvironment.getApplication(), "01012345678");
        Blocked.block(RuntimeEnvironment.getApplication(), "01198765432");
        Activity a = Robolectric.buildActivity(BlockedActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        ShadowLooper.idleMainLooper();
        save(a, decor, "22-blocked");
    }

    /** The two lines a phone that already ran 1.0.14 sees once after this update. */
    @Test public void whatsNewAfterUpdate() throws Exception {
        prefs("ar");
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putInt("seenVc", 15).apply();
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        for (int i = 0; i < 6; i++) { Thread.sleep(80); ShadowLooper.idleMainLooper(); }
        android.app.Dialog d = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        if (d == null) throw new AssertionError("no what's-new dialog");
        View decor = d.getWindow().getDecorView();
        lay(a, decor);
        ShadowLooper.idleMainLooper();
        lay(a, decor);
        Bitmap bmp = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File out = new File("/tmp/study/23-whatsnew.png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }
}
