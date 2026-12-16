package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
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

/** Two premium takes on the chosen ring screen, drawn from the app's own palette. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class UpdatePremiumShots {

    private static final int W = 822, H = 1782;

    private static Context ctx() { return RuntimeEnvironment.getApplication(); }
    private static int dp(int v) { return Math.round(v * ctx().getResources().getDisplayMetrics().density); }

    private static TextView tv(String s, float size, int color, boolean bold, int gravity) {
        TextView t = G.tv(ctx(), s, size, color);
        if (bold) t.setTypeface(com.r3.common.Loc.bold());
        t.setGravity(gravity);
        return t;
    }

    /** The frame both variants share: deep gradient, the ring, the numbers, one action, and the credit. */
    private static FrameLayout frame(View ring, String sizeLine, String live, String action, int bgTop, int bgBottom, int accent) {
        FrameLayout root = new FrameLayout(ctx());
        root.setBackground(G.grad(ctx(), 0, new int[]{bgTop, bgBottom}, accent));
        View halo = new View(ctx());
        halo.setBackground(G.grad(ctx(), 460, new int[]{0x333A7BFF, 0x00000000}, 0x00000000));
        root.addView(halo, new FrameLayout.LayoutParams(-1, dp(560)));

        LinearLayout col = new LinearLayout(ctx());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(24), dp(46), dp(24), dp(20));

        TextView title = tv("تحديث 3R Phone", 18, 0xF2FFFFFF, true, Gravity.CENTER);
        title.setLetterSpacing(0.02f);
        col.addView(title);
        TextView ver = tv("1.0.0  ←  1.0.9", 12, 0x8AFFFFFF, false, Gravity.CENTER);
        ver.setPadding(0, dp(5), 0, dp(18));
        col.addView(ver);

        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(dp(250), dp(250));
        rl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(ring, rl);

        TextView size = tv(sizeLine, 12, 0x7AFFFFFF, false, Gravity.CENTER);
        size.setPadding(0, dp(16), 0, 0);
        col.addView(size);
        TextView lv = tv(live, 13, 0xC4FFFFFF, false, Gravity.CENTER);
        lv.setPadding(0, dp(4), 0, 0);
        col.addView(lv);

        LinearLayout act = new LinearLayout(ctx());
        act.setGravity(Gravity.CENTER);
        act.setBackground(com.r3.common.G.round(ctx(), 24, 0x1AFFFFFF));
        TextView at = tv(action, 14, 0xFFFFFFFF, true, Gravity.CENTER);
        at.setPadding(dp(34), dp(12), dp(34), dp(12));
        act.addView(at);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2);
        al.topMargin = dp(22);
        al.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(act, al);

        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-1, -2);
        cl.gravity = Gravity.CENTER_VERTICAL;
        root.addView(col, cl);

        TextView credit = tv("© 2026 3R Company  ·  محمد جميل", 10, 0x55FFFFFF, false, Gravity.CENTER);
        credit.setLetterSpacing(0.03f);
        FrameLayout.LayoutParams crl = new FrameLayout.LayoutParams(-1, -2);
        crl.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        crl.bottomMargin = dp(22);
        root.addView(credit, crl);
        return root;
    }

    /** Variant 1: glass. Layered arcs, an inner shadow, a hairline highlight and a glassy percentage. */
    static final class GlassRing extends FrameLayout {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint innerShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hairline = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final RectF inner = new RectF();
        private final float f;
        private TextView pct;

        GlassRing(Context c, float fraction) {
            super(c);
            setWillNotDraw(false);
            f = fraction;
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(dp(11));
            track.setColor(0x14FFFFFF);
            innerShadow.setStyle(Paint.Style.STROKE);
            innerShadow.setStrokeWidth(dp(11));
            innerShadow.setColor(0x66000000);
            innerShadow.setMaskFilter(new BlurMaskFilter(dp(6), BlurMaskFilter.Blur.NORMAL));
            glow.setStyle(Paint.Style.STROKE);
            glow.setStrokeWidth(dp(26));
            glow.setColor(0x334C8DFF);
            glow.setMaskFilter(new BlurMaskFilter(dp(12), BlurMaskFilter.Blur.NORMAL));
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(dp(11));
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setShader(new SweepGradient(0, 0, new int[]{0xFF2E6BE6, 0xFF6FA8FF, 0xFFB7D3FF}, null));
            hairline.setStyle(Paint.Style.STROKE);
            hairline.setStrokeWidth(dp(1.6f));
            hairline.setColor(0x99FFFFFF);
            hairline.setStrokeCap(Paint.Cap.ROUND);

            LinearLayout box2 = new LinearLayout(c);
            box2.setOrientation(LinearLayout.VERTICAL);
            box2.setGravity(Gravity.CENTER);
            pct = tv("63%", 46, 0xFFFFFFFF, true, Gravity.CENTER);
            pct.setLetterSpacing(-0.02f);
            pct.getPaint().setShader(new LinearGradient(0, 0, 0, dp(52), 0xFFFFFFFF, 0xCCBBD4FF, Shader.TileMode.CLAMP));
            box2.addView(pct);
            addView(box2, new FrameLayout.LayoutParams(-1, -1));
        }

        private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

        @Override protected void onDraw(Canvas c) {
            float pad = dp(20);
            float r = Math.min(getWidth(), getHeight()) / 2f - pad;
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            box.set(cx - r, cy - r, cx + r, cy + r);
            inner.set(box); inner.inset(dp(3), dp(3));
            c.drawArc(box, 0, 360, false, track);
            c.drawArc(inner, 0, 360, false, innerShadow);       // depth inside the groove
            float sweep = 360f * f;
            c.drawArc(box, -90, sweep, false, glow);
            c.drawArc(box, -90, sweep, false, arc);
            c.drawArc(inner, -90, sweep, false, hairline);      // the thin highlight along the top of the arc
        }
    }

    /** Variant 2: brushed metal. A bevelled ring, a specular tip, and a metallic percentage. */
    static final class MetalRing extends FrameLayout {
        private final Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint spec = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final RectF inner = new RectF();
        private final float f;

        MetalRing(Context c, float fraction) {
            super(c);
            setWillNotDraw(false);
            f = fraction;
            base.setStyle(Paint.Style.STROKE);
            base.setStrokeWidth(dp(13));
            base.setColor(0x18FFFFFF);
            shade.setStyle(Paint.Style.STROKE);
            shade.setStrokeWidth(dp(4));
            shade.setColor(0x88000000);
            shade.setMaskFilter(new BlurMaskFilter(dp(4), BlurMaskFilter.Blur.NORMAL));
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(dp(13));
            arc.setStrokeCap(Paint.Cap.BUTT);
            spec.setStyle(Paint.Style.STROKE);
            spec.setStrokeWidth(dp(3));
            spec.setColor(0xFFFFFFFF);
            spec.setStrokeCap(Paint.Cap.ROUND);

            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            TextView pct = tv("63%", 44, 0xFFFFFFFF, true, Gravity.CENTER);
            pct.getPaint().setShader(new LinearGradient(0, 0, 0, dp(50), 0xFFFFFFFF, 0x998FB8FF, Shader.TileMode.CLAMP));
            TextView sub = tv("من 21.7 MB", 11, 0x7AFFFFFF, false, Gravity.CENTER);
            col.addView(pct);
            col.addView(sub);
            addView(col, new FrameLayout.LayoutParams(-1, -1));
        }

        private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

        @Override protected void onDraw(Canvas c) {
            float pad = dp(22);
            float r = Math.min(getWidth(), getHeight()) / 2f - pad;
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            box.set(cx - r, cy - r, cx + r, cy + r);
            inner.set(box); inner.inset(dp(4), dp(4));
            c.drawArc(box, 0, 360, false, base);
            c.drawArc(inner, 0, 360, false, shade);             // bevelled edge
            float sweep = 360f * f;
            arc.setShader(new SweepGradient(cx, cy, new int[]{0xFF1F4FB8, 0xFF4C8DFF, 0xFFCFE2FF, 0xFF4C8DFF},
                    new float[]{0f, 0.35f, 0.5f, 1f}));
            c.drawArc(box, -90, sweep, false, arc);
            c.drawArc(inner, -90, Math.max(0f, sweep - 2f), false, spec);   // specular line inside the arc
            c.drawCircle(cx + (float) Math.cos(Math.toRadians(-90 + sweep)) * r,
                    cy + (float) Math.sin(Math.toRadians(-90 + sweep)) * r, dp(4.5f), spec);
        }
    }


    /**
     * Concept C in crystal: a cut stone instead of liquid. The fill reads as light coming through
     * facets - a bright table at the surface, faceted edges catching white, and a refraction streak.
     */
    static final class GemOrb extends FrameLayout {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint facet = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path stone = new Path();
        private final float f;

        GemOrb(Context c, float fraction) {
            super(c);
            setWillNotDraw(false);
            f = fraction;
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(dp(2f));
            edge.setColor(0x66FFFFFF);
            facet.setStyle(Paint.Style.STROKE);
            facet.setStrokeWidth(dp(1.2f));
            facet.setColor(0x2EFFFFFF);
            shine.setStyle(Paint.Style.STROKE);
            shine.setStrokeWidth(dp(6f));
            shine.setColor(0x55FFFFFF);
            shine.setMaskFilter(new BlurMaskFilter(dp(8), BlurMaskFilter.Blur.NORMAL));
            glow.setColor(0x224C8DFF);
            glow.setMaskFilter(new BlurMaskFilter(dp(26), BlurMaskFilter.Blur.NORMAL));

            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            TextView pct = tv("63%", 40, 0xFFFFFFFF, true, Gravity.CENTER);
            pct.setShadowLayer(dp(10), 0, dp(2), 0xB3000A18);
            col.addView(pct);
            addView(col, new FrameLayout.LayoutParams(-1, -1));
        }

        private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

        private void buildStone() {
            stone.reset();
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - dp(26);
            int sides = 8;
            for (int i = 0; i < sides; i++) {
                double a = Math.toRadians(-90 + i * 360.0 / sides);
                float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
                if (i == 0) stone.moveTo(x, y); else stone.lineTo(x, y);
            }
            stone.close();
        }

        @Override protected void onDraw(Canvas c) {
            buildStone();
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - dp(26);
            c.drawCircle(cx, cy, r * 1.02f, glow);

            c.save();
            c.clipPath(stone);
            float level = cy + r - 2 * r * f;
            // the stone body
            fill.setShader(new LinearGradient(0, cy - r, 0, cy + r, 0x33101C36, 0x66101C36, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, getWidth(), getHeight(), fill);
            // light through the filled part: bright at the surface, deep below
            fill.setShader(new LinearGradient(0, level, 0, cy + r, 0xE6CFE6FF, 0xCC3D74E0, Shader.TileMode.CLAMP));
            c.drawRect(0, level, getWidth(), getHeight(), fill);
            // the surface of the light itself
            Paint surface = new Paint(Paint.ANTI_ALIAS_FLAG);
            surface.setColor(0xFFFFFFFF);
            surface.setMaskFilter(new BlurMaskFilter(dp(5), BlurMaskFilter.Blur.NORMAL));
            c.drawRect(0, level - dp(1.5f), getWidth(), level + dp(1.5f), surface);
            // a refraction streak across the stone
            Path streak = new Path();
            streak.moveTo(cx - r * 0.75f, cy + r);
            streak.lineTo(cx + r * 0.1f, cy - r);
            streak.lineTo(cx + r * 0.42f, cy - r);
            streak.lineTo(cx - r * 0.42f, cy + r);
            streak.close();
            Paint refr = new Paint(Paint.ANTI_ALIAS_FLAG);
            refr.setColor(0x22FFFFFF);
            c.drawPath(streak, refr);
            c.restore();

            // cut facets: each sector gets its own light, alternating so the stone reads as cut
            for (int i = 0; i < 8; i++) {
                double a1 = Math.toRadians(-90 + i * 360.0 / 8);
                double a2 = Math.toRadians(-90 + (i + 1) * 360.0 / 8);
                Path tri = new Path();
                tri.moveTo(cx, cy);
                tri.lineTo(cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r);
                tri.lineTo(cx + (float) Math.cos(a2) * r, cy + (float) Math.sin(a2) * r);
                tri.close();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(i % 2 == 0 ? 0x14FFFFFF : 0x08000000);
                c.drawPath(tri, p);
            }
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(-90 + i * 360.0 / 8);
                c.drawLine(cx, cy, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, facet);
            }
            c.drawPath(stone, edge);
            c.drawArc(new RectF(cx - r * 0.9f, cy - r * 0.9f, cx + r * 0.9f, cy + r * 0.9f), 200, 70, false, shine);
        }
    }

    @Test public void crystal() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().putString("lang", "ar").apply();
        save(frame(new GemOrb(ctx(), 0.63f), "13.7 / 21.7 MB", "2.4 MB/s  •  باقي 4 ثواني", "إلغاء",
                0xFF05080F, 0xFF0C1220, 0xFF4C8DFF), "orb-crystal");
    }

    @Test public void glass() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().putString("lang", "ar").apply();
        save(frame(new GlassRing(ctx(), 0.63f), "13.7 / 21.7 MB", "2.4 MB/s  •  باقي 4 ثواني", "إلغاء",
                0xFF070C18, 0xFF111A2E, 0xFF4C8DFF), "ring-glass");
    }

    @Test public void metal() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().putString("lang", "ar").apply();
        save(frame(new MetalRing(ctx(), 0.63f), "13.7 / 21.7 MB", "2.4 MB/s  •  باقي 4 ثواني", "إلغاء",
                0xFF05080F, 0xFF0C1220, 0xFF4C8DFF), "ring-metal");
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
