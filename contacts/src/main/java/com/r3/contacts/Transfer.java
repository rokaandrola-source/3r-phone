package com.r3.contacts;

import com.r3.common.Loc;

import android.content.ContentProviderOperation;
import android.content.ContentResolver;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Email;
import android.provider.ContactsContract.CommonDataKinds.Note;
import android.provider.ContactsContract.CommonDataKinds.Organization;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.CommonDataKinds.Photo;
import android.provider.ContactsContract.CommonDataKinds.StructuredName;
import android.provider.ContactsContract.Data;
import android.provider.ContactsContract.RawContacts;
import android.util.Base64;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Import / export of contacts as vCard (.vcf) and CSV. Everything goes through the shared Android contacts database. */
final class Transfer {
    private Transfer() {}

    static final class P {
        String first = "", last = "", company = "", title = "", note = "";
        final List<String> phones = new ArrayList<>(), emails = new ArrayList<>();
        byte[] photo;
    }

    // ------------------------------------------------------------ read files
    static List<P> parseVcf(InputStream in) throws IOException {
        BufferedReader br = new BufferedReader(new InputStreamReader(in, com.r3.common.Loc.t("UTF-8")));
        List<String> lines = new ArrayList<>();
        String l;
        while ((l = br.readLine()) != null) {
            if ((l.startsWith(" ") || l.startsWith(com.r3.common.Loc.t("\t"))) && !lines.isEmpty())
                lines.set(lines.size() - 1, lines.get(lines.size() - 1) + l.substring(1));
            else lines.add(l);
        }
        br.close();
        List<P> out = new ArrayList<>();
        P cur = null;
        String photo64 = null;
        for (String line : lines) {
            String t = line.trim();
            if (t.equalsIgnoreCase(com.r3.common.Loc.t("BEGIN:VCARD"))) { cur = new P(); photo64 = null; continue; }
            if (cur == null) continue;
            if (t.equalsIgnoreCase(com.r3.common.Loc.t("END:VCARD"))) {
                if (photo64 != null) {
                    try { cur.photo = Base64.decode(photo64, Base64.DEFAULT); } catch (Exception ignored) {}
                }
                if (!cur.first.isEmpty() || !cur.last.isEmpty() || !cur.phones.isEmpty() || !cur.emails.isEmpty()) out.add(cur);
                cur = null;
                continue;
            }
            int colon = t.indexOf(':');
            if (colon < 0) continue;
            String head = t.substring(0, colon).toUpperCase(Locale.ROOT);
            String raw = t.substring(colon + 1);
            String key = head.split(";")[0];
            if (key.equals(com.r3.common.Loc.t("N"))) {
                String[] p = raw.split(";", -1);
                cur.last = unesc(p.length > 0 ? p[0] : "");
                cur.first = unesc(p.length > 1 ? p[1] : "");
            } else if (key.equals(com.r3.common.Loc.t("FN"))) {
                if (cur.first.isEmpty() && cur.last.isEmpty()) cur.first = unesc(raw);
            } else if (key.equals(com.r3.common.Loc.t("TEL"))) {
                String v = raw.trim().replace(com.r3.common.Loc.t("tel:"), "");
                if (!v.isEmpty()) cur.phones.add(v);
            } else if (key.equals(com.r3.common.Loc.t("EMAIL"))) {
                if (!raw.trim().isEmpty()) cur.emails.add(unesc(raw.trim()));
            } else if (key.equals(com.r3.common.Loc.t("ORG"))) {
                cur.company = unesc(raw.split(";")[0]);
            } else if (key.equals(com.r3.common.Loc.t("TITLE"))) {
                cur.title = unesc(raw);
            } else if (key.equals(com.r3.common.Loc.t("NOTE"))) {
                cur.note = unesc(raw);
            } else if (key.equals(com.r3.common.Loc.t("PHOTO")) && (head.contains(com.r3.common.Loc.t("BASE64")) || head.contains(com.r3.common.Loc.t("ENCODING=B")))) {
                photo64 = raw;
            }
        }
        return out;
    }

