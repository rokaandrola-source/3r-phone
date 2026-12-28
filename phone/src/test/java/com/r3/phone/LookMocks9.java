package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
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

/** The light glassy shape he sent: white page, big title, All/Missed, the log, and the keypad as a glass panel. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks9 {

    private Activity a;
    private int dp(float v) { return G.dp(a, v); }

    private static final int PAGE = 0xFFFAFAF8;
    private static final int INK = 0xFF1B1B1B;
    private static final int MUTED = 0x991B1B1B;
    private static final int GREEN = 0xFF4E9E6A;

    @Test public void theLog() throws Exception { shot(false, "52-light-log"); }

    @Test public void theKeypadOverIt() throws Exception { shot(true, "53-light-keypad"); }

    private void shot(boolean keypad, String name) throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();

        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(PAGE);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(16), dp(18), 0);

        // the big title, and the menu dot on the far side
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = G.tv(a, "المكالمات", 30, INK);
        title.setTypeface(Loc.bold());
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        View more = T.badge(a, R.drawable.ic_more, 40, 20, G.round(a, 20, 0xFFF1F2EE), INK);
        head.addView(more);
        col.addView(head);

        // All / Missed
        LinearLayout seg = new LinearLayout(a);
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        seg.setBackground(G.round(a, 22, 0xFFF1F2EE));
        String[] tabs = {"الكل", "الفايتة"};
        for (int i = 0; i < tabs.length; i++) {
            TextView p = G.tv(a, tabs[i], 14, i == 0 ? INK : MUTED);
            if (i == 0) p.setTypeface(Loc.bold());
            p.setGravity(Gravity.CENTER);
            p.setPadding(0, dp(9), 0, dp(9));
            if (i == 0) p.setBackground(G.round(a, 18, 0xFFFFFFFF));
            seg.addView(p, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(18);
        col.addView(seg, slp);

        // the log: a name, and under it the line, the wifi and the country
        String[][] rows = {
                {"أبو ركان", "4:32 م", "1"},
                {"منى عبد الله", "2:05 م", "1"},
                {"محمود النجار", "11:18 ص", "2"},
                {"سارة", "امبارح", "1"},
                {"هدى فتحي", "امبارح", "2"},
                {"عم رجب", "امبارح", "1"},
                {"عمر خالد", "امبارح", "2"},
                {"نورا سامي", "امبارح", "1"},
                {"حسن عبد العال", "الجمعة", "1"},
                {"أمينة", "الجمعة", "2"},
                {"كريم فؤاد", "الجمعة", "1"},
        };
        for (int i = 0; i < rows.length; i++) {
            col.addView(row(rows[i]));
            if (i < rows.length - 1) {
                View rule = new View(a);
                rule.setBackgroundColor(0x0F000000);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, 1);
                rl.leftMargin = dp(56);
                col.addView(rule, rl);
            }
        }

        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        if (keypad) {
            View dim = new View(a);
            dim.setBackgroundColor(0x14FFFFFF);
            root.addView(dim, new FrameLayout.LayoutParams(-1, -1));

            // what the glass has to show through: the page as it is behind the panel, blurred
            Bitmap behind = blurredPage(root);
            glassBlur = new GlassBlur(behind, new float[]{dp(28), dp(28), dp(28), dp(28), 0, 0, 0, 0}, 0x8AFFFFFF);

            LinearLayout panel = new LinearLayout(a);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            panel.setBackground(glassBlur);
            glassPanel = panel;
            panel.setPadding(dp(20), dp(12), dp(20), dp(120));
            panel.setGravity(Gravity.CENTER_HORIZONTAL);

            View grab = new View(a);
            grab.setBackground(G.round(a, dp(2), 0x33000000));
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(44), dp(4));
            glp.gravity = Gravity.CENTER_HORIZONTAL;
            panel.addView(grab, glp);

            String[][] keys = {
                    {"1", ""}, {"2", "ABC"}, {"3", "DEF"},
                    {"4", "GHI"}, {"5", "JKL"}, {"6", "MNO"},
                    {"7", "PQRS"}, {"8", "TUV"}, {"9", "WXYZ"},
                    {"*", ""}, {"0", "+"}, {"#", ""},
            };
            for (int r = 0; r < 4; r++) {
                LinearLayout line = new LinearLayout(a);
                line.setGravity(Gravity.CENTER);
                line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);   // a keypad reads left to right in every language
                for (int k = 0; k < 3; k++) {
                    String[] key = keys[r * 3 + k];
                    LinearLayout cell = new LinearLayout(a);
                    cell.setOrientation(LinearLayout.VERTICAL);
                    cell.setGravity(Gravity.CENTER);
                    TextView digit = G.tv(a, key[0], 30, INK);
                    digit.setTypeface(Loc.light());
                    digit.setGravity(Gravity.CENTER);
                    cell.addView(digit);
                    TextView letters = G.tv(a, key[1], 10, MUTED);
                    letters.setGravity(Gravity.CENTER);
                    cell.addView(letters);
                    line.addView(cell, new LinearLayout.LayoutParams(0, dp(64), 1f));
                }
                panel.addView(line, new LinearLayout.LayoutParams(-1, -2));
            }

            // one green button per line, side by side under the keys
            LinearLayout lines = new LinearLayout(a);
            lines.setGravity(Gravity.CENTER);
            lines.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            for (int i = 1; i <= 2; i++) {
                LinearLayout btn = new LinearLayout(a);
                btn.setGravity(Gravity.CENTER);
                btn.setPadding(dp(10), 0, dp(10), 0);
                btn.setBackground(G.round(a, 21, GREEN));
                ImageView ic = new ImageView(a);
                ic.setImageResource(R.drawable.ic_call);
                ic.setColorFilter(0xFFFFFFFF);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(13), dp(13));
                ilp.leftMargin = dp(8);
                btn.addView(ic, ilp);
                TextView t = G.tv(a, "الشريحة " + i, 12, 0xFFFFFFFF);
                t.setTextColor(0xFFFFFFFF);
                btn.addView(t);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(42), 1f);
                blp.leftMargin = dp(6);
                blp.rightMargin = dp(6);
                lines.addView(btn, blp);
            }
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
            llp.topMargin = dp(12);
            panel.addView(lines, llp);

            // the panel runs all the way down behind the bar: the bar is the thing in front of it
            FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            plp.bottomMargin = 0;
            root.addView(panel, plp);
        }

        // the oval bar with the three places, and the squares button beside it
        LinearLayout bottom = new LinearLayout(a);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(dp(18), 0, dp(18), dp(14));

        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER);
        bar.setBackground(G.round(a, 39, 0xFFFFFFFF));
        bar.setPadding(dp(12), dp(12), dp(12), dp(12));
        Object[][] tabs3 = {{"المكالمات", "ic_call", true}, {"الأسماء", "ic_people", false}, {"المفضلة", "ic_star", false}};
        for (Object[] t : tabs3) {
            LinearLayout cell = new LinearLayout(a);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            if ((Boolean) t[2]) cell.setBackground(G.round(a, 25, 0xFFF1F2EE));
            ImageView iv = new ImageView(a);
            iv.setImageResource(res((String) t[1]));
            iv.setColorFilter(((Boolean) t[2]) ? GREEN : MUTED);
            cell.addView(iv, new LinearLayout.LayoutParams(dp(17), dp(17)));
            TextView lb = G.tv(a, (String) t[0], 10, ((Boolean) t[2]) ? INK : MUTED);
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(0, dp(3), 0, 0);
            cell.addView(lb);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(84), dp(50));
            clp.leftMargin = dp(4);
            clp.rightMargin = dp(4);
            bar.addView(cell, clp);
        }
        // the round button first, so in a right-to-left page it lands on the thumb side, beside the bar
        View squares = T.badge(a, R.drawable.ic_dialpad, 58, 26, G.round(a, 29, GREEN), 0xFFFFFFFF);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(dp(58), dp(58));
        qlp.leftMargin = dp(12);
        bottom.addView(squares, qlp);

        // no shadow and no edge: the bar is plain white sitting straight on the glass, and the
        // difference between the two is the glass being glass
        bar.setBackground(G.round(a, 39, 0xFFFFFFFF));
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(0, dp(78), 1f);
        bottom.addView(bar, blp2);

        FrameLayout.LayoutParams blp3 = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        root.addView(bottom, blp3);

        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        if (glassBlur != null && glassPanel != null) glassBlur.setOffset(glassPanel.getTop());

        float scale = 2f;
        Bitmap bmp = Bitmap.createBitmap((int) (w * scale), (int) (h * scale), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.scale(scale, scale);
        root.draw(canvas);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    /** One call-log row: the face, the name, and the small badges that say where the call came from. */
    private View row(String[] r) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(11), 0, dp(11));

        FrameLayout face = new FrameLayout(a);
        GradientDrawable oval = new GradientDrawable();
        oval.setShape(GradientDrawable.OVAL);
        oval.setColor(0xFFE3EDE3);
        face.setBackground(oval);
        TextView letter = G.tv(a, r[0].substring(0, 1), 16, 0xFF3F6B4A);
        letter.setTypeface(Loc.bold());
        letter.setGravity(Gravity.CENTER);
        face.addView(letter, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        row.addView(face, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout mid = new LinearLayout(a);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(12), 0);
        TextView nm = G.tv(a, r[0], 16, INK);
        nm.setTypeface(Loc.bold());
        mid.addView(nm);

        LinearLayout badges = new LinearLayout(a);
        badges.setGravity(Gravity.CENTER_VERTICAL);
        badges.setPadding(0, dp(4), 0, 0);
        badges.addView(chip("الشريحة " + r[2]));
        badges.addView(chip("واي فاي"));
        badges.addView(chip("مصر"));
        mid.addView(badges);
        row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView when = G.tv(a, r[1], 12, MUTED);
        when.setGravity(Gravity.END);
        row.addView(when);
        return row;
    }

    private View chip(String label) {
        TextView t = G.tv(a, label, 8.5f, 0x881B1B1B);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(5), dp(1.5f), dp(5), dp(1.5f));
        t.setBackground(G.round(a, 6, 0xFFF1F2EE));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(4);
        t.setLayoutParams(p);
        return t;
    }

    private int res(String name) {
        return a.getResources().getIdentifier(name, "drawable", a.getPackageName());
    }

    /** Glass over the log: a white panel you can still see the list through, with a hairline on top. */
    private GlassBlur glassBlur;
    private LinearLayout glassPanel;

    /** The page behind the glass, blurred the cheap way: shrink it, then blow it back up. */
    private Bitmap blurredPage(FrameLayout root) {
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(full));
        Bitmap small = Bitmap.createScaledBitmap(full, Math.max(1, w / 20), Math.max(1, h / 20), true);
        return Bitmap.createScaledBitmap(small, w, h, true);
    }

    /** The glass sheet: the blurred page showing through, with a thin white wash over it. */
    private class GlassBlur extends android.graphics.drawable.Drawable {
        private final Bitmap page;
        private final float[] radii;
        private final int wash;
        private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint washPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int offset;

        GlassBlur(Bitmap page, float[] radii, int wash) {
            this.page = page;
            this.radii = radii;
            this.wash = wash;
            washPaint.setColor(wash);
        }

        void setOffset(int top) { offset = top; }

        @Override public void draw(Canvas c) {
            RectF me = new RectF(0, 0, getBounds().width(), getBounds().height());
            Path shape = new Path();
            shape.addRoundRect(me, radii, Path.Direction.CW);
            c.save();
            c.clipPath(shape);
            c.translate(0, -offset);          // line the page up under the sheet
            c.drawBitmap(page, 0, 0, bitmapPaint);
            c.restore();
            c.drawPath(shape, washPaint);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private android.graphics.drawable.Drawable glass() {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xE9FFFFFF, 0xF1FFFFFF, 0xF6FFFFFF});
        d.setCornerRadii(new float[]{dp(28), dp(28), dp(28), dp(28), 0, 0, 0, 0});
        d.setStroke(dp(1), 0x1F000000);
        return d;
    }
}
