package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.util.Arrays;

/** Where the time and the memory go, measured on the same screens 1.0.58 and 1.0.59 build. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class PerfTest {

    private static final int RUNS = 3;

    @Test public void numbers() throws Exception {
        prep(1, "en");
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        long[] boot = new long[RUNS], recents = new long[RUNS], keypad = new long[RUNS], key = new long[RUNS], wallPage = new long[RUNS];
        long heapBoot = 0, heapWallPage = 0;
        for (int i = 0; i < RUNS; i++) {
            gc();
            long t0 = System.nanoTime();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            layout(a);
            boot[i] = ms(t0);
            heapBoot = used();
            long t1 = System.nanoTime();
            showTab.invoke(a, 1);
            layout(a);
            recents[i] = ms(t1);
            long t2 = System.nanoTime();
            showTab.invoke(a, 0);
            layout(a);
            keypad[i] = ms(t2);
            long t3 = System.nanoTime();
            View keyView = findTag(a.getWindow().getDecorView(), "key:5");
            if (keyView != null) { keyView.performClick(); org.robolectric.shadows.ShadowLooper.idleMainLooper(); layout(a); }
            key[i] = ms(t3);
            ctl.close();
            gc();
            long t4 = System.nanoTime();
            ActivityController<WallpaperActivity> wc = Robolectric.buildActivity(WallpaperActivity.class).setup();
            layout(wc.get());
            wallPage[i] = ms(t4);
            heapWallPage = used();
            wc.close();
        }
        System.out.println("PERF boot=" + med(boot) + " recents=" + med(recents) + " keypad=" + med(keypad)
                + " keypress=" + med(key) + " wallpage=" + med(wallPage)
                + " heapBootKB=" + heapBoot / 1024 + " heapWallPageKB=" + heapWallPage / 1024);
        decodeCost();
    }

    /** What one wallpaper costs, decoded the way the app does it now and the way it should. */
    private void decodeCost() {
        int sw = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().widthPixels;
        int sh = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().heightPixels;
        for (String res : new String[]{"wall_nat1", "wall0"}) {
            int rid = RuntimeEnvironment.getApplication().getResources().getIdentifier(res, "drawable", "com.r3.phone.direct");
            if (rid == 0) rid = RuntimeEnvironment.getApplication().getResources().getIdentifier(res, "drawable", RuntimeEnvironment.getApplication().getPackageName());
            if (rid == 0) { System.out.println("DECODE " + res + " missing"); continue; }
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(RuntimeEnvironment.getApplication().getResources(), rid, bounds);
            long t0 = System.nanoTime();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            Bitmap a = BitmapFactory.decodeResource(RuntimeEnvironment.getApplication().getResources(), rid, o);
            long msA = ms(t0);
            long bytesA = a == null ? 0 : a.getByteCount();
            int sample = 1;
            while ((bounds.outWidth / (sample * 2)) >= sw && (bounds.outHeight / (sample * 2)) >= sh) sample *= 2;
            long t1 = System.nanoTime();
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            o2.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap b = BitmapFactory.decodeResource(RuntimeEnvironment.getApplication().getResources(), rid, o2);
            long msB = ms(t1);
            long bytesB = b == null ? 0 : b.getByteCount();
            System.out.println("DECODE " + res + " src=" + bounds.outWidth + "x" + bounds.outHeight
                    + " now=" + (a == null ? 0 : a.getWidth()) + "x" + (a == null ? 0 : a.getHeight()) + " " + msA + "ms " + bytesA / 1024 + "KB"
                    + " fitted=" + sample + "x " + (b == null ? 0 : b.getWidth()) + "x" + (b == null ? 0 : b.getHeight()) + " " + msB + "ms " + bytesB / 1024 + "KB"
                    + " screen=" + sw + "x" + sh);
        }
    }



    /** The picture the app really holds, and what one search pass costs once the typing pauses. */
    @Test public void memoryAndSearch() throws Exception {
        prep(1, "en");
        RuntimeEnvironment.getApplication().getSharedPreferences("p", 0).edit().putInt("wall", 4).apply();
        G.invalidateWall();
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        layout(a);
        java.lang.reflect.Field f = G.class.getDeclaredField("wallBmp");
        f.setAccessible(true);
        Bitmap wall = (Bitmap) f.get(null);
        System.out.println("MEM wallpaper=" + (wall == null ? "none" : wall.getWidth() + "x" + wall.getHeight()
                + " " + wall.getConfig() + " " + wall.getByteCount() / 1024 + "KB"));

        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        layout(a);
        android.widget.EditText rs = null;
        java.util.List<android.widget.EditText> fields = new java.util.ArrayList<>();
        collect(a.getWindow().getDecorView(), fields);
        for (android.widget.EditText e : fields) if (e.getHint() != null && e.getHint().toString().toLowerCase().contains("search")) rs = e;
        if (rs == null && !fields.isEmpty()) rs = fields.get(0);
        if (rs != null) {
            String q = "0100284";
            long perKey = 0, deferred = 0;
            for (int i = 0; i < q.length(); i++) {
                long t0 = System.nanoTime();
                rs.setText(q.substring(0, i + 1));
                perKey += ms(t0);
                long t1 = System.nanoTime();
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));
                deferred += ms(t1);
            }
            System.out.println("SEARCH perKey=" + perKey / q.length() + "ms deferred=" + deferred / q.length() + "ms");
        }
        ctl.close();
    }

    private void collect(View v, java.util.List<android.widget.EditText> out) {
        if (v instanceof android.widget.EditText) out.add((android.widget.EditText) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    /** What one keypress costs, with an address book the size of a real phone's. */
    @Test public void typing() throws Exception {
        for (int n : new int[]{4, 1000}) {
            prep(1, "en");
            String[][] rows = new String[n][];
            for (int i = 0; i < n; i++) rows[i] = new String[]{"Person " + i, "0100" + String.format("%06d", i)};
            FakeContacts.LIST = rows;
            FakeContacts.FIRST = null;
            ContactsCache.loaded = false;
            ContactsCache.load(RuntimeEnvironment.getApplication(), null);
            for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            layout(a);
            android.widget.EditText field = (android.widget.EditText) find(a.getWindow().getDecorView(), "DialField");
            String digits = "0100284601";
            long[] fieldOnly = new long[10], withSmart = new long[10], withDraw = new long[10];
            long t0;
            for (int i = 0; i < digits.length(); i++) {
                field.setText("");
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
                t0 = System.nanoTime();
                field.setText(digits.substring(0, i + 1));
                fieldOnly[i] = ms(t0);
                t0 = System.nanoTime();
                org.robolectric.shadows.ShadowLooper.idleMainLooper();
                withSmart[i] = ms(t0);
                t0 = System.nanoTime();
                layout(a);
                withDraw[i] = ms(t0);
            }
            System.out.println("TYPE contacts=" + n + " setText=" + med(fieldOnly) + "ms smartRow=" + med(withSmart)
                    + "ms draw=" + med(withDraw) + "ms total=" + (med(fieldOnly) + med(withSmart) + med(withDraw)) + "ms");
            // the smart row on its own, straight through the method the keystroke calls
            java.lang.reflect.Method up = DialerActivity.class.getDeclaredMethod("updateSmart");
            up.setAccessible(true);
            field.setText("0100");
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            t0 = System.nanoTime();
            for (int i = 0; i < 10; i++) up.invoke(a);
            System.out.println("TYPE contacts=" + n + " updateSmart=" + ms(t0) / 10 + "ms each");
            ctl.close();
        }
    }


    /** One redraw of the dial screen: the picture behind it is the difference being measured. */
    @Test public void redraw() throws Exception {
        int[] ids = {-1, 0, 4};
        String[] names = {"none", "painted", "photo"};
        for (int k = 0; k < 3; k++) {
            prep(1, "en");
            RuntimeEnvironment.getApplication().getSharedPreferences("p", 0).edit().putInt("wall", ids[k]).apply();
            G.invalidateWall();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            layout(a);
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            long measure = 0, draw = 0;
            for (int i = 0; i < 6; i++) {
                long t0 = System.nanoTime();
                decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                decor.layout(0, 0, w, h);
                measure += ms(t0);
                t0 = System.nanoTime();
                android.graphics.drawable.Drawable bgd = decor.getBackground();
                if (bgd != null) { bgd.setBounds(0, 0, w, h); bgd.draw(cv); }
                decor.draw(cv);
                draw += ms(t0);
            }
            System.out.println("REDRAW wall=" + names[k] + " layout=" + measure / 6 + "ms draw=" + draw / 6 + "ms");
            ctl.close();
        }
    }

    /** The same screens with no picture behind the app, with a painted one, and with a photograph. */
    @Test public void wallpapers() throws Exception {
        int[] ids = {-1, 0, 4};
        String[] names = {"none", "painted", "photo"};
        for (int k = 0; k < ids.length; k++) {
            prep(1, "en");
            RuntimeEnvironment.getApplication().getSharedPreferences("p", 0).edit().putInt("wall", ids[k]).apply();
            G.invalidateWall();
            gc();
            long t0 = System.nanoTime();
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            layout(ctl.get());
            long boot = ms(t0);
            long heap = used();
            gc();
            long t1 = System.nanoTime();
            ActivityController<WallpaperActivity> wc = Robolectric.buildActivity(WallpaperActivity.class).setup();
            layout(wc.get());
            long page = ms(t1);
            long pageHeap = used();
            System.out.println("WALL " + names[k] + " boot=" + boot + "ms heapBootKB=" + heap / 1024
                    + " wallpage=" + page + "ms heapWallPageKB=" + pageHeap / 1024);
            ctl.close();
            wc.close();
        }
    }

    private View find(View v, String simpleName) {
        if (v.getClass().getSimpleName().equals(simpleName)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View r = find(g.getChildAt(i), simpleName); if (r != null) return r; }
        }
        return null;
    }

    private View findTag(View v, String tag) {
        if (tag.equals(v.getTag())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View r = findTag(g.getChildAt(i), tag); if (r != null) return r; }
        }
        return null;
    }

    private void layout(android.app.Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48))).build();
            decor.dispatchApplyWindowInsets(ins);
        }
        for (int i = 0; i < 2; i++) {
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
        }
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
    }

    private void prep(int theme, String lang) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        File wall = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File("/tmp/nat-lake-fog.jpg");
        if (sample.exists()) java.nio.file.Files.copy(sample.toPath(), wall.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        app.getSharedPreferences("p", 0).edit().putInt("wall", 4).putInt("wallBlur", 0).apply();
        G.invalidateWall();
        Loc.setMode(app, lang);
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
    }

    private void gc() { for (int i = 0; i < 3; i++) { System.gc(); try { Thread.sleep(40); } catch (Exception ignored) {} } }
    private long used() { Runtime r = Runtime.getRuntime(); return r.totalMemory() - r.freeMemory(); }
    private long ms(long t0) { return (System.nanoTime() - t0) / 1000000L; }
    private long med(long[] a) { long[] b = a.clone(); Arrays.sort(b); return b[b.length / 2]; }
}
