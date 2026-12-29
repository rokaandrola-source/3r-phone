package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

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

/** The compact header row scrolled to the date that is actually chosen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ChipScrollShots {

    private Activity a;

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
        FakeContacts.LIST = new String[][]{{"أبو ركان", "01002846010"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogMany.class).create("call_log").get();
        ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        a = c.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
    }

    private Object f(String n) throws Exception {
        Field fd = DialerActivity.class.getDeclaredField(n);
        fd.setAccessible(true);
        return fd.get(a);
    }

    private void lay() {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private void save(String name) throws Exception {
        for (int k = 0; k < 4; k++) { Thread.sleep(80); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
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

    private void choose(int mode) throws Exception {
        Field f = DialerActivity.class.getDeclaredField("dateMode");
        f.setAccessible(true);
        f.set(a, mode);
        Method r = DialerActivity.class.getDeclaredMethod("refreshChips");
        r.setAccessible(true);
        r.invoke(a);
    }

    @Test public void theRowFollowsTheChoice() throws Exception {
        boot();
        android.widget.HorizontalScrollView hs = (android.widget.HorizontalScrollView) f("chipsScroll");
        android.view.ViewGroup row = hs == null ? null : (android.view.ViewGroup) hs.getChildAt(0);
        System.out.println("DBG hs=" + (hs == null ? "null" : hs.getWidth() + " scrollX=" + hs.getScrollX())
                + " row=" + (row == null ? "null" : row.getWidth()));
        if (row != null) {
            for (int i = 0; i < row.getChildCount(); i++) {
                View ch = row.getChildAt(i);
                System.out.println("DBG child " + i + " left=" + ch.getLeft() + " right=" + ch.getRight() + " w=" + ch.getWidth());
            }
        }
        save("chip-anyday");
        System.out.println("DBG after save scrollX=" + hs.getScrollX());          // the default choice, last in the row
        choose(1);
        save("chip-today");
        choose(3);
        save("chip-week");
    }
}