    static List<P> parseCsv(InputStream in) throws IOException {
        BufferedReader br = new BufferedReader(new InputStreamReader(in, com.r3.common.Loc.t("UTF-8")));
        List<String> all = new ArrayList<>();
        String l;
        while ((l = br.readLine()) != null) if (!l.trim().isEmpty()) all.add(l);
        br.close();
        List<P> out = new ArrayList<>();
        if (all.isEmpty()) return out;
        char d = all.get(0).indexOf(';') >= 0 && all.get(0).indexOf(',') < 0 ? ';' : ',';
        String[] h = splitCsv(all.get(0), d);
        int nameI = -1, phoneI = -1, mailI = -1, compI = -1, titleI = -1, noteI = -1;
        boolean header = false;
        for (int i = 0; i < h.length; i++) {
            String c = h[i].trim().toLowerCase(Locale.ROOT);
            if (c.contains("name")) { if (nameI < 0) nameI = i; header = true; }
            else if (c.contains("phone") || c.contains("mobile") || c.contains("tel")) { if (phoneI < 0) phoneI = i; header = true; }
            else if (c.contains("mail")) { mailI = i; header = true; }
            else if (c.contains("compan") || c.contains("org")) { compI = i; header = true; }
            else if (c.contains("title") || c.contains("job")) { titleI = i; header = true; }
            else if (c.contains("note")) { noteI = i; header = true; }
        }
        int start = 0;
        if (header) start = 1;
        else { nameI = 0; phoneI = 1; mailI = 2; compI = 3; titleI = 4; noteI = 5; }
        for (int r = start; r < all.size(); r++) {
            String[] x = splitCsv(all.get(r), d);
            String full = get(x, nameI).trim();
            P p = new P();
            int sp = full.indexOf(' ');
            if (sp > 0) { p.first = full.substring(0, sp); p.last = full.substring(sp + 1).trim(); }
            else p.first = full;
            addSplit(p.phones, get(x, phoneI));
            addSplit(p.emails, get(x, mailI));
            p.company = get(x, compI).trim();
            p.title = get(x, titleI).trim();
            p.note = get(x, noteI).trim();
            if (!full.isEmpty() || !p.phones.isEmpty()) out.add(p);
        }
        return out;
    }

    private static String get(String[] x, int i) { return i >= 0 && i < x.length ? x[i] : ""; }

    private static void addSplit(List<String> list, String v) {
        for (String s : v.split("[|;/]")) if (!s.trim().isEmpty()) list.add(s.trim());
    }

