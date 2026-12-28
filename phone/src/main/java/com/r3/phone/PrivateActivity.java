package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.List;

/**
 * The numbers that are kept out of every list, behind a four-digit secret.
 *
 * <p>The screen asks for the secret before it draws anything. Setting one for the first time is the
 * same dialog. «اقفل دلوقتي» locks the lists again on the way out, which is the point of the whole
 * screen.</p>
 */
public class PrivateActivity extends Activity {

    private LinearLayout list;
    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        if (!Private.hasPin(this)) { askNewPin(); return; }
        if (!Private.unlocked(this)) { askPin(); return; }
        frame();
    }

    /** First time: choose the secret. Nothing is stored until it is typed twice the same. */
    private void askNewPin() {
        final EditText f = Loc.edit(this);
        f.setHint(Loc.t("Four digits"));
        f.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        f.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle(Loc.t("Set a secret for private contacts"))
                .setMessage(Loc.t("Four digits. You will type them to see these numbers."))
                .setView(f)
                .setPositiveButton(Loc.t("Save"), (d, w) -> {
                    String pin = f.getText().toString().trim();
                    if (pin.length() < 4) {
                        Toast.makeText(this, Loc.t("Four digits at least"), Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    Private.setPin(this, pin);
                    Private.unlock(this);
                    frame();
                })
                .setNegativeButton(Loc.t("Close"), (d, w) -> finish())
                .setCancelable(false)
                .show();
    }

    private void askPin() {
        final EditText f = Loc.edit(this);
        f.setHint(Loc.t("The secret"));
        f.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        f.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle(Loc.t("Private contacts"))
                .setView(f)
                .setPositiveButton(Loc.t("Open"), (d, w) -> {
                    if (Private.check(this, f.getText().toString())) { Private.unlock(this); frame(); }
                    else { Toast.makeText(this, Loc.t("Wrong secret"), Toast.LENGTH_SHORT).show(); finish(); }
                })
                .setNegativeButton(Loc.t("Close"), (d, w) -> finish())
                .setCancelable(false)
                .show();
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
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> { Private.lock(this); finish(); });
        head.addView(back);
        TextView title = G.tv(this, Loc.t("Private contacts"), 20, G.fg(this, 0xFF000000));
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
                Loc.t("These numbers stay out of the log, the contacts and the search. They still ring, and their name still shows when they call."),
                12, G.fg(this, 0x99000000));
        hint.setPadding(dp(4), dp(4), dp(4), dp(12));
        box.addView(hint);

        LinearLayout add = T.group(this);
        TextView lbl = G.tv(this, Loc.t("Number to hide"), 12, G.fg(this, 0x8A000000));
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
        field.setTextColor(0xFF1C1C1E);
        field.setHintTextColor(0x8A1C1C1E);
        field.setBackground(G.round(this, 14, 0x0F000000));
        line.addView(field, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView btn = G.tv(this, Loc.t("Hide"), 14, 0xFFFFFFFF);
        btn.setTypeface(Loc.bold());
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(16), dp(12), dp(16), dp(12));
        btn.setBackground(G.round(this, 18, T.accent(this)));
        btn.setOnClickListener(v -> {
            String n = field.getText().toString().trim();
            if (n.isEmpty()) return;
            Private.add(this, n);
            field.setText("");
            fill();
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

        LinearLayout tools = T.group(this);
        T.add(this, tools, T.row(this, R.drawable.ic_close, 0xFF8E8E93, Loc.t("Lock now"), "",
                () -> { Private.lock(this); finish(); }));
        T.add(this, tools, T.row(this, R.drawable.ic_person_add, T.accent(this), Loc.t("Change the secret"), "", this::askNewPin));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
        tl.topMargin = dp(14);
        box.addView(tools, tl);
    }

    private void fill() {
        list.removeAllViews();
        List<String> all = Private.all(this);
        if (all.isEmpty()) {
            TextView none = G.tv(this, Loc.t("No private numbers yet"), 14, G.fg(this, 0x99000000));
            none.setPadding(dp(4), dp(16), dp(4), dp(16));
            list.addView(none);
            return;
        }
        LinearLayout card = T.group(this);
        for (String n : all) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(10), dp(10), dp(10));
            ContactsCache.C c = ContactsCache.find(n);
            String name = c == null || c.name == null ? "" : c.name;
            // The name only: the number under it is what the list is hiding from everyone else.
            TextView who = G.tv(this, name.isEmpty() ? n : name, 16, G.fg(this, 0xFF000000));
            who.setTypeface(Loc.bold());
            who.setSingleLine(true);
            row.addView(who, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(T.badge(this, R.drawable.ic_call, 40, 19, G.round(this, 20, 0x1A30D158), 0xFF1F9E4B));
            ((View) row.getChildAt(row.getChildCount() - 1)).setOnClickListener(v -> Dial.call(this, n));
            FrameLayout msg = T.badge(this, R.drawable.ic_sms, 40, 19, G.round(this, 20, 0x1A0A84FF), 0xFF0A6FD8);
            msg.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("smsto:" + Blocked.digits(n)))));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(40), dp(40));
            mp.leftMargin = dp(8);
            row.addView(msg, mp);
            // Off the list: a long press, so the row keeps only the two things he asked for.
            row.setOnLongClickListener(v -> {
                Private.remove(this, n);
                Toast.makeText(this, Loc.t("Off the private list"), Toast.LENGTH_SHORT).show();
                fill();
                return true;
            });
            T.add(this, card, row);
        }
        list.addView(card);
        TextView add = G.tv(this, Loc.t("+ Add a number"), 15, T.accent(this));
        add.setTypeface(Loc.bold());
        add.setGravity(Gravity.CENTER);
        add.setPadding(dp(10), dp(16), dp(10), dp(16));
        add.setOnClickListener(v -> askNumber());
        list.addView(add);
    }

    /** A number typed by hand: the list is his, and not every private number is a saved contact. */
    private void askNumber() {
        final EditText f = Loc.edit(this);
        f.setHint(Loc.t("The number"));
        f.setInputType(InputType.TYPE_CLASS_PHONE);
        f.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle(Loc.t("Add a private number"))
                .setMessage(Loc.t("Its calls will show as Private Number, and only you will see the name."))
                .setView(f)
                .setPositiveButton(Loc.t("Save"), (d, w) -> {
                    String typed = f.getText().toString().trim();
                    if (Blocked.digits(typed).length() < 6) {
                        Toast.makeText(this, Loc.t("That is not a number"), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Private.add(this, typed);
                    fill();
                })
                .setNegativeButton(Loc.t("Close"), null)
                .show();
    }
}
