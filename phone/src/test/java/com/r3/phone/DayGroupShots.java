package com.r3.phone;

import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The log on the light glass page and on the calm page, split into its days. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class DayGroupShots {

    private static int dp(android.content.Context c, float v) { return com.r3.common.G.dp(c, v); }

    private static View findList(View v) {
        if (v instanceof android.widget.ListView) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findList(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void theLogSplitsIntoDays() throws Exception {
        int[][] looks = {{0, 1}, {3, 2}};   // theme, file number
        for (int[] look : looks) {
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                    .putString("lang", "ar").putInt("theme", look[0]).putInt("accent", 0)
                    .putBoolean("hideNumbers", true).putBoolean("mergeLog", true)
                    .putBoolean(Tour.KEY_DONE, true)
                    .putInt("seenVc", BuildConfig.VERSION_CODE).apply();
            org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                    android.Manifest.permission.READ_CONTACTS,
                    android.Manifest.permission.READ_PHONE_STATE,
                    android.Manifest.permission.READ_CALL_LOG);
            Robolectric.buildContentProvider(FakeContacts.class)
                    .create(android.provider.ContactsContract.AUTHORITY).get();
            Robolectric.buildContentProvider(FakeCallLogDays.class).create("call_log").get();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
            showTab.setAccessible(true);
            showTab.invoke(a, 1);
            for (int k = 0; k < 6; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            View decor = a.getWindow().getDecorView();
            // what the list actually holds, and in which colour
            android.widget.ListView lv = (android.widget.ListView) findList(decor);
            if (lv != null) {
                for (int i = 0; i < lv.getChildCount(); i++) {
                    View ch = lv.getChildAt(i);
                    if (ch instanceof android.widget.TextView) {
                        android.widget.TextView tv = (android.widget.TextView) ch;
                        System.out.println("HEAD " + tv.getText() + " color=#" + Integer.toHexString(tv.getCurrentTextColor()) + " top=" + ch.getTop() + " padTop=" + lv.getPaddingTop());
                    }
                }
            }
            int w = a.getResources().getDisplayMetrics().widthPixels;
            int h = a.getResources().getDisplayMetrics().heightPixels;
            decor.setBackground(new android.graphics.drawable.ColorDrawable(0xFFAEB4E0));
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            decor.draw(new android.graphics.Canvas(bm));
            java.io.File out = new java.io.File("/tmp/study/c" + look[1] + "-days.png");
            out.getParentFile().mkdirs();
            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT " + out.getAbsolutePath());
            // scrolled a little, so the day heading has to stay pinned at the top
            if (lv != null) {
                lv.setSelectionFromTop(2, -dp(a, 30));
                for (int k = 0; k < 4; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
                java.lang.reflect.Method us = DialerActivity.class.getDeclaredMethod("updateSticky");
                us.setAccessible(true);
                us.invoke(a);
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
                decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                decor.layout(0, 0, w, h);
                android.graphics.Bitmap bm2 = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
                decor.draw(new android.graphics.Canvas(bm2));
                java.io.File out2 = new java.io.File("/tmp/study/d" + look[1] + "-days-sticky.png");
                java.io.FileOutputStream fos2 = new java.io.FileOutputStream(out2);
                bm2.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos2);
                fos2.close();
                System.out.println("SHOT " + out2.getAbsolutePath());
            }
            ctl.close();
        }
    }
}
