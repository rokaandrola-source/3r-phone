package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.telecom.Call;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The glass look, drawn by the real screens: dialer, recents, settings, call screen, both languages. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GlassShots {

    private void boot(String lang) throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", 0).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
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
        FakeContacts.LIST = new String[][]{
                {"أبو ركان", "01002846010"}, {"منى", "01001112222"}, {"رانيا", "01005554444"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogDays.class).create("call_log").get();
    }

    private void save(Activity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/glass");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }

    private void dialer(String lang, boolean recents) throws Exception {
        boot(lang);
        org.robolectric.android.controller.ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, recents ? 1 : 0);
        for (int k = 0; k < 10; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        save(a, "dialer-" + (recents ? "recents-" : "keypad-") + lang);
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    @Test public void keypadArabic() throws Exception { dialer("ar", false); }
    @Test public void keypadEnglish() throws Exception { dialer("en", false); }
    @Test public void recentsArabic() throws Exception { dialer("ar", true); }
    @Test public void recentsEnglish() throws Exception { dialer("en", true); }

    @Test public void settingsArabic() throws Exception { settings("ar"); }
    @Test public void settingsEnglish() throws Exception { settings("en"); }

    private void settings(String lang) throws Exception {
        boot(lang);
        org.robolectric.android.controller.ActivityController<PhoneSettingsActivity> c =
                Robolectric.buildActivity(PhoneSettingsActivity.class).setup();
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        save(c.get(), "settings-" + lang);
        c.close();
    }

    private void call(String lang, String name) throws Exception {
        boot(lang);
        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 65000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);
        org.robolectric.android.controller.ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        save(c.get(), name);
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    @Test public void callArabic() throws Exception { call("ar", "call-ar"); }
    @Test public void callEnglish() throws Exception { call("en", "call-en"); }
}
