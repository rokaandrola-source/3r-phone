package com.r3.phone;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.provider.Settings;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * A few gold glints around the developer card: four-pointed star sparkles and small dots.
 * Each one twinkles on its own slow offset, so the card never pulses as a whole.
 * With animations off they sit at their dim state and nothing moves.
 */
final class Sparkles extends View {

    /** Fixed when a screenshot test wants a still; null means animate normally. */
    static Float PHASE = null;

    // x, y (fractions of the card), kind (0 = dot, 1 = star), size in dp, offset 0..1
    private static final float[][] GLINTS = {
            {0.090f, 0.14f, 1f, 11f, 0.00f},
            {0.050f, 0.62f, 0f, 3.2f, 0.35f},
            {0.930f, 0.26f, 1f, 9f, 0.55f},
            {0.865f, 0.09f, 0f, 2.8f, 0.18f},
            {0.200f, 0.045f, 1f, 7f, 0.72f},
            {0.800f, 0.55f, 0f, 3.0f, 0.90f},
            {0.105f, 0.895f, 1f, 6f, 0.44f},
            {0.900f, 0.845f, 1f, 8f, 0.66f},
            {0.330f, -0.020f, 0f, 2.8f, 0.12f},
            {0.700f, -0.035f, 1f, 6f, 0.80f},
    };

    private final Paint star = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private ValueAnimator anim;
    private float phase;

    Sparkles(Context c) { super(c); }

    private boolean motionOn() {
        try {
            return Settings.Global.getFloat(getContext().getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f;
        } catch (Exception e) { return true; }
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        boolean still = PHASE != null;
        float t = still ? PHASE : phase;
        boolean moving = still || motionOn();

        for (float[] g : GLINTS) {
            float bright;
            if (!moving) {
                bright = 0.45f;                          // reduce-motion: dim and static
            } else {
                float f = (t + g[4]) % 1f;
                float pulse = f < 0.5f ? (float) Math.pow(Math.sin(Math.PI * f * 2f), 2.0) : 0f;
                bright = 0.48f + 0.52f * pulse;          // always present, each catches light in turn
            }
            if (bright <= 0.02f) continue;
            float x = g[0] * w, y = g[1] * h, r = g[3] * d;
            int a = (int) (255 * Math.min(1f, bright));
            int core = (a << 24) | 0x00FFD873;

            // soft halo
            glow.setShader(new RadialGradient(x, y, r * 2.6f,
                    (int) (a * 0.5f) << 24 | 0x00F5D97E, 0x00F2D98A, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r * 2.6f, glow);

            if (g[2] == 1f) {
                // four-pointed star: two pinched spikes crossed
                shape.reset();
                shape.moveTo(x, y - r * 1.9f);
                shape.quadTo(x + r * 0.22f, y - r * 0.22f, x + r * 1.9f, y);
                shape.quadTo(x + r * 0.22f, y + r * 0.22f, x, y + r * 1.9f);
                shape.quadTo(x - r * 0.22f, y + r * 0.22f, x - r * 1.9f, y);
                shape.quadTo(x - r * 0.22f, y - r * 0.22f, x, y - r * 1.9f);
                shape.close();
                star.setStyle(Paint.Style.FILL);
                star.setShader(null);
                star.setColor((Math.min(255, (int) (a * 1.15f)) << 24) | 0x00FFD259);
                c.drawPath(shape, star);
                // the bright catch at the centre of the glint
                star.setColor((a << 24) | 0x00FFF3C9);
                c.drawCircle(x, y, r * 0.30f, star);
            } else {
                star.setStyle(Paint.Style.FILL);
                star.setShader(null);
                star.setColor((Math.min(255, (int) (a * 1.2f)) << 24) | 0x00FFD259);
                c.drawCircle(x, y, r, star);
            }
        }
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); start(); }

    @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }

    private void start() {
        if (anim != null || !motionOn()) return;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(7000);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> { phase = (float) a.getAnimatedValue(); invalidate(); });
        anim.start();
    }

    private void stop() { if (anim != null) { anim.cancel(); anim = null; } }
}
