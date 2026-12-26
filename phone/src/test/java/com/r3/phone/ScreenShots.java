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

/** One picture per screen, for the Arabic study. Sizes are a normal 411x891 phone. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class ScreenShots {

    private static final String Q = "w411dp-h891dp-xhdpi";

    /** The study is for Egyptian readers: every screen is drawn in Arabic. */
    private static void arabic() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").apply();
    }

    @Test public void everyScreen() throws Exception {
        dialer();
        settings();
        about();
        profile();
        contactEdit();
        relations();
        inCall();
        incoming();
        overlay();
    }

    private void dialer() {
        try {
            RuntimeEnvironment.setQualifiers(Q); arabic();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            View decor = a.getWindow().getDecorView();
            click(decor, "لوحة الأرقام"); lay(a, decor); save(a, decor, "01-dialer-keypad");
            java.lang.reflect.Method type = DialerActivity.class.getDeclaredMethod("typeKey", String.class);
            type.setAccessible(true);
            for (String d : new String[]{"0", "1", "0", "2", "8", "4", "6", "0", "1", "0"}) type.invoke(a, d);
            lay(a, decor); save(a, decor, "04-dialer-typed");
            click(decor, "الأخيرة"); lay(a, decor); save(a, decor, "02-dialer-recents");
            click(decor, "جهات الاتصال"); lay(a, decor); save(a, decor, "03-dialer-contacts");
        } catch (Throwable t) { System.out.println("SCREEN FAIL dialer: " + t); }
    }

    private void settings() {
        try { RuntimeEnvironment.setQualifiers(Q);
            ActivityController<PhoneSettingsActivity> c = Robolectric.buildActivity(PhoneSettingsActivity.class).setup();
            lay(c.get(), c.get().getWindow().getDecorView());
            save(c.get(), c.get().getWindow().getDecorView(), "05-settings");
            android.view.View sv = scrollable(c.get().getWindow().getDecorView());
            if (sv != null) { sv.scrollTo(0, (int) (sv.getHeight() * 0.95f)); lay(c.get(), c.get().getWindow().getDecorView()); save(c.get(), c.get().getWindow().getDecorView(), "05b-settings-calls"); }
        } catch (Throwable t) { System.out.println("SCREEN FAIL settings: " + t); }
    }

    private void about() {
        try { RuntimeEnvironment.setQualifiers(Q);
            ActivityController<AboutActivity> c = Robolectric.buildActivity(AboutActivity.class).setup();
            View decor = c.get().getWindow().getDecorView();
            lay(c.get(), decor);
            // the sparkles are a live animation: in a still they land on the name and make it unreadable
            hideEffects(decor);
            // let the typed greeting finish so the still shows a whole sentence, not one letter
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1200));
            lay(c.get(), decor);
            save(c.get(), decor, "06-about");
        } catch (Throwable t) { System.out.println("SCREEN FAIL about: " + t); }
    }



    private static void hideEffects(View v) {
        if (v instanceof EffectView) { v.setVisibility(View.GONE); return; }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) hideEffects(g.getChildAt(i));
        }
    }


    private void profile() {
        try { RuntimeEnvironment.setQualifiers(Q);
            Intent i = new Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                    .putExtra("number", "01002846010").putExtra("name", "أبو ركان").putExtra("id", -1L).putExtra("photo", "");
            ActivityController<ProfileActivity> c = Robolectric.buildActivity(ProfileActivity.class, i).setup();
            // the profile fills itself in after loading the contact and the history: give it those rounds
            for (int k = 0; k < 6; k++) {
                Thread.sleep(250);
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
                lay(c.get(), c.get().getWindow().getDecorView());
            }
            save(c.get(), c.get().getWindow().getDecorView(), "07-contact-profile");
        } catch (Throwable t) { System.out.println("SCREEN FAIL profile: " + t); }
    }

    private void contactEdit() {
        try { RuntimeEnvironment.setQualifiers(Q);
            Intent i = new Intent(RuntimeEnvironment.getApplication(), ContactEditActivity.class)
                    .putExtra("number", "01002846010").putExtra("name", "").putExtra("id", -1L);
            ActivityController<ContactEditActivity> c = Robolectric.buildActivity(ContactEditActivity.class, i).setup();
            lay(c.get(), c.get().getWindow().getDecorView());
            save(c.get(), c.get().getWindow().getDecorView(), "08-contact-edit");
        } catch (Throwable t) { System.out.println("SCREEN FAIL contactEdit: " + t); }
    }

    private void relations() {
        try { RuntimeEnvironment.setQualifiers(Q);
            ActivityController<RelationsActivity> c = Robolectric.buildActivity(RelationsActivity.class).setup();
            lay(c.get(), c.get().getWindow().getDecorView());
            save(c.get(), c.get().getWindow().getDecorView(), "09-relations");
        } catch (Throwable t) { System.out.println("SCREEN FAIL relations: " + t); }
    }

    private void inCall() {
        try { RuntimeEnvironment.setQualifiers(Q);
            Call call = mock(Call.class);
            Call.Details d = mock(Call.Details.class);
            when(call.getState()).thenReturn(Call.STATE_ACTIVE);
            when(call.getDetails()).thenReturn(d);
            when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
            when(d.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 65000L);
            when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
            GlassInCallService.current = call;
            GlassInCallService.calls.clear();
            GlassInCallService.calls.add(call);
            ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
            InCallActivity a = c.get();
            View decor = a.getWindow().getDecorView();
            lay(a, decor);
            save(a, decor, "10-in-call-active");
            click(decor, com.r3.common.Loc.t("Keypad")); lay(a, decor); save(a, decor, "11-in-call-keypad");
            click(decor, com.r3.common.Loc.t("Back to call")); lay(a, decor);
            // two calls: one active, one on hold
            Call held = mock(Call.class);
            Call.Details hd = mock(Call.Details.class);
            when(held.getState()).thenReturn(Call.STATE_HOLDING);
            when(held.getDetails()).thenReturn(hd);
            when(hd.getHandle()).thenReturn(Uri.fromParts("tel", "01122334455", null));
            GlassInCallService.calls.add(held);
            if (GlassInCallService.uiRefresh != null) GlassInCallService.uiRefresh.run();
            lay(a, decor);
            save(a, decor, "12-in-call-two-calls");
        } catch (Throwable t) { System.out.println("SCREEN FAIL inCall: " + t); }
    }

    private void incoming() {
        try { RuntimeEnvironment.setQualifiers(Q);
            Call call = mock(Call.class);
            Call.Details d = mock(Call.Details.class);
            when(call.getState()).thenReturn(Call.STATE_RINGING);
            when(call.getDetails()).thenReturn(d);
            when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01015599581", null));
            when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
            GlassInCallService.current = call;
            GlassInCallService.calls.clear();
            GlassInCallService.calls.add(call);
            ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
            InCallActivity a = c.get();
            View decor = a.getWindow().getDecorView();
            lay(a, decor);
            save(a, decor, "13-incoming-call");
        } catch (Throwable t) { System.out.println("SCREEN FAIL incoming: " + t); }
    }


    /**
     * A ringing call with the floating answer buttons on the right: the real incoming-call screen,
     * and the real floating column the app puts over it. The buttons live in their own window over
     * whatever is on screen, so the two are drawn together the way the phone shows them.
     */
    @Test public void incomingThumbRight() throws Exception {
        RuntimeEnvironment.setQualifiers(Q); arabic();
        Call call = mock(Call.class);
        Call.Details d = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_RINGING);
        when(call.getDetails()).thenReturn(d);
        when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01015599581", null));
        when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);
        ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
        InCallActivity a = c.get();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        a.getSharedPreferences("phone", 0).edit().putInt("thumb", 1).apply();
        CallOverlay.showThumb(a, call);
        composite(a, decor, (View) overlayField("thumb"), -1, -1, "16-incoming-thumb-right", false);
    }

    /** The same ringing call, from a number saved as Mohamed Gamil with his picture. */
    @Test public void incomingThumbRightNamed() throws Exception {
        RuntimeEnvironment.setQualifiers(Q); arabic();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CONTACTS);
        FakeContacts.FIRST = new String[]{"Mohamed Gamil", "01015599581",
                "content://com.android.contacts/photo/1?path=/tmp/tour/mohamed.jpg"};
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Call call = mock(Call.class);
        Call.Details d = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_RINGING);
        when(call.getDetails()).thenReturn(d);
        when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01015599581", null));
        when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);
        ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
        InCallActivity a = c.get();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        lay(a, decor);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        a.getSharedPreferences("phone", 0).edit().putInt("thumb", 1).apply();
        CallOverlay.showThumb(a, call);
        composite(a, decor, (View) overlayField("thumb"), -1, -1, "17-incoming-named", false);
    }

    /** The floating UI that shows over other apps: the incoming pop-up card and the floating buttons. */
    private void overlay() {
        try { RuntimeEnvironment.setQualifiers(Q); arabic();
            Call call = mock(Call.class);
            Call.Details d = mock(Call.Details.class);
            when(call.getState()).thenReturn(Call.STATE_RINGING);
            when(call.getDetails()).thenReturn(d);
            when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01015599581", null));
            when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
            GlassInCallService.current = call;
            GlassInCallService.calls.clear();
            GlassInCallService.calls.add(call);
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            View decor = a.getWindow().getDecorView();
            lay(a, decor);
            CallOverlay.showIncoming(a, call);
            composite(a, decor, (View) overlayField("popup"), -1, dp(a, 34), "14-overlay-incoming", true);
            a.getSharedPreferences("phone", 0).edit().putInt("thumb", 1).apply();
            CallOverlay.showThumb(a, call);
            composite(a, decor, (View) overlayField("thumb"), -1, -1, "15-overlay-thumb", false);
        } catch (Throwable t) { System.out.println("SCREEN FAIL overlay: " + t); }
    }

    private static Object overlayField(String n) throws Exception {
        java.lang.reflect.Field f = CallOverlay.class.getDeclaredField(n);
        f.setAccessible(true);
        return f.get(null);
    }

    private static void composite(Activity a, View decor, View v, int x, int y, String name, boolean matchW) throws Exception {
        if (v == null) { System.out.println("SHOT SKIP " + name); return; }
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        decor.draw(cv);
        v.measure(matchW ? View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY)
                        : View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int px = x >= 0 ? x : Math.max(0, w - v.getMeasuredWidth() - dp(a, 6));
        int py = y >= 0 ? y : Math.round(h * 0.52f);
        cv.save(); cv.translate(px, py); v.draw(cv); cv.restore();
        File out = new File("/tmp/study/" + name + ".png");
        File parent = out.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name + " " + v.getMeasuredWidth() + "x" + v.getMeasuredHeight());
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
        File out = new File("/tmp/study/" + name + ".png");
        File parent = out.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }

    private static int dp(Activity a, int v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }
}
