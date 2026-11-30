package com.r3.contacts;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Contacts in the same look as the phone's own contacts app, with an A-Z index, favourites, bulk actions and settings. */
public class ContactsActivity extends Activity {

    static final class Item {
        long id;
        String name = "", alt = "", number = "", photo, lookup;
        boolean starred;
    }

    static final class Row {
        boolean header;
        String letter;
        Item item;
    }

    private static final String[] LETTERS = {com.r3.common.Loc.t("A"), com.r3.common.Loc.t("B"), com.r3.common.Loc.t("C"), com.r3.common.Loc.t("D"), com.r3.common.Loc.t("E"), com.r3.common.Loc.t("F"), com.r3.common.Loc.t("G"), com.r3.common.Loc.t("H"), com.r3.common.Loc.t("I"), com.r3.common.Loc.t("J"), com.r3.common.Loc.t("K"), com.r3.common.Loc.t("L"), com.r3.common.Loc.t("M"),
            com.r3.common.Loc.t("N"), com.r3.common.Loc.t("O"), com.r3.common.Loc.t("P"), com.r3.common.Loc.t("Q"), com.r3.common.Loc.t("R"), com.r3.common.Loc.t("S"), com.r3.common.Loc.t("T"), com.r3.common.Loc.t("U"), com.r3.common.Loc.t("V"), com.r3.common.Loc.t("W"), com.r3.common.Loc.t("X"), com.r3.common.Loc.t("Y"), com.r3.common.Loc.t("Z"), "#"};

