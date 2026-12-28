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
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The settings screen, tidied into six sections, with a small preview beside every choice. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks8 {

    private Activity a;
    private int dp(float v) { return G.dp(a, v); }

    @Test public void theSettingsScreen() throws Exception {
        a = Robolectric.buildActivity(Activity.class).setup().get();
        a.getSharedPreferences("phone", 0).edit().clear().apply();
        a.getSharedPreferences("phone", 0).edit()
                .putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).apply();
        Loc.setMode(a, "ar");
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(T.overlay(a));
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(dp(16), dp(14), dp(16), dp(24));

        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(6), 0, dp(10));
        View back = T.badge(a, R.drawable.ic_back, 44, 24, T.card(a, 22), 0xFFFFFFFF);
        head.addView(back);
        TextView t = G.tv(a, "الإعدادات", 20, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(a), new LinearLayout.LayoutParams(dp(44), 1));
        page.addView(head);

        section(page, "المكالمات");
        LinearLayout calls = T.group(a);
        T.add(a, calls, pickRow("طريقة الرد", "زرارين", CHIP_ANSWER));
        T.add(a, calls, pickRow("نغمة الرقم الغريب", "نغمة تانية", CHIP_TONE));
        T.add(a, calls, T.switchRow(a, R.drawable.ic_alarm, 0xFFFF9F0A, "التنبيه بعد المكالمة", "noteSheet", true));
        T.add(a, calls, T.switchRow(a, R.drawable.ic_bluetooth, 0xFF5E5CE6, "العربية في العربية", "carBt", true));
        page.addView(calls);

        section(page, "المظهر");
        LinearLayout look = T.group(a);
        T.add(a, look, pickRow("اللون", "أخضر", CHIP_COLOURS));
        T.add(a, look, pickRow("الوضع الليلي", "تلقائي", CHIP_NIGHT));
        T.add(a, look, pickRow("حجم الخط", "وسط", CHIP_TEXT));
        T.add(a, look, pickRow("شاشة المكالمة", "الجديدة", CHIP_CALLSCREEN));
        T.add(a, look, pickRow("أيقونة التطبيق", "متدرّج", CHIP_ICON));
        T.add(a, look, pickRow("الخلفية", "أورورا", CHIP_WALL));
        page.addView(look);

        section(page, "المكالمات المزعجة");
        LinearLayout junk = T.group(a);
        T.add(a, junk, T.row(a, R.drawable.ic_block, 0xFFFF453A, "حجب رقم", "من السجل", () -> {}));
        T.add(a, junk, T.switchRow(a, R.drawable.ic_shield, 0xFF8E8E93, "الأرقام الخاصة", "private", true));
        T.add(a, junk, T.switchRow(a, R.drawable.ic_shield, 0xFF30B850, "أكواد التحقق", "otp", true));
        T.add(a, junk, T.switchRow(a, R.drawable.ic_info, 0xFFFFD60A, "تحذير الأرقام الغريبة", "numWarn", true));
        page.addView(junk);

        section(page, "الخصوصية والأمان");
        LinearLayout safe = T.group(a);
        T.add(a, safe, T.switchRow(a, R.drawable.ic_shield, 0xFF5E5CE6, "قفل التطبيق بالبصمة", "appLock", false));
        T.add(a, safe, T.switchRow(a, R.drawable.ic_shield, 0xFF8E8E93, "إخفاء الأرقام الخاصة", "hidePrivate", true));
        T.add(a, safe, T.switchRow(a, R.drawable.ic_clock, 0xFFBF5AF2, "أرشفة بعد ٣ شهور", "archive", false));
        page.addView(safe);

        section(page, "الطوارئ");
        LinearLayout sos = T.group(a);
        T.add(a, sos, T.row(a, R.drawable.ic_person, 0xFFFF453A, "شخص الطوارئ", "محدد", () -> {}));
        T.add(a, sos, T.switchRow(a, R.drawable.ic_alarm, 0xFFFF9F0A, "٥ ضغطات على زرار الصوت", "sosPress", true));
        T.add(a, sos, T.row(a, R.drawable.ic_call, 0xFFD05A4E, "أرقام الطوارئ", "٩ أرقام", () -> {}));
        page.addView(sos);

        section(page, "النسخ والأدوات");
        LinearLayout tools = T.group(a);
        T.add(a, tools, T.row(a, R.drawable.ic_download, 0xFF30B850, "النسخة الاحتياطية", "ملف", () -> {}));
        T.add(a, tools, T.row(a, R.drawable.ic_note, 0xFF30B850, "تصدير إكسل", "السجل والأسماء", () -> {}));
        T.add(a, tools, T.row(a, R.drawable.ic_people, 0xFF0A84FF, "نقل الأسماء", "من موبايل تاني", () -> {}));
        T.add(a, tools, T.row(a, R.drawable.ic_open, 0xFFFF9F0A, "الملفات", "التسجيلات والصور", () -> {}));
        page.addView(tools);

        int w = dp(411);
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = page.getMeasuredHeight();
        page.layout(0, 0, w, h);
        float scale = 2f;   // drawn twice as big, so the small text is readable in the review picture
        Bitmap bmp = Bitmap.createBitmap((int) (w * scale), (int) (h * scale), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.scale(scale, scale);
        page.draw(canvas);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "50-settings.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    private void dump(View v, int depth) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            System.out.println("DUMP d=" + depth + " xy=" + t.getLeft() + "," + t.getTop() + " wh=" + t.getWidth() + "x" + t.getHeight()
                    + " vis=" + t.getVisibility() + " a=" + t.getAlpha() + " col=" + Integer.toHexString(t.getCurrentTextColor())
                    + " text=" + t.getText());
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) dump(g.getChildAt(i), depth + 1);
        }
    }

    private void section(LinearLayout page, String label) {
        TextView t = G.tv(a, label, 13, 0x991B1B1B);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(6), dp(16), 0, dp(8));
        page.addView(t);
    }

    private static final int CHIP_ANSWER = 0, CHIP_TONE = 1, CHIP_COLOURS = 2, CHIP_NIGHT = 3,
            CHIP_TEXT = 4, CHIP_CALLSCREEN = 5, CHIP_ICON = 6, CHIP_WALL = 7;

    /** A row for a setting that opens a choice: the value, then a small picture of what it does. */
    private View pickRow(String title, String value, int chip) {
        LinearLayout row = new LinearLayout(a);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(9), dp(14), dp(9));

        // The preview sits where the icons of the other rows sit, so every row starts the same way.
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(40), dp(40));
        clp.rightMargin = dp(12);
        row.addView(chip(chip), clp);

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = G.tv(a, title, 16, 0xFFFFFFFF);
        col.addView(t);
        TextView v = G.tv(a, value, 12, 0xFF6B7F72);
        v.setPadding(0, dp(2), 0, 0);
        col.addView(v);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    /** The preview: 40dp of what the choice actually looks like. */
    private View chip(int kind) {
        FrameLayout box = new FrameLayout(a);
        box.setBackground(G.round(a, 11, 0xFFF1F2EE));
        int inner = dp(24);
        View art;
        switch (kind) {
            case CHIP_ANSWER: {
                LinearLayout pill = new LinearLayout(a);
                pill.setGravity(Gravity.CENTER_VERTICAL);
                pill.setBackground(G.round(a, 8, 0xFFE8F0E6));
                pill.setPadding(dp(2), dp(2), dp(2), dp(2));
                View knob = new View(a);
                knob.setBackground(G.circle(0xFF4E9E6A));
                pill.addView(knob, new LinearLayout.LayoutParams(dp(11), dp(11)));
                art = pill;
                break;
            }
            case CHIP_TONE: {
                TextView note = G.tv(a, "♪", 15, 0xFF3F6B4A);
                note.setGravity(Gravity.CENTER);
                art = note;
                break;
            }
            case CHIP_COLOURS: {
                LinearLayout dots = new LinearLayout(a);
                dots.setGravity(Gravity.CENTER);
                int[] cols = {0xFF4E9E6A, 0xFF0A84FF, 0xFFFF9F0A, 0xFFFF453A};
                for (int c : cols) {
                    View d = new View(a);
                    d.setBackground(G.circle(c));
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(6), dp(6));
                    p.leftMargin = dp(1);
                    p.rightMargin = dp(1);
                    dots.addView(d, p);
                }
                art = dots;
                break;
            }
            case CHIP_NIGHT: {
                View half = new View(a);
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{0xFF1B1E1C, 0xFFFAFAF8});
                g.setCornerRadius(dp(6));
                half.setBackground(g);
                art = half;
                break;
            }
            case CHIP_TEXT: {
                TextView aa = G.tv(a, "أأ", 12, 0xFF1B1B1B);
                aa.setGravity(Gravity.CENTER);
                art = aa;
                break;
            }
            case CHIP_CALLSCREEN: {
                LinearLayout pair = new LinearLayout(a);
                pair.setGravity(Gravity.CENTER);
                View yes = new View(a);
                yes.setBackground(G.circle(0xFF4E9E6A));
                View no = new View(a);
                no.setBackground(G.circle(0xFFD05A4E));
                LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(dp(8), dp(8));
                p1.leftMargin = dp(1);
                pair.addView(yes, p1);
                LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(dp(8), dp(8));
                p2.leftMargin = dp(3);
                pair.addView(no, p2);
                art = pair;
                break;
            }
            case CHIP_ICON: {
                View face = new View(a);
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{0xFF6BE38A, 0xFF30D158});
                g.setCornerRadius(dp(7));
                face.setBackground(g);
                art = face;
                break;
            }
            default: {
                View wall = new View(a);
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{0xFF9BC7FF, 0xFFC7A6FF, 0xFFFFC1D9});
                g.setCornerRadius(dp(6));
                wall.setBackground(g);
                art = wall;
                break;
            }
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(inner, inner, Gravity.CENTER);
        if (kind == CHIP_COLOURS) lp = new FrameLayout.LayoutParams(dp(28), dp(10), Gravity.CENTER);
        box.addView(art, lp);
        return box;
    }
}
