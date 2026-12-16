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

    public void bind(String name, String photo, String seed) {
        boolean has = name != null && !name.isEmpty();
        String s = has ? name : (seed == null ? "" : seed);
        face.setLabel(has ? name.substring(0, 1).toUpperCase() : "", !has, (T.mode(getContext()) == 3 ? T.accent(getContext()) : T.PALETTE[Math.abs(s.hashCode()) % T.PALETTE.length]));
        ContactsCache.photo(getContext(), face, photo);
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