    static String[] splitCsv(String line, char d) {
        List<String> f = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (q) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { b.append('"'); i++; }
                    else q = false;
                } else b.append(ch);
            } else if (ch == '"') q = true;
            else if (ch == d) { f.add(b.toString()); b.setLength(0); }
            else b.append(ch);
        }
        f.add(b.toString());
        return f.toArray(new String[0]);
    }

    private static String unesc(String s) {
        return s.replace(com.r3.common.Loc.t("\\n"), com.r3.common.Loc.t("\n")).replace(com.r3.common.Loc.t("\\N"), com.r3.common.Loc.t("\n")).replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\");
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(com.r3.common.Loc.t("\n"), com.r3.common.Loc.t("\\n"));
    }

    // ------------------------------------------------------------ write files
    static void writeVcf(OutputStream os, List<P> list) throws IOException {
        Writer w = new OutputStreamWriter(os, com.r3.common.Loc.t("UTF-8"));
        for (P p : list) {
            w.write(com.r3.common.Loc.t("BEGIN:VCARD\r\nVERSION:3.0\r\n"));
            w.write(com.r3.common.Loc.t("N:") + esc(p.last) + ";" + esc(p.first) + com.r3.common.Loc.t(";;;\r\n"));
            w.write(com.r3.common.Loc.t("FN:") + esc((p.first + " " + p.last).trim()) + com.r3.common.Loc.t("\r\n"));
            if (!p.company.isEmpty()) w.write(com.r3.common.Loc.t("ORG:") + esc(p.company) + com.r3.common.Loc.t("\r\n"));
            if (!p.title.isEmpty()) w.write(com.r3.common.Loc.t("TITLE:") + esc(p.title) + com.r3.common.Loc.t("\r\n"));
            for (String n : p.phones) w.write(com.r3.common.Loc.t("TEL;TYPE=CELL:") + n + com.r3.common.Loc.t("\r\n"));
            for (String e : p.emails) w.write(com.r3.common.Loc.t("EMAIL:") + esc(e) + com.r3.common.Loc.t("\r\n"));
            if (!p.note.isEmpty()) w.write(com.r3.common.Loc.t("NOTE:") + esc(p.note) + com.r3.common.Loc.t("\r\n"));
            if (p.photo != null) {
                String b = Base64.encodeToString(p.photo, Base64.NO_WRAP);
                w.write(com.r3.common.Loc.t("PHOTO;ENCODING=b;TYPE=JPEG:"));
                for (int i = 0; i < b.length(); i += 74) {
                    w.write((i == 0 ? "" : " ") + b.substring(i, Math.min(b.length(), i + 74)) + com.r3.common.Loc.t("\r\n"));
                }
            }
            w.write(com.r3.common.Loc.t("END:VCARD\r\n"));
        }
        w.flush();
    }

    static void writeCsv(OutputStream os, List<P> list) throws IOException {
        Writer w = new OutputStreamWriter(os, com.r3.common.Loc.t("UTF-8"));
        w.write(com.r3.common.Loc.t("name,phone,email,company,title,note\r\n"));
        for (P p : list) {
            String name = (p.first + " " + p.last).trim();
            w.write(q(name) + "," + q(join(p.phones)) + "," + q(join(p.emails)) + "," + q(p.company) + "," + q(p.title) + "," + q(p.note) + com.r3.common.Loc.t("\r\n"));
        }
        w.flush();
    }

    private static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String s : l) { if (b.length() > 0) b.append('|'); b.append(s); }
        return b.toString();
    }

    private static String q(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }

    // ------------------------------------------------------------ database
    static List<P> loadAll(ContentResolver cr) {
        Map<Long, P> map = new HashMap<>();
        List<Long> order = new ArrayList<>();
        android.database.Cursor c = null;
        try {
            c = cr.query(Data.CONTENT_URI,
                    new String[]{Data.CONTACT_ID, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4, Data.DATA15},
                    null, null, Data.CONTACT_ID);
            while (c != null && c.moveToNext()) {
                long id = c.getLong(0);
                P p = map.get(id);
                if (p == null) { p = new P(); map.put(id, p); order.add(id); }
                String m = c.getString(1);
                if (StructuredName.CONTENT_ITEM_TYPE.equals(m)) {
                    p.first = nz(c.getString(3));
                    p.last = nz(c.getString(4));
                } else if (Phone.CONTENT_ITEM_TYPE.equals(m)) {
                    if (c.getString(2) != null) p.phones.add(c.getString(2));
                } else if (Email.CONTENT_ITEM_TYPE.equals(m)) {
                    if (c.getString(2) != null) p.emails.add(c.getString(2));
                } else if (Organization.CONTENT_ITEM_TYPE.equals(m)) {
                    p.company = nz(c.getString(2));
                    p.title = nz(c.getString(5));
                } else if (Note.CONTENT_ITEM_TYPE.equals(m)) {
                    p.note = nz(c.getString(2));
                } else if (Photo.CONTENT_ITEM_TYPE.equals(m)) {
                    p.photo = c.getBlob(6);
                }
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
        List<P> out = new ArrayList<>();
        for (Long id : order) {
            P p = map.get(id);
            if (!p.first.isEmpty() || !p.last.isEmpty() || !p.phones.isEmpty()) out.add(p);
        }
        return out;
    }

    private static String nz(String s) { return s == null ? "" : s; }

    static int insert(ContentResolver cr, List<P> list) throws Exception {
        int n = 0;
        ArrayList<ContentProviderOperation> ops = new ArrayList<>();
        for (P p : list) {
            int base = ops.size();
            ops.add(ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                    .withValue(RawContacts.ACCOUNT_TYPE, null).withValue(RawContacts.ACCOUNT_NAME, null).build());
            ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI).withValueBackReference(Data.RAW_CONTACT_ID, base)
                    .withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(StructuredName.GIVEN_NAME, p.first).withValue(StructuredName.FAMILY_NAME, p.last).build());
            for (String ph : p.phones) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, base)
                    .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                    .withValue(Phone.NUMBER, ph).withValue(Phone.TYPE, Phone.TYPE_MOBILE).build());
            for (String em : p.emails) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, base)
                    .withValue(Data.MIMETYPE, Email.CONTENT_ITEM_TYPE)
                    .withValue(Email.ADDRESS, em).withValue(Email.TYPE, Email.TYPE_HOME).build());
            if (!p.company.isEmpty() || !p.title.isEmpty()) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, base)
                    .withValue(Data.MIMETYPE, Organization.CONTENT_ITEM_TYPE)
                    .withValue(Organization.COMPANY, p.company).withValue(Organization.TITLE, p.title).build());
            if (!p.note.isEmpty()) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, base)
                    .withValue(Data.MIMETYPE, Note.CONTENT_ITEM_TYPE).withValue(Note.NOTE, p.note).build());
            if (p.photo != null) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, base)
                    .withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE).withValue(Photo.PHOTO, p.photo).build());
            n++;
            if (ops.size() >= 300) { cr.applyBatch(ContactsContract.AUTHORITY, ops); ops.clear(); }
        }
        if (!ops.isEmpty()) cr.applyBatch(ContactsContract.AUTHORITY, ops);
        return n;
    }
}
