package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.r3.common.G;

/** Round (or relation-shaped) contact avatar with an optional call-type badge. */
public class AvatarView extends FrameLayout {
    private final ShapeImageView face;
    private final ImageView badgeIc;
    private final FrameLayout badge;
    private boolean vip;

    public AvatarView(Context c, int sizeDp) {
        super(c);
        face = new ShapeImageView(c);
        addView(face, new LayoutParams(-1, -1));
        int bs = G.dp(c, Math.max(16, sizeDp * 0.38f));
        badge = new FrameLayout(c);
        badgeIc = new ImageView(c);
        badgeIc.setColorFilter(com.r3.common.G.fg(getContext(), 0xFFFFFFFF));
        badge.addView(badgeIc, new LayoutParams(bs * 3 / 4, bs * 3 / 4, Gravity.CENTER));
        badge.setVisibility(GONE);
        addView(badge, new LayoutParams(bs, bs, Gravity.END | Gravity.BOTTOM));
        setLayoutParams(new LinearLayout.LayoutParams(G.dp(c, sizeDp), G.dp(c, sizeDp)));
    }

    /**
     * A VIP keeps their photo when they have one; without a photo the letter sits in gold
     * instead of the usual accent colour, so the row reads gold all the way across.
     */
    public void setVip(boolean on) { vip = on; }

    public void bind(String name, String photo, String seed) {
        boolean has = name != null && !name.isEmpty();
        String s = has ? name : (seed == null ? "" : seed);
        int fill = vip ? Vip.AVATAR_FILL
                : (T.mode(getContext()) == 3 || T.mode(getContext()) == 0
                        ? T.accent(getContext()) : T.PALETTE[Math.abs(s.hashCode()) % T.PALETTE.length]);
        face.setLabel(has ? name.substring(0, 1).toUpperCase() : "", !has, fill);
        face.setLabelInk(vip ? Vip.AVATAR_INK : 0xFFFFFFFF);
        ContactsCache.photo(getContext(), face, photo);
    }

    /** A plain coin with a symbol in it, for a row that shows no name and no photo. */
    public void setCoin(int fill, int iconRes, int ink) {
        vip = false;
        face.setLabel("", true, fill);
        face.setLabelInk(ink);
        face.setIconRes(iconRes);
    }

    public void setBitmap(Bitmap b) {
        face.setTag(null);
        face.setImageBitmap(b);
    }

    /** null = plain circle. */
    public void setRelation(Relations.R r) {
        if (r == null) face.setShape(0, 0); else face.setShape(r.frame, r.color);
    }

    public void setBadge(int res, int color) {
        if (res == 0) { badge.setVisibility(GONE); return; }
        badge.setVisibility(VISIBLE);
        badge.setBackground(G.circle(color));
        badgeIc.setImageResource(res);
    }
}
