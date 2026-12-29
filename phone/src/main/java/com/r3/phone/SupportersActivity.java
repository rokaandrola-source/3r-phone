package com.r3.phone;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Supporters;

import java.util.ArrayList;
import java.util.List;

/**
 * أفضل الداعمين: the top supporters, then the ways to support.
 *
 * The list comes from the same Apps Script backend the admin app writes to
 * (see {@link AppInfo#SUPPORTERS_URL}). The repo's supporters.json is bundled as the seed for a
 * fresh install, and the last good download is cached, so the page never shows nothing while the
 * network is out. Order is by amount, highest first; only the top {@link #TOP} are shown.
 */
public class SupportersActivity extends Activity {

    /** How many supporters the page lists. */
    static final int TOP = 20;

    /** The gold of the About card's sparkles, deepened so it holds on the off-white bar. */
    static final int GOLD = 0xFFD9AE4A;
    static final int GOLD_DEEP = 0xFFB98C2E;
    static final int GOLD_PALE = 0xFFFAF3DF;

    /** Silver and bronze for second and third: the same idea as the gold, quieter each time. */
    static final int SILVER = 0xFF9AA0A6;
    static final int SILVER_DEEP = 0xFF7C838A;
    static final int SILVER_PALE = 0xFFF5F6F7;
    static final int BRONZE = 0xFFB57A4C;
    static final int BRONZE_DEEP = 0xFF8E5C33;
    static final int BRONZE_PALE = 0xFFF8F0E9;

    /**
     * The three metals, sampled from the trophy art he sent (#F7E294 / #EAECF3 / #F6C692 highlights,
     * #944C01 / #69707F / #8D3004 shadows), so the row and its badge cannot drift apart.
     */
    private static final int[] TIER_FILL = {0xFFFDF6E3, 0xFFF4F5F7, 0xFFFBF0E6};
    private static final int[] TIER_LINE = {0xFFA8740F, 0xFF6F7683, 0xFF9A5218};
    private static final int[] TIER_INK = {0xFF8A5E0C, 0xFF5C626E, 0xFF8A4514};
    private static final int[] TIER_PILL = {0xFFF5E6BF, 0xFFE9EBEF, 0xFFF3DFCE};
    private static final int[] TIER_BADGE = {R.drawable.badge_gold, R.drawable.badge_silver, R.drawable.badge_bronze};
    /** The highlight of each metal: this page is always dark under the trophy art, so names are light. */
    private static final int[] TIER_BRIGHT = {0xFFFFD86B, 0xFFE6E9EE, 0xFFF0A868};

    /** Test hook: when set, the list renders these instead of the backend's. */
    static List<Supporters.Entry> PREVIEW = null;

    private LinearLayout listHost;
    private List<Supporters.Entry> shown = new ArrayList<>();

    private int dp(float v) { return G.dp(this, v); }

    /** Secondary ink: dark grey on the calm page, soft white on the dark themes. */
    private int dim() { return G.pageInk(this, 0xB3FFFFFF); }   // both light looks, not only the calm one

