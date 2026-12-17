package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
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
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The same screens in the three languages, drawn from the real activities: English, فصحى and مصري.
 * Test-only: nothing here ships.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class LangShots {

    private static final String[] LANGS = {"en", "ar", "arz"};

    private static void prefs(String lang) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
        // The Arabic modes need an Arabic configuration, which is what Loc.wrap gives the activity.
        RuntimeEnvironment.setQualifiers(("ar".equals(lang) || "arz".equals(lang))
                ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
    }

    @Test public void dialerThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
            save(a, "dialer-" + l);
        }
    }

    @Test public void settingsThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
            save(a, "settings-" + l);
        }
    }

    @Test public void aboutThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
            save(a, "about-" + l);
        }
    }

    @Test public void supportersThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Activity a = Robolectric.buildActivity(SupportersActivity.class).setup().get();
            save(a, "supporters-" + l);
        }
    }

    @Test public void podiumThree() throws Exception {
        java.util.List<com.r3.common.Supporters.Entry> l = new java.util.ArrayList<>();
        String[][] rows = {{"أحمد س.", "5000"}, {"Kind stranger", "1200"}, {"محمود ع.", "500"},
                {"Sara M.", "250"}, {"علي ح.", "150"}, {"Nour", "75"}};
        for (String[] r : rows) {
            com.r3.common.Supporters.Entry e = new com.r3.common.Supporters.Entry();
            e.name = r[0];
            e.amount = Long.parseLong(r[1]);
            l.add(e);
        }
        for (String lang : LANGS) {
            prefs(lang);
            SupportersActivity.PREVIEW = l;
            Activity a = Robolectric.buildActivity(SupportersActivity.class).setup().get();
            save(a, "supporters-rank-" + lang);
        }
        SupportersActivity.PREVIEW = null;
    }

    /** The same page in the glass theme over a wallpaper: the worst case for text legibility. */
    @Test public void podiumGlass() throws Exception {
        java.util.List<com.r3.common.Supporters.Entry> l = new java.util.ArrayList<>();
        String[][] rows = {{"rola", "1000000"}, {"محمد السيد جميل", "5000"}, {"محمود ع.", "500"}};
        for (String[] r : rows) {
            com.r3.common.Supporters.Entry e = new com.r3.common.Supporters.Entry();
            e.name = r[0];
            e.amount = Long.parseLong(r[1]);
            l.add(e);
        }
        for (String lang : new String[]{"en", "ar"}) {
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                    .edit().putString("lang", lang).putInt("theme", 0).putInt("accent", 6).putInt("wall", 1).apply();
            RuntimeEnvironment.setQualifiers("ar".equals(lang) ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
            SupportersActivity.PREVIEW = l;
            Activity a = Robolectric.buildActivity(SupportersActivity.class).setup().get();
            save(a, "supporters-glass-" + lang);
        }
        SupportersActivity.PREVIEW = null;
    }

    /** The two pages the site uses, without a version number or the counters. */
    @Test public void siteShots() throws Exception {
        for (String lang : LANGS) {
            prefs(lang);
            AboutActivity.PREVIEW_PLAIN = true;
            Activity about = Robolectric.buildActivity(AboutActivity.class).setup().get();
            save(about, "site-about-" + lang);
            AboutActivity.PREVIEW_PLAIN = false;
            SupportersActivity.PREVIEW = new java.util.ArrayList<>();
            Activity sup = Robolectric.buildActivity(SupportersActivity.class).setup().get();
            save(sup, "site-supporters-" + lang);
            SupportersActivity.PREVIEW = null;
        }
    }

    @Test public void profileThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            Intent i = new Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                    .putExtra("number", "01000000000").putExtra("name", "Test number").putExtra("id", -1L).putExtra("photo", "");
            ActivityController<ProfileActivity> c = Robolectric.buildActivity(ProfileActivity.class, i).setup();
            for (int k = 0; k < 6; k++) {
                Thread.sleep(200);
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
                layout(c.get());
            }
            save(c.get(), "profile-" + l);
        }
    }

    @Test public void callScreensThree() throws Exception {
        for (String l : LANGS) {
            prefs(l);
            active();
            save(Robolectric.buildActivity(InCallActivity.class).setup().get(), "incall-" + l);
            prefs(l);
            ringing();
            save(Robolectric.buildActivity(InCallActivity.class).setup().get(), "incoming-" + l);
        }
    }

    private static Call call(int state, int direction) {
        Call call = mock(Call.class);
        Call.Details d = mock(Call.Details.class);
        when(call.getState()).thenReturn(state);
        when(call.getDetails()).thenReturn(d);
        when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01000000000", null));
        when(d.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 65000L);
        when(d.getCallDirection()).thenReturn(direction);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);
        return call;
    }

    private static void active() { call(Call.STATE_ACTIVE, Call.Details.DIRECTION_OUTGOING); }

    private static void ringing() { call(Call.STATE_RINGING, Call.Details.DIRECTION_INCOMING); }

    private static void layout(Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    @Test public void updateDialogThree() throws Exception {
        for (String l : LANGS) {
            // a dialog from the previous language must not be the one captured
            android.app.AlertDialog old = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
            if (old != null) old.dismiss();
            org.robolectric.shadows.ShadowAlertDialog.reset();
            prefs(l);
            Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
            com.r3.common.Updater.Info info = new com.r3.common.Updater.Info();
            info.code = 116; info.name = "3R Phone 1.1.4";
            info.notes = "";
            info.mandatory = false;
            UpdateUi.show(a, info);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            android.app.AlertDialog d = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
            if (d == null) { System.out.println("NO DIALOG " + l); continue; }
            d.show();
            View decor = d.getWindow() == null ? null : d.getWindow().getDecorView();
            if (decor == null) { System.out.println("NO DECOR " + l); continue; }
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(b);
            cv.drawColor(0xFF9AA5A0);
            decor.draw(cv);
            File out = new File("/tmp/lang/update-" + l + ".png");
            out.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(out);
            b.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT " + out.getAbsolutePath());
        }
    }

    private static void save(Activity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        // The real status bar and navigation bar insets, so nothing is drawn under them.
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            int top = Math.round(24 * a.getResources().getDisplayMetrics().density);
            int bottom = Math.round(48 * a.getResources().getDisplayMetrics().density);
            android.view.WindowInsets ins = new android.view.WindowInsets.Builder()
                    .setInsets(android.view.WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, top, 0, bottom))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        System.out.println("BARS " + name + " lightPage=" + com.r3.common.G.lightPage(a)
                + " darkIcons=" + com.r3.common.G.lightPage(a));
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File out = new File("/tmp/lang/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
