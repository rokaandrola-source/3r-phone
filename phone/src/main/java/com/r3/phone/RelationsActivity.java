package com.r3.phone;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;

/** Give every kind of relative / friend their own colour, flying effect and photo frame. */
public class RelationsActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }


    private LinearLayout box;
    private int dp(float v) { return G.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Tour.attach(this, Tour.RELATIONS);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(4));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, com.r3.common.Loc.t("Relations & effects"), 22, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t);
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(6), dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        build();
    }

    private void build() {
        box.removeAllViews();
        TextView hint = G.tv(this, com.r3.common.Loc.t("Tap a relation to choose its colour, the effect that floats on the call screen and the photo frame. ")
                + com.r3.common.Loc.t("Set who is who from a contact's profile."), 13, 0xCCFFFFFF);
        hint.setPadding(dp(6), 0, dp(6), dp(10));
        box.addView(hint);
        for (Relations.R r : Relations.all(this)) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(14), dp(10));
            row.setBackground(T.card(this, 22));
            AvatarView av = new AvatarView(this, 54);
            av.bind(r.en, null, r.key);
            av.setRelation(r);
            row.addView(av);
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(dp(14), 0, 0, 0);
            TextView n = G.tv(this, r.label(), 16, 0xFFFFFFFF);
            n.setTypeface(com.r3.common.Loc.bold());
            mid.addView(n);
            mid.addView(G.tv(this, Relations.EFFECTS[r.effect] + "  \u2022  " + " " + com.r3.common.Loc.t("frame") + " " + Relations.FRAMES[r.frame], 12, 0xCCFFFFFF));
            row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(T.icon(this, R.drawable.ic_chevron, 20, 0x99FFFFFF));
            row.setOnClickListener(v -> edit(r));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(8);
            box.addView(row, lp);
        }
    }

    private View chips(String[] labels, int cur, T.IntCb cb) {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        final TextView[] cs = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView c = G.tv(this, labels[i], 13, 0xFFFFFFFF);
            c.setPadding(dp(14), dp(8), dp(14), dp(8));
            c.setBackground(i == cur ? T.accentBg(this, 16) : G.round(this, 16, 0x33FFFFFF));
            c.setOnClickListener(v -> {
                for (int k = 0; k < cs.length; k++) cs[k].setBackground(k == idx ? T.accentBg(this, 16) : G.round(this, 16, 0x33FFFFFF));
                cb.on(idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            row.addView(c, lp);
            cs[i] = c;
        }
        hs.addView(row);
        return hs;
    }

    private void edit(Relations.R r) {
        final int[] color = {r.color}, effect = {r.effect}, frame = {r.frame};
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(10), dp(18), dp(4));

        FrameLayout stage = new FrameLayout(this);
        stage.setBackground(G.round(this, 22, 0xFF161F42));
        G.clipRoundDp(stage, 22);
        final EffectView fx = new EffectView(this);
        fx.setEffect(r.effect);
        stage.addView(fx, new FrameLayout.LayoutParams(-1, -1));
        final AvatarView av = new AvatarView(this, 90);
        av.bind(r.en, null, r.key);
        Relations.R tmp = new Relations.R();
        tmp.color = r.color; tmp.frame = r.frame;
        av.setRelation(tmp);
        stage.addView(av, new FrameLayout.LayoutParams(dp(90), dp(90), Gravity.CENTER));
        c.addView(stage, new LinearLayout.LayoutParams(-1, dp(170)));

        c.addView(G.tv(this, com.r3.common.Loc.t("Colour"), 13, 0xCCFFFFFF), lpTop());
        LinearLayout cr = new LinearLayout(this);
        HorizontalScrollView chs = new HorizontalScrollView(this);
        chs.setHorizontalScrollBarEnabled(false);
        for (int col : Relations.COLORS) {
            View dot = T.badge(this, R.drawable.ic_check, 38, col == r.color ? 20 : 1, G.circle(col), 0xFFFFFFFF);
            ((LinearLayout.LayoutParams) dot.getLayoutParams()).rightMargin = dp(8);
            dot.setOnClickListener(v -> {
                color[0] = col;
                for (int k = 0; k < cr.getChildCount(); k++) {
                    FrameLayout f = (FrameLayout) cr.getChildAt(k);
                    ((android.widget.ImageView) f.getChildAt(0)).setLayoutParams(new FrameLayout.LayoutParams(
                            dp(f == v ? 20 : 1), dp(f == v ? 20 : 1), Gravity.CENTER));
                }
                tmp.color = col;
                av.setRelation(tmp);
            });
            cr.addView(dot);
        }
        chs.addView(cr);
        c.addView(chs);

        c.addView(G.tv(this, com.r3.common.Loc.t("Effect on the call screen"), 13, 0xCCFFFFFF), lpTop());
        c.addView(chips(Relations.EFFECTS, r.effect, v -> { effect[0] = v; fx.setEffect(v); }));
        c.addView(G.tv(this, com.r3.common.Loc.t("Photo frame"), 13, 0xCCFFFFFF), lpTop());
        c.addView(chips(Relations.FRAMES, r.frame, v -> { frame[0] = v; tmp.frame = v; av.setRelation(tmp); }));

        ScrollView sv = new ScrollView(this);
        sv.addView(c);
        new AlertDialog.Builder(this).setTitle(r.label()).setView(sv)
                .setPositiveButton(com.r3.common.Loc.t("Save"), (d, w) -> { Relations.save(this, r.key, color[0], effect[0], frame[0]); build(); })
                .setNeutralButton(com.r3.common.Loc.t("Reset"), (d, w) -> { Relations.reset(this, r.key); build(); })
                .setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
    }

    private LinearLayout.LayoutParams lpTop() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2);
        l.topMargin = dp(14);
        l.bottomMargin = dp(6);
        return l;
    }

    @Override protected void onPause() { Tour.detach(this); super.onPause(); }
}
