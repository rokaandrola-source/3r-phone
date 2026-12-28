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

/** The other two tabs on the light glass page, so no white-on-white hides there. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LightPageShots {

    @Test public void theKeypadAndTheContactsOnTheLightPage() throws Exception {
        for (int tab : new int[]{0, 2}) {
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                    .putString("lang", "ar").putInt("theme", 0).putBoolean(Tour.KEY_DONE, true)
                    .putInt("seenVc", BuildConfig.VERSION_CODE).apply();
            org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                    android.Manifest.permission.READ_CONTACTS,
                    android.Manifest.permission.READ_PHONE_STATE,
                    android.Manifest.permission.READ_CALL_LOG);
            Robolectric.buildContentProvider(FakeContacts.class)
                    .create(android.provider.ContactsContract.AUTHORITY).get();
            Robolectric.buildContentProvider(FakeCallLog.class).create("call_log").get();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
            showTab.setAccessible(true);
            showTab.invoke(a, tab);
            for (int k = 0; k < 6; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels;
            int h = a.getResources().getDisplayMetrics().heightPixels;
            decor.setBackground(new android.graphics.drawable.ColorDrawable(0xFFAEB4E0));
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            decor.draw(new android.graphics.Canvas(bm));
            java.io.File out = new java.io.File("/tmp/study/a" + (tab == 0 ? 6 : 7) + "-light-tab.png");
            out.getParentFile().mkdirs();
            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT " + out.getAbsolutePath());
            ctl.close();
        }
    }
}
