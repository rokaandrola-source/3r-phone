package com.r3.phone;

import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A tap on a recents row opens it: how often you spoke, and the five things you can do. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class RowExpandTest {

    @Test public void aLocalNumberGetsItsCountryCode() {
        assertEquals("a mobile with the leading zero", "201002846010", DialerActivity.intl("01002846010"));
        assertEquals("already international", "201002846010", DialerActivity.intl("+20 100 284 6010"));
        assertEquals("written with 00", "201002846010", DialerActivity.intl("0020 100 284 6010"));
        assertEquals("a foreign number is left alone", "447700900123", DialerActivity.intl("+44 7700 900123"));
        assertEquals("nothing to dial", "", DialerActivity.intl(""));
        assertEquals("spaces and dashes do not reach WhatsApp", "201002846010", DialerActivity.intl("0100-284 6010"));
    }

    @Test public void aTapOpensTheRowAndASecondTapClosesIt() throws Exception {
        calmPage();
        ActivityController<DialerActivity> ctl = openLog();
        DialerActivity a = ctl.get();
        ListView list = recentsList(a);
        BaseAdapter ad = (BaseAdapter) list.getAdapter();
        assertTrue("the fake log has rows", ad.getCount() >= 2);

        int r0 = firstRow(ad), r1 = nextRow(ad, r0);
        assertFalse("rows start closed", hasHistory(ad.getView(r0, null, list)));

        card(ad.getView(r0, null, list)).performClick();
        idle();
        assertTrue("a tap opens the row", hasHistory(ad.getView(r0, null, list)));

        card(ad.getView(r1, null, list)).performClick();
        idle();
        assertFalse("another row closes the first", hasHistory(ad.getView(r0, null, list)));
        assertTrue("and opens itself", hasHistory(ad.getView(r1, null, list)));

        card(ad.getView(r1, null, list)).performClick();
        idle();
        assertFalse("a second tap on the same row closes it", hasHistory(ad.getView(r1, null, list)));
    }

    @Test public void theOpenRowSaysHowOftenAndWhen() throws Exception {
        calmPage();
        ActivityController<DialerActivity> ctl = openLog();
        DialerActivity a = ctl.get();
        ListView list = recentsList(a);
        BaseAdapter ad = (BaseAdapter) list.getAdapter();
        int r0 = firstRow(ad);
        card(ad.getView(r0, null, list)).performClick();
        idle();
        String line = history(ad.getView(r0, null, list));
        System.out.println("HISTORY " + line);
        assertTrue("the count and the last time are both there: " + line, line.contains("\u00b7"));
        assertTrue("it says when we last spoke: " + line, line.contains(com.r3.common.Loc.t("Last time")));
        assertTrue("the five actions are under it", actions(ad.getView(r0, null, list)) >= 5);
    }

    @Test public void theOpenRowOnTheGlassPage() throws Exception {
        for (int theme : new int[]{0, 3}) {
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                    .edit().putString("lang", "ar").putInt("theme", theme).putBoolean(Tour.KEY_DONE, true)
                    .putInt("seenVc", BuildConfig.VERSION_CODE).putString("vip", "").apply();
            Vip.set(RuntimeEnvironment.getApplication(), "01002846010", true);
            ActivityController<DialerActivity> ctl = openLog();
            DialerActivity a = ctl.get();
            ListView list = recentsList(a);
            BaseAdapter ad = (BaseAdapter) list.getAdapter();
            int r0 = firstRow(ad);
            card(ad.getView(r0, null, list)).performClick();
            idle();
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels;
            int h = a.getResources().getDisplayMetrics().heightPixels;
            decor.setBackground(new android.graphics.drawable.ColorDrawable(0xFFAEB4E0));
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            decor.draw(new android.graphics.Canvas(bm));
            java.io.File out = new java.io.File("/tmp/study/9" + (theme == 0 ? 4 : 5) + "-open.png");
            out.getParentFile().mkdirs();
            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT " + out.getAbsolutePath());
            ctl.close();
        }
    }

    private static void calmPage() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().putInt("theme", 3).apply();
    }

    private ActivityController<DialerActivity> openLog() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").apply();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS,
                android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        Robolectric.buildContentProvider(FakeCallLog.class).create("call_log").get();
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        return ctl;
    }

    private static void idle() {
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
    }

    private static ListView recentsList(DialerActivity a) {
        return (ListView) find(a.getWindow().getDecorView());
    }

    private static View find(View v) {
        if (v instanceof ListView && v.getVisibility() == View.VISIBLE
                && ((ListView) v).getAdapter() != null
                && ((ListView) v).getAdapter().getClass().getName().contains("RecAdapter")) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = find(g.getChildAt(i));
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static boolean shown(View v) {
        while (v != null) {
            if (v.getVisibility() != View.VISIBLE) return false;
            android.view.ViewParent p = v.getParent();
            v = p instanceof View ? (View) p : null;
        }
        return true;
    }

    /** The history line is the only text in a row with a middle dot: the subtitle uses a bullet. */
    private static String history(View v) {
        if (v instanceof TextView) {
            String t = ((TextView) v).getText().toString();
            if (t.contains("\u00b7") && shown(v)) return t;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String hit = history(g.getChildAt(i));
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static boolean hasHistory(View v) { return history(v) != null; }

    /** The card inside the swipe wrapper is the view that carries the row's tag and takes the tap. */
    /** The log opens with the heading of its first day, so a row is the first view that is not one. */
    private static int firstRow(BaseAdapter ad) {
        for (int i = 0; i < ad.getCount(); i++) if (ad.getItemViewType(i) == 0) return i;
        return 0;
    }

    private static int nextRow(BaseAdapter ad, int after) {
        for (int i = after + 1; i < ad.getCount(); i++) if (ad.getItemViewType(i) == 0) return i;
        return after;
    }

    private static View card(View v) {
        if (v.getTag() instanceof DialerActivity.Rec) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = card(g.getChildAt(i));
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static int actions(View v) {
        int n = 0;
        if (v instanceof TextView) {
            String t = ((TextView) v).getText().toString();
            if (shown(v) && (t.equals(com.r3.common.Loc.t("Open profile")) || t.equals(com.r3.common.Loc.t("Share"))
                    || t.equals(com.r3.common.Loc.t("Copy number")) || t.equals(com.r3.common.Loc.t("Call"))
                    || t.equals(com.r3.common.Loc.t("WhatsApp")))) n++;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += actions(g.getChildAt(i));
        }
        return n;
    }
}
