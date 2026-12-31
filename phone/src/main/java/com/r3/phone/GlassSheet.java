package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.widget.FrameLayout;

/**
 * The glass pad sheet. It paints, under its keys, the recents list right behind it - shrunk and
 * drawn back up, which is a cheap frost that works on every Android version the app runs on.
 *
 * The list itself is never blurred: only the part the sheet covers is. That is what the reference
 * shows, the people above the pad staying sharp and readable.
 */
final class GlassSheet extends FrameLayout {

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint veil = new Paint();
    private final Path clip = new Path();
    private final RectF bounds = new RectF();
    private Bitmap snap;
    private float scale = 1f;
    private int offY;
    private float radiusPx;

    GlassSheet(Context c) {
        super(c);
        setWillNotDraw(false);
        // The frost and the wash behind the keys never change between frames: the phone keeps them
        // as one layer instead of blending two full-screen draws into every frame.
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    void setRadius(float px) { radiusPx = px; }

    /** snap: the page behind, already shrunk. scale: its pixels per page pixel. oy: where this sheet starts on it. */
    void setSnapshot(Bitmap snap, float scale, int oy) {
        this.snap = snap;
        this.scale = scale;
        this.offY = Math.max(0, oy);
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        if (snap == null || snap.isRecycled()) return;
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        int sw = snap.getWidth(), sh = snap.getHeight();
        int sy = Math.round(offY * scale);
        int ey = Math.min(sh, Math.round((offY + h) * scale));
        if (sy >= sh || ey <= sy) return;
        // Keep the frost the same size as the list behind it: the picture is only stretched wide.
        int dstH = Math.min(h, Math.round((ey - sy) / scale));
        clip.reset();
        bounds.set(0, 0, w, h);
        float r = Math.max(0, radiusPx);
        clip.addRoundRect(bounds, new float[]{r, r, r, r, 0, 0, 0, 0}, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        cv.drawBitmap(snap, new Rect(0, sy, sw, ey), new Rect(0, 0, w, dstH), paint);
        // A wash of paper over the frost: what sits behind the pad is a soft shape, never a name or
        // a number you can read. Too opaque is the right side to err on.
        veil.setColor(0xAAFFFFFF);
        cv.drawRect(0, 0, w, h, veil);
        cv.restore();
    }
}
