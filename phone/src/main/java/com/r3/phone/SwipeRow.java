package com.r3.phone;

import android.content.Context;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.r3.common.G;

/** List row you can swipe: right reveals one action, left reveals another (call / message). */
public class SwipeRow extends FrameLayout {
    public interface L { void onSwipe(boolean right); }

    private final View fg;
    private final FrameLayout rightReveal, leftReveal;   // revealed by swiping right / left
    private final ImageView rightIc, leftIc;
    private final int slop, max, threshold;
    private float downX, downY;
    private boolean drag, crossed;
    private L listener;

    public SwipeRow(Context c, View fg) {
        super(c);
        this.fg = fg;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        max = G.dp(c, 130);
        threshold = G.dp(c, 80);
        int m = G.dp(c, 3);

        rightReveal = new FrameLayout(c);          // sits at the START, shown when the row moves right
        rightIc = new ImageView(c);
        rightIc.setColorFilter(0xFFFFFFFF);   // replaced by setActions(), which reads the fill
        rightReveal.addView(rightIc, new LayoutParams(G.dp(c, 26), G.dp(c, 26), Gravity.CENTER_VERTICAL | Gravity.START));
        ((LayoutParams) rightIc.getLayoutParams()).leftMargin = G.dp(c, 22);
        LayoutParams rl = new LayoutParams(0, -1, Gravity.START);
        rl.setMargins(0, m, 0, m);
        addView(rightReveal, rl);

        leftReveal = new FrameLayout(c);           // sits at the END, shown when the row moves left
        leftIc = new ImageView(c);
        leftIc.setColorFilter(0xFFFFFFFF);
        leftReveal.addView(leftIc, new LayoutParams(G.dp(c, 26), G.dp(c, 26), Gravity.CENTER_VERTICAL | Gravity.END));
        ((LayoutParams) leftIc.getLayoutParams()).rightMargin = G.dp(c, 22);
        LayoutParams ll = new LayoutParams(0, -1, Gravity.END);
        ll.setMargins(0, m, 0, m);
        addView(leftReveal, ll);

        LayoutParams fl = new LayoutParams(-1, -2);
        fl.setMargins(0, m, 0, m);
        addView(fg, fl);
    }

    public void setListener(L l) { listener = l; }

    public void setActions(int rightRes, int rightColor, int leftRes, int leftColor) {
        rightIc.setImageResource(rightRes);
        leftIc.setImageResource(leftRes);
        rightReveal.setBackground(G.round(getContext(), 20, rightColor));
        leftReveal.setBackground(G.round(getContext(), 20, leftColor));
        // The ink follows the fill: a white icon on the calm sage was white on light and vanished.
        rightIc.setColorFilter(inkOn(rightColor));
        leftIc.setColorFilter(inkOn(leftColor));
    }

    /** Readable ink for a filled button: dark on light fills, white on deep ones. */
    static int inkOn(int fill) {
        double lum = (0.299 * ((fill >> 16) & 255) + 0.587 * ((fill >> 8) & 255) + 0.114 * (fill & 255)) / 255.0;
        return lum > 0.55 ? 0xFF14201C : 0xFFFFFFFF;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        ScrollLog.w(getContext(), "ROW-INTERCEPT", "action=" + e.getActionMasked() + " drag=" + drag);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX();
                downY = e.getRawY();
                drag = false;
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                if (!drag && Math.abs(dx) > slop * 1.5f && Math.abs(dx) > Math.abs(dy) * 1.6f) {
                    drag = true;
                    crossed = false;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                break;
        }
        return false;
    }

    private void reveal(float tx) {
        fg.setTranslationX(tx);
        LayoutParams a = (LayoutParams) rightReveal.getLayoutParams();
        LayoutParams b = (LayoutParams) leftReveal.getLayoutParams();
        int w = (int) Math.abs(tx);
        int wa = tx > 0 ? w : 0, wb = tx < 0 ? w : 0;
        if (a.width != wa || b.width != wb) {
            a.width = wa;
            b.width = wb;
            rightReveal.setLayoutParams(a);
            leftReveal.setLayoutParams(b);
        }
        boolean past = Math.abs(tx) >= threshold;
        if (past && !crossed) performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        crossed = past;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!drag) return super.onTouchEvent(e);
        float tx = Math.max(-max, Math.min(max, e.getRawX() - downX));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                reveal(tx);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                boolean trigger = e.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(tx) >= threshold;
                drag = false;
                fg.animate().translationX(0).setDuration(180).withEndAction(() -> reveal(0)).start();
                if (trigger && listener != null) listener.onSwipe(tx > 0);
                return true;
        }
        return true;
    }
}
