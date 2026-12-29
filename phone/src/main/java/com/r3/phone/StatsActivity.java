package com.r3.phone;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Who the phone talks to most, and how busy each of the last seven days was. */
public class StatsActivity extends Activity {

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        frame();
    }

    private void frame() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(T.opaquePage(this));
        G.insets(root, root);
        setContentView(root);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(8));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = G.tv(this, Loc.t("Call statistics"), 20, G.pageInk(this, 0xFFF2F4F8));
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        root.addView(head);

        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), 0, dp(16), dp(28));
        sv.addView(box);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        List<Stats.Day> week = Stats.week(this);
        long weekSeconds = Stats.totalSeconds(week);

        // The headline: the whole week in one line, then the days under it.
        LinearLayout hero = T.group(this);
        LinearLayout pad = new LinearLayout(this);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setPadding(dp(18), dp(16), dp(18), dp(16));
        TextView big = G.tv(this, Stats.length(weekSeconds), 30, G.pageInk(this, 0xFFF2F4F8));
        big.setTypeface(Loc.bold());
        pad.addView(big);
        TextView sub = G.tv(this, Loc.t("Talk time in the last seven days"), 13, G.pageInk(this, 0x99F2F4F8));
        pad.addView(sub);
        hero.addView(pad);
        box.addView(hero);

        box.addView(sec(Loc.t("The last seven days")));
        LinearLayout days = T.group(this);
        long max = 1;
        for (Stats.Day d : week) max = Math.max(max, d.seconds);
        SimpleDateFormat name = new SimpleDateFormat("EEEE", com.r3.common.Loc.isAr() ? new java.util.Locale("ar", "EG") : java.util.Locale.US);
        for (Stats.Day d : week) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(10), dp(14), dp(10));
            TextView day = G.tv(this, name.format(new Date(d.start)), 14, G.pageInk(this, 0xFFF2F4F8));
            row.addView(day, new LinearLayout.LayoutParams(dp(74), -2));
            LinearLayout barBox = new LinearLayout(this);
            barBox.setGravity(Gravity.CENTER_VERTICAL);
            barBox.setBackground(G.round(this, 5, 0x14000000));
            barBox.setPadding(dp(1), dp(1), dp(1), dp(1));
            View bar = new View(this);
            bar.setBackground(G.round(this, 6, T.accent(this)));
            float frac = d.seconds / (float) max;
            barBox.addView(bar, new LinearLayout.LayoutParams(0, dp(8), Math.max(0.001f, frac)));
            View rest = new View(this);
            barBox.addView(rest, new LinearLayout.LayoutParams(0, dp(8), Math.max(0.001f, 1f - frac)));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f);
            bl.leftMargin = dp(6);
            bl.rightMargin = dp(6);
            row.addView(barBox, bl);
            TextView len = G.tv(this, d.seconds == 0 ? Loc.t("No calls") : Stats.length(d.seconds), 12, G.pageInk(this, 0x99F2F4F8));
            len.setPadding(dp(12), 0, 0, 0);
            row.addView(len);
            T.add(this, days, row);
        }
        box.addView(days);

        box.addView(sec(Loc.t("The people you talk to most")));
        LinearLayout people = T.group(this);
        List<Stats.Person> top = Stats.top(this, 10);
        if (top.isEmpty()) {
            TextView none = G.tv(this, Loc.t("No calls yet"), 14, G.pageInk(this, 0x99F2F4F8));
            none.setPadding(dp(16), dp(14), dp(16), dp(14));
            people.addView(none);
        }
        for (Stats.Person p : top) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(10), dp(14), dp(10));
            String label = p.name == null || p.name.trim().isEmpty() ? p.number : p.name;
            TextView nm = G.tv(this, label, 15, G.pageInk(this, 0xFFF2F4F8));
            row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView meta = G.tv(this, p.calls + " " + Loc.t("calls") + "  ·  " + Stats.length(p.seconds), 12, G.pageInk(this, 0x99F2F4F8));
            row.addView(meta);
            T.add(this, people, row);
        }
        box.addView(people);
    }

    private TextView sec(String text) {
        TextView v = G.tv(this, text, 12, G.pageInk(this, 0x99F2F4F8));
        v.setPadding(dp(8), dp(18), 0, dp(6));
        return v;
    }
}
