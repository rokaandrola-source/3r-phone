package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** A call log whose only rows are today's, with the talk time the test asks for. */
public class FakeCallLogToday extends ContentProvider {

    /** Seconds of talk today, one row each. Empty means the day has no calls at all. */
    public static long[] TODAY = {45};

    public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        String[] cols = projection == null ? new String[]{
                android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
                android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.DURATION, android.provider.CallLog.Calls.PHONE_ACCOUNT_ID}
                : projection;
        MatrixCursor c = new MatrixCursor(cols);
        long now = System.currentTimeMillis();
        for (int i = 0; i < TODAY.length; i++) {
            add(c, cols, "0100284601" + i, "My Bro", android.provider.CallLog.Calls.OUTGOING_TYPE,
                    now - (long) (i + 1) * 1800000L, TODAY[i]);
        }
        return c;
    }

    private void add(MatrixCursor c, String[] cols, String number, String name, int type, long date, long seconds) {
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            String k = cols[i];
            if (android.provider.CallLog.Calls.NUMBER.equals(k)) row[i] = number;
            else if (android.provider.CallLog.Calls.CACHED_NAME.equals(k)) row[i] = name;
            else if (android.provider.CallLog.Calls.TYPE.equals(k)) row[i] = type;
            else if (android.provider.CallLog.Calls.DATE.equals(k)) row[i] = date;
            else if (android.provider.CallLog.Calls.DURATION.equals(k)) row[i] = seconds;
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
