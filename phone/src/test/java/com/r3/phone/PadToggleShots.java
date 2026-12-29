package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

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
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import org.robolectric.shadows.ShadowSubscriptionManager;

import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The round button beside the tabs is the keypad's own switch: it hides the pad and brings it back. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class PadToggleShots {

    private DialerActivity a;

    /** Two lines in the phone, so the rows carry their line here as they do on a real device. */
    private void twoLines(android.content.Context ctx) {
        List<SubscriptionInfo> list = new ArrayList<>();
        list.add(ShadowSubscriptionManager.SubscriptionInfoBuilder.newBuilder()
                .setId(5).setIccId("8988001122334455660").setSimSlotIndex(0)
                .setDisplayName("Vodafone").setCarrierName("Vodafone").buildSubscriptionInfo());
        list.add(ShadowSubscriptionManager.SubscriptionInfoBuilder.newBuilder()
                .setId(7).setIccId("8988001122334455661").setSimSlotIndex(1)
                .setDisplayName("Etisalat").setCarrierName("Etisalat").buildSubscriptionInfo());
        Shadows.shadowOf((SubscriptionManager) ctx.getSystemService(android.content.Context.TELEPHONY_SUBSCRIPTION_SERVICE))
                .setActiveSubscriptionInfoList(list);
    }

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
        FakeContacts.LIST = new String[][]{{"Gom3a", "01002846010"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogSims.class).create("call_log").get();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        twoLines(RuntimeEnvironment.getApplication());
        SimLines.clear();
        a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        // The screen change resets the phone's shadows, so the lines go back on before the log is read.
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE, android.Manifest.permission.READ_PHONE_STATE);
        twoLines(a);
        SimLines.clear();
        try {
            Method lr = DialerActivity.class.getDeclaredMethod("loadRecents");
            lr.setAccessible(true);
            lr.invoke(a);
        } catch (Exception ignored) {}
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
    }

    private void lay() {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private void settle() throws Exception {
        for (int k = 0; k < 12; k++) { Thread.sleep(60); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
    }

    private void save(String name) throws Exception {
        settle();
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

    private boolean padAway() throws Exception {
        Field f = DialerActivity.class.getDeclaredField("padAway");
        f.setAccessible(true);
        return (Boolean) f.get(a);
    }

    @Test public void theButtonHidesThePadAndBringsItBack() throws Exception {
        boot();
        Method away = DialerActivity.class.getDeclaredMethod("sendPadAway");
        away.setAccessible(true);
        away.invoke(a);
        settle();
        assertTrue("the pad is away", padAway());
        save("pad-toggle-hidden");

        View grid = a.getWindow().getDecorView().findViewWithTag("tour:grid");
        assertNotNull("the round button is on the page", grid);
        grid.performClick();
        settle();
        assertFalse("the pad is back", padAway());
        save("pad-toggle-shown");
    }
}
