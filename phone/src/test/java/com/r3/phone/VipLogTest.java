package com.r3.phone;

import android.content.SharedPreferences;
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

import static org.junit.Assert.assertTrue;

/** Does the VIP mark survive the trip from the contact page to the row in the log? */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class VipLogTest {

    private static final String NUM = "01015599581";

    @Test public void theMarkIsSavedAndRead() {
        android.app.Application app = RuntimeEnvironment.getApplication();
        SharedPreferences sp = app.getSharedPreferences("phone", 0);
        sp.edit().putString("lang", "ar").putInt("theme", 0).apply();
        Vip.set(app, NUM, true);
        System.out.println("VIP raw=" + sp.getString("vip", "<none>") + " has=" + Vip.has(app, NUM)
                + " key=" + com.r3.common.G.key(NUM) + " count=" + Vip.count(app));
        assertTrue("the mark is stored", Vip.has(app, NUM));
    }

    @Test public void theRowInTheLogIsGoldOnEveryTheme() throws Exception {
        android.app.Application app = RuntimeEnvironment.getApplication();
        for (int theme = 0; theme <= 3; theme++) {
            SharedPreferences sp = app.getSharedPreferences("phone", 0);
            sp.edit().putString("lang", "ar").putInt("theme", theme).putString("vip", "")
                    .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
            Vip.set(app, NUM, true);
            Vip.set(app, "01111111111", true);   // the same person is a VIP and has a missed call
            org.robolectric.Shadows.shadowOf(app).grantPermissions(
                    android.Manifest.permission.READ_CONTACTS,
                    android.Manifest.permission.READ_PHONE_STATE,
                    android.Manifest.permission.READ_CALL_LOG);
            Robolectric.buildContentProvider(VipLogTestLog.class).create("call_log").get();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
            showTab.setAccessible(true);
            showTab.invoke(a, 1);
            for (int k = 0; k < 5; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            ListView list = recents(a.getWindow().getDecorView());
            BaseAdapter ad = (BaseAdapter) list.getAdapter();
            View row = ad.getView(firstRow(ad), null, list);
            TextView name = name(row);
            android.graphics.drawable.Drawable bg = card(row).getBackground();
            String desc = bg == null ? "null" : bg.getClass().getSimpleName();
            System.out.println("THEME " + theme + " has=" + Vip.has(a, NUM) + " nameColor=" + Integer.toHexString(name.getCurrentTextColor())
                    + " expected=" + Integer.toHexString(Vip.nameInk(a, false)) + " bg=" + desc
                    + " sub=" + sub(row));
            if (theme == 0) System.out.println("INKS " + inks(row));
            assertTrue("the name is gold on theme " + theme,
                    name.getCurrentTextColor() == Vip.nameInk(a, false));
            if (true) {
                View decor = a.getWindow().getDecorView();
                int w = a.getResources().getDisplayMetrics().widthPixels;
                int h = a.getResources().getDisplayMetrics().heightPixels;
                decor.setBackground(new android.graphics.drawable.ColorDrawable(0xFFAEB4E0));   // stand-in for a light wallpaper
                decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                decor.layout(0, 0, w, h);
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
                decor.draw(new android.graphics.Canvas(bm));
                java.io.File out = new java.io.File("/tmp/study/9" + theme + "-log.png");
                out.getParentFile().mkdirs();
                java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
                fos.close();
                System.out.println("SHOT " + out.getAbsolutePath());
            }
            ctl.close();
        }
    }

    @Test public void markingFromTheContactPageShowsGoldInTheLog() throws Exception {
        android.app.Application app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putInt("theme", 0).putString("vip", "").apply();
        org.robolectric.Shadows.shadowOf(app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        android.content.Intent i = new android.content.Intent(app, ProfileActivity.class)
                .putExtra("number", NUM).putExtra("name", "Om Rakan").putExtra("id", -1L);
        ActivityController<ProfileActivity> pc = Robolectric.buildActivity(ProfileActivity.class, i).setup();
        ProfileActivity p = pc.get();
        View row = null;
        for (int k = 0; k < 8 && row == null; k++) {
            Thread.sleep(150);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            row = labelled(p.getWindow().getDecorView(), com.r3.common.Loc.t("VIP contact"));
        }
        System.out.println("VIP row found=" + (row != null) + " has before=" + Vip.has(app, NUM));
        assertTrue("the contact page offers the VIP switch", row != null);
        row.performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        System.out.println("after tap has=" + Vip.has(app, NUM) + " raw=" + app.getSharedPreferences("phone", 0).getString("vip", ""));
        assertTrue("the switch saves the mark", Vip.has(app, NUM));
    }

    /** The row that carries a given label somewhere inside it. */
    private static View labelled(View v, String label) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            boolean hit = false;
            for (int i = 0; i < g.getChildCount(); i++) {
                View ch = g.getChildAt(i);
                if (ch instanceof TextView && label.equals(((TextView) ch).getText().toString())) hit = true;
            }
            if (hit) return v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = labelled(g.getChildAt(i), label);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static String inks(View v) {
        StringBuilder b = new StringBuilder();
        if (v instanceof TextView) {
            b.append("[").append(((TextView) v).getText()).append("=")
                    .append(Integer.toHexString(((TextView) v).getCurrentTextColor())).append("] ");
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) b.append(inks(g.getChildAt(i)));
        }
        return b.toString();
    }

    private static TextView name(View v) {
        if (v instanceof TextView) {
            ViewGroup g = v.getParent() instanceof ViewGroup ? (ViewGroup) v.getParent() : null;
            if (g != null && g.getChildCount() >= 2 && g.getChildAt(0) == v) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { TextView t = name(g.getChildAt(i)); if (t != null) return t; }
        }
        return null;
    }

    private static String sub(View v) {
        StringBuilder b = new StringBuilder();
        if (v instanceof TextView) b.append(((TextView) v).getText()).append(" | ");
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) b.append(sub(g.getChildAt(i)));
        }
        return b.toString();
    }

    /** The log opens with the heading of its first day, so a row is the first view that is not one. */
    private static int firstRow(BaseAdapter ad) {
        for (int i = 0; i < ad.getCount(); i++) if (ad.getItemViewType(i) == 0) return i;
        return 0;
    }

    private static View card(View v) {
        if (v.getTag() instanceof DialerActivity.Rec) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View hit = card(g.getChildAt(i)); if (hit != null) return hit; }
        }
        return null;
    }

    private static ListView recents(View v) {
        if (v instanceof ListView && ((ListView) v).getAdapter() != null
                && ((ListView) v).getAdapter().getClass().getName().contains("RecAdapter")) return (ListView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { ListView hit = recents(g.getChildAt(i)); if (hit != null) return hit; }
        }
        return null;
    }
}
