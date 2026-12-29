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

/**
 * A frame-by-frame record of one drag in the glass look: the sheet goes down with the list a pixel
 * at a time, then comes back up the same way. The frames come from the same method the scroll
 * listener calls, so they show what the finger would actually see.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PadDragShots {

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
    }

    private void send(Activity a, int action, float x, float y, long down, long when) {
        android.view.MotionEvent ev = android.view.MotionEvent.obtain(down, when, action, x, y, 0);
        a.getWindow().getDecorView().dispatchTouchEvent(ev);
        ev.recycle();
    }

    @Test public void beforeAndAfterALongPull() throws Exception {
        boot();
        ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(a); }
        save(a, "pull-before");
        // one long pull: the sheet leaves, the list must stay exactly where it was
        float x = 400, fromY = 900;
        long down = 1000, when = 1000;
        send(a, android.view.MotionEvent.ACTION_DOWN, x, fromY, down, when);
        for (int i = 1; i <= 30; i++) { when += 16; send(a, android.view.MotionEvent.ACTION_MOVE, x, fromY - 40 * i, down, when); lay(a); }
        send(a, android.view.MotionEvent.ACTION_UP, x, fromY - 1200, down, when + 16);
        lay(a);
        for (int k = 0; k < 8; k++) { Thread.sleep(80); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(a); }
        save(a, "pull-after");
        c.close();
    }

    @Test public void theDrag() throws Exception {
        boot();
        ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(a); }

        View keys = (View) field(a, "pageKeys");
        Method travelM = DialerActivity.class.getDeclaredMethod("padTravel");
        travelM.setAccessible(true);
        int travel = (Integer) travelM.invoke(a);
        int span = (int) Math.max(com.r3.common.G.dp(a, 160), travel / 2f);
        System.out.println("TRAVEL " + travel + " SPAN " + span);

        int n = 0;
        save(a, String.format(java.util.Locale.US, "drag-%02d", n++));

        // one drag: the sheet is pulled away first, then the same gesture scrolls the list
        float x = 400, fromY = 900;
        long down = 1000, when = 1000;
        send(a, android.view.MotionEvent.ACTION_DOWN, x, fromY, down, when);
        int steps = 14, slice = span / steps;
        for (int i = 1; i <= steps; i++) {
            when += 16;
            send(a, android.view.MotionEvent.ACTION_MOVE, x, fromY - slice * i, down, when);
            lay(a);
            save(a, String.format(java.util.Locale.US, "drag-%02d", n++));
        }
        // the sheet is gone: the same finger now scrolls the list
        for (int i = 1; i <= 6; i++) {
            when += 16;
            send(a, android.view.MotionEvent.ACTION_MOVE, x, fromY - span - 60 * i, down, when);
            lay(a);
            save(a, String.format(java.util.Locale.US, "drag-%02d", n++));
        }
        send(a, android.view.MotionEvent.ACTION_UP, x, fromY - span - 360, down, when + 16);
        lay(a);
        save(a, String.format(java.util.Locale.US, "drag-%02d", n++));
        System.out.println("FRAMES " + n + " PADY " + keys.getTranslationY());
        c.close();
    }
}