    /** Same language and layout direction as every other screen; this one was missing it. */
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Tour.attach(this, Tour.SUPPORTERS);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, 0, 0, dp(40));
        // Nothing on this page is read straight off the wallpaper: the page is opaque from the
        // picture down, so the subtitle, the section labels and the hint sit on solid colour.
        box.setBackgroundColor(T.opaquePage(this));
        sv.setBackgroundColor(T.opaquePage(this));
        sv.addView(box);

        // His trophy art runs edge to edge under the status bar, and the page proper starts below it,
        // so the dark picture is the top of the screen rather than a black box sitting on the page.
        final FrameLayout hero = new FrameLayout(this);
        hero.setBackgroundColor(T.opaquePage(this));
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.supporters_header);
        // The whole picture, never cropped: its height comes from its own shape, and the width is
        // the screen's, so nothing is cut off at the sides or the top.
        android.graphics.drawable.Drawable pic = getResources().getDrawable(R.drawable.supporters_header, getTheme());
        int picW = Math.max(1, pic.getIntrinsicWidth()), picH = Math.max(1, pic.getIntrinsicHeight());
        float density = getResources().getDisplayMetrics().density;
        int artH = Math.round(getResources().getDisplayMetrics().widthPixels * (float) picH / picW / density);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.setAdjustViewBounds(false);
        hero.addView(art, new FrameLayout.LayoutParams(-1, dp(artH)));

        box.addView(hero, new LinearLayout.LayoutParams(-1, -2));

        root.setOnApplyWindowInsetsListener((v, i) -> {
            int top, bottom;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = i.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = i.getSystemWindowInsetTop();
                bottom = i.getSystemWindowInsetBottom();
            }
            hero.setPadding(0, top, 0, 0);
            sv.setPadding(0, 0, 0, bottom);
            return i;
        });

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(14), dp(8), dp(14), 0);
        box.addView(inner, new LinearLayout.LayoutParams(-1, -2));

        // The way back sits at the top of the page over the picture, where every other screen has it,
        // instead of floating in the gap under the trophy.
        View back = T.badge(this, R.drawable.ic_back, 44, 20, G.round(this, 22, 0x66000000), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.TOP | Gravity.START);
        bl.leftMargin = dp(14);
        bl.topMargin = dp(14);
        hero.addView(back, bl);

        TextView title = G.tv(this, com.r3.common.Loc.t("Top Supporters"), 21, 0xFFFFFFFF);
        title.setTypeface(com.r3.common.Loc.bold());
        title.setGravity(Gravity.CENTER);
        inner.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView sub = G.tv(this, com.r3.common.Loc.t("The people who helped the app keep going"), 13, 0x99000000);
        sub.setTextColor(dim());
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(6), 0, dp(2));
        inner.addView(sub);

        // Why support at all: the name shows to everyone who has the app, so say it plainly.
        // The page is dark under the trophy on every look, so the accent blue of the light page is
        // too dark to read here: a pale blue of the same family carries the same meaning and reads.
        int whyInk = G.inkPage(this) ? T.accentDeep(this) : 0xFFA8C8FF;
        TextView why = G.tv(this, com.r3.common.Loc.t("Your support puts your name in front of everyone who has the app."), 14, whyInk);
        why.setTypeface(com.r3.common.Loc.bold());
        why.setGravity(Gravity.CENTER);
        why.setPadding(dp(14), dp(10), dp(14), dp(10));
        why.setBackground(G.round(this, 16, T.mode(this) == 3 ? 0x147EA69B : 0x22FFFFFF));
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, -2);
        wl.topMargin = dp(10);
        inner.addView(why, wl);

        listHost = new LinearLayout(this);
        listHost.setOrientation(LinearLayout.VERTICAL);
        listHost.setPadding(0, dp(10), 0, 0);
        inner.addView(listHost, new LinearLayout.LayoutParams(-1, -2));

        TextView sec = T.section(this, com.r3.common.Loc.t("Want to support me?"));
        // The small heading over the payment rows: a step brighter than the dim body, or it vanishes.
        sec.setTextColor(G.pageInk(this, 0xD9FFFFFF));
        inner.addView(sec);
        LinearLayout pay = T.group(this);
        T.add(this, pay, payRow(true, "Vodafone Cash", "0102 579 6968"));
        T.add(this, pay, payRow(false, "InstaPay", "0102 579 6968"));
        T.add(this, pay, receiptRow());
        inner.addView(pay);

        TextView hint = G.tv(this, com.r3.common.Loc.t("One number for both - tap Copy and it is on your clipboard"), 11, 0x99000000);
        hint.setTextColor(dim());
        hint.setPadding(dp(6), dp(8), dp(6), 0);
        inner.addView(hint);

        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        // Seed: preview hook, then the last good download, then the bundled copy.
        List<Supporters.Entry> first = PREVIEW;
        if (first == null) {
            first = Supporters.cached(this);
            if (first.isEmpty()) first = Supporters.seed(this);
        }
        show(first);

        if (PREVIEW == null) {
            Supporters.load(this, AppInfo.SUPPORTERS_URL, (list, ok) -> {
                if (ok && !list.isEmpty()) show(list);
            });
        }
    }

    /** Renders the list (or the empty state when there is nobody yet), top {@link #TOP} only. */
    private void show(List<Supporters.Entry> list) {
        List<Supporters.Entry> top = new ArrayList<>();
        for (int i = 0; i < list.size() && i < TOP; i++) top.add(list.get(i));
        shown = top;
        listHost.removeAllViews();
        if (top.isEmpty()) {
            listHost.addView(emptyCard(), new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        // The first three places stand on their own cards so the medal, the fill and the badge
        // belong to the row itself; everyone from fourth down shares one plain card.
        LinearLayout plain = null;
        for (int i = 0; i < top.size(); i++) {
            Supporters.Entry e = top.get(i);
            if (i < 3) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = dp(8);
                listHost.addView(podiumRow(e, i), lp);
            } else {
                if (plain == null) { plain = T.group(this); listHost.addView(plain); }
                T.add(this, plain, plainRow(e, i));
            }
        }
    }

    /** A place on the podium: gold, silver or bronze, with its own medal shape and badge. */
    private View podiumRow(Supporters.Entry e, int tier) {
        boolean calm = G.calm(this);
        int line = TIER_LINE[tier];
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(card(tier, calm));
        row.setPadding(dp(12), dp(tier == 0 ? 15 : 12), dp(14), dp(tier == 0 ? 15 : 12));

        ImageView badge = new ImageView(this);
        badge.setImageResource(TIER_BADGE[tier]);
        badge.setAdjustViewBounds(true);
        badge.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(badge, new LinearLayout.LayoutParams(dp(tier == 0 ? 30 : 27), -2));

        // The name carries its metal, always in its light shade: the trophy art behind it is dark
        // in every look, so a deep ink name sank into the card.
        TextView nm = G.tv(this, e.name, tier == 0 ? 17 : 16, TIER_BRIGHT[tier]);
        nm.setTypeface(com.r3.common.Loc.bold());
        nm.setPadding(dp(12), 0, dp(6), 0);
        row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));

        if (e.amount > 0) {
            TextView amt = G.tv(this, money(e.amount) + com.r3.common.Loc.t(" EGP"), 13, 0xFFFFD86B);
            amt.setTypeface(com.r3.common.Loc.bold());
            amt.setTextColor(0xFFFFD86B);
            amt.setBackground(amountPill());
            amt.setPadding(dp(10), dp(4), dp(10), dp(4));
            row.addView(amt);
        }
        return row;
    }

    /** Fourth place and below: the plain row the page has always had, no medal and no badge. */
    private View plainRow(Supporters.Entry e, int i) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        TextView rank = G.tv(this, String.valueOf(i + 1), 14, 0xFFFFFFFF);
        rank.setTypeface(com.r3.common.Loc.bold());
        rank.setGravity(Gravity.CENTER);
        rank.setBackground(G.round(this, 15, 0x1F000000));
        rank.setTextColor(dim());
        row.addView(rank, new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView nm = G.tv(this, e.name, 16, 0xFFFFD86B);
        nm.setPadding(dp(14), 0, dp(6), 0);
        row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
        if (e.amount > 0) {
            // One colour for every amount on this page, not the accent: the accent was pale blue on
            // a grey row and the number could not be read.
            TextView amt = G.tv(this, money(e.amount) + com.r3.common.Loc.t(" EGP"), 13, 0xFFFFD86B);
            amt.setTypeface(com.r3.common.Loc.bold());
            amt.setTextColor(0xFFFFD86B);
            amt.setBackground(amountPill());
            amt.setPadding(dp(10), dp(4), dp(10), dp(4));
            row.addView(amt);
        }
        return row;
    }

    /** The podium row's card: a pale tier fill with a hairline of the same metal. */
    private Drawable card(int tier, boolean calm) {
        GradientDrawable g = new GradientDrawable();
        int page = T.opaquePage(this);
        g.setColor(calm ? TIER_FILL[tier] : blend(page, TIER_LINE[tier], 0.22f));
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), calm ? alpha(TIER_LINE[tier], 0x80) : TIER_LINE[tier]);
        return g;
    }

    /** The amount's chip: an opaque deep base with a hairline of gold, so the gold always reads. */
    private Drawable amountPill() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF201A0C);
        g.setCornerRadius(dp(11));
        g.setStroke(dp(1), 0x99FFD86B);
        return g;
    }

    /** The metal laid over a base colour, mixed by hand so the result is opaque. */
    private static int blend(int base, int over, float f) {
        int r = (int) (((base >> 16) & 255) * (1 - f) + ((over >> 16) & 255) * f);
        int g = (int) (((base >> 8) & 255) * (1 - f) + ((over >> 8) & 255) * f);
        int b = (int) ((base & 255) * (1 - f) + (over & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int alpha(int colour, int a) { return (a << 24) | (colour & 0x00FFFFFF); }

    /** 1000000 -> 1,000,000: a big total has to be readable at a glance. */
    static String money(long v) {
        String d = String.valueOf(Math.abs(v));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            if (i > 0 && (d.length() - i) % 3 == 0) b.append(',');
            b.append(d.charAt(i));
        }
        return (v < 0 ? "-" : "") + b;
    }

    private View emptyCard() {
        LinearLayout empty = new LinearLayout(this);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER_HORIZONTAL);
        empty.setBackground(T.card(this, 22));
        empty.setPadding(dp(20), dp(30), dp(20), dp(30));
        empty.addView(T.badge(this, R.drawable.ic_star, 64, 30, G.round(this, 32, GOLD_PALE), GOLD));
        TextView t1 = G.tv(this, com.r3.common.Loc.t("No supporters yet"), 16, 0xFFFFFFFF);
        t1.setTypeface(com.r3.common.Loc.bold());
        t1.setGravity(Gravity.CENTER);
        t1.setPadding(0, dp(14), 0, dp(4));
        empty.addView(t1);
        TextView t2 = G.tv(this, com.r3.common.Loc.t("The first name here is the first to back the project"), 13, dim());
        t2.setGravity(Gravity.CENTER);
        empty.addView(t2);
        return empty;
    }

    /** After the two copy rows: send the receipt on WhatsApp, with the name already asked for. */
    private View receiptRow() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.addView(T.badge(this, R.drawable.ic_sms, 40, 20, G.round(this, 14, 0x1A25D366), 0xFF25D366));
        TextView t = G.tv(this, com.r3.common.Loc.t("Send the receipt on WhatsApp"), 15, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        t.setPadding(dp(12), 0, dp(6), 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        row.setOnClickListener(v -> {
            try {
                String msg = com.r3.common.Loc.t("Hello, I supported 3R Phone. The name I would like to show: ");
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://wa.me/" + com.r3.phone.AppInfo.DEV_PHONE_INTL + "?text="
                                + android.net.Uri.encode(msg))));
            } catch (Exception e) {
                android.widget.Toast.makeText(this, com.r3.common.Loc.t("No WhatsApp on this phone"), android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        return row;
    }

    private View payRow(boolean vodafone, String name, String number) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.addView(vodafone ? vodafoneMark() : instapayMark());
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, dp(6), 0);
        // The card behind this row is light in every look, so the name follows the page, not white.
        TextView nm = G.tv(this, name, 15, G.pageInk(this, 0xFFFFFFFF));
        nm.setTypeface(com.r3.common.Loc.bold());
        col.addView(nm);
        // The digits run left-to-right so a phone number never reverses inside the Arabic layout.
        TextView num = G.tv(this, number, 13, G.pageInk(this, 0xCCFFFFFF));
        num.setTextDirection(View.TEXT_DIRECTION_LTR);
        num.setPadding(0, dp(2), 0, 0);
        col.addView(num);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView copy = G.tv(this, com.r3.common.Loc.t("Copy"), 13, T.onAccent(this));
        copy.setBackground(G.round(this, 12, T.accent(this)));
        copy.setPadding(dp(12), dp(6), dp(12), dp(6));
        copy.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("number", number.replace(" ", "")));
            android.widget.Toast.makeText(this, com.r3.common.Loc.t("Copied"), android.widget.Toast.LENGTH_SHORT).show();
        });
        row.addView(copy);
        return row;
    }

    /** Vodafone's own mark: the red roundel with the white comma. */
    private View vodafoneMark() {
        View v = new View(this) {
            @Override protected void onDraw(Canvas c) {
                float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xFFE60000);
                c.drawCircle(w / 2f, h / 2f, r, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(w / 2f + r * 0.06f, h / 2f - r * 0.10f, r * 0.40f, p);
                Path tail = new Path();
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

    /** InstaPay's real mark: the i, the arrows and the P, cropped out of the official lockup. */
    private View instapayMark() {
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.ic_instapay);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(33), dp(26)));
        return iv;
    }

    @Override protected void onPause() { Tour.detach(this); super.onPause(); }
}
