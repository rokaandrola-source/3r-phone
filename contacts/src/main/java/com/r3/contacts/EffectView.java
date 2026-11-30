package com.r3.contacts;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.LinearInterpolator;

import com.r3.common.G;

import java.util.Random;

/** Hearts / stars / flowers... floating up the screen for the person who is calling. */
public class EffectView extends View {
    private static final String[][] SETS = {
            {}, {"\u2764\ufe0f", "\ud83d\udc96", "\ud83d\udc95"}, {"\u2b50", "\ud83c\udf1f"}, {"\u2728", "\ud83d\udcab"}, {"\ud83c\udf38", "\ud83c\udf3c", "\ud83c\udf37"}, {"\ud83e\udee7", "\ud83d\udca7"}, {"\ud83c\udf89", "\ud83c\udf88", "\ud83c\udf8a"}};

    private static class P { float x, y, speed, size, amp, freq, phase, alpha; int glyph; }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private P[] ps = new P[0];
    private String[] glyphs = {};
    private long last;
    private final float dens;
    private final boolean lite;

    public EffectView(Context c) {
        super(c);
        dens = c.getResources().getDisplayMetrics().density;
        lite = T.lite(c);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    public void setEffect(int effect) {
        glyphs = SETS[Math.max(0, Math.min(SETS.length - 1, effect))];
        ps = new P[glyphs.length == 0 ? 0 : (lite ? 4 : 14)];
        for (int i = 0; i < ps.length; i++) { ps[i] = new P(); respawn(ps[i], true); }
        setVisibility(glyphs.length == 0 ? GONE : VISIBLE);
        invalidate();
    }

    private void respawn(P p, boolean anywhere) {
        p.x = rnd.nextFloat();
        p.y = anywhere ? rnd.nextFloat() * 1.1f : 1.05f + rnd.nextFloat() * 0.15f;
        p.speed = 0.07f + rnd.nextFloat() * 0.13f;
        p.size = (14 + rnd.nextFloat() * 22) * dens;
        p.amp = (6 + rnd.nextFloat() * 18) * dens;
        p.freq = 0.8f + rnd.nextFloat() * 1.4f;
        p.phase = rnd.nextFloat() * 6.28f;
        p.alpha = 0.55f + rnd.nextFloat() * 0.4f;
        p.glyph = rnd.nextInt(Math.max(1, glyphs.length));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        long now = System.nanoTime();
        float dt = last == 0 ? 0f : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        for (P p : ps) {
            p.y -= p.speed * dt;
            p.phase += p.freq * dt;
            if (p.y < -0.1f) respawn(p, false);
            paint.setTextSize(p.size);
            float fade = Math.min(1f, Math.max(0f, p.y * 4f)) * Math.min(1f, (1.1f - p.y) * 4f);
            paint.setAlpha((int) (255 * p.alpha * Math.min(1f, fade + 0.2f)));
            c.drawText(glyphs[p.glyph], p.x * w + (float) Math.sin(p.phase) * p.amp, p.y * h, paint);
        }
        if (ps.length > 0 && getVisibility() == VISIBLE) postInvalidateOnAnimation();
    }
}
