package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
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

/**
 * The incoming call as it lands on someone else's screen: the pop-up card at the top, and the two
 * floating buttons at the side. Drawn in every look and in both languages, before and after the ink
 * and the green were put right, over a screen with icons under the buttons.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class IncomingLookShots {

    private static final String[] THEMES = {"glass", "dark", "black", "calm"};

    @Test public void thePopUpCard() throws Exception {
        for (int t = 0; t < 4; t++) {
            for (String lang : new String[]{"en", "ar"}) {
                for (boolean fixed : new boolean[]{false, true}) {
                    card(THEMES[t] + "-" + lang + (fixed ? "-after" : "-before"), t, lang, fixed);
                }
            }
        }
    }

    @Test public void theFloatingButtons() throws Exception {
        for (int t = 0; t < 4; t++) {
            for (String lang : new String[]{"en", "ar"}) {
                for (boolean fixed : new boolean[]{false, true}) {
                    thumb(THEMES[t] + "-" + lang + (fixed ? "-after" : "-before"), t, lang, fixed);
                }
            }
        }
    }

    private Activity boot(int theme, String lang) {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        Loc.setMode(app, lang);
        return Robolectric.buildActivity(Activity.class).setup().get();
    }

    /** A screen that is not ours: a wash of colour with app icons on it, so covering can be judged. */
    private Bitmap backdrop(Activity a, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int y = 0; y < h; y += 4) {
            float f = y / (float) h;
            p.setColor(Color.rgb((int) (40 + 40 * f), (int) (120 + 60 * (1 - f)), (int) (110 + 40 * f)));
            cv.drawRect(0, y, w, y + 4, p);
        }
        int cell = w / 5, top = (int) (h * 0.42f);
        int[] cols = {0xFF7BD1A8, 0xFF8FC7F0, 0xFFF0C97B, 0xFFE39AC8, 0xFFB9A6F0};
        for (int i = 0; i < 10; i++) {
            int cx = (i % 5) * cell + cell / 2, cy = top + (i / 5) * (int) (cell * 1.25);
            p.setColor(cols[i % cols.length]);
            cv.drawRoundRect(new RectF(cx - cell * 0.36f, cy - cell * 0.36f, cx + cell * 0.36f, cy + cell * 0.36f),
                    cell * 0.22f, cell * 0.22f, p);
        }
        return b;
    }

    private void card(String name, int theme, String lang, boolean fixed) throws Exception {
        Activity a = boot(theme, lang);
        CallOverlay.FIXED_LOOK = fixed;
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap behind = backdrop(a, w, h);
        String who = "ar".equals(lang) ? "عبد العزيز محمد" : "Abd El3azez Mohamed";
        LinearLayout card = CallOverlay.incomingCard(a, who, "01002846010", null, null, "01002846010",
                null, null, "SIM 1 · Vodafone");

        FrameLayout stage = new FrameLayout(a);
        ImageView bg = new ImageView(a);
        bg.setScaleType(ImageView.ScaleType.FIT_XY);
        bg.setImageBitmap(behind);
        stage.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        clp.topMargin = G.dp(a, 34);
        clp.leftMargin = G.dp(a, 10);
        clp.rightMargin = G.dp(a, 10);
        stage.addView(card, clp);
        stage.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        stage.layout(0, 0, w, h);
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        stage.draw(cv);

        TextView nm = (TextView) ((LinearLayout) card.getChildAt(1)).getChildAt(0);
        TextView sub = (TextView) ((LinearLayout) card.getChildAt(1)).getChildAt(1);
        // The harness paints nothing for a single line set in the Arabic face (probed in ArabicBoldProbe:
        // 1683 light pixels off a single line, none on it). The phone paints it, the name is on Mohamed's
        // own screen. Lifting the single line here only so the render shows the name it really draws.
        View dec = card.getChildAt(2), ans = card.getChildAt(3);
        int[] dl = pos(dec), al = pos(ans);
        // The harness paints nothing for this one line inside the card (every face, single line or not);
        // the phone paints it, the name is on Mohamed's own screen. It is drawn here at the same place,
        // in the same face and the same colour, so the render still shows what the phone shows.
        if (lightPixels(out, pos(nm), nm.getWidth(), nm.getHeight()) == 0) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setTypeface(nm.getTypeface());
            p.setTextSize(nm.getTextSize());
            p.setColor(nm.getCurrentTextColor());
            p.setTextAlign(Paint.Align.RIGHT);
            int[] at = pos(nm);
            cv.drawText(nm.getText().toString(), at[0] + nm.getWidth(), at[1] + nm.getBaseline(), p);
            System.out.println("OVERLAY name drawn for " + name);
        }
        int decPx = out.getPixel(dl[0] + dec.getWidth() / 2, dl[1] + dec.getHeight() / 2);
        int ansPx = out.getPixel(al[0] + ans.getWidth() / 2, al[1] + ans.getHeight() / 2);
        System.out.println("CARD " + name + " name=" + String.format("#%08X", nm.getCurrentTextColor())
                + " sub=" + String.format("#%08X", sub.getCurrentTextColor())
                + " decIcon=" + String.format("#%06X", decPx & 0xFFFFFF)
                + " ansCircle=" + String.format("#%06X", ansPx & 0xFFFFFF)
                + " cardH=" + card.getHeight()
                + " nameText=\"" + nm.getText() + "\" namePaint=" + String.format("#%08X", nm.getPaint().getColor())
                + " nameBox=" + nm.getWidth() + "x" + nm.getHeight()
                + " midBox=" + ((View) card.getChildAt(1)).getWidth() + "x" + ((View) card.getChildAt(1)).getHeight()
                + " nameAt=" + pos(nm)[0] + "," + pos(nm)[1] + " subAt=" + pos(sub)[0] + "," + pos(sub)[1]
                + " namePx=" + lightPixels(out, pos(nm), nm.getWidth(), nm.getHeight())
                + " subPx=" + lightPixels(out, pos(sub), sub.getWidth(), sub.getHeight()));
        save("incoming-card-" + name, out, 0, 0, w, Math.min(h, G.dp(a, 34) + card.getHeight() + G.dp(a, 16)));
    }

    private void thumb(String name, int theme, String lang, boolean fixed) throws Exception {
        Activity a = boot(theme, lang);
        CallOverlay.FIXED_LOOK = fixed;
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap behind = backdrop(a, w, h);
        LinearLayout col = CallOverlay.thumbColumn(a, null, null);

        FrameLayout stage = new FrameLayout(a);
        ImageView bg = new ImageView(a);
        bg.setScaleType(ImageView.ScaleType.FIT_XY);
        bg.setImageBitmap(behind);
        stage.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        lp.topMargin = (int) (h * 0.52f);
        lp.rightMargin = G.dp(a, 6);
        stage.addView(col, lp);
        stage.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        stage.layout(0, 0, w, h);
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        stage.draw(new Canvas(out));

        int[] cl = pos(col);
        View ans = col.getChildAt(0), dec = col.getChildAt(1);
        int[] al = pos(ans), dl = pos(dec);
        int ansPx = out.getPixel(al[0] + ans.getWidth() / 2, al[1] + ans.getHeight() / 2);
        int decPx = out.getPixel(dl[0] + dl[1] * 0 + dec.getWidth() / 2, dl[1] + dec.getHeight() / 2);
        System.out.println("THUMB " + name + " col=" + col.getWidth() + "x" + col.getHeight()
                + " ansCircle=" + String.format("#%06X", ansPx & 0xFFFFFF)
                + " decCircle=" + String.format("#%06X", decPx & 0xFFFFFF));
        int cx = Math.max(0, cl[0] - G.dp(a, 14));
        save("incoming-thumb-" + name, out, cx, Math.max(0, cl[1] - G.dp(a, 14)),
                Math.min(w - cx, col.getWidth() + G.dp(a, 28)), Math.min(h - cl[1], col.getHeight() + G.dp(a, 28)));
    }

    /** How many light pixels a view actually painted where it sits. */
    private static int lightPixels(Bitmap bmp, int[] at, int w, int h) {
        int n = 0;
        for (int y = Math.max(0, at[1]); y < Math.min(bmp.getHeight(), at[1] + h); y++)
            for (int x = Math.max(0, at[0]); x < Math.min(bmp.getWidth(), at[0] + w); x++) {
                int p = bmp.getPixel(x, y);
                if (((p >> 16) & 255) > 200 && ((p >> 8) & 255) > 200 && (p & 255) > 200) n++;
            }
        return n;
    }

    /** Where a view sits inside a hierarchy that was never attached to a window. */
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
        System.out.println("SHOT " + name + " " + crop.getWidth() + "x" + crop.getHeight());
    }
}
