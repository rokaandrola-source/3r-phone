package com.r3.contacts;

import android.Manifest;
import android.app.Activity;
import android.content.ContentProviderOperation;
import android.content.Context;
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
import com.r3.common.Loc;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Create or edit a contact. Saved straight into the shared contacts database. */
public class EditActivity extends Activity {

    private static final int[] PTYPES = {Phone.TYPE_MOBILE, Phone.TYPE_HOME, Phone.TYPE_WORK, Phone.TYPE_OTHER};
    private static final String[] PLABELS = {com.r3.common.Loc.t("Mobile"), com.r3.common.Loc.t("Home"), com.r3.common.Loc.t("Work"), com.r3.common.Loc.t("Other")};

    private long contactId = -1, rawId = -1;
    private EditText first, last, company, jobTitle, note;
    private LinearLayout phonesBox, emailsBox;
    private final List<EditText> phones = new ArrayList<>(), emails = new ArrayList<>();
    private final List<Integer> phoneTypes = new ArrayList<>();
    private final List<TextView> typeChips = new ArrayList<>();
    private AvatarView avatar;
    private byte[] photoBytes;
    private boolean photoChanged = false;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Loc.wrap(base)); }
    private int dp(float v) { return G.dp(this, v); }
    private boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        contactId = getIntent().getLongExtra("id", -1);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(6));
        View back = T.badge(this, R.drawable.ic_close, 44, 22, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, contactId > 0 ? com.r3.common.Loc.t("Edit contact") : com.r3.common.Loc.t("New contact"), 22, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView save = G.tv(this, com.r3.common.Loc.t("Save"), 15, 0xFFFFFFFF);
        save.setTypeface(Loc.bold());
        save.setPadding(dp(22), dp(10), dp(22), dp(10));
        save.setBackground(T.accentBg(this, 20));
        save.setOnClickListener(v -> save());
        head.addView(save);
        col.addView(head, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(6), dp(16), dp(40));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);

        avatar = new AvatarView(this, 96);
        avatar.bind("", null, "");
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(96), dp(96));
        al.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(avatar, al);
        TextView ph = G.tv(this, com.r3.common.Loc.t("Change photo"), 13, 0xFFFFFFFF);
        ph.setGravity(Gravity.CENTER);
        ph.setPadding(0, dp(6), 0, dp(10));
        ph.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType(com.r3.common.Loc.t("image/*")), 21));
        box.addView(ph, new LinearLayout.LayoutParams(-1, -2));

        first = field(com.r3.common.Loc.t("First name"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        last = field(com.r3.common.Loc.t("Last name"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        company = field(com.r3.common.Loc.t("Company"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        jobTitle = field(com.r3.common.Loc.t("Job title"), InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        box.addView(first, fl());
        box.addView(last, fl());
        box.addView(company, fl());
        box.addView(jobTitle, fl());

        box.addView(T.section(this, com.r3.common.Loc.t("Phone numbers")));
        phonesBox = new LinearLayout(this);
        phonesBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(phonesBox);
        box.addView(addRow(com.r3.common.Loc.t("Add phone number"), () -> addPhone("", 0)));

        box.addView(T.section(this, com.r3.common.Loc.t("Email")));
        emailsBox = new LinearLayout(this);
        emailsBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(emailsBox);
        box.addView(addRow(com.r3.common.Loc.t("Add email"), () -> addEmail("")));

        box.addView(T.section(this, com.r3.common.Loc.t("Note")));
        note = field(com.r3.common.Loc.t("Note"), InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        note.setMinLines(2);
        box.addView(note, fl());

        if (contactId <= 0) addPhone("", 0);
        if (contactId <= 0) addEmail("");
        if (has(Manifest.permission.READ_CONTACTS)) load();
        else requestPermissions(new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS}, 1);
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
        if (rc == 1 && has(Manifest.permission.READ_CONTACTS)) load();
    }

    private LinearLayout.LayoutParams fl() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.bottomMargin = dp(8);
        return l;
    }

    private EditText field(String hint, int flags) {
        EditText e = Loc.edit(this);
        e.setHint(hint);
        e.setHintTextColor(0x99FFFFFF);
        e.setTextColor(0xFFFFFFFF);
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
        row.addView(T.badge(this, R.drawable.ic_add, 28, 16, G.circle(0xFF30D158), 0xFFFFFFFF));
        TextView t = G.tv(this, label, 15, 0xFFFFFFFF);
        t.setPadding(dp(12), 0, 0, 0);
        row.addView(t);
        row.setOnClickListener(v -> r.run());
        return row;
    }

    private void addPhone(String number, int typeIdx) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText et = field(com.r3.common.Loc.t("Phone"), 0);
        et.setInputType(InputType.TYPE_CLASS_PHONE);
        et.setText(number);
        row.addView(et, new LinearLayout.LayoutParams(0, -2, 1f));
        final int[] idx = {typeIdx};
        TextView type = G.tv(this, PLABELS[typeIdx], 13, 0xFFFFFFFF);
        type.setGravity(Gravity.CENTER);
        type.setPadding(dp(12), dp(12), dp(12), dp(12));
        type.setBackground(T.card(this, 20));
        type.setOnClickListener(v -> {
            idx[0] = (idx[0] + 1) % PLABELS.length;
            type.setText(Loc.t(PLABELS[idx[0]]));
            phoneTypes.set(phones.indexOf(et), PTYPES[idx[0]]);
        });
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(dp(84), -2);
        tl.leftMargin = dp(8);
        row.addView(type, tl);
        View rm = T.badge(this, R.drawable.ic_close, 38, 18, null, 0xCCFFFFFF);
        rm.setOnClickListener(v -> {
            int i = phones.indexOf(et);
            if (i >= 0) { phones.remove(i); phoneTypes.remove(i); }
            phonesBox.removeView(row);
        });
        row.addView(rm);
        phones.add(et);
        phoneTypes.add(PTYPES[typeIdx]);
        phonesBox.addView(row, fl());
    }

    private void addEmail(String e) {
        EditText et = field(com.r3.common.Loc.t("Email"), 0);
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

    // ------------------------------------------------------------ load existing contact
    private void load() {
        new Thread(() -> {
            long raw = -1;
            Cursor c = null;
            try {
                c = getContentResolver().query(RawContacts.CONTENT_URI, new String[]{RawContacts._ID},
                        RawContacts.CONTACT_ID + com.r3.common.Loc.t("=? AND ") + RawContacts.DELETED + "=0", new String[]{String.valueOf(contactId)}, null);
                if (c != null && c.moveToFirst()) raw = c.getLong(0);
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }
            final long fraw = raw;
            if (fraw > 0) {
                rawId = fraw;
                List<String[]> rows = new ArrayList<>();
                Cursor d = null;
                try {
                    d = getContentResolver().query(Data.CONTENT_URI,
                            new String[]{Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4, Data.DATA15},
                            Data.RAW_CONTACT_ID + "=?", new String[]{String.valueOf(fraw)}, null);
                    while (d != null && d.moveToNext()) {
                        String m = d.getString(0);
                        if (StructuredName.CONTENT_ITEM_TYPE.equals(m))
                            rows.add(new String[]{"name", d.getString(2), d.getString(3)});
                        else if (Phone.CONTENT_ITEM_TYPE.equals(m))
                            rows.add(new String[]{"phone", d.getString(1), d.getString(2)});
                        else if (Email.CONTENT_ITEM_TYPE.equals(m))
                            rows.add(new String[]{"email", d.getString(1)});
                        else if (Organization.CONTENT_ITEM_TYPE.equals(m))
                            rows.add(new String[]{"org", d.getString(1), d.getString(4)});
                        else if (Note.CONTENT_ITEM_TYPE.equals(m))
                            rows.add(new String[]{"note", d.getString(1)});
                    }
                } catch (Exception ignored) {
                } finally { if (d != null) d.close(); }
                runOnUiThread(() -> apply(rows));
            }
        }).start();
    }

    private void apply(List<String[]> rows) {
        for (String[] r : rows) {
            if (r[0].equals("name")) { first.setText(nz(r[1])); last.setText(nz(r[2])); }
            else if (r[0].equals("phone")) {
                int ti = 3;
                for (int i = 0; i < PTYPES.length; i++) if (String.valueOf(PTYPES[i]).equals(r[2])) ti = i;
                addPhone(nz(r[1]), ti);
            } else if (r[0].equals("email")) addEmail(nz(r[1]));
            else if (r[0].equals("org")) { company.setText(nz(r[1])); jobTitle.setText(nz(r.length > 2 ? r[2] : "")); }
            else if (r[0].equals("note")) note.setText(nz(r[1]));
        }
        if (phones.isEmpty()) addPhone("", 0);
        if (emails.isEmpty()) addEmail("");
    }

    private static String nz(String s) { return s == null ? "" : s; }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc != 21 || res != RESULT_OK || d == null || d.getData() == null) return;
        try {
            InputStream in = getContentResolver().openInputStream(d.getData());
            Bitmap bm = BitmapFactory.decodeStream(in);
            if (in != null) in.close();
            if (bm == null) return;
            float s = 1024f / Math.max(bm.getWidth(), bm.getHeight());
            if (s < 1f) bm = Bitmap.createScaledBitmap(bm, Math.round(bm.getWidth() * s), Math.round(bm.getHeight() * s), true);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            bm.compress(Bitmap.CompressFormat.JPEG, 94, bo);
            photoBytes = bo.toByteArray();
            photoChanged = true;
            avatar.setBitmap(bm);
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Could not load photo"), Toast.LENGTH_SHORT).show(); }
    }

    // ------------------------------------------------------------ save
    private void save() {
        if (!has(Manifest.permission.WRITE_CONTACTS)) {
            requestPermissions(new String[]{Manifest.permission.WRITE_CONTACTS}, 2);
            return;
        }
        String fn = first.getText().toString().trim(), ln = last.getText().toString().trim();
        List<String> nums = new ArrayList<>();
        List<Integer> types = new ArrayList<>();
        for (int i = 0; i < phones.size(); i++) {
            String v = phones.get(i).getText().toString().trim();
            if (!v.isEmpty()) { nums.add(v); types.add(phoneTypes.get(i)); }
        }
        if (fn.isEmpty() && ln.isEmpty() && nums.isEmpty()) {
            Toast.makeText(this, com.r3.common.Loc.t("Enter a name or a number"), Toast.LENGTH_SHORT).show();
            return;
        }
        boolean isNew = rawId <= 0;
        ArrayList<ContentProviderOperation> ops = new ArrayList<>();
        if (isNew) {
            ops.add(ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                    .withValue(RawContacts.ACCOUNT_TYPE, null).withValue(RawContacts.ACCOUNT_NAME, null).build());
        } else {
            ops.add(ContentProviderOperation.newDelete(Data.CONTENT_URI)
                    .withSelection(Data.RAW_CONTACT_ID + com.r3.common.Loc.t("=? AND ") + Data.MIMETYPE + com.r3.common.Loc.t(" IN (?,?,?,?,?,?)"),
                            new String[]{String.valueOf(rawId), StructuredName.CONTENT_ITEM_TYPE, Phone.CONTENT_ITEM_TYPE,
                                    Email.CONTENT_ITEM_TYPE, Organization.CONTENT_ITEM_TYPE, Note.CONTENT_ITEM_TYPE,
                                    Photo.CONTENT_ITEM_TYPE}).build());
        }
        ops.add(row(isNew).withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                .withValue(StructuredName.GIVEN_NAME, fn).withValue(StructuredName.FAMILY_NAME, ln).build());
        for (int i = 0; i < nums.size(); i++) ops.add(row(isNew).withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                .withValue(Phone.NUMBER, nums.get(i)).withValue(Phone.TYPE, types.get(i)).build());
        for (EditText e : emails) {
            String v = e.getText().toString().trim();
            if (!v.isEmpty()) ops.add(row(isNew).withValue(Data.MIMETYPE, Email.CONTENT_ITEM_TYPE)
                    .withValue(Email.ADDRESS, v).withValue(Email.TYPE, Email.TYPE_HOME).build());
        }
        String co = company.getText().toString().trim(), jt = jobTitle.getText().toString().trim();
        if (!co.isEmpty() || !jt.isEmpty()) ops.add(row(isNew).withValue(Data.MIMETYPE, Organization.CONTENT_ITEM_TYPE)
                .withValue(Organization.COMPANY, co).withValue(Organization.TITLE, jt).build());
        String nt = note.getText().toString().trim();
        if (!nt.isEmpty()) ops.add(row(isNew).withValue(Data.MIMETYPE, Note.CONTENT_ITEM_TYPE).withValue(Note.NOTE, nt).build());
        if (photoBytes != null && photoChanged) ops.add(row(isNew).withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE)
                .withValue(Photo.PHOTO, photoBytes).build());
        try {
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, ops);
            Toast.makeText(this, com.r3.common.Loc.t("Contact saved"), Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("Could not save: ") + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private ContentProviderOperation.Builder row(boolean isNew) {
        ContentProviderOperation.Builder b = ContentProviderOperation.newInsert(Data.CONTENT_URI);
        if (isNew) b.withValueBackReference(Data.RAW_CONTACT_ID, 0);
        else b.withValue(Data.RAW_CONTACT_ID, rawId);
        return b;
    }
}
