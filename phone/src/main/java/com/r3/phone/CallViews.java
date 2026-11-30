package com.r3.phone;

import com.r3.common.Loc;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;

import com.r3.common.G;

/** Custom views that give the call screen its own look. */
final class CallViews {
    private CallViews() {}

    /** Soft rings that pulse outwards from behind the avatar (time based: works even if system animations are off). */
    static class PulseView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean active = true;
        private int color;

        PulseView(Context c, int color) {
            super(c);
            this.color = color;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(G.dp(c, 2));
        }

        void setColor(int c) { color = c; invalidate(); }
        void setActive(boolean a) { active = a; invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float phase = ((System.nanoTime() / 1_000_000_000.0) / 2.8) % 1.0 > 0 ? (float) (((System.nanoTime() / 1e9) / 2.8) % 1.0) : 0f;
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float max = Math.min(getWidth(), getHeight()) / 2f, base = max * 0.52f;
            for (int i = 0; i < 3; i++) {
                float f = (phase + i / 3f) % 1f;
                float r = base + (max - base) * f;
                int alpha = (int) (130 * (1f - f) * (active ? 1f : 0.25f));
                p.setColor((color & 0x00FFFFFF) | (alpha << 24));
                c.drawCircle(cx, cy, r, p);
            }
            if (active) postInvalidateOnAnimation();
        }
    }

    /** Voice bars: a fixed pattern that breathes gently while the call is connected. */
    static class WaveView extends View {
        private static final int BARS = 27;
        private static final float[] BASE = new float[BARS];
        static {
            java.util.Random r = new java.util.Random(7);
            for (int i = 0; i < BARS; i++) {
                float env = 1f - Math.abs(i - BARS / 2f) / (BARS / 2f) * 0.6f;
                BASE[i] = Math.max(0.12f, Math.min(1f, (0.25f + r.nextFloat() * 0.75f) * env));
            }
        }
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean active = false;
        private final int color;

        WaveView(Context c, int color) { super(c); this.color = color; }

        void setActive(boolean a) { active = a; invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float slot = w / BARS, bw = slot * 0.5f;
            double t = System.nanoTime() / 1e9;
            p.setColor(color);
            for (int i = 0; i < BARS; i++) {
                float move = active ? 0.20f * (float) Math.sin(t * (1.6 + 0.45 * (i % 4)) + i * 0.8) : 0f;
                float amp = Math.max(0.08f, Math.min(1f, BASE[i] * (1f + move)));
                float bh = Math.max(bw, h * amp);
                float x = i * slot + (slot - bw) / 2f;
                p.setAlpha(active ? 235 : 100);
                c.drawRoundRect(new RectF(x, (h - bh) / 2f, x + bw, (h + bh) / 2f), bw / 2f, bw / 2f, p);
            }
            if (active) postInvalidateOnAnimation();
        }
    }

    /** Pill slider: drag the knob right to answer, left to decline. */
    static class SlideAnswer extends View {
        interface L { void onAnswer(); void onDecline(); }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Drawable icCall, icEnd;
        private float knobX = -1;
        private boolean dragging;
        private final L l;
        private final float dens;

        SlideAnswer(Context c, L l) {
            super(c);
            this.l = l;
            dens = c.getResources().getDisplayMetrics().density;
            icCall = c.getDrawable(R.drawable.ic_call).mutate();
            icEnd = c.getDrawable(R.drawable.ic_call_end).mutate();
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(13 * dens);
            tp.setColor(0xFFFFFFFF);
        }

        private float r() { return getHeight() / 2f - 6 * dens; }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { knobX = w / 2f; }

        private void icon(Canvas c, Drawable d, float cx, float cy, float half, int color) {
            d.setTint(color);
            d.setBounds((int) (cx - half), (int) (cy - half), (int) (cx + half), (int) (cy + half));
            d.draw(c);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cy = h / 2f, r = r();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x33FFFFFF);
            c.drawRoundRect(new RectF(0, 0, w, h), h / 2f, h / 2f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dens);
            p.setColor(0x66FFFFFF);
            c.drawRoundRect(new RectF(0, 0, w, h), h / 2f, h / 2f, p);
            float prog = (knobX - w / 2f) / (w / 2f - r - 6 * dens);        // -1 decline .. +1 answer
            icon(c, icEnd, 6 * dens + r, cy, 11 * dens, 0xFFFF6B60);
            icon(c, icCall, w - 6 * dens - r, cy, 11 * dens, 0xFF4CE07A);
            tp.setAlpha((int) (255 * (1f - Math.min(1f, Math.abs(prog) * 1.6f))));
            c.drawText(Math.abs(prog) < 0.05f ? com.r3.common.Loc.t("\u2039  slide  \u203a") : "", w / 2f, cy + 5 * dens, tp);
            p.setStyle(Paint.Style.FILL);
            p.setColor(prog > 0.1f ? 0xFF30D158 : prog < -0.1f ? 0xFFFF3B30 : 0xFFFFFFFF);
            c.drawCircle(knobX, cy, r, p);
            icon(c, prog < -0.1f ? icEnd : icCall, knobX, cy, 13 * dens, prog > 0.1f || prog < -0.1f ? 0xFFFFFFFF : 0xFF30B850);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float w = getWidth(), r = r(), minX = r + 6 * dens, maxX = w - r - 6 * dens;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragging = Math.abs(e.getX() - knobX) < r * 1.8f;
                    if (dragging) getParent().requestDisallowInterceptTouchEvent(true);
                    return dragging;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) { knobX = Math.max(minX, Math.min(maxX, e.getX())); invalidate(); }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (!dragging) return false;
                    dragging = false;
                    if (knobX > maxX - r * 0.6f) { l.onAnswer(); }
                    else if (knobX < minX + r * 0.6f) { l.onDecline(); }
                    ValueAnimator va = ValueAnimator.ofFloat(knobX, w / 2f);
                    va.setDuration(220);
                    va.addUpdateListener(a -> { knobX = (float) a.getAnimatedValue(); invalidate(); });
                    va.start();
                    return true;
            }
            return true;
        }
    }
}
