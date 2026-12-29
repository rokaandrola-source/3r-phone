package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The tab bar is the way back from every page, so nothing may be drawn over it: the contacts page
 * used to be added last and painted on top of the tabs. The last row also has to stop above the
 * bar, never under it.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class BarOrderShots {

    private DialerActivity a;

    private void boot() throws Exception {
        RuntimeEnvironment.setQualifiers("w411dp-h891dp-xhdpi");
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().clear().putString("lang", "en").putInt("theme", 0).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "en");
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE, android.Manifest.permission.READ_PHONE_STATE);
        com.r3.common.G.resetNames();
        String[] names = {"Semo", "Smsm", "ZoOoz", "Zamar Fls", "Zamer", "Zamer 2", "Zamer Army", "Zamr 3esa",
                "Zamr Mohamed"};
        String[][] list = new String[names.length][];
        for (int i = 0; i < names.length; i++) list[i] = new String[]{names[i], "+20100228" + (6900 + i)};
        FakeContacts.LIST = list;
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogSims.class).create("call_log").get();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        a = Robolectric.buildActivity(DialerActivity.class).setup().get();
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

    @Test public void theLastContactStopsAboveTheBar() throws Exception {
        boot();
        Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 2);
        for (int k = 0; k < 5; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }

        Field bf = DialerActivity.class.getDeclaredField("body");
        bf.setAccessible(true);
        ViewGroup body = (ViewGroup) bf.get(a);
        Field rf = DialerActivity.class.getDeclaredField("barRowRef");
        rf.setAccessible(true);
        View barRow = (View) rf.get(a);
        Field lf = DialerActivity.class.getDeclaredField("contactsList");
        lf.setAccessible(true);
        ListView list = (ListView) lf.get(a);

        assertEquals("the tab bar is the last thing drawn", body.getChildAt(body.getChildCount() - 1), barRow);
        assertTrue("the last row stops above the bar",
                list.getPaddingBottom() >= barRow.getHeight());

        for (int k = 0; k < 4; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
        for (int k = 0; k < 5; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
        save("contacts-bottom");

        System.out.println("LAST rows=" + list.getChildCount() + " pad=" + list.getPaddingBottom()
                + " bar=" + barRow.getHeight());
        assertTrue("the list was drawn at all", list.getChildCount() > 0);
    }
}
