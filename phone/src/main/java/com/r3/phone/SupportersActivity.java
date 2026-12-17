package com.r3.phone;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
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

    /** Test hook: when set, the list renders these instead of the backend's. */
    static List<Supporters.Entry> PREVIEW = null;

    private LinearLayout listHost;
    private List<Supporters.Entry> shown = new ArrayList<>();

    private int dp(float v) { return G.dp(this, v); }

    /** Same language and layout direction as every other screen; this one was missing it. */
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(40));
        sv.addView(box);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(this, R.drawable.ic_back, 44, 20, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = G.tv(this, com.r3.common.Loc.t("Top Supporters"), 20, 0xFFFFFFFF);
        title.setTypeface(com.r3.common.Loc.bold());
        title.setGravity(Gravity.CENTER);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));

        TextView sub = G.tv(this, com.r3.common.Loc.t("The people who helped the app keep going"), 13, 0x99000000);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(6), 0, dp(2));
        box.addView(sub);

        listHost = new LinearLayout(this);
        listHost.setOrientation(LinearLayout.VERTICAL);
        listHost.setPadding(0, dp(10), 0, 0);
        box.addView(listHost, new LinearLayout.LayoutParams(-1, -2));

        box.addView(T.section(this, com.r3.common.Loc.t("Want to support me?")));
        LinearLayout pay = T.group(this);
        T.add(this, pay, payRow(true, "Vodafone Cash", "0102 579 6968"));
        T.add(this, pay, payRow(false, "InstaPay", "0102 579 6968"));
        box.addView(pay);

        TextView hint = G.tv(this, com.r3.common.Loc.t("One number for both - tap Copy and it is on your clipboard"), 11, 0x99000000);
        hint.setPadding(dp(6), dp(8), dp(6), 0);
        box.addView(hint);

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
        LinearLayout g = T.group(this);
        for (int i = 0; i < top.size(); i++) {
            Supporters.Entry e = top.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            TextView rank = G.tv(this, String.valueOf(i + 1), 14, 0xFFFFFFFF);
            rank.setTypeface(com.r3.common.Loc.bold());
            rank.setGravity(Gravity.CENTER);
            rank.setBackground(G.round(this, 15, i < 3 ? T.accent(this) : 0x1F000000));
            if (i >= 3) rank.setTextColor(0xFF6E6E6E);
            row.addView(rank, new LinearLayout.LayoutParams(dp(30), dp(30)));
            TextView nm = G.tv(this, e.name, 16, 0xFFFFFFFF);
            nm.setPadding(dp(14), 0, dp(6), 0);
            row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            if (e.amount > 0) {
                TextView amt = G.tv(this, e.amount + com.r3.common.Loc.t(" EGP"), 13, T.accent(this));
                amt.setBackground(G.round(this, 12, 0x1A7EA69B));
                amt.setPadding(dp(10), dp(4), dp(10), dp(4));
                row.addView(amt);
            }
            T.add(this, g, row);
        }
        listHost.addView(g);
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
        TextView t2 = G.tv(this, com.r3.common.Loc.t("The first name here is the first to back the project"), 13, 0x99000000);
        t2.setGravity(Gravity.CENTER);
        empty.addView(t2);
        return empty;
    }

    private View payRow(boolean vodafone, String name, String number) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.addView(vodafone ? vodafoneMark() : instapayMark());
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, dp(6), 0);
        TextView nm = G.tv(this, name, 15, 0xFFFFFFFF);
        nm.setTypeface(com.r3.common.Loc.bold());
        col.addView(nm);
        // The digits run left-to-right so a phone number never reverses inside the Arabic layout.
        TextView num = G.tv(this, number, 13, 0x99000000);
        num.setTextDirection(View.TEXT_DIRECTION_LTR);
        num.setPadding(0, dp(2), 0, 0);
        col.addView(num);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView copy = G.tv(this, com.r3.common.Loc.t("Copy"), 13, 0xFFFFFFFF);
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
}
