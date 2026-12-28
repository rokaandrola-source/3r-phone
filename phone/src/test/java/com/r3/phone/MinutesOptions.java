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

/**
 * A design still, not app code: the same header three times, with the minutes badge written three
 * ways, so the clearest one can be picked before it is built.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class MinutesOptions {

    private static int dp(Activity a, float v) { return G.dp(a, v); }

    @Test public void threeWays() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");

        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xFFFAFAF8);
        page.setPadding(dp(a, 16), dp(a, 24), dp(a, 16), dp(a, 16));

        header(a, page, "1", 0);
        header(a, page, "2", 1);
        header(a, page, "3", 2);

        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        page.layout(0, 0, w, page.getMeasuredHeight());

        Bitmap bmp = Bitmap.createBitmap(w, Math.max(dp(a, 420), page.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        page.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "29-minutes-options.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    private void header(Activity a, LinearLayout page, String label, int variant) {
        // the letter of the option, on its own, so the three are easy to name
        TextView tag = G.tv(a, label, 18, 0x991B1B1B);
        tag.setTypeface(Loc.bold());
        tag.setPadding(0, dp(a, 16), dp(a, 2), dp(a, 6));
        page.addView(tag);

        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(a, 6), dp(a, 6), 0, dp(a, 6));
        TextView title = G.tv(a, "3R Phone", 32, 0xFF1B1B1B);
        title.setTypeface(Loc.bold());
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        // the badge: same size and weight in all three
        LinearLayout pill = new LinearLayout(a);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(a, 12), dp(a, 7), dp(a, 12), dp(a, 7));
        pill.setBackground(G.round(a, 16, 0xFFE7EFE7));
        if (variant == 0) {
            ImageView clock = T.icon(a, R.drawable.ic_clock, 14, 0xFF1B1B1B);
            LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(dp(a, 14), dp(a, 14));
            il.leftMargin = dp(a, 1);
            il.rightMargin = dp(a, 5);
            pill.addView(clock, il);
            pill.addView(bold(a, "٤٢ د"));
        } else if (variant == 1) {
            pill.addView(bold(a, "النهاردة ٤٢ د"));
        } else {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            pill.setPadding(dp(a, 14), dp(a, 7), dp(a, 14), dp(a, 7));
            TextView big = bold(a, "٤٢ د");
            big.setPadding(0, 0, 0, 0);
            col.addView(big);
            TextView small = G.tv(a, "النهاردة", 9, 0xB31B1B1B);
            small.setPadding(0, dp(a, 1), 0, 0);
            col.addView(small);
            pill.addView(col);
        }
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
        pl.leftMargin = dp(a, 10);
        head.addView(pill, pl);

        View star = T.badge(a, R.drawable.ic_star, 44, 16, G.round(a, 22, 0xFFD9AE4A), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) star.getLayoutParams()).leftMargin = dp(a, 10);
        head.addView(star);
        View gear = T.badge(a, R.drawable.ic_gear, 44, 22, T.card(a, 22), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) gear.getLayoutParams()).leftMargin = dp(a, 10);
        head.addView(gear);
        page.addView(head, new LinearLayout.LayoutParams(-1, -2));

        View line = new View(a);
        line.setBackgroundColor(0xFFEDEFE9);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, dp(a, 1));
        ll.topMargin = dp(a, 6);
        page.addView(line, ll);
    }

    private TextView bold(Activity a, String text) {
        TextView t = G.tv(a, text, 12, 0xFF1B1B1B);
        t.setTypeface(Loc.bold());
        return t;
    }
}
