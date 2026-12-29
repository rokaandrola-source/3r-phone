package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.ListView;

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
import java.lang.reflect.Method;

/** Four frames of the glass page: pad up, pad sliding away, pad gone, and the list scrolled. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PadScrollShots {

    private void boot() throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", "ar").putInt("theme", 0).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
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
        FakeContacts.LIST = new String[][]{
                {"أبو ركان", "01002846010"}, {"منى", "01001112222"}, {"رانيا", "01005554444"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogMany.class).create("call_log").get();
    }

    private Object field(Activity a, String name) throws Exception {
        Field f = DialerActivity.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(a);
    }

    private void lay(Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private void save(Activity a, String name) throws Exception {
        lay(a);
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

    @Test public void theSequence() throws Exception {
        boot();
        ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(a); }

        View keys = (View) field(a, "pageKeys");
        ListView list = (ListView) field(a, "recentsList");
        save(a, "pad-1-up");

        // the sheet on its way down: half its height
        if (keys != null) { keys.setTranslationY(keys.getHeight() * 0.55f); }
        save(a, "pad-2-sliding");

        // fully away: the finger has pulled the sheet right out of the page
        Field fp = DialerActivity.class.getDeclaredField("padPulled");
        fp.setAccessible(true);
        Method travelM = DialerActivity.class.getDeclaredMethod("padTravel");
        travelM.setAccessible(true);
        Method place = DialerActivity.class.getDeclaredMethod("placePad");
        place.setAccessible(true);
        fp.set(a, (float) (Integer) travelM.invoke(a) + 1f);
        place.invoke(a);
        for (int k = 0; k < 4; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(a); }
        save(a, "pad-3-away");

        // the same page, scrolled down the list
        if (list != null) {
            list.setSelection(6);
            for (int k = 0; k < 3; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(a); }
        }
        save(a, "pad-4-scrolled");
        c.close();
    }
}
