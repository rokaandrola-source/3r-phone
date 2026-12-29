package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.List;

/** The numbers blocked by hand: see them, add one, remove one. */
public class BlockedActivity extends Activity {

    private LinearLayout list;

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        Frame(b);
    }

    private void Frame(Bundle b) {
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
        TextView title = G.tv(this, Loc.t("Blocked numbers"), 20, G.pageInk(this, 0xFFF2F4F8));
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

        TextView hint = G.tv(this, Loc.t("A blocked number does not ring. This needs the call-screening switch in Settings."), 12, G.pageInk(this, 0x99F2F4F8));
        hint.setPadding(dp(4), dp(4), dp(4), dp(12));
        box.addView(hint);

        // add one by hand: a label over the field so the card always says what it wants,
        // then the field and the button on one line.
        LinearLayout add = T.group(this);
        TextView lbl = G.tv(this, Loc.t("Number to block"), 12, G.pageInk(this, 0x8AF2F4F8));
        lbl.setPadding(dp(16), dp(12), dp(16), dp(2));
        add.addView(lbl);
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(dp(10), 0, dp(10), dp(10));
        EditText field = Loc.edit(this);
        field.setHint("01xxxxxxxxx");
        field.setInputType(InputType.TYPE_CLASS_PHONE);
        field.setSingleLine(true);
        field.setPadding(dp(14), dp(12), dp(14), dp(12));
        field.setTextSize(15);
        field.setTextColor(G.pageInk(this, 0xFFF2F4F8));
        field.setHintTextColor(G.pageInk(this, 0x8AF2F4F8));
        field.setBackground(G.round(this, 14, 0x0F000000));
        line.addView(field, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView btn = G.tv(this, Loc.t("Block"), 14, 0xFFFFFFFF);
        btn.setTypeface(Loc.bold());
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(16), dp(12), dp(16), dp(12));
        btn.setBackground(G.round(this, 18, T.accent(this)));
        btn.setOnClickListener(v -> {
            String n = field.getText().toString().trim();
            if (n.isEmpty()) return;
            Blocked.block(this, n);
            field.setText("");
            fill();
            Toast.makeText(this, Loc.t("Blocked"), Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.leftMargin = dp(8);
        line.addView(btn, bl);
        add.addView(line);
        box.addView(add);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        ll.topMargin = dp(14);
        box.addView(list, ll);
        fill();
    }

    private void fill() {
        list.removeAllViews();
        List<String> all = Blocked.all(this);
        if (all.isEmpty()) {
            TextView none = G.tv(this, Loc.t("No blocked numbers yet"), 14, G.pageInk(this, 0x99F2F4F8));
            none.setPadding(dp(4), dp(16), dp(4), dp(16));
            list.addView(none);
            return;
        }
        LinearLayout card = T.group(this);
        for (String n : all) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(10), dp(12));
            TextView num = G.tv(this, n, 15, G.pageInk(this, 0xFFF2F4F8));
            row.addView(num, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView un = G.tv(this, Loc.t("Unblock"), 13, T.accent(this));
            un.setTypeface(Loc.bold());
            un.setPadding(dp(12), dp(8), dp(12), dp(8));
            un.setOnClickListener(v -> { Blocked.unblock(this, n); fill(); });
            row.addView(un);
            T.add(this, card, row);
        }
        list.addView(card);
    }
}
