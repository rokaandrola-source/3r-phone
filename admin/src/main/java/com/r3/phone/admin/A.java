package com.r3.phone.admin;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.Theme;

/** The admin app's look: Tajawal, sage, white cards. Every value comes from the active theme. */
final class A {
    static Theme theme = new Theme();
    private static Typeface reg, bold;

    private A() {}

    static Typeface regular(Context c) {
        if (reg == null) reg = Typeface.createFromAsset(c.getAssets(), "fonts/" + theme.fontRegular);
        return reg;
    }

    static Typeface bold(Context c) {
        if (bold == null) bold = Typeface.createFromAsset(c.getAssets(), "fonts/" + theme.fontBold);
        return bold;
    }

    static void resetFonts() { reg = null; bold = null; }

    static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    static TextView tv(Context c, String s, float sp, int color, boolean b) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(b ? bold(c) : regular(c));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        return t;
    }

    static TextView label(Context c, String s) { return tv(c, s, 13, theme.textMuted, false); }
    static TextView value(Context c, String s) { return tv(c, s, 15, theme.text, true); }
    static TextView big(Context c, String s) { return tv(c, s, 40, theme.text, true); }

    static GradientDrawable round(Context c, int color, float radius, int strokeColor, int strokeWidth) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radius));
        if (strokeWidth > 0) d.setStroke(dp(c, strokeWidth), strokeColor);
        return d;
    }

    static GradientDrawable dashed(Context c, int color, float radius) {
        GradientDrawable d = round(c, Color.TRANSPARENT, radius, color, 2);
        d.setStroke(dp(c, 2), color, dp(c, 6), dp(c, 4));
        return d;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(round(c, theme.surface, theme.cardRadius, theme.border, theme.borderWidth));
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static TextView button(Context c, String s, boolean primary) {
        TextView t = tv(c, s, 16, primary ? theme.onPrimary : theme.text, true);
        t.setGravity(Gravity.CENTER);
        int pv = dp(c, 14);
        t.setPadding(pv, pv, pv, pv);
        t.setBackground(primary ? round(c, theme.primary, theme.innerRadius, 0, 0)
                : round(c, theme.surface, theme.innerRadius, theme.border, theme.borderWidth));
        return t;
    }

    static EditText input(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setTextSize(15);
        e.setTypeface(regular(c));
        e.setTextColor(theme.text);
        e.setHintTextColor(theme.textMuted);
        e.setBackground(dashed(c, theme.border, theme.innerRadius));
        int p = dp(c, 14);
        e.setPadding(p, p, p, p);
        e.setTextDirection(View.TEXT_DIRECTION_RTL);
        return e;
    }

    static TextView pill(Context c, String s) {
        TextView t = tv(c, s, 12, theme.accent, false);
        int ph = dp(c, 10), pv = dp(c, 5);
        t.setPadding(ph, pv, ph, pv);
        t.setBackground(round(c, theme.pillBg, 99, 0, 0));
        return t;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.weight = weight;
        return p;
    }

    static void gap(View v, int dp) {
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) v.getLayoutParams();
        if (p != null) { p.topMargin = dp; v.setLayoutParams(p); }
    }
}
