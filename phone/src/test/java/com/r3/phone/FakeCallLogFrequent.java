package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** A log with one person called every day, one missed call today, and one ordinary call. */
public class FakeCallLogFrequent extends ContentProvider {

    public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        String[] cols = projection == null ? new String[]{
                android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
                android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.DURATION, android.provider.CallLog.Calls.PHONE_ACCOUNT_ID}
                : projection;
        MatrixCursor c = new MatrixCursor(cols);
        long now = System.currentTimeMillis();
        // The real log is asked for newest first; a fake that answers in another order is not a log.
        long day = 86400000L;
        int in = android.provider.CallLog.Calls.INCOMING_TYPE;
        int out = android.provider.CallLog.Calls.OUTGOING_TYPE;
        int miss = android.provider.CallLog.Calls.MISSED_TYPE;
        // Mama: six days running, the same hour each day.
        for (int i = 0; i < 6; i++) {
            add(c, cols, "01000000001", "Mama", i % 2 == 0 ? out : in, now - i * day - 3600000L, 180);
        }
        add(c, cols, "01005554444", "Abu Rakan", miss, now - 60000L, 0);
        add(c, cols, "01001112222", "Mona", out, now - 9000000L, 95);
        add(c, cols, "01009998888", "Kareem", in, now - 10000000L, 42);
        return sorted(c);
    }

    /** The rows the cursor holds, newest first, the way the phone's own log answers. */
    private Cursor sorted(MatrixCursor c) {
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        String[] cols = c.getColumnNames();
        int dateAt = -1;
        for (int i = 0; i < cols.length; i++) if (android.provider.CallLog.Calls.DATE.equals(cols[i])) dateAt = i;
        while (c.moveToNext()) {
            Object[] row = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) row[i] = c.getString(i);
            rows.add(row);
        }
        final int d = dateAt;
        rows.sort((a, b) -> Long.compare(Long.parseLong(String.valueOf(b[d])), Long.parseLong(String.valueOf(a[d]))));
        MatrixCursor out = new MatrixCursor(cols);
        for (Object[] r : rows) out.addRow(r);
        return out;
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
