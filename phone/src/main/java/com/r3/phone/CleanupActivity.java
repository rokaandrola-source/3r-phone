package com.r3.phone;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.os.Bundle;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds the mess in the address book: the same number saved more than once, contacts with no name,
 * and contacts with no number at all. Nothing is deleted until the person ticks it and confirms.
 */
public class CleanupActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    private static final class Row {
        long id;
        String name, number;
    }

    private LinearLayout box;
    private TextView action;
    private final List<List<Row>> groups = new ArrayList<>();   // duplicate numbers
    private final List<Row> nameless = new ArrayList<>();
    private final Set<Long> chosen = new LinkedHashSet<>();
    private int noNumber = -1;
    private boolean busy;
    private int dp(float v) { return G.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(6));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, Loc.t("Contact cleanup"), 20, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(6), dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        action = G.tv(this, Loc.t("Delete selected"), 15, 0xFFFFFFFF);
        action.setTypeface(Loc.bold());
        action.setGravity(Gravity.CENTER);
        action.setPadding(dp(16), dp(14), dp(16), dp(14));
        action.setBackground(T.accentBg(this, 0));
        action.setOnClickListener(v -> confirm());
        col.addView(action, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        load();
    }

    private void load() {
        if (busy) return;
        busy = true;
        box.removeAllViews();
        box.addView(G.tv(this, Loc.t("Reading the address book\u2026"), 14, 0x991B1B1B));
        new Thread(() -> {
            final List<List<Row>> dup = new ArrayList<>();
            final List<Row> noname = new ArrayList<>();
            int empty = 0;
            try {
                ContentResolver cr = getContentResolver();
                Map<String, List<Row>> byKey = new LinkedHashMap<>();
                Cursor c = cr.query(Phone.CONTENT_URI,
                        new String[]{Phone.CONTACT_ID, Phone.DISPLAY_NAME, Phone.NUMBER},
                        null, null, Phone.DISPLAY_NAME + " ASC");
                if (c != null) {
                    while (c.moveToNext()) {
                        Row r = new Row();
                        r.id = c.getLong(0);
                        r.name = c.getString(1) == null ? "" : c.getString(1).trim();
                        r.number = c.getString(2) == null ? "" : c.getString(2).trim();
                        if (r.number.isEmpty()) continue;
                        String key = G.key(r.number);
                        if (key.length() < 7) continue;
                        List<Row> list = byKey.get(key);
                        if (list == null) { list = new ArrayList<>(); byKey.put(key, list); }
                        boolean seen = false;
                        for (Row o : list) if (o.id == r.id) seen = true;   // two numbers, one contact
                        if (!seen) list.add(r);
                        boolean noName = r.name.isEmpty() || r.name.replaceAll("[^0-9]", "").equals(r.number.replaceAll("[^0-9]", ""));
                        if (noName && !seen) noname.add(r);
                    }
                    c.close();
                }
                for (List<Row> list : byKey.values()) if (list.size() > 1) dup.add(list);
                Cursor e = cr.query(ContactsContract.Contacts.CONTENT_URI, new String[]{ContactsContract.Contacts._ID},
                        ContactsContract.Contacts.HAS_PHONE_NUMBER + "=0", null, null);
                if (e != null) { empty = e.getCount(); e.close(); }
            } catch (Exception ignored) {}
            final int noNumberCount = empty;
            runOnUiThread(() -> {
                busy = false;
                groups.clear();
                groups.addAll(dup);
                nameless.clear();
                nameless.addAll(noname);
                noNumber = noNumberCount;
                chosen.clear();
                build();
            });
        }).start();
    }

    private void build() {
        box.removeAllViews();
        if (groups.isEmpty() && nameless.isEmpty() && noNumber <= 0) {
            TextView ok = G.tv(this, Loc.t("The address book is clean"), 16, 0x991B1B1B);
            ok.setGravity(Gravity.CENTER);
            ok.setPadding(0, dp(40), 0, 0);
            box.addView(ok);
            action.setVisibility(View.GONE);
            return;
        }
        action.setVisibility(View.VISIBLE);

        if (!groups.isEmpty()) {
            box.addView(section(Loc.t("The same number saved more than once")));
            for (List<Row> g : groups) {
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(T.card(this, 16));
                card.setPadding(dp(12), dp(10), dp(12), dp(10));
                TextView num = G.tv(this, g.get(0).number, 13, 0x991B1B1B);
                num.setPadding(dp(4), 0, dp(4), dp(6));
                card.addView(num);
                boolean mixed = false;
                for (Row r : g) if (!r.name.equals(g.get(0).name)) mixed = true;
                if (mixed) {
                    TextView warn = G.tv(this, Loc.t("Different names on the same number, look before you delete"),
                            12, 0xFFFF9F0A);
                    warn.setPadding(dp(4), 0, dp(4), dp(6));
                    card.addView(warn);
                }
                for (Row r : g) card.addView(member(r, false));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = dp(10);
                box.addView(card, lp);
            }
        }
        if (!nameless.isEmpty()) {
            box.addView(section(Loc.t("Contacts with no name")));
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(T.card(this, 16));
            card.setPadding(dp(12), dp(6), dp(12), dp(6));
            for (Row r : nameless) card.addView(member(r, false));
            box.addView(card);
        }
        if (noNumber > 0) {
            box.addView(section(Loc.t("Contacts with no number")));
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(T.card(this, 16));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            card.addView(G.tv(this, noNumber + " " + Loc.t("contacts saved with no number"),
                    14, 0x991B1B1B));
            TextView open = G.tv(this, Loc.t("Open the contacts app"), 14, T.accent(this));
            open.setTypeface(Loc.bold());
            open.setPadding(0, dp(8), 0, 0);
            open.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI));
                } catch (Exception ignored) {}
            });
            card.addView(open);
            box.addView(card);
        }
        updateAction();
    }

    private View member(final Row r, final boolean showNumber) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(8), dp(4), dp(8));

        final TextView tick = new TextView(this);
        tick.setGravity(Gravity.CENTER);
        final boolean[] on = {chosen.contains(r.id)};
        paint(tick, on[0]);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(26), dp(26));
        tp.leftMargin = dp(10);
        tp.rightMargin = dp(4);
        row.addView(tick, tp);

        TextView name = G.tv(this, r.name.isEmpty() ? r.number : r.name, 15, 0xFFFFFFFF);
        name.setPadding(dp(8), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        if (showNumber && !r.name.isEmpty()) {
            TextView num = G.tv(this, r.number, 12, 0x991B1B1B);
            num.setPadding(dp(8), 0, 0, 0);
            row.addView(num);
        }
        row.setOnClickListener(v -> {
            on[0] = !on[0];
            if (on[0]) chosen.add(r.id); else chosen.remove(r.id);
            paint(tick, on[0]);
            updateAction();
        });
        return row;
    }

    /** The tick: a quiet ring that fills with the accent and a check when the row is picked. */
    private void paint(TextView tick, boolean on) {
        tick.setText(on ? "\u2713" : "");
        tick.setTextSize(15);
        tick.setTypeface(Loc.bold());
        tick.setTextColor(0xFFFFFFFF);
        tick.setBackground(on ? G.round(this, 13, T.accent(this)) : ring());
    }

    private android.graphics.drawable.Drawable ring() {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        d.setColor(0x00000000);
        d.setStroke(dp(2), 0x331B1B1B);
        return d;
    }

    private void updateAction() {
        action.setText(chosen.isEmpty() ? Loc.t("Delete selected") : Loc.t("Delete selected") + " (" + chosen.size() + ")");
        action.setAlpha(chosen.isEmpty() ? 0.5f : 1f);
    }

    private void confirm() {
        if (chosen.isEmpty()) return;
        if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_CONTACTS}, 71);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(Loc.t("Delete these contacts?"))
                .setMessage(chosen.size() + " " + Loc.t("contacts will be removed from the phone"))
                .setNegativeButton(Loc.t("Cancel"), null)
                .setPositiveButton(Loc.t("Delete"), (d, w) -> delete())
                .show();
    }

    private void delete() {
        int done = 0;
        for (Long id : chosen) {
            try {
                done += getContentResolver().delete(ContactsContract.RawContacts.CONTENT_URI,
                        ContactsContract.RawContacts.CONTACT_ID + "=?", new String[]{String.valueOf(id)});
            } catch (Exception ignored) {}
        }
        chosen.clear();
        ContactsCache.load(this, null);
        load();
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
        super.onRequestPermissionsResult(rc, p, r);
        if (rc == 71 && r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) confirm();
    }

    private View section(String label) {
        View v = T.section(this, label);
        v.setPadding(dp(6), dp(16), dp(6), dp(8));
        return v;
    }
}
