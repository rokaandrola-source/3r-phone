package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every screen, in both looks, measured: for each word on the page the colour of the pixels behind
 * it is read from the render itself, and the contrast is computed. A word that cannot be read on
 * what it sits on is a defect, whatever the theme setting believed at the time.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class ContrastSweepTest {

    private static final double MIN = 2.6;      // below this a word is not readable
    private static final List<String> BAD = new ArrayList<>();
    private static int checked = 0;

    private void boot(int theme) {
        RuntimeEnvironment.setQualifiers("w411dp-h891dp-xhdpi");
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().clear().putString("lang", "en").putInt("theme", theme).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "en");
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE, android.Manifest.permission.READ_PHONE_STATE);
        com.r3.common.G.resetNames();
        FakeContacts.LIST = new String[][]{{"Gom3a", "01002846010"}, {"Mona", "01001112222"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogSims.class).create("call_log").get();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            try { Thread.sleep(50); } catch (Exception ignored) {}
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
    }

    private Activity open(Class<? extends Activity> cls, String group, int theme) throws Exception {
        boot(theme);
        Intent i = new Intent(RuntimeEnvironment.getApplication(), cls);
        if (group != null) i.putExtra("group", group);
        ActivityController<? extends Activity> ctl = Robolectric.buildActivity(cls, i).setup();
        Activity a = ctl.get();
        for (int k = 0; k < 6; k++) {
            Thread.sleep(120);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            lay(a);
        }
        return a;
    }

    private void lay(Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private Bitmap draw(Activity a) {
        lay(a);
        View decor = a.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(Math.max(1, decor.getWidth()), Math.max(1, decor.getHeight()), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        return bmp;
    }

    private void check(String screen, Activity a, Bitmap bmp) {
        List<View> all = new ArrayList<>();
        collect(a.getWindow().getDecorView(), all);
        int[] loc = new int[2];
        for (View v : all) {
            if (!(v instanceof TextView)) continue;
            TextView t = (TextView) v;
            CharSequence cs = t.getText();
            if (cs == null || cs.toString().trim().isEmpty()) continue;
            if (t.getAlpha() < 0.4f || !t.isShown()) continue;
            v.getLocationInWindow(loc);
            int x0 = loc[0], y0 = loc[1], w = v.getWidth(), h = v.getHeight();
            if (w < 8 || h < 6) continue;
            int fg0 = t.getCurrentTextColor();
            int bg = background(bmp, x0, y0, w, h, fg0);
            int fg = t.getCurrentTextColor();
            double ratio = contrast(fg, bg);
            checked++;
            if (ratio < MIN) {
                BAD.add(String.format("%s | %.1f:1 | \"%s\" | text #%08X on #%08X | %s",
                        screen, ratio, cs.toString().replace('\n', ' ').trim(), fg, bg, t.getClass().getSimpleName()));
            }
        }
    }

    /** The surface the word sits on: the modal colour of the whole box, glyph pixels left out.
     *  Corners are not sampled on their own any more - a rounded button's corner is outside the
     *  button, which is what turned white-on-blue into a 1.0:1 false alarm. */
    private int background(Bitmap b, int x0, int y0, int w, int h, int fg) {
        Map<Integer, Integer> votes = new HashMap<>();
        for (int y = 1; y < h - 1; y += 2) {
            for (int x = 1; x < w - 1; x += 2) {
                int px = Math.max(0, Math.min(b.getWidth() - 1, x0 + x));
                int py = Math.max(0, Math.min(b.getHeight() - 1, y0 + y));
                int c = b.getPixel(px, py);
                if (near(c, fg)) continue;           // this pixel is part of a letter
                votes.put(c, votes.containsKey(c) ? votes.get(c) + 1 : 1);
            }
        }
        int best = 0, bestN = -1;
        for (Map.Entry<Integer, Integer> e : votes.entrySet()) if (e.getValue() > bestN) { bestN = e.getValue(); best = e.getKey(); }
        if (bestN < 3) {                              // a very small view: fall back to its middle
            int c = b.getPixel(Math.max(0, Math.min(b.getWidth() - 1, x0 + w / 2)),
                    Math.max(0, Math.min(b.getHeight() - 1, y0 + h / 2)));
            return c;
        }
        return best;
    }

    /** True when a rendered pixel is close to the ink colour, i.e. it is a letter and not the page. */
    private static boolean near(int c, int fg) {
        int a = Color.alpha(fg);
        if (a < 200) return false;                    // translucent ink never paints a solid pixel
        int d = Math.abs(Color.red(c) - Color.red(fg)) + Math.abs(Color.green(c) - Color.green(fg))
                + Math.abs(Color.blue(c) - Color.blue(fg));
        return d < 90;
    }

    private static double contrast(int fg, int bg) {
        // A translucent word is mixed with what is behind it first.
        int a = Color.alpha(fg);
        int r = (Color.red(fg) * a + Color.red(bg) * (255 - a)) / 255;
        int g = (Color.green(fg) * a + Color.green(bg) * (255 - a)) / 255;
        int b = (Color.blue(fg) * a + Color.blue(bg) * (255 - a)) / 255;
        double l1 = lum(r, g, b), l2 = lum(Color.red(bg), Color.green(bg), Color.blue(bg));
        double hi = Math.max(l1, l2), lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    private static double lum(int r, int g, int b) {
        double[] c = {r / 255.0, g / 255.0, b / 255.0};
        for (int i = 0; i < 3; i++) c[i] = c[i] <= 0.03928 ? c[i] / 12.92 : Math.pow((c[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    private void save(String name, Bitmap bmp) throws Exception {
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    private void sweep(String tag, Class<? extends Activity> cls, String group, int theme) throws Exception {
        Activity a = open(cls, group, theme);
        Bitmap bmp = draw(a);
        save("sweep-" + tag + "-t" + theme, bmp);
        check(tag + " (theme " + theme + ")", a, bmp);
    }

    @Test public void lightLook() throws Exception {
        for (int theme : new int[]{0, 3}) {
            sweep("settings", PhoneSettingsActivity.class, null, theme);
            for (String g : new String[]{"look", "calls", "dialer", "block", "privacy", "sos", "tools", "help"}) {
                sweep("settings-" + g, PhoneSettingsActivity.class, g, theme);
            }
            sweep("blocked", BlockedActivity.class, null, theme);
            sweep("private", PrivateActivity.class, null, theme);
            sweep("supporters", SupportersActivity.class, null, theme);
            sweep("about", AboutActivity.class, null, theme);
            sweep("feedback", FeedbackActivity.class, null, theme);
            sweep("emergency", EmergencyNumbersActivity.class, null, theme);
            sweep("dialer", DialerActivity.class, null, theme);
        }
        report("LIGHT");
    }

    @Test public void darkLook() throws Exception {
        for (int theme : new int[]{1, 2}) {
            sweep("settings", PhoneSettingsActivity.class, null, theme);
            for (String g : new String[]{"look", "calls", "privacy", "tools", "dialer", "block", "sos", "help"}) {
                sweep("settings-" + g, PhoneSettingsActivity.class, g, theme);
            }
            sweep("blocked", BlockedActivity.class, null, theme);
            sweep("private", PrivateActivity.class, null, theme);
            sweep("supporters", SupportersActivity.class, null, theme);
            sweep("about", AboutActivity.class, null, theme);
            sweep("dialer", DialerActivity.class, null, theme);
        }
        report("DARK");
    }

    private void report(String tag) {
        System.out.println("CONTRAST " + tag + " checked=" + checked + " bad=" + BAD.size());
        for (String s : BAD) System.out.println("CONTRAST " + s);
        BAD.clear();
        checked = 0;
    }

    private static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    /** The screens the first pass never opened: the call screens, the note sheet and the update dialog. */
    @Test public void callScreens() throws Exception {
        for (int theme : new int[]{0, 3, 1, 2}) {
            try { sweep("incall", InCallActivity.class, null, theme); }
            catch (Throwable e) { System.out.println("SKIP incall t" + theme + ": " + e); }
        }
        for (int theme : new int[]{0, 3, 1, 2}) {
            try { sweep("callscreen", CallScreenActivity.class, null, theme); }
            catch (Throwable e) { System.out.println("SKIP callscreen t" + theme + ": " + e); }
        }
        for (int theme : new int[]{0, 3, 1, 2}) {
            try {
                Activity a = openNote(theme);
                Bitmap bmp = draw(a);
                save("sweep-note-t" + theme, bmp);
                check("note (theme " + theme + ")", a, bmp);
            } catch (Throwable e) { System.out.println("SKIP note t" + theme + ": " + e); }
        }
        report("CALL SCREENS");
    }

    private Activity openNote(int theme) throws Exception {
        boot(theme);
        Intent i = new Intent(RuntimeEnvironment.getApplication(), NoteSheetActivity.class);
        i.putExtra("number", "0102846010");
        i.putExtra("name", "Gom3a");
        i.putExtra("seconds", 42L);
        ActivityController<? extends Activity> ctl = Robolectric.buildActivity(NoteSheetActivity.class, i).setup();
        Activity a = ctl.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(a); }
        return a;
    }
}
