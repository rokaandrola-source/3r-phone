package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Design preview only — nothing here ships in the app. Renders the Top Supporters screen
 * (list and empty state) and the new header icon in place beside the settings gear.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "w411dp-h891dp-xhdpi")
public class SupportersPreview {

    private int dp(float v) { return G.dp(RuntimeEnvironment.getApplication(), v); }

    private void theme() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
    }

    @Test public void sanityAbout() throws Exception {
        theme();
        ActivityController<AboutActivity> c = Robolectric.buildActivity(AboutActivity.class).setup();
        View decor = c.get().getWindow().getDecorView();
        lay(c.get(), decor);
        save(c.get(), decor, "sup-99-about-check");
    }

    @Test public void headerIcon() { theme(); header(); }

    @Test public void emptyState() throws Exception {
        theme();
        SupportersActivity.PREVIEW = null;
        ActivityController<SupportersActivity> c = Robolectric.buildActivity(SupportersActivity.class).setup();
        View decor = c.get().getWindow().getDecorView();
        lay(c.get(), decor);
        View content = ((ViewGroup) decor).getChildAt(0);
        System.out.println("DBG2 content=" + content.getClass().getSimpleName() + " " + content.getWidth() + "x" + content.getHeight()
                + " kids=" + ((ViewGroup) content).getChildCount());
        save(c.get(), content, "sup-02-empty");
    }

    @Test public void listState() throws Exception {
        theme();
        java.util.List<com.r3.common.Supporters.Entry> l = new java.util.ArrayList<>();
        String[][] rows = {{"أحمد س.", "250"}, {"فاعل خير", "150"}, {"محمود ع.", "100"}, {"سارة م.", "75"}};
        for (String[] r : rows) {
            com.r3.common.Supporters.Entry e = new com.r3.common.Supporters.Entry();
            e.name = r[0]; e.amount = Long.parseLong(r[1]); l.add(e);
        }
        SupportersActivity.PREVIEW = l;
        ActivityController<SupportersActivity> c = Robolectric.buildActivity(SupportersActivity.class).setup();
        View decor = c.get().getWindow().getDecorView();
        lay(c.get(), decor);
        save(c.get(), decor, "sup-03-list");
        SupportersActivity.PREVIEW = null;
    }

    // ---------- the icon, in place beside the gear on the real dialer ----------
    private void header() {
        try {
            ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
            View decor = c.get().getWindow().getDecorView();
            lay(c.get(), decor);
            View gear = findBadge(decor, c.get());
            if (gear == null) { System.out.println("PREVIEW no badge"); return; }
            ViewGroup holder = (ViewGroup) gear.getParent();               // the header row
            View icon = T.badge(c.get(), R.drawable.ic_star, 44, 22, T.card(c.get(), 22), 0xFFFFFFFF);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(44), dp(44));
            lp.leftMargin = dp(10);
            icon.setLayoutParams(lp);
            // the title sits between the two buttons; the gear is the last child
            holder.addView(icon, Math.max(0, holder.indexOfChild(gear)));
            lay(c.get(), decor);
            save(c.get(), decor, "sup-01-dialer-header");
        } catch (Throwable t) { System.out.println("PREVIEW header fail: " + t); }
    }

    /** The header button: a 44dp square badge. */
    private static View findBadge(View v, android.content.Context c) {
        int box = G.dp(c, 44);
        if (v.getLayoutParams() != null && v.getLayoutParams().width == box
                && v.getLayoutParams().height == box && v instanceof ViewGroup) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findBadge(g.getChildAt(i), c);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static TextView findTitle(View v) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().trim().equals(com.r3.common.Loc.t("Calls"))) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = findTitle(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private static ImageView findGear(View v) {
        if (v instanceof ImageView) {
            Drawable d = ((ImageView) v).getDrawable();
            Drawable want = RuntimeEnvironment.getApplication().getDrawable(R.drawable.ic_gear);
            if (d != null && want != null && d.getConstantState() != null
                    && d.getConstantState().equals(want.getConstantState())) return (ImageView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ImageView r = findGear(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    // ---------- the page ----------
    private void page(String name, boolean withRows) throws Exception {
        ActivityController<AboutActivity> ctl = Robolectric.buildActivity(AboutActivity.class).setup();
        Activity a = ctl.get();
        FrameLayout root = new FrameLayout(a);
        T.root(a, root);
        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(40));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        // header row: back on the right in RTL, title centred
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(a, R.drawable.ic_back, 44, 20, T.card(a, 22), 0xFFFFFFFF);
        head.addView(back);
        TextView title = G.tv(a, "أفضل الداعمين", 20, 0xFFFFFFFF);
        title.setTypeface(com.r3.common.Loc.bold());
        title.setGravity(Gravity.CENTER);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(a), new LinearLayout.LayoutParams(dp(44), dp(1)));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));

        TextView sub = G.tv(a, "الناس اللي ساعدت التطبيق يكمل", 13, 0x99000000);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(6), 0, dp(2));
        box.addView(sub);

        box.addView(T.section(a, "أفضل الداعمين"));

        if (!withRows) {
            // empty state — this is what the app shows today: the backend list is empty
            LinearLayout empty = new LinearLayout(a);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setBackground(T.card(a, 22));
            empty.setPadding(dp(20), dp(30), dp(20), dp(30));
            empty.addView(T.badge(a, R.drawable.ic_star, 64, 30, G.round(a, 32, 0x1A7EA69B), T.accent(a)));
            TextView t1 = G.tv(a, "لسه محدش دعم التطبيق", 16, 0xFFFFFFFF);
            t1.setTypeface(com.r3.common.Loc.bold());
            t1.setGravity(Gravity.CENTER);
            t1.setPadding(0, dp(14), 0, dp(4));
            empty.addView(t1);
            TextView t2 = G.tv(a, "أول اسم هنا هيبقى أول واحد ساند المشروع", 13, 0x99000000);
            t2.setGravity(Gravity.CENTER);
            empty.addView(t2);
            box.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        } else {
            LinearLayout g = T.group(a);
            String[][] rows = {{"أحمد س.", "250"}, {"فاعل خير", "150"}, {"محمود ع.", "100"}, {"سارة م.", "75"}};
            for (int i = 0; i < rows.length; i++) {
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(12), dp(14), dp(12));
                TextView rank = G.tv(a, String.valueOf(i + 1), 14, 0xFFFFFFFF);
                rank.setTypeface(com.r3.common.Loc.bold());
                rank.setGravity(Gravity.CENTER);
                rank.setBackground(G.round(a, 15, i < 3 ? T.accent(a) : 0x1F000000));
                if (i >= 3) rank.setTextColor(0xFF6E6E6E);
                row.addView(rank, new LinearLayout.LayoutParams(dp(30), dp(30)));
                TextView nm = G.tv(a, rows[i][0], 16, 0xFFFFFFFF);
                nm.setPadding(dp(14), 0, dp(6), 0);
                row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView amt = G.tv(a, rows[i][1] + " ج.م", 13, T.accent(a));
                amt.setBackground(G.round(a, 12, 0x1A7EA69B));
                amt.setPadding(dp(10), dp(4), dp(10), dp(4));
                row.addView(amt);
                T.add(a, g, row);
            }
            box.addView(g);
            TextView note = G.tv(a, "الأسماء والأرقام هنا أمثلة لتوضيح الشكل فقط — الباك-إند لسه فاضي", 11, 0x99000000);
            note.setPadding(dp(6), dp(8), dp(6), 0);
            box.addView(note);
        }

        box.addView(T.section(a, "لو عايز تدعمني"));

        LinearLayout pay = T.group(a);
        T.add(a, pay, payRow(a, true, "Vodafone Cash", "0102 579 6968"));
        T.add(a, pay, payRow(a, false, "InstaPay", "0102 579 6968"));
        box.addView(pay);

        TextView hint = G.tv(a, "الرقم واحد للاتنين — دوس نسخ وهتلاقيه في الكليب-بورد", 11, 0x99000000);
        hint.setPadding(dp(6), dp(8), dp(6), 0);
        box.addView(hint);

        View decor = root;
        lay(a, decor);
        lay(a, decor);
        System.out.println("DBG decor=" + decor.getWidth() + "x" + decor.getHeight()
                + " box=" + box.getWidth() + "x" + box.getHeight()
                + " kids=" + box.getChildCount()
                + " calm=" + G.calm(a)
                + " titleColor=" + Integer.toHexString(title.getCurrentTextColor())
                + " titleSize=" + title.getWidth() + "x" + title.getHeight());
        save(a, decor, name);
    }

    private static LinearLayout firstBox(View v) {
        if (v instanceof android.widget.ScrollView) {
            ViewGroup g = (ViewGroup) v;
            if (g.getChildCount() > 0 && g.getChildAt(0) instanceof LinearLayout) return (LinearLayout) g.getChildAt(0);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                LinearLayout r = firstBox(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    /** One payment row: provider mark, provider name, the number, copy. */
    private View payRow(Activity a, boolean vodafone, String name, String number) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.addView(vodafone ? vodafoneMark(a) : instapayMark(a));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, dp(6), 0);
        TextView nm = G.tv(a, name, 15, 0xFFFFFFFF);
        nm.setTypeface(com.r3.common.Loc.bold());
        col.addView(nm);
        TextView num = G.tv(a, number, 13, 0x99000000);
        num.setPadding(0, dp(2), 0, 0);
        col.addView(num);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView copy = G.tv(a, "نسخ", 13, 0xFFFFFFFF);
        copy.setBackground(G.round(a, 12, T.accent(a)));
        copy.setPadding(dp(12), dp(6), dp(12), dp(6));
        row.addView(copy);
        return row;
    }

    /** Vodafone's own mark: the red roundel with the white comma. */
    private View vodafoneMark(Activity a) {
        View v = new View(a) {
            @Override protected void onDraw(Canvas c) {
                float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;
                android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xFFE60000);
                c.drawCircle(w / 2f, h / 2f, r, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(w / 2f + r * 0.06f, h / 2f - r * 0.10f, r * 0.40f, p);
                android.graphics.Path tail = new android.graphics.Path();
                tail.moveTo(w / 2f - r * 0.30f, h / 2f - r * 0.02f);
                tail.quadTo(w / 2f - r * 0.02f, h / 2f + r * 0.30f, w / 2f + r * 0.30f, h / 2f + r * 0.34f);
                tail.quadTo(w / 2f + r * 0.10f, h / 2f + r * 0.52f, w / 2f - r * 0.22f, h / 2f + r * 0.34f);
                tail.close();
                c.drawPath(tail, p);
            }
        };
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
        return v;
    }

    /** InstaPay: no symbol asset exists, so the row carries their wordmark, not a stand-in glyph. */
    private View instapayMark(Activity a) {
        TextView t = G.tv(a, "instaPay", 9, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setBackground(G.round(a, 8, 0xFF6C2BD9));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(26)));
        return t;
    }

    private static void lay(Activity a, View decor) {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private static void save(Activity a, View decor, String name) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/calm");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("PREVIEW " + name);
    }
}
