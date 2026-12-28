package com.r3.phone;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import com.r3.common.G;

/** Photo / initial in a circle, heart, star, squircle or flower, with an optional coloured frame. */
public class ShapeImageView extends ImageView {
    private int shape = 0, frameColor = 0, fill = 0xFF6C7BD6;
    private String initial = "";
    private boolean person = false;
    private final Path path = new Path();
    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG), strokeP = new Paint(Paint.ANTI_ALIAS_FLAG),
            textP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Drawable personIc;
    private final float stroke;

    public ShapeImageView(Context c) {
        super(c);
        setScaleType(ScaleType.CENTER_CROP);
        stroke = G.dp(c, 3);
        strokeP.setStyle(Paint.Style.STROKE);
        strokeP.setStrokeWidth(stroke);
        strokeP.setStrokeJoin(Paint.Join.ROUND);
        textP.setColor(0xFFFFFFFF);
        textP.setTextAlign(Paint.Align.CENTER);
        personIc = c.getDrawable(R.drawable.ic_person).mutate();
        personIc.setTint(0xFFFFFFFF);
    }

    /** Swaps the icon drawn in an empty coin: the person by default, a lock for a private row. */
    public void setIconRes(int res) {
        personIc = getContext().getDrawable(res).mutate();
        personIc.setTint(textP.getColor());
        rebuild();
        invalidate();
    }

    public void setShape(int shape, int frameColor) {
        this.shape = shape;
        this.frameColor = frameColor;
        rebuild();
        invalidate();
    }

    /** The colour of the initial and of the person icon inside the shape. */
    public void setLabelInk(int color) {
        textP.setColor(color);
        personIc.setTint(color);
        invalidate();
    }

    public void setLabel(String initial, boolean person, int fill) {
        this.initial = initial == null ? "" : initial;
        this.person = person;
        this.fill = fill;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { rebuild(); }

    private void rebuild() {
        float w = getWidth(), h = getHeight();
        path.reset();
        if (w <= 0 || h <= 0) return;
        float inset = frameColor != 0 ? stroke : 0;
        float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f - inset;
        switch (shape) {
            case 1: {   // heart (Material "favorite" outline, 24 x 24 box)
                float s = (Math.min(w, h) - inset * 2) / 20.5f, tx = cx - 12 * s, ty = cy - 12.2f * s;
                path.moveTo(12, 21.35f);
                path.lineTo(10.55f, 20.03f);
                path.cubicTo(5.4f, 15.36f, 2, 12.28f, 2, 8.5f);
                path.cubicTo(2, 5.42f, 4.42f, 3, 7.5f, 3);
                path.cubicTo(9.24f, 3, 10.91f, 3.81f, 12, 5.09f);
                path.cubicTo(13.09f, 3.81f, 14.76f, 3, 16.5f, 3);
                path.cubicTo(19.58f, 3, 22, 5.42f, 22, 8.5f);
                path.cubicTo(22, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f);
                path.close();
                android.graphics.Matrix m = new android.graphics.Matrix();
                m.postScale(s, s);
                m.postTranslate(tx, ty);
                path.transform(m);
                break;
            }
            case 2: {   // star
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float rad = i % 2 == 0 ? r : r * 0.48f;
                    float x = cx + (float) Math.cos(ang) * rad, y = cy + (float) Math.sin(ang) * rad;
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                path.close();
                break;
            }
            case 3:     // squircle
                path.addRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r), r * 0.55f, r * 0.55f, Path.Direction.CW);
                break;
            case 4: {   // flower
                path.addCircle(cx, cy, r * 0.66f, Path.Direction.CW);
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4;
                    Path petal = new Path();
                    petal.addCircle(cx + (float) Math.cos(ang) * r * 0.66f, cy + (float) Math.sin(ang) * r * 0.66f, r * 0.34f, Path.Direction.CW);
                    path.op(petal, Path.Op.UNION);
                }
                break;
            }
            default:
                path.addCircle(cx, cy, r, Path.Direction.CW);
        }
        strokeP.setPathEffect(shape == 2 ? new CornerPathEffect(G.dp(getContext(), 4)) : null);
    }

    @Override protected void onDraw(Canvas c) {
        if (path.isEmpty()) rebuild();
        c.save();
        c.clipPath(path);
        fillP.setColor(fill);
        c.drawPath(path, fillP);
        Drawable d = getDrawable();
        if (d != null) super.onDraw(c);
        else if (person) {
            int s = getWidth() / 2;
            personIc.setBounds(getWidth() / 2 - s / 2, getHeight() / 2 - s / 2, getWidth() / 2 + s / 2, getHeight() / 2 + s / 2);
            personIc.draw(c);
        } else if (!initial.isEmpty()) {
            textP.setTextSize(getHeight() * 0.42f);
            c.drawText(initial, getWidth() / 2f, getHeight() / 2f + textP.getTextSize() * 0.35f, textP);
        }
        c.restore();
        if (frameColor != 0) {
            strokeP.setColor((frameColor & 0x00FFFFFF) | 0x55000000);
            strokeP.setStrokeWidth(stroke * 2.6f);
            c.drawPath(path, strokeP);
            strokeP.setColor(frameColor);
            strokeP.setStrokeWidth(stroke);
            c.drawPath(path, strokeP);
        }
    }
}
