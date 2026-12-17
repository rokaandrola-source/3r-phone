package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;

/** The recents list with a row pulled open, in each language, so the swipe actions can be seen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class SwipeShots {

    private static void prefs(String lang) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
        RuntimeEnvironment.setQualifiers(("en".equals(lang) ? "" : "ar-rEG-") + "w411dp-h891dp-xhdpi");
    }

    private static SwipeRow find(View v) {
        if (v instanceof SwipeRow) return (SwipeRow) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                SwipeRow r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void recentsMidSwipe() throws Exception {
        for (String lang : new String[]{"en", "ar", "arz"}) {
            prefs(lang);
            org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                    .grantPermissions(android.Manifest.permission.READ_CONTACTS);
            org.robolectric.Robolectric.buildContentProvider(FakeContacts.class)
                    .create(android.provider.ContactsContract.AUTHORITY).get();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
            showTab.setAccessible(true);
            showTab.invoke(a, 1);
            for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels;
            int h = a.getResources().getDisplayMetrics().heightPixels;
            android.view.WindowInsets ins = new android.view.WindowInsets.Builder()
                    .setInsets(android.view.WindowInsets.Type.systemBars(),
                            android.graphics.Insets.of(0, Math.round(24 * a.getResources().getDisplayMetrics().density),
                                    0, Math.round(48 * a.getResources().getDisplayMetrics().density)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            SwipeRow row = find(decor);
            if (row == null) { System.out.println("NO ROW " + lang); continue; }
            Method reveal = SwipeRow.class.getDeclaredMethod("reveal", float.class);
            reveal.setAccessible(true);
            reveal.invoke(row, 120f);
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(b));
            File out = new File("/tmp/swipe/recents-" + lang + ".png");
            out.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(out);
            b.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT " + out.getAbsolutePath());
        }
    }
}
