package com.r3.phone;

import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.io.File;

/** Where the opening milliseconds go, split by phase, so a fix can be pointed at one of them. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class StartBreakdownTest {

    private static final int RUNS = 3;

    @Test public void phases() throws Exception {
        prep();
        long[] create = new long[RUNS], start = new long[RUNS], resume = new long[RUNS], draw = new long[RUNS], total = new long[RUNS];
        int views = 0;
        for (int i = 0; i < RUNS; i++) {
            System.gc();
            long t0 = System.nanoTime();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).create();
            create[i] = ms(t0);
            long t1 = System.nanoTime();
            ctl.start();
            start[i] = ms(t1);
            long t2 = System.nanoTime();
            ctl.resume();
            resume[i] = ms(t2);
            long t3 = System.nanoTime();
            layout(ctl.get());
            draw[i] = ms(t3);
            total[i] = ms(t0);
            if (i == 0) views = count(ctl.get().getWindow().getDecorView());
            ctl.close();
        }
        System.out.println("START create=" + med(create) + " start=" + med(start) + " resume=" + med(resume)
                + " firstLayout=" + med(draw) + " total=" + med(total) + " views=" + views);

        // the pieces resumeUi calls, each on its own
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        layout(a);
        long t;
        t = System.nanoTime();
        java.lang.reflect.Method lr = DialerActivity.class.getDeclaredMethod("loadRecents");
        lr.setAccessible(true);
        lr.invoke(a);
        System.out.println("START loadRecents=" + ms(t));
        t = System.nanoTime();
        KeepInTouch.check(a);
        System.out.println("START keepInTouch=" + ms(t));
        t = System.nanoTime();
        com.r3.common.G.style(a);
        System.out.println("START gstyle=" + ms(t));
        t = System.nanoTime();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        System.out.println("START contactsLoad=" + ms(t));
        t = System.nanoTime();
        com.r3.common.G.invalidateWall();
        System.out.println("START wallInvalidate=" + ms(t));
        ctl.close();
    }

    private void prep() throws Exception {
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
        String[][] rows = new String[300][];
        for (int i = 0; i < rows.length; i++) rows[i] = new String[]{"Person " + i, "0100" + String.format("%06d", i)};
        FakeContacts.LIST = rows;
        FakeContacts.FIRST = null;
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
    }

    private int count(View v) {
        int n = 1;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += count(g.getChildAt(i));
        }
        return n;
    }

    private void layout(android.app.Activity a) {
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

    private long ms(long t0) { return (System.nanoTime() - t0) / 1_000_000L; }

    private long med(long[] v) { long[] c = v.clone(); java.util.Arrays.sort(c); return c[c.length / 2]; }
}
