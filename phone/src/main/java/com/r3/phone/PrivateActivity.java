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
    private void askNewPin() { gate(true); }

    private void askPin() { gate(false); }

    /**
     * The way in: a page of its own, not a dialog. A lock, the name of the list, one field and one
     * button, with the auto-lock said in plain words underneath.
     */
    private void gate(final boolean first) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setBackgroundColor(T.opaquePage(this));
        G.insets(col, col);
        setContentView(col);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(14), dp(12), dp(14), 0);
        View back = T.badge(this, R.drawable.ic_back, 44, 22, T.card(this, 22), G.fg(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        col.addView(top, new LinearLayout.LayoutParams(-1, -2));

        col.addView(space(0.9f));

        FrameLayout disc = new FrameLayout(this);
        disc.setBackground(G.round(this, 38, 0x14000000));
        disc.addView(T.icon(this, R.drawable.ic_shield, 34, T.accent(this)),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        col.addView(disc, new LinearLayout.LayoutParams(dp(76), dp(76)));

        TextView title = G.tv(this, Loc.t("Private"), 24, G.fg(this, 0xFF000000));
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = dp(14);
        col.addView(title, tp);

        TextView sub = G.tv(this, first
                ? Loc.t("Choose 4 to 6 digits. You will type them to open the list.")
                : Loc.t("A locked list. Enter the password to open it."), 13, G.fg(this, 0x99000000));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(dp(24), dp(6), dp(24), 0);
        col.addView(sub);

        final EditText field = Loc.edit(this);
        field.setHint(first ? Loc.t("The password") : Loc.t("The password"));
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        field.setSingleLine(true);
        field.setGravity(Gravity.CENTER);
        field.setTextSize(20);
        field.setBackground(G.round(this, 16, 0x14000000));
        field.setPadding(dp(18), 0, dp(18), 0);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, dp(58));
        fp.topMargin = dp(26);
        fp.leftMargin = dp(22);
        fp.rightMargin = dp(22);
        col.addView(field, fp);

        TextView open = G.tv(this, first ? Loc.t("Save") : Loc.t("Open"), 17, 0xFFFFFFFF);
        open.setTextColor(0xFFFFFFFF);
        open.setTypeface(Loc.bold());
        open.setGravity(Gravity.CENTER);
        open.setBackground(G.blue(this, 18));
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, dp(54));
        op.topMargin = dp(14);
        op.leftMargin = dp(22);
        op.rightMargin = dp(22);
        col.addView(open, op);

        final TextView note = G.tv(this, Loc.t("Locks itself after two minutes without use"), 11, G.fg(this, 0x80000000));
        note.setGravity(Gravity.CENTER);
        note.setPadding(dp(24), dp(12), dp(24), 0);
        col.addView(note);

        col.addView(space(1.2f));

        Runnable submit = () -> {
            String typed = field.getText().toString().trim();
            if (first) {
                if (!Private.usable(typed)) {
                    note.setText(Loc.t("4 to 6 digits"));
                    note.setTextColor(0xFFD93025);
                    return;
                }
                Private.setPin(this, typed);
                Private.unlock(this);
                frame();
                return;
            }
            if (Private.check(this, typed)) { Private.unlock(this); frame(); }
            else {
                field.setText("");
                note.setText(Loc.t("Wrong password"));
                note.setTextColor(0xFFD93025);
            }
        };
        open.setOnClickListener(v -> submit.run());
        field.setOnEditorActionListener((v, action, e) -> { submit.run(); return true; });
        field.requestFocus();
    }

    private View space(float weight) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, 0, weight));
        return v;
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
                Loc.t("These numbers show in the log with no name and no number, and only you see the real name."),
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
            AvatarView av = new AvatarView(this, dp(44));
            av.bind(name, null, n);
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(44), dp(44));
            ap.leftMargin = dp(4);
            row.addView(av, ap);
            TextView who = G.tv(this, name.isEmpty() ? n : name, 16, G.fg(this, 0xFF000000));
            who.setTypeface(Loc.bold());
            who.setSingleLine(true);
            LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1f);
            wp.leftMargin = dp(12);
            row.addView(who, wp);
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
