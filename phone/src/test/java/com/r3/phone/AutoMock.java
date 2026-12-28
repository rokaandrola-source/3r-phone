package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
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

/** A design still: the app as it would look on a car display, wide and dark, for a design decision only. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w1280dp-h720dp-mdpi")
public class AutoMock {

    private Context c;
    private int dp(float v) { return G.dp(c, v); }

    @Test public void theCarScreen() throws Exception {
        c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(c, "ar");

        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0xFF0E1411);


        LinearLayout main = new LinearLayout(c);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(dp(26), dp(18), dp(26), dp(18));

        LinearLayout tabs = new LinearLayout(c);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        tabs.addView(chip("الاتصال", R.drawable.ic_dialpad, false));
        tabs.addView(chip("السجل", R.drawable.ic_history, true));
        tabs.addView(chip("الأسماء", R.drawable.ic_people, false));
        main.addView(tabs);
        TextView title = G.tv(c, "السجل", 26, 0xFFFFFFFF);
        title.setTypeface(Loc.bold());
        title.setPadding(0, dp(10), 0, dp(10));
        main.addView(title);

        String[][] rows = {
                {"أبو ركان", "01002846010", "4:32 م", "3:12"},
                {"منى عبد الله", "01001112222", "2:05 م", "1:40"},
                {"محمود النجار", "01234567890", "11:18 ص", "0:48"},
                {"سارة", "01198765432", "امبارح", "6:03"},
                {"هدى فتحي", "01566667777", "امبارح", "2:21"},
        };
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            row.setBackground(G.round(c, dp(14), 0xFF1B2620));

            TextView av = G.tv(c, r[0].substring(0, 1), 22, 0xFFBFE3CC);
            av.setGravity(Gravity.CENTER);
            av.setTypeface(Loc.bold());
            av.setBackground(G.round(c, dp(26), 0xFF24382C));
            row.addView(av, new LinearLayout.LayoutParams(dp(52), dp(52)));

            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(16), 0, 0, 0);
            TextView nm = G.tv(c, r[0], 22, 0xFFFFFFFF);
            nm.setTypeface(Loc.bold());
            col.addView(nm);
            col.addView(G.tv(c, r[1] + "  \u2022  " + r[2], 15, 0xFF9DB3A6));
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView dur = G.tv(c, r[3], 17, 0xFF9DB3A6);
            dur.setPadding(0, 0, dp(14), 0);
            row.addView(dur);

            View call = T.badge(c, R.drawable.ic_call, 52, 26, G.round(c, dp(26), 0xFF3E8E5F), 0xFFFFFFFF);
            row.addView(call);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(10);
            main.addView(row, lp);
        }
        root.addView(main, new FrameLayout.LayoutParams(-1, -1));

        int w = 1280, h = 720;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "39-android-auto.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    private View chip(String label, int icon, boolean on) {
        LinearLayout v = new LinearLayout(c);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(14), dp(8), dp(14), dp(8));
        v.setBackground(G.round(c, dp(18), on ? 0xFF2C4436 : 0xFF161F1A));
        View b = T.badge(c, icon, 34, 18, G.round(c, dp(17), 0x00000000), on ? 0xFFFFFFFF : 0xFF9DB3A6);
        v.addView(b);
        TextView t = G.tv(c, label, 15, on ? 0xFFFFFFFF : 0xFF9DB3A6);
        t.setPadding(dp(8), 0, 0, 0);
        v.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(10);
        v.setLayoutParams(lp);
        return v;
    }

    private View railItem(int icon, String label, boolean on) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(14), 0, dp(14));
        if (on) v.setBackground(G.round(c, dp(16), 0xFF1E2E25));
        View b = T.badge(c, icon, 56, 30, G.round(c, dp(28), on ? 0xFF3E8E5F : 0x00000000),
                on ? 0xFFFFFFFF : 0xFF9DB3A6);
        v.addView(b);
        TextView t = G.tv(c, label, 15, on ? 0xFFFFFFFF : 0xFF9DB3A6);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, 0);
        v.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(14);
        v.setLayoutParams(lp);
        return v;
    }
}
