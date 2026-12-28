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

/** Two more stills: the screen during a call, and a three-frame storyboard of one transition. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks3 {

    private Context c;
    private int dp(float v) { return G.dp(c, v); }

    @Test public void inCallScreen() throws Exception {
        start();
        LinearLayout page = new LinearLayout(c);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setBackgroundColor(0xFFFAFAF8);
        page.setPadding(dp(22), dp(30), dp(22), dp(26));

        TextView who = G.tv(c, "مكالمة جارية", 12, 0x991B1B1B);
        who.setGravity(Gravity.CENTER);
        page.addView(who);

        TextView av = G.tv(c, "أ", 44, 0xFF3F6B4A);
        av.setGravity(Gravity.CENTER);
        av.setTypeface(Loc.bold());
        av.setBackground(G.round(c, dp(52), 0xFFE7EFE7));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(104), dp(104));
        alp.topMargin = dp(22);
        page.addView(av, alp);

        TextView name = G.tv(c, "أبو ركان", 26, 0xFF1B1B1B);
        name.setTypeface(Loc.bold());
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(14), 0, 0);
        page.addView(name);

        TextView num = G.tv(c, "01002846010", 14, 0x991B1B1B);
        num.setGravity(Gravity.CENTER);
        page.addView(num);

        TextView timer = G.tv(c, "12:48", 40, 0xFF1B1B1B);
        timer.setTypeface(Loc.light());
        timer.setGravity(Gravity.CENTER);
        timer.setPadding(0, dp(26), 0, 0);
        page.addView(timer);

        TextView note = G.tv(c, "مكالمة من 12 دقيقة", 12, 0x991B1B1B);
        note.setGravity(Gravity.CENTER);
        page.addView(note);

        String[][] acts = {{"كتم", "ic_mic_off"}, {"سبيكر", "ic_volume"}, {"أرقام", "ic_dialpad"},
                {"تعليق", "ic_pause"}, {"ملاحظة", "ic_note"}};
        LinearLayout grid = new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(28), 0, 0);
        for (int r = 0; r < 2; r++) {
            LinearLayout line = new LinearLayout(c);
            line.setGravity(Gravity.CENTER);
            for (int k = 0; k < (r == 0 ? 3 : 2); k++) {
                String[] a = acts[r * 3 + k];
                LinearLayout cell = new LinearLayout(c);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                ImageView iv = new ImageView(c);
                iv.setImageResource(c.getResources().getIdentifier(a[1], "drawable", c.getPackageName()));
                iv.setColorFilter(0xFF2B3A32);
                cell.addView(iv, new LinearLayout.LayoutParams(dp(24), dp(24)));
                TextView t = G.tv(c, a[0], 11, 0x991B1B1B);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, dp(6), 0, 0);
                cell.addView(t);
                line.addView(cell, new LinearLayout.LayoutParams(dp(104), dp(76)));
            }
            grid.addView(line);
        }
        page.addView(grid);

        LinearLayout bottom = new LinearLayout(c);
        bottom.setGravity(Gravity.CENTER);
        bottom.setPadding(0, dp(26), 0, 0);
        View end = T.badge(c, R.drawable.ic_call_end, 72, 34, G.round(c, dp(36), 0xFFFF3B30), 0xFFFFFFFF);
        bottom.addView(end);
        page.addView(bottom);

        shoot(page, "43-incall", 822, 1782);
    }

    @Test public void theStoryboard() throws Exception {
        start();
        LinearLayout page = new LinearLayout(c);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xFFF2F1EC);
        page.setPadding(dp(18), dp(24), dp(18), dp(24));

        TextView head = G.tv(c, "الحركة: من سطر في السجل لبروفايل الشخص", 16, 0xFF1B1B1B);
        head.setTypeface(Loc.bold());
        head.setPadding(0, 0, 0, dp(16));
        page.addView(head);

        page.addView(frame("١. السطر عادي", 0));
        page.addView(frame("٢. السطر بيتوسّع والبقية بتغيب", 1));
        page.addView(frame("٣. البروفايل كامل", 2));
        shoot(page, "44-storyboard", 822, 1180);
    }

    /** 0: a plain log row. 1: the same row grown and lifted. 2: the profile in its place. */
    private View frame(String label, int step) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.bottomMargin = dp(14);
        box.setLayoutParams(blp);

        TextView t = G.tv(c, label, 12, 0x991B1B1B);
        t.setPadding(dp(4), 0, dp(4), dp(6));
        box.addView(t);

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(G.round(c, dp(16), 0xFFFFFFFF));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        if (step < 2) {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView av = G.tv(c, "أ", step == 1 ? 22 : 17, 0xFF3F6B4A);
            av.setGravity(Gravity.CENTER);
            av.setTypeface(Loc.bold());
            av.setBackground(G.round(c, step == 1 ? dp(28) : dp(21), 0xFFE7EFE7));
            row.addView(av, new LinearLayout.LayoutParams(step == 1 ? dp(56) : dp(42), step == 1 ? dp(56) : dp(42)));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(12), 0, 0, 0);
            TextView nm = G.tv(c, "أبو ركان", step == 1 ? 20 : 16, 0xFF1B1B1B);
            nm.setTypeface(Loc.bold());
            col.addView(nm);
            col.addView(G.tv(c, step == 1 ? "01002846010  ·  3:12" : "4:32 م", 12, 0x991B1B1B));
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            card.addView(row);
            if (step == 1) {
                TextView more = G.tv(c, "كلمته الشهر ده  ·  50 دقيقة", 12, 0x991B1B1B);
                more.setPadding(dp(68), dp(8), 0, 0);
                card.addView(more);
            }
        } else {
            LinearLayout top = new LinearLayout(c);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView av = G.tv(c, "أ", 30, 0xFF3F6B4A);
            av.setGravity(Gravity.CENTER);
            av.setTypeface(Loc.bold());
            av.setBackground(G.round(c, dp(34), 0xFFE7EFE7));
            top.addView(av, new LinearLayout.LayoutParams(dp(68), dp(68)));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(14), 0, 0, 0);
            TextView nm = G.tv(c, "أبو ركان", 22, 0xFF1B1B1B);
            nm.setTypeface(Loc.bold());
            col.addView(nm);
            col.addView(G.tv(c, "01002846010", 13, 0x991B1B1B));
            top.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            card.addView(top);
            LinearLayout acts = new LinearLayout(c);
            acts.setPadding(0, dp(12), 0, 0);
            String[] names = {"اتصال", "رسالة", "مشاركة"};
            for (int i = 0; i < 3; i++) {
                TextView b = G.tv(c, names[i], 12, i == 0 ? 0xFFFFFFFF : 0xFF1B1B1B);
                b.setGravity(Gravity.CENTER);
                b.setBackground(i == 0 ? G.round(c, dp(14), 0xFF3E8E5F) : G.round(c, dp(14), 0xFFF0EFEA));
                b.setPadding(dp(10), dp(8), dp(10), dp(8));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                lp.leftMargin = dp(5);
                lp.rightMargin = dp(5);
                acts.addView(b, lp);
            }
            card.addView(acts);
            TextView tt = G.tv(c, "كلمته الشهر ده  ·  50 دقيقة", 12, 0x991B1B1B);
            tt.setPadding(0, dp(10), 0, 0);
            card.addView(tt);
        }
        box.addView(card);
        return box;
    }

    private void start() {
        c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putInt("theme", 3)
                .putInt("accent", 6).putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(c, "ar");
    }

    private void shoot(View page, String name, int w, int h) throws Exception {
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0xFFFAFAF8);
        root.addView(page, new FrameLayout.LayoutParams(w, h));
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
