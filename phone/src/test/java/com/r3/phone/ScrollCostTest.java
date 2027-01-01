package com.r3.phone;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ListAdapter;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;

/** What one row costs while the log is being dragged: the work that shows up as a stopped frame. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class ScrollCostTest {

    private static final int ROWS = 300;

    @Test public void perRow() throws Exception {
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
                android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.WRITE_CONTACTS);

        String[][] people = new String[ROWS][];
        for (int i = 0; i < ROWS; i++) people[i] = new String[]{"Person " + i, "0100" + String.format("%06d", i)};
        FakeContacts.LIST = people;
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

        ListView list = find(a.getWindow().getDecorView());
        if (list == null) { System.out.println("SCROLL no list"); return; }
        ListAdapter ad = list.getAdapter();
        int n = Math.min(60, ad.getCount());
        int w = a.getResources().getDisplayMetrics().widthPixels;
        // A scroll reuses the row views it already has: that is the work that can stop a frame.
        View recycle = null;
        for (int i = 0; i < ad.getCount() && recycle == null; i++) {
            View v = ad.getView(i, null, list);
            if (!(v instanceof android.widget.TextView)) recycle = v;   // a call row, not a day heading
        }
        long[] bind = new long[n];
        int used = 0;
        for (int i = 0; i < n; i++) {
            long t0 = System.nanoTime();
            View row = ad.getView(i, recycle, list);
            if (row instanceof android.widget.TextView) continue;   // a day heading: not a call row
            row.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            row.layout(0, 0, row.getMeasuredWidth(), row.getMeasuredHeight());
            bind[used++] = (System.nanoTime() - t0) / 1_000_000L;
        }
        n = Math.max(1, used);
        long sum = 0, max = 0;
        int over16 = 0, over8 = 0;
        for (long c : bind) { sum += c; max = Math.max(max, c); if (c > 16) over16++; if (c > 8) over8++; }
        // And a row that has to be built from nothing, which happens at the top of a drag.
        long t0 = System.nanoTime();
        View fresh = ad.getView(1, null, list);
        fresh.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        fresh.layout(0, 0, fresh.getMeasuredWidth(), fresh.getMeasuredHeight());
        long create = (System.nanoTime() - t0) / 1_000_000L;
        // What one frost picture of the list costs: it used to be taken on every layout of the list,
        // which during a drag means every frame.
        long[] frostCost = new long[3];
        try {
            java.lang.reflect.Method frost = DialerActivity.class.getDeclaredMethod("frostSnapshot");
            frost.setAccessible(true);
            for (int k = 0; k < frostCost.length; k++) {
                long t = System.nanoTime();
                frost.invoke(a);
                frostCost[k] = (System.nanoTime() - t) / 1_000_000L;
            }
            java.util.Arrays.sort(frostCost);
            System.out.println("FROST median=" + frostCost[1] + "ms");
        } catch (Exception e) {
            System.out.println("FROST n/a " + e);
        }
        System.out.println("SCROLL rows=" + n + " bindAvg=" + (sum / n) + "ms bindMax=" + max + "ms over8=" + over8
                + " over16=" + over16 + " create=" + create + "ms");
    }

    private ListView find(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView r = find(g.getChildAt(i));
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
