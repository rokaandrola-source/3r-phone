package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.WindowInsets;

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

/**
 * The top of the main screen with the new card button in it: between the minutes of today and the
 * support star, in the same 44dp box, in every look and every language. The strip is drawn at the
 * real width so crowding shows.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class HeaderShots {

    @Test public void theHeader() throws Exception {
        String[][] looks = {{"en", "0"}, {"en", "1"}, {"ar", "1"}, {"arz", "3"}};
        for (String[] look : looks) {
            shot(look[0], Integer.parseInt(look[1]));
        }
    }

    private void shot(String lang, int theme) throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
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
        for (int k = 0; k < 4; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(),
                        android.graphics.Insets.of(0, com.r3.common.G.dp(a, 24), 0, com.r3.common.G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        int strip = com.r3.common.G.dp(a, 96);
        Bitmap b = Bitmap.createBitmap(w, strip, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(T.opaquePage(a));
        c.translate(0, -com.r3.common.G.dp(a, 24));   // past the status bar
        decor.draw(c);
        File out = new File("/tmp/study/header-" + lang + "-t" + theme + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
