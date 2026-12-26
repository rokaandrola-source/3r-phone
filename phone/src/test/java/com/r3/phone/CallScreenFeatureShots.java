package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.telecom.Call;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.TextView;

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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The call-screen customiser, drawn by its real activities: the page itself, and the real call screen
 * with two, four, six and eight buttons, the frame off, the number hidden and the photo moved.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class CallScreenFeatureShots {

    private static final String ALL = "mute,speaker,keypad,hold,merge,addcall,notes,bt";
    private static final String SIX = "mute,speaker,keypad,hold,notes,bt";
    private static final String FOUR = "mute,speaker,keypad,hold";
    private static final String TWO = "mute,hold";
    private static final String NUMBER = "01000000000";

    private void prefs(String lang, String order, String off, boolean boxes, boolean hide, float fx, float fy) {
        RuntimeEnvironment.setQualifiers(("ar".equals(lang) || "arz".equals(lang))
                ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", 3).putInt("accent", 6).putInt("wall", 0)
                .putString("inCallBtns", order).putString("inCallBtnOff", off)
                .putBoolean("inCallBoxes", boxes).putBoolean("hideNumbers", hide)
                .putFloat("photoFx", fx).putFloat("photoFy", fy).apply();
    }

    private void contacts() {
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE);
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
    }

    // ---------------- the real call screen ----------------

    private void call(String name, boolean waitForContacts) throws Exception {
        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", NUMBER, null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 42000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);

        ActivityController<InCallActivity> ctl = Robolectric.buildActivity(InCallActivity.class).setup();
        Activity a = ctl.get();
        if (waitForContacts) {
            for (int i = 0; i < 6; i++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(),
                        android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        save(decor, name, w, h, T.opaquePage(a));
    }

    @Test public void callTwo() throws Exception { prefs("ar", ALL, "keypad,merge,addcall,notes,bt,speaker", true, false, 0f, 0f); call("call-2-buttons", false); }
    @Test public void callFour() throws Exception { prefs("ar", ALL, "merge,addcall,notes,bt", true, false, 0f, 0f); call("call-4-buttons", false); }
    @Test public void callSix() throws Exception { prefs("ar", SIX, "", true, false, 0f, 0f); call("call-6-buttons", false); }
    @Test public void callEight() throws Exception { prefs("ar", ALL, "", true, false, 0f, 0f); call("call-8-buttons", false); }
    @Test public void callNoFrame() throws Exception { prefs("ar", ALL, "", false, false, 0f, 0f); call("call-no-frame", false); }
    @Test public void callNumberHidden() throws Exception { prefs("ar", ALL, "", true, true, 0f, 0f); contacts(); call("call-number-hidden", true); }
    @Test public void callNumberShown() throws Exception { prefs("ar", ALL, "", true, false, 0f, 0f); contacts(); call("call-number-shown", true); }
    @Test public void callPhotoTopStart() throws Exception { prefs("ar", ALL, "", true, false, 1f, -1f); contacts(); call("call-photo-top-end", true); }
    @Test public void callPhotoMidStart() throws Exception { prefs("ar", ALL, "", true, false, -1f, 0f); contacts(); call("call-photo-mid-start", true); }
    @Test public void callPhotoBottomStart() throws Exception { prefs("ar", ALL, "", true, false, -1f, 1f); contacts(); call("call-photo-bottom-start", true); }
    @Test public void callPhotoOffCentre() throws Exception { prefs("ar", ALL, "", true, false, 0.45f, -0.6f); contacts(); call("call-photo-off-centre", true); }

    // ---------------- the page ----------------

    @Test public void pageDefault() throws Exception { prefs("ar", ALL, "", true, false, 0f, 0f); page("page-ar-default", false, false); }
    @Test public void pageExpanded() throws Exception { prefs("ar", ALL, "", true, false, 0f, 0f); page("page-ar-expanded", true, true); }
    @Test public void pageEnglish() throws Exception { prefs("en", ALL, "", true, false, 0f, 0f); page("page-en", true, true); }
    @Test public void pageFusha() throws Exception { prefs("ar", ALL, "", true, false, 0f, 0f); page("page-fusha", false, true); }
    @Test public void pageMasri() throws Exception { prefs("arz", ALL, "", true, false, 0f, 0f); page("page-masri", false, true); }
    @Test public void pageNumbersHidden() throws Exception { prefs("ar", SIX, "merge,addcall", true, true, 0f, 0f); page("page-ar-numbers-hidden", false, true); }
    @Test public void pageNoFrame() throws Exception { prefs("ar", FOUR, "", false, false, 0f, 0f); page("page-ar-no-frame", false, true); }

    /** Tapping the row is what a person does; this proves the tap opens the list. */
    @Test public void tappingEditButtonsOpensTheList() throws Exception {
        prefs("ar", ALL, "", true, false, 0f, 0f);
        ActivityController<CallScreenActivity> ctl = Robolectric.buildActivity(CallScreenActivity.class).setup();
        CallScreenActivity a = ctl.get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        decor.layout(0, 0, w, decor.getMeasuredHeight());
        View entry = byText(decor, com.r3.common.Loc.t("Edit buttons"));
        assertTrue("the row is on the page", entry != null);
        View clickable = entry;
        while (clickable != null && !clickable.hasOnClickListeners()) clickable = (View) clickable.getParent();
        clickable.performClick();
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        decor.layout(0, 0, w, decor.getMeasuredHeight());
        for (String id : CallDeck.IDS) assertTrue("row " + id, byText(decor, CallDeck.label(id)) != null);
        assertTrue(byText(decor, com.r3.common.Loc.t("Fixed")) != null);
    }

    private void page(String name, boolean expand, boolean fullHeight) throws Exception {
        ActivityController<CallScreenActivity> ctl = Robolectric.buildActivity(CallScreenActivity.class).setup();
        CallScreenActivity a = ctl.get();
        if (expand) a.expand();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(),
                        android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        int spec = fullHeight ? 0 : h;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                fullHeight ? View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                        : View.MeasureSpec.makeMeasureSpec(spec, View.MeasureSpec.EXACTLY));
        int height = fullHeight ? Math.max(decor.getMeasuredHeight(), h) : h;
        decor.layout(0, 0, w, height);
        save(decor, name, w, height, T.opaquePage(a));
    }

    /** The whole page, not only the part that fits: the scroll is measured open so nothing is cut. */
    @Test public void pageFullHeight() throws Exception {
        prefs("ar", ALL, "", true, false, 0f, 0f);
        ActivityController<CallScreenActivity> ctl = Robolectric.buildActivity(CallScreenActivity.class).setup();
        Activity a = ctl.get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(decor.getMeasuredHeight(), G.dp(a, 400));
        decor.layout(0, 0, w, h);
        save(decor, "page-ar-full", w, h, T.opaquePage(a));
    }

    // ---------------- the order really moves ----------------

    @Test public void reorderMovesTheButton() throws Exception {
        prefs("ar", ALL, "", true, false, 0f, 0f);
        CallScreenActivity a = Robolectric.buildActivity(CallScreenActivity.class).setup().get();
        assertEquals(ALL, a.orderCsv());
        a.move("notes", 0);
        assertEquals("notes,mute,speaker,keypad,hold,merge,addcall,bt", a.orderCsv());
        a.move("mute", 7);
        assertEquals("notes,speaker,keypad,hold,merge,addcall,bt,mute", a.orderCsv());
        // nothing is written until Save
        assertEquals(ALL, RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .getString("inCallBtns", ALL));
        // a hidden button leaves the deck but keeps its place in the list
        assertTrue(CallDeck.shown(RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)).contains("mute"));
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("inCallBtnOff", "merge").apply();
        assertFalse(CallDeck.shown(RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)).contains("merge"));
        assertEquals(7, CallDeck.shown(RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)).size());
    }

    /** Every setting on the page reaches the preferences the call screen reads, on Save. */
    @Test public void saveWritesEverySetting() throws Exception {
        prefs("ar", ALL, "", true, false, 0f, 0f);
        ActivityController<CallScreenActivity> ctl = Robolectric.buildActivity(CallScreenActivity.class).setup();
        CallScreenActivity a = ctl.get();
        a.expand();
        a.move("notes", 0);
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        decor.layout(0, 0, w, decor.getMeasuredHeight());
        // switch Merge off
        View row = byTag(decor, "btn:merge");
        assertTrue("the Merge row is on the page", row != null);
        ((ViewGroup) row).getChildAt(2).performClick();
        decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        decor.layout(0, 0, w, decor.getMeasuredHeight());
        View save = byText(decor, com.r3.common.Loc.t("Save"));
        View clickable = save;
        while (clickable != null && !clickable.hasOnClickListeners()) clickable = (View) clickable.getParent();
        clickable.performClick();

        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        assertEquals("notes,mute,speaker,keypad,hold,merge,addcall,bt", sp.getString("inCallBtns", ""));
        assertEquals("merge", sp.getString("inCallBtnOff", ""));
        assertTrue(sp.getBoolean("inCallBoxes", false));
        assertFalse(sp.getBoolean("hideNumbers", true));
        assertEquals(0f, sp.getFloat("photoFx", 9f), 0.001f);
        assertEquals(0f, sp.getFloat("photoFy", 9f), 0.001f);
    }

    private static View byTag(View v, String tag) {
        if (tag.equals(String.valueOf(v.getTag()))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byTag(g.getChildAt(i), tag);
                if (r != null) return r;
            }
        }
        return null;
    }

    // ---------------- helpers ----------------

    private static View byText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static void save(View v, String name, int w, int h, int bg) throws Exception {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(bg);
        v.draw(c);
        File out = new File("/tmp/feature/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath() + " " + w + "x" + h);
    }
}
