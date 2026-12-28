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

/** Two stills of the three-tab, dark, glass-keypad shape, drawn in 3R Phone's own style. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks4 {

    private Context c;
    private int dp(float v) { return G.dp(c, v); }

    private static final int BG = 0xFF0E1311;
    private static final int CARD = 0xFF18201C;
    private static final int TXT = 0xFFFFFFFF;
    private static final int SUB = 0xFF9DB3A6;
    private static final int GREEN = 0xFF4E9E6A;

    @Test public void theLogWithThreeTabs() throws Exception {
        start();
        FrameLayout root = screen(false);
        shoot(root, "45-dark-log", 822, 1782);
    }

    @Test public void theKeypadOverTheLog() throws Exception {
        start();
        FrameLayout root = screen(true);
        shoot(root, "46-dark-keypad", 822, 1782);
    }

    /** The whole screen; with {@code keypad} the glass panel is raised over the log. */
    private FrameLayout screen(boolean keypad) {
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(18), dp(18), 0);

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = G.tv(c, "المكالمات", 24, TXT);
        title.setTypeface(Loc.bold());
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        View more = T.badge(c, R.drawable.ic_more, 40, 20, G.round(c, dp(20), 0xFF1E2823), TXT);
        head.addView(more);
        col.addView(head);

        LinearLayout search = new LinearLayout(c);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setBackground(G.round(c, dp(20), CARD));
        search.setPadding(dp(14), 0, dp(14), 0);
        ImageView si = new ImageView(c);
        si.setImageResource(R.drawable.ic_search);
        si.setColorFilter(SUB);
        search.addView(si, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView hint = G.tv(c, "ابحث في الأسماء والأرقام", 13, SUB);
        hint.setPadding(dp(10), 0, 0, 0);
        search.addView(hint, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(42));
        slp.topMargin = dp(14);
        col.addView(search, slp);

        TextView day = G.tv(c, "النهاردة", 12, SUB);
        day.setPadding(dp(4), dp(16), dp(4), dp(8));
        col.addView(day);

        String[][] rows = {
                {"أبو ركان", "01002846010", "4:32 م"},
                {"منى عبد الله", "01001112222", "2:05 م"},
                {"محمود النجار", "01234567890", "11:18 ص"},
                {"سارة", "01198765432", "امبارح"},
                {"هدى فتحي", "01566667777", "امبارح"},
        };
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            TextView av = G.tv(c, r[0].substring(0, 1), 15, 0xFFCFE7D8);
            av.setGravity(Gravity.CENTER);
            av.setTypeface(Loc.bold());
            av.setBackground(G.round(c, dp(20), 0xFF24382C));
            row.addView(av, new LinearLayout.LayoutParams(dp(40), dp(40)));

            LinearLayout mid = new LinearLayout(c);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(dp(12), 0, dp(12), 0);
            TextView nm = G.tv(c, r[0], 16, TXT);
            nm.setTypeface(Loc.bold());
            nm.setGravity(Gravity.START);
            mid.addView(nm, new LinearLayout.LayoutParams(-1, dp(22)));
            TextView sub = G.tv(c, r[1], 11, SUB);
            sub.setGravity(Gravity.START);
            mid.addView(sub, new LinearLayout.LayoutParams(-1, dp(16)));
            row.addView(mid, new LinearLayout.LayoutParams(dp(238), -2));

            row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
            TextView tm = G.tv(c, r[2], 11, SUB);
            tm.setGravity(Gravity.END);
            row.addView(tm, new LinearLayout.LayoutParams(dp(70), dp(20)));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, dp(62));
            col.addView(row, rlp);
        }

        col.addView(new View(c), new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout bottom = new LinearLayout(c);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(0, dp(10), 0, dp(18));
        View dial = T.badge(c, R.drawable.ic_dialpad, 58, 26, G.round(c, dp(29), GREEN), TXT);
        bottom.addView(dial, new LinearLayout.LayoutParams(dp(58), dp(58)));

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER);
        bar.setBackground(G.round(c, dp(30), CARD));
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        Object[][] tabs = {{"المكالمات", "ic_call", true}, {"الأسماء", "ic_people", false}, {"المفضلة", "ic_star", false}};
        for (Object[] t : tabs) {
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            if ((Boolean) t[2]) cell.setBackground(G.round(c, dp(24), 0xFF223027));
            ImageView iv = new ImageView(c);
            iv.setImageResource(res((String) t[1]));
            iv.setColorFilter(((Boolean) t[2]) ? GREEN : SUB);
            cell.addView(iv, new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView lb = G.tv(c, (String) t[0], 10, ((Boolean) t[2]) ? TXT : SUB);
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(0, dp(3), 0, 0);
            cell.addView(lb);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(96), dp(48));
            clp.leftMargin = dp(3);
            clp.rightMargin = dp(3);
            bar.addView(cell, clp);
        }
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(60), 1f);
        blp.leftMargin = dp(12);
        bottom.addView(bar, blp);
        col.addView(bottom);

        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        if (keypad) {
            // the dim over the log
            View dim = new View(c);
            dim.setBackgroundColor(0x66000000);
            root.addView(dim, new FrameLayout.LayoutParams(-1, -1));

            LinearLayout panel = new LinearLayout(c);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            panel.setBackground(glass());
            panel.setPadding(dp(20), dp(14), dp(20), dp(16));
            panel.setGravity(Gravity.CENTER_HORIZONTAL);

            View grab = new View(c);
            grab.setBackground(G.round(c, dp(2), 0x66FFFFFF));
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(42), dp(4));
            glp.gravity = Gravity.CENTER_HORIZONTAL;
            panel.addView(grab, glp);

            TextView typed = G.tv(c, "01002846010", 26, TXT);
            typed.setGravity(Gravity.CENTER);
            typed.setTypeface(Loc.light());
            typed.setPadding(0, dp(14), 0, dp(10));
            panel.addView(typed);

            String[][] keys = {
                    {"1", ""}, {"2", "ABC"}, {"3", "DEF"},
                    {"4", "GHI"}, {"5", "JKL"}, {"6", "MNO"},
                    {"7", "PQRS"}, {"8", "TUV"}, {"9", "WXYZ"},
                    {"*", ""}, {"0", "+"}, {"#", ""},
            };
            for (int r = 0; r < 4; r++) {
                LinearLayout line = new LinearLayout(c);
                line.setGravity(Gravity.CENTER);
                line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);   // a keypad reads left to right in every language
                for (int k = 0; k < 3; k++) {
                    String[] key = keys[r * 3 + k];
                    LinearLayout cell = new LinearLayout(c);
                    cell.setOrientation(LinearLayout.VERTICAL);
                    cell.setGravity(Gravity.CENTER);
                    TextView digit = G.tv(c, key[0], 24, TXT);
                    digit.setTypeface(Loc.light());
                    cell.addView(digit);
                    TextView letters = G.tv(c, key[1], 9, SUB);
                    letters.setPadding(0, dp(2), 0, 0);
                    cell.addView(letters);
                    line.addView(cell, new LinearLayout.LayoutParams(dp(96), dp(58)));
                }
                // Full width, so the three keys sit on the panel's own centre line.
                panel.addView(line, new LinearLayout.LayoutParams(-1, dp(58)));
            }

            View call = T.badge(c, R.drawable.ic_call, 56, 26, G.round(c, dp(28), GREEN), TXT);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(56), dp(56));
            clp.gravity = Gravity.CENTER_HORIZONTAL;
            clp.topMargin = dp(12);
            panel.addView(call, clp);

            FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            plp.bottomMargin = dp(86);
            root.addView(panel, plp);
        }
        return root;
    }

    /** A frosted panel: a dark translucent fill with a hairline on top, like glass over the list. */
    private android.graphics.drawable.Drawable glass() {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xF2242E28, 0xF5161D19});
        d.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        d.setStroke(dp(1), 0x33FFFFFF);
        return d;
    }

    private void start() {
        c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(c, "ar");
    }

    private int res(String name) {
        return c.getResources().getIdentifier(name, "drawable", c.getPackageName());
    }

    private void shoot(View root, String name, int w, int h) throws Exception {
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
