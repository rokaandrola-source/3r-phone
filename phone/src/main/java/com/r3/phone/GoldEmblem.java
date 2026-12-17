package com.r3.phone;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * The gold crest that stands on the developer card's frame: its middle sits on the border line,
 * half of it above the card, half on the card. Drawn as cast metal — bevel, specular highlight,
 * deep shadow and a soft drop shadow — with the same gold family as the frame.
 */
final class GoldEmblem extends View {

    /** 1 = heraldic eagle (default), 0 = crown. Switched by hand for comparison shots. */
    static int SHAPE = 1;

    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bevel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spec = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();

    GoldEmblem(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_SOFTWARE, null);   // so the drop shadow is a real blur, not a stack
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        shape.reset();
        if (SHAPE == 1) eagle(shape, w, h); else crown(shape, w, h);

        // body: metal gradient lit from the upper left
        body.setStyle(Paint.Style.FILL);
        body.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xFFF9EFCB, 0xFFEBD79A, 0xFFC8A24A, 0xFF8C6B21},
                new float[]{0f, 0.26f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        body.setShadowLayer(h * 0.055f, w * 0.012f, h * 0.05f, 0x77000000);
        c.drawPath(shape, body);
        body.clearShadowLayer();

        // bevel: bright on the top-left faces, deep on the bottom-right
        bevel.setStyle(Paint.Style.STROKE);
        bevel.setStrokeWidth(Math.max(1f, h * 0.016f));
        bevel.setColor(0xCCFFF8DE);
        c.save(); c.translate(-h * 0.012f, -h * 0.012f); c.drawPath(shape, bevel); c.restore();
        bevel.setColor(0xCC5F4512);
        c.save(); c.translate(h * 0.014f, h * 0.014f); c.drawPath(shape, bevel); c.restore();

        // specular point on the upper-left face
        RectF bb = new RectF();
        shape.computeBounds(bb, true);
        float r = Math.max(bb.width(), bb.height()) * 0.26f;
        spec.setShader(new RadialGradient(bb.left + bb.width() * 0.30f, bb.top + bb.height() * 0.24f,
                r, 0xCCFFFDF2, 0x00FFFDF2, Shader.TileMode.CLAMP));
        c.drawCircle(bb.left + bb.width() * 0.30f, bb.top + bb.height() * 0.24f, r, spec);
    }

    /** Heraldic eagle: wings raised above the head, short body, fanned tail, head in profile. */
    private void eagle(Path p, float w, float h) {
        float u = h;                 // measured in units of the emblem height
        float cx = w * 0.5f;
        // right wing, rising above the head, four feather points on the trailing edge
        p.moveTo(cx + 0.10f * u, 0.42f * u);
        p.lineTo(cx + 0.34f * u, 0.22f * u);
        p.lineTo(cx + 0.56f * u, 0.08f * u);
        p.lineTo(cx + 0.78f * u, 0.05f * u);
        p.lineTo(cx + 0.66f * u, 0.20f * u);
        p.lineTo(cx + 0.72f * u, 0.26f * u);
        p.lineTo(cx + 0.56f * u, 0.31f * u);
        p.lineTo(cx + 0.60f * u, 0.39f * u);
        p.lineTo(cx + 0.44f * u, 0.40f * u);
        p.lineTo(cx + 0.46f * u, 0.48f * u);
        p.lineTo(cx + 0.30f * u, 0.47f * u);
        p.lineTo(cx + 0.26f * u, 0.55f * u);
        p.lineTo(cx + 0.12f * u, 0.52f * u);
        p.close();
        // left wing, mirrored
        p.moveTo(cx - 0.10f * u, 0.42f * u);
        p.lineTo(cx - 0.34f * u, 0.22f * u);
        p.lineTo(cx - 0.56f * u, 0.08f * u);
        p.lineTo(cx - 0.78f * u, 0.05f * u);
        p.lineTo(cx - 0.66f * u, 0.20f * u);
        p.lineTo(cx - 0.72f * u, 0.26f * u);
        p.lineTo(cx - 0.56f * u, 0.31f * u);
        p.lineTo(cx - 0.60f * u, 0.39f * u);
        p.lineTo(cx - 0.44f * u, 0.40f * u);
        p.lineTo(cx - 0.46f * u, 0.48f * u);
        p.lineTo(cx - 0.30f * u, 0.47f * u);
        p.lineTo(cx - 0.26f * u, 0.55f * u);
        p.lineTo(cx - 0.12f * u, 0.52f * u);
        p.close();
        // short body with a fanned tail
        p.moveTo(cx - 0.10f * u, 0.36f * u);
        p.quadTo(cx, 0.30f * u, cx + 0.10f * u, 0.36f * u);
        p.lineTo(cx + 0.15f * u, 0.64f * u);
        p.lineTo(cx + 0.17f * u, 0.84f * u);
        p.lineTo(cx + 0.07f * u, 0.93f * u);
        p.lineTo(cx + 0.02f * u, 0.86f * u);
        p.lineTo(cx - 0.02f * u, 0.93f * u);
        p.lineTo(cx - 0.07f * u, 0.86f * u);
        p.lineTo(cx - 0.17f * u, 0.84f * u);
        p.lineTo(cx - 0.15f * u, 0.64f * u);
        p.close();
        // head in profile, facing right, hooked beak
        p.addCircle(cx + 0.03f * u, 0.26f * u, 0.105f * u, Path.Direction.CW);
        p.moveTo(cx + 0.11f * u, 0.21f * u);
        p.lineTo(cx + 0.27f * u, 0.27f * u);
        p.lineTo(cx + 0.11f * u, 0.31f * u);
        p.close();
    }

    /** Crown, same metal, same treatment. */
    private void crown(Path p, float w, float h) {
        float left = w * 0.12f, right = w * 0.88f;
        float bandTop = h * 0.62f, bandBot = h * 0.88f;
        p.moveTo(left, bandTop);
        p.lineTo(left, h * 0.20f);
        p.lineTo(w * 0.32f, h * 0.50f);
        p.lineTo(w * 0.50f, h * 0.12f);
        p.lineTo(w * 0.68f, h * 0.50f);
        p.lineTo(right, h * 0.20f);
        p.lineTo(right, bandTop);
        p.close();
        p.addRect(left, bandTop, right, bandBot, Path.Direction.CW);
    }
}
