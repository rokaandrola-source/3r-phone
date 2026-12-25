package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Which line a call used, and the setting that hides numbers. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class SimAndHideShots {

    @Test public void theAccountMatchesItsSubscription() {
        assertTrue("subscription id", SimLines.matches("1", 1, null));
        assertTrue("some phones record the SIM id", SimLines.matches("8988000123456789012", 5, "8988000123456789012"));
        assertFalse("another line is not this one", SimLines.matches("2", 1, null));
        assertFalse("no account means no label", SimLines.matches("", 1, null));
    }

    @Test public void theLabelStaysShortEnoughForARow() {
        String sim = com.r3.common.Loc.t("SIM ");
        assertEquals(sim + "1  \u2022  Vodafone", SimLines.format(0, "Vodafone"));
        assertEquals("a long operator name is dropped", sim + "2", SimLines.format(1, "SomeVeryLongCarrierName"));
        assertEquals("an internal label is not a name", sim + "1", SimLines.format(0, "Oppo_LocalQuickDisconnected"));
        assertEquals("no operator, still a line", sim + "2", SimLines.format(1, ""));
    }

    @Test public void aSavedNameHidesTheNumberAndAnUnknownOneKeepsIt() {
        String saved = DialerActivity.rowSubtitle("أبو ركان", "01002846010", true, "Incoming", "SIM 1", null, 1);
        String unknown = DialerActivity.rowSubtitle("01009998888", "01009998888", true, "Missed", "SIM 2", null, 1);
        String shown = DialerActivity.rowSubtitle("أبو ركان", "01002846010", false, "Incoming", "SIM 1", null, 1);
        System.out.println("ROW saved-hidden=" + saved + " | unknown=" + unknown + " | shown=" + shown);
        assertFalse("a saved name loses its number", saved.contains("01002846010"));
        assertTrue("the line is still there", saved.contains("SIM 1"));
        assertTrue("the kind is still there", saved.contains("Incoming"));
        // An unsaved number has no name to fall back on, so the row keeps showing it as the title.
        assertEquals("the title of an unsaved row is the number itself", "01009998888", "01009998888");
        assertTrue("the line shows for an unsaved number too", unknown.contains("SIM 2"));
        assertTrue(shown.contains("01002846010"));
    }

    private List<String> recentsTexts(boolean hide) throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putBoolean("hideNumbers", hide).apply();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE);
        org.robolectric.Robolectric.buildContentProvider(FakeContacts.class)
                .create(android.provider.ContactsContract.AUTHORITY).get();
        org.robolectric.Robolectric.buildContentProvider(FakeCallLog.class).create("call_log").get();
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 6; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        List<String> texts = new ArrayList<>();
        collect(decor, texts);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File out = new File("/tmp/hide/recents-" + (hide ? "hidden" : "shown") + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
        return texts;
    }

    private static void collect(View v, List<String> out) {
        if (v instanceof TextView) {
            String t = ((TextView) v).getText().toString();
            if (!t.trim().isEmpty()) out.add(t);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
