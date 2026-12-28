package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/** A log row opened up: the history with that person, and the five things you can do from it. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class RowExpandShot {

    private Activity a;
    private int dp(float v) { return G.dp(a, v); }

    @Test public void theOpenRow() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).putString("vip", G.key("+201006962478")).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setBackgroundColor(0xFFFAFAF8);
        page.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView head = G.tv(a, "المكالمات", 26, 0xFF1B1B1B);
        head.setTypeface(Loc.bold());
        page.addView(head);

        LinearLayout seg = new LinearLayout(a);
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        seg.setBackground(G.round(a, 22, 0xFFF1F2EE));
        String[] tabs = {"الكل", "الفايتة"};
        for (int i = 0; i < tabs.length; i++) {
            TextView p = G.tv(a, tabs[i], 14, i == 0 ? 0xFF1B1B1B : 0x991B1B1B);
            if (i == 0) { p.setTypeface(Loc.bold()); p.setBackground(G.round(a, 18, 0xFFFFFFFF)); }
            p.setGravity(Gravity.CENTER);
            p.setPadding(0, dp(9), 0, dp(9));
            seg.addView(p, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(14);
        slp.bottomMargin = dp(6);
        page.addView(seg, slp);

        page.addView(row("أبو ركان", "+201111111111", "الشريحة 2 · مصر", "2:05 م", false, false));
        page.addView(row("سارة جمال", "+201006962478", "الشريحة 1 · واي فاي · مصر", "4:32 م", true, true));
        page.addView(row("محمود النجار", "+201222222222", "الشريحة 1 · مصر", "11:18 ص", false, false));

        FrameLayout root = new FrameLayout(a);
        root.addView(page, new FrameLayout.LayoutParams(-1, -2));
        int w = a.getResources().getDisplayMetrics().widthPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        root.layout(0, 0, w, root.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(w * 2, root.getMeasuredHeight() * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(2f, 2f);
        root.draw(c);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "57-row-open.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    private View row(String name, String number, String sub, String when, boolean vip, boolean open) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(vip ? Vip.card(a, 20) : T.card(a, 20));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(8);
        card.setLayoutParams(clp);

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(14), dp(9), dp(14), dp(9));

        AvatarView av = new AvatarView(a, 40);
        av.setVip(vip);
        av.bind(name, null, number);
        top.addView(av, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout mid = new LinearLayout(a);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(12), 0);
        TextView nm = G.tv(a, name, 16, vip ? Vip.nameInk(a, false) : 0xFF1B1B1B);
        nm.setTypeface(Loc.bold());
        mid.addView(nm);
        TextView s = G.tv(a, sub, 11, vip ? Vip.subInk(a) : 0x991B1B1B);
        s.setPadding(0, dp(3), 0, 0);
        mid.addView(s);
        top.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView t = G.tv(a, when, 12, vip ? Vip.subInk(a) : 0x991B1B1B);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = dp(10);
        top.addView(t, tl);

        View call = T.onAccent(T.badge(a, R.drawable.ic_call, 34, 17,
                G.circle(vip ? 0xFFB98C2E : G.callGreen(a)), 0xFFFFFFFF));
        LinearLayout.LayoutParams callp = new LinearLayout.LayoutParams(dp(34), dp(34));
        callp.leftMargin = dp(12);
        top.addView(call, callp);
        card.addView(top);

        if (open) {
            View rule = new View(a);
            rule.setBackgroundColor(vip ? 0x33B98C2E : 0x0F000000);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, 1);
            rl.leftMargin = dp(14);
            rl.rightMargin = dp(14);
            card.addView(rule, rl);

            // when we last spoke, and how many times
            LinearLayout hist = new LinearLayout(a);
            hist.setGravity(Gravity.CENTER_VERTICAL);
            hist.setPadding(dp(16), dp(10), dp(16), dp(2));
            int ink = vip ? 0xCC8A6415 : 0x991B1B1B;
            TextView hl = G.tv(a, "كلمتوا بعض 7 مرات · آخر مرة امبارح 4:32 م", 12, ink);
            hl.setTextColor(ink);
            hl.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_history, 0, 0, 0);
            hl.setCompoundDrawablePadding(dp(7));
            android.graphics.drawable.Drawable[] ds = hl.getCompoundDrawablesRelative();
            if (ds[0] != null) {
                ds[0].setBounds(0, 0, dp(14), dp(14));
                ds[0].setTint(ink);
            }
            hist.addView(hl, new LinearLayout.LayoutParams(-1, -2));
            card.addView(hist);

            // the five things you can do with this person
            LinearLayout acts = new LinearLayout(a);
            acts.setGravity(Gravity.CENTER);
            acts.setPadding(dp(6), dp(6), dp(6), dp(12));
            Object[][] btns = {
                    {"مشاركة", "ic_share", 0xFF5E5CE6},
                    {"نسخ الرقم", "ic_copy", 0xFF8A8A85},
                    {"رسالة", "ic_sms", 0xFF0A84FF},
                    {"اتصال", "ic_call", G.callGreen(a)},
                    {"واتساب", "ic_sms", 0xFF25D366},
            };
            for (Object[] b : btns) {
                LinearLayout cell = new LinearLayout(a);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                View disc = T.badge(a, res((String) b[1]), 34, 17, G.round(a, 17, 0x14000000 | (((Integer) b[2]) & 0x00FFFFFF)), (Integer) b[2]);
                cell.addView(disc);
                TextView lb = G.tv(a, (String) b[0], 10, 0x991B1B1B);
                lb.setGravity(Gravity.CENTER);
                lb.setPadding(0, dp(5), 0, 0);
                cell.addView(lb);
                acts.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
            }
            card.addView(acts);
        }
        return card;
    }

    private int res(String name) {
        return a.getResources().getIdentifier(name, "drawable", a.getPackageName());
    }
}
