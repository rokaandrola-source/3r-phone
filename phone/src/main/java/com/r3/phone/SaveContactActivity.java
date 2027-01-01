package com.r3.phone;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.Data;
import android.provider.ContactsContract.RawContacts;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.List;

/**
 * Saving a number that is not in the address book: a new person, or a number added to someone who
 * is already there. The second is the one the phone never offered, so it is asked here in plain
 * words instead of being guessed from the name.
 */
public class SaveContactActivity extends Activity {

    private String number = "";
    private LinearLayout box;
    private ListView list;
    private EditText search;
    private List<ContactsCache.C> shown = new ArrayList<>();

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        number = getIntent().getStringExtra("number");
        if (number == null) number = "";
        build();
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(T.opaquePage(this));
        G.insets(root, root);
        setContentView(root);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(8));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = G.tv(this, Loc.t("Save this number"), 20, G.pageInk(this, 0xFFF2F4F8));
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        root.addView(head);

        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), 0, dp(16), dp(16));
        root.addView(box);

        TextView num = G.tv(this, com.r3.common.Numbers.show(number), 26, G.pageInk(this, 0xFFFFFFFF));
        num.setTypeface(Loc.bold());
        num.setGravity(Gravity.CENTER);
        num.setPadding(0, dp(10), 0, dp(16));
        box.addView(num);

        // the two ways, said plainly
        TextView fresh = G.tv(this, Loc.t("New contact"), 16, G.pageInk(this, 0xFFFFFFFF));
        fresh.setPadding(dp(18), dp(18), dp(18), dp(18));
        fresh.setBackground(T.card(this, 16));
        fresh.setOnClickListener(v -> {
            startActivity(new Intent(this, ContactEditActivity.class).putExtra("number", number));
            finish();
        });
        box.addView(fresh, new LinearLayout.LayoutParams(-1, -2));

        TextView existing = G.tv(this, Loc.t("Add to an existing contact"), 16, G.pageInk(this, 0xFFFFFFFF));
        existing.setPadding(dp(18), dp(18), dp(18), dp(18));
        existing.setBackground(T.card(this, 16));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.topMargin = dp(10);
        existing.setOnClickListener(v -> showPicker());
        box.addView(existing, elp);

        TextView hint = G.tv(this, Loc.t("The number is added to the person you pick, not written over anything."), 12, G.pageInk(this, 0x99F2F4F8));
        hint.setPadding(dp(4), dp(14), dp(4), 0);
        box.addView(hint);
    }

    private void showPicker() {
        if (checkSelfPermission(android.Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.WRITE_CONTACTS, android.Manifest.permission.READ_CONTACTS}, 7);
            return;
        }
        box.removeAllViews();
        search = Loc.edit(this);
        search.setHint(Loc.t("Search your contacts"));
        search.setSingleLine(true);
        search.setHintTextColor(G.pageInk(this, 0x99FFFFFF));
        search.setTextColor(G.pageInk(this, 0xFFFFFFFF));
        search.setPadding(dp(16), dp(12), dp(16), dp(12));
        search.setBackground(T.card(this, 16));
        box.addView(search, new LinearLayout.LayoutParams(-1, -2));

        list = new ListView(this);
        list.setDivider(null);
        list.setClipToPadding(false);
        list.setPadding(0, dp(8), 0, dp(20));
        list.setAdapter(new Adapter());
        box.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));
        // the list needs the rest of the height: the box stops sharing it out to the search field
        ((LinearLayout.LayoutParams) list.getLayoutParams()).weight = 1f;

        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable e) { filter(e.toString()); }
        });
        filter("");
        search.requestFocus();
    }

    private void filter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase();
        shown.clear();
        for (ContactsCache.C c : ContactsCache.all) {
            if (query.isEmpty() || c.name.toLowerCase().contains(query) || c.digits.contains(ContactsCache.digits(query))) {
                shown.add(c);
                if (shown.size() >= 200) break;
            }
        }
        if (list != null && list.getAdapter() != null) ((BaseAdapter) list.getAdapter()).notifyDataSetChanged();
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
        super.onRequestPermissionsResult(rc, p, r);
        if (rc == 7 && r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) showPicker();
        else if (rc == 7) Toast.makeText(this, Loc.t("Without permission the number cannot be added"), Toast.LENGTH_LONG).show();
    }

    /** Puts the number on the person chosen, as a mobile number, without touching their other data. */
    private void addTo(ContactsCache.C c) {
        try {
            long raw = -1;
            android.database.Cursor cur = getContentResolver().query(RawContacts.CONTENT_URI,
                    new String[]{RawContacts._ID}, RawContacts.CONTACT_ID + "=?", new String[]{String.valueOf(c.id)}, null);
            if (cur != null) {
                if (cur.moveToFirst()) raw = cur.getLong(0);
                cur.close();
            }
            if (raw < 0) { Toast.makeText(this, Loc.t("Could not add the number"), Toast.LENGTH_LONG).show(); return; }
            ContentValues v = new ContentValues();
            v.put(Data.RAW_CONTACT_ID, raw);
            v.put(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE);
            v.put(Phone.NUMBER, number);
            v.put(Phone.TYPE, Phone.TYPE_MOBILE);
            getContentResolver().insert(Data.CONTENT_URI, v);
            Toast.makeText(this, Loc.t("Added to ") + c.name, Toast.LENGTH_SHORT).show();
            ContactsCache.loaded = false;
            ContactsCache.load(getApplicationContext(), null);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, Loc.t("Could not add the number"), Toast.LENGTH_LONG).show();
        }
    }

    private class Adapter extends BaseAdapter {
        public int getCount() { return shown.size(); }
        public Object getItem(int i) { return shown.get(i); }
        public long getItemId(int i) { return i; }
        public View getView(int i, View reuse, ViewGroup parent) {
            ContactsCache.C c = shown.get(i);
            LinearLayout row = new LinearLayout(SaveContactActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(18), dp(14), dp(18), dp(14));
            TextView n = G.tv(SaveContactActivity.this, c.name, 16, G.pageInk(SaveContactActivity.this, 0xFFFFFFFF));
            n.setSingleLine(true);
            n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextView s = G.tv(SaveContactActivity.this, c.number, 12, G.pageInk(SaveContactActivity.this, 0x99F2F4F8));
            s.setSingleLine(true);
            row.addView(n);
            row.addView(s);
            row.setOnClickListener(v -> addTo(c));
            return row;
        }
    }
}
