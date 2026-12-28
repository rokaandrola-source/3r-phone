package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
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

/**
 * Design stills for four ideas, drawn in the app's calm style so they can be judged before any of
 * them is built: coloured initials, day separators, a bigger incoming call screen, and three icons
 * at the size a home screen really shows them.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks {

    private static final int[] TINTS = {0xFFE3EDE3, 0xFFE4EAF3, 0xFFF3EBE0, 0xFFF3E6EA, 0xFFECE8F3};
    private static final int[] INKS = {0xFF3F6B4A, 0xFF3A5A80, 0xFF8A6432, 0xFF8C4A5C, 0xFF5A4B80};

    private Activity a;
    private int dp(float v) { return G.dp(a, v); }

    private void start() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();
    }

    private void save(LinearLayout page, String name) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        page.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    private LinearLayout page() {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xFFFAFAF8);
        page.setPadding(dp(16), dp(28), dp(16), dp(16));
        return page;
    }

    private TextView section(String text) {
        TextView t = G.tv(a, text, 13, 0x991B1B1B);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(4), dp(16), 0, dp(8));
        return t;
    }

    /** The circle a person gets instead of a grey hole: their first letter on a calm tint. */
    private View initials(String name, int sizeDp) {
        int idx = Math.abs(name.hashCode()) % TINTS.length;
        FrameLayout box = new FrameLayout(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(TINTS[idx]);
        box.setBackground(bg);
        String letter = name.trim().isEmpty() ? "?" : name.trim().substring(0, 1);
        TextView t = G.tv(a, letter, sizeDp * 0.42f, INKS[idx]);
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        box.addView(t, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        return box;
    }

    private View row(String name, String number, String when, int sizeDp, boolean withCall) {
        LinearLayout card = new LinearLayout(a);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(T.card(a, 18));
        View av = initials(name, sizeDp);
        card.addView(av, new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, 0, 0);
        TextView nm = G.tv(a, name, 16, 0xFF1B1B1B);
        nm.setTypeface(Loc.bold());
        col.addView(nm);
        col.addView(G.tv(a, number, 12, 0x991B1B1B));
        card.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        if (withCall) {
            View call = T.badge(a, R.drawable.ic_call, 38, 18, G.round(a, 19, 0xFFE3EDE3), 0xFF3F6B4A);
            LinearLayout.LayoutParams cp = (LinearLayout.LayoutParams) call.getLayoutParams();
            cp.rightMargin = dp(6);
            card.addView(call);
        }
        TextView time = G.tv(a, when, 11, 0x991B1B1B);
        time.setGravity(Gravity.END);
        time.setPadding(dp(8), 0, 0, 0);
        card.addView(time);
        return card;
    }

    // ---------- 1: coloured initials ----------

    @Test public void colouredInitials() throws Exception {
        start();
        LinearLayout page = page();
        page.addView(section("السجل"));
        String[][] log = {
                {"أبو ركان", "01002846010", "4:32 م"},
                {"منى عبد الله", "01001112222", "2:05 م"},
                {"محمود النجار", "01234567890", "11:18 ص"},
                {"سارة", "01198765432", "امبارح"},
        };
        for (String[] r : log) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(10);
            page.addView(row(r[0], r[1], r[2], 46, true), p);
        }
        page.addView(section("الأسماء"));
        String[][] book = {
                {"أحمد سمير", "01055556666", ""},
                {"هدى فتحي", "01566667777", ""},
                {"كريم", "01277778888", ""},
                {"نور الدين", "01088889999", ""},
        };
        for (String[] r : book) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(10);
            page.addView(row(r[0], r[1], r[2], 46, false), p);
        }
        save(page, "32-initials");
    }

    // ---------- 2: day separators ----------

    @Test public void daySeparators() throws Exception {
        start();
        LinearLayout page = page();
        page.addView(header("السجل"));

        day(page, "النهاردة", true);
        page.addView(row("أبو ركان", "01002846010", "4:32 م", 46, true), spaced());
        page.addView(row("منى عبد الله", "01001112222", "2:05 م", 46, true), spaced());

        day(page, "امبارح", false);
        page.addView(row("محمود النجار", "01234567890", "7:18 م", 46, true), spaced());
        page.addView(row("سارة", "01198765432", "11:40 ص", 46, true), spaced());

        day(page, "الجمعة 26", false);
        page.addView(row("شركة النور", "0223456789", "9:02 ص", 46, true), spaced());
        save(page, "33-day-separators");
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(10);
        return p;
    }

    private TextView header(String title) {
        TextView t = G.tv(a, title, 26, 0xFF1B1B1B);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(4), 0, 0, dp(10));
        return t;
    }

    private void day(LinearLayout page, String label, boolean first) {
        LinearLayout line = new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = G.tv(a, label, 12, 0x991B1B1B);
        t.setTypeface(Loc.bold());
        line.addView(t);
        View rule = new View(a);
        rule.setBackgroundColor(0xFFE3E6E0);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(0, dp(1), 1f);
        rl.leftMargin = dp(10);
        line.addView(rule, rl);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = first ? 0 : dp(8);
        p.bottomMargin = dp(8);
        page.addView(line, p);
    }

    // ---------- 3: the incoming call screen ----------

    @Test public void incomingScreen() throws Exception {
        start();
        LinearLayout page = page();
        page.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView tag = G.tv(a, "مكالمة واردة", 12, 0x991B1B1B);
        tag.setGravity(Gravity.CENTER);
        page.addView(tag, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout photo = new FrameLayout(a);
        photo.setBackground(G.round(a, 96, 0xFFE3EDE3));
        TextView letter = G.tv(a, "أ", 56, 0xFF3F6B4A);
        letter.setTypeface(Loc.bold());
        letter.setGravity(Gravity.CENTER);
        photo.addView(letter, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(192), dp(192));
        pl.topMargin = dp(40);
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(photo, pl);

        TextView name = G.tv(a, "أبو ركان", 34, 0xFF1B1B1B);
        name.setTypeface(Loc.bold());
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, -2);
        nl.topMargin = dp(24);
        page.addView(name, nl);

        TextView num = G.tv(a, "01002846010", 15, 0x991B1B1B);
        num.setGravity(Gravity.CENTER);
        page.addView(num);

        TextView card = G.tv(a, "Vodafone  ·  اتصل 7 مرات", 12, 0x991B1B1B);
        card.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.topMargin = dp(10);
        cl.gravity = Gravity.CENTER_HORIZONTAL;
        card.setPadding(dp(14), dp(7), dp(14), dp(7));
        card.setBackground(G.round(a, 14, 0xFFF1F2EE));
        page.addView(card, cl);

        // the two big buttons, then the quiet ones
        LinearLayout big = new LinearLayout(a);
        big.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = dp(52);
        page.addView(big, bl);
        big.addView(bigButton(R.drawable.ic_call, 0xFF4E9E6A, "رد", true));
        big.addView(bigButton(R.drawable.ic_call_end, 0xFFD05A4E, "رفض", false));

        LinearLayout small = new LinearLayout(a);
        small.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(28);
        page.addView(small, sl);
        small.addView(pill("كتم"));
        small.addView(pill("سبيكر"));
        save(page, "34-incoming");
    }

    private View bigButton(int icon, int color, String label, boolean first) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        FrameLayout circle = new FrameLayout(a);
        circle.setBackground(G.round(a, 40, color));
        ImageView iv = new ImageView(a);
        iv.setImageResource(icon);
        iv.setColorFilter(0xFFFFFFFF);
        circle.addView(iv, new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER));
        box.addView(circle, new LinearLayout.LayoutParams(dp(80), dp(80)));
        TextView t = G.tv(a, label, 13, 0xFF1B1B1B);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, 0);
        box.addView(t);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = first ? 0 : dp(56);
        p.rightMargin = first ? dp(56) : 0;
        box.setLayoutParams(p);
        return box;
    }

    private View pill(String label) {
        TextView t = G.tv(a, label, 12, 0xFF1B1B1B);
        t.setPadding(dp(18), dp(10), dp(18), dp(10));
        t.setBackground(G.round(a, 18, 0xFFF1F2EE));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(8);
        p.rightMargin = dp(8);
        t.setLayoutParams(p);
        return t;
    }

    // ---------- 4: the icon on a home screen ----------

    @Test public void iconOnHomeScreen() throws Exception {
        start();
        LinearLayout page = page();

        // a plain home screen: a few neutral neighbours, so the icon is judged at real size
        LinearLayout grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gl0 = new LinearLayout.LayoutParams(-1, -2);
        gl0.topMargin = dp(30);
        page.addView(grid, gl0);
        for (int r = 0; r < 2; r++) {
            LinearLayout line = new LinearLayout(a);
            line.setGravity(Gravity.CENTER);
            for (int c = 0; c < 4; c++) {
                line.addView(neighbour());
            }
            grid.addView(line, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView title = G.tv(a, "أيقونة 3R Phone — بالحجم الحقيقي", 12, 0x991B1B1B);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(22), 0, dp(10));
        page.addView(title, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout icons = new LinearLayout(a);
        icons.setGravity(Gravity.CENTER);
        icons.addView(icon(0, "1"));
        icons.addView(icon(1, "2"));
        icons.addView(icon(2, "3"));
        page.addView(icons, new LinearLayout.LayoutParams(-1, -2));

        TextView zoomTitle = G.tv(a, "مكبّرة للمراجعة", 12, 0x991B1B1B);
        zoomTitle.setGravity(Gravity.CENTER);
        zoomTitle.setPadding(0, dp(26), 0, dp(8));
        page.addView(zoomTitle, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout zoom = new LinearLayout(a);
        zoom.setGravity(Gravity.CENTER);
        zoom.addView(zoomIcon(0));
        zoom.addView(zoomIcon(1));
        zoom.addView(zoomIcon(2));
        page.addView(zoom, new LinearLayout.LayoutParams(-1, -2));
        save(page, "35-icons");
    }

    private View neighbour() {
        LinearLayout cell = new LinearLayout(a);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        View sq = new View(a);
        sq.setBackground(G.round(a, 14, 0xFFE6E8E2));
        cell.addView(sq, new LinearLayout.LayoutParams(dp(48), dp(48)));
        View bar = new View(a);
        bar.setBackground(G.round(a, 3, 0xFFE6E8E2));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(30), dp(5));
        bl.topMargin = dp(6);
        cell.addView(bar, bl);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.bottomMargin = dp(14);
        cell.setLayoutParams(p);
        return cell;
    }

    private View zoomIcon(int variant) {
        LinearLayout cell = new LinearLayout(a);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        FrameLayout tile = new FrameLayout(a);
        if (variant == 0) {
            tile.setBackground(G.round(a, 26, 0xFF4E9E6A));
        } else if (variant == 1) {
            GradientDrawable light = new GradientDrawable();
            light.setColor(0xFFF7F8F4);
            light.setCornerRadius(dp(26));
            light.setStroke(dp(3), 0xFF4E9E6A);
            tile.setBackground(light);
        } else {
            GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xFF5AA877, 0xFF3C7F58});
            d.setCornerRadius(dp(26));
            tile.setBackground(d);
        }
        ImageView handset = new ImageView(a);
        handset.setImageResource(R.drawable.ic_call);
        handset.setColorFilter(variant == 1 ? 0xFF3C7F58 : 0xFFFFFFFF);
        tile.addView(handset, new FrameLayout.LayoutParams(dp(58), dp(58), Gravity.CENTER));
        cell.addView(tile, new LinearLayout.LayoutParams(dp(92), dp(92)));
        TextView t = G.tv(a, "" + (variant + 1), 12, 0x991B1B1B);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, 0);
        cell.addView(t);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.leftMargin = dp(8);
        p.rightMargin = dp(8);
        cell.setLayoutParams(p);
        return cell;
    }

    /** Three ways of drawing the same idea: a handset, in the app's green. */
    private View icon(int variant, String label) {
        LinearLayout cell = new LinearLayout(a);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);

        FrameLayout tile = new FrameLayout(a);
        if (variant == 0) {
            tile.setBackground(G.round(a, 14, 0xFF4E9E6A));               // filled green square
        } else if (variant == 1) {
            GradientDrawable light = new GradientDrawable();
            light.setColor(0xFFF7F8F4);
            light.setCornerRadius(dp(14));
            light.setStroke(dp(2), 0xFF4E9E6A);
            tile.setBackground(light);                                      // light square, green edge
        } else {
            GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xFF5AA877, 0xFF3C7F58});                    // green, softly graded
            d.setCornerRadius(dp(14));
            tile.setBackground(d);
        }
        ImageView handset = new ImageView(a);
        handset.setImageResource(R.drawable.ic_call);
        handset.setColorFilter(variant == 1 ? 0xFF3C7F58 : 0xFFFFFFFF);
        tile.addView(handset, new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER));
        cell.addView(tile, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView t = G.tv(a, label, 12, 0x991B1B1B);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, 0);
        cell.addView(t);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.leftMargin = dp(10);
        p.rightMargin = dp(10);
        cell.setLayoutParams(p);
        return cell;
    }
}
