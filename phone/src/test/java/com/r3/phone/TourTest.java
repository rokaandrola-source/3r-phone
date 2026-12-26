package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The first-run tour: every step translated, Next moving through the list, Skip and Done ending it,
 * and the overlay drawn over the app's real screens.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class TourTest {

    private void prefs(String lang) {
        RuntimeEnvironment.setQualifiers(("ar".equals(lang) || "arz".equals(lang))
                ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", 3).putInt("accent", 6).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, false).putInt(Tour.KEY_STEP, 0).apply();
    }

    /** A made-up call log and contact list, so the recents screen has a row to point at. */
    private void callLog() {
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.READ_CONTACTS,
                        android.Manifest.permission.READ_PHONE_STATE);
        Robolectric.buildContentProvider(WalkCallLog.class).create("call_log").get();
        Robolectric.buildContentProvider(WalkContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
    }

    private void at(int step) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putBoolean(Tour.KEY_DONE, false).putInt(Tour.KEY_STEP, step).apply();
    }

    private int indexOf(String title) {
        for (int i = 0; i < Tour.STEPS.size(); i++) if (Tour.STEPS.get(i).title.equals(title)) return i;
        throw new AssertionError("no step " + title);
    }

    // ---------------- translations ----------------

    @Test public void everyStepSpeaksAllThreeLanguages() {
        java.util.List<String> titles = new java.util.ArrayList<>();
        java.util.List<String> bodies = new java.util.ArrayList<>();
        for (Tour.Step st : Tour.STEPS) {
            titles.add(st.title);
            for (String pt : st.points) bodies.add(pt);
        }
        for (String lang : new String[]{"ar", "arz"}) {
            prefs(lang);
            Loc.setMode(RuntimeEnvironment.getApplication(), lang);
            for (String s : titles) assertFalse("missing " + lang + " title: " + s, Loc.t(s).equals(s));
            for (String s : bodies) assertFalse("missing " + lang + " point: " + s, Loc.t(s).equals(s));
            for (String s : new String[]{"Skip", "Next", "Back", "Done", "Step", "of",
                    "Merging two calls", "Moving between two calls", "Hold", "A new call during a call",
                    "Notes and a message during a call", "Auto redial"})
                assertFalse("missing " + lang + ": " + s, Loc.t(s).equals(s));
        }
    }

    /** One total for the whole tour: the screens and the pictures are counted together. */
    @Test public void theCounterHasOneTotal() {
        assertEquals(Tour.total(), Tour.STEPS.size() + TourPicturesActivity.CARDS.length);
        assertEquals(6, Tour.PICTURE_COUNT);
    }

    // ---------------- behaviour ----------------

    @Test public void nextWalksTheStepsAndDoneEndsIt() {
        prefs("ar");
        Tour.start(RuntimeEnvironment.getApplication());
        assertEquals(0, Tour.step(RuntimeEnvironment.getApplication()));
        // step 0 belongs to the home screen
        assertEquals(Tour.HOME, Tour.STEPS.get(0).screen);
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        View overlay = a.getWindow().getDecorView().findViewWithTag("tour:overlay");
        assertNotNull("the tour shows on the home screen", overlay);
        View next = overlay.findViewWithTag("tour:next");
        assertNotNull(next);
        next.performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals("Next moves one step", 1, Tour.step(RuntimeEnvironment.getApplication()));
        assertNotNull("the next card is shown on the same screen",
                a.getWindow().getDecorView().findViewWithTag("tour:overlay"));
        // skipping ends it for good
        View skip = a.getWindow().getDecorView().findViewWithTag("tour:skip");
        assertNotNull(skip);
        skip.performClick();
        assertTrue(Tour.done(RuntimeEnvironment.getApplication()));
        assertNull("the overlay goes away", a.getWindow().getDecorView().findViewWithTag("tour:overlay"));
    }

    @Test public void aScreenOnlyShowsItsOwnStep() {
        prefs("ar");
        at(indexOf("The look"));                       // a settings step
        Activity home = Robolectric.buildActivity(DialerActivity.class).setup().get();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertNull("the home screen does not show a settings step",
                home.getWindow().getDecorView().findViewWithTag("tour:overlay"));
        Activity settings = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        View overlay = settings.getWindow().getDecorView().findViewWithTag("tour:overlay");
        assertNotNull("the settings screen shows it", overlay);
        assertNotNull("the row it explains is lit", ((Tour.Overlay) overlay).litForTest());
    }

    // ---------------- renders ----------------

    @Test public void renderWelcome() throws Exception {
        prefs("ar");
        shot("tour-1-welcome", Robolectric.buildActivity(DialerActivity.class).setup().get());
    }

    @Test public void renderKeypad() throws Exception {
        prefs("ar");
        at(indexOf("Type a name, not just a number"));
        shot("tour-2-keypad", Robolectric.buildActivity(DialerActivity.class).setup().get());
    }

    @Test public void renderRecents() throws Exception {
        prefs("ar");
        at(indexOf("Which SIM made the call"));
        shot("tour-3-recents", Robolectric.buildActivity(DialerActivity.class).setup().get());
    }

    /** Steps 7 to 15, one render each: every one on its own section, lit above the card. */
    @Test public void renderStep7() throws Exception {
        prefs("ar");
        at(6);
        shot("tour-s7", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
    }

    @Test public void renderStep8() throws Exception {
        prefs("ar");
        at(7);
        shot("tour-s8", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
    }

    @Test public void renderStep9() throws Exception {
        prefs("ar");
        at(8);
        shot("tour-s9", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
    }

    @Test public void renderStep10() throws Exception {
        prefs("ar");
        at(9);
        shot("tour-s10", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
    }

    @Test public void renderStep11() throws Exception {
        prefs("ar");
        at(10);
        shot("tour-s11", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
    }

    @Test public void renderStep12() throws Exception {
        prefs("ar");
        at(11);
        shot("tour-s12", Robolectric.buildActivity(RelationsActivity.class).setup().get());
    }

    @Test public void renderStep13() throws Exception {
        prefs("ar");
        at(12);
        shot("tour-s13", Robolectric.buildActivity(CallScreenActivity.class).setup().get());
    }

    @Test public void renderStep14() throws Exception {
        prefs("ar");
        at(13);
        shot("tour-s14", Robolectric.buildActivity(SupportersActivity.class).setup().get());
    }

    @Test public void renderStep15() throws Exception {
        prefs("ar");
        at(14);
        shot("tour-s15", Robolectric.buildActivity(FeedbackActivity.class).setup().get());
    }

    /** The three steps the counter has to agree on: the first, the sixth, and the last. */
    @Test public void renderCounterThree() throws Exception {
        prefs("ar");
        at(0);
        shot("tour-count-1", Robolectric.buildActivity(DialerActivity.class).setup().get());
        at(5);
        shot("tour-count-6", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
        at(Tour.STEPS.size() - 1);
        Activity last = Robolectric.buildActivity(TourPicturesActivity.class).setup().get();
        ((TourPicturesActivity) last).goTo(TourPicturesActivity.CARDS.length - 1);
        shot("tour-count-51", last);
    }

    /** The new appearance steps: the theme row, the text size, the blur slider. */
    @Test public void renderAppearance() throws Exception {
        prefs("ar");
        at(indexOf("Theme"));
        shot("tour-theme", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
        at(indexOf("Background blur"));
        shot("tour-blur", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
    }

    @Test public void renderSettings() throws Exception {
        prefs("ar");
        at(indexOf("Hide the numbers"));
        shot("tour-4-hide-numbers", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
        at(indexOf("The floating bubble"));
        shot("tour-5-bubble", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
        prefs("arz");
        at(indexOf("Hide the numbers"));
        shot("tour-masri-hide", Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get());
    }

    /** The swipe step, on a real recents row. */
    @Test public void renderSwipe() throws Exception {
        prefs("ar");
        callLog();
        at(indexOf("Swipe a call in the list"));
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        for (int i = 0; i < 6; i++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        shot("tour-swipe", a);
    }

    /** The same card in English: Arabic first, then the English under it. */
    @Test public void renderEnglishBilingual() throws Exception {
        prefs("en");
        at(indexOf("Swipe a call in the list"));
        shot("tour-en-bilingual", Robolectric.buildActivity(DialerActivity.class).setup().get());
    }

    /** The picture cards in every theme: the text must read on all four. */
    @Test public void renderPicturesFourThemes() throws Exception {
        for (int theme : new int[]{0, 1, 2, 3}) {
            prefs("ar");
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().putInt("theme", theme).apply();
            at(indexOf("What a real call adds"));
            shot("tour-pic-theme-" + theme, Robolectric.buildActivity(TourPicturesActivity.class).setup().get());
        }
    }

    @Test public void renderRest() throws Exception {
        prefs("ar");
        at(indexOf("The call screen, your way"));
        shot("tour-6-call-screen", Robolectric.buildActivity(CallScreenActivity.class).setup().get());
        at(indexOf("Suggestion or complaint, step by step"));
        shot("tour-7-feedback", Robolectric.buildActivity(FeedbackActivity.class).setup().get());
        at(indexOf("What a real call adds"));
        shot("tour-8-pictures", Robolectric.buildActivity(TourPicturesActivity.class).setup().get());
        prefs("en");
        at(indexOf("Type a name, not just a number"));
        shot("tour-en-keypad", Robolectric.buildActivity(DialerActivity.class).setup().get());
    }

    private void shot(String name, Activity a) throws Exception {
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        // Real frames: the tour pads the page and scrolls on one pass and settles on the next.
        for (int pass = 0; pass < 4; pass++) {
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        // A stand-in phone wallpaper: the glass theme is translucent over it, the other themes cover it.
        android.graphics.Paint wp = new android.graphics.Paint();
        wp.setShader(new android.graphics.LinearGradient(0, 0, w, h,
                new int[]{0xFF2B4C7E, 0xFF7EA69B, 0xFFD9AE4A}, null, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, wp);
        decor.draw(c);
        File out = new File("/tmp/tour/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
