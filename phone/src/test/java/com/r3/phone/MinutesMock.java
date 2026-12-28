package com.r3.phone;

import android.app.Activity;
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
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Design stills, not app code: two shapes for the day's minutes counter at the top of the app.
 * A: a small pill in the header beside the support star. B: a slim card under the tabs.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class MinutesMock {

    private static int dp(Activity a, float v) { return G.dp(a, v); }

    @Test public void bothShapes() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        shoot("28-minutes-a", true);
        shoot("28-minutes-b", false);
    }

    private void shoot(String name, boolean pillInHeader) throws Exception {
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();

        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFFFAFAF8);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(a, 16), dp(a, 22), dp(a, 16), 0);

        // ---- the header: the app's own top row, with the minutes beside the support star ----
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = G.tv(a, "3R Phone", 22, 0xFF1B1B1B);
        title.setTypeface(Loc.bold());
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        if (pillInHeader) {
            TextView pill = G.tv(a, "٤٢ دقيقة", 13, 0xFF1B1B1B);
            pill.setTypeface(Loc.bold());
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8));
            pill.setBackground(G.round(a, 18, 0xFFEAF1EA));
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
            pl.rightMargin = dp(a, 8);
            head.addView(pill, pl);
        }
        View star = T.badge(a, R.drawable.ic_star, 40, 20, T.card(a, 20), 0xFFFFB300);
        head.addView(star);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2);
        hl.bottomMargin = dp(a, 10);
        page.addView(head, hl);

        // ---- the three tabs ----
        LinearLayout tabs = new LinearLayout(a);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        tabs.setPadding(0, dp(a, 4), 0, dp(a, 8));
        String[] names = {"المفتاح", "السجل", "الأسماء"};
        for (int i = 0; i < names.length; i++) {
            TextView t = G.tv(a, names[i], 14, i == 1 ? 0xFF1B1B1B : 0x8A1B1B1B);
            t.setTypeface(i == 1 ? Loc.bold() : Loc.regular());
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(a, 8), 0, dp(a, 8));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
            tl.rightMargin = dp(a, 6);
            if (i == 1) t.setBackground(G.round(a, 16, 0xFFF1F2EE));
            tabs.addView(t, tl);
        }
        page.addView(tabs);

        // ---- the slim card, second shape ----
        if (!pillInHeader) {
            LinearLayout card = new LinearLayout(a);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
            card.setBackground(T.card(a, 16));
            TextView label = G.tv(a, "مكالمات النهاردة", 13, 0x991B1B1B);
            label.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            card.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView big = G.tv(a, "٤٢ دقيقة", 15, 0xFF1B1B1B);
            big.setTypeface(Loc.bold());
            big.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
            big.setPadding(dp(a, 10), 0, 0, 0);
            card.addView(big, new LinearLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
            cl.bottomMargin = dp(a, 8);
            page.addView(card, cl);
        }

        // ---- the search box and four log rows, so the top reads in context ----
        TextView search = G.tv(a, "ابحث في المكالمات وجهات الاتصال", 14, 0x8A1B1B1B);
        search.setPadding(dp(a, 40), dp(a, 10), dp(a, 14), dp(a, 10));
        search.setBackground(T.card(a, 20));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.bottomMargin = dp(a, 10);
        page.addView(search, sl);

        String[][] rows = {
                {"أبو ركان", "01002846010", "2:14", "النهاردة 4:32 م"},
                {"منى", "01001112222", "0:41", "النهاردة 2:05 م"},
                {"محمود النجار", "01234567890", "5:02", "امبارح 7:18 م"},
        };
        for (String[] r : rows) {
            LinearLayout card = new LinearLayout(a);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            card.setBackground(T.card(a, 18));
            View av = new View(a);
            av.setBackground(G.round(a, 24, 0xFFE7EAE4));
            card.addView(av, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(a, 12), 0, 0, 0);
            TextView nm = G.tv(a, r[0], 16, 0xFF1B1B1B);
            nm.setTypeface(Loc.bold());
            col.addView(nm);
            col.addView(G.tv(a, r[1], 12, 0x991B1B1B));
            card.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView when = G.tv(a, r[2] + "\n" + r[3], 11, 0x991B1B1B);
            when.setGravity(Gravity.END);
            card.addView(when);
            LinearLayout.LayoutParams cl2 = new LinearLayout.LayoutParams(-1, -2);
            cl2.bottomMargin = dp(a, 10);
            page.addView(card, cl2);
        }

        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        ShadowLooper.idleMainLooper();

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }
}