    private final List<Item> all = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final Set<Long> selected = new HashSet<>();
    private final Map<String, Integer> letterPos = new HashMap<>();
    private final Adapter adapter = new Adapter();
    private int tab = 1;
    private boolean selecting = false;
    private EditText search;
    private ListView list;
    private TextView title, sub, selCount;
    private LinearLayout normalHead, selBar, tabPhone, tabContacts, tabFav;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Loc.wrap(base)); }

    private int dp(float v) { return G.dp(this, v); }
    private boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
    private SharedPreferences prefs() { return getSharedPreferences("contacts", 0); }
    private static String nz(String s) { return s == null ? "" : s; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);
        setContentView(root);

        if (T.sp(this).getBoolean("autoUpdate", true)) com.r3.common.UpdateReminder.schedule(this, AppInfo.UPDATE_URL, "3R Contacts");
        if (T.sp(this).getBoolean("autoUpdate", true)
                && System.currentTimeMillis() - com.r3.common.Updater.lastCheck(this) > 12 * 3600 * 1000L) UpdateUi.check(this, false);

        // ---- normal header: big title, count, menu ----
        normalHead = new LinearLayout(this);
        normalHead.setGravity(Gravity.CENTER_VERTICAL);
        normalHead.setPadding(dp(22), dp(14), dp(16), 0);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        title = G.tv(this, com.r3.common.Loc.t("Contacts"), 34, 0xFFFFFFFF);
        title.setTypeface(Loc.bold());
        sub = G.tv(this, "", 14, 0xB3FFFFFF);
        titles.addView(title, new LinearLayout.LayoutParams(-1, -2));
        titles.addView(sub, new LinearLayout.LayoutParams(-1, -2));
        normalHead.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        normalHead.addView(circleBtn(R.drawable.ic_gear, v -> startActivity(new Intent(this, SettingsActivity.class))));
        col.addView(normalHead, new LinearLayout.LayoutParams(-1, -2));

        // ---- selection header (shown while choosing contacts) ----
        selBar = new LinearLayout(this);
        selBar.setGravity(Gravity.CENTER_VERTICAL);
        selBar.setPadding(dp(20), dp(14), dp(14), 0);
        selCount = G.tv(this, "", 20, 0xFFFFFFFF);
        selCount.setTypeface(Loc.bold());
        selBar.addView(selCount, new LinearLayout.LayoutParams(0, -2, 1f));
        selBar.addView(circleBtn(R.drawable.ic_check, v -> selectAll()));
        selBar.addView(circleBtn(R.drawable.ic_star, v -> favouriteSelected()));
        selBar.addView(circleBtn(R.drawable.ic_delete, v -> deleteSelected()));
        selBar.addView(circleBtn(R.drawable.ic_close, v -> exitSelection()));
        selBar.setVisibility(View.GONE);
        col.addView(selBar, new LinearLayout.LayoutParams(-1, -2));

        // ---- search ----
        search = Loc.edit(this);
        search.setHint(com.r3.common.Loc.t("Search"));
        search.setHintTextColor(0x99FFFFFF);
        search.setTextColor(0xFFFFFFFF);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setPadding(dp(46), dp(10), dp(16), dp(10));
        search.setBackground(T.card(this, 24));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) { applyFilter(); }
            public void afterTextChanged(Editable e) {}
        });
        FrameLayout sf = new FrameLayout(this);
        sf.addView(search, new FrameLayout.LayoutParams(-1, -2));
        ImageView si = T.icon(this, R.drawable.ic_search, 20, 0xCCFFFFFF);
        FrameLayout.LayoutParams sil = new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER_VERTICAL);
        sil.leftMargin = dp(16);
        sf.addView(si, sil);
        LinearLayout.LayoutParams sfl = new LinearLayout.LayoutParams(-1, -2);
        sfl.setMargins(dp(16), dp(14), dp(16), dp(6));
        col.addView(sf, sfl);

        // ---- list with A-Z index on the right ----
        FrameLayout body = new FrameLayout(this);
        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.setVerticalScrollBarEnabled(false);
        list.setClipToPadding(false);
        list.setPadding(dp(12), 0, dp(34), dp(10));
        list.setAdapter(adapter);
        list.setOnItemClickListener((AdapterView<?> p, View v, int pos, long id) -> {
            Row r = rows.get(pos);
            if (r.header) return;
            if (selecting) toggle(r.item.id);
            else startActivity(new Intent(this, DetailActivity.class).putExtra("id", r.item.id).putExtra("lookup", r.item.lookup));
        });
        list.setOnItemLongClickListener((AdapterView<?> p, View v, int pos, long id) -> {
            Row r = rows.get(pos);
            if (!r.header) { selecting = true; toggle(r.item.id); }
            return true;
        });
        body.addView(list, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout index = new LinearLayout(this);
        index.setOrientation(LinearLayout.VERTICAL);
        index.setGravity(Gravity.CENTER_HORIZONTAL);
        for (String L : LETTERS) {
            TextView t = G.tv(this, L, 10, 0xFF8E9AAF);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(6), dp(0), dp(6), dp(0));
            t.setOnClickListener(v -> jumpTo(L));
            index.addView(t, new LinearLayout.LayoutParams(-2, -2));
        }
        body.addView(index, new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.CENTER_VERTICAL));
        col.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));

        // ---- bottom bar: Phone / Contacts / Favourites + add ----
        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(dp(14), dp(6), dp(14), dp(14));
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(6), dp(6), dp(6), dp(6));
        pill.setBackground(T.card(this, 30));
        tabPhone = tabItem(R.drawable.ic_dialpad, com.r3.common.Loc.t("Phone"), v -> openPhone());
        tabContacts = tabItem(R.drawable.ic_people, com.r3.common.Loc.t("Contacts"), v -> { tab = 1; applyFilter(); });
        tabFav = tabItem(R.drawable.ic_star, com.r3.common.Loc.t("Favourites"), v -> { tab = 2; applyFilter(); });
        pill.addView(tabPhone, new LinearLayout.LayoutParams(0, -2, 1f));
        pill.addView(tabContacts, new LinearLayout.LayoutParams(0, -2, 1f));
        pill.addView(tabFav, new LinearLayout.LayoutParams(0, -2, 1f));
        bottom.addView(pill, new LinearLayout.LayoutParams(0, -2, 1f));
        View add = T.badge(this, R.drawable.ic_person_add, 62, 26, T.accentBg(this, 31), 0xFFFFFFFF);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(62), dp(62));
        al.leftMargin = dp(10);
        add.setLayoutParams(al);
        add.setOnClickListener(v -> startActivity(new Intent(this, EditActivity.class)));
        bottom.addView(add);
        col.addView(bottom, new LinearLayout.LayoutParams(-1, -2));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!has(Manifest.permission.READ_CONTACTS)) {
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS}, 1);
            return;
        }
        load();
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
        if (has(Manifest.permission.READ_CONTACTS)) load();
    }

    private View circleBtn(int icon, View.OnClickListener l) {
        View v = T.badge(this, icon, 44, 22, T.card(this, 22), 0xFFFFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(44), dp(44));
        lp.leftMargin = dp(8);
        v.setLayoutParams(lp);
        v.setOnClickListener(l);
        return v;
    }

    private LinearLayout tabItem(int icon, String label, View.OnClickListener l) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, dp(7));
        t.addView(T.icon(this, icon, 22, 0xFFFFFFFF));
        TextView l2 = G.tv(this, label, 11, 0xFFFFFFFF);
        l2.setGravity(Gravity.CENTER);
        t.addView(l2, new LinearLayout.LayoutParams(-1, -2));
        t.setOnClickListener(l);
        return t;
    }

    private void updateTabs() {
        tabContacts.setBackground(tab == 1 ? T.accentBg(this, 24) : null);
        tabFav.setBackground(tab == 2 ? T.accentBg(this, 24) : null);
        tabPhone.setBackground(null);
    }

    private void openPhone() {
        // the personal build is installed as com.r3.phone.direct, the store build as com.r3.phone
        String[] pkgs = {"com.r3.phone.direct", "com.r3.phone"};
        for (String pkg : pkgs) {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) { startActivity(i); return; }
        }
        startActivity(new Intent(Intent.ACTION_DIAL));
    }

    // ------------------------------------------------------------ data
    private void load() {
        new Thread(() -> {
            List<Item> items = new ArrayList<>();
            Map<Long, String> numbers = new HashMap<>();
            Cursor c = null;
            try {
                c = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        new String[]{ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.CommonDataKinds.Phone.NUMBER},
                        null, null, null);
                while (c != null && c.moveToNext()) {
                    long id = c.getLong(0);
                    if (!numbers.containsKey(id) && c.getString(1) != null) numbers.put(id, c.getString(1));
                }
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }
            c = null;
            try {
                c = getContentResolver().query(ContactsContract.Contacts.CONTENT_URI,
                        new String[]{ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                                ContactsContract.Contacts.DISPLAY_NAME_ALTERNATIVE, ContactsContract.Contacts.PHOTO_URI,
                                ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.STARRED}, null, null, null);
                while (c != null && c.moveToNext()) {
                    Item it = new Item();
                    it.id = c.getLong(0);
                    it.name = nz(c.getString(1));
                    it.alt = nz(c.getString(2));
                    it.photo = c.getString(3);
                    it.lookup = c.getString(4);
                    it.starred = c.getInt(5) == 1;
                    it.number = numbers.containsKey(it.id) ? numbers.get(it.id) : "";
                    items.add(it);
                }
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }
            runOnUiThread(() -> {
                all.clear();
                all.addAll(items);
                applyFilter();
            });
        }).start();
    }

    private String sortKey(Item it) {
        String s = prefs().getBoolean("sortLast", false) && !it.alt.isEmpty() ? it.alt : it.name;
        return s.trim().toLowerCase(Locale.ROOT);
    }

    private String shownName(Item it) {
        return prefs().getBoolean("nameLast", false) && !it.alt.isEmpty() ? it.alt : it.name;
    }

    private static String letterOf(String s) {
        if (s.isEmpty()) return "#";
        char ch = Character.toUpperCase(s.charAt(0));
        return (ch >= 'A' && ch <= 'Z') ? String.valueOf(ch) : "#";
    }

    private void applyFilter() {
        if (search == null) return;
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        String dq = q.replaceAll("[^0-9]", "");
        boolean letters = q.matches(".*[a-z\\u0600-\\u06ff].*");
        List<Item> sorted = new ArrayList<>(all);
        Collections.sort(sorted, new Comparator<Item>() {
            @Override public int compare(Item a, Item b) {
                String ka = sortKey(a), kb = sortKey(b);
                if (ka.isEmpty() != kb.isEmpty()) return ka.isEmpty() ? 1 : -1;
                return ka.compareTo(kb);
            }
        });
        rows.clear();
        letterPos.clear();
        String cur = null;
        int count = 0;
        for (Item it : sorted) {
            if (tab == 2 && !it.starred) continue;
            if (!q.isEmpty()) {
                String dn = shownName(it).toLowerCase(Locale.ROOT);
                boolean hit = letters ? dn.contains(q) : (!dq.isEmpty() && it.number.replaceAll("[^0-9]", "").contains(dq));
                if (!hit) continue;
            }
            String L = letterOf(sortKey(it));
            if (!L.equals(cur)) {
                cur = L;
                Row h = new Row();
                h.header = true;
                h.letter = L;
                letterPos.put(L, rows.size());
                rows.add(h);
            }
            Row r = new Row();
            r.item = it;
            rows.add(r);
            count++;
        }
        title.setText(tab == 2 ? com.r3.common.Loc.t("Favourites") : com.r3.common.Loc.t("Contacts"));
        sub.setText(count + com.r3.common.Loc.t(" contacts"));
        adapter.notifyDataSetChanged();
        updateTabs();
    }

    private void jumpTo(String L) {
        int start = 0;
        for (int i = 0; i < LETTERS.length; i++) if (LETTERS[i].equals(L)) start = i;
        for (int i = start; i < LETTERS.length; i++) {
            Integer pos = letterPos.get(LETTERS[i]);
            if (pos != null) { list.setSelection(pos); return; }
        }
    }

    // ------------------------------------------------------------ list rows
    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return rows.size(); }
        @Override public Object getItem(int i) { return rows.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int i) { return rows.get(i).header ? 0 : 1; }

        @Override public View getView(int i, View cv, ViewGroup p) {
            Row r = rows.get(i);
            if (r.header) {
                TextView t = G.tv(ContactsActivity.this, r.letter, 13, 0xB3FFFFFF);
                t.setTypeface(Loc.bold());
                t.setPadding(dp(8), dp(14), dp(8), dp(4));
                return t;
            }
            Item it = r.item;
            LinearLayout row = new LinearLayout(ContactsActivity.this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(10), dp(8), dp(10));
            if (selected.contains(it.id)) row.setBackground(G.round(ContactsActivity.this, 16, 0x332D7CFF));
            AvatarView av = new AvatarView(ContactsActivity.this, 50);
            av.bind(it.name, it.photo, it.number);
            row.addView(av);
            LinearLayout mid = new LinearLayout(ContactsActivity.this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(dp(14), 0, dp(6), 0);
            TextView nm = G.tv(ContactsActivity.this, shownName(it).isEmpty() ? it.number : shownName(it), 17, 0xFFFFFFFF);
            nm.setSingleLine(true);
            mid.addView(nm, new LinearLayout.LayoutParams(-1, -2));
            if (!it.number.isEmpty()) mid.addView(G.tv(ContactsActivity.this, it.number, 12, 0x99FFFFFF), new LinearLayout.LayoutParams(-1, -2));
            row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            if (it.starred) row.addView(T.icon(ContactsActivity.this, R.drawable.ic_star, 16, 0xFFFFD60A));
            if (selecting) {
                boolean on = selected.contains(it.id);
                row.addView(T.icon(ContactsActivity.this, on ? R.drawable.ic_check : R.drawable.ic_add, 22, on ? 0xFF4DA3FF : 0x66FFFFFF));
            }
            return row;
        }
    }

    // ------------------------------------------------------------ selection
    private void toggle(long id) {
        if (selected.contains(id)) selected.remove(id);
        else selected.add(id);
        if (selected.isEmpty() && selecting) { exitSelection(); return; }
        refreshSelection();
    }

    private void refreshSelection() {
        selecting = !selected.isEmpty() || selecting;
        normalHead.setVisibility(selecting ? View.GONE : View.VISIBLE);
        selBar.setVisibility(selecting ? View.VISIBLE : View.GONE);
        selCount.setText(selected.size() + com.r3.common.Loc.t(" selected"));
        adapter.notifyDataSetChanged();
    }

    private void exitSelection() {
        selected.clear();
        selecting = false;
        refreshSelection();
    }

    private void selectAll() {
        for (Row r : rows) if (!r.header) selected.add(r.item.id);
        selecting = true;
        refreshSelection();
    }

    private void favouriteSelected() {
        final List<Long> ids = new ArrayList<>(selected);
        new Thread(() -> {
            int ok = 0;
            for (long id : ids) {
                ContentValues v = new ContentValues();
                v.put(ContactsContract.Contacts.STARRED, 1);
                try { getContentResolver().update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), v, null, null); ok++; }
                catch (Exception ignored) {}
            }
            final int fok = ok;
            runOnUiThread(() -> { Toast.makeText(this, com.r3.common.Loc.t("Favourites updated: ") + fok, Toast.LENGTH_SHORT).show(); exitSelection(); });
            load();
        }).start();
    }

    private void deleteSelected() {
        final List<Item> targets = new ArrayList<>();
        for (Item it : all) if (selected.contains(it.id)) targets.add(it);
        if (targets.isEmpty()) return;
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Delete selected contacts?"))
                .setMessage(targets.size() + com.r3.common.Loc.t(" contacts will be deleted. This can't be undone."))
                .setPositiveButton(com.r3.common.Loc.t("Delete"), (d, w) -> new Thread(() -> {
                    int ok = 0;
                    for (Item it : targets) {
                        try { getContentResolver().delete(ContactsContract.Contacts.getLookupUri(it.id, it.lookup), null, null); ok++; }
                        catch (Exception ignored) {}
                    }
                    final int fok = ok;
                    runOnUiThread(() -> { Toast.makeText(this, com.r3.common.Loc.t("Deleted ") + fok + com.r3.common.Loc.t(" contacts"), Toast.LENGTH_SHORT).show(); exitSelection(); });
                    load();
                }).start())
                .setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
    }

    // ------------------------------------------------------------ menu
    private void showMenu() {
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Contacts"))
                .setItems(new String[]{com.r3.common.Loc.t("Display preferences"), com.r3.common.Loc.t("Import & export"), com.r3.common.Loc.t("Merge duplicate contacts"),
                        com.r3.common.Loc.t("Check for updates"), com.r3.common.Loc.t("Settings"), com.r3.common.Loc.t("About")}, (d, which) -> {
                    if (which == 0) displayPrefs();
                    else if (which == 1 || which == 2) startActivity(new Intent(this, TransferActivity.class));
                    else if (which == 3 || which == 4) startActivity(new Intent(this, SettingsActivity.class));
                    else startActivity(new Intent(this, AboutActivity.class));
                }).show();
    }

    private void displayPrefs() {
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Sort order"))
                .setItems(new String[]{com.r3.common.Loc.t("First name"), com.r3.common.Loc.t("Last name")}, (d, w) -> {
                    prefs().edit().putBoolean("sortLast", w == 1).apply();
                    new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Name order"))
                            .setItems(new String[]{com.r3.common.Loc.t("First Last"), com.r3.common.Loc.t("Last First")}, (d2, w2) -> {
                                prefs().edit().putBoolean("nameLast", w2 == 1).apply();
                                applyFilter();
                            }).show();
                }).show();
    }
}
