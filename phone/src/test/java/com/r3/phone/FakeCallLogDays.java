package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** A call log that reaches back a few days, so the day headings in the log have something to say. */
public class FakeCallLogDays extends ContentProvider {
    public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        // The log is asked for different columns by different screens, so the cursor has to answer in
        // the order it was asked: a caller reading column 0 must find the column it named.
        String[] cols = projection == null ? new String[]{
                android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
                android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.DURATION, android.provider.CallLog.Calls.PHONE_ACCOUNT_ID}
                : projection;
        MatrixCursor c = new MatrixCursor(cols);
        long now = System.currentTimeMillis();
        long hour = 3600000L, day = 86400000L;
        int in = android.provider.CallLog.Calls.INCOMING_TYPE;
        int out = android.provider.CallLog.Calls.OUTGOING_TYPE;
        int miss = android.provider.CallLog.Calls.MISSED_TYPE;
        add(c, cols, "01002846010", "أبو ركان", in, now - 2 * hour, 132, null);
        add(c, cols, "01001112222", "منى", out, now - 5 * hour, 47, null);
        add(c, cols, "01009998888", "كريم", miss, now - 7 * hour, 0, null);
        add(c, cols, "01002846010", "أبو ركان", out, now - day - 3 * hour, 305, null);
        add(c, cols, "01005554444", "سارة", in, now - day - 9 * hour, 88, null);
        add(c, cols, "01001112222", "منى", in, now - 3 * day - 4 * hour, 61, null);
        add(c, cols, "01007773333", "طارق", out, now - 4 * day - 2 * hour, 214, null);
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
