package com.r3.phone;

import android.content.Context;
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
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** Three stills for the look build: the icon set, three colour ways, and the smaller tab bar. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks2 {

    private Context c;
    private int dp(float v) { return G.dp(c, v); }

    @Test public void theIconSet() throws Exception {
        start();
        LinearLayout page = page(0xFFFAFAF8);
        page.addView(head("الأيقونات — خط رفيع"));
        String[][] set = {
                {"الاتصال", "ic_call"}, {"فايتة", "ic_missed"}, {"الأسماء", "ic_people"}, {"لوحة الأرقام", "ic_dialpad"},
                {"بحث", "ic_search"}, {"الإعدادات", "ic_gear"}, {"مفضل", "ic_star"}, {"محجوب", "ic_block"},
        };
        LinearLayout grid = new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int r = 0; r < 2; r++) {
            LinearLayout line = new LinearLayout(c);
            line.setGravity(Gravity.CENTER);
            for (int k = 0; k < 4; k++) {
                String[] it = set[r * 4 + k];
                LinearLayout cell = new LinearLayout(c);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                ImageView iv = new ImageView(c);
                iv.setImageResource(res(it[1]));
                iv.setColorFilter(0xFF2B3A32);
                cell.addView(iv, new LinearLayout.LayoutParams(dp(46), dp(46)));
                TextView t = G.tv(c, it[0], 12, 0x991B1B1B);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, dp(10), 0, 0);
                cell.addView(t);
                line.addView(cell, new LinearLayout.LayoutParams(dp(92), dp(104)));
            }
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
            llp.topMargin = dp(16);
            page.addView(line, llp);
        }
        shoot(page, "40-icons", 822, 1100);
    }

    @Test public void threeColourWays() throws Exception {
        start();
        LinearLayout page = page(0xFFF2F1EC);
        page.addView(head("ثلاث ألوان تختار منها"));
        Object[][] ways = {
                {"أزرق مطفي", 0xFF4A6B8A, 0xFFE8EEF3},
                {"رمادي دافئ", 0xFF6B6259, 0xFFF0EBE4},
                {"أخضر زيتي", 0xFF4E6B4E, 0xFFE9EFE7},
        };
        for (Object[] w : ways) {
            String name = (String) w[0];
            int accent = (Integer) w[1];
            int tint = (Integer) w[2];
            LinearLayout card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(G.round(c, dp(18), 0xFFFFFFFF));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));

            TextView t = G.tv(c, name, 15, 0xFF1B1B1B);
            t.setTypeface(Loc.bold());
            card.addView(t);

            LinearLayout demo = new LinearLayout(c);
            demo.setOrientation(LinearLayout.VERTICAL);
            demo.setBackground(G.round(c, dp(14), tint));
            demo.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout top = new LinearLayout(c);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView badge = G.tv(c, "42 د", 12, 0xFFFFFFFF);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(G.round(c, dp(11), accent));
            badge.setPadding(dp(10), dp(4), dp(10), dp(4));
            top.addView(badge);
            TextView name2 = G.tv(c, "أبو ركان", 16, 0xFF1B1B1B);
            name2.setTypeface(Loc.bold());
            name2.setPadding(dp(10), 0, 0, 0);
            top.addView(name2, new LinearLayout.LayoutParams(0, -2, 1f));
            View call = T.badge(c, R.drawable.ic_call, 36, 18, G.round(c, dp(18), accent), 0xFFFFFFFF);
            top.addView(call);
            demo.addView(top);

            LinearLayout tabs = new LinearLayout(c);
            tabs.setPadding(0, dp(10), 0, 0);
            String[] tl = {"الاتصال", "السجل", "الأسماء"};
            for (int i = 0; i < 3; i++) {
                TextView tab = G.tv(c, tl[i], 13, i == 0 ? accent : 0x991B1B1B);
                tab.setGravity(Gravity.CENTER);
                tab.setTypeface(i == 0 ? Loc.bold() : Loc.regular());
                tab.setBackground(i == 0 ? G.round(c, dp(10), 0xFFFFFFFF) : null);
                tab.setPadding(dp(8), dp(6), dp(8), dp(6));
                tabs.addView(tab, new LinearLayout.LayoutParams(dp(96), dp(32)));
            }
            demo.addView(tabs);
            card.addView(demo);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(14);
            page.addView(card, lp);
        }
        shoot(page, "41-colours", 822, 1100);
    }

    @Test public void theSmallerTabBar() throws Exception {
        start();
        LinearLayout page = page(0xFFFAFAF8);
        page.addView(head("شريط التابات — أصغر وأنضف"));

        LinearLayout screen = new LinearLayout(c);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackground(G.round(c, dp(20), 0xFFFFFFFF));
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(16));
        for (String[] r : new String[][]{{"أبو ركان", "4:32 م"}, {"منى عبد الله", "2:05 م"}, {"سارة", "امبارح"}}) {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(9), 0, dp(9));
            TextView av = G.tv(c, r[0].substring(0, 1), 15, 0xFF2B3A32);
            av.setGravity(Gravity.CENTER);
            av.setBackground(G.round(c, dp(17), 0xFFE7EFE7));
            row.addView(av, new LinearLayout.LayoutParams(dp(34), dp(34)));
            TextView nm = G.tv(c, r[0], 15, 0xFF1B1B1B);
            nm.setPadding(dp(12), 0, dp(12), 0);
            nm.setSingleLine(true);
            row.addView(nm, new LinearLayout.LayoutParams(dp(200), dp(26)));
            row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
            TextView tm = G.tv(c, r[1], 12, 0x991B1B1B);
            tm.setGravity(Gravity.END);
            row.addView(tm, new LinearLayout.LayoutParams(dp(80), dp(22)));
            body.addView(row);
        }
        screen.addView(body);

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bar.setBackground(G.round(c, 0, 0xFFFFFFFF));
        Object[][] tabs = {{"الاتصال", "ic_dialpad", true}, {"السجل", "ic_history", false},
                {"الأسماء", "ic_people", false}, {"المزيد", "ic_more", false}};
        for (Object[] tb : tabs) {
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            ImageView iv = new ImageView(c);
            iv.setImageResource(res((String) tb[1]));
            iv.setColorFilter(((Boolean) tb[2]) ? 0xFF3F6B4A : 0xFF9A9A94);
            cell.addView(iv, new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView t = G.tv(c, (String) tb[0], 10, ((Boolean) tb[2]) ? 0xFF3F6B4A : 0xFF9A9A94);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(3), 0, 0);
            cell.addView(t);
            bar.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        View hair = new View(c);
        hair.setBackgroundColor(0x141B1B1B);
        screen.addView(hair, new LinearLayout.LayoutParams(-1, dp(1)));
        screen.addView(bar);
        page.addView(screen);
        shoot(page, "42-tabbar", 822, 900);
    }

    private void start() {
        c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putInt("theme", 3)
                .putInt("accent", 6).putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(c, "ar");
    }

    private LinearLayout page(int bg) {
        LinearLayout page = new LinearLayout(c);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(bg);
        page.setPadding(dp(22), dp(26), dp(22), dp(26));
        return page;
    }

    private View head(String label) {
        TextView t = G.tv(c, label, 17, 0xFF1B1B1B);
        t.setTypeface(Loc.bold());
        t.setPadding(0, 0, 0, dp(18));
        return t;
    }

    private int res(String name) {
        return c.getResources().getIdentifier(name, "drawable", c.getPackageName());
    }

    private void shoot(View page, String name, int w, int h) throws Exception {
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0xFFFAFAF8);
        root.addView(page, new FrameLayout.LayoutParams(w, -2));
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }
}
