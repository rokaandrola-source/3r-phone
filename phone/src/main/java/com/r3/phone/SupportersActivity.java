package com.r3.phone;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Supporters;

import java.util.ArrayList;
import java.util.List;

/** أفضل الداعمين: the top supporters, then the ways to support. Design preview screen. */
public class SupportersActivity extends Activity {

    /** Test hook: when set, the list renders these instead of the backend's. */
    static List<Supporters.Entry> PREVIEW = null;

    private int dp(float v) { return G.dp(this, v); }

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
        TextView title = G.tv(this, "أفضل الداعمين", 20, 0xFFFFFFFF);
        title.setTypeface(com.r3.common.Loc.bold());
        title.setGravity(Gravity.CENTER);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));

        TextView sub = G.tv(this, "الناس اللي ساعدت التطبيق يكمل", 13, 0x99000000);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(6), 0, dp(2));
        box.addView(sub);

        box.addView(T.section(this, "أفضل الداعمين"));
        List<Supporters.Entry> list = PREVIEW != null ? PREVIEW : new ArrayList<>();
        if (list.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setBackground(T.card(this, 22));
            empty.setPadding(dp(20), dp(30), dp(20), dp(30));
            empty.addView(T.badge(this, R.drawable.ic_star, 64, 30, G.round(this, 32, 0x1A7EA69B), T.accent(this)));
            TextView t1 = G.tv(this, "لسه محدش دعم التطبيق", 16, 0xFFFFFFFF);
            t1.setTypeface(com.r3.common.Loc.bold());
            t1.setGravity(Gravity.CENTER);
            t1.setPadding(0, dp(14), 0, dp(4));
            empty.addView(t1);
            TextView t2 = G.tv(this, "أول اسم هنا هيبقى أول واحد ساند المشروع", 13, 0x99000000);
            t2.setGravity(Gravity.CENTER);
            empty.addView(t2);
            box.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        } else {
            LinearLayout g = T.group(this);
            for (int i = 0; i < list.size(); i++) {
                Supporters.Entry e = list.get(i);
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
                    TextView amt = G.tv(this, e.amount + " ج.م", 13, T.accent(this));
                    amt.setBackground(G.round(this, 12, 0x1A7EA69B));
                    amt.setPadding(dp(10), dp(4), dp(10), dp(4));
                    row.addView(amt);
                }
                T.add(this, g, row);
            }
            box.addView(g);
        }

        box.addView(T.section(this, "لو عايز تدعمني"));
        LinearLayout pay = T.group(this);
        T.add(this, pay, payRow(true, "Vodafone Cash", "0102 579 6968"));
        T.add(this, pay, payRow(false, "InstaPay", "0102 579 6968"));
        box.addView(pay);

        TextView hint = G.tv(this, "الرقم واحد للاتنين — دوس نسخ وهتلاقيه في الكليب-بورد", 11, 0x99000000);
        hint.setPadding(dp(6), dp(8), dp(6), 0);
        box.addView(hint);

        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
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
        TextView num = G.tv(this, number, 13, 0x99000000);
        num.setPadding(0, dp(2), 0, 0);
        col.addView(num);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView copy = G.tv(this, "نسخ", 13, 0xFFFFFFFF);
        copy.setBackground(G.round(this, 12, T.accent(this)));
        copy.setPadding(dp(12), dp(6), dp(12), dp(6));
        copy.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("number", number.replace(" ", "")));
            android.widget.Toast.makeText(this, "تم النسخ", android.widget.Toast.LENGTH_SHORT).show();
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

    /** InstaPay: no symbol asset exists, so the row carries their wordmark, not a stand-in glyph. */
    private View instapayMark() {
        TextView t = G.tv(this, "instaPay", 9, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setBackground(G.round(this, 8, 0xFF6C2BD9));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(26)));
        return t;
    }
}
