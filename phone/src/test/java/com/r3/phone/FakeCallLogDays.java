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
        MatrixCursor c = new MatrixCursor(new String[]{
                android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
                android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.PHONE_ACCOUNT_ID});
        long now = System.currentTimeMillis();
        long hour = 3600000L, day = 86400000L;
        int in = android.provider.CallLog.Calls.INCOMING_TYPE;
        int out = android.provider.CallLog.Calls.OUTGOING_TYPE;
        int miss = android.provider.CallLog.Calls.MISSED_TYPE;
        // today
        c.addRow(new Object[]{"01002846010", "أبو ركان", in, now - 2 * hour, null});
        c.addRow(new Object[]{"01001112222", "منى", out, now - 5 * hour, null});
        c.addRow(new Object[]{"01009998888", "كريم", miss, now - 7 * hour, null});
        // yesterday
        c.addRow(new Object[]{"01002846010", "أبو ركان", out, now - day - 3 * hour, null});
        c.addRow(new Object[]{"01005554444", "سارة", in, now - day - 9 * hour, null});
        // a few days back
        c.addRow(new Object[]{"01001112222", "منى", in, now - 3 * day - 4 * hour, null});
        c.addRow(new Object[]{"01007773333", "طارق", out, now - 4 * day - 2 * hour, null});
        return c;
    }

    @Override public Cursor query(Uri uri, String[] projection, android.os.Bundle q, android.os.CancellationSignal s) {
        return query(uri, projection, (String) null, null, (String) null);
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return uri; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
