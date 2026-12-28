package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Design only, no feature code: the private-number screens drawn with the app's own components so
 * they can be judged before anything is built. Test-only: nothing here ships.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PrivateDesignShots {

    private static final int LIGHT = 0xFFFAFAF8;
    private static final int DARK = 0xFF0E1420;

    private Activity act;
    private String lang = "ar";
    private android.graphics.drawable.Drawable wallBg;
    private boolean glass;

    private void boot(String lang, int theme) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0).putInt("wall", 0).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), lang);
        act = Robolectric.buildActivity(Activity.class).setup().get();
        G.wall(act);
        wallBg = act.getWindow().getDecorView().getBackground();
    }

    @Test public void theFourScreensArabic() throws Exception { shots("ar", 3); }
    @Test public void theFourScreensEnglish() throws Exception { shots("en", 3); }
    @Test public void theFourScreensArabicGlass() throws Exception { shots("ar", 0); }
    @Test public void theFourScreensEnglishGlass() throws Exception { shots("en", 0); }

    private void shots(String lang, int theme) throws Exception {
        boolean ar = "ar".equals(lang);
        this.lang = lang;
        String[] s = ar
                ? new String[]{"البرايفت", "القائمة المحمية. اكتب الباسورد عشان تفتحها.", "فتح",
                   "بيتقفل لوحده بعد دقيقتين من غير استخدام", "الأرقام دي بتظهر في السجل من غير اسم ولا رقم، ومحدش يشوف الاسم غيرك.",
                   "+ إضافة رقم", "Private Number", "النهاردة", "واردة", "صادرة", "مكالمة جارية",
                   "كتم", "سبيكر", "إنهاء", "أبو ركان", "منى", "اتصال", "رسالة"}
                : new String[]{"Private", "A locked list. Enter the password to open it.", "Open",
                   "Locks itself after two minutes without use", "These numbers show in the log as Private Number. Only you see the names.",
                   "+ Add a number", "Private Number", "Today", "Incoming", "Outgoing", "On a call",
                   "Mute", "Speaker", "End", "Abu Rakan", "Mona", "Call", "Message"};
        glass = theme != 3;
        boot(lang, theme);
        String tag = glass ? lang + "g" : lang;
        save(password(s), tag + "-1-password");
        save(list(s), tag + "-2-list");
        save(log(s), tag + "-3-log");
        save(call(s), tag + "-4-call");
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    // ---------- the four panels ----------

    private View password(String[] s) {
        LinearLayout col = page(LIGHT);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(space(1f));
        View lock = disc(76, 0x14000000, R.drawable.ic_shield, 34, T.accent(act));
        col.addView(lock, new LinearLayout.LayoutParams(G.dp(act, 76), G.dp(act, 76)));
        TextView t = G.tv(act, s[0], 24, G.pageInk(act, 0xFF101418));
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = G.dp(act, 14);
        col.addView(t, tp);
        TextView sub = G.tv(act, s[1], 13, 0x99000000);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(G.dp(act, 18), G.dp(act, 6), G.dp(act, 18), 0);
        col.addView(sub);
        // the password field
        LinearLayout field = new LinearLayout(act);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setPadding(G.dp(act, 18), 0, G.dp(act, 18), 0);
        field.setBackground(G.round(act, 16, 0x14000000));
        TextView dots = G.tv(act, "\u2022\u2022\u2022\u2022\u2022\u2022", 22, G.pageInk(act, 0xFF101418));
        dots.setLetterSpacing(0.28f);
        field.addView(dots, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, G.dp(act, 58));
        fp.topMargin = G.dp(act, 26);
        fp.leftMargin = G.dp(act, 22);
        fp.rightMargin = G.dp(act, 22);
        col.addView(field, fp);
        // the open button
        TextView open = G.tv(act, s[2], 17, 0xFFFFFFFF);
        open.setTextColor(0xFFFFFFFF);
        open.setTypeface(Typeface.DEFAULT_BOLD);
        open.setGravity(Gravity.CENTER);
        open.setBackground(G.blue(act, 18));
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, G.dp(act, 54));
        op.topMargin = G.dp(act, 14);
        op.leftMargin = G.dp(act, 22);
        op.rightMargin = G.dp(act, 22);
        col.addView(open, op);
        TextView note = G.tv(act, s[3], 11, 0x80000000);
        note.setGravity(Gravity.CENTER);
        note.setPadding(G.dp(act, 18), G.dp(act, 12), G.dp(act, 18), 0);
        col.addView(note);
        col.addView(space(1.2f));
        return col;
    }

    private View list(String[] s) {
        LinearLayout col = page(LIGHT);
        col.addView(bar(s[0], true));
        TextView note = G.tv(act, s[4], 12, 0x99000000);
        note.setPadding(G.dp(act, 20), G.dp(act, 4), G.dp(act, 20), G.dp(act, 12));
        col.addView(note);
        LinearLayout card = T.group(act);
        card.setBackground(T.card(act, 22));
        T.add(act, card, privateRow(s[14], s[16], s[17]));
        T.add(act, card, privateRow(s[15], s[16], s[17]));
        T.add(act, card, privateRow("Rania", s[16], s[17]));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.leftMargin = G.dp(act, 14);
        cp.rightMargin = G.dp(act, 14);
        col.addView(card, cp);
        LinearLayout add = new LinearLayout(act);
        add.setGravity(Gravity.CENTER_VERTICAL);
        add.setPadding(G.dp(act, 18), G.dp(act, 16), G.dp(act, 18), G.dp(act, 16));
        add.setBackground(G.round(act, 18, 0x10FFFFFF));
        add.addView(T.icon(act, R.drawable.ic_add, 20, T.accent(act)));
        TextView at = G.tv(act, s[5], 15, T.accent(act));
        at.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams atp = new LinearLayout.LayoutParams(-2, -2);
        atp.leftMargin = G.dp(act, 10);
        add.addView(at, atp);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.topMargin = G.dp(act, 10);
        ap.leftMargin = G.dp(act, 14);
        ap.rightMargin = G.dp(act, 14);
        col.addView(add, ap);
        return col;
    }

    private View log(String[] s) {
        LinearLayout col = page(LIGHT);
        col.addView(bar("Phone", false));
        TextView day = G.tv(act, s[7], 12, 0x99000000);
        day.setPadding(G.dp(act, 24), G.dp(act, 8), G.dp(act, 24), G.dp(act, 6));
        col.addView(day);
        col.addView(logRow(s[14], s[8], "8:39", R.drawable.ic_in, 0xFF30D158, "A", false));
        col.addView(logRow(s[6], s[8], "7:12", R.drawable.ic_in, 0xFF30D158, "", true));
        col.addView(logRow(s[15], s[9], "5:39", R.drawable.ic_out, 0xFF0A84FF, "\u0645", false));
        return col;
    }

    private View call(String[] s) {
        LinearLayout col = page(DARK);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(space(0.6f));
        TextView top = G.tv(act, s[10], 13, 0xFFFFFFFF);
        top.setTextColor(0x99FFFFFF);
        top.setGravity(Gravity.CENTER);
        col.addView(top);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(G.dp(act, 108), G.dp(act, 108));
        dp.topMargin = G.dp(act, 28);
        View av = disc(108, 0x22FFFFFF, R.drawable.ic_shield, 46, 0xFFFFFFFF);
        col.addView(av, dp);
        TextView name = G.tv(act, s[6], 27, 0xFFFFFFFF);
        name.setTextColor(0xFFFFFFFF);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2);
        np.topMargin = G.dp(act, 18);
        col.addView(name, np);
        TextView timer = G.tv(act, "00:42", 16, 0xFFFFFF);
        timer.setTextColor(0x99FFFFFF);
        timer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.topMargin = G.dp(act, 8);
        col.addView(timer, tlp);
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = G.dp(act, 44);
        row.addView(callBtn(s[11], R.drawable.ic_mic_off, 0x22FFFFFF, 0xFFFFFFFF));
        row.addView(callBtn(s[12], R.drawable.ic_volume, 0x22FFFFFF, 0xFFFFFFFF));
        row.addView(callBtn(s[13], R.drawable.ic_call_end, 0xFFFF3B30, 0xFFFFFFFF));
        col.addView(row, rp);
        col.addView(space(1f));
        return col;
    }

    // ---------- pieces ----------

    private View bar(String title, boolean withAdd) {
        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(G.dp(act, 14), G.dp(act, 12), G.dp(act, 14), G.dp(act, 10));
        head.addView(T.badge(act, R.drawable.ic_back, 42, 20, G.round(act, 21, 0x14000000), G.pageInk(act, 0xFF101418)));
        TextView t = G.tv(act, title, 22, G.pageInk(act, 0xFF101418));
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (withAdd) head.addView(T.badge(act, R.drawable.ic_add, 42, 20, G.round(act, 21, 0x14000000), T.accent(act)));
        else head.addView(new View(act), new LinearLayout.LayoutParams(G.dp(act, 42), G.dp(act, 42)));
        return head;
    }

    private View privateRow(String name, String callLabel, String msgLabel) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(G.dp(act, 14), G.dp(act, 10), G.dp(act, 14), G.dp(act, 10));
        TextView initial = G.tv(act, name.substring(0, 1), 18, 0xFF0E1420);
        initial.setTypeface(Typeface.DEFAULT_BOLD);
        initial.setGravity(Gravity.CENTER);
        initial.setBackground(G.round(act, 26, 0x22000000));
        row.addView(initial, new LinearLayout.LayoutParams(G.dp(act, 46), G.dp(act, 46)));
        TextView n = G.tv(act, name, 16, G.pageInk(act, 0xFF101418));
        n.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1f);
        np.leftMargin = G.dp(act, 12);
        row.addView(n, np);
        row.addView(T.badge(act, R.drawable.ic_call, 40, 19, G.round(act, 20, 0x1A30D158), 0xFF1F9E4B));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(G.dp(act, 40), G.dp(act, 40));
        mp.leftMargin = G.dp(act, 8);
        row.addView(T.badge(act, R.drawable.ic_sms, 40, 19, G.round(act, 20, 0x1A0A84FF), 0xFF0A6FD8), mp);
        return row;
    }

    private View logRow(String name, String kind, String time, int arrow, int arrowColor, String initial, boolean priv) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(G.dp(act, 14), G.dp(act, 9), G.dp(act, 14), G.dp(act, 9));
        row.setBackground(G.round(act, 20, priv ? 0x14FFFFFF : 0x10FFFFFF));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.leftMargin = G.dp(act, 12);
        rp.rightMargin = G.dp(act, 12);
        rp.bottomMargin = G.dp(act, 8);
        row.setLayoutParams(rp);
        if (priv) {
            row.addView(disc(46, 0x1F000000, R.drawable.ic_shield, 20, 0xFF5A6270),
                    new LinearLayout.LayoutParams(G.dp(act, 46), G.dp(act, 46)));
        } else {
            TextView av = G.tv(act, initial, 18, 0xFF0E1420);
            av.setTypeface(Typeface.DEFAULT_BOLD);
            av.setGravity(Gravity.CENTER);
            av.setBackground(G.round(act, 23, 0x22000000));
            row.addView(av, new LinearLayout.LayoutParams(G.dp(act, 46), G.dp(act, 46)));
        }
        LinearLayout mid = new LinearLayout(act);
        mid.setOrientation(LinearLayout.VERTICAL);
        TextView n = G.tv(act, name, priv ? 14.5f : 16f, G.pageInk(act, 0xFF101418));
        n.setTypeface(Typeface.DEFAULT_BOLD);
        n.setSingleLine(true);
        mid.addView(n);
        LinearLayout sub = new LinearLayout(act);
        sub.setGravity(Gravity.CENTER_VERTICAL);
        sub.setLayoutDirection("ar".equals(lang) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        sub.addView(T.icon(act, arrow, 13, arrowColor));
        TextView k = G.tv(act, kind, 12, 0x99000000);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-2, -2);
        kp.leftMargin = G.dp(act, 5);
        sub.addView(k, kp);
        mid.addView(sub);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, -2, 1f);
        mp.leftMargin = G.dp(act, 10);
        row.addView(mid, mp);
        TextView t = G.tv(act, time, 12, 0x99000000);
        row.addView(t);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(G.dp(act, 40), G.dp(act, 40));
        ip.leftMargin = G.dp(act, 12);
        row.addView(T.badge(act, R.drawable.ic_call, 40, 19, G.round(act, 20, 0x1A30D158), 0xFF1F9E4B), ip);
        return row;
    }

    private View callBtn(String label, int icon, int bg, int tint) {
        LinearLayout b = new LinearLayout(act);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(G.dp(act, 84), -2);
        FrameLayout bb = T.badge(act, icon, 64, 26, G.round(act, 32, bg), tint);
        ((ImageView) bb.getChildAt(0)).setColorFilter(tint);
        b.addView(bb,
                new LinearLayout.LayoutParams(G.dp(act, 64), G.dp(act, 64)));
        TextView t = G.tv(act, label, 12, 0xFFFFFF);
        t.setTextColor(0xCCFFFFFF);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = G.dp(act, 8);
        b.addView(t, tp);
        b.setLayoutParams(p);
        return b;
    }

    private LinearLayout page(int color) {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        if (glass && wallBg != null) col.setBackground(wallBg); else col.setBackgroundColor(color);
        col.setLayoutDirection("ar".equals(lang) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        col.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        return col;
    }

    private View disc(int sizeDp, int bg, int icon, int iconDp, int tint) {
        FrameLayout f = new FrameLayout(act);
        f.setBackground(G.round(act, sizeDp / 2f, bg));
        ImageView iv = T.icon(act, icon, iconDp, tint);
        iv.setColorFilter(tint);
        f.addView(iv, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        return f;
    }

    private View space(float weight) {
        View v = new View(act);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, 0, weight));
        return v;
    }

    private void save(View panel, String name) throws Exception {
        int w = G.dp(act, 340), h = G.dp(act, 720);
        panel.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        panel.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        panel.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "pv-" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT pv-" + name);
    }
}
