package com.r3.phone;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/**
 * The glass keypad sheet. The column of keys keeps its natural height and hangs off the bottom of
 * the page, so the recents list stays visible above it and shows through it. On a short phone the
 * column is scaled down by just enough to fit, instead of running off the top of the screen.
 */
final class SheetFit extends FrameLayout {

    SheetFit(Context c) { super(c); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int availW = Math.max(0, w - getPaddingLeft() - getPaddingRight());
        int availH = MeasureSpec.getSize(hSpec);
        View child = getChildAt(0);
        int natural = 0;
        if (child != null) {
            child.measure(MeasureSpec.makeMeasureSpec(availW, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            natural = child.getMeasuredHeight();
            if (natural > availH && availH > 0) {
                float s = (float) availH / natural;
                child.setPivotX(availW / 2f);
                child.setPivotY(natural / 2f);
                child.setScaleX(s);
                child.setScaleY(s);
                setMeasuredDimension(w, availH);
                return;
            }
            child.setScaleX(1f);
            child.setScaleY(1f);
        }
        setMeasuredDimension(w, natural);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View child = getChildAt(0);
        if (child == null) return;
        int left = getPaddingLeft(), top = getPaddingTop();
        int availW = Math.max(0, (r - l) - getPaddingLeft() - getPaddingRight());
        child.layout(left, top, left + availW, top + child.getMeasuredHeight());
    }
}
