package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** A log with a name that has a digit in it, which is what the search has to read as a name. */
public class FakeCallLogSearch extends ContentProvider {
    public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        String[] cols = projection == null ? new String[]{
                android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
                android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.DURATION, android.provider.CallLog.Calls.PHONE_ACCOUNT_ID}
                : projection;
        MatrixCursor c = new MatrixCursor(cols);
        long now = System.currentTimeMillis(), hour = 3600000L;
        int in = android.provider.CallLog.Calls.INCOMING_TYPE, out = android.provider.CallLog.Calls.OUTGOING_TYPE;
        add(c, cols, "01001234567", "Gom3a", in, now - hour, 95, null);
        add(c, cols, "01020013453", "محمد زكريا", out, now - 3 * hour, 61, null);
        add(c, cols, "01112223334", "Smsm", in, now - 5 * hour, 20, null);
        add(c, cols, "01234567890", "My Bro", out, now - 7 * hour, 300, null);
        add(c, cols, "01005554444", "رانيا", in, now - 9 * hour, 45, null);
        return c;
    }

    private void add(MatrixCursor c, String[] cols, String number, String name, int type, long date,
                     long seconds, String account) {
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            String k = cols[i];
            if (android.provider.CallLog.Calls.NUMBER.equals(k)) row[i] = number;
            else if (android.provider.CallLog.Calls.CACHED_NAME.equals(k)) row[i] = name;
            else if (android.provider.CallLog.Calls.TYPE.equals(k)) row[i] = type;
            else if (android.provider.CallLog.Calls.DATE.equals(k)) row[i] = date;
            else if (android.provider.CallLog.Calls.DURATION.equals(k)) row[i] = seconds;
            else if (android.provider.CallLog.Calls.PHONE_ACCOUNT_ID.equals(k)) row[i] = account;
            else if (android.provider.CallLog.Calls._ID.equals(k)) row[i] = (long) (Math.abs(date) % 100000);
            else row[i] = null;
        }
        c.addRow(row);
    }

    @Override public Cursor query(Uri uri, String[] projection, android.os.Bundle q, android.os.CancellationSignal s) {
        return query(uri, projection, (String) null, null, (String) null);
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return uri; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
