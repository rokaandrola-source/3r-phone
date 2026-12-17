package com.r3.phone.admin;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;

/** A picture you can pinch to zoom and drag around, and double tap to jump in and back out. */
class ZoomableImageView extends ImageView {

    private final Matrix matrix = new Matrix();
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector tapDetector;
    private float baseScale = 1f;
    private float userScale = 1f;
    private float tx = 0f, ty = 0f;
    private static final float MAX_SCALE = 5f;

    ZoomableImageView(Context c) {
        super(c);
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                float next = userScale * d.getScaleFactor();
                if (next < 1f) next = 1f;
                if (next > MAX_SCALE) next = MAX_SCALE;
                userScale = next;
                apply();
                return true;
            }
        });
        tapDetector = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (userScale <= 1f) return false;
                tx -= dx;
                ty -= dy;
                apply();
                return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e) {
                userScale = userScale > 1.2f ? 1f : 2.5f;
                tx = 0f;
                ty = 0f;
                apply();
                return true;
            }
            @Override public boolean onDown(MotionEvent e) { return true; }
        });
    }

    @Override public void setImageBitmap(android.graphics.Bitmap b) {
        super.setImageBitmap(b);
        userScale = 1f;
        tx = 0f;
        ty = 0f;
        fit();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        fit();
    }

    /** One whole picture on the screen, nothing cut off, before the person zooms in. */
    private void fit() {
        Drawable d = getDrawable();
        if (d == null || getWidth() == 0 || getHeight() == 0) return;
        int bw = d.getIntrinsicWidth(), bh = d.getIntrinsicHeight();
        if (bw <= 0 || bh <= 0) return;
        baseScale = Math.min(getWidth() / (float) bw, getHeight() / (float) bh);
        apply();
    }

    private void apply() {
        Drawable d = getDrawable();
        if (d == null || getWidth() == 0) return;
        int bw = d.getIntrinsicWidth(), bh = d.getIntrinsicHeight();
        float s = baseScale * userScale;
        float w = bw * s, h = bh * s;
        float maxX = Math.max(0f, (w - getWidth()) / 2f);
        float maxY = Math.max(0f, (h - getHeight()) / 2f);
        if (tx < -maxX) tx = -maxX;
        if (tx > maxX) tx = maxX;
        if (ty < -maxY) ty = -maxY;
        if (ty > maxY) ty = maxY;
        float cx = (getWidth() - w) / 2f + tx;
        float cy = (getHeight() - h) / 2f + ty;
        matrix.reset();
        matrix.setScale(s, s);
        matrix.postTranslate(cx, cy);
        setImageMatrix(matrix);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        scaleDetector.onTouchEvent(e);
        tapDetector.onTouchEvent(e);
        return true;
    }
}
