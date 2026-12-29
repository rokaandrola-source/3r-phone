package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.EditText;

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
import java.lang.reflect.Field;

/** The filter labels and the search, before and after, in English and Arabic. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SearchShots {

    private Activity a;

    private void boot(String lang) throws Exception {
        boolean ar = !"en".equals(lang);
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().clear().putString("lang", lang).putInt("theme", 0).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        RuntimeEnvironment.setQualifiers(ar ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), lang);
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE);
        com.r3.common.G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        FakeContacts.LIST = new String[][]{{"Gom3a", "01001234567"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogSearch.class).create("call_log").get();
        ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        a = c.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
    }

    private void lay() {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private void save(String name) throws Exception {
        for (int k = 0; k < 3; k++) { Thread.sleep(80); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
        View decor = a.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }

    private void type(String q) throws Exception {
        Field f = DialerActivity.class.getDeclaredField("recSearch");
        f.setAccessible(true);
        EditText box = (EditText) f.get(a);
        box.setText(q);
        for (int k = 0; k < 3; k++) { Thread.sleep(80); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
    }

    private void shot(String lang, String tag, String q) throws Exception {
        boot(lang);
        type(q);
        save("search-" + tag + "-" + lang);
    }

    @Test public void english() throws Exception {
        DialerActivity.OLD_SEG = true; PlainSearch.OLD = true;
        shot("en", "before", "gom3");
        DialerActivity.OLD_SEG = false; PlainSearch.OLD = false;
        shot("en", "after", "gom3");
        shot("en", "empty", "zzz");
    }

    @Test public void arabic() throws Exception {
        DialerActivity.OLD_SEG = false; PlainSearch.OLD = false;
        shot("ar", "empty", "محمدد");
    }

    @Test public void egyptian() throws Exception {
        DialerActivity.OLD_SEG = false; PlainSearch.OLD = false;
        shot("arz", "empty", "محمدد");
    }
}
