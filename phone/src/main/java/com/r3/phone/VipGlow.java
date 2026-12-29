package com.r3.phone;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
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
    private final Matrix shift = new Matrix();
    private final float radius;
    private final float stroke;
    private final float sidePad, topPad, bottomPad;
    private LinearGradient shine;
    private float shineSpan;

    private final boolean vip;

    private VipGlow(Context c, boolean vip) {
        this.vip = vip;
        radius = G.dp(c, 16);
        stroke = Math.max(1f, G.dp(c, 1.5f));
        sidePad = G.dp(c, 3);
        topPad = G.dp(c, 2);
        bottomPad = G.dp(c, 4);
        fill.setColor(vip ? 0x2ED9AE4A : 0x24FF453A);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(stroke);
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
        float half = stroke / 2f;
        // The border keeps its own margin inside whatever bounds the row gives it, so it can never
        // be drawn on the row's last pixels where the hairline between rows is painted.
        box.set(b.left + sidePad + half, b.top + topPad + half,
                b.right - sidePad - half, b.bottom - bottomPad - half);
        if (box.width() <= 0 || box.height() <= 0) return;
        // The tint itself still covers the row from top to bottom; only the line keeps a margin.
        washBox.set(b.left + sidePad, b.top, b.right - sidePad, b.bottom);
        cv.drawRoundRect(washBox, radius, radius, fill);
        // The border itself is one solid gold line, drawn whole: no part of it can fade into the
        // row, which is what made it look broken. The shine is a separate, additive pass on top of
        // that line, so the line is continuous whatever the shine is doing.
        cv.drawRoundRect(box, radius, radius, line);
        if (!still && vip) {
            float span = b.width() + b.height();
            if (shine == null || shineSpan != span) {
                // A long, soft lift inside the line itself: the same colour, only a little
                // brighter, so the stroke keeps one weight from end to end. No hard edge anywhere,
                // and nothing that can read as a thicker or thinner piece of border.
                shine = new LinearGradient(0, 0, span, 0,
                        new int[]{0x00F0D488, 0x40F0D488, 0x00F0D488},
                        new float[]{0.06f, 0.5f, 0.94f}, Shader.TileMode.MIRROR);
                shineSpan = span;
            }
            // The band starts off the left edge and sweeps past the right one: a slow pass, not a
            // flicker.
            shift.setTranslate(phase * span * 2f - span * 0.5f, 0);
            shine.setLocalMatrix(shift);
            shinePaint.setShader(shine);
            cv.drawRoundRect(box, radius, radius, shinePaint);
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
