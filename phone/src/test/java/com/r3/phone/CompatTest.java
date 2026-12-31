package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.os.Build;
import android.text.Layout;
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
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The screens on phones that are not this one: a small 720p phone, a mid one and a tall 1440p one,
 * in both text directions, and every visible word checked for two failures only: a view that ends
 * up outside the screen, and a word the layout had to cut.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class CompatTest {

    private static final String[][] PROFILES = {
            {"small-720p", "w360dp-h640dp-hdpi"},
            {"mid-1080p", "w411dp-h891dp-xhdpi"},
            {"tall-1440p", "w411dp-h914dp-xxhdpi"},
    };
    private static final String[] THEMES = {"glass", "dark", "black", "calm"};
    private static final String[] LANGS = {"en", "ar", "arz"};

    @Test public void screens() throws Exception {
        List<String> bad = new ArrayList<>();
        int shots = 0;
        for (String[] p : PROFILES) {
            RuntimeEnvironment.setQualifiers(p[1]);
            for (int t = 0; t < THEMES.length; t++) {
                for (String lang : LANGS) {
                    prep(t, lang);
                    for (int tab = 0; tab < 2; tab++) {
                        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
                        DialerActivity a = ctl.get();
                        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
                        showTab.setAccessible(true);
                        showTab.invoke(a, tab);
                        if (tab == 0) {
                            // a typed number, so the field and the suggestion row are on screen
                            android.widget.EditText f = (android.widget.EditText) find(a.getWindow().getDecorView(), "DialField");
                            if (f != null) { f.setText("0100284"); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
                        }
                        String name = "compat-" + p[0] + "-" + THEMES[t] + "-" + lang + "-" + (tab == 0 ? "keypad" : "recents");
                        Bitmap bmp = draw(a, name);
                        check(a, bmp, name, bad);
                        ctl.close();
                        shots++;
                    }
                }
            }
        }
        // a phone with 2 GB of RAM takes the app's own low-memory path
        RuntimeEnvironment.setQualifiers("w360dp-h640dp-hdpi");
        android.app.ActivityManager am = (android.app.ActivityManager) RuntimeEnvironment.getApplication().getSystemService(android.content.Context.ACTIVITY_SERVICE);
        org.robolectric.shadows.ShadowActivityManager sam = org.robolectric.Shadows.shadowOf(am);
        sam.setIsLowRamDevice(true);
        prep(0, "ar");
        ActivityController<DialerActivity> low = Robolectric.buildActivity(DialerActivity.class).setup();
        draw(low.get(), "compat-lowram");
        System.out.println("COMPAT lowram lite=" + T.lite(RuntimeEnvironment.getApplication()) + " built=ok");
        low.close();
        System.out.println("COMPAT shots=" + shots + " problems=" + bad.size());
        for (String b : bad) System.out.println("COMPAT " + b);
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
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}, {"Abu Rakan", "01005554444"},
                {"Mona", "01001112222"}, {"Kareem", "01009998888"}};
        FakeContacts.FIRST = null;
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
    }

    private Bitmap draw(android.app.Activity a, String name) throws Exception {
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
        Canvas cv = new Canvas(bmp);
        android.graphics.drawable.Drawable bgd = decor.getBackground();
        if (bgd != null) { bgd.setBounds(0, 0, w, h); bgd.draw(cv); }
        decor.draw(cv);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
        return bmp;
    }

    private void check(android.app.Activity a, Bitmap bmp, String where, List<String> bad) {
        List<View> all = new ArrayList<>();
        collect(a.getWindow().getDecorView(), all);
        int w = bmp.getWidth(), h = bmp.getHeight();
        for (View v : all) {
            if (v.getVisibility() != View.VISIBLE || v.getWidth() <= 0) continue;
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            // Only words are worth reporting: a layout box may run past the edge because a sheet
            // slides from below or a list scrolls. A word past the edge is a word the person loses.
            if (v instanceof TextView && !inScroller(v)
                    && (loc[0] < -1 || loc[0] + v.getWidth() > w + 1 || loc[1] + v.getHeight() > h + 1)) {
                String text = v instanceof TextView ? String.valueOf(((TextView) v).getText()) : v.getClass().getSimpleName();
                bad.add(where + " outside:" + v.getClass().getSimpleName() + "[" + text + "] x=" + loc[0] + " y=" + loc[1] + " w=" + v.getWidth() + " screen=" + w + "x" + h);
            }
            if (v instanceof TextView) {
                TextView t = (TextView) v;
                Layout l = t.getLayout();
                if (l != null && t.getMaxLines() == 1 && t.getEllipsize() == null) {
                    // a single line that the layout had to cut is a word lost on a narrow phone
                    float need = l.getLineWidth(0);
                    if (need > t.getWidth() + 1) bad.add(where + " cut:[" + t.getText() + "] need=" + Math.round(need) + " have=" + t.getWidth());
                }
            }
        }
    }

    /** A child of a scrolling box is allowed to be wider or longer than the screen. */
    private boolean inScroller(View v) {
        android.view.ViewParent p = v.getParent();
        while (p instanceof View) {
            if (p instanceof android.widget.ScrollView || p instanceof android.widget.HorizontalScrollView) return true;
            p = ((View) p).getParent();
        }
        return false;
    }

    private View find(View v, String simpleName) {
        if (v.getClass().getSimpleName().equals(simpleName)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View r = find(g.getChildAt(i), simpleName); if (r != null) return r; }
        }
        return null;
    }

    private void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
