package com.r3.contacts;

import android.content.ContentProviderOperation;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Email;
import android.provider.ContactsContract.CommonDataKinds.Note;
import android.provider.ContactsContract.CommonDataKinds.Organization;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.CommonDataKinds.Photo;
import android.provider.ContactsContract.CommonDataKinds.StructuredName;
import android.provider.ContactsContract.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Merges contacts that have the same name into one contact, and keeps each number only once.
 * Same name = same contact. Numbers are compared by their last 9 digits, so 01012345678 and +201012345678 are one number.
 */
final class Dedupe {
    private Dedupe() {}

    static final class C {
        long id = -1, raw = -1;
        String first = "", last = "", name = "", company = "", title = "", note = "";
        boolean starred;
        final List<String> phones = new ArrayList<>();
        final List<Integer> types = new ArrayList<>();
        final List<String> emails = new ArrayList<>();
        byte[] photo;
    }

    private static final Pattern KEEP = Pattern.compile("[^\\p{L}\\p{N} ]");

    static List<C> load(ContentResolver cr) {
        Map<Long, C> map = new LinkedHashMap<>();
        Cursor c = null;
        try {
            c = cr.query(ContactsContract.Contacts.CONTENT_URI,
                    new String[]{ContactsContract.Contacts._ID, ContactsContract.Contacts.STARRED}, null, null, null);
            while (c != null && c.moveToNext()) {
                C x = new C();
                x.id = c.getLong(0);
                x.starred = c.getInt(1) == 1;
                map.put(x.id, x);
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
        c = null;
        try {
            c = cr.query(Data.CONTENT_URI,
                    new String[]{Data.CONTACT_ID, Data.RAW_CONTACT_ID, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4, Data.DATA15},
                    null, null, null);
            while (c != null && c.moveToNext()) {
                C x = map.get(c.getLong(0));
                if (x == null) continue;
                if (x.raw < 0 && c.getLong(1) > 0) x.raw = c.getLong(1);
                String m = c.getString(2);
                if (StructuredName.CONTENT_ITEM_TYPE.equals(m)) {
                    x.first = nz(c.getString(4));
                    x.last = nz(c.getString(5));
                } else if (Phone.CONTENT_ITEM_TYPE.equals(m)) {
                    if (c.getString(3) != null) { x.phones.add(c.getString(3)); x.types.add(c.getInt(4)); }
                } else if (Email.CONTENT_ITEM_TYPE.equals(m)) {
                    if (c.getString(3) != null) x.emails.add(c.getString(3));
                } else if (Organization.CONTENT_ITEM_TYPE.equals(m)) {
                    x.company = nz(c.getString(3));
                    x.title = nz(c.getString(6));
                } else if (Note.CONTENT_ITEM_TYPE.equals(m)) {
                    x.note = nz(c.getString(3));
                } else if (Photo.CONTENT_ITEM_TYPE.equals(m)) {
                    byte[] b = c.getBlob(7);
                    if (b != null && x.photo == null) x.photo = b;
                }
            }
        } catch (Exception ignored) {
        } finally { if (c != null) c.close(); }
        for (C x : map.values()) x.name = (x.first + " " + x.last).trim();
        return new ArrayList<>(map.values());
    }

    private static String nz(String s) { return s == null ? "" : s; }

    /** Name key used for grouping; null when there is no name. */
    static String nameKey(C x) {
        if (x.name.isEmpty()) return null;
        String k = KEEP.matcher(x.name.toLowerCase(Locale.ROOT)).replaceAll("").replaceAll("\\s+", " ").trim();
        return k.isEmpty() ? null : k;
    }

    static String numKey(String s) {
        String d = s == null ? "" : s.replaceAll("[^0-9]", "");
        if (d.isEmpty()) return null;
        return d.length() > 9 ? d.substring(d.length() - 9) : d;
    }

    static boolean hasDuplicateNumbers(C x) {
        Set<String> seen = new HashSet<>();
        for (String p : x.phones) {
            String k = numKey(p);
            if (k != null && !seen.add(k)) return true;
        }
        return false;
    }

    /** Groups of contacts that belong together (same name). Contacts without a name stay alone. */
    static List<List<C>> plan(List<C> all) {
        Map<String, List<C>> by = new LinkedHashMap<>();
        List<List<C>> out = new ArrayList<>();
        for (C x : all) {
            String k = nameKey(x);
            if (k == null) { List<C> one = new ArrayList<>(); one.add(x); out.add(one); continue; }
            List<C> g = by.get(k);
            if (g == null) { g = new ArrayList<>(); by.put(k, g); out.add(g); }
            g.add(x);
        }
        return out;
    }

    /** Merges one group into its most complete contact and deletes the rest. Returns how many contacts were removed. */
    static int merge(ContentResolver cr, List<C> g) throws Exception {
        C p = null;
        for (C x : g) if (x.raw > 0 && (p == null || x.phones.size() > p.phones.size())) p = x;
        if (p == null) return 0;

        List<C> ordered = new ArrayList<>();
        ordered.add(p);
        for (C x : g) if (x != p) ordered.add(x);

        Map<String, Object[]> phones = new LinkedHashMap<>();
        Map<String, String> emails = new LinkedHashMap<>();
        String company = "", title = "", note = "";
        byte[] photo = null;
        boolean starred = false;
        for (C x : ordered) {
            for (int i = 0; i < x.phones.size(); i++) {
                String k = numKey(x.phones.get(i));
                if (k != null && !phones.containsKey(k)) phones.put(k, new Object[]{x.phones.get(i).trim(), x.types.get(i)});
            }
            for (String e : x.emails) {
                String k = e.trim().toLowerCase(Locale.ROOT);
                if (!k.isEmpty() && !emails.containsKey(k)) emails.put(k, e.trim());
            }
            if (company.isEmpty()) company = x.company;
            if (title.isEmpty()) title = x.title;
            if (note.isEmpty()) note = x.note;
            if (photo == null) photo = x.photo;
            if (x.starred) starred = true;
        }

        ArrayList<ContentProviderOperation> ops = new ArrayList<>();
        ops.add(ContentProviderOperation.newDelete(Data.CONTENT_URI)
                .withSelection(Data.RAW_CONTACT_ID + "=? AND " + Data.MIMETYPE + " IN (?,?,?,?,?)",
                        new String[]{String.valueOf(p.raw), Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE,
                                Organization.CONTENT_ITEM_TYPE, Note.CONTENT_ITEM_TYPE, Photo.CONTENT_ITEM_TYPE}).build());
        for (Object[] ph : phones.values()) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, p.raw)
                .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                .withValue(Phone.NUMBER, (String) ph[0]).withValue(Phone.TYPE, (Integer) ph[1]).build());
        for (String e : emails.values()) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, p.raw)
                .withValue(Data.MIMETYPE, Email.CONTENT_ITEM_TYPE)
                .withValue(Email.ADDRESS, e).withValue(Email.TYPE, Email.TYPE_HOME).build());
        if (!company.isEmpty() || !title.isEmpty()) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, p.raw)
                .withValue(Data.MIMETYPE, Organization.CONTENT_ITEM_TYPE)
                .withValue(Organization.COMPANY, company).withValue(Organization.TITLE, title).build());
        if (!note.isEmpty()) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, p.raw)
                .withValue(Data.MIMETYPE, Note.CONTENT_ITEM_TYPE).withValue(Note.NOTE, note).build());
        if (photo != null) ops.add(ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, p.raw)
                .withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE).withValue(Photo.PHOTO, photo).build());
        ops.add(ContentProviderOperation.newUpdate(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, p.id))
                .withValue(ContactsContract.Contacts.STARRED, starred ? 1 : 0).build());

        int removed = 0;
        for (C x : ordered) {
            if (x == p) continue;
            ops.add(ContentProviderOperation.newDelete(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, x.id)).build());
            removed++;
        }
        cr.applyBatch(ContactsContract.AUTHORITY, ops);
        return removed;
    }
}
