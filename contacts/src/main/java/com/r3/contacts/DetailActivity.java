package com.r3.contacts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.BlockedNumberContract;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Email;
import android.provider.ContactsContract.CommonDataKinds.Note;
import android.provider.ContactsContract.CommonDataKinds.Organization;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.List;

/** One contact in full: numbers, emails, company, note, and everything you can do with it. */
public class DetailActivity extends Activity {

    private long id;
    private String lookup = "", name = "", photo, company = "", title = "", note = "";
    private boolean starred;
    private final List<String[]> numbers = new ArrayList<>();
    private final List<String> emails = new ArrayList<>();
    private LinearLayout box;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Loc.wrap(base)); }
    private int dp(float v) { return G.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        id = getIntent().getLongExtra("id", -1);
        lookup = getIntent().getStringExtra("lookup");
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(40));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, sv);
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        numbers.clear();
        emails.clear();
        Cursor c = null;
        try {
            c = getContentResolver().query(ContactsContract.Contacts.CONTENT_URI,
                    new String[]{ContactsContract.Contacts.DISPLAY_NAME_PRIMARY, ContactsContract.Contacts.PHOTO_URI,
                            ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.STARRED},
                    ContactsContract.Contacts._ID + "=?", new String[]{String.valueOf(id)}, null);
            if (c != null && c.moveToFirst()) {
                name = nz(c.getString(0));
                photo = c.getString(1);
                lookup = nz(c.getString(2));
                starred = c.getInt(3) == 1;
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
        try {
            c = getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                    new String[]{ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA1, ContactsContract.Data.DATA2,
                            ContactsContract.Data.DATA4},
                    ContactsContract.Data.CONTACT_ID + "=?", new String[]{String.valueOf(id)}, null);
            while (c != null && c.moveToNext()) {
                String m = c.getString(0);
                if (Phone.CONTENT_ITEM_TYPE.equals(m) && c.getString(1) != null)
                    numbers.add(new String[]{c.getString(1), nz(String.valueOf(Phone.getTypeLabel(getResources(), c.getInt(2), ""))) });
                else if (Email.CONTENT_ITEM_TYPE.equals(m) && c.getString(1) != null) emails.add(c.getString(1));
                else if (Organization.CONTENT_ITEM_TYPE.equals(m)) { company = nz(c.getString(1)); title = nz(c.getString(3)); }
                else if (Note.CONTENT_ITEM_TYPE.equals(m)) note = nz(c.getString(1));
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
        build();
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private void build() {
        box.removeAllViews();

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        View edit = T.badge(this, R.drawable.ic_edit, 44, 22, T.card(this, 22), 0xFFFFFFFF);
        edit.setOnClickListener(v -> startActivity(new Intent(this, EditActivity.class).putExtra("id", id)));
        top.addView(edit);
        box.addView(top, new LinearLayout.LayoutParams(-1, -2));

        AvatarView av = new AvatarView(this, 110);
        av.bind(name, photo, numbers.isEmpty() ? "" : numbers.get(0)[0]);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(110), dp(110));
        al.gravity = Gravity.CENTER_HORIZONTAL;
        al.topMargin = dp(6);
        box.addView(av, al);

        TextView nm = G.tv(this, name.isEmpty() ? com.r3.common.Loc.t("Unknown") : name, 26, 0xFFFFFFFF);
        nm.setTypeface(Loc.bold());
        nm.setGravity(Gravity.CENTER);
        nm.setPadding(0, dp(12), 0, 0);
        box.addView(nm, new LinearLayout.LayoutParams(-1, -2));
        String job = title.isEmpty() ? company : (company.isEmpty() ? title : title + com.r3.common.Loc.t("  \u2022  ") + company);
        if (!job.isEmpty()) {
            TextView j = G.tv(this, job, 14, 0xCCFFFFFF);
            j.setGravity(Gravity.CENTER);
            box.addView(j, new LinearLayout.LayoutParams(-1, -2));
        }

        LinearLayout acts = new LinearLayout(this);
        acts.setPadding(0, dp(18), 0, dp(6));
        String first = numbers.isEmpty() ? "" : numbers.get(0)[0];
        acts.addView(action(R.drawable.ic_call, com.r3.common.Loc.t("Call"), G.green(this, 28), () -> {
            if (!first.isEmpty()) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse(com.r3.common.Loc.t("tel:") + first)));
        }));
        acts.addView(action(R.drawable.ic_sms, com.r3.common.Loc.t("Message"), T.accentBg(this, 28), () -> {
            if (!first.isEmpty()) startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(com.r3.common.Loc.t("smsto:") + first)));
        }));
        acts.addView(action(starred ? R.drawable.ic_star : R.drawable.ic_star_border,
                starred ? com.r3.common.Loc.t("Remove from favorites") : com.r3.common.Loc.t("Set as favorite"), T.card(this, 28), this::toggleStar));
        acts.addView(action(R.drawable.ic_share, com.r3.common.Loc.t("Share"), T.card(this, 28), () -> {
            Intent i = new Intent(Intent.ACTION_SEND).setType(com.r3.common.Loc.t("text/plain"))
                    .putExtra(Intent.EXTRA_TEXT, name + (numbers.isEmpty() ? "" : com.r3.common.Loc.t("\n") + numbers.get(0)[0]));
            startActivity(Intent.createChooser(i, com.r3.common.Loc.t("Share contact")));
        }));
        box.addView(acts, new LinearLayout.LayoutParams(-1, -2));

        if (!numbers.isEmpty()) {
            box.addView(T.section(this, com.r3.common.Loc.t("Phone numbers")));
            LinearLayout g = T.group(this);
            for (String[] n : numbers) T.add(this, g, numberRow(n[0], n[1]));
            box.addView(g);
        }
        if (!emails.isEmpty()) {
            box.addView(T.section(this, com.r3.common.Loc.t("Email")));
            LinearLayout g = T.group(this);
            for (String e : emails) T.add(this, g, T.row(this, R.drawable.ic_mail, 0xFF0A84FF, e, "",
                    () -> startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(com.r3.common.Loc.t("mailto:") + e)))));
            box.addView(g);
        }
        if (!note.isEmpty()) {
            box.addView(T.section(this, com.r3.common.Loc.t("Note")));
            TextView n = G.tv(this, note, 15, 0xFFFFFFFF);
            n.setPadding(dp(16), dp(12), dp(16), dp(12));
            n.setBackground(T.card(this, 20));
            box.addView(n, new LinearLayout.LayoutParams(-1, -2));
        }

        box.addView(T.section(this, com.r3.common.Loc.t("Controls")));
        LinearLayout cg = T.group(this);
        if (!first.isEmpty()) {
            T.add(this, cg, T.row(this, R.drawable.ic_copy, 0xFF8E8E93, com.r3.common.Loc.t("Copy number"), "", () -> {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("number", first));
                Toast.makeText(this, com.r3.common.Loc.t("Copied"), Toast.LENGTH_SHORT).show();
            }));
            T.add(this, cg, T.row(this, R.drawable.ic_block, 0xFFFF453A, com.r3.common.Loc.t("Block this number"), "", () -> block(first)));
        }
        T.add(this, cg, T.row(this, R.drawable.ic_delete, 0xFFFF453A, com.r3.common.Loc.t("Delete contact"), "", this::confirmDelete));
        box.addView(cg);
    }

    private View action(int icon, String label, android.graphics.drawable.Drawable bg, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(T.badge(this, icon, 56, 26, bg, 0xFFFFFFFF));
        TextView l = G.tv(this, label, 12, 0xFFFFFFFF);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, dp(6), 0, 0);
        c.addView(l, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> r.run());
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return c;
    }

    private View numberRow(String number, String label) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(12), dp(10));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        if (!label.isEmpty()) t.addView(G.tv(this, label, 12, 0xB3FFFFFF));
        t.addView(G.tv(this, number, 17, 0xFFFFFFFF));
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        View sms = T.badge(this, R.drawable.ic_sms, 38, 18, T.card(this, 19), 0xFFFFFFFF);
        sms.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(com.r3.common.Loc.t("smsto:") + number))));
        row.addView(sms);
        View call = T.badge(this, R.drawable.ic_call, 38, 18, G.circle(0xFF30D158), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) call.getLayoutParams()).leftMargin = dp(8);
        call.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse(com.r3.common.Loc.t("tel:") + number))));
        row.addView(call);
        return row;
    }

    private void toggleStar() {
        ContentValues v = new ContentValues();
        v.put(ContactsContract.Contacts.STARRED, starred ? 0 : 1);
        try {
            getContentResolver().update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), v, null, null);
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Could not change"), Toast.LENGTH_SHORT).show(); }
        load();
    }

    private void block(String number) {
        try {
            ContentValues v = new ContentValues();
            v.put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number);
            getContentResolver().insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, v);
            Toast.makeText(this, com.r3.common.Loc.t("Blocked"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("Set 3R Phone as the default Phone app to block numbers"), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Delete contact?"))
                .setPositiveButton(com.r3.common.Loc.t("Delete"), (d, w) -> {
                    try {
                        getContentResolver().delete(ContactsContract.Contacts.getLookupUri(id, lookup), null, null);
                        Toast.makeText(this, com.r3.common.Loc.t("Contact deleted"), Toast.LENGTH_SHORT).show();
                        finish();
                    } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Could not delete"), Toast.LENGTH_SHORT).show(); }
                }).setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
    }
}
