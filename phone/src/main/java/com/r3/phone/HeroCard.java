package com.r3.phone;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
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
    private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint goldHair = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint goldGloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF inner = new RectF();
    private final Path ring = new Path();
    private final Path outerPath = new Path();
    private final Path innerPath = new Path();
    private final Path crown = new Path();
    /** Emblem on the frame: 0 = crown (default), 1 = eagle. Switched by hand for comparison shots. */
    static int EMBLEM = 0;
    private final RectF box = new RectF();
    private float radius, phase;
    private ValueAnimator anim;

    HeroCard(Context c, float radiusDp) {
        super(c);
        radius = radiusDp * c.getResources().getDisplayMetrics().density;
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1f, c.getResources().getDisplayMetrics().density));
        edge.setColor(0x40FFFFFF);
        float d = c.getResources().getDisplayMetrics().density;
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(Math.max(2f, 2f * d));
        goldHair.setStyle(Paint.Style.STROKE);
        goldHair.setStrokeWidth(Math.max(1f, d));
        goldGloss.setStyle(Paint.Style.STROKE);
        goldGloss.setStrokeWidth(Math.max(2f, 2f * d));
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

        // VIP frame: two gold lines, a warm-to-deep metal gradient, and the same sweep catching it
        float d = getResources().getDisplayMetrics().density;
        float o = Math.max(2f, 2f * d) / 2f;
        RectF outerRect = new RectF(box.left + o, box.top + o, box.right - o, box.bottom - o);
        gold.setStyle(Paint.Style.STROKE);
        gold.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                new int[]{0xFFF2E2A8, 0xFFC8A24A, 0xFF8C6B21},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(outerRect, radius, radius, gold);
        // inlaid relief: light along the top-left, shadow along the bottom-right, blended smoothly
        Paint reliefHi = new Paint(Paint.ANTI_ALIAS_FLAG);
        reliefHi.setStyle(Paint.Style.STROKE);
        reliefHi.setStrokeWidth(gold.getStrokeWidth());
        reliefHi.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                new int[]{0xB3FFF3CC, 0x00FFF3CC}, null, Shader.TileMode.CLAMP));
        Paint reliefLo = new Paint(Paint.ANTI_ALIAS_FLAG);
        reliefLo.setStyle(Paint.Style.STROKE);
        reliefLo.setStrokeWidth(gold.getStrokeWidth());
        reliefLo.setShader(new LinearGradient(box.right, box.bottom, box.left, box.top,
                new int[]{0xB36B4F16, 0x006B4F16}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(outerRect, radius, radius, reliefHi);
        c.drawRoundRect(outerRect, radius, radius, reliefLo);

        float i = 4f * d;
        inner.set(box.left + i, box.top + i, box.right - i, box.bottom - i);
        goldHair.setColor(0x99F2E2A8);
        c.drawRoundRect(inner, radius - i * 0.6f, radius - i * 0.6f, goldHair);

        // the specular band travels across the gold ring too, so the metal catches the light once a cycle
        outerPath.reset();
        outerPath.addRoundRect(outerRect, radius, radius, Path.Direction.CW);
        innerPath.reset();
        innerPath.addRoundRect(inner, radius - i * 0.6f, radius - i * 0.6f, Path.Direction.CW);
        ring.reset();
        ring.op(outerPath, innerPath, Path.Op.DIFFERENCE);
        goldGloss.setShader(new LinearGradient(x - box.width() * 0.32f, box.top,
                x + box.width() * 0.32f, box.bottom,
                new int[]{0x00FFF4CC, 0x88FFF4CC, 0x00FFF4CC}, new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        int save = c.save();
        c.clipPath(ring);
        c.drawRect(box, goldGloss);
        c.restoreToCount(save);

        // the crest now lives in GoldEmblem, standing on the frame in the parent layout
    }

    /** Cast-metal treatment: drop shadow, gradient body, bevel highlight and shadow, specular point. */
    private void relief(Canvas c, Path p, float d) {
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setStyle(Paint.Style.FILL);
        int[] al = {0x40000000, 0x2A000000, 0x18000000};
        for (int i = 0; i < 3; i++) {
            sh.setColor(al[i]);
            c.save();
            c.translate(2.0f * d * (1 + i * 0.55f), 2.8f * d * (1 + i * 0.55f));
            c.drawPath(p, sh);
            c.restore();
        }
        gold.setStyle(Paint.Style.FILL);
        c.drawPath(p, gold);

        Paint bev = new Paint(Paint.ANTI_ALIAS_FLAG);
        bev.setStyle(Paint.Style.STROKE);
        bev.setStrokeWidth(1.6f * d);
        bev.setColor(0xD9FFF6D8);
        c.save(); c.translate(-0.9f * d, -0.9f * d); c.drawPath(p, bev); c.restore();
        bev.setColor(0xD96B4F16);
        c.save(); c.translate(1.0f * d, 1.0f * d); c.drawPath(p, bev); c.restore();

        RectF bb = new RectF();
        p.computeBounds(bb, true);
        float r = Math.max(bb.width(), bb.height()) * 0.42f;
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        sp.setShader(new android.graphics.RadialGradient(bb.left + bb.width() * 0.34f,
                bb.top + bb.height() * 0.26f, r, 0xE6FFFDF0, 0x00FFFDF0, Shader.TileMode.CLAMP));
        c.drawCircle(bb.left + bb.width() * 0.34f, bb.top + bb.height() * 0.26f, r, sp);
    }

    private void goldShader(float l, float t, float r, float b) {
        gold.setShader(new LinearGradient(l, t, r, b,
                new int[]{0xFFF7E9BE, 0xFFE3C878, 0xFFC8A24A, 0xFF8C6B21},
                new float[]{0f, 0.28f, 0.62f, 1f}, Shader.TileMode.CLAMP));
    }

    /** Crown, cast in the same metal as the frame. */
    private void drawCrown(Canvas c, float d) {
        float w = 46f * d, hh = 31f * d;
        float cx = box.centerX();
        float top = box.top + 8f * d;
        float left = cx - w / 2f, right = cx + w / 2f;
        float bandTop = top + hh * 0.58f, bandBot = top + hh * 0.88f;

        crown.reset();
        crown.moveTo(left, bandTop);
        crown.lineTo(left, top + hh * 0.14f);
        crown.lineTo(cx - w * 0.24f, top + hh * 0.46f);
        crown.lineTo(cx, top + hh * 0.02f);
        crown.lineTo(cx + w * 0.24f, top + hh * 0.46f);
        crown.lineTo(right, top + hh * 0.14f);
        crown.lineTo(right, bandTop);
        crown.close();
        crown.addRect(left, bandTop, right, bandBot, Path.Direction.CW);
        goldShader(left, top, right, bandBot);
        relief(c, crown, d);
    }

    /** Eagle head in profile: hooked beak to the right, the only eagle that survives at badge size. */
    private void drawEagleHead(Canvas c, float d) {
        float w = 40f * d, hh = 34f * d;
        float cx = box.centerX();
        float top = box.top + 7f * d;
        float left = cx - w * 0.44f, right = left + w;

        crown.reset();
        crown.moveTo(left + w * 0.10f, top + hh * 0.34f);          // back of the head
        crown.quadTo(left + w * 0.26f, top + hh * 0.02f, left + w * 0.56f, top + hh * 0.06f); // crown of head
        crown.quadTo(left + w * 0.78f, top + hh * 0.08f, left + w * 0.86f, top + hh * 0.26f); // brow
        crown.lineTo(right, top + hh * 0.34f);                     // upper beak tip
        crown.quadTo(right - w * 0.02f, top + hh * 0.44f, left + w * 0.86f, top + hh * 0.46f); // hook
        crown.quadTo(left + w * 0.80f, top + hh * 0.56f, left + w * 0.72f, top + hh * 0.50f); // lower beak
        crown.quadTo(left + w * 0.62f, top + hh * 0.62f, left + w * 0.56f, top + hh * 0.78f); // throat
        crown.quadTo(left + w * 0.34f, top + hh * 0.96f, left + w * 0.16f, top + hh * 0.74f); // neck
        crown.quadTo(left + w * 0.02f, top + hh * 0.56f, left + w * 0.10f, top + hh * 0.34f);
        crown.close();
        goldShader(left, top, right, top + hh);
        relief(c, crown, d);

        // eye: a small deep shadow so the head reads as a head
        Paint eye = new Paint(Paint.ANTI_ALIAS_FLAG);
        eye.setColor(0xCC5A4314);
        c.drawCircle(left + w * 0.60f, top + hh * 0.26f, 2.1f * d, eye);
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
