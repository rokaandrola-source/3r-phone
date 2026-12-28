package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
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

/** The incoming call screen with the pre-answer line: when he last spoke to this person, and his note. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks6 {

    private Activity a;
    private int dp(float v) { return G.dp(a, v); }

    @Test public void incomingWithTheLine() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xFFFAFAF8);
        page.setPadding(dp(18), dp(26), dp(18), dp(20));
        page.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);

        TextView tag = G.tv(a, "مكالمة واردة", 12, 0x991B1B1B);
        tag.setGravity(Gravity.CENTER);
        page.addView(tag, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout photo = new FrameLayout(a);
        GradientDrawable oval = new GradientDrawable();
        oval.setShape(GradientDrawable.OVAL);
        oval.setColor(0xFFE3EDE3);
        photo.setBackground(oval);
        TextView letter = G.tv(a, "أ", 52, 0xFF3F6B4A);
        letter.setTypeface(Loc.bold());
        letter.setGravity(Gravity.CENTER);
        photo.addView(letter, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(176), dp(176));
        pl.topMargin = dp(36);
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(photo, pl);

        TextView name = G.tv(a, "أبو ركان", 32, 0xFF1B1B1B);
        name.setTypeface(Loc.bold());
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, -2);
        nl.topMargin = dp(22);
        page.addView(name, nl);

        TextView num = G.tv(a, "01002846010", 15, 0x991B1B1B);
        num.setGravity(Gravity.CENTER);
        page.addView(num);

        TextView card = G.tv(a, "Vodafone  ·  اتصل 7 مرات", 12, 0x991B1B1B);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(14), dp(7), dp(14), dp(7));
        card.setBackground(G.round(a, 14, 0xFFF1F2EE));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.topMargin = dp(10);
        cl.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(card, cl);

        // ---- the pre-answer line ----
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.VERTICAL);
        line.setGravity(Gravity.CENTER_HORIZONTAL);
        line.setPadding(dp(16), dp(12), dp(16), dp(12));
        line.setBackground(G.round(a, 16, 0xFFF4F5F1));
        TextView last = G.tv(a, "آخر مرة كلمته 3 أيام", 13, 0xFF3F6B4A);
        last.setTypeface(Loc.bold());
        last.setGravity(Gravity.CENTER);
        line.addView(last);
        TextView note = G.tv(a, "ملاحظتك: وعدته بالسعر", 13, 0x991B1B1B);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, dp(3), 0, 0);
        line.addView(note);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-2, -2);
        ll.topMargin = dp(14);
        ll.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(line, ll);

        LinearLayout big = new LinearLayout(a);
        big.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = dp(44);
        page.addView(big, bl);
        big.addView(bigButton(R.drawable.ic_call, 0xFF4E9E6A, "رد", true));
        big.addView(bigButton(R.drawable.ic_call_end, 0xFFD05A4E, "رفض", false));

        LinearLayout small = new LinearLayout(a);
        small.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(24);
        page.addView(small, sl);
        small.addView(pill("كتم"));
        small.addView(pill("سبيكر"));

        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        page.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "48-incoming-line.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    private View bigButton(int icon, int color, String label, boolean first) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        View circle = T.badge(a, icon, 72, 28, G.round(a, 36, color), 0xFFFFFFFF);
        box.addView(circle, new LinearLayout.LayoutParams(dp(72), dp(72)));
        TextView t = G.tv(a, label, 13, 0x991B1B1B);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, 0);
        box.addView(t);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(110), -2);
        if (!first) p.leftMargin = dp(16);
        box.setLayoutParams(p);
        return box;
    }

    private View pill(String label) {
        TextView t = G.tv(a, label, 13, 0xFF1B1B1B);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(22), dp(11), dp(22), dp(11));
        t.setBackground(G.round(a, 22, 0xFFF1F2EE));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(6);
        p.rightMargin = dp(6);
        t.setLayoutParams(p);
        return t;
    }
}
