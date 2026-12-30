package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Every mark that sits on the picture rather than on a card: measured against the two ends the page
 * can reach in the glass look (a bright picture under the light scrim, and a dark one), before and
 * after each was given a backing that holds on any picture.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class IconAuditShots {

    private static final String[] THEMES = {"glass", "dark", "black", "calm"};

    /** Half the screen bright, half dark: the two ends the page can be behind an icon. */
    private Bitmap split(Activity a, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint();
        p.setColor(Color.WHITE);
        cv.drawRect(0, 0, w, h / 2, p);
        p.setColor(Color.BLACK);
        cv.drawRect(0, h / 2, w, h, p);
        // The page's own wash, exactly as the glass look lays it over a picture.
        p.setColor(0x80FFFFFF);
        cv.drawRect(0, 0, w, h, p);
        return b;
    }

    @Test public void theMarksOnThePicture() throws Exception {
        audit("before", false, 0, "en");
        audit("after", true, 0, "en");
    }

    /** The same marks in the other three looks and in Arabic, which is what he asked to see next. */
    @Test public void theMarksInEveryLook() throws Exception {
        for (int t = 0; t < 4; t++) {
            audit(THEMES[t] + "-en", true, t, "en");
            audit(THEMES[t] + "-ar", true, t, "ar");
        }
    }

    private void audit(String tag, boolean fixed, int theme, String lang) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        Loc.setMode(app, lang);
        DialerActivity.ACTIONS_FIXED = fixed;
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();

        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = 620;
        Bitmap behind = split(a, w, h);

        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(T.card(a, 18));
        panel.setPadding(G.dp(a, 4), G.dp(a, 4), G.dp(a, 4), G.dp(a, 4));
        DialerActivity d = Robolectric.buildActivity(DialerActivity.class).setup().get();
        DialerActivity.Rec r = new DialerActivity.Rec();
        r.number = "01002846010";
        r.name = "Om Rakan";
        Method fill = DialerActivity.class.getDeclaredMethod("fillExpand", LinearLayout.class, DialerActivity.Rec.class, boolean.class, boolean.class);
        fill.setAccessible(true);
        fill.invoke(d, panel, r, false, false);

        View infoOld = T.badge(a, R.drawable.ic_info_outline, 34, 22, null, 0xFF6B7280);
        View infoNew = T.badge(a, R.drawable.ic_info_outline, 34, 22, T.whitePill(a, 17), 0xFF1B1B1B);
        View info = fixed ? infoNew : infoOld;
        View filterOld = T.icon(a, R.drawable.ic_filter, 20, G.pageInk(a, 0xCCFFFFFF));
        View filterNew = T.icon(a, R.drawable.ic_filter, 20, 0xFF1B1B1B);
        View filter = fixed ? filterNew : filterOld;
        View qrOld = T.icon(a, R.drawable.ic_qr, 22, G.pageInk(a, 0xFFFFFFFF));
        View qrNew = T.icon(a, R.drawable.ic_qr, 22, 0xFF1B1B1B);
        View qr = fixed ? qrNew : qrOld;

        FrameLayout stage = new FrameLayout(a);
        ImageView bg = new ImageView(a);
        bg.setScaleType(ImageView.ScaleType.FIT_XY);
        bg.setImageBitmap(behind);
        stage.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(G.dp(a, 10), G.dp(a, 6), G.dp(a, 10), G.dp(a, 6));
        row.addView(qr);
        row.addView(filter);
        row.addView(info);
        col.addView(row);
        col.addView(panel);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, -2);
        clp.topMargin = h / 2 + G.dp(a, 4);   // over the dark half: the worst ground an icon can sit on
        clp.leftMargin = G.dp(a, 8);
        clp.rightMargin = G.dp(a, 8);
        stage.addView(col, clp);
        stage.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        stage.layout(0, 0, w, h);
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        stage.draw(new Canvas(out));

        probe("info", out, info);
        probe("filter", out, filter);
        probe("qr", out, qr);
        // The five action discs, and the labels under them.
        LinearLayout acts = (LinearLayout) panel.getChildAt(panel.getChildCount() - 1);
        String[] names = {"profile", "share", "copy", "call", "whatsapp"};
        for (int i = 0; i < acts.getChildCount(); i++) {
            LinearLayout cell = (LinearLayout) acts.getChildAt(i);
            probe("act-" + names[i], out, cell.getChildAt(0));
            probe("label-" + names[i], out, cell.getChildAt(1));
        }
        save("icons-" + tag, out, 0, 0, w, h);
        DialerActivity.ACTIONS_FIXED = true;
    }

    /** The mark against the ground it actually sits on: darkest mark pixel against the commonest ground. */
    private void probe(String name, Bitmap bmp, View v) {
        int[] at = pos(v);
        Map<Integer, Integer> counts = new HashMap<>();
        double minL = 2, maxL = -1;
        int minC = 0, maxC = 0;
        for (int y = Math.max(0, at[1]); y < Math.min(bmp.getHeight(), at[1] + v.getHeight()); y++) {
            for (int x = Math.max(0, at[0]); x < Math.min(bmp.getWidth(), at[0] + v.getWidth()); x++) {
                int p = bmp.getPixel(x, y) & 0xFFFFFF;
                counts.merge(p, 1, Integer::sum);
                double l = lum(p);
                if (l < minL) { minL = l; minC = p; }
                if (l > maxL) { maxL = l; maxC = p; }
            }
        }
        int best = 0, bestN = -1;
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) if (e.getValue() > bestN) { bestN = e.getValue(); best = e.getKey(); }
        double ground = lum(best);
        // The mark is whichever extreme is further from the ground.
        int mark = Math.abs(lum(minC) - ground) > Math.abs(lum(maxC) - ground) ? minC : maxC;
        double ratio = (Math.max(ground, lum(mark)) + 0.05) / (Math.min(ground, lum(mark)) + 0.05);
        System.out.println("ICON " + name + " ground=" + String.format("#%06X", best) + " mark=" + String.format("#%06X", mark)
                + " contrast=" + String.format("%.2f", ratio));
    }

    private static double lum(int c) {
        double r = ((c >> 16) & 255) / 255.0, g = ((c >> 8) & 255) / 255.0, b = (c & 255) / 255.0;
        r = r <= 0.03928 ? r / 12.92 : Math.pow((r + 0.055) / 1.055, 2.4);
        g = g <= 0.03928 ? g / 12.92 : Math.pow((g + 0.055) / 1.055, 2.4);
        b = b <= 0.03928 ? b / 12.92 : Math.pow((b + 0.055) / 1.055, 2.4);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static int[] pos(View v) {
        int x = 0, y = 0;
        View cur = v;
        while (cur != null) {
            x += cur.getLeft();
            y += cur.getTop();
            if (!(cur.getParent() instanceof View)) break;
            cur = (View) cur.getParent();
        }
        return new int[]{x, y};
    }

    private void save(String name, Bitmap bmp, int x, int y, int w, int h) throws Exception {
        File dir = new File("/tmp/study");
        dir.mkdirs();
        Bitmap crop = Bitmap.createBitmap(bmp, x, y, Math.max(1, w), Math.max(1, h));
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        crop.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }
}
