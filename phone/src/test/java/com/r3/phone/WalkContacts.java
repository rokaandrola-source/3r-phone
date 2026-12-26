package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.provider.ContactsContract;

/**
 * Contacts for the walkthrough renders only: the app's own name on a made-up number, and two made-up
 * names. No real person appears anywhere in the walkthrough. Test-only: nothing here ships.
 */
public class WalkContacts extends ContentProvider {

    static final String[][] ROWS = {
            {"محمد جميل", "01000000000"},
            {"محمد جميل", "01111111111"},
            {"محمد جميل", "01222222222"},
    };

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        MatrixCursor c = new MatrixCursor(new String[]{
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.Contacts.STARRED});
        long id = 1;
        for (String[] r : ROWS) c.addRow(new Object[]{r[0], r[1], null, id++, "lookup" + id, 0});
        return c;
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
