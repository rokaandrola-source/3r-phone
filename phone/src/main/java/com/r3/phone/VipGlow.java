package com.r3.phone;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.view.animation.LinearInterpolator;

import com.r3.common.G;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * The VIP row's border: a gold shine that travels along it, slowly and quietly.
 *
 * <p>One animator drives every row on screen - not one per row - and it only invalidates the rows
 * themselves, never the list. The gradient is built once per size and moved with a matrix, so a
 * frame costs two rounded rectangles and no allocation. When the phone has animations switched off
 * the border is plain gold and no animator runs at all.</p>
 */
final class VipGlow extends Drawable {

    private static final long CYCLE = 2800;          // one slow pass of the shine
    private static final ArrayList<WeakReference<VipGlow>> LIVE = new ArrayList<>();
    private static ValueAnimator anim;
    private static float phase;
    private static boolean still;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final RectF washBox = new RectF();
    private final RectF inner = new RectF();
    private final Path ring = new Path();
    private final Matrix shift = new Matrix();
    private final float radius;
    private final float stroke;
    private final float sidePad, topPad, bottomPad, band;
    private LinearGradient shine;
    private float shineSpan;

    private final boolean vip;

    private VipGlow(Context c, boolean vip) {
        this.vip = vip;
        radius = G.dp(c, 16);
        stroke = Math.max(1f, G.dp(c, 1.5f));
        // The line sits on the row's own edge: the only margin is half the stroke, so the stroke
        // fills the outermost pixels and no tint is left outside it on any side.
        band = Math.max(1f, G.dp(c, 1.5f));
        sidePad = 0;
        topPad = 0;
        bottomPad = 0;
        fill.setColor(vip ? 0x2ED9AE4A : 0x24FF453A);
        line.setStyle(Paint.Style.FILL);
        line.setColor(vip ? 0xFFC9A227 : 0x66C0392B);
        shinePaint.setStyle(Paint.Style.STROKE);
        shinePaint.setStrokeWidth(stroke);
        LIVE.add(new WeakReference<>(this));
    }

    static Drawable make(Context c, boolean vip) { return new VipGlow(c, vip); }

    /** Starts the one animator, unless the phone asked for no animations. */
    static void start(Context c) {
        still = animationsOff(c);
        if (still) { stop(); return; }
        if (anim != null) { if (!anim.isStarted()) anim.start(); return; }
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(CYCLE);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> { phase = (Float) a.getAnimatedValue(); redraw(); });
        anim.start();
    }

    static void stop() {
        if (anim != null) { anim.cancel(); anim = null; }
    }

    /** A held frame, for a still render of the shine. */
    static void holdAt(float p) { phase = p; redraw(); }

    private static boolean animationsOff(Context c) {
        try {
            return Settings.Global.getFloat(c.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (Exception e) {
            return false;
        }
    }

    private static void redraw() {
        for (int i = LIVE.size() - 1; i >= 0; i--) {
            VipGlow d = LIVE.get(i).get();
            if (d == null) LIVE.remove(i);
            else d.invalidateSelf();
        }
    }

    @Override public void draw(Canvas cv) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) return;
        // The tint fills the row edge to edge; the line is a ring drawn on top of it, exactly the
        // outermost band of the row. Nothing of the tint is left outside the line, and because the
        // ring is filled rather than stroked there is no half-outside-the-bounds to be clipped.
        box.set(b.left, b.top, b.right, b.bottom);
        cv.drawRoundRect(box, radius, radius, fill);
        if (box.width() <= band * 2 + 2 || box.height() <= band * 2 + 2) return;
        inner.set(box.left + band, box.top + band, box.right - band, box.bottom - band);
        ring.reset();
        ring.setFillType(Path.FillType.EVEN_ODD);
        ring.addRoundRect(box, radius, radius, Path.Direction.CW);
        ring.addRoundRect(inner, Math.max(0, radius - band), Math.max(0, radius - band), Path.Direction.CCW);
        line.setColor(vip ? 0xFFC9A227 : 0x66C0392B);
        cv.drawPath(ring, line);
        if (!still && vip) {
            // The glint is a light band inside the ring only: the ring path is the clip, so not one
            // pixel of it can land on the tint or the row. Its angle turns with time, so the light
            // travels round the border once every cycle, and it changes colour, never thickness.
            float cx = box.centerX(), cy = box.centerY();
            float span = (float) Math.hypot(box.width(), box.height());
            if (shine == null || shineSpan != span) {
                shine = new LinearGradient(cx - span / 2f, cy, cx + span / 2f, cy,
                        new int[]{0x00FFE08A, 0x88FFE08A, 0x00FFE08A},
                        new float[]{0.30f, 0.5f, 0.70f}, Shader.TileMode.CLAMP);
                shineSpan = span;
            }
            shift.setRotate(phase * 360f, cx, cy);
            shine.setLocalMatrix(shift);
            shinePaint.setStyle(Paint.Style.FILL);
            shinePaint.setShader(shine);
            cv.drawPath(ring, shinePaint);
        }
    }

    @Override public void setAlpha(int alpha) {
        fill.setAlpha(alpha);
        line.setAlpha(alpha);
    }

    @Override public void setColorFilter(ColorFilter cf) {
        fill.setColorFilter(cf);
        line.setColorFilter(cf);
    }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
