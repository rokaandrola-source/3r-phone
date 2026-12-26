package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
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

import java.io.File;
import java.io.FileOutputStream;

/**
 * Design stills for the in-call customiser. Nothing here is wired to the app: these are pictures of
 * a proposed page, drawn with the app's own fonts, colours and call-screen icon assets so they can
 * be judged as design.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class CustomiserDesign {

    private static final int BG = 0xFFFAFAF8, CARD = 0xFFFFFFFF, BORDER = 0xFFECECE7;
    private static final int INK = 0xFF1B1B1B, MUTED = 0xFF8A8A85, ACCENT = 0xFF5E8574, PILL = 0xFFEFF5F1;
    private static final int END_RED = 0xFFB4574F, END_SOFT = 0xFFFBEEEC;

    private static final String CONTACT = "محمد جميل", NUMBER = "0100 000 0000";

    private Activity a;
    private int dp(float v) { return G.dp(a, v); }

    private void start() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
        a = Robolectric.buildActivity(DialerActivity.class).setup().get();
    }

    private TextView t(String s, float sp, int color, boolean bold) {
        TextView v = G.tv(a, s, sp, color);
        if (bold) v.setTypeface(Loc.bold());
        return v;
    }

    private GradientDrawable round(int fill, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(CARD, 24));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    private LinearLayout section(String s) {
        LinearLayout w = new LinearLayout(a);
        w.setPadding(dp(6), dp(14), dp(6), dp(6));
        w.addView(t(s, 12, MUTED, true));
        return w;
    }

    private View toggle(boolean on) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(round(on ? ACCENT : 0xFFD9D9D3, 14));
        View knob = new View(a);
        knob.setBackground(round(0xFFFFFFFF, 12));
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(dp(20), dp(20));
        kp.gravity = on ? Gravity.LEFT : Gravity.RIGHT;
        kp.setMargins(dp(2), dp(2), dp(2), dp(2));
        f.addView(knob, kp);
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(24)));
        return f;
    }

    /** The grip that says a row can be dragged to a new place in the deck. */
    private View grip() {
        LinearLayout g = new LinearLayout(a);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setPadding(0, 0, dp(12), 0);
        for (int i = 0; i < 3; i++) {
            View line = new View(a);
            line.setBackground(round(0xFFC9C9C3, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(16), dp(2));
            lp.topMargin = i == 0 ? 0 : dp(3);
            g.addView(line, lp);
        }
        return g;
    }

    private LinearLayout switchRow(String label, boolean on, boolean draggable) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(9), 0, dp(9));
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        if (draggable) r.addView(grip());
        r.addView(t(label, 15, INK, false));
        View gap = new View(a);
        r.addView(gap, new LinearLayout.LayoutParams(0, 1, 1f));
        r.addView(toggle(on));
        return r;
    }

    /** A row that cannot be switched off: end call. Shows a "ثابت" chip where the switch would be. */
    private LinearLayout fixedRow(String label) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(9), 0, dp(9));
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        r.addView(t(label, 15, INK, false));
        View gap = new View(a);
        r.addView(gap, new LinearLayout.LayoutParams(0, 1, 1f));
        LinearLayout chip = new LinearLayout(a);
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(round(END_SOFT, 12));
        chip.setPadding(dp(10), dp(4), dp(10), dp(4));
        chip.addView(t("ثابت", 12, END_RED, true));
        r.addView(chip);
        return r;
    }

    private TextView button(String s, boolean primary) {
        TextView b = t(s, 15, primary ? 0xFFFFFFFF : INK, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), dp(12), dp(10), dp(12));
        b.setBackground(round(primary ? ACCENT : PILL, 18));
        return b;
    }

    /** The call-screen asset for each deck button, the same drawable InCallActivity uses. */
    private int iconFor(String label) {
        switch (label) {
            case "كتم": return R.drawable.ic_mic;
            case "السماعة": return R.drawable.ic_volume;
            case "لوحة الأرقام": return R.drawable.ic_dialpad;
            case "انتظار": return R.drawable.ic_pause;
            case "دمج": return R.drawable.ic_people;
            case "مكالمة جديدة": return R.drawable.ic_person_add;
            case "ملاحظات": return R.drawable.ic_edit;
            case "رسالة": return R.drawable.ic_sms;
            default: return R.drawable.ic_call_end;
        }
    }

    /**
     * One deck button, built like InCallActivity.deckBtn: a 58dp badge with the app's own 26dp
     * vector icon tinted through G.fg, and an 11sp label under it.
     */
    private LinearLayout cell(String label, boolean boxes) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        Drawable bg = boxes ? round(CARD, 30) : round(0x00000000, 30);
        FrameLayout badge = T.badge(a, iconFor(label), 58, 26, bg, 0xFFFFFFFF);
        if (boxes) {
            View ring = new View(a);
            GradientDrawable rg = new GradientDrawable();
            rg.setColor(0x00000000);
            rg.setStroke(dp(1), BORDER);
            rg.setCornerRadius(dp(30));
            ring.setBackground(rg);
            badge.addView(ring, new FrameLayout.LayoutParams(dp(58), dp(58)));
        }
        c.addView(badge);
        TextView l = t(label, 10, MUTED, false);
        l.setGravity(Gravity.CENTER);
        l.setMaxLines(2);
        l.setPadding(dp(1), dp(5), dp(1), 0);
        c.addView(l);
        return c;
    }

    /**
     * One row of the deck: four slots wide. A full row spreads evenly; a short last row keeps the
     * same button size and centres itself, so any count from 1 to 8 sits right.
     */
    private LinearLayout deckRow(String[] labels, int from, boolean boxes) {
        LinearLayout r = new LinearLayout(a);
        r.setPadding(0, dp(6), 0, dp(6));
        int n = Math.min(4, labels.length - from);
        if (n < 4) {
            float side = (4 - n) / 2f;
            View left = new View(a);
            r.addView(left, new LinearLayout.LayoutParams(0, 1, side));
        }
        for (int k = 0; k < n; k++) {
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f);
            r.addView(cell(labels[from + k], boxes), cp);
        }
        if (n < 4) {
            float side = (4 - n) / 2f;
            View right = new View(a);
            r.addView(right, new LinearLayout.LayoutParams(0, 1, side));
        }
        return r;
    }

    /**
     * A stand-in call screen: photo, name, number, timer, the deck of buttons in rows of four, and
     * end call fixed below it - the layout 1.0.9 draws.
     */
    private FrameLayout preview(int photoGravity, boolean boxes, String[] buttons, boolean selected,
                                boolean showNumber) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(round(0xFFF4F4F0, 22));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(12), dp(20), dp(12), dp(16));

        FrameLayout photoWrap = new FrameLayout(a);
        photoWrap.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(96)));
        col.addView(photoWrap);
        View photo = new View(a);
        photo.setBackground(round(0xFF9DBBAD, 36));
        FrameLayout.LayoutParams ph = new FrameLayout.LayoutParams(dp(72), dp(72));
        ph.gravity = photoGravity | Gravity.CENTER_VERTICAL;
        photoWrap.addView(photo, ph);
        TextView ini = t("م ج", 22, 0xFFFFFFFF, true);
        ini.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(72), dp(72));
        ip.gravity = ph.gravity;
        photoWrap.addView(ini, ip);

        if (selected) {
            FrameLayout sel = new FrameLayout(a);
            GradientDrawable dash = new GradientDrawable();
            dash.setColor(0x00000000);
            dash.setStroke(dp(2), ACCENT, dp(5), dp(4));
            dash.setCornerRadius(dp(40));
            sel.setBackground(dash);
            FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(dp(88), dp(88));
            sp.gravity = photoGravity | Gravity.CENTER_VERTICAL;
            photoWrap.addView(sel, sp);
            for (int i = 0; i < 4; i++) {
                View h = new View(a);
                h.setBackground(round(ACCENT, 3));
                FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(dp(9), dp(9));
                hp.gravity = (i < 2 ? Gravity.TOP : Gravity.BOTTOM) | ((i % 2 == 0) ? Gravity.START : Gravity.END);
                hp.setMargins(dp(-2), dp(-2), dp(-2), dp(-2));
                sel.addView(h, hp);
            }
        }

        TextView name = t(CONTACT, 21, INK, true);
        name.setPadding(0, dp(8), 0, 0);
        name.setGravity(Gravity.CENTER);
        col.addView(name);
        if (showNumber) {
            TextView num = t("\u202A" + NUMBER + "\u202C", 14, MUTED, false);
            num.setGravity(Gravity.CENTER);
            num.setPadding(0, dp(4), 0, 0);
            col.addView(num);
        }
        TextView sub = t("مكالمة جارية  ·  00:42", 12, MUTED, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(4), 0, 0);
        col.addView(sub);

        LinearLayout deck = new LinearLayout(a);
        deck.setOrientation(LinearLayout.VERTICAL);
        deck.setBackground(round(CARD, 34));
        deck.setPadding(dp(8), dp(8), dp(8), dp(8));
        for (int i = 0; i < buttons.length; i += 4) deck.addView(deckRow(buttons, i, boxes));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
        dl.topMargin = dp(14);
        col.addView(deck, dl);

        FrameLayout end = T.badge(a, R.drawable.ic_call_end, 66, 30, G.red(a, 33), 0xFFFFFFFF);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(dp(66), dp(66));
        el.topMargin = dp(14);
        el.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(end, el);

        f.addView(col, new FrameLayout.LayoutParams(-1, -2));
        return f;
    }

    private View page(String title, View previewArea, View controls) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(14), dp(16), dp(16));

        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = t("›", 26, INK, false);
        back.setPadding(0, 0, dp(10), 0);
        head.addView(back);
        head.addView(t(title, 20, INK, true));
        root.addView(head);

        LinearLayout scroll = new LinearLayout(a);
        scroll.setOrientation(LinearLayout.VERTICAL);
        scroll.setPadding(0, dp(12), 0, 0);
        scroll.addView(previewArea);
        scroll.addView(controls);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        return root;
    }

    private void save(View v, String name) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        v.layout(0, 0, w, Math.max(dp(320), v.getMeasuredHeight()));
        Bitmap b = Bitmap.createBitmap(w, Math.max(dp(320), v.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(BG);
        v.draw(c);
        File out = new File("/tmp/design/" + name);
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("DESIGN " + out.getAbsolutePath());
    }

    private View controls(boolean withSelectionNote) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);

        box.addView(section("الأزرار الظاهرة"));
        LinearLayout c1 = card();
        if (withSelectionNote) {
            for (String b : ALL) c1.addView(switchRow(b, true, true));
            c1.addView(fixedRow("إنهاء المكالمة"));
        } else {
            LinearLayout entry = new LinearLayout(a);
            entry.setGravity(Gravity.CENTER_VERTICAL);
            entry.setPadding(0, dp(9), 0, dp(9));
            entry.addView(t("تعديل الأزرار", 15, INK, false));
            View g2 = new View(a);
            entry.addView(g2, new LinearLayout.LayoutParams(0, 1, 1f));
            entry.addView(t("8 أزرار", 13, MUTED, false));
            c1.addView(entry);
            c1.addView(fixedRow("إنهاء المكالمة"));
        }
        box.addView(c1);

        box.addView(section("الشكل"));
        LinearLayout c2 = card();
        c2.addView(switchRow("إطار حول الأزرار", true, false));
        if (withSelectionNote) {
            LinearLayout note = new LinearLayout(a);
            note.setGravity(Gravity.CENTER_VERTICAL);
            note.setPadding(0, dp(6), 0, dp(2));
            note.addView(t("الصورة محددة — اسحبها لأي مكان، وهتثبت في أقرب شبكة.", 12, ACCENT, false));
            c2.addView(note);
        }
        box.addView(c2);

        LinearLayout actions = new LinearLayout(a);
        actions.setPadding(0, dp(16), 0, 0);
        TextView save = button("حفظ", true);
        TextView reset = button("رجوع للافتراضي", false);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, -2, 1f);
        lp1.rightMargin = dp(8);
        actions.addView(save, lp1);
        actions.addView(reset, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(actions);
        return box;
    }

    /** The eight buttons the app puts on the call screen, in its own order and Arabic labels. */
    private static final String[] ALL = {"كتم", "السماعة", "لوحة الأرقام", "انتظار",
            "دمج", "مكالمة جديدة", "ملاحظات", "رسالة"};
    private static final String[] SIX = {"كتم", "السماعة", "لوحة الأرقام", "انتظار",
            "ملاحظات", "رسالة"};
    private static final String[] FOUR = {"كتم", "السماعة", "لوحة الأرقام", "انتظار"};
    private static final String[] TWO = {"كتم", "انتظار"};

    @Test public void pageDefault() throws Exception {
        start();
        View p = page("تخصيص شاشة المكالمة",
                preview(Gravity.CENTER_HORIZONTAL, true, ALL, false, true),
                controls(false));
        save(p, "design-1-page.png");
    }

    @Test public void pageSelected() throws Exception {
        start();
        View p = page("تخصيص شاشة المكالمة",
                preview(Gravity.START, true, ALL, true, true),
                controls(true));
        save(p, "design-2-selected.png");
    }

    @Test public void buttonsShortAndFull() throws Exception {
        start();
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(14), dp(16), dp(16));
        root.addView(t("الأزرار الظاهرة", 20, INK, true));

        root.addView(section("الكل ظاهر — 8 أزرار"));
        LinearLayout full = card();
        for (String b : ALL) full.addView(switchRow(b, true, true));
        full.addView(fixedRow("إنهاء المكالمة"));
        root.addView(full);

        root.addView(section("بعد إخفاء مكالمة جديدة ودمج"));
        LinearLayout some = card();
        some.addView(switchRow("كتم", true, true));
        some.addView(switchRow("السماعة", true, true));
        some.addView(switchRow("لوحة الأرقام", true, true));
        some.addView(switchRow("انتظار", true, true));
        some.addView(switchRow("دمج", false, true));
        some.addView(switchRow("مكالمة جديدة", false, true));
        some.addView(switchRow("ملاحظات", true, true));
        some.addView(switchRow("رسالة", true, true));
        some.addView(fixedRow("إنهاء المكالمة"));
        root.addView(some);

        LinearLayout note = new LinearLayout(a);
        note.setPadding(dp(6), dp(12), dp(6), 0);
        note.addView(t("الترتيب بالسحب من المقبض، وأي زر يتقفل يختفي والشاشة بتترتب لوحدها. الأحمر ثابت ومش بيتشال.", 12, MUTED, false));
        root.addView(note);
        save(root, "design-3-buttons.png");
    }

    @Test public void countAdapts() throws Exception {
        start();
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(14), dp(16), dp(16));
        root.addView(t("العدد حر — الشاشة بتترتب لوحدها", 20, INK, true));

        root.addView(section("زرارين — صف واحد"));
        root.addView(preview(Gravity.CENTER_HORIZONTAL, true, TWO, false, true), new LinearLayout.LayoutParams(-1, -2));
        root.addView(section("٤ أزرار — صف واحد"));
        root.addView(preview(Gravity.CENTER_HORIZONTAL, true, FOUR, false, true), new LinearLayout.LayoutParams(-1, -2));
        root.addView(section("٦ أزرار — صفين، والتاني متوسّط"));
        root.addView(preview(Gravity.CENTER_HORIZONTAL, true, SIX, false, true), new LinearLayout.LayoutParams(-1, -2));
        save(root, "design-6-count.png");
    }

    @Test public void boxesOnAndOff() throws Exception {
        start();
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(14), dp(16), dp(16));
        root.addView(t("إطار أو بدون إطار", 20, INK, true));

        root.addView(section("بدون إطار — أيقونات بس"));
        root.addView(preview(Gravity.CENTER_HORIZONTAL, false, ALL, false, true), new LinearLayout.LayoutParams(-1, -2));
        root.addView(section("بإطار"));
        root.addView(preview(Gravity.CENTER_HORIZONTAL, true, ALL, false, true), new LinearLayout.LayoutParams(-1, -2));
        save(root, "design-4-boxes.png");
    }

    @Test public void numberShownAndHidden() throws Exception {
        start();
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(14), dp(16), dp(16));
        root.addView(t("إخفاء الأرقام في شاشة المكالمة", 20, INK, true));

        root.addView(section("إخفاء الأرقام مقفول — الرقم ظاهر"));
        root.addView(preview(Gravity.CENTER_HORIZONTAL, true, ALL, false, true), new LinearLayout.LayoutParams(-1, -2));
        root.addView(section("إخفاء الأرقام شغّال — الاسم والصورة بس"));
        root.addView(preview(Gravity.CENTER_HORIZONTAL, true, ALL, false, false), new LinearLayout.LayoutParams(-1, -2));

        LinearLayout note = new LinearLayout(a);
        note.setPadding(dp(6), dp(14), dp(6), 0);
        note.addView(t("الاسم والصورة بيفضلوا زي ما هما، والرقم بس اللي بيختفي.", 12, MUTED, false));
        root.addView(note);
        save(root, "design-5-numbers.png");
    }
}
