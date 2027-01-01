package com.r3.phone;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** A thumb that lands beside the tabs does not reach the row underneath them. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class BarTouchTest {

    @Test public void theBandBesideTheTabsTakesTheTouch() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en").putInt("theme", 0).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        new File(app.getFilesDir(), "wall.jpg").delete();
        app.getSharedPreferences("p", 0).edit().putInt("wall", 0).apply();
        com.r3.common.G.invalidateWall();
        com.r3.common.Loc.setMode(app, "en");
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.WRITE_CONTACTS,
                android.Manifest.permission.CALL_PHONE);
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}};
        FakeContacts.FIRST = null;
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        layout(a);

        View dock = findTag(a.getWindow().getDecorView(), "bar:dock");
        assertNotNull("there is no bar band to catch the touch", dock);
        assertTrue("the band does not take touches", dock.isClickable());

        ListView list = findList(a.getWindow().getDecorView());
        assertNotNull(list);
        assertTrue("the list still runs under the bar: padding " + list.getPaddingBottom()
                        + " for a bar of " + dock.getHeight(),
                list.getPaddingBottom() >= dock.getHeight());

        System.out.println("BAR dockPx=" + dock.getHeight() + " listPadPx=" + list.getPaddingBottom()
                + " dockDp=" + (dock.getHeight() / a.getResources().getDisplayMetrics().density)
                + " listPadDp=" + (list.getPaddingBottom() / a.getResources().getDisplayMetrics().density));
        // Whatever the app asked for while starting up (a permission, say) is not this tap's doing.
        while (org.robolectric.Shadows.shadowOf(a).getNextStartedActivity() != null) { }
        // A tap in the clear space at the very left of the band, beside the pill.
        int[] loc = new int[2];
        dock.getLocationOnScreen(loc);
        float x = loc[0] + 3;
        float y = loc[1] + dock.getHeight() / 2f;
        long now = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(now, now + 40, MotionEvent.ACTION_UP, x, y, 0);
        a.getWindow().getDecorView().dispatchTouchEvent(down);
        a.getWindow().getDecorView().dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        assertNull("a tap beside the tabs started something", org.robolectric.Shadows.shadowOf(a).getNextStartedActivity());
    }

    private View findTag(View v, String tag) {
        if (tag.equals(v.getTag())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findTag(g.getChildAt(i), tag);
                if (r != null) return r;
            }
        }
        return null;
    }

    private ListView findList(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView r = findList(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private void layout(Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, com.r3.common.G.dp(a, 24), 0, com.r3.common.G.dp(a, 48))).build();
            decor.dispatchApplyWindowInsets(ins);
        }
        for (int i = 0; i < 2; i++) {
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
        }
    }
}
