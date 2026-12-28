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

/** What a VIP looks like in the log and on the call screen, drawn through the same code the app uses. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class VipShots {

    private static final String NUMBER = "+201006962478";
    private Activity a;

    private int dp(float v) { return G.dp(a, v); }

    @Test public void theVipWithAPhoto() throws Exception { shot(true, "55-vip.png"); }

    @Test public void theVipWithAGoldLetter() throws Exception { shot(false, "56-vip-letter.png"); }

    private void shot(boolean withPhoto, String file) throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).putString("vip", G.key(NUMBER)).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setBackgroundColor(0xFFFAFAF8);
        page.setPadding(dp(16), dp(18), dp(16), dp(18));

        TextView head = G.tv(a, "السجل والأسماء", 15, 0x991B1B1B);
        head.setTypeface(Loc.bold());
        page.addView(head);

        page.addView(logRow("أبو ركان", "+201111111111", "الشريحة 2 · مصر", "2:05 م", false));
        page.addView(logRow("سارة جمال", NUMBER, "الشريحة 1 · واي فاي · مصر", "4:32 م", withPhoto));
        page.addView(logRow("محمود النجار", "+201222222222", "الشريحة 1 · مصر", "11:18 ص", false));

        // the call screen, dark, with the same name
        LinearLayout call = new LinearLayout(a);
        call.setOrientation(LinearLayout.VERTICAL);
        call.setGravity(Gravity.CENTER_HORIZONTAL);
        call.setBackgroundColor(0xFF121212);
        call.setPadding(dp(16), dp(26), dp(16), dp(26));
        TextView nm = G.tv(a, "سارة جمال", 30, 0xFFFFFFFF);
        nm.setTypeface(Loc.bold());
        nm.setGravity(Gravity.CENTER);
        nm.setText(Vip.name(a, "سارة جمال", NUMBER, true));
        call.addView(nm);
        TextView st = G.tv(a, "مكالمة واردة", 14, 0xB3FFFFFF);
        st.setGravity(Gravity.CENTER);
        st.setTextColor(0xB3FFFFFF);
        st.setPadding(0, dp(6), 0, 0);
        call.addView(st);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(18);
        page.addView(call, clp);

        FrameLayout root = new FrameLayout(a);
        root.addView(page, new FrameLayout.LayoutParams(-1, -2));
        int w = a.getResources().getDisplayMetrics().widthPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        root.layout(0, 0, w, root.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(w * 2, root.getMeasuredHeight() * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(2f, 2f);
        root.draw(c);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, file));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    private static final String PHOTO = "mock:photo";

    /** A stand-in portrait: a face with hair, eyes and a shirt, so the mock reads as a real photo. */
    private Bitmap portrait() {
        int n = 240;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        // the room behind
        p.setShader(new android.graphics.LinearGradient(0, 0, n, n, 0xFF9FB6C8, 0xFF6C8799, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(0, 0, n, n, p);
        p.setShader(null);
        // shirt
        p.setColor(0xFF2F5D63);
        c.drawOval(new android.graphics.RectF(n * 0.10f, n * 0.66f, n * 0.90f, n * 1.35f), p);
        // neck
        p.setColor(0xFFD9A276);
        c.drawRect(n * 0.42f, n * 0.58f, n * 0.58f, n * 0.74f, p);
        // face
        p.setColor(0xFFE7B58C);
        c.drawOval(new android.graphics.RectF(n * 0.28f, n * 0.20f, n * 0.72f, n * 0.72f), p);
        // hair
        p.setColor(0xFF3B2A22);
        c.drawOval(new android.graphics.RectF(n * 0.24f, n * 0.10f, n * 0.76f, n * 0.50f), p);
        p.setColor(0xFFE7B58C);
        c.drawOval(new android.graphics.RectF(n * 0.30f, n * 0.24f, n * 0.70f, n * 0.70f), p);
        p.setColor(0xFF3B2A22);
        c.drawOval(new android.graphics.RectF(n * 0.24f, n * 0.08f, n * 0.76f, n * 0.34f), p);
        // eyes and mouth
        p.setColor(0xFF2A211C);
        c.drawCircle(n * 0.40f, n * 0.44f, n * 0.028f, p);
        c.drawCircle(n * 0.60f, n * 0.44f, n * 0.028f, p);
        p.setColor(0xFFA9603F);
        c.drawRoundRect(new android.graphics.RectF(n * 0.45f, n * 0.55f, n * 0.55f, n * 0.575f), n * 0.012f, n * 0.012f, p);
        return b;
    }

    private View logRow(String name, String number, String sub, String when, boolean photo) {
        final boolean vip = Vip.has(a, number);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(9), dp(14), dp(9));
        row.setBackground(vip ? Vip.card(a, 20) : T.card(a, 20));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-1, -2);
        gap.topMargin = dp(8);
        row.setLayoutParams(gap);

        AvatarView av = new AvatarView(a, 40);
        av.setVip(vip);
        av.bind(name, null, number);
        if (photo) av.setBitmap(portrait());
        row.addView(av, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout mid = new LinearLayout(a);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(12), 0);
        TextView nm = G.tv(a, name, 16, 0xFF1B1B1B);
        nm.setTypeface(Loc.bold());
        nm.setText(Vip.name(a, name, number, false));
        nm.setTextColor(vip ? Vip.nameInk(a, false) : 0xFF1B1B1B);
        mid.addView(nm);
        TextView s = G.tv(a, sub, 11, 0x991B1B1B);
        s.setPadding(0, dp(3), 0, 0);
        s.setTextColor(vip ? Vip.subInk(a) : 0x991B1B1B);
        mid.addView(s);
        row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView t = G.tv(a, when, 12, 0x991B1B1B);
        t.setTextColor(vip ? Vip.subInk(a) : 0x991B1B1B);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.leftMargin = dp(10);
        row.addView(t, tl);
        View call = T.onAccent(T.badge(a, R.drawable.ic_call, 34, 17, G.circle(vip ? 0xFFB98C2E : G.callGreen(a)), 0xFFFFFFFF));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(34), dp(34));
        cl.leftMargin = dp(12);
        row.addView(call, cl);
        return row;
    }
}
