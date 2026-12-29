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

    private void boot(String lang) throws Exception { boot(lang, 0); }

    private void boot(String lang, int theme) throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0).putInt("wall", 0)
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


    /** Where a view sits on the page, walked by hand: the harness does not always fill in window offsets. */
    private static int absTop(View v, View decor) {
        int t = 0;
        while (v != null && v != decor) { t += v.getTop(); v = (View) v.getParent(); }
        return t;
    }

    private static int absLeft(View v, View decor) {
        int l = 0;
        while (v != null && v != decor) { l += v.getLeft(); v = (View) v.getParent(); }
        return l;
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

    /** The same pad in the dark theme, where the look is the plain one: nothing there may shift. */
    private void dialerTheme(String lang, int theme, String name) throws Exception {
        boot(lang, theme);
        org.robolectric.android.controller.ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 0);
        for (int k = 0; k < 10; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        save(a, name);
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    @Test public void keypadDarkEnglish() throws Exception { dialerTheme("en", 1, "dialer-keypad-en-dark"); }
    @Test public void keypadDarkArabic() throws Exception { dialerTheme("ar", 1, "dialer-keypad-ar-dark"); }
    @Test public void keypadBlackEnglish() throws Exception { dialerTheme("en", 2, "dialer-keypad-en-black"); }

    @Test public void keypadArabic() throws Exception { dialer("ar", false); }
    @Test public void keypadEnglish() throws Exception { dialer("en", false); }
    @Test public void recentsArabic() throws Exception { dialer("ar", true); }
    @Test public void recentsEnglish() throws Exception { dialer("en", true); }

    /** The pad with a number typed in, so the number pill and its suggestions are checked too. */
    private void keypadTyped(String lang) throws Exception {
        boot(lang);
        org.robolectric.android.controller.ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 0);
        for (int k = 0; k < 10; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        java.lang.reflect.Field f = DialerActivity.class.getDeclaredField("display");
        f.setAccessible(true);
        android.widget.EditText display = (android.widget.EditText) f.get(a);
        display.setText("0100");
        display.setSelection(display.length());
        for (int k = 0; k < 8; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        save(a, "keypad-typed-" + lang);
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    @Test public void keypadTypedEnglish() throws Exception { keypadTyped("en"); }
    @Test public void keypadTypedArabic() throws Exception { keypadTyped("ar"); }

    /** One recents row opened with its info button, to check the open part sits right on a flat row. */
    private void recentsOpen(String lang) throws Exception {
        boot(lang);
        org.robolectric.android.controller.ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 10; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        layout(a);
        java.lang.reflect.Field f = DialerActivity.class.getDeclaredField("recentsList");
        f.setAccessible(true);
        android.widget.ListView lv = (android.widget.ListView) f.get(a);
        View rowView = null;
        for (int i = 0; i < lv.getChildCount(); i++) {
            View ch = lv.getChildAt(i);
            if (!(ch instanceof android.widget.TextView)) { rowView = ch; break; }
        }
        if (rowView != null) {
            java.util.List<View> taps = new java.util.ArrayList<>();
            collectClickable(rowView, taps);
            if (!taps.isEmpty()) taps.get(taps.size() - 1).performClick();   // the info button ends the row
        }
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        save(a, "recents-open-" + lang);
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    private static void collectClickable(View v, java.util.List<View> out) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v.isClickable()) out.add(v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectClickable(g.getChildAt(i), out);
        }
    }

    private void layout(Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    @Test public void recentsOpenEnglish() throws Exception { recentsOpen("en"); }
    @Test public void recentsOpenArabic() throws Exception { recentsOpen("ar"); }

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

    /** The call screen on the near-black page, with a real picture behind it: one plain, one private. */
    private void callWith(String lang, int theme, String name, boolean priv) throws Exception {
        boot(lang, theme);
        if (priv) {
            Private.setPin(RuntimeEnvironment.getApplication(), "1234");
            Private.add(RuntimeEnvironment.getApplication(), "01002846010", Private.MODE_HIDDEN);
            Private.lock(RuntimeEnvironment.getApplication());
        }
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
        // A stand-in picture, so the wash over it can be judged: the harness has no contact photo.
        try {
            java.lang.reflect.Field bf = InCallActivity.class.getDeclaredField("bg");
            bf.setAccessible(true);
            android.widget.ImageView bg = (android.widget.ImageView) bf.get(c.get());
            bg.setImageBitmap(standInPhoto());
            bg.setVisibility(View.VISIBLE);
        } catch (Exception ignored) {}
        for (int k = 0; k < 4; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        save(c.get(), name);
        c.close();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    /** A bright picture to stand in for the caller's photo: a warm wall, a face, a shirt. */
    private Bitmap standInPhoto() {
        int w = 720, h = 1560;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        android.graphics.LinearGradient wall = new android.graphics.LinearGradient(0, 0, 0, h,
                new int[]{0xFFF3E4CE, 0xFFE0C9A8, 0xFFCFB48F}, null, android.graphics.Shader.TileMode.CLAMP);
        p.setShader(wall); cv.drawRect(0, 0, w, h, p);
        p.setShader(null);
        p.setColor(0xFFD8A981);                                   // face
        cv.drawOval(w * 0.24f, h * 0.14f, w * 0.76f, h * 0.50f, p);
        p.setColor(0xFF6E8FAE);                                   // shirt
        cv.drawRoundRect(w * 0.06f, h * 0.50f, w * 0.94f, h, w * 0.2f, w * 0.2f, p);
        p.setColor(0xFFB4C6D6);                                   // collar
        cv.drawRoundRect(w * 0.34f, h * 0.50f, w * 0.66f, h * 0.60f, w * 0.06f, w * 0.06f, p);
        return b;
    }

    @Test public void callDarkPlain() throws Exception { callWith("en", 1, "call-dark-en", false); }
    @Test public void callDarkPrivate() throws Exception { callWith("en", 1, "call-dark-private-en", true); }
    @Test public void callGlassPrivate() throws Exception { callWith("en", 0, "call-glass-private-en", true); }

    @Test public void callArabic() throws Exception { call("ar", "call-ar"); }
    @Test public void callEnglish() throws Exception { call("en", "call-en"); }
}
