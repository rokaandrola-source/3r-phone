package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.telecom.Call;
import android.view.View;
import android.view.WindowInsets;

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

/** The calm (light) look: the fourth theme, drawn on the real screens at a normal phone size. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class CalmShots {

    private static final String Q = "w411dp-h891dp-xhdpi";

    /** Arabic UI, calm theme selected. */
    private static void calm() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
    }

    @Test public void calmScreens() throws Exception {
        dialer();
        about();
        profile();
        contactEdit();
        relations();
        settings();
        inCall();
        incoming();
        consent();
    }

    private void dialer() {
        try {
            RuntimeEnvironment.setQualifiers(Q); calm();
            // a stand-in contacts provider, so the list shows rows instead of "loading"
            org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                    .grantPermissions(android.Manifest.permission.READ_CONTACTS);
            org.robolectric.Robolectric.buildContentProvider(FakeContacts.class)
                    .create(android.provider.ContactsContract.AUTHORITY).get();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            View decor = a.getWindow().getDecorView();
            java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
            showTab.setAccessible(true);
            java.lang.reflect.Method type = DialerActivity.class.getDeclaredMethod("typeKey", String.class);
            type.setAccessible(true);
            showTab.invoke(a, 0);                       // the keypad
            lay(a, decor); save(a, decor, "calm-01-dialer");
            for (String d : new String[]{"0", "1", "0", "0", "0", "0", "0", "0", "0", "0", "0"}) type.invoke(a, d);
            lay(a, decor); save(a, decor, "calm-02-dialer-typed");
            showTab.invoke(a, 1);                       // recents
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            lay(a, decor); save(a, decor, "calm-03-recents");
            // fill the contacts cache directly: the app's loader runs on a background executor that
            // never settles under Robolectric, so the list would sit on "loading" forever
            ContactsCache.all.clear();
            String[][] people = {{"أحمد محمود", "01000000001"}, {"منى سيد", "01000000002"},
                    {"Karim Adel", "01000000003"}, {"سارة فؤاد", "01000000004"},
                    {"Omar Hassan", "01000000005"}, {"نورهان علي", "01000000006"}};
            for (int i = 0; i < people.length; i++) {
                ContactsCache.C c = new ContactsCache.C();
                c.name = people[i][0]; c.number = people[i][1]; c.digits = people[i][1];
                c.t9 = people[i][1]; c.id = i + 1; c.lookup = "lookup" + i;
                ContactsCache.all.add(c);
            }
            ContactsCache.loaded = true;
            showTab.invoke(a, 2);                       // the contacts tab
            for (int k = 0; k < 8; k++) {
                Thread.sleep(150);
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
            }
            lay(a, decor);
            save(a, decor, "calm-03b-contacts");
        } catch (java.lang.reflect.InvocationTargetException t) { System.out.println("CALM FAIL dialer: " + t.getCause()); } catch (Throwable t) { System.out.println("CALM FAIL dialer: " + t); }
    }

    private void about() {
        try { RuntimeEnvironment.setQualifiers(Q); calm();
            ActivityController<AboutActivity> c = Robolectric.buildActivity(AboutActivity.class).setup();
            View decor = c.get().getWindow().getDecorView();
            lay(c.get(), decor);
            // the sparkles are a live animation: in a still they land on the name and make it unreadable
            hideEffects(decor);
            // the tagline types itself out once on open: capture it growing, then let it finish
            for (int i = 0; i < 14; i++) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(40));
                lay(c.get(), decor);
                saveTypingFrame(c.get(), decor, i);
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(900));
            lay(c.get(), decor);
            save(c.get(), decor, "calm-08-about");
            lay(c.get(), decor);
            // twinkle: fixed phases so the still and the gif are reproducible
            File td = new File("/tmp/calm/sparkle-frames");
            td.mkdirs();
            for (int i = 0; i < 16; i++) {
                Sparkles.PHASE = i / 16f;
                lay(c.get(), decor);
                int w2 = c.get().getResources().getDisplayMetrics().widthPixels;
                int h2 = c.get().getResources().getDisplayMetrics().heightPixels;
                Bitmap bmp = Bitmap.createBitmap(w2, h2, Bitmap.Config.ARGB_8888);
                decor.draw(new Canvas(bmp));
                FileOutputStream fos = new FileOutputStream(new File(td, String.format("sp-%02d.png", i)));
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.close();
            }
            Sparkles.PHASE = 0.12f;
            lay(c.get(), decor);
            save(c.get(), decor, "calm-08c-sparkles");
            Sparkles.PHASE = null;
            // store-listing render: a real 1080x1920 frame at xxhdpi, not an upscale
            RuntimeEnvironment.setQualifiers("w360dp-h640dp-xxhdpi");
            calm();
            ActivityController<AboutActivity> c2 = Robolectric.buildActivity(AboutActivity.class).setup();
            View d2 = c2.get().getWindow().getDecorView();
            lay(c2.get(), d2);
            hideEffects(d2);
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1400));
            lay(c2.get(), d2);
            lay(c2.get(), d2);
            save(c2.get(), d2, "about-1080x1920");
        } catch (Throwable t) { System.out.println("SCREEN FAIL about: " + t); }
    }




    private void profile() {
        try { RuntimeEnvironment.setQualifiers(Q); calm();
            Intent i = new Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                    .putExtra("number", "01000000000").putExtra("name", "رقم تجريبي").putExtra("id", -1L).putExtra("photo", "");
            ActivityController<ProfileActivity> c = Robolectric.buildActivity(ProfileActivity.class, i).setup();
            // the profile fills itself in after loading the contact and the history: give it those rounds
            for (int k = 0; k < 6; k++) {
                Thread.sleep(250);
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
                lay(c.get(), c.get().getWindow().getDecorView());
            }
            save(c.get(), c.get().getWindow().getDecorView(), "calm-09-profile");
        } catch (Throwable t) { System.out.println("SCREEN FAIL profile: " + t); }
    }


    private void contactEdit() {
        try { RuntimeEnvironment.setQualifiers(Q); calm();
            Intent i = new Intent(RuntimeEnvironment.getApplication(), ContactEditActivity.class)
                    .putExtra("number", "01000000000").putExtra("name", "").putExtra("id", -1L);
            ActivityController<ContactEditActivity> c = Robolectric.buildActivity(ContactEditActivity.class, i).setup();
            lay(c.get(), c.get().getWindow().getDecorView());
            save(c.get(), c.get().getWindow().getDecorView(), "calm-10-contact-edit");
        } catch (Throwable t) { System.out.println("SCREEN FAIL contactEdit: " + t); }
    }


    private void relations() {
        try { RuntimeEnvironment.setQualifiers(Q); calm();
            ActivityController<RelationsActivity> c = Robolectric.buildActivity(RelationsActivity.class).setup();
            lay(c.get(), c.get().getWindow().getDecorView());
            save(c.get(), c.get().getWindow().getDecorView(), "calm-11-relations");
        } catch (Throwable t) { System.out.println("SCREEN FAIL relations: " + t); }
    }


    private static void hideEffects(View v) {
        if (v instanceof EffectView) { v.setVisibility(View.GONE); return; }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) hideEffects(g.getChildAt(i));
        }
    }

    private void settings() {
        try {
            RuntimeEnvironment.setQualifiers(Q); calm();
            ActivityController<PhoneSettingsActivity> c = Robolectric.buildActivity(PhoneSettingsActivity.class).setup();
            View decor = c.get().getWindow().getDecorView();
            lay(c.get(), decor); save(c.get(), decor, "calm-04-settings");
            View sv = scrollable(decor);
            if (sv != null) {
                float[] spots = {2.2f, 3.0f, 3.8f, 4.6f};
                for (int i = 0; i < spots.length; i++) {
                    sv.scrollTo(0, (int) (sv.getHeight() * spots[i]));
                    lay(c.get(), decor);
                    save(c.get(), decor, "calm-05-scroll" + (i + 1));
                }
            }
        } catch (Throwable t) { System.out.println("CALM FAIL settings: " + t); }
    }

    private void inCall() {
        try {
            RuntimeEnvironment.setQualifiers(Q); calm();
            Call call = mock(Call.class);
            Call.Details d = mock(Call.Details.class);
            when(call.getState()).thenReturn(Call.STATE_ACTIVE);
            when(call.getDetails()).thenReturn(d);
            when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01000000000", null));
            when(d.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 65000L);
            when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
            GlassInCallService.current = call;
            GlassInCallService.calls.clear();
            GlassInCallService.calls.add(call);
            ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
            InCallActivity a = c.get();
            View decor = a.getWindow().getDecorView();
            lay(a, decor); save(a, decor, "calm-06-in-call");
        } catch (Throwable t) { System.out.println("CALM FAIL inCall: " + t); }
    }

    private void incoming() {
        try {
            RuntimeEnvironment.setQualifiers(Q); calm();
            Call call = mock(Call.class);
            Call.Details d = mock(Call.Details.class);
            when(call.getState()).thenReturn(Call.STATE_RINGING);
            when(call.getDetails()).thenReturn(d);
            when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01111111111", null));
            when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
            GlassInCallService.current = call;
            GlassInCallService.calls.clear();
            GlassInCallService.calls.add(call);
            ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
            InCallActivity a = c.get();
            View decor = a.getWindow().getDecorView();
            lay(a, decor); save(a, decor, "calm-07-incoming");
        } catch (Throwable t) { System.out.println("CALM FAIL incoming: " + t); }
    }

    private static View scrollable(View v) {
        if (v instanceof android.widget.ScrollView) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View r = scrollable(g.getChildAt(i)); if (r != null) return r; }
        }
        return null;
    }

    /** The dialpad key shows the digit with a sub-label under it, so match the start of the text. */
    private static void clickKey(View v, String digit) {
        View t = byTextStart(v, digit);
        if (t != null) t.performClick();
    }

    private static View byTextStart(View v, String text) {
        if (v instanceof android.widget.TextView && ((android.widget.TextView) v).getText().toString().startsWith(text)) {
            View p = v;
            while (p.getParent() instanceof View && !(p instanceof android.view.ViewGroup && p.isClickable())) p = (View) p.getParent();
            return p;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byTextStart(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static void click(View v, String text) {
        View t = byText(v, text);
        if (t != null) t.performClick();
    }

    private static View byText(View v, String text) {
        if (v instanceof android.widget.TextView && text.equals(((android.widget.TextView) v).getText().toString())) {
            View p = v;
            while (p.getParent() instanceof View && !(p instanceof android.view.ViewGroup && p.isClickable())) p = (View) p.getParent();
            return p;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }


    /** The one-time consent screen for «رن تاني», drawn over the contact it belongs to. */
    private void consent() {
        try {
            RuntimeEnvironment.setQualifiers(Q); calm();
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().remove("ringConsent").apply();
            android.content.Intent in = new android.content.Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                    .putExtra("number", "01000000000").putExtra("name", "\u0631\u0642\u0645 \u062a\u062c\u0631\u064a\u0628\u064a");
            ActivityController<ProfileActivity> c = Robolectric.buildActivity(ProfileActivity.class, in).setup();
            ProfileActivity a = c.get();
            View decor = a.getWindow().getDecorView();
            lay(a, decor);
            Consent.askRing(a, () -> {}, () -> {});
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            android.app.Dialog d = org.robolectric.shadows.ShadowAlertDialog.getLatestDialog();
            if (d == null) { System.out.println("CALM FAIL consent: no dialog"); return; }
            View dv = d.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            dv.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            dv.layout(0, 0, w, h);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            decor.draw(cv);
            cv.drawColor(0x66000000);
            dv.draw(cv);
            File out = new File("/tmp/calm/calm-12-consent.png");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT calm-12-consent");
        } catch (Throwable t) { System.out.println("CALM FAIL consent: " + t); }
    }


    private static void saveTypingFrame(Activity a, View decor, int i) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/calm/type-frames");
        dir.mkdirs();
        File out = new File(dir, String.format("type-%02d.png", i));
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    private static void saveFrame(Activity a, View decor, int i) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/calm/hero-frames");
        dir.mkdirs();
        File out = new File(dir, String.format("frame-%02d.png", i));
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    private static void lay(Activity a, View decor) {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, dp(a, 24), 0, dp(a, 48)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private static void save(Activity a, View decor, String name) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File out = new File("/tmp/calm/" + name + ".png");
        File parent = out.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }

    private static int dp(Activity a, int v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }
}
