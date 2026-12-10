package com.r3.phone;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/**
 * The call screen has to fit whatever phone it lands on: a short 640dp screen, a tall one, a narrow
 * one, and a phone whose owner set a big display size.
 *
 * The column inside is already built from the height the screen has, so it usually fits as it is.
 * This box is the safety net for the rest: it measures the column at its natural height, and when
 * that is taller than the space left after the system bars, it scales the whole column down by just
 * enough to fit, instead of cutting the end button off the bottom of the screen.
 */
final class CallFit extends FrameLayout {

    CallFit(Context c) { super(c); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
        int availW = Math.max(0, w - getPaddingLeft() - getPaddingRight());
        int availH = Math.max(0, h - getPaddingTop() - getPaddingBottom());
        View child = getChildAt(0);
        if (child != null) {
            measureNatural(child, availW);
            int natural = child.getMeasuredHeight();
            if (natural > availH && natural > 0 && availH > 0) {
                float s = (float) availH / natural;
                child.setPivotX(availW / 2f);
                child.setPivotY(natural / 2f);
                child.setScaleX(s);
                child.setScaleY(s);
            } else {
                child.setScaleX(1f);
                child.setScaleY(1f);
                // It fits: measure again at the full height so the flexible spacers spread it out.
                child.measure(MeasureSpec.makeMeasureSpec(availW, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(availH, MeasureSpec.EXACTLY));
            }
        }
        setMeasuredDimension(w, h);
    }

    private static void measureNatural(View child, int availW) {
        child.measure(MeasureSpec.makeMeasureSpec(availW, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View child = getChildAt(0);
        if (child == null) return;
        int left = getPaddingLeft(), top = getPaddingTop();
        int availW = Math.max(0, (r - l) - getPaddingLeft() - getPaddingRight());
        int availH = Math.max(0, (b - t) - getPaddingTop() - getPaddingBottom());
        int ch = child.getMeasuredHeight();
        // A scaled column is centred on the free space: the transform is applied around the box centre.
        int ctop = top + (availH - ch) / 2;
        child.layout(left, ctop, left + availW, ctop + ch);
    }
}
