package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.r3.common.G;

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

/** The real private screen: the gate and the list, drawn by the activity that ships. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PrivateShots {

    private void boot(String lang, boolean withSecret) throws Exception { boot(lang, withSecret, 3); }

    private void boot(String lang, boolean withSecret, int theme) throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), lang);
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG);
        com.r3.common.G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        Private.lock(RuntimeEnvironment.getApplication());
        if (withSecret) Private.setPin(RuntimeEnvironment.getApplication(), "1234");
        else Private.clearPin(RuntimeEnvironment.getApplication());
    }

    /** The log itself: one private row, locked, drawn by the real dialer. */
    @Test public void theLogWithAPrivateRow() throws Exception {
        boot("ar", true);
        Private.add(RuntimeEnvironment.getApplication(), "01002846010");
        Private.lock(RuntimeEnvironment.getApplication());
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogDays.class).create("call_log").get();
        org.robolectric.android.controller.ActivityController<DialerActivity> c =
                Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 8; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        java.io.FileOutputStream fos = new java.io.FileOutputStream(new java.io.File("/tmp/study/prv-log-ar.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT prv-log-ar");
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    /** The contact page in the light glass look: the Share circle had a white icon on white. */
    @Test public void theContactPageGlass() throws Exception { contactPage("ar", 0, "prv-profile-glass-ar"); }
    @Test public void theContactPageDark() throws Exception { contactPage("ar", 1, "prv-profile-dark-ar"); }

    /** The private list in the light glass look: its back arrow had a white icon on a white circle. */
    @Test public void theListGlass() throws Exception { listShot("ar", 0, "prv-list-glass-ar"); }
    @Test public void theListDark() throws Exception { listShot("ar", 1, "prv-list-dark-ar"); }

    /** The gate on the near-black page: its subtitle and footer used to be black on black. */
    @Test public void theGateDark() throws Exception { gateShot("ar", 1, "prv-gate-dark-ar"); }

    private void listShot(String lang, int theme, String name) throws Exception {
        boot(lang, true, theme);
        FakeContacts.LIST = new String[][]{{"أم ركان", "01002846010"}, {"منى", "01001112222"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Private.add(RuntimeEnvironment.getApplication(), "01002846010", Private.MODE_HIDDEN);
        Private.add(RuntimeEnvironment.getApplication(), "01001112222");
        Private.unlock(RuntimeEnvironment.getApplication());
        saveAs(name);
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    private void gateShot(String lang, int theme, String name) throws Exception {
        boot(lang, true, theme);
        Private.lock(RuntimeEnvironment.getApplication());
        saveAs(name);
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    /** The contact page, where the label under the green call circle was white on white. */
    @Test public void theContactPage() throws Exception { contactPage("ar"); }
    @Test public void theContactPageEnglish() throws Exception { contactPage("en"); }

    private void contactPage(String lang) throws Exception { contactPage(lang, 3, "prv-profile-" + lang); }

    private void contactPage(String lang, int theme, String name) throws Exception {
        boot(lang, true, theme);
        FakeContacts.LIST = new String[][]{{"أم ركان", "01002846010"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Private.unlock(RuntimeEnvironment.getApplication());
        android.content.Intent in = new android.content.Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                .putExtra("number", "01002846010").putExtra("name", "أم ركان");
        org.robolectric.android.controller.ActivityController<ProfileActivity> c =
                Robolectric.buildActivity(ProfileActivity.class, in).setup();
        Activity a = c.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        java.io.FileOutputStream fos = new java.io.FileOutputStream(new java.io.File("/tmp/study/" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    @Test public void theGateAndTheListArabic() throws Exception { shots("ar"); }
    @Test public void theGateAndTheListEnglish() throws Exception { shots("en"); }

    private void shots(String lang) throws Exception {
        boot(lang, false);
        FakeContacts.LIST = new String[][]{
                {"أبو ركان", "01002846010"}, {"منى", "01001112222"}, {"رانيا", "01005554444"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        save("gate-" + lang);

        boot(lang, true);
        Private.add(RuntimeEnvironment.getApplication(), "01002846010");
        Private.add(RuntimeEnvironment.getApplication(), "01001112222");
        Private.add(RuntimeEnvironment.getApplication(), "01005554444");
        Private.setMode(RuntimeEnvironment.getApplication(), "01005554444", Private.MODE_HIDDEN);
        Private.unlock(RuntimeEnvironment.getApplication());
        save("list-" + lang);
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    /** Three more pages that carry dark inks: they must read on a dark page too. */
    @Test public void theDarkScreens() throws Exception {
        boot("ar", false, 1);
        shoot(StatsActivity.class, "prv-stats-dark-ar");
        shoot(BlockedActivity.class, "prv-blocked-dark-ar");
        shoot(KeepInTouchActivity.class, "prv-keep-dark-ar");
        shoot(MyCardActivity.class, "prv-mycard-dark-ar");
    }

    @Test public void theMyCardLight() throws Exception {
        boot("ar", false, 0);
        shoot(MyCardActivity.class, "prv-mycard-glass-ar");
    }

    private void shoot(Class<? extends Activity> cls, String name) throws Exception {
        ActivityController<? extends Activity> c = Robolectric.buildActivity(cls).setup();
        Activity a = c.get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
        c.close();
    }

    /** The same shot, written under the name given, with no prefix. */
    private void saveAs(String name) throws Exception {
        ActivityController<PrivateActivity> c = Robolectric.buildActivity(PrivateActivity.class).setup();
        Activity a = c.get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
        c.close();
    }

    private void save(String name) throws Exception {
        ActivityController<PrivateActivity> c = Robolectric.buildActivity(PrivateActivity.class).setup();
        Activity a = c.get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "prv-" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT prv-" + name);
        c.close();
    }
}
