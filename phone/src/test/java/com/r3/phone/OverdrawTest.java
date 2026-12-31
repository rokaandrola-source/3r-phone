package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What a frame is actually spent on: every node of the screen is drawn on its own, and the time it
 * takes minus the time of the nodes inside it is what that node itself costs.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class OverdrawTest {

    private static class Cost {
        final View v; long self; long total;
        Cost(View v) { this.v = v; }
        public String toString() {
            return self / 1000 + "us " + v.getClass().getSimpleName() + " " + v.getWidth() + "x" + v.getHeight()
                    + (v instanceof android.widget.TextView ? "[" + ((android.widget.TextView) v).getText() + "]" : "");
        }
    }

    @Test public void frame() throws Exception {
        for (int theme : new int[]{0, 1}) {
            prep(theme);
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            if (Build.VERSION.SDK_INT >= 29) {
                WindowInsets ins = new WindowInsets.Builder()
                        .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48))).build();
                decor.dispatchApplyWindowInsets(ins);
            }
            for (int i = 0; i < 2; i++) {
                decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                decor.layout(0, 0, w, h);
            }
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            for (int warm = 0; warm < 3; warm++) decor.draw(cv);
            long t0 = System.nanoTime();
            for (int i = 0; i < 5; i++) decor.draw(cv);
            long whole = (System.nanoTime() - t0) / 5;
            List<Cost> costs = new ArrayList<>();
            walk(decor, cv, costs);
            costs.sort(Comparator.comparingLong((Cost c) -> c.self).reversed());
            System.out.println("DRAW theme=" + (theme == 0 ? "glass" : "dark") + " whole=" + whole / 1000 + "us");
            for (int i = 0; i < Math.min(10, costs.size()); i++) System.out.println("DRAW   " + costs.get(i));
            ctl.close();
        }
    }

    private long walk(View v, Canvas cv, List<Cost> out) {
        if (v.getVisibility() != View.VISIBLE) return 0;
        long t0 = System.nanoTime();
        v.draw(cv);
        long total = System.nanoTime() - t0;
        long childSum = 0;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) childSum += walk(g.getChildAt(i), cv, out);
        }
        Cost c = new Cost(v);
        c.total = total;
        c.self = Math.max(0, total - childSum);
        out.add(c);
        return total;
    }

    private void prep(int theme) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en").putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        File wall = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File("/tmp/nat-lake-fog.jpg");
        if (sample.exists()) java.nio.file.Files.copy(sample.toPath(), wall.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        app.getSharedPreferences("p", 0).edit().putInt("wall", 4).putInt("wallBlur", 0).apply();
        G.invalidateWall();
        Loc.setMode(app, "en");
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}, {"Abu Rakan", "01005554444"}, {"Mona", "01001112222"}};
        FakeContacts.FIRST = null;
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
    }
}
