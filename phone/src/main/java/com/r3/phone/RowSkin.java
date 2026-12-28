package com.r3.phone;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import com.r3.common.G;

/**
 * What a recents row wears. A VIP is gold, a missed call is a light red, and both have to read on
 * every look: the glass page is a light wallpaper under translucent cards, where a bright gold or a
 * pale red disappeared into the background.
 */
final class RowSkin {

    private RowSkin() {}

    static Drawable card(Context c, boolean vip, boolean missed, float r) {
        if (vip) return Vip.card(c, r);
        if (missed) return missedCard(c, r);
        return T.card(c, r);
    }

    /** The missed row: the same idea as the gold VIP card, in red, so it reads at a glance. */
    static Drawable missedCard(Context c, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(G.dp(c, r));
        int line = Math.max(1, Math.round(G.dp(c, 1)));
        if (G.calm(c)) {
            d.setColor(0xFFFDEEEC);
            d.setStroke(line, 0x66C0392B);
        } else if (T.mode(c) == 0) {
            d.setColor(0xE6FBE0DE);
            d.setStroke(line, 0x99C0392B);
        } else {
            d.setColor(0x26FF453A);
            d.setStroke(line, 0x66FF6B6B);
        }
        return d;
    }

    /** The missed name: a red that holds on a light page, the bright one only on the dark themes. */
    static int missedInk(Context c) {
        return Vip.lightSurface(c) ? 0xFFC0392B : 0xFFFF7B72;
    }
}
