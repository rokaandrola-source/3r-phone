package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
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
import java.io.FileOutputStream;

/** The save-number screen in its two steps, and the log that shows the chip on a stranger. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class SaveShots {

    @Test public void shots() throws Exception {
        // only Mama is saved: everyone else in the log is a stranger, so the chip belongs on them
        prep("en");
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}};
        FakeContacts.FIRST = null;
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(ctl.get(), 1);
        shot(ctl.get(), "save-log-glass");
        ctl.close();

        prep("en");
        ActivityController<SaveContactActivity> sc = Robolectric.buildActivity(SaveContactActivity.class,
                new android.content.Intent(RuntimeEnvironment.getApplication(), SaveContactActivity.class)
                        .putExtra("number", "01099999999")).setup();
        shot(sc.get(), "save-1-choose");
        java.lang.reflect.Method pick = SaveContactActivity.class.getDeclaredMethod("showPicker");
        pick.setAccessible(true);
        pick.invoke(sc.get());
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        shot(sc.get(), "save-2-pick");
        sc.close();
    }

    private void prep(String lang) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", lang).putInt("theme", 0).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        File wall = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File("/tmp/nat-lake-fog.jpg");
        if (sample.exists()) java.nio.file.Files.copy(sample.toPath(), wall.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        app.getSharedPreferences("p", 0).edit().putInt("wall", 4).putInt("wallBlur", 0).apply();
        G.invalidateWall();
        Loc.setMode(app, lang);
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.WRITE_CONTACTS);
    }

    private void shot(Activity a, String name) throws Exception {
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
        android.graphics.drawable.Drawable bgd = decor.getBackground();
        if (bgd != null) { bgd.setBounds(0, 0, w, h); bgd.draw(cv); }
        decor.draw(cv);
        FileOutputStream fo = new FileOutputStream(new File("/tmp/study/" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
        System.out.println("SHOT " + name);
    }
}
