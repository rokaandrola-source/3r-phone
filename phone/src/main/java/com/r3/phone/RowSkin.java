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


    /**
     * The glass look keeps its rows flat - no card - so a VIP or a missed call wears its colour as a
     * wash behind the row instead. Without it the gold and the red sat only on the words and the row
     * itself looked like every other one.
     */
    static Drawable wash(Context c, boolean vip, boolean missed) {
        if (!vip && !missed) return null;
        // The border is drawn inside the row on all four sides: a stroke on the very bottom edge
        // was half outside the row and the list cut it off, which is what looked broken.
        // The glass row keeps a hairline in its last 2dp; the border is lifted above it so the
        // line is never partly covered and its weight is the same all the way round.
        int side = Math.round(G.dp(c, 3)), top = Math.round(G.dp(c, 2)), bottom = Math.round(G.dp(c, 4));
        if (vip) return new android.graphics.drawable.InsetDrawable(VipGlow.make(c), side, top, side, bottom);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(G.dp(c, 16));
        int line = Math.max(1, Math.round(G.dp(c, 1.5f)));   // the same weight as the VIP line
        d.setColor(0x24FF453A);
        d.setStroke(line, 0x66C0392B);
        return new android.graphics.drawable.InsetDrawable(d, side, top, side, bottom);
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

    /** The missed name: a deep red that holds on a light page, the bright one only on the dark themes. */
    static int missedInk(Context c) {
        return Vip.lightSurface(c) ? 0xFF9E1B12 : 0xFFFF7B72;
    }

    /** True when the row itself is tinted, so everything written on it has to hold against that tint. */
    static boolean tinted(boolean vip, boolean missed) { return vip || missed; }

    /**
     * The name on a row. A tinted row carries a dark name on a light page: a gold name on a gold card
     * and a red name on a red card both read as one block, and he could not tell them apart.
     */
    static int nameInk(Context c, boolean vip, boolean missed) {
        if (vip) return Vip.nameInk(c, false);
        if (missed) return missedInk(c);
        return G.pageInk(c, 0xFFFFFFFF);
    }

    /** The number, the time and the line under the name: dark inside a tinted row, never white. */
    static int subInk(Context c, boolean vip, boolean missed) {
        if (vip) return Vip.subInk(c);
        if (missed) return Vip.lightSurface(c) ? 0xCC8C2A20 : 0x99FF9A94;
        return G.pageInk(c, 0xCCFFFFFF);
    }

    /** The small labels under the action buttons in an open row. */
    static int labelInk(Context c, boolean vip, boolean missed) {
        if (tinted(vip, missed) && Vip.lightSurface(c)) return 0xCC3B2A18;
        return G.pageInk(c, 0x991B1B1B);
    }
}
