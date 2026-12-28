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

/** Settings and the contact page on the light glass page. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LightSettingsShots {

    @Test public void settingsOnTheLightPage() throws Exception { shot(0); }
    @Test public void profileOnTheLightPage() throws Exception { shot(1); }

    private void shot(int which) throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                .putString("lang", "ar").putInt("theme", 0).putBoolean(Tour.KEY_DONE, true)
                .putInt("seenVc", BuildConfig.VERSION_CODE).putString("vip", "002846010").apply();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS,
                android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        Robolectric.buildContentProvider(FakeContacts.class)
                .create(android.provider.ContactsContract.AUTHORITY).get();
        ActivityController<?> ctl;
        android.app.Activity a;
        if (which == 0) {
            ctl = Robolectric.buildActivity(PhoneSettingsActivity.class).setup();
            a = (android.app.Activity) ctl.get();
        } else {
            android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                    .putExtra("number", "01002846010").putExtra("name", "أبو ركان").putExtra("id", -1L);
            ctl = Robolectric.buildActivity(ProfileActivity.class, i).setup();
            a = (android.app.Activity) ctl.get();
        }
        for (int k = 0; k < 8; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        decor.setBackground(new android.graphics.drawable.ColorDrawable(0xFFAEB4E0));
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        decor.draw(new android.graphics.Canvas(bm));
        java.io.File out = new java.io.File("/tmp/study/b" + (which == 0 ? 0 : 1) + "-light.png");
        out.getParentFile().mkdirs();
        java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
        bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
        ctl.close();
    }
}
