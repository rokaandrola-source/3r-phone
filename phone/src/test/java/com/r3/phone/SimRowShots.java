package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowSubscriptionManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** The line on every row, the solid incoming card, and the filters on a narrow screen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class SimRowShots {

    private Activity a;
    private String lang = "en";

    private void twoLines() { twoLines(RuntimeEnvironment.getApplication()); }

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
        System.out.println("SUBSET set=" + list.size() + " read=" + (((SubscriptionManager) RuntimeEnvironment.getApplication()
                .getSystemService(android.content.Context.TELEPHONY_SUBSCRIPTION_SERVICE)).getActiveSubscriptionInfoList() == null ? -1
                : ((SubscriptionManager) RuntimeEnvironment.getApplication()
                .getSystemService(android.content.Context.TELEPHONY_SUBSCRIPTION_SERVICE)).getActiveSubscriptionInfoList().size())
                + " perm=" + (RuntimeEnvironment.getApplication().checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) == 0));
    }

    private void boot(String language, String qualifiers) throws Exception {
        lang = language;
        // The screen is set before anything else is touched: changing it rebuilds the phone the test
        // stands on, and a rebuild after the SIMs are placed would leave the rows without a line.
        RuntimeEnvironment.setQualifiers(("en".equals(language) ? "" : language + "-rEG-") + qualifiers);
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().clear().putString("lang", language).putInt("theme", 0).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), language);
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE, android.Manifest.permission.READ_PHONE_STATE);
        SimLines.clear();
        twoLines();
        com.r3.common.G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        FakeContacts.LIST = new String[][]{{"Gom3a", "01002846010"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogSims.class).create("call_log").get();
        a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        // Setting the qualifiers resets the phone's own shadows, so the two lines are put back and
        // the log is read again: a row with no line is the very defect these shots are here to show.
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE, android.Manifest.permission.READ_PHONE_STATE);
        twoLines(a);
        SimLines.clear();
        try {
            java.lang.reflect.Method lr = DialerActivity.class.getDeclaredMethod("loadRecents");
            lr.setAccessible(true);
            lr.invoke(a);
        } catch (Exception ignored) {}
        System.out.println("DIAGCTX perm=" + (a.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) == 0)
                + " list=" + (((SubscriptionManager) a.getSystemService(android.content.Context.TELEPHONY_SUBSCRIPTION_SERVICE))
                .getActiveSubscriptionInfoList() == null ? -1 : ((SubscriptionManager) a.getSystemService(android.content.Context.TELEPHONY_SUBSCRIPTION_SERVICE))
                .getActiveSubscriptionInfoList().size()));
        System.out.println("DIAG lang=" + language + " slot5=" + SimLines.slot(a, "5") + " line5=" + SimLines.line(a, "5")
                + " lines=" + SimInfo.activeLines(a) + " carrier=" + SimLines.label(a, "5"));
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
    }

    private void lay() {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private Bitmap page() {
        for (int k = 0; k < 3; k++) { try { Thread.sleep(80); } catch (Exception ignored) {} org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
        View decor = a.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        return bmp;
    }

    private void save(String name, Bitmap bmp) throws Exception {
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }

    @Test public void theLineOnEveryRowEnglish() throws Exception {
        boot("en", "w411dp-h891dp-xhdpi");
        save("sim-rows-en", page());
    }

    @Test public void theLineOnEveryRowArabic() throws Exception {
        boot("ar", "w411dp-h891dp-xhdpi");
        save("sim-rows-ar", page());
    }

    @Test public void theFiltersOnANarrowScreenEnglish() throws Exception {
        boot("en", "w360dp-h740dp-xhdpi");
        save("filters-360-en", page());
    }

    @Test public void theFiltersOnANarrowScreenArabic() throws Exception {
        boot("ar", "w360dp-h740dp-xhdpi");
        save("filters-360-ar", page());
    }

    @Test public void theSolidIncomingCard() throws Exception {
        boot("ar", "w411dp-h891dp-xhdpi");
        Bitmap behind = page();
        int w = behind.getWidth(), h = behind.getHeight();
        for (boolean solid : new boolean[]{false, true}) {
            CallOverlay.SOLID_BANNER = solid;
            FrameLayout stage = new FrameLayout(a);
            ImageView bg = new ImageView(a);
            bg.setScaleType(ImageView.ScaleType.FIT_XY);
            bg.setImageBitmap(behind);
            stage.addView(bg, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout card = CallOverlay.incomingCard(a, "Gom3a", "01002846010", null, null, "01002846010",
                    null, null, SimLines.label(a, "5"));
            FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
            clp.topMargin = com.r3.common.G.dp(a, 34);
            clp.leftMargin = com.r3.common.G.dp(a, 10);
            clp.rightMargin = com.r3.common.G.dp(a, 10);
            stage.addView(card, clp);
            stage.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            stage.layout(0, 0, w, h);
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            stage.draw(new Canvas(out));
            save(solid ? "banner-after" : "banner-before", out);
        }
        CallOverlay.SOLID_BANNER = true;
    }
}
