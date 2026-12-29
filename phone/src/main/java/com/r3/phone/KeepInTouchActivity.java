package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.List;

/** «كلم فلان»: the people the app should remind about, and how often. */
public class KeepInTouchActivity extends Activity {

    private static final int PICK = 61;

    private LinearLayout list;
    private String pendingNumber, pendingName;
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
        TextView title = G.tv(this, Loc.t("Keep in touch"), 20, G.pageInk(this, 0xFFF2F4F8));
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

        TextView hint = G.tv(this,
                Loc.t("Pick a person and how often. When the gap gets longer, a notification reminds you, and its button calls them."),
                12, G.pageInk(this, 0x99F2F4F8));
        hint.setPadding(dp(4), dp(4), dp(4), dp(12));
        box.addView(hint);

        LinearLayout add = T.group(this);
        T.add(this, add, T.row(this, R.drawable.ic_person_add, T.accent(this), Loc.t("Add a person"), "",
                () -> startActivityForResult(new Intent(Intent.ACTION_PICK,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI), PICK)));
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
        List<String> all = KeepInTouch.numbers(this);
        if (all.isEmpty()) {
            TextView none = G.tv(this, Loc.t("Nobody yet"), 14, G.pageInk(this, 0x99F2F4F8));
            none.setPadding(dp(4), dp(16), dp(4), dp(16));
            list.addView(none);
            return;
        }
        LinearLayout card = T.group(this);
        for (final String number : all) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(10), dp(12));
            String name = KeepInTouch.name(this, number);
            TextView nm = G.tv(this, (name.isEmpty() ? number : name + "\n" + number), 15, G.pageInk(this, 0xFFF2F4F8));
            row.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView every = G.tv(this, KeepInTouch.intervalText(this, KeepInTouch.days(this, number)), 12, T.accent(this));
            every.setTypeface(Loc.bold());
            every.setPadding(dp(8), dp(8), dp(8), dp(8));
            every.setOnClickListener(v -> pickInterval(number, name));
            row.addView(every);
            TextView off = G.tv(this, Loc.t("Remove"), 12, G.pageInk(this, 0x99F2F4F8));
            off.setPadding(dp(8), dp(8), dp(8), dp(8));
            off.setOnClickListener(v -> { KeepInTouch.remove(this, number); fill(); });
            row.addView(off);
            T.add(this, card, row);
        }
        list.addView(card);
    }

    private void pickInterval(final String number, final String name) {
        final int[] days = KeepInTouch.DAYS;
        String[] labels = new String[days.length];
        for (int i = 0; i < days.length; i++) labels[i] = KeepInTouch.intervalText(this, days[i]);
        new AlertDialog.Builder(this)
                .setTitle(name == null || name.isEmpty() ? number : name)
                .setItems(labels, (d, w) -> {
                    KeepInTouch.set(this, number, name, days[w]);
                    fill();
                })
                .setNegativeButton(Loc.t("Close"), null)
                .show();
    }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc != PICK || res != RESULT_OK || d == null || d.getData() == null) return;
        Cursor c = null;
        try {
            c = getContentResolver().query(d.getData(),
                    new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                pendingNumber = c.getString(0);
                pendingName = c.getString(1) == null ? "" : c.getString(1);
                pickInterval(pendingNumber, pendingName);
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
    }
}
