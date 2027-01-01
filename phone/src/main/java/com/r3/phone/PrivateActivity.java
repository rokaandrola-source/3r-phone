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

        // The gate is drawn on both the light page and the near-black one: a fill or a line that is
        // faint black reads on one and disappears on the other, so each follows the page.
        final boolean lightPage = G.inkPage(this);
        final int fill = lightPage ? 0x14000000 : 0x1FFFFFFF;
        FrameLayout disc = new FrameLayout(this);
        disc.setBackground(G.round(this, 38, fill));
        disc.addView(T.icon(this, R.drawable.ic_shield, 34, T.accent(this)),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        col.addView(disc, new LinearLayout.LayoutParams(dp(76), dp(76)));

        TextView title = G.tv(this, Loc.t("Private"), 24, G.fg(this, 0xFFFFFFFF));
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = dp(14);
        col.addView(title, tp);

        TextView sub = G.tv(this, first
                ? Loc.t("Choose 4 to 6 digits. You will type them to open the list.")
                : Loc.t("A locked list. Enter the password to open it."), 13, G.fg(this, 0xB3FFFFFF));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(dp(24), dp(6), dp(24), 0);
        col.addView(sub);

        final EditText field = Loc.edit(this);
        field.setHint(first ? Loc.t("The password") : Loc.t("The password"));
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        field.setSingleLine(true);
        field.setGravity(Gravity.CENTER);
        field.setTextSize(20);
        // The hint has to be readable on the field it sits in: the theme's own hint is white, and the
        // field is a light grey box on the light looks.
        field.setTextColor(G.pageInk(this, 0xFFFFFFFF));
        field.setHintTextColor(G.pageInk(this, 0x99FFFFFF));
        field.setBackground(G.round(this, 16, fill));
        field.setPadding(dp(18), 0, dp(18), 0);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, dp(58));
        fp.topMargin = dp(26);
        fp.leftMargin = dp(22);
        fp.rightMargin = dp(22);
        col.addView(field, fp);

        TextView open = G.tv(this, first ? Loc.t("Save") : Loc.t("Open"), 17, T.onAccent(this));
        open.setTextColor(T.onAccent(this));
        open.setTypeface(Loc.bold());
        open.setGravity(Gravity.CENTER);
        open.setBackground(T.accentBg(this, 18));   // the app's own accent, never the iOS blue
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, dp(54));
        op.topMargin = dp(14);
        op.leftMargin = dp(22);
        op.rightMargin = dp(22);
        col.addView(open, op);

        final TextView note = G.tv(this, Loc.t("Locks itself after two minutes without use"), 11, G.fg(this, 0xB3FFFFFF));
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
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> { Private.lock(this); finish(); });
        head.addView(back);
        TextView title = G.tv(this, Loc.t("Private contacts"), 20, G.pageInk(this, 0xFFF2F4F8));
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
                Loc.t("These numbers show in the log with no name and no number."),
                12, G.pageInk(this, 0x99F2F4F8));
        hint.setPadding(dp(4), dp(4), dp(4), dp(12));
        box.addView(hint);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        ll.topMargin = dp(14);
        box.addView(list, ll);
        fill();

        LinearLayout tools = T.group(this);
        T.add(this, tools, T.row(this, R.drawable.ic_lock, 0xFF8E8E93, Loc.t("Lock now"), "",
                () -> { Private.lock(this); finish(); }));
        T.add(this, tools, T.row(this, R.drawable.ic_key, T.accent(this), Loc.t("Change the secret"), "", this::askNewPin));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
        tl.topMargin = dp(14);
        box.addView(tools, tl);
    }

    private void fill() {
        list.removeAllViews();
        List<String> all = Private.all(this);
        if (all.isEmpty()) {
            TextView none = G.tv(this, Loc.t("No private numbers yet"), 14, G.pageInk(this, 0x99F2F4F8));
            none.setPadding(dp(4), dp(16), dp(4), dp(16));
            list.addView(none);
            addRow();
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
            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            names.setGravity(Gravity.START);
            TextView who = G.tv(this, name.isEmpty() ? com.r3.common.Numbers.show(n) : name, 16, G.pageInk(this, 0xFFF2F4F8));
            who.setTypeface(Loc.bold());
            who.setSingleLine(true);
            who.setGravity(Gravity.START);
            names.addView(who, new LinearLayout.LayoutParams(-2, -2));
            boolean hid = Private.MODE_HIDDEN.equals(Private.mode(this, n));
            // The chip speaks the screen's language; the log's own label stays Latin, which is what
            // the description line explains.
            String chip = hid ? Loc.t("Hidden completely")
                    : (Loc.isAr() ? "رقم خاص" : Loc.t("Private Number"));
            TextView mode = G.tv(this, chip, 11, T.accent(this));
            mode.setTypeface(Loc.bold());
            mode.setPadding(dp(9), dp(3), dp(9), dp(3));
            mode.setBackground(G.round(this, 11, (T.accent(this) & 0x00FFFFFF) | 0x1F000000));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.topMargin = dp(4);
            names.addView(mode, cp);
            LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1f);
            wp.leftMargin = dp(12);
            row.addView(names, wp);
            row.addView(T.badge(this, R.drawable.ic_call, 40, 19, G.round(this, 20, 0x1A30D158), 0xFF1F9E4B));
            ((View) row.getChildAt(row.getChildCount() - 1)).setOnClickListener(v -> Dial.call(this, n));
            int acc = T.accent(this);
            FrameLayout msg = T.badge(this, R.drawable.ic_sms, 40, 19,
                    G.round(this, 20, (acc & 0x00FFFFFF) | 0x1A000000), acc);
            msg.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("smsto:" + Blocked.digits(n)))));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(40), dp(40));
            mp.leftMargin = dp(8);
            row.addView(msg, mp);
            row.setOnClickListener(v -> numberMenu(n));
            // Off the list: a long press too, for whoever tries that first.
            row.setOnLongClickListener(v -> {
                Private.remove(this, n);
                Toast.makeText(this, Loc.t("Off the private list"), Toast.LENGTH_SHORT).show();
                fill();
                return true;
            });
            T.add(this, card, row);
        }
        list.addView(card);
        addRow();
    }

    /** The way in to the list: a row of its own, above the lock row, on an empty list too. */
    private void addRow() {
        TextView add = G.tv(this, Loc.t("+ Add a number"), 15, T.accent(this));
        add.setTypeface(Loc.bold());
        add.setGravity(Gravity.CENTER);
        add.setPadding(dp(10), dp(18), dp(10), dp(18));
        add.setOnClickListener(v -> askNumber());
        list.addView(add);
    }

    /** What can be done with one number on the list, in one place. */
    private void numberMenu(final String n) {
        final boolean hidden = Private.MODE_HIDDEN.equals(Private.mode(this, n));
        String[] items = {
                Loc.t("Call"),
                Loc.t("Message"),
                hidden ? Loc.t("Show as Private Number") : Loc.t("Hide completely"),
                Loc.t("Remove from the list")};
        new AlertDialog.Builder(this)
                .setTitle(ContactsCache.find(n) != null && ContactsCache.find(n).name != null
                        ? ContactsCache.find(n).name : n)
                .setItems(items, (d, w) -> {
                    if (w == 0) Dial.call(this, n);
                    else if (w == 1) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("smsto:" + Blocked.digits(n))));
                    else if (w == 2) { Private.setMode(this, n, hidden ? Private.MODE_PRIVATE : Private.MODE_HIDDEN); fill(); }
                    else {
                        Private.remove(this, n);
                        Toast.makeText(this, Loc.t("Off the private list"), Toast.LENGTH_SHORT).show();
                        fill();
                    }
                })
                .show();
    }

    /**
     * Adding a number: pick one from the address book, or type it. Either way the row asks what the
     * log should do with it, so the mode is chosen when it is added and can be changed later.
     */
    private void askNumber() {
        final boolean[] hidden = {false};

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);

        final EditText f = Loc.edit(this);
        f.setHint(Loc.t("The number"));
        f.setInputType(InputType.TYPE_CLASS_PHONE);
        f.setSingleLine(true);
        box.addView(f, new LinearLayout.LayoutParams(-1, -2));

        TextView pick = G.tv(this, Loc.t("Pick from contacts"), 14, T.accent(this));
        pick.setTypeface(Loc.bold());
        pick.setPadding(0, dp(12), 0, dp(10));
        pick.setOnClickListener(v -> pickContact());
        box.addView(pick);

        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        final TextView asPrivate = modeChip(Loc.t("Private Number"), true);
        final TextView asHidden = modeChip(Loc.t("Hidden"), false);
        Runnable paint = () -> {
            styleMode(asPrivate, !hidden[0]);
            styleMode(asHidden, hidden[0]);
        };
        asPrivate.setOnClickListener(v -> { hidden[0] = false; paint.run(); });
        asHidden.setOnClickListener(v -> { hidden[0] = true; paint.run(); });
        LinearLayout.LayoutParams m1 = new LinearLayout.LayoutParams(0, -2, 1f);
        LinearLayout.LayoutParams m2 = new LinearLayout.LayoutParams(0, -2, 1f);
        m2.leftMargin = dp(8);
        modes.addView(asPrivate, m1);
        modes.addView(asHidden, m2);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = dp(4);
        box.addView(modes, mp);
        paint.run();

        new AlertDialog.Builder(this)
                .setTitle(Loc.t("Add a private number"))
                .setView(box)
                .setPositiveButton(Loc.t("Save"), (d, w) -> {
                    String typed = f.getText().toString().trim();
                    if (Blocked.digits(typed).length() < 6) {
                        Toast.makeText(this, Loc.t("That is not a number"), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Private.add(this, typed, hidden[0] ? Private.MODE_HIDDEN : Private.MODE_PRIVATE);
                    fill();
                })
                .setNegativeButton(Loc.t("Close"), null)
                .show();
    }

    private TextView modeChip(String label, boolean selected) {
        TextView t = G.tv(this, label, 13, G.fg(this, 0xFFFFFFFF));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(10), dp(8), dp(10));
        t.setTag(selected);
        return t;
    }

    private void styleMode(TextView t, boolean selected) {
        t.setTextColor(selected ? 0xFFFFFFFF : G.fg(this, 0xFF1C1C1E));
        t.setBackground(selected ? G.round(this, 14, T.accent(this)) : G.round(this, 14, 0x14000000));
        t.setTypeface(selected ? Loc.bold() : Loc.regular());
    }

    /** The address book, for a number that is already saved: no typing and no typos. */
    private void pickContact() {
        Intent i = new Intent(Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        i.setType(android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE);
        try { startActivityForResult(i, PICK_NUMBER); }
        catch (Exception e) { Toast.makeText(this, Loc.t("That is not a number"), Toast.LENGTH_SHORT).show(); }
    }

    private static final int PICK_NUMBER = 4701;

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK_NUMBER || res != RESULT_OK || data == null || data.getData() == null) return;
        String number = "";
        android.database.Cursor cur = null;
        try {
            cur = getContentResolver().query(data.getData(),
                    new String[]{android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
            if (cur != null && cur.moveToFirst()) number = cur.getString(0);
        } catch (Exception ignored) {
        } finally { if (cur != null) try { cur.close(); } catch (Exception ignored) {} }
        if (Blocked.digits(number).length() < 6) {
            Toast.makeText(this, Loc.t("That is not a number"), Toast.LENGTH_SHORT).show();
            return;
        }
        Private.add(this, number);
        fill();
    }
}
