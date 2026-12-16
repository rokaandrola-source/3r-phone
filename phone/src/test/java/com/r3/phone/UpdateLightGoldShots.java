package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import com.r3.common.G;

/** Two directions: a calm light screen with one sage accent, and a restrained gold one. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class UpdateLightGoldShots {

    private static final int W = 822, H = 1782;
    private static final String CREDIT = "© 2026 3R Company · Mohamed Gamil · All rights reserved";
    private static final int SAGE = 0xFF6E8F7B;

    private static Context ctx() { return RuntimeEnvironment.getApplication(); }
    private static int dp(float v) { return Math.round(v * ctx().getResources().getDisplayMetrics().density); }

    private static TextView tv(String s, float size, int color, boolean bold, int gravity) {
        TextView t = G.tv(ctx(), s, size, color);
        if (bold) t.setTypeface(com.r3.common.Loc.bold());
        t.setGravity(gravity);
        return t;
    }

    private static TextView card(String value, String label, int valueColor, int labelColor, int bg, int stroke) {
        LinearLayout c = new LinearLayout(ctx());
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(10), dp(14), dp(10), dp(14));
        c.setBackground(G.grad(ctx(), 18, new int[]{bg, bg}, stroke));
        c.addView(tv(value, 15, valueColor, true, Gravity.CENTER));
        TextView l = tv(label, 11, labelColor, false, Gravity.CENTER);
        l.setPadding(0, dp(4), 0, 0);
        c.addView(l);
        return (TextView) c.getChildAt(0);
    }

    private static LinearLayout statCard(String value, String label, int valueColor, int labelColor, int bg, int stroke) {
        LinearLayout c = new LinearLayout(ctx());
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(10), dp(14), dp(10), dp(14));
        c.setBackground(G.grad(ctx(), 18, new int[]{bg, bg}, stroke));
        c.addView(tv(value, 15, valueColor, true, Gravity.CENTER));
        TextView l = tv(label, 11, labelColor, false, Gravity.CENTER);
        l.setPadding(0, dp(4), 0, 0);
        c.addView(l);
        return c;
    }

    private static FrameLayout frame(boolean light, View indicator, View stats, String action) {
        FrameLayout root = new FrameLayout(ctx());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);      // this screen is English
        root.setBackgroundColor(light ? 0xFFF6F7F6 : 0xFF0A0A0B);

        LinearLayout col = new LinearLayout(ctx());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(26), dp(54), dp(26), dp(24));

        TextView title = tv("Updating 3R Phone", 19, light ? 0xFF1B211D : 0xFFF2E8D2, true, Gravity.CENTER);
        col.addView(title);
        TextView ver = tv("1.0.0  \u2192  1.0.9", 12, light ? 0xFF8A938C : 0xFF8C7A55, false, Gravity.CENTER);
        ver.setTextDirection(View.TEXT_DIRECTION_LTR);   // old version to new, left to right
        ver.setPadding(0, dp(6), 0, dp(26));
        col.addView(ver);

        LinearLayout cardBox = new LinearLayout(ctx());
        cardBox.setGravity(Gravity.CENTER);
        cardBox.setBackground(G.grad(ctx(), 26, new int[]{light ? 0xFFFFFFFF : 0xFF121112, light ? 0xFFFFFFFF : 0xFF121112}, light ? 0x00000000 : 0xFF2A2418));
        cardBox.setPadding(dp(14), dp(18), dp(14), dp(18));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(dp(268), dp(268));
        il.gravity = Gravity.CENTER_HORIZONTAL;
        cardBox.addView(indicator, il);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(cardBox, bl);

        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(18);
        col.addView(stats, sl);

        LinearLayout act = new LinearLayout(ctx());
        act.setGravity(Gravity.CENTER);
        act.setBackground(G.grad(ctx(), 26, new int[]{light ? SAGE : 0xFF121112, light ? SAGE : 0xFF121112}, light ? SAGE : 0xFFB08D3F));
        TextView at = tv(action, 14, light ? 0xFFFFFFFF : 0xFFE8CD8F, true, Gravity.CENTER);
        at.setPadding(dp(38), dp(13), dp(38), dp(13));
        act.addView(at);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2);
        al.topMargin = dp(26);
        al.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(act, al);

        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-1, -2);
        cl.gravity = Gravity.CENTER_VERTICAL;
        root.addView(col, cl);

        TextView credit = tv(CREDIT, 10, light ? 0xFFA6ADA8 : 0xFF7A6C4C, false, Gravity.CENTER);
        FrameLayout.LayoutParams crl = new FrameLayout.LayoutParams(-1, -2);
        crl.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        crl.bottomMargin = dp(22);
        root.addView(credit, crl);
        return root;
    }


    /** One card, three rows: label on the right, value on the left, hairlines between. Nothing wraps. */
    private static LinearLayout statRows(boolean light) {
        LinearLayout card = new LinearLayout(ctx());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(G.grad(ctx(), 20,
                new int[]{light ? 0xFFFFFFFF : 0xFF121112, light ? 0xFFFFFFFF : 0xFF121112},
                light ? 0x00000000 : 0xFF2A2418));
        card.setPadding(dp(18), dp(4), dp(18), dp(4));
        card.addView(statRow("Downloaded", "13.7 / 21.7 MB", light, false));
        card.addView(statRow("Speed", "2.4 MB/s", light, true));
        card.addView(statRow("Remaining", "4s", light, false));
        return card;
    }

    private static LinearLayout statRow(String label, String value, boolean light, boolean divider) {
        LinearLayout row = new LinearLayout(ctx());
        row.setOrientation(LinearLayout.VERTICAL);
        if (divider) {
            View line = new View(ctx());
            line.setBackgroundColor(light ? 0xFFEDEFEE : 0xFF2A2418);
            row.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        LinearLayout inner = new LinearLayout(ctx());
        inner.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(0, dp(13), 0, dp(13));
        TextView l = tv(label, 12, light ? 0xFF8A938C : 0xFF8C7A55, false, Gravity.START | Gravity.CENTER_VERTICAL);
        inner.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView v = tv(value, 15, light ? 0xFF1B211D : 0xFFF2E8D2, true, Gravity.END | Gravity.CENTER_VERTICAL);
        v.setTextDirection(View.TEXT_DIRECTION_LTR);
        inner.addView(v);
        row.addView(inner, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private static LinearLayout stats(boolean light) {
        LinearLayout row = new LinearLayout(ctx());
        row.setGravity(Gravity.CENTER);
        int bg = light ? 0xFFFFFFFF : 0xFF121112, stroke = light ? 0x00000000 : 0xFF2A2418;
        int v = light ? 0xFF1B211D : 0xFFF2E8D2, l = light ? 0xFF8A938C : 0xFF8C7A55;
        LinearLayout a = statCard("13.7 / 21.7 MB", "المحمّل", v, l, bg, stroke);
        LinearLayout b = statCard("2.4 MB/s", "السرعة", v, l, bg, stroke);
        LinearLayout c = statCard("4s", "الباقي", v, l, bg, stroke);
        for (LinearLayout x : new LinearLayout[]{a, b, c}) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
            p.setMargins(dp(5), 0, dp(5), 0);
            row.addView(x, p);
        }
        return row;
    }

    /** Light: fine ticks around a hairline ring, filled in sage. Precise, no glow. */
    static final class TickRing extends FrameLayout {
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint done = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint idle = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float f;
        TickRing(Context c, float fraction) {
            super(c);
            setWillNotDraw(false);
            f = fraction;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(1f));
            ring.setColor(0xFFE4E7E5);
            done.setStyle(Paint.Style.STROKE);
            done.setStrokeWidth(dp(2f));
            done.setStrokeCap(Paint.Cap.ROUND);
            done.setColor(SAGE);
            idle.setStyle(Paint.Style.STROKE);
            idle.setStrokeWidth(dp(2f));
            idle.setStrokeCap(Paint.Cap.ROUND);
            idle.setColor(0xFFDDE1DE);
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            TextView pct = tv("63%", 44, 0xFF1B211D, true, Gravity.CENTER);
            pct.setLetterSpacing(-0.02f);
            col.addView(pct);
            addView(col, new FrameLayout.LayoutParams(-1, -1));
        }
        private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
        @Override protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - dp(18);
            c.drawCircle(cx, cy, r, ring);
            int n = 72;
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(-90 + i * 360.0 / n);
                float inner = r - dp(11), outer = r - dp(3);
                float x1 = cx + (float) Math.cos(a) * inner, y1 = cy + (float) Math.sin(a) * inner;
                float x2 = cx + (float) Math.cos(a) * outer, y2 = cy + (float) Math.sin(a) * outer;
                boolean on = (float) i / (n - 1) <= f;
                c.drawLine(x1, y1, x2, y2, on ? done : idle);
            }
        }
    }

    /** Gold: a brushed band with a single soft sheen, and a serif percentage. */
    static final class GoldRing extends FrameLayout {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float f;
        GoldRing(Context c, float fraction) {
            super(c);
            setWillNotDraw(false);
            f = fraction;
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(dp(9));
            track.setColor(0x14FFFFFF);
            band.setStyle(Paint.Style.STROKE);
            band.setStrokeWidth(dp(9));
            sheen.setStyle(Paint.Style.STROKE);
            sheen.setStrokeWidth(dp(2));
            sheen.setColor(0x66FFF3D0);
            sheen.setMaskFilter(new BlurMaskFilter(dp(3), BlurMaskFilter.Blur.NORMAL));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            TextView pct = tv("63%", 42, 0xFFFFFFFF, false, Gravity.CENTER);
            pct.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL));
            pct.getPaint().setShader(new LinearGradient(0, 0, 0, dp(48), 0xFFFBF0D2, 0xFFC9A227, Shader.TileMode.CLAMP));
            col.addView(pct);
            addView(col, new FrameLayout.LayoutParams(-1, -1));
        }
        private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
        @Override protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - dp(20);
            RectF box = new RectF(cx - r, cy - r, cx + r, cy + r);
            c.drawArc(box, 0, 360, false, track);
            float sweep = 360f * f;
            band.setShader(new SweepGradient(cx, cy,
                    new int[]{0xFF8C6B1F, 0xFFC9A227, 0xFFF6E3B0, 0xFFC9A227, 0xFF8C6B1F},
                    new float[]{0f, 0.25f, 0.5f, 0.75f, 1f}));
            band.setStrokeCap(Paint.Cap.ROUND);
            c.drawArc(box, -90, sweep, false, band);
            c.drawArc(box, -90, Math.max(0f, sweep - 1.5f), false, sheen);
        }
    }

    @Test public void light() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().putString("lang", "ar").apply();
        save(frame(true, new TickRing(ctx(), 0.63f), statRows(true), "Cancel"), "update-light-en");
    }

    @Test public void gold() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().putString("lang", "ar").apply();
        save(frame(false, new GoldRing(ctx(), 0.63f), statRows(false), "Cancel"), "update-gold-en");
    }

    private static void save(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File out = new File("/tmp/study/" + name + ".png");
        File p = out.getParentFile();
        if (p != null) p.mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }
}
