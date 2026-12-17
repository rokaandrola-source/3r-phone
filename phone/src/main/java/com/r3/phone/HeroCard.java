package com.r3.phone;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.provider.Settings;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * The developer card: a calm premium surface in the sage family with a slow specular sweep.
 * The sweep is one cheap gradient drawn per frame; when the system has animations turned off
 * the card simply sits still with the same look.
 */
final class HeroCard extends View {

    private static final int[] BASE = {0xFF4F7E6F, 0xFF3D6157, 0xFF2E4A42};

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float radius, phase;
    private ValueAnimator anim;

    HeroCard(Context c, float radiusDp) {
        super(c);
        radius = radiusDp * c.getResources().getDisplayMetrics().density;
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1f, c.getResources().getDisplayMetrics().density));
        edge.setColor(0x40FFFFFF);
    }

    /** 0..1 across one sweep. Set by hand in the screenshot test so a still can pick the shine. */
    void setPhase(float p) { phase = p; invalidate(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        box.set(0, 0, w, h);
    }

    @Override protected void onDraw(Canvas c) {
        if (box.isEmpty()) return;
        // base: deep sage, drifting very slowly so the surface is alive but never busy
        float drift = (float) Math.sin(phase * Math.PI * 2) * 0.05f;
        fill.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom, BASE,
                new float[]{0f, 0.55f + drift, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, radius, radius, fill);

        // specular sweep: one soft band of light travelling across the card
        float x = box.left - box.width() * 0.5f + phase * (box.width() * 2f);
        gloss.setShader(new LinearGradient(x - box.width() * 0.32f, box.top,
                x + box.width() * 0.32f, box.bottom,
                new int[]{0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(box, radius, radius, gloss);

        // a soft highlight along the top edge, the way light sits on a polished surface
        gloss.setShader(new LinearGradient(0, box.top, 0, box.top + box.height() * 0.55f,
                0x26FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, radius, radius, gloss);

        c.drawRoundRect(new RectF(box.left + 1, box.top + 1, box.right - 1, box.bottom - 1),
                radius, radius, edge);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); start(); }

    @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }

    private boolean motionOn() {
        try {
            return Settings.Global.getFloat(getContext().getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f;
        } catch (Exception e) { return true; }
    }

    private void start() {
        if (anim != null || !motionOn()) return;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(6500);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> setPhase((float) a.getAnimatedValue()));
        anim.start();
    }

    private void stop() {
        if (anim != null) { anim.cancel(); anim = null; }
    }
}
