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

    /** The theme row itself, open, with its four choices, so the place is unmistakable. */
    @Test public void theThemeRowOnTheLightPage() throws Exception { shot(2); }
    @Test public void profileOnTheLightPage() throws Exception { shot(1); }

    private static View find(View v, Class<?> type) {
        if (type.isInstance(v)) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View hit = find(g.getChildAt(i), type); if (hit != null) return hit; }
        }
        return null;
    }

    private static View findText(View v, String text) {
        if (v instanceof android.widget.TextView && text.contentEquals(((android.widget.TextView) v).getText())) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View hit = findText(g.getChildAt(i), text); if (hit != null) return hit; }
        }
        return null;
    }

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
        if (which == 0 || which == 2) {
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
        if (which == 2) {
            android.widget.ScrollView sv = (android.widget.ScrollView) find(decor, android.widget.ScrollView.class);
            View theme = findText(decor, com.r3.common.Loc.t("Theme"));
            if (sv != null && theme != null) {
                int y = 0;
                View v = theme;
                while (v != null && v != sv) { y += v.getTop(); v = (View) v.getParent(); }
                sv.scrollTo(0, Math.max(0, y - 620));
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
            }
        }
        decor.setBackground(new android.graphics.drawable.ColorDrawable(0xFFAEB4E0));
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        decor.draw(new android.graphics.Canvas(bm));
        java.io.File out = new java.io.File("/tmp/study/" + (which == 2 ? "t1-theme-row.png" : "b" + (which == 0 ? 0 : 1) + "-light.png"));
        out.getParentFile().mkdirs();
        java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
        bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
        ctl.close();
    }
}
