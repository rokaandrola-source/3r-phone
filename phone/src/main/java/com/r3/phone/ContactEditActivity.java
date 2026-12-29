package com.r3.phone;

import com.r3.common.Loc;

import android.Manifest;
import android.app.Activity;
import android.content.ContentProviderOperation;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Email;
import android.provider.ContactsContract.CommonDataKinds.Note;
import android.provider.ContactsContract.CommonDataKinds.Organization;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.CommonDataKinds.Photo;
import android.provider.ContactsContract.CommonDataKinds.StructuredName;
import android.provider.ContactsContract.Data;
import android.provider.ContactsContract.RawContacts;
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

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Create / edit a contact without leaving the app. */
public class ContactEditActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }


    private static final int[] PTYPES = {Phone.TYPE_MOBILE, Phone.TYPE_HOME, Phone.TYPE_WORK, Phone.TYPE_OTHER};
    private static final String[] PLABELS = {com.r3.common.Loc.t("Mobile"), com.r3.common.Loc.t("Home"), com.r3.common.Loc.t("Work"), com.r3.common.Loc.t("Other")};

    static class PRow { EditText et; int type = 0; }

    private long contactId = -1, rawId = -1;
    private EditText first, last, company, jobTitle, note;
    private String relKey = null;
    private boolean relChanged = false;
    private TextView relRow;
    private LinearLayout phonesBox, emailsBox;
    private final List<PRow> phones = new ArrayList<>();
    private final List<EditText> emails = new ArrayList<>();
    private AvatarView avatar;
    private byte[] photoBytes;
    private boolean photoChanged = false;
    private TextView accountChip;
    private final List<String[]> accounts = new ArrayList<>();     // type, name
    private int accIdx = 0;

    private int dp(float v) { return G.dp(this, v); }
    private boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        contactId = getIntent().getLongExtra("id", -1);
        String number = getIntent().getStringExtra("number");
        String name = getIntent().getStringExtra("name");

        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(6));
        View back = T.badge(this, R.drawable.ic_close, 44, 22, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, contactId > 0 ? com.r3.common.Loc.t("Edit contact") : com.r3.common.Loc.t("New contact"), 22, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView save = G.tv(this, com.r3.common.Loc.t("Save"), 15, 0xFFFFFFFF);
        save.setTypeface(com.r3.common.Loc.bold());
        save.setGravity(Gravity.CENTER);
        save.setPadding(dp(22), dp(10), dp(22), dp(10));
        save.setBackground(T.accentBg(this, 20));
        save.setOnClickListener(v -> save());
        head.addView(save);
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(6), dp(16), dp(40));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        avatar = new AvatarView(this, 96);
        avatar.bind(name, null, number);
        ((LinearLayout.LayoutParams) avatar.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;
        avatar.setOnClickListener(v -> {
            try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType(com.r3.common.Loc.t("image/*")), 21); } catch (Exception ignored) {}
        });
        box.addView(avatar);
        TextView ph = G.tv(this, com.r3.common.Loc.t("Add photo"), 13, 0xFFFFFFFF);
        ph.setGravity(Gravity.CENTER);
        ph.setPadding(0, dp(6), 0, dp(10));
        ph.setOnClickListener(v -> avatar.performClick());
        box.addView(ph, new LinearLayout.LayoutParams(-1, -2));

        first = field(com.r3.common.Loc.t("First name"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        last = field(com.r3.common.Loc.t("Last name"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        company = field(com.r3.common.Loc.t("Company"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        jobTitle = field(com.r3.common.Loc.t("Job title (what they do)"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        note = field(com.r3.common.Loc.t("Notes"), InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        note.setMinLines(2);
        box.addView(first, fl());
        box.addView(last, fl());
        box.addView(company, fl());
        box.addView(jobTitle, fl());
        relRow = G.tv(this, "", 15, 0xFFFFFFFF);
        relRow.setPadding(dp(16), dp(13), dp(16), dp(13));
        relRow.setBackground(T.card(this, 20));
        relRow.setOnClickListener(v -> Relations.choose(this, k -> { relKey = k.isEmpty() ? null : k; relChanged = true; showRel(); }));
        box.addView(relRow, fl());

        box.addView(T.section(this, com.r3.common.Loc.t("Phone")));
        phonesBox = new LinearLayout(this);
        phonesBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(phonesBox);
        box.addView(addRow(com.r3.common.Loc.t("Add phone number"), () -> addPhone("", 0)));

        box.addView(T.section(this, com.r3.common.Loc.t("Email")));
        emailsBox = new LinearLayout(this);
        emailsBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(emailsBox);
        box.addView(addRow(com.r3.common.Loc.t("Add email"), () -> addEmail("")));

        box.addView(T.section(this, com.r3.common.Loc.t("Notes")));
        box.addView(note, fl());

        accountChip = G.tv(this, "", 14, 0xFFFFFFFF);
        accountChip.setPadding(dp(16), dp(12), dp(16), dp(12));
        accountChip.setBackground(T.card(this, 20));
        accountChip.setOnClickListener(v -> { if (!accounts.isEmpty()) { accIdx = (accIdx + 1) % accounts.size(); showAccount(); } });
        LinearLayout.LayoutParams al = fl();
        al.topMargin = dp(18);
        box.addView(accountChip, al);
        setContentView(root);

        if (name != null && !name.isEmpty()) {
            int sp = name.indexOf(' ');
            first.setText(sp > 0 ? name.substring(0, sp) : name);
            if (sp > 0) last.setText(name.substring(sp + 1));
        }
        if (contactId <= 0) { addPhone(number == null ? "" : number, 0); addEmail(""); }
        showRel();
        if (has(Manifest.permission.READ_CONTACTS)) load();
        else requestPermissions(new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS}, 1);
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) { if (rc == 1 && has(Manifest.permission.READ_CONTACTS)) load(); }

    private LinearLayout.LayoutParams fl() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.bottomMargin = dp(8);
        return l;
    }

    private EditText field(String hint, int flags) {
        EditText e = com.r3.common.Loc.edit(this);
        e.setHint(hint);
        e.setHintTextColor(com.r3.common.G.pageInk(this, 0x99FFFFFF));
        e.setTextColor(com.r3.common.G.fg(this, 0xFFFFFFFF));
        e.setTextSize(16);
        e.setInputType(InputType.TYPE_CLASS_TEXT | flags);
        e.setPadding(dp(16), dp(12), dp(16), dp(12));
        e.setBackground(T.card(this, 20));
        return e;
    }

    private View addRow(String label, Runnable r) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.addView(T.onAccent(T.badge(this, R.drawable.ic_add, 28, 16, G.circle(G.callGreen(this)), 0xFFFFFFFF)));
        TextView t = G.tv(this, label, 15, 0xFFFFFFFF);
        t.setPadding(dp(12), 0, 0, 0);
        row.addView(t);
        row.setOnClickListener(v -> r.run());
        return row;
    }

    private void addPhone(String number, int typeIdx) {
        final PRow pr = new PRow();
        pr.type = typeIdx;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        pr.et = field(com.r3.common.Loc.t("Phone"), 0);
        pr.et.setInputType(InputType.TYPE_CLASS_PHONE);
        pr.et.setText(number);
        row.addView(pr.et, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView type = G.tv(this, PLABELS[typeIdx], 13, 0xFFFFFFFF);
        type.setGravity(Gravity.CENTER);
        type.setPadding(dp(12), dp(12), dp(12), dp(12));
        type.setBackground(T.card(this, 20));
        type.setOnClickListener(v -> { pr.type = (pr.type + 1) % PLABELS.length; type.setText(PLABELS[pr.type]); });
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(dp(78), -2);
        tl.leftMargin = dp(8);
        row.addView(type, tl);
        View rm = T.badge(this, R.drawable.ic_close, 38, 18, null, 0xCCFFFFFF);
        rm.setOnClickListener(v -> { phones.remove(pr); phonesBox.removeView(row); });
        row.addView(rm);
        phones.add(pr);
        phonesBox.addView(row, fl());
    }

    private void addEmail(String e) {
        final EditText et = field(com.r3.common.Loc.t("Email"), 0);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        et.setText(e);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(et, new LinearLayout.LayoutParams(0, -2, 1f));
        View rm = T.badge(this, R.drawable.ic_close, 38, 18, null, 0xCCFFFFFF);
        rm.setOnClickListener(v -> { emails.remove(et); emailsBox.removeView(row); });
        row.addView(rm);
        emails.add(et);
        emailsBox.addView(row, fl());
    }

    // ---------------- load ----------------
    private void load() {
        new Thread(() -> {
            // accounts that already hold contacts on this phone
            Map<String, Integer> count = new HashMap<>();
            Cursor c = null;
            try {
                c = getContentResolver().query(RawContacts.CONTENT_URI,
                        new String[]{RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME, RawContacts._ID, RawContacts.CONTACT_ID},
                        RawContacts.DELETED + "=0", null, null);
                long bestRaw = -1; int bestScore = -1;
                while (c != null && c.moveToNext()) {
                    String at = c.getString(0), an = c.getString(1);
                    if (at != null) {
                        String l = at.toLowerCase();
                        if (l.contains("whatsapp") || l.contains("telegram") || l.contains("signal") || l.contains("viber")
                                || l.contains("facebook") || l.contains("instagram") || l.contains("twitter")) continue;
                    }
                    String k = at == null ? "|" : at + "|" + an;
                    count.put(k, count.containsKey(k) ? count.get(k) + 1 : 1);
                    if (contactId > 0 && c.getLong(3) == contactId) {
                        int score = at == null ? 1 : at.equals(com.r3.common.Loc.t("com.google")) ? 3 : 2;
                        if (score > bestScore) { bestScore = score; bestRaw = c.getLong(2); }
                    }
                }
                rawId = bestRaw;
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }
            List<String[]> acc = new ArrayList<>();
            acc.add(new String[]{null, null});
            String bestKey = null; int bestN = 0;
            for (Map.Entry<String, Integer> e : count.entrySet()) {
                if (e.getKey().equals("|")) continue;
                String[] p = e.getKey().split("\\|", 2);
                acc.add(new String[]{p[0], p.length > 1 ? p[1] : ""});
                if (e.getValue() > bestN) { bestN = e.getValue(); bestKey = e.getKey(); }
            }
            int def = 0;
            if (bestKey != null) for (int i = 0; i < acc.size(); i++)
                if (acc.get(i)[0] != null && (acc.get(i)[0] + "|" + acc.get(i)[1]).equals(bestKey)) def = i;

            final List<String[]> rows = new ArrayList<>();      // kind, v1, v2
            if (contactId > 0 && rawId > 0) {
                Cursor d = null;
                try {
                    d = getContentResolver().query(Data.CONTENT_URI,
                            new String[]{Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4}, Data.RAW_CONTACT_ID + "=?",
                            new String[]{String.valueOf(rawId)}, null);
                    while (d != null && d.moveToNext()) {
                        String m = d.getString(0);
                        if (StructuredName.CONTENT_ITEM_TYPE.equals(m)) rows.add(new String[]{"name", d.getString(2), d.getString(3), d.getString(1)});
                        else if (Phone.CONTENT_ITEM_TYPE.equals(m)) rows.add(new String[]{"phone", d.getString(1), d.getString(2)});
                        else if (Email.CONTENT_ITEM_TYPE.equals(m)) rows.add(new String[]{"email", d.getString(1)});
                        else if (Organization.CONTENT_ITEM_TYPE.equals(m)) rows.add(new String[]{"org", d.getString(1), d.getString(4)});
                        else if (Note.CONTENT_ITEM_TYPE.equals(m)) rows.add(new String[]{"note", d.getString(1)});
                    }
                } catch (Exception ignored) {
                } finally { if (d != null) d.close(); }
            }
            final int fdef = def;
            runOnUiThread(() -> {
                accounts.clear();
                accounts.addAll(acc);
                accIdx = fdef;
                if (contactId > 0) {
                    for (String[] r : rows) {
                        if (r[0].equals("name")) {
                            String g = r[1] == null ? "" : r[1], f = r[2] == null ? "" : r[2];
                            if (g.isEmpty() && f.isEmpty() && r.length > 3 && r[3] != null) g = r[3];
                            first.setText(g);
                            last.setText(f);
                        } else if (r[0].equals("phone")) {
                            int ti = 3;
                            for (int i = 0; i < PTYPES.length; i++) if (String.valueOf(PTYPES[i]).equals(r[2])) ti = i;
                            addPhone(r[1] == null ? "" : r[1], ti);
                        } else if (r[0].equals("email")) addEmail(r[1] == null ? "" : r[1]);
                        else if (r[0].equals("org")) { company.setText(r[1]); if (r.length > 2) jobTitle.setText(r[2]); }
                        else if (r[0].equals("note")) note.setText(r[1]);
                    }
                    if (phones.isEmpty()) addPhone("", 0);
                    if (emails.isEmpty()) addEmail("");
                }
                showAccount();
                Relations.R er = Relations.of(ContactEditActivity.this, contactId, getIntent().getStringExtra("number"));
                if (er != null && !relChanged) relKey = er.key;
                showRel();
            });
        }).start();
    }

    private void showRel() {
        Relations.R r = relKey == null ? null : Relations.get(this, relKey);
        relRow.setText(com.r3.common.Loc.t("Related to you as:   ") + (r == null ? com.r3.common.Loc.t("Not set  \u203a") : r.label() + "  \u203a"));
    }

    private void showAccount() {
        if (contactId > 0) { accountChip.setVisibility(View.GONE); return; }
        String[] a = accounts.isEmpty() ? new String[]{null, null} : accounts.get(accIdx);
        accountChip.setText(com.r3.common.Loc.t("Save to:  ") + (a[0] == null ? com.r3.common.Loc.t("Phone (this device only)") : a[1]) + "    \u203a");
    }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc == 21 && res == RESULT_OK && d != null && d.getData() != null) {
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                InputStream in = getContentResolver().openInputStream(d.getData());
                BitmapFactory.decodeStream(in, null, o);
                in.close();
                o.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / 720);
                o.inJustDecodeBounds = false;
                in = getContentResolver().openInputStream(d.getData());
                Bitmap bm = BitmapFactory.decodeStream(in, null, o);
                in.close();
                float s = 1024f / Math.max(bm.getWidth(), bm.getHeight());
                if (s < 1f) bm = Bitmap.createScaledBitmap(bm, Math.round(bm.getWidth() * s), Math.round(bm.getHeight() * s), true);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                bm.compress(Bitmap.CompressFormat.JPEG, 94, bo);
                photoBytes = bo.toByteArray();
                photoChanged = true;
                avatar.setBitmap(bm);
            } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Could not load photo"), Toast.LENGTH_SHORT).show(); }
        }
    }

    // ---------------- save ----------------
    private void save() {
        if (!has(Manifest.permission.WRITE_CONTACTS)) {
            requestPermissions(new String[]{Manifest.permission.WRITE_CONTACTS, Manifest.permission.READ_CONTACTS}, 2);
            return;
        }
        String fn = first.getText().toString().trim(), ln = last.getText().toString().trim();
        List<PRow> ps = new ArrayList<>();
        for (PRow p : phones) if (!p.et.getText().toString().trim().isEmpty()) ps.add(p);
        if (fn.isEmpty() && ln.isEmpty() && ps.isEmpty() && company.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, com.r3.common.Loc.t("Enter a name or a number"), Toast.LENGTH_SHORT).show();
            return;
        }
        boolean isNew = contactId <= 0 || rawId <= 0;
        ArrayList<ContentProviderOperation> ops = new ArrayList<>();
        if (isNew) {
            String[] a = accounts.isEmpty() ? new String[]{null, null} : accounts.get(accIdx);
            ops.add(ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                    .withValue(RawContacts.ACCOUNT_TYPE, a[0]).withValue(RawContacts.ACCOUNT_NAME, a[1]).build());
        } else {
            String[] mimes = {StructuredName.CONTENT_ITEM_TYPE, Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE,
                    Organization.CONTENT_ITEM_TYPE, Note.CONTENT_ITEM_TYPE, photoChanged ? Photo.CONTENT_ITEM_TYPE : "-"};
            ops.add(ContentProviderOperation.newDelete(Data.CONTENT_URI)
                    .withSelection(Data.RAW_CONTACT_ID + com.r3.common.Loc.t("=? AND ") + Data.MIMETYPE + com.r3.common.Loc.t(" IN (?,?,?,?,?,?)"),
                            new String[]{String.valueOf(rawId), mimes[0], mimes[1], mimes[2], mimes[3], mimes[4], mimes[5]}).build());
        }
        ops.add(ins(isNew).withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                .withValue(StructuredName.GIVEN_NAME, fn).withValue(StructuredName.FAMILY_NAME, ln).build());
        for (PRow p : ps) ops.add(ins(isNew).withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                .withValue(Phone.NUMBER, p.et.getText().toString().trim()).withValue(Phone.TYPE, PTYPES[p.type]).build());
        for (EditText e : emails) {
            String v = e.getText().toString().trim();
            if (!v.isEmpty()) ops.add(ins(isNew).withValue(Data.MIMETYPE, Email.CONTENT_ITEM_TYPE)
                    .withValue(Email.ADDRESS, v).withValue(Email.TYPE, Email.TYPE_HOME).build());
        }
        String co = company.getText().toString().trim(), jt = jobTitle.getText().toString().trim();
        if (!co.isEmpty() || !jt.isEmpty()) ops.add(ins(isNew).withValue(Data.MIMETYPE, Organization.CONTENT_ITEM_TYPE)
                .withValue(Organization.COMPANY, co).withValue(Organization.TITLE, jt).build());
        String nt = note.getText().toString().trim();
        if (!nt.isEmpty()) ops.add(ins(isNew).withValue(Data.MIMETYPE, Note.CONTENT_ITEM_TYPE).withValue(Note.NOTE, nt).build());
        if (photoChanged && photoBytes != null) ops.add(ins(isNew).withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE)
                .withValue(Photo.PHOTO, photoBytes).build());
        try {
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
            Toast.makeText(this, com.r3.common.Loc.t("Contact saved"), Toast.LENGTH_SHORT).show();
            if (relChanged) for (PRow p : ps) Relations.set(this, contactId > 0 ? contactId : -1, p.et.getText().toString().trim(), relKey);
            ContactsCache.clearPhotos();
            ContactsCache.loaded = false;
            ContactsCache.load(this, null);
            setResult(RESULT_OK);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("Could not save: ") + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private ContentProviderOperation.Builder ins(boolean isNew) {
        ContentProviderOperation.Builder b = ContentProviderOperation.newInsert(Data.CONTENT_URI);
        if (isNew) b.withValueBackReference(Data.RAW_CONTACT_ID, 0);
        else b.withValue(Data.RAW_CONTACT_ID, rawId);
        return b;
    }

    @Override public void onBackPressed() { finish(); }
}
