package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.telecom.Call;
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
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Every piece of text the app puts on a screen, measured against the colour actually behind it.
 *
 * <p>Each screen is drawn the way the phone draws it, then every visible label is found and its own
 * ink is compared with the commonest colour in the box it sits in (the ink itself is left out of
 * that count, so a small label is not measured against itself). Anything under 4.5:1 is listed.
 * Run with AUDIT_SCREENS=recents,keypad,contacts,incall to choose which screens; the table lands in
 * /tmp/study/contrast.csv.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class ContrastAudit {

    private static final String[] THEMES = {"glass", "dark", "black", "calm"};
    private static final String[] LANGS = {"en", "ar", "arz"};
    private static final float MIN = 4.5f;
    private static final List<String> UNDER = new ArrayList<>();
    private static final List<String> ALL = new ArrayList<>();
    private static int rows = 0;

    @Test public void everyScreen() throws Exception {
        File dir = new File("/tmp/study");
        dir.mkdirs();
        String want = System.getenv("AUDIT_SCREENS");
        if (want == null || want.trim().isEmpty()) want = "recents,keypad,contacts,incall";
        String wantT = System.getenv("AUDIT_THEMES");
        String wantL = System.getenv("AUDIT_LANGS");
        String outName = System.getenv("AUDIT_OUT");
        if (outName == null || outName.trim().isEmpty()) outName = "contrast.csv";
        PrintWriter out = new PrintWriter(new File(dir, outName), "UTF-8");
        out.println("screen,theme,lang,ratio,ink,bg,text");
        for (int t = 0; t < 4; t++) {
            if (wantT != null && !wantT.trim().isEmpty() && !wantT.contains(THEMES[t])) continue;
            for (String lang : LANGS) {
                if (wantL != null && !wantL.trim().isEmpty() && !wantL.contains(lang)) continue;
                if (want.contains("recents")) dialer(out, t, lang, 1, "recents", true);
                if (want.contains("keypad")) dialer(out, t, lang, 0, "keypad", false);
                if (want.contains("contacts")) dialer(out, t, lang, 2, "contacts", false);
                if (want.contains("incall")) inCall(out, t, lang);
            }
        }
        out.close();
        System.out.println("CONTRAST rows=" + rows + " under=" + UNDER.size());
        for (String u : UNDER) System.out.println("UNDER " + u);
    }

    private void dialer(PrintWriter out, int theme, String lang, int tab, String screen, boolean padAway) throws Exception {
        prep(theme, lang);
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, tab);
        settle(14);
        if (padAway) {
            Method tp = DialerActivity.class.getDeclaredMethod("togglePad");
            tp.setAccessible(true);
            tp.invoke(a);
            settle(6);
            java.lang.reflect.Field f = DialerActivity.class.getDeclaredField("padAway");
            f.setAccessible(true);
            f.set(a, true);
            Method pp = DialerActivity.class.getDeclaredMethod("placePad");
            pp.setAccessible(true);
            pp.invoke(a);
            settle(4);
        }
        draw(a, screen, THEMES[theme], lang, out);
        ctl.close();
    }

    private void inCall(PrintWriter out, int theme, String lang) throws Exception {
        prep(theme, lang);
        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 65000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);
        ActivityController<InCallActivity> ctl = Robolectric.buildActivity(InCallActivity.class).setup();
        settle(8);
        draw(ctl.get(), "incall", THEMES[theme], lang, out);
        ctl.close();
    }

    private void prep(int theme, String lang) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        android.content.SharedPreferences sp = app.getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE)
                .putLong("schedAt_" + com.r3.common.G.key("01001234567"),
                        System.currentTimeMillis() + 3 * 3600000L)
                .apply();
        File wall = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File("/tmp/wall-1-fjord.jpg");
        if (!sample.exists()) sample = new File("/tmp/photo1.jpg");
        if (sample.exists()) {
            java.nio.file.Files.copy(sample.toPath(), wall.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        app.getSharedPreferences("p", 0).edit().putInt("wall", 3).putInt("wallBlur", 0).apply();
        G.invalidateWall();
        Loc.setMode(app, lang);
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG);
        G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(app, null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}, {"Abu Rakan", "01005554444"},
                {"Mona", "01001112222"}, {"Kareem", "01009998888"}};
        FakeContacts.FIRST = null;
    }

    private void settle(int n) throws Exception {
        for (int k = 0; k < n; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
    }

    private void draw(android.app.Activity a, String screen, String theme, String lang, PrintWriter out) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        android.graphics.drawable.Drawable bgd = decor.getBackground();
        if (bgd != null) { bgd.setBounds(0, 0, w, h); bgd.draw(cv); }
        decor.draw(cv);
        measure(decor, decor, bmp, screen, theme, lang, out);
    }

    private void measure(View v, View decor, Bitmap bmp, String screen, String theme, String lang, PrintWriter out) {
        if (v.getVisibility() != View.VISIBLE || v.getAlpha() < 0.05f) return;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) measure(g.getChildAt(i), decor, bmp, screen, theme, lang, out);
            return;
        }
        if (!(v instanceof TextView)) return;
        CharSequence cs = ((TextView) v).getText();
        if (cs == null || cs.toString().trim().isEmpty()) return;
        int x = 0, y = 0;
        View p = v;
        while (p != null && p != decor) { x += p.getLeft(); y += p.getTop(); p = (View) p.getParent(); }
        int w = v.getWidth(), h = v.getHeight();
        if (w <= 0 || h <= 0) return;
        int ink = ((TextView) v).getCurrentTextColor();
        int bg = commonest(bmp, x, y, w, h, ink);
        int shown = blend(ink, bg);
        float ratio = contrast(shown, bg);
        rows++;
        String row = String.format(java.util.Locale.US, "%s,%s,%s,%.2f,%06X,%06X,\"%s\"", screen, theme, lang,
                ratio, shown & 0xFFFFFF, bg & 0xFFFFFF, cs.toString().replace("\"", "'").replace("\n", " "));
        out.println(row);
        ALL.add(row);
        if (ratio < MIN) UNDER.add(row);
    }

    /** The colour most of the box is, leaving the label's own ink out of the count. */
    private int commonest(Bitmap bmp, int x, int y, int w, int h, int ink) {
        int pad = Math.max(6, Math.round(Math.min(w, h) * 0.15f));
        int x0 = Math.max(0, x - pad), y0 = Math.max(0, y - pad);
        int x1 = Math.min(bmp.getWidth(), x + w + pad), y1 = Math.min(bmp.getHeight(), y + h + pad);
        java.util.HashMap<Integer, Integer> count = new java.util.HashMap<>();
        int ir = Color.red(ink), ig = Color.green(ink), ib = Color.blue(ink);
        int ia = ink >>> 24;
        for (int yy = y0; yy < y1; yy += 2) {
            for (int xx = x0; xx < x1; xx += 2) {
                int c = bmp.getPixel(xx, yy);
                int cr = Color.red(c), cg = Color.green(c), cb = Color.blue(c);
                // the glyph itself is not the background, even where it covers most of a small box
                if (ia > 200 && Math.abs(cr - ir) < 26 && Math.abs(cg - ig) < 26 && Math.abs(cb - ib) < 26) continue;
                int q = (cr & 0xF0) << 16 | (cg & 0xF0) << 8 | (cb & 0xF0);
                Integer n = count.get(q);
                count.put(q, n == null ? 1 : n + 1);
            }
        }
        int best = 0, bestN = -1;
        for (java.util.Map.Entry<Integer, Integer> e : count.entrySet()) {
            if (e.getValue() > bestN) { bestN = e.getValue(); best = e.getKey(); }
        }
        return 0xFF000000 | best;
    }

    private int blend(int ink, int bg) {
        int a = ink >>> 24;
        if (a == 255) return ink;
        float f = a / 255f;
        return Color.rgb(Math.round(Color.red(ink) * f + Color.red(bg) * (1 - f)),
                Math.round(Color.green(ink) * f + Color.green(bg) * (1 - f)),
                Math.round(Color.blue(ink) * f + Color.blue(bg) * (1 - f)));
    }

    private float contrast(int c1, int c2) {
        float l1 = lum(c1), l2 = lum(c2);
        return (Math.max(l1, l2) + 0.05f) / (Math.min(l1, l2) + 0.05f);
    }

    private float lum(int c) {
        float[] ch = {Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f};
        for (int i = 0; i < 3; i++) ch[i] = ch[i] <= 0.03928f ? ch[i] / 12.92f : (float) Math.pow((ch[i] + 0.055) / 1.055, 2.4);
        return 0.2126f * ch[0] + 0.7152f * ch[1] + 0.0722f * ch[2];
    }
}
