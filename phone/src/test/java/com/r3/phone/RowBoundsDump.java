package com.r3.phone;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Prints the real bounds of one VIP row and of everything drawn inside it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RowBoundsDump {

    @Test public void dump() throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", "en").putInt("theme", 0).putInt("accent", 0).putInt("wall", 0)
                .putString("vip", "01002846010").putBoolean(Tour.KEY_DONE, true)
                .putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "en");
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE);
        com.r3.common.G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        FakeContacts.LIST = new String[][]{{"Abu Rakan El Sheikh Mohamed", "01002846010"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLog.class).create("call_log").get();
        org.robolectric.android.controller.ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 10; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        ListView lv = findList(decor);
        if (lv == null) { System.out.println("DUMP no list"); return; }
        for (int i = 0; i < Math.min(3, lv.getChildCount()); i++) {
            System.out.println("DUMP item " + i + " ----");
            walk(lv.getChildAt(i), 0);
        }
        c.close();
    }

    private static ListView findList(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { ListView r = findList(g.getChildAt(i)); if (r != null) return r; }
        }
        return null;
    }

    private static void walk(View v, int depth) {
        String pad = "DUMP " + "  ".repeat(depth);
        String tag = v.getTag() == null ? "" : " tag=" + v.getTag();
        String bg = v.getBackground() == null ? "no-bg" : v.getBackground().getClass().getSimpleName() + " bgBounds=" + v.getBackground().getBounds().toShortString();
        System.out.println(pad + v.getClass().getSimpleName() + " top=" + v.getTop() + " bottom=" + v.getBottom()
                + " vis=" + v.getVisibility() + tag + " " + bg);
        if (v instanceof ViewGroup && depth < 3) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), depth + 1);
        }
    }
}
