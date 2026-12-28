package com.r3.phone;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import com.r3.common.G;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The people the person marked as VIP: their row goes gold in the call log and in the contacts list,
 * and their name is gold on the call screen. The mark lives on the phone, in the app's own settings.
 */
final class Vip {

    private Vip() {}

    /** The About card's gold, for the dark call screen. */
    static final int GOLD = 0xFFD9AE4A;
    /** The same gold, deepened so it holds on the off-white log page. */
    static final int GOLD_DEEP = 0xFFB98C2E;
    static final int GOLD_PALE = 0xFFFAF3DF;
    /** The letter disc of a VIP who has no photo: a gold coin, dark enough to hold its letter. */
    static final int AVATAR_FILL = 0xFFE3C378;
    static final int AVATAR_INK = 0xFF6B4B08;

    private static Set<String> set(Context c) {
        Set<String> out = new LinkedHashSet<>();
        for (String s : T.sp(c).getString("vip", "").split(",")) {
            String k = G.key(s);
            if (!k.isEmpty()) out.add(k);
        }
        return out;
    }

    static boolean has(Context c, String number) {
        String k = G.key(number == null ? "" : number);
        return !k.isEmpty() && set(c).contains(k);
    }

    static void set(Context c, String number, boolean on) {
        String k = G.key(number == null ? "" : number);
        if (k.isEmpty()) return;
        Set<String> s = set(c);
        if (on) s.add(k); else s.remove(k);
        StringBuilder b = new StringBuilder();
        for (String x : s) {
            if (b.length() > 0) b.append(',');
            b.append(x);
        }
        T.sp(c).edit().putString("vip", b.toString()).apply();
    }

    static int count(Context c) { return set(c).size(); }

    /** The name in gold; the number that is not a VIP comes back exactly as it went in. */
    static CharSequence name(Context c, String name, String number, boolean onDark) {
        String shown = name == null ? "" : name;
        if (!has(c, number) || shown.isEmpty()) return shown;
        SpannableString s = new SpannableString(shown);
        s.setSpan(new ForegroundColorSpan(nameInk(c, onDark)), 0, shown.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** Gold on the dark call screen, a deeper gold on the off-white page: both have to read. */
    static int nameInk(Context c, boolean onDark) {
        if (onDark) return 0xFFE8C46A;
        return G.calm(c) ? 0xFF8A6415 : 0xFFE8C46A;
    }

    /** The quieter gold for the line under the name on a VIP row. */
    static int subInk(Context c) {
        return G.calm(c) ? 0xAA8A6415 : 0x99E8C46A;
    }

    /** The whole row of a VIP: a soft gold card, so the row stands out among the others. */
    static android.graphics.drawable.Drawable card(Context c, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(c, r));
        d.setColor(G.calm(c) ? 0xFFFDF5E2 : 0x26D9AE4A);
        d.setStroke(Math.max(1, Math.round(dp(c, 1))), G.calm(c) ? 0x66B98C2E : 0x66D9AE4A);
        return d;
    }

    private static float dp(Context c, float v) { return G.dp(c, v); }
}
